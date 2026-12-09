package com.example.ronflometre.ui.screens.statistiques

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ronflometre.ui.theme.RonflometreTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Tests d'interface Compose de l'écran Statistiques (StatistiquesContenu, stateless)
@RunWith(AndroidJUnit4::class)
class StatistiquesTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    // fabrique une fausse nuit avec une qualité donnée
    private fun nuit(qualite: Int) = ResumeNuit(
        debut = 1_763_850_000_000L, dureeMs = 8 * 3_600_000L, ronflementMs = 600_000L,
        qualite = qualite, taux = 2.0, coucherMinutes = 23 * 60, reveilMinutes = 7 * 60
    )

    // une semaine avec 3 nuits (lundi, mardi, mercredi), on est mercredi
    private fun etatAvecTroisNuits(): StatistiquesUiState {
        val nuits = listOf(nuit(90), nuit(70), nuit(80))
        val semaine = listOf("Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim").mapIndexed { i, nom ->
            JourSemaine(nom = nom, nuit = nuits.getOrNull(i), estAujourdhui = i == 2)
        }
        return StatistiquesUiState(chargement = false, nuits = nuits, semaine = semaine)
    }

    @Test
    fun sansNuit_afficheLeMessage() {
        composeTestRule.setContent {
            RonflometreTheme { StatistiquesContenu(StatistiquesUiState(chargement = false)) }
        }

        // substring = true : le texte contient ces mots (il continue après)
        composeTestRule.onNodeWithText("Pas encore de nuit enregistrée", substring = true).assertIsDisplayed()
    }

    @Test
    fun avecNuits_afficheLeNombreDeNuitsDeLaSemaine() {
        composeTestRule.setContent {
            RonflometreTheme { StatistiquesContenu(etatAvecTroisNuits()) }
        }

        composeTestRule.onNodeWithText("Moyennes de la semaine").assertIsDisplayed()
        composeTestRule.onNodeWithText("Qualité de la semaine").assertIsDisplayed()
    }

    @Test
    fun avecNuits_afficheLaQualiteMoyenneDeLaSemaine() {
        composeTestRule.setContent {
            RonflometreTheme { StatistiquesContenu(etatAvecTroisNuits()) }
        }

        // les cartes sont en bas de la liste : on fait défiler jusqu'à elles
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Qualité moyenne"))

        composeTestRule.onNodeWithText("Qualité moyenne").assertIsDisplayed()
        composeTestRule.onNodeWithText("80 %").assertIsDisplayed()
    }
}