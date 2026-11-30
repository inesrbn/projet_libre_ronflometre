package com.example.ronflometre.ui.screens.profil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ronflometre.ui.components.CarteBilan
import com.example.ronflometre.ui.duree
import com.example.ronflometre.ui.screens.statistiques.StatistiquesUiState
import com.example.ronflometre.ui.screens.statistiques.StatistiquesViewModel
import com.example.ronflometre.ui.theme.RonflometreTheme

// stateful : le Profil réutilise le ViewModel des Statistiques (mêmes calculs)
@Composable
fun ProfilScreen(viewModel: StatistiquesViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    ProfilContenu(uiState = uiState, onEffacer = { viewModel.effacerNuits() })
}

// stateless
@Composable
fun ProfilContenu(uiState: StatistiquesUiState, onEffacer: () -> Unit) {
    // la fenêtre de confirmation pour effacer les nuits est-elle ouverte ?
    var confirmer by remember { mutableStateOf(false) }
    val aDesNuits = uiState.nombreNuits > 0

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineMedium)

        CarteBilan("Nuits enregistrées", "${uiState.nombreNuits}", Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CarteBilan(
                "Qualité moyenne",
                if (aDesNuits) "${uiState.qualiteMoyenne} %" else "–",
                Modifier.weight(1f)
            )
            CarteBilan(
                "Durée moyenne",
                if (aDesNuits) duree(uiState.dureeMoyenneMs) else "–",
                Modifier.weight(1f)
            )
        }

        // pousse le bouton tout en bas de l'écran
        Spacer(Modifier.weight(1f))

        OutlinedButton(
            onClick = { confirmer = true },
            enabled = aDesNuits,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Effacer mes nuits")
        }
    }

    // on demande confirmation avant de tout supprimer
    if (confirmer) {
        AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Effacer toutes les nuits ?") },
            text = { Text("Les nuits et les sons enregistrés seront supprimés. On ne peut pas revenir en arrière.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmer = false
                    onEffacer()
                }) { Text("Effacer", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmer = false }) { Text("Annuler") }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ProfilPreview() {
    RonflometreTheme {
        ProfilContenu(uiState = StatistiquesUiState(chargement = false), onEffacer = {})
    }
}