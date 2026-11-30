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
import com.example.ronflometre.ui.duree
import com.example.ronflometre.ui.heureDepuisMinutes
import com.example.ronflometre.ui.jour
import com.example.ronflometre.ui.theme.RonflometreTheme
import com.example.ronflometre.ui.components.GraphiqueRonflement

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
            // le graphique montre les 7 dernières nuits
            val dernieres = uiState.nuits.takeLast(7)

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Statistiques", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Moyennes sur ${uiState.nombreNuits} nuit(s)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    Column {
                        Text("Qualité des dernières nuits", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        GraphiqueQualite(
                            qualites = dernieres.map { it.qualite },
                            etiquettes = dernieres.map { jour(it.debut) }
                        )
                    }
                }
                item {
                    Column {
                        Text("Ronflement des dernières nuits", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "en minutes, sous chaque date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        GraphiqueRonflement(
                            minutes = dernieres.map { it.ronflementMs / 60_000f },
                            // la date et, en dessous, le nombre de minutes
                            etiquettes = dernieres.map { "${jour(it.debut)}\n${it.ronflementMs / 60_000} min" }
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan("Qualité moyenne", "${uiState.qualiteMoyenne} %", Modifier.weight(1f))
                        CarteBilan("Durée moyenne", duree(uiState.dureeMoyenneMs), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan("Coucher moyen", heureDepuisMinutes(uiState.coucherMoyenMinutes), Modifier.weight(1f))
                        CarteBilan("Réveil moyen", heureDepuisMinutes(uiState.reveilMoyenMinutes), Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CarteBilan("Ronflement moyen", duree(uiState.ronflementMoyenMs), Modifier.weight(1f))
                        CarteBilan("Ronflements / heure", "%.1f".format(uiState.tauxMoyen), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun StatistiquesPreview() {
    val jourMs = 24 * 3_600_000L
    val debut = 1_763_850_000_000L
    RonflometreTheme {
        StatistiquesContenu(
            StatistiquesUiState(
                chargement = false,
                nuits = listOf(92, 70, 45, 88, 100).mapIndexed { i, q ->
                    ResumeNuit(
                        debut = debut + i * jourMs,
                        dureeMs = 27_000_000L,
                        ronflementMs = 900_000L,
                        qualite = q,
                        taux = 2.5,
                        coucherMinutes = 23 * 60 + 30,
                        reveilMinutes = 7 * 60
                    )
                }
            )
        )
    }
}