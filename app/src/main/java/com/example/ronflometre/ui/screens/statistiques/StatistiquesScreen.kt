package com.example.ronflometre.ui.screens.statistiques

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ronflometre.ui.components.CarteBilan
import com.example.ronflometre.ui.components.GraphiqueQualite
import com.example.ronflometre.ui.components.GraphiqueRonflement
import com.example.ronflometre.ui.duree
import com.example.ronflometre.ui.heureDepuisMinutes
import com.example.ronflometre.ui.theme.RonflometreTheme

// stateful : récupère l'état du ViewModel
@Composable
fun StatistiquesScreen(viewModel: StatistiquesViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    StatistiquesContenu(uiState)
}

// stateless
@Composable
fun StatistiquesContenu(uiState: StatistiquesUiState) {
    when {
        uiState.chargement -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        uiState.nombreNuits == 0 -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                "Pas encore de nuit enregistrée.\nLance une nuit depuis l'onglet Sommeil.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        else -> {
            // les 7 jours de la semaine en cours, même vides, et la case d'aujourd'hui
            val semaine = uiState.semaine
            val indexAujourdhui = semaine.indexOfFirst { it.estAujourdhui }

            // les moyennes portent sur les nuits de la semaine seulement :
            // on réutilise les mêmes calculs que StatistiquesUiState, avec ces nuits-là
            val moyennes = StatistiquesUiState(chargement = false, nuits = semaine.mapNotNull { it.nuit })
            val aDesNuits = moyennes.nombreNuits > 0

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Statistiques", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (aDesNuits) "Moyennes de la semaine"
                        else "Aucune nuit cette semaine",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    Column {
                        Text("Qualité de la semaine", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        GraphiqueQualite(
                            qualites = semaine.map { it.nuit?.qualite },
                            // le jour, et en dessous la qualité (ou "–" si pas de nuit)
                            etiquettes = semaine.map { j ->
                                val valeur = j.nuit?.let { "${it.qualite} %" } ?: "–"
                                "${j.nom}\n$valeur"
                            },
                            indexAujourdhui = indexAujourdhui
                        )
                    }
                }
                item {
                    Column {
                        Text("Ronflement de la semaine", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "en minutes, sous chaque jour",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        GraphiqueRonflement(
                            minutes = semaine.map { j -> j.nuit?.let { it.ronflementMs / 60_000f } },
                            // le jour, et en dessous les minutes (ou "–" si pas de nuit)
                            etiquettes = semaine.map { j ->
                                val valeur = j.nuit?.let { "${it.ronflementMs / 60_000} min" } ?: "–"
                                "${j.nom}\n$valeur"
                            },
                            indexAujourdhui = indexAujourdhui
                        )
                    }
                }
                // les cartes : "–" s'il n'y a aucune nuit cette semaine
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan(
                            "Qualité moyenne",
                            if (aDesNuits) "${moyennes.qualiteMoyenne} %" else "–",
                            Modifier.weight(1f)
                        )
                        CarteBilan(
                            "Durée moyenne",
                            if (aDesNuits) duree(moyennes.dureeMoyenneMs) else "–",
                            Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan(
                            "Coucher moyen",
                            if (aDesNuits) heureDepuisMinutes(moyennes.coucherMoyenMinutes) else "–",
                            Modifier.weight(1f)
                        )
                        CarteBilan(
                            "Réveil moyen",
                            if (aDesNuits) heureDepuisMinutes(moyennes.reveilMoyenMinutes) else "–",
                            Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan(
                            "Ronflement moyen",
                            if (aDesNuits) duree(moyennes.ronflementMoyenMs) else "–",
                            Modifier.weight(1f)
                        )
                        CarteBilan(
                            "Ronflements / heure",
                            if (aDesNuits) "%.1f".format(moyennes.tauxMoyen) else "–",
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StatistiquesPreview() {
    // 5 fausses nuits, du lundi au vendredi de la semaine en cours (on est vendredi)
    val nuits = listOf(96, 88, 79, 93, 99).mapIndexed { i, q ->
        ResumeNuit(
            debut = i.toLong(),
            dureeMs = 27_000_000L,
            ronflementMs = 900_000L,
            qualite = q,
            taux = 2.5,
            coucherMinutes = 23 * 60 + 30,
            reveilMinutes = 7 * 60
        )
    }
    val semaine = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim").mapIndexed { i, nom ->
        JourSemaine(nom = nom, nuit = nuits.getOrNull(i), estAujourdhui = i == 4)
    }
    RonflometreTheme {
        StatistiquesContenu(
            StatistiquesUiState(chargement = false, nuits = nuits, semaine = semaine)
        )
    }
}