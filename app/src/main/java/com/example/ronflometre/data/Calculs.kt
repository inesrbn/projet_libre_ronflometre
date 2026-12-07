package com.example.ronflometre.data

// Les calculs communs au Journal, aux Statistiques et au widget (écrits une seule fois)

// Une nuit compte au moins pour 1 heure dans les calculs :
// sinon un test de 2 minutes avec quelques secondes de ronflement donnerait 0 %
private const val DUREE_MIN_CALCUL_MS = 3_600_000L

// Qualité en % : 100 moins 2 points par minute de ronflement et par heure de nuit
// ex. 30 min de ronflement sur 7 h 30 -> 100 - (30 / 7.5 * 2) = 92 %
fun calculerQualite(dureeNuitMs: Long, dureeRonflementMs: Long): Int {
    val heures = dureeNuitMs.coerceAtLeast(DUREE_MIN_CALCUL_MS) / 3_600_000.0
    val minutesRonflement = dureeRonflementMs / 60_000.0
    return (100.0 - (minutesRonflement / heures) * 2.0).toInt().coerceIn(0, 100)
}

// Nombre de ronflements par heure de nuit
fun calculerTaux(dureeNuitMs: Long, nombreRonflements: Int): Double {
    val heures = dureeNuitMs.coerceAtLeast(DUREE_MIN_CALCUL_MS) / 3_600_000.0
    return nombreRonflements / heures
}