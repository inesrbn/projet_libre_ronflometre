package com.example.ronflometre.data
import org.junit.Assert.assertEquals
import org.junit.Test
// Tests unitaires locaux des calculs du Journal, des Statistiques et du widget (data/Calculs.kt)
class CalculsTests {
    // Quelques durées pour rendre les tests lisibles
    private val uneSeconde = 1_000L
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
    fun calculerQualite_30minSur7h30_retourne93() {
        // 30 min sur 450 min = 6,7 % du temps à ronfler -> 93 % sans ronfler
        val qualite = calculerQualite(7 * uneHeure + 30 * uneMinute, 30 * uneMinute)
        assertEquals(93, qualite)
    }
    @Test
    fun calculerQualite_1hSur8h_arrondiA88() {
        // 1 h sur 8 h = 12,5 % -> 87,5 %, arrondi à 88
        val qualite = calculerQualite(8 * uneHeure, uneHeure)
        assertEquals(88, qualite)
    }
    @Test
    fun calculerQualite_testCourtMoitieRonflee_retourne50() {
        // Cas des tests en classe : nuit de 20 s avec 10 s de ronflement -> 50 %
        val qualite = calculerQualite(20 * uneSeconde, 10 * uneSeconde)
        assertEquals(50, qualite)
    }
    @Test
    fun calculerQualite_nuitDeDureeZero_retourne100() {
        // Cas limite : nuit de 0 ms -> pas de division par 0
        val qualite = calculerQualite(0L, 0L)
        assertEquals(100, qualite)
    }
    @Test
    fun calculerQualite_ronflementPlusLongQueLaNuit_neDescendPasSous0() {
        // Cas limite : un son qui déborde la nuit -> ramené à 0, jamais négatif
        val qualite = calculerQualite(uneMinute, 2 * uneMinute)
        assertEquals(0, qualite)
    }
    @Test
    fun calculerTaux_24RonflementsSur8h_retourne3() {
        val taux = calculerTaux(8 * uneHeure, 24)
        // 3e paramètre : la marge d'erreur acceptée pour un nombre à virgule
        assertEquals(3.0, taux, 0.001)
    }
    @Test
    fun calculerTaux_nuitDeDureeZero_compteUneHeure() {
        // Cas limite : une nuit de 0 ms compte pour 1 h -> 5 ronflements / 1 h = 5
        val taux = calculerTaux(0L, 5)
        assertEquals(5.0, taux, 0.001)
    }
}