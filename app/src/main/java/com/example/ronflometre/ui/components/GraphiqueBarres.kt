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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ronflometre.ui.theme.RonflometreTheme

// Graphique en barres GÉNÉRAL : une barre par nuit
// valeurs = la hauteur de chaque barre, max = la valeur qui remplit toute la hauteur
// couleur = une fonction qui choisit la couleur d'une barre selon sa valeur
// Utilisé par GraphiqueQualite et GraphiqueRonflement (plus bas) : le dessin n'est écrit qu'une fois
@Composable
fun GraphiqueBarres(
    valeurs: List<Float>,
    max: Float,
    etiquettes: List<String>,
    couleur: (Float) -> Color,
    modifier: Modifier = Modifier
) {
    // couleur lue avant le Canvas (MaterialTheme ne marche pas dedans)
    val couleurAxe = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
            val bas = size.height

            // la ligne de base
            drawLine(
                color = couleurAxe,
                start = Offset(0f, bas),
                end = Offset(size.width, bas),
                strokeWidth = 2.dp.toPx()
            )

            if (valeurs.isEmpty() || max <= 0f) return@Canvas

            // la largeur est partagée en autant de cases que de nuits, la barre prend 60 % de sa case
            val largeurCase = size.width / valeurs.size
            val largeurBarre = largeurCase * 0.6f

            valeurs.forEachIndexed { i, valeur ->
                // max -> toute la hauteur, 2 % minimum pour qu'une barre à 0 reste visible
                val hauteur = (valeur / max).coerceIn(0.02f, 1f) * bas
                // la barre est centrée dans sa case
                val gauche = i * largeurCase + (largeurCase - largeurBarre) / 2
                drawRoundRect(
                    color = couleur(valeur),
                    topLeft = Offset(gauche, bas - hauteur),   // coin en haut à gauche (y vers le bas)
                    size = Size(largeurBarre, hauteur),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }
        // le texte sous les barres
        Row(modifier = Modifier.fillMaxWidth()) {
            etiquettes.forEach { texte ->
                Text(
                    text = texte,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Qualité de chaque nuit : de 0 à 100 %, couleur selon la note (comme le cercle du Journal)
@Composable
fun GraphiqueQualite(qualites: List<Int>, etiquettes: List<String>, modifier: Modifier = Modifier) {
    val couleurBonne = MaterialTheme.colorScheme.primary
    val couleurMoyenne = MaterialTheme.colorScheme.tertiary
    val couleurMauvaise = MaterialTheme.colorScheme.error
    GraphiqueBarres(
        valeurs = qualites.map { it.toFloat() },
        max = 100f,
        etiquettes = etiquettes,
        couleur = { q ->
            when {
                q >= 80 -> couleurBonne
                q >= 50 -> couleurMoyenne
                else -> couleurMauvaise
            }
        },
        modifier = modifier
    )
}

// Minutes de ronflement de chaque nuit : la nuit qui a le plus ronflé remplit toute la hauteur
@Composable
fun GraphiqueRonflement(minutes: List<Float>, etiquettes: List<String>, modifier: Modifier = Modifier) {
    val couleurBarre = MaterialTheme.colorScheme.secondary
    GraphiqueBarres(
        valeurs = minutes,
        // au moins 1 pour éviter la division par 0 quand aucune nuit n'a de ronflement
        max = (minutes.maxOrNull() ?: 0f).coerceAtLeast(1f),
        etiquettes = etiquettes,
        couleur = { couleurBarre }, // une seule couleur pour toutes les barres
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GraphiquesPreview() {
    val jours = listOf("18/11", "19/11", "20/11", "21/11", "22/11", "23/11", "24/11")
    RonflometreTheme {
        Column {
            GraphiqueQualite(qualites = listOf(92, 75, 40, 88, 100, 63, 81), etiquettes = jours)
            GraphiqueRonflement(
                minutes = listOf(8f, 25f, 60f, 12f, 0f, 37f, 19f),
                etiquettes = listOf("8", "25", "60", "12", "0", "37", "19")
            )
        }
    }
}