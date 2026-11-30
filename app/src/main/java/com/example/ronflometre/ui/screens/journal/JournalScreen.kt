package com.example.ronflometre.ui.screens.journal

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ronflometre.data.Evenement
import com.example.ronflometre.data.Nuit
import com.example.ronflometre.ui.components.CarteBilan
import com.example.ronflometre.ui.components.CercleQualite
import com.example.ronflometre.ui.components.CourbeNuit
import com.example.ronflometre.ui.date
import com.example.ronflometre.ui.duree
import com.example.ronflometre.ui.heure
import com.example.ronflometre.ui.theme.RonflometreTheme
import java.io.File

// stateful
@Composable
fun JournalScreen(viewModel: JournalViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    JournalContenu(uiState = uiState, onCreerDemo = { viewModel.creerNuitDeDemo() })
}

// stateless
@Composable
fun JournalContenu(uiState: JournalUiState, onCreerDemo: () -> Unit) {
    val nuit = uiState.nuit

    // Lecteur audio partagé pour réécouter les extraits .wav du tableau
    var cheminEnLecture by remember { mutableStateOf<String?>(null) }
    val mediaPlayer = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            } catch (_: Exception) {}
        }
    }

    fun basculerLectureAudio(chemin: String) {
        try {
            if (cheminEnLecture == chemin) {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.reset()
                cheminEnLecture = null
            } else {
                mediaPlayer.reset()
                mediaPlayer.setDataSource(chemin)
                mediaPlayer.setOnCompletionListener {
                    cheminEnLecture = null
                }
                mediaPlayer.prepare()
                mediaPlayer.start()
                cheminEnLecture = chemin
            }
        } catch (_: Exception) {
            cheminEnLecture = null
        }
    }

    when {
        uiState.chargement -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) { CircularProgressIndicator() }

        nuit == null -> AucuneNuit(onCreerDemo)

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // en-tête : date de la nuit
            item {
                Text("Journal", style = MaterialTheme.typography.headlineMedium)
                Text(date(nuit.debut), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // le cercle de qualité, en haut au centre
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CercleQualite(qualite = uiState.qualite)
                }
            }
            // les cartes du bilan, 2 par ligne
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CarteBilan("Coucher", heure(nuit.debut), Modifier.weight(1f))
                    CarteBilan("Réveil", nuit.fin?.let { heure(it) } ?: "—", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CarteBilan("Temps au lit", duree(uiState.dureeNuitMs), Modifier.weight(1f))
                    CarteBilan("Mon ronflement", duree(uiState.dureeRonflementMs), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CarteBilan("Ronflements / heure", "%.1f".format(uiState.tauxParHeure), Modifier.weight(1f))
                    CarteBilan("Sons détectés", "${uiState.evenements.size}", Modifier.weight(1f))
                }
            }
            // la courbe : chaque son placé à son heure, hauteur = volume
            item {
                Spacer(Modifier.height(8.dp))
                Text("La nuit en un coup d'œil", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                CourbeNuit(
                    debut = nuit.debut,
                    fin = nuit.fin ?: nuit.debut,
                    evenements = uiState.evenements,
                    heureDebut = heure(nuit.debut),
                    heureFin = nuit.fin?.let { heure(it) } ?: ""
                )
            }
            // la liste horodatée avec extraits réécoutables
            item {
                Spacer(Modifier.height(8.dp))
                Text("Sons de la nuit", style = MaterialTheme.typography.titleMedium)
            }
            if (uiState.evenements.isEmpty()) {
                item { Text("Aucun son détecté cette nuit.") }
            } else {
                items(uiState.evenements, key = { it.id }) { evt ->
                    val chemin = evt.fichierAudio
                    val fichierExiste = !chemin.isNullOrBlank() && File(chemin).exists()
                    LigneEvenement(
                        evt = evt,
                        aUnExtraitAudio = fichierExiste,
                        estEnLecture = (chemin != null && cheminEnLecture == chemin),
                        onCliquerLecture = {
                            if (chemin != null) basculerLectureAudio(chemin)
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

// message quand aucune nuit n'est encore enregistrée
@Composable
private fun AucuneNuit(onCreerDemo: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Aucune nuit enregistrée", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Lance une nuit depuis l'onglet Sommeil.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onCreerDemo) { Text("Créer une nuit de démo") }
    }
}

// une ligne de la liste avec catégorie précise et bouton Play pour l'extrait audio
@Composable
private fun LigneEvenement(
    evt: Evenement,
    aUnExtraitAudio: Boolean,
    estEnLecture: Boolean,
    onCliquerLecture: () -> Unit
) {
    val libelle = when (evt.type) {
        Evenement.RONFLEMENT -> "Ronflement"
        Evenement.TOUX -> "Toux"
        Evenement.VOITURE -> "Voiture"
        else -> "Bruit"
    }

    val couleurType = when (libelle) {
        "Ronflement" -> MaterialTheme.colorScheme.primary
        "Toux" -> MaterialTheme.colorScheme.error
        "Voiture" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = heure(evt.heure),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.22f)
        )
        Text(
            text = libelle,
            color = couleurType,
            fontWeight = if (libelle != "Bruit") FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(0.30f)
        )
        Text(
            text = duree(evt.dureeMs),
            modifier = Modifier.weight(0.16f)
        )
        Text(
            text = "${evt.volumeDb.toInt()} dB",
            modifier = Modifier.weight(0.18f)
        )
        if (aUnExtraitAudio) {
            IconButton(
                onClick = onCliquerLecture,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (estEnLecture) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (estEnLecture) "Arrêter l'extrait" else "Écouter l'extrait",
                    tint = couleurType
                )
            }
        } else {
            Spacer(modifier = Modifier.size(36.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
fun JournalPreview() {
    val debut = 1_700_000_000_000L
    RonflometreTheme {
        JournalContenu(
            uiState = JournalUiState(
                chargement = false,
                nuit = Nuit(id = 1, debut = debut, fin = debut + 27_000_000L),
                evenements = listOf(
                    Evenement(1, 1, debut + 3_600_000L, 8_000, 52f, Evenement.RONFLEMENT),
                    Evenement(2, 1, debut + 7_200_000L, 1_500, 61f, Evenement.TOUX)
                )
            ),
            onCreerDemo = {}
        )
    }
}