package com.example.ronflometre.analyse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class DetecteurRonflementTests {

    private val sampleRate = 16_000
    private lateinit var detecteur: DetecteurRonflement

    @Before
    fun setUp() {
        detecteur = DetecteurRonflement(
            frequenceEchantillonnage = sampleRate,
            seuilVolumeRms = 40.0
        )
    }

    private fun genererOndeSinusoidale(
        frequenceHz: Double,
        amplitude: Double,
        dureeSecondes: Double = 1.0,
        modulationHz: Double = 0.0
    ): ShortArray {
        val nbEchantillons = (sampleRate * dureeSecondes).toInt()
        return ShortArray(nbEchantillons) { i ->
            val temps = i.toDouble() / sampleRate
            val enveloppe = if (modulationHz > 0.0) {
                0.5 * (1.0 + sin(2.0 * PI * modulationHz * temps))
            } else {
                1.0
            }
            (amplitude * enveloppe * sin(2.0 * PI * frequenceHz * temps))
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    @Test
    fun silenceOuSonTresFaible_nestPasUnRonflement() {
        val silence = ShortArray(sampleRate) { 0 }
        val sonTresFaible = genererOndeSinusoidale(
            frequenceHz = 150.0,
            amplitude = 10.0,
            modulationHz = 1.5
        )

        assertNotEquals(TypeSonDetecte.RONFLEMENT, detecteur.analyserFenetre(silence).typeSon)
        assertNotEquals(TypeSonDetecte.RONFLEMENT, detecteur.analyserFenetre(sonTresFaible).typeSon)
    }

    @Test
    fun sonFortEtGrave150HzModule_estDetecteCommeRonflement() {
        val ondeGraveModulee = genererOndeSinusoidale(
            frequenceHz = 150.0,
            amplitude = 8_000.0,
            modulationHz = 1.5
        )

        val resultat = detecteur.analyserFenetre(ondeGraveModulee)
        assertEquals(
            "Attendu RONFLEMENT pour 150 Hz modulé, obtenu ${resultat.typeSon}",
            TypeSonDetecte.RONFLEMENT,
            resultat.typeSon
        )
    }

    @Test
    fun sonFortEtAigu2000Hz_nestPasUnRonflement() {
        val ondeAigue = genererOndeSinusoidale(
            frequenceHz = 2_000.0,
            amplitude = 8_000.0
        )

        assertNotEquals(TypeSonDetecte.RONFLEMENT, detecteur.analyserFenetre(ondeAigue).typeSon)
    }

    @Test
    fun tableauVide_nePlantePas() {
        val tableauVide = ShortArray(0)
        val resultat = detecteur.analyserFenetre(tableauVide)
        assertNotEquals(TypeSonDetecte.RONFLEMENT, resultat.typeSon)
    }
}