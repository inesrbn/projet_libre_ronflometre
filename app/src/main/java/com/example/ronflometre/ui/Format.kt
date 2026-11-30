package com.example.ronflometre.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Petites fonctions pour afficher les heures, les dates et les durées

private val formatHeure = DateTimeFormatter.ofPattern("HH:mm")
private val formatDate = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
private val formatJour = DateTimeFormatter.ofPattern("dd/MM")

fun heure(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatHeure)

fun date(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatDate)

fun jour(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatJour)

fun heureDepuisMinutes(minutes: Int): String =
    "%02d:%02d".format(minutes / 60, minutes % 60)

fun duree(millis: Long): String {
    val secondes = millis / 1000
    val h = secondes / 3600
    val min = (secondes % 3600) / 60
    return when {
        h > 0 -> "$h h ${"%02d".format(min)} min"
        min > 0 -> "$min min"
        else -> "$secondes s"
    }
}