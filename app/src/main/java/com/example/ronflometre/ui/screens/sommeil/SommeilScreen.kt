package com.example.ronflometre.ui.screens.sommeil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ronflometre.ui.theme.RonflometreTheme

// Écran Sommeil : le titre et le bouton Démarrer, centrés au milieu de l'écran
@Composable
fun SommeilScreen(modifier: Modifier = Modifier, onDemarrer: () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,          // groupe tout au milieu en hauteur
        horizontalAlignment = Alignment.CenterHorizontally // et au milieu en largeur
    ) {
        // même style que les titres des autres onglets
        Text("Sommeil", style = MaterialTheme.typography.headlineMedium)

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onDemarrer,
            modifier = Modifier.size(width = 240.dp, height = 72.dp)
        ) {
            Text("Démarrer", fontSize = 24.sp)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SommeilScreenPreview() {
    RonflometreTheme { SommeilScreen(onDemarrer = {}) }
}