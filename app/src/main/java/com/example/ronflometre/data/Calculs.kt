package com.example.ronflometre.data
import kotlin.math.roundToInt
// Les calculs communs au Journal, aux Statistiques et au widget (écrits une seule fois)
// Seuils de couleur de la qualité : vert à partir de 95 %, orange de 85 à 94 %, rouge en dessous
const val SEUIL_QUALITE_BONNE = 95
const val SEUIL_QUALITE_MOYENNE = 85

// Qualité en % = la part de la nuit passée sans ronfler
// ex. 30 min de ronflement sur 7 h 30 (450 min) -> 30 / 450 = 7 % du temps à ronfler -> 93 %
fun calculerQualite(dureeNuitMs: Long, dureeRonflementMs: Long): Int {
    if (dureeNuitMs <= 0L) return 100 // nuit vide : pas de division par 0
    val partRonflement = dureeRonflementMs.toDouble() / dureeNuitMs
    return (100 * (1 - partRonflement)).roundToInt().coerceIn(0, 100)
}
// Une nuit compte au moins pour 1 heure dans le calcul du taux
// (sinon 1 ronflement pendant un test de 20 s donnerait 180 ronflements par heure)
private const val DUREE_MIN_CALCUL_MS = 3_600_000L
// Nombre de ronflements par heure de nuit
fun calculerTaux(dureeNuitMs: Long, nombreRonflements: Int): Double {
    val heures = dureeNuitMs.coerceAtLeast(DUREE_MIN_CALCUL_MS) / 3_600_000.0
    return nombreRonflements / heures
}
