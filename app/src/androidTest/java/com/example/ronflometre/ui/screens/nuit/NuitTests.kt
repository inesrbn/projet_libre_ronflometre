package com.example.ronflometre.ui.screens.nuit

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ronflometre.ui.theme.RonflometreTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Tests d'interface Compose de l'écran Nuit (NuitContenu, stateless)
@RunWith(AndroidJUnit4::class)
class NuitTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sansPermission_afficheLaCarteAutoriserLeMicro() {
        composeTestRule.setContent {
            RonflometreTheme {
                NuitContenu(
                    aLaPermission = false,
                    estEnEcoute = false,
                    volumeDb = 0f,
                    onDemanderPermission = {},
                    onArreter = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Permission du micro requise").assertIsDisplayed()
        composeTestRule.onNodeWithText("Autoriser le micro").assertIsDisplayed()
    }

    @Test
    fun avecPermission_afficheLeVolumeEtEcouteEnCours() {
        composeTestRule.setContent {
            RonflometreTheme {
                NuitContenu(
                    aLaPermission = true,
                    estEnEcoute = true,
                    volumeDb = 45f,
                    onDemanderPermission = {},
                    onArreter = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Écoute en cours...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Volume").assertIsDisplayed()
        composeTestRule.onNodeWithText("45 dB").assertIsDisplayed()
    }

    @Test
    fun clicSurArreterLaNuit_appelleOnArreter() {
        var arreterAppele = false

        composeTestRule.setContent {
            RonflometreTheme {
                NuitContenu(
                    aLaPermission = true,
                    estEnEcoute = true,
                    volumeDb = 30f,
                    onDemanderPermission = {},
                    onArreter = { arreterAppele = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Arrêter la nuit").performClick()

        assertTrue(arreterAppele)
    }
}
