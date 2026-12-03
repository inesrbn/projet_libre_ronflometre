package com.example.ronflometre.ui.screens.profil

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ronflometre.ui.screens.statistiques.ResumeNuit
import com.example.ronflometre.ui.screens.statistiques.StatistiquesUiState
import com.example.ronflometre.ui.theme.RonflometreTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Tests d'interface Compose de l'écran Profil (ProfilContenu, stateless)
@RunWith(AndroidJUnit4::class)
class ProfilTests {

    // la "règle" qui affiche nos composables et permet de les manipuler
    @get:Rule
    val composeTestRule = createComposeRule()

    // fausses nuits de qualités 90, 70 et 80 (moyenne : 80 %)
    private val troisNuits = StatistiquesUiState(
        chargement = false,
        nuits = listOf(90, 70, 80).map { q ->
            ResumeNuit(
                debut = 0L, dureeMs = 8 * 3_600_000L, ronflementMs = 0L,
                qualite = q, taux = 0.0, coucherMinutes = 23 * 60, reveilMinutes = 7 * 60
            )
        }
    )

    @Test
    fun sansNuit_boutonEffacerEstDesactive() {
        // Arrange : aucune nuit
        composeTestRule.setContent {
            RonflometreTheme {
                ProfilContenu(uiState = StatistiquesUiState(chargement = false), onEffacer = {})
            }
        }

        // Assert : rien à effacer, donc le bouton est grisé
        composeTestRule.onNodeWithText("Effacer mes nuits").assertIsNotEnabled()
    }

    @Test
    fun avecNuits_afficheNombreEtQualiteMoyenne() {
        composeTestRule.setContent {
            RonflometreTheme { ProfilContenu(uiState = troisNuits, onEffacer = {}) }
        }

        composeTestRule.onNodeWithText("Nuits enregistrées").assertIsDisplayed()
        composeTestRule.onNodeWithText("3").assertIsDisplayed()
        composeTestRule.onNodeWithText("80 %").assertIsDisplayed()
        composeTestRule.onNodeWithText("Effacer mes nuits").assertIsEnabled()
    }

    @Test
    fun clicEffacer_ouvreLaConfirmation() {
        composeTestRule.setContent {
            RonflometreTheme { ProfilContenu(uiState = troisNuits, onEffacer = {}) }
        }

        // Act : trouver -> agir
        composeTestRule.onNodeWithText("Effacer mes nuits").performClick()

        // Assert : vérifier
        composeTestRule.onNodeWithText("Effacer toutes les nuits ?").assertIsDisplayed()
    }

    @Test
    fun confirmationAnnuler_nEffacePas() {
        // Arrange : on retient si onEffacer a été appelé
        var aEteEfface = false
        composeTestRule.setContent {
            RonflometreTheme { ProfilContenu(uiState = troisNuits, onEffacer = { aEteEfface = true }) }
        }

        // Act
        composeTestRule.onNodeWithText("Effacer mes nuits").performClick()
        composeTestRule.onNodeWithText("Annuler").performClick()

        // Assert : la fenêtre est fermée et rien n'a été effacé
        composeTestRule.onNodeWithText("Effacer toutes les nuits ?").assertDoesNotExist()
        assertFalse(aEteEfface)
    }

    @Test
    fun confirmationEffacer_appelleOnEffacer() {
        var aEteEfface = false
        composeTestRule.setContent {
            RonflometreTheme { ProfilContenu(uiState = troisNuits, onEffacer = { aEteEfface = true }) }
        }

        composeTestRule.onNodeWithText("Effacer mes nuits").performClick()
        // "Effacer" tout court = le bouton de la fenêtre (le texte doit être exactement celui-là)
        composeTestRule.onNodeWithText("Effacer").performClick()

        assertTrue(aEteEfface)
    }
}