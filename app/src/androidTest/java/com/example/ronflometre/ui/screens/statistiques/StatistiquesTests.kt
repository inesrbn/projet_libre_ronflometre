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

    @Test
    fun sansNuit_afficheLeMessage() {
        composeTestRule.setContent {
            RonflometreTheme { StatistiquesContenu(StatistiquesUiState(chargement = false)) }
        }

        // substring = true : le texte contient ces mots (il continue après)
        composeTestRule.onNodeWithText("Pas encore de nuit enregistrée", substring = true).assertIsDisplayed()
    }

    @Test
    fun avecNuits_afficheLeNombreDeNuits() {
        composeTestRule.setContent {
            RonflometreTheme {
                StatistiquesContenu(StatistiquesUiState(false, listOf(nuit(90), nuit(70), nuit(80))))
            }
        }

        composeTestRule.onNodeWithText("Moyennes sur 3 nuit(s)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Qualité des dernières nuits").assertIsDisplayed()
    }

    @Test
    fun avecNuits_afficheLaQualiteMoyenne() {
        composeTestRule.setContent {
            RonflometreTheme {
                StatistiquesContenu(StatistiquesUiState(false, listOf(nuit(90), nuit(70), nuit(80))))
            }
        }

        // les cartes sont en bas de la liste : on fait défiler jusqu'à elles
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Qualité moyenne"))

        composeTestRule.onNodeWithText("Qualité moyenne").assertIsDisplayed()
        composeTestRule.onNodeWithText("80 %").assertIsDisplayed()
    }
}