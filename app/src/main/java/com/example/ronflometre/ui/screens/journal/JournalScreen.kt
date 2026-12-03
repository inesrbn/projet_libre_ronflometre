package com.example.ronflometre.ui.screens.journal

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    // Index unique de la ligne en cours de lecture (-1 = aucune)
    var indexEnLecture by remember { mutableStateOf(-1) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun arreterLecture() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
            indexEnLecture = -1
        }
    }

    DisposableEffect(Unit) {
        onDispose { arreterLecture() }
    }

    fun basculerLectureAudio(indexLigne: Int, chemin: String) {
        if (indexEnLecture == indexLigne) {
            arreterLecture()
            return
        }
        arreterLecture()
        try {
            val mp = MediaPlayer().apply {
                setDataSource(chemin)
                setOnCompletionListener {
                    arreterLecture()
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            indexEnLecture = indexLigne
        } catch (_: Exception) {
            arreterLecture()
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
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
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
            // titre du tableau
            item {
                Spacer(Modifier.height(8.dp))
                Text("Sons de la nuit", style = MaterialTheme.typography.titleMedium)
            }
            if (uiState.evenements.isEmpty()) {
                item { Text("Aucun son détecté cette nuit.") }
            } else {
                // en-tête du tableau avec 4 colonnes espacées à distance égale
                item {
                    EnteteTableauEvenements()
                    HorizontalDivider(thickness = 1.5.dp)
                }
                itemsIndexed(
                    items = uiState.evenements,
                    key = { index, evt -> "${evt.id}_${evt.heure}_$index" }
                ) { index, evt ->
                    val chemin = evt.fichierAudio
                    val fichierExiste = !chemin.isNullOrBlank() && File(chemin).exists()
                    LigneEvenement(
                        evt = evt,
                        aUnExtraitAudio = fichierExiste,
                        estEnLecture = (indexEnLecture == index),
                        onCliquerLecture = {
                            if (chemin != null) basculerLectureAudio(index, chemin)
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
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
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

// en-tête avec 4 colonnes de largeur strictement égale
@Composable
private fun EnteteTableauEvenements() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
            )
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Heure",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Type",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Durée",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Volume",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(36.dp))
    }
}

// une ligne du tableau avec les 4 colonnes espacées à distance égale + bouton Play
@Composable
private fun LigneEvenement(
    evt: Evenement,
    aUnExtraitAudio: Boolean,
    estEnLecture: Boolean,
    onCliquerLecture: () -> Unit
) {
    val typeNormalise = evt.type.trim().lowercase()
    val nomFichier = evt.fichierAudio?.lowercase().orEmpty()

    val libelle = when {
        "ronflement" in typeNormalise || "ronflement" in nomFichier -> "Ronflement"
        "toux" in typeNormalise || "toux" in nomFichier -> "Toux"
        "voiture" in typeNormalise || "voiture" in nomFichier -> "Voiture"
        else -> "Ronflement"
    }

    val couleurType = when (libelle) {
        "Ronflement" -> MaterialTheme.colorScheme.primary
        "Toux" -> MaterialTheme.colorScheme.error
        "Voiture" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Colonne 1 : Heure (25 %)
        Text(
            text = heure(evt.heure),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // Colonne 2 : Étiquette / Type (25 %)
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = libelle,
                fontSize = 11.sp,
                color = couleurType,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(couleurType.copy(alpha = 0.12f))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        // Colonne 3 : Durée en ms (25 %)
        Text(
            text = "${evt.dureeMs} ms",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // Colonne 4 : Volume en dB (25 %)
        Text(
            text = "${evt.volumeDb.toInt()} dB",
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // Action : Bouton Play/Stop
        Box(
            modifier = Modifier.width(36.dp),
            contentAlignment = Alignment.Center
        ) {
            if (aUnExtraitAudio) {
                IconButton(
                    onClick = onCliquerLecture,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (estEnLecture) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = if (estEnLecture) "Arrêter l'extrait" else "Écouter l'extrait",
                        tint = couleurType
                    )
                }
            }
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