package com.example.ronflometre.analyse

import org.jtransforms.fft.DoubleFFT_1D
import kotlin.math.abs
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
    val zcr: Double
)

class DetecteurRonflement(
    private val frequenceEchantillonnage: Int = 16000,
    private val seuilVolumeRms: Double = 50.0
) {
    fun analyserFenetre(fenetreAudio: ShortArray): ResultatAnalyse {
        if (fenetreAudio.isEmpty()) {
            return ResultatAnalyse(TypeSonDetecte.BRUIT, false, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        val volumeRms = calculerRms(fenetreAudio)
        if (volumeRms < seuilVolumeRms) {
            return ResultatAnalyse(TypeSonDetecte.BRUIT, false, volumeRms, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        }

        var picMax = 0.0
        for (echantillon in fenetreAudio) {
            val v = abs(echantillon.toDouble())
            if (v > picMax) picMax = v
        }
        val facteurCrete = picMax / volumeRms

        val (ratioInfraGraves, ratioGravesGorge, ratioMediums) = calculerRatiosSpectraux(fenetreAudio)
        val ratioGravesTotal = ratioInfraGraves + ratioGravesGorge
        val indiceModulation = calculerModulationEnveloppe(fenetreAudio)
        val zcr = calculerZeroCrossingRate(fenetreAudio)
        val dureeSecondes = fenetreAudio.size.toDouble() / frequenceEchantillonnage

        val typeDetecte = when {
            // 1. TOUX : son court (< 1.8s), choc sec/explosif (crête >= 4.2), riche en médiums (> 35%) et souffle aigu (ZCR >= 0.08)
            dureeSecondes <= 1.8 && facteurCrete >= 4.2 && ratioMediums >= 0.35 && zcr >= 0.08 -> {
                TypeSonDetecte.TOUX
            }

            // 2. VOITURE : grondement continu et lisse (modulation < 0.45), signal grave lent (ZCR < 0.075) et sans choc sec (crête < 3.6)
            ratioGravesTotal >= 0.25 && indiceModulation < 0.55 && facteurCrete < 3.8 && zcr < 0.16 -> {
                TypeSonDetecte.VOITURE
            }

            // 3. RONFLEMENT : vibration grave (> 40%) avec modulation respiratoire (indiceModulation >= 0.45) ou harmoniques de gorge marquées
            ratioGravesTotal >= 0.40 && (indiceModulation >= 0.45 || ratioGravesGorge >= 0.35) -> {
                TypeSonDetecte.RONFLEMENT
            }

            // 4. Autre bruit ambiant
            else -> TypeSonDetecte.BRUIT
        }

        return ResultatAnalyse(
            typeSon = typeDetecte,
            estRonflementProbable = (typeDetecte == TypeSonDetecte.RONFLEMENT),
            volumeRms = volumeRms,
            ratioInfraGraves = ratioInfraGraves,
            ratioGravesGorge = ratioGravesGorge,
            ratioMediums = ratioMediums,
            facteurCrete = facteurCrete,
            indiceModulation = indiceModulation,
            zcr = zcr
        )
    }

    private fun calculerRms(audio: ShortArray): Double {
        var sommeCarres = 0.0
        for (echantillon in audio) {
            val v = echantillon.toDouble()
            sommeCarres += v * v
        }
        return sqrt(sommeCarres / audio.size)
    }

    /**
     * Taux de passage par zéro (Zero-Crossing Rate) :
     * - Bas (< 0.07) pour un moteur de voiture (basses fréquences dominantes).
     * - Élevé (> 0.08) pour une toux (air expulsé / friction haute fréquence).
     */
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

    private fun calculerModulationEnveloppe(audio: ShortArray): Double {
        val tailleBloc = (frequenceEchantillonnage * 0.1).toInt().coerceAtLeast(1)
        val nbBlocs = audio.size / tailleBloc
        if (nbBlocs < 3) return 0.0

        val energiesBlocs = DoubleArray(nbBlocs)
        var somme = 0.0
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
        }

        val moyenne = somme / nbBlocs
        if (moyenne <= 0.0) return 0.0

        var variance = 0.0
        for (e in energiesBlocs) {
            val diff = e - moyenne
            variance += diff * diff
        }
        val ecartType = sqrt(variance / nbBlocs)
        return ecartType / moyenne
    }

    private fun calculerRatiosSpectraux(audio: ShortArray): Triple<Double, Double, Double> {
        val n = audio.size
        val donneesFft = DoubleArray(n) { i -> audio[i].toDouble() }

        val fft = DoubleFFT_1D(n.toLong())
        fft.realForward(donneesFft)

        var energieUtileTotale = 0.0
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
            when {
                frequenceHz <= 250.0 -> energieInfraGraves += energie
                frequenceHz <= 750.0 -> energieGravesGorge += energie
                else -> energieMediums += energie
            }
        }

        return if (energieUtileTotale > 0.0) {
            Triple(
                energieInfraGraves / energieUtileTotale,
                energieGravesGorge / energieUtileTotale,
                energieMediums / energieUtileTotale
            )
        } else {
            Triple(0.0, 0.0, 0.0)
        }
    }
}