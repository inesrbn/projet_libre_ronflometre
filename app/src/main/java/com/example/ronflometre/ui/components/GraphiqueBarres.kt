package com.example.ronflometre.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ronflometre.ui.theme.RonflometreTheme

// Graphique en barres GÉNÉRAL : toujours 7 cases, du lundi au dimanche
// valeurs = la hauteur de chaque barre (null = pas de nuit ce jour-là : case vide)
// max = la valeur qui remplit toute la hauteur
// indexAujourdhui = la case du jour actuel, dessinée dans une autre couleur (-1 si aucune)
@Composable
fun GraphiqueBarres(
    valeurs: List<Float?>,
    max: Float,
    etiquettes: List<String>,
    indexAujourdhui: Int,
    modifier: Modifier = Modifier
) {
    // couleurs lues avant le Canvas (MaterialTheme ne marche pas dedans)
    val couleurAujourdhui = MaterialTheme.colorScheme.primary // la barre du jour, bien visible
    val couleurAutresJours = MaterialTheme.colorScheme.outline // les autres jours, en gris
    val couleurAxe = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val bas = size.height
            // la ligne de base
            drawLine(
                color = couleurAxe,
                start = Offset(0f, bas),
                end = Offset(size.width, bas),
                strokeWidth = 2.dp.toPx()
            )
            if (valeurs.isEmpty() || max <= 0f) return@Canvas

            // la largeur est partagée en 7 cases, la barre prend 60 % de sa case
            val largeurCase = size.width / valeurs.size
            val largeurBarre = largeurCase * 0.6f

            valeurs.forEachIndexed { i, valeur ->
                if (valeur == null) return@forEachIndexed // jour sans nuit : on ne dessine rien
                // max -> toute la hauteur, 2 % minimum pour qu'une barre à 0 reste visible
                val hauteur = (valeur / max).coerceIn(0.02f, 1f) * bas
                // la barre est centrée dans sa case
                val gauche = i * largeurCase + (largeurCase - largeurBarre) / 2
                drawRoundRect(
                    color = if (i == indexAujourdhui) couleurAujourdhui else couleurAutresJours,
                    topLeft = Offset(
                        gauche,
                        bas - hauteur
                    ), // coin en haut à gauche (y vers le bas)
                    size = Size(largeurBarre, hauteur),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }
        // le texte sous les barres, le jour actuel en gras
        Row(modifier = Modifier.fillMaxWidth()) {
            etiquettes.forEachIndexed { i, texte ->
                Text(
                    text = texte,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (i == indexAujourdhui) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == indexAujourdhui) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Qualité de chaque jour : de 0 à 100 %
@Composable
fun GraphiqueQualite(
    qualites: List<Int?>,
    etiquettes: List<String>,
    indexAujourdhui: Int,
    modifier: Modifier = Modifier
) {
    GraphiqueBarres(
        valeurs = qualites.map { it?.toFloat() },
        max = 100f,
        etiquettes = etiquettes,
        indexAujourdhui = indexAujourdhui,
        modifier = modifier
    )
}

// Minutes de ronflement de chaque jour : le jour qui a le plus ronflé remplit toute la hauteur
@Composable
fun GraphiqueRonflement(
    minutes: List<Float?>,
    etiquettes: List<String>,
    indexAujourdhui: Int,
    modifier: Modifier = Modifier
) {
    GraphiqueBarres(
        valeurs = minutes,
        // au moins 1 pour éviter la division par 0 quand aucun jour n'a de ronflement
        max = (minutes.filterNotNull().maxOrNull() ?: 0f).coerceAtLeast(1f),
        etiquettes = etiquettes,
        indexAujourdhui = indexAujourdhui,
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GraphiquesPreview() {
    val jours = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim")
    RonflometreTheme {
        Column {
            // on est mercredi : lundi et mercredi ont une nuit, mardi est vide,
            // jeudi -> dimanche ne sont pas encore arrivés
            GraphiqueQualite(
                qualites = listOf(96, null, 88, null, null, null, null),
                etiquettes = jours,
                indexAujourdhui = 2
            )
            GraphiqueRonflement(
                minutes = listOf(8f, null, 60f, null, null, null, null),
                etiquettes = jours,
                indexAujourdhui = 2
            )
        }
    }
}