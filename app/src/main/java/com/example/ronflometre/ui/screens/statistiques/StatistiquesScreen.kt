package com.example.ronflometre.ui.screens.statistiques

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.ronflometre.ui.theme.RonflometreTheme

@Preview(showBackground = true)
@Composable
fun StatistiquesScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ){
        Text(text = "statistiques")
    }
}

@Preview(showBackground = true)
@Composable
fun StatistiquesScreenPreview() {
    RonflometreTheme { StatistiquesScreen() }
}