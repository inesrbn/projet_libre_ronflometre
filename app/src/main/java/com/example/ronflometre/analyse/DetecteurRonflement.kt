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
    private val seuilVolumeRms: Double = 50.0
) {
    fun analyserFenetre(fenetreAudio: ShortArray): ResultatAnalyse {
        if (fenetreAudio.isEmpty()) {
            return ResultatAnalyse(TypeSonDetecte.BRUIT, false, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val volumeRms = calculerRms(fenetreAudio)
        if (volumeRms < seuilVolumeRms) {
            return ResultatAnalyse(TypeSonDetecte.BRUIT, false, volumeRms, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        var picMax = 0.0
        for (echantillon in fenetreAudio) {
            val v = abs(echantillon.toDouble())
            if (v > picMax) picMax = v
        }
        val facteurCrete = picMax / volumeRms

        val analyseSpectrale = calculerAnalyseSpectrale(fenetreAudio)
        val ratioGravesTotal = analyseSpectrale.ratioInfraGraves + analyseSpectrale.ratioGravesGorge
        val enveloppe = calculerEnveloppeTemporelle(fenetreAudio)
        val zcr = calculerZeroCrossingRate(fenetreAudio)
        val dureeSecondes = fenetreAudio.size.toDouble() / frequenceEchantillonnage

        val typeDetecte = when {
            // 1. TOUX : impulsion explosive courte (crête élevée >= 3.6), concentrée sur 1 à 2 pics brefs (ratioActif <= 0.50)
            // et contenant un minimum d'énergie vocale/souffle (médiums >= 0.22 ou ZCR >= 0.065)
            dureeSecondes <= 2.5 &&
                    facteurCrete >= 3.6 &&
                    enveloppe.ratioActif <= 0.50 &&
                    enveloppe.nbPicsImpulsionnels in 1..2 &&
                    (analyseSpectrale.ratioMediums >= 0.22 || zcr >= 0.065) -> {
                TypeSonDetecte.TOUX
            }

            // 2. VOITURE : bruit continu et soutenu sur presque tout l'extrait (ratioActif >= 0.68),
            // enveloppe lisse (modulation < 0.45), sans choc sec (crête < 3.2) et spectre grave/bas-médium
            ratioGravesTotal >= 0.30 &&
                    enveloppe.ratioActif >= 0.68 &&
                    enveloppe.indiceModulation < 0.45 &&
                    facteurCrete < 3.2 &&
                    analyseSpectrale.centroideSpectralHz < 850.0 -> {
                TypeSonDetecte.VOITURE
            }

            // 3. RONFLEMENT : vibration grave dominante (>= 0.42) avec modulation respiratoire marquée
            // ou forte résonance de gorge, en excluant les chocs secs isolés
            ratioGravesTotal >= 0.42 &&
                    (enveloppe.indiceModulation >= 0.42 || analyseSpectrale.ratioGravesGorge >= 0.32) &&
                    !(facteurCrete >= 4.2 && enveloppe.ratioActif < 0.35) -> {
                TypeSonDetecte.RONFLEMENT
            }

            // 4. Autre bruit ambiant (voix, claquement, froissement)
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

    /**
     * Analyse l'évolution de l'énergie par tranches de 50 ms :
     * - indiceModulation : régularité globale (bas = voiture, élevé = ronflement/toux)
     * - ratioActif : proportion du temps où le son dépasse 45% de son pic (élevé = voiture, bas = toux)
     * - nbPicsImpulsionnels : nombre de salves distinctes (1 à 2 = toux)
     */
    private fun calculerEnveloppeTemporelle(audio: ShortArray): ResultatEnveloppe {
        val tailleBloc = (frequenceEchantillonnage * 0.05).toInt().coerceAtLeast(1) // 50 ms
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
        // Application d'une fenêtre de Hann pour éviter les fuites spectrales sur les bords
        val donneesFft = DoubleArray(n) { i ->
            val fenetreHann = 0.5 * (1.0 - cos(2.0 * PI * i / (n - 1).coerceAtLeast(1)))
            audio[i].toDouble() * fenetreHann
        }

        val fft = DoubleFFT_1D(n.toLong())
        fft.realForward(donneesFft)

        var energieUtileTotale = 0.0
        var sommeFreqPonderee = 0.0
        var energieInfraGraves = 0.0  // 50 - 250 Hz (moteur / basses profondes)
        var energieGravesGorge = 0.0  // 250 - 750 Hz (vibration ronflement)
        var energieMediums = 0.0      // 750 - 3500 Hz (toux / voix)

        val moitie = n / 2
        for (k in 1 until moitie) {
            val frequenceHz = (k.toDouble() * frequenceEchantillonnage) / n
            if (frequenceHz < 50.0 || frequenceHz > 3500.0) continue

            val re = donneesFft[2 * k]
            val im = if (2 * k + 1 < n) donneesFft[2 * k + 1] else 0.0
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