package com.example.ronflometre.analyse

import org.jtransforms.fft.DoubleFFT_1D
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

enum class TypeSonDetecte(val libelleJournal: String) {
    RONFLEMENT("Ronflement"),
    TOUX("Toux"),
    VOITURE("Voiture"),
    BRUIT("Bruit")
}

data class ResultatAnalyse(
    val typeSon: TypeSonDetecte,
    val estRonflementProbable: Boolean,
    val volumeRms: Double,
    val ratioInfraGraves: Double,
    val ratioGravesGorge: Double,
    val ratioMediums: Double,
    val facteurCrete: Double,
    val indiceModulation: Double,
    val zcr: Double,
    val centroideSpectralHz: Double,
    val ratioActif: Double
)

class DetecteurRonflement(
    private val frequenceEchantillonnage: Int = 16000,
    private val seuilVolumeRms: Double = 25.0
) {
    private var tailleFftMiseEnCache: Int = -1
    private var fftMiseEnCache: DoubleFFT_1D? = null

    private fun obtenirFft(taille: Int): DoubleFFT_1D {
        val existante = fftMiseEnCache
        if (existante != null && tailleFftMiseEnCache == taille) {
            return existante
        }
        val nouvelle = DoubleFFT_1D(taille.toLong())
        fftMiseEnCache = nouvelle
        tailleFftMiseEnCache = taille
        return nouvelle
    }

    fun analyserFenetre(fenetreAudio: ShortArray): ResultatAnalyse {
        if (fenetreAudio.isEmpty()) {
            return ResultatAnalyse(
                TypeSonDetecte.BRUIT,
                false,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0
            )
        }

        val volumeRms = calculerRms(fenetreAudio)
        if (volumeRms < seuilVolumeRms) {
            return ResultatAnalyse(
                TypeSonDetecte.BRUIT,
                false,
                volumeRms,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0,
                0.0
            )
        }

        var picMax = 0.0
        for (echantillon in fenetreAudio) {
            val v = abs(echantillon.toDouble())
            if (v > picMax) picMax = v
        }
        val facteurCrete = if (volumeRms > 0.0) picMax / volumeRms else 0.0

        val analyseSpectrale = calculerAnalyseSpectrale(fenetreAudio)
        val ratioGravesTotal = analyseSpectrale.ratioInfraGraves + analyseSpectrale.ratioGravesGorge
        val enveloppe = calculerEnveloppeTemporelle(fenetreAudio)
        val zcr = calculerZeroCrossingRate(fenetreAudio)
        val dureeSecondes = fenetreAudio.size.toDouble() / frequenceEchantillonnage

        val typeDetecte = when {
            // 1. RONFLEMENT : dominante grave/gorge et centroïde modéré
            ratioGravesTotal >= 0.45 &&
                    analyseSpectrale.centroideSpectralHz < 1150.0 &&
                    enveloppe.ratioActif >= 0.15 &&
                    enveloppe.indiceModulation >= 0.20 -> {
                TypeSonDetecte.RONFLEMENT
            }

            // 2. TOUX : salve/impulsion brève avec pic marqué et spectre plutôt médium/aigu
            dureeSecondes <= 2.5 &&
                    facteurCrete >= 3.2 &&
                    (analyseSpectrale.centroideSpectralHz >= 1150.0 || analyseSpectrale.ratioMediums >= 0.55) &&
                    analyseSpectrale.centroideSpectralHz < 2600.0 -> {
                TypeSonDetecte.TOUX
            }

            // 3. VOITURE : bruit continu et régulier dans le grave / bas-médium
            ratioGravesTotal >= 0.30 &&
                    enveloppe.ratioActif >= 0.65 &&
                    enveloppe.indiceModulation < 0.48 &&
                    facteurCrete < 3.5 &&
                    analyseSpectrale.centroideSpectralHz < 900.0 -> {
                TypeSonDetecte.VOITURE
            }

            // 4. Autre bruit ambiant
            else -> TypeSonDetecte.BRUIT
        }

        return ResultatAnalyse(
            typeSon = typeDetecte,
            estRonflementProbable = (typeDetecte == TypeSonDetecte.RONFLEMENT),
            volumeRms = volumeRms,
            ratioInfraGraves = analyseSpectrale.ratioInfraGraves,
            ratioGravesGorge = analyseSpectrale.ratioGravesGorge,
            ratioMediums = analyseSpectrale.ratioMediums,
            facteurCrete = facteurCrete,
            indiceModulation = enveloppe.indiceModulation,
            zcr = zcr,
            centroideSpectralHz = analyseSpectrale.centroideSpectralHz,
            ratioActif = enveloppe.ratioActif
        )
    }

    private data class ResultatSpectral(
        val ratioInfraGraves: Double,
        val ratioGravesGorge: Double,
        val ratioMediums: Double,
        val centroideSpectralHz: Double
    )

    private data class ResultatEnveloppe(
        val indiceModulation: Double,
        val ratioActif: Double,
        val nbPicsImpulsionnels: Int
    )

    private fun calculerRms(audio: ShortArray): Double {
        var sommeCarres = 0.0
        for (echantillon in audio) {
            val v = echantillon.toDouble()
            sommeCarres += v * v
        }
        return sqrt(sommeCarres / audio.size)
    }

    private fun calculerZeroCrossingRate(audio: ShortArray): Double {
        if (audio.size < 2) return 0.0
        var passages = 0
        for (i in 1 until audio.size) {
            if ((audio[i - 1] >= 0 && audio[i] < 0) || (audio[i - 1] < 0 && audio[i] >= 0)) {
                passages++
            }
        }
        return passages.toDouble() / (audio.size - 1)
    }

    private fun calculerEnveloppeTemporelle(audio: ShortArray): ResultatEnveloppe {
        val tailleBloc = (frequenceEchantillonnage * 0.05).toInt().coerceAtLeast(1)
        val nbBlocs = audio.size / tailleBloc
        if (nbBlocs < 3) return ResultatEnveloppe(0.0, 1.0, 0)

        val energiesBlocs = DoubleArray(nbBlocs)
        var somme = 0.0
        var maxBloc = 0.0

        for (b in 0 until nbBlocs) {
            var carres = 0.0
            val debut = b * tailleBloc
            for (i in debut until debut + tailleBloc) {
                val v = audio[i].toDouble()
                carres += v * v
            }
            val rmsBloc = sqrt(carres / tailleBloc)
            energiesBlocs[b] = rmsBloc
            somme += rmsBloc
            if (rmsBloc > maxBloc) maxBloc = rmsBloc
        }

        val moyenne = somme / nbBlocs
        if (moyenne <= 0.0 || maxBloc <= 0.0) return ResultatEnveloppe(0.0, 0.0, 0)

        var variance = 0.0
        var blocsActifs = 0
        var nbPics = 0
        var etaitEnPic = false
        val seuilActivite = maxBloc * 0.45

        for (e in energiesBlocs) {
            val diff = e - moyenne
            variance += diff * diff

            if (e >= seuilActivite) {
                blocsActifs++
                if (!etaitEnPic) {
                    nbPics++
                    etaitEnPic = true
                }
            } else {
                etaitEnPic = false
            }
        }

        val indiceModulation = sqrt(variance / nbBlocs) / moyenne
        val ratioActif = blocsActifs.toDouble() / nbBlocs
        return ResultatEnveloppe(indiceModulation, ratioActif, nbPics)
    }

    private fun calculerAnalyseSpectrale(audio: ShortArray): ResultatSpectral {
        val n = audio.size
        if (n < 2) {
            return ResultatSpectral(0.0, 0.0, 0.0, 0.0)
        }

        val denom = (n - 1).coerceAtLeast(1).toDouble()
        val donneesFft = DoubleArray(n) { i ->
            val fenetreHann = 0.5 * (1.0 - cos(2.0 * PI * i / denom))
            audio[i].toDouble() * fenetreHann
        }

        val fft = obtenirFft(n)
        fft.realForward(donneesFft)

        var energieUtileTotale = 0.0
        var sommeFreqPonderee = 0.0
        var energieInfraGraves = 0.0
        var energieGravesGorge = 0.0
        var energieMediums = 0.0

        val limiteBins = n / 2
        for (k in 1 until limiteBins) {
            val frequenceHz = (k.toDouble() * frequenceEchantillonnage) / n
            if (frequenceHz < 50.0 || frequenceHz > 3500.0) continue

            val re = donneesFft[2 * k]
            val im = donneesFft[2 * k + 1]
            val energie = re * re + im * im

            energieUtileTotale += energie
            sommeFreqPonderee += frequenceHz * energie

            when {
                frequenceHz <= 250.0 -> energieInfraGraves += energie
                frequenceHz <= 750.0 -> energieGravesGorge += energie
                else -> energieMediums += energie
            }
        }

        return if (energieUtileTotale > 0.0) {
            ResultatSpectral(
                ratioInfraGraves = energieInfraGraves / energieUtileTotale,
                ratioGravesGorge = energieGravesGorge / energieUtileTotale,
                ratioMediums = energieMediums / energieUtileTotale,
                centroideSpectralHz = sommeFreqPonderee / energieUtileTotale
            )
        } else {
            ResultatSpectral(0.0, 0.0, 0.0, 0.0)
        }
    }
}