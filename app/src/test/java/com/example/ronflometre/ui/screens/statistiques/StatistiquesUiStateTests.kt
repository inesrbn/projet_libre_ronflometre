package com.example.ronflometre.ui.screens.statistiques

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.time.LocalDate
import java.time.ZoneOffset

// Tests unitaires des moyennes calculées dans StatistiquesUiState
class StatistiquesUiStateTests {

    private val uneHeure = 3_600_000L

    // fabrique une fausse nuit : on ne précise que ce qui compte pour le test
    private fun nuit(
        qualite: Int = 80,
        dureeMs: Long = 8 * uneHeure,
        coucher: String = "23:00",
        reveil: String = "07:00"
    ) = ResumeNuit(
        debut = 0L,
        dureeMs = dureeMs,
        ronflementMs = 0L,
        qualite = qualite,
        taux = 0.0,
        coucherMinutes = enMinutes(coucher),
        reveilMinutes = enMinutes(reveil)
    )

    // "23:40" -> 1420
    private fun enMinutes(heure: String): Int {
        val (h, m) = heure.split(":").map { it.toInt() }
        return h * 60 + m
    }

    @Test
    fun aucuneNuit_moyennesA0_sansPlanter() {
        // Cas limite : liste vide -> pas de division par 0 (average() donnerait NaN)
        val etat = StatistiquesUiState(chargement = false, nuits = emptyList())

        assertEquals(0, etat.nombreNuits)
        assertEquals(0, etat.qualiteMoyenne)
        assertEquals(0L, etat.dureeMoyenneMs)
        assertEquals(0, etat.coucherMoyenMinutes)
        assertEquals(0.0, etat.tauxMoyen, 0.001)
    }

    @Test
    fun qualiteMoyenne_90et70_retourne80() {
        val etat = StatistiquesUiState(false, listOf(nuit(qualite = 90), nuit(qualite = 70)))

        assertEquals(2, etat.nombreNuits)
        assertEquals(80, etat.qualiteMoyenne)
    }

    @Test
    fun dureeMoyenne_8het6h_retourne7h() {
        val etat = StatistiquesUiState(false, listOf(nuit(dureeMs = 8 * uneHeure), nuit(dureeMs = 6 * uneHeure)))

        assertEquals(7 * uneHeure, etat.dureeMoyenneMs)
    }

    @Test
    fun coucherMoyen_avantEtApresMinuit_retourneMinuit() {
        // Le piège : 23:00 et 01:00 doivent donner 00:00, pas 12:00
        val etat = StatistiquesUiState(false, listOf(nuit(coucher = "23:00"), nuit(coucher = "01:00")))

        assertEquals(enMinutes("00:00"), etat.coucherMoyenMinutes)
    }

    @Test
    fun coucherMoyen_deuxSoirs_retourneLeMilieu() {
        val etat = StatistiquesUiState(false, listOf(nuit(coucher = "22:00"), nuit(coucher = "23:00")))

        assertEquals(enMinutes("22:30"), etat.coucherMoyenMinutes)
    }

    @Test
    fun coucherMoyen_deuxApresMinuit_resteApresMinuit() {
        val etat = StatistiquesUiState(false, listOf(nuit(coucher = "00:30"), nuit(coucher = "01:30")))

        assertEquals(enMinutes("01:00"), etat.coucherMoyenMinutes)
    }

    @Test
    fun reveilMoyen_7het8h_retourne7h30() {
        val etat = StatistiquesUiState(false, listOf(nuit(reveil = "07:00"), nuit(reveil = "08:00")))

        assertEquals(enMinutes("07:30"), etat.reveilMoyenMinutes)
    }

    @Test
    fun semaineEnCours_toujours7JoursDuLundiAuDimanche_avecAujourdhui() {
        // Arrange : on est le mercredi 9 décembre 2026, une nuit finit ce matin à 7h
        val mercredi = LocalDate.of(2026, 12, 9)
        val finCeMatin = mercredi.atTime(7, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val nuitDeMardiAMercredi = ResumeNuit(
            debut = finCeMatin - 8 * uneHeure, dureeMs = 8 * uneHeure, ronflementMs = 0L,
            qualite = 96, taux = 0.0, coucherMinutes = 23 * 60, reveilMinutes = 7 * 60
        )
        // Act
        val semaine = semaineEnCours(listOf(nuitDeMardiAMercredi), mercredi, ZoneOffset.UTC)
        // Assert : 7 jours, du lundi au dimanche
        assertEquals(listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"), semaine.map { it.nom })
        // la nuit compte pour le jour où elle se termine (mercredi), qui est aussi aujourd'hui
        assertEquals(96, semaine[2].nuit?.qualite)
        assertTrue(semaine[2].estAujourdhui)
        // les autres jours sont vides
        assertNull(semaine[0].nuit)
        assertNull(semaine[6].nuit)
    }

}