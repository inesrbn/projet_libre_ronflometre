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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ronflometre.ui.theme.RonflometreTheme

// Graphique en barres : une barre par nuit, hauteur = qualité (0 à 100 %)
@Composable
fun GraphiqueQualite(
    qualites: List<Int>, // une qualité par nuit, de la plus ancienne à la plus récente
    etiquettes: List<String>, // la date sous chaque barre
    modifier: Modifier = Modifier
) {
    // couleurs
    val couleurBonne = MaterialTheme.colorScheme.primary
    val couleurMoyenne = MaterialTheme.colorScheme.tertiary
    val couleurMauvaise = MaterialTheme.colorScheme.error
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

            if (qualites.isEmpty()) return@Canvas

            // la largeur est partagée en autant de cases que de nuits, la barre prend 60 % de sa case
            val largeurCase = size.width / qualites.size
            val largeurBarre = largeurCase * 0.6f

            qualites.forEachIndexed { i, qualite ->
                // 100 % -> toute la hauteur, 2 % minimum pour qu'une nuit à 0 reste visible
                val hauteur = (qualite / 100f).coerceIn(0.02f, 1f) * bas
                // la barre est centrée dans sa case
                val gauche = i * largeurCase + (largeurCase - largeurBarre) / 2
                drawRoundRect(
                    color = when {
                        qualite >= 80 -> couleurBonne
                        qualite >= 50 -> couleurMoyenne
                        else -> couleurMauvaise
                    },
                    topLeft = Offset(gauche, bas - hauteur), // coin en haut à gauche (y vers le bas)
                    size = Size(largeurBarre, hauteur),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
            }
        }
        // les dates sous les barres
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

@Preview(showBackground = true)
@Composable
fun GraphiqueQualitePreview() {
    RonflometreTheme {
        GraphiqueQualite(
            qualites = listOf(92, 75, 40, 88, 100, 63, 81),
            etiquettes = listOf("18/11", "19/11", "20/11", "21/11", "22/11", "23/11", "24/11")
        )
    }
}