package com.example.ronflometre.ui.screens.journal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ronflometre.data.Nuit
import com.example.ronflometre.ui.theme.RonflometreTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Tests d'interface Compose de l'écran Journal (JournalContenu, stateless)
@RunWith(AndroidJUnit4::class)
class JournalTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    // une nuit de 8 h, sans aucun son -> qualité 100 %
    private val nuitCalme = JournalUiState(
        chargement = false,
        nuit = Nuit(id = 1, debut = 1_763_850_000_000L, fin = 1_763_850_000_000L + 8 * 3_600_000L),
        evenements = emptyList()
    )

    @Test
    fun sansNuit_boutonDemo_appelleOnCreerDemo() {
        // Arrange
        var demoCreee = false
        composeTestRule.setContent {
            RonflometreTheme {
                JournalContenu(uiState = JournalUiState(chargement = false), onCreerDemo = { demoCreee = true })
            }
        }

        // Act
        composeTestRule.onNodeWithText("Créer une nuit de démo").performClick()

        // Assert
        assertTrue(demoCreee)
    }

    @Test
    fun avecNuit_afficheLaQualiteEtLesCartes() {
        composeTestRule.setContent {
            RonflometreTheme { JournalContenu(uiState = nuitCalme, onCreerDemo = {}) }
        }

        composeTestRule.onNodeWithText("100 %").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coucher").assertIsDisplayed()
    }

    @Test
    fun avecNuit_laCourbeEstAffichee() {
        composeTestRule.setContent {
            RonflometreTheme { JournalContenu(uiState = nuitCalme, onCreerDemo = {}) }
        }

        // la courbe n'a pas de texte : on la retrouve par son testTag
        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("courbeNuit"))
        composeTestRule.onNodeWithTag("courbeNuit").assertIsDisplayed()
    }

    @Test
    fun nuitSansSon_afficheAucunSon() {
        composeTestRule.setContent {
            RonflometreTheme { JournalContenu(uiState = nuitCalme, onCreerDemo = {}) }
        }

        composeTestRule.onNode(hasScrollAction()).performScrollToNode(hasText("Aucun son détecté cette nuit."))
        composeTestRule.onNodeWithText("Aucun son détecté cette nuit.").assertIsDisplayed()
    }
}