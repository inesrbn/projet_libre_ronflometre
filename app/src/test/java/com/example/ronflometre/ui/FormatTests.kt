package com.example.ronflometre.ui

import org.junit.Assert.assertEquals
import org.junit.Test

// Tests unitaires de l'affichage des heures et des durées (ui/Format.kt)
class FormatTests {

    @Test
    fun heureDepuisMinutes_1420_retourne23h40() {
        // Arrange : 23 × 60 + 40 = 1420 minutes depuis minuit
        val minutes = 1420

        // Act
        val texte = heureDepuisMinutes(minutes)

        // Assert
        assertEquals("23:40", texte)
    }

    @Test
    fun heureDepuisMinutes_petitNombre_ajouteDesZeros() {
        // Cas limite : 5 minutes après minuit doit s'afficher 00:05, pas 0:5
        assertEquals("00:05", heureDepuisMinutes(5))
    }

    @Test
    fun duree_7h30_retourneHeuresEtMinutes() {
        val septHeuresTrente = (7 * 60 + 30) * 60_000L

        assertEquals("7 h 30 min", duree(septHeuresTrente))
    }

    @Test
    fun duree_1h05_ajouteUnZeroAuxMinutes() {
        val uneHeureCinq = 65 * 60_000L

        assertEquals("1 h 05 min", duree(uneHeureCinq))
    }

    @Test
    fun duree_moinsDUneHeure_afficheSeulementLesMinutes() {
        assertEquals("45 min", duree(45 * 60_000L))
    }

    @Test
    fun duree_moinsDUneMinute_afficheLesSecondes() {
        assertEquals("45 s", duree(45_000L))
    }
}