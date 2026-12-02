package com.example.ronflometre.data

import org.junit.Assert.assertEquals
import org.junit.Test

// Tests unitaires des calculs du Journal et des Statistiques (data/Calculs.kt)
class CalculsTests {

    // quelques durées pour rendre les tests lisibles
    private val uneMinute = 60_000L
    private val uneHeure = 3_600_000L

    @Test
    fun calculerQualite_sansRonflement_retourne100() {
        // Arrange : une nuit de 8 h sans ronflement
        val dureeNuit = 8 * uneHeure
        val dureeRonflement = 0L

        // Act
        val qualite = calculerQualite(dureeNuit, dureeRonflement)

        // Assert
        assertEquals(100, qualite)
    }

    @Test
    fun calculerQualite_30minSur7h30_retourne92() {
        // 30 min sur 7,5 h -> 4 min par heure -> 100 - 4 × 2 = 92
        val qualite = calculerQualite(7 * uneHeure + 30 * uneMinute, 30 * uneMinute)

        assertEquals(92, qualite)
    }

    @Test
    fun calculerQualite_nuitDeDureeZero_retourne100() {
        // Cas limite : nuit de 0 ms -> pas de division par 0
        val qualite = calculerQualite(0L, 0L)

        assertEquals(100, qualite)
    }

    @Test
    fun calculerQualite_enormementDeRonflement_neDescendPasSous0() {
        // Cas limite : ronfle toute la nuit -> 100 - 60 × 2 = -20, ramené à 0
        val qualite = calculerQualite(8 * uneHeure, 8 * uneHeure)

        assertEquals(0, qualite)
    }

    @Test
    fun calculerTaux_24RonflementsSur8h_retourne3() {
        val taux = calculerTaux(8 * uneHeure, 24)

        // 3e paramètre : la marge d'erreur acceptée pour un nombre à virgule
        assertEquals(3.0, taux, 0.001)
    }

    @Test
    fun calculerTaux_nuitDeDureeZero_retourne0() {
        // Cas limite : pas de division par 0
        val taux = calculerTaux(0L, 5)

        assertEquals(0.0, taux, 0.001)
    }
}