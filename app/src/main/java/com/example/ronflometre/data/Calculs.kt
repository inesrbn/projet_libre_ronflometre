package com.example.ronflometre.data

// Les calculs communs au Journal et aux Statistiques

// qualité en % : 100 moins 2 points par minute de ronflement et par heure de nuit
fun calculerQualite(dureeNuitMs: Long, dureeRonflementMs: Long): Int {
    val heures = dureeNuitMs / 3_600_000.0
    if (heures <= 0) return 100 // évite la division par 0
    val minutesRonflement = dureeRonflementMs / 60_000.0
    return (100 - minutesRonflement / heures * 2).toInt().coerceIn(0, 100)
}

// nombre de ronflements par heure de nuit
fun calculerTaux(dureeNuitMs: Long, nombreRonflements: Int): Double {
    val heures = dureeNuitMs / 3_600_000.0
    return if (heures > 0) nombreRonflements / heures else 0.0
}