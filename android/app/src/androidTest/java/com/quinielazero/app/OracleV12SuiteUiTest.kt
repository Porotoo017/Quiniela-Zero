package com.quinielazero.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.quinielazero.app.v12.ui.components.ConfidenceBadge
import com.quinielazero.app.v12.ui.components.RankingCard
import com.quinielazero.app.v12.ui.components.ScoreBar
import com.quinielazero.app.v12.ui.components.StatCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OracleV12SuiteUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun confidenceBadgeAndScoreBarExposeAccessibleLabels() {
        composeRule.setContent {
            MaterialTheme {
                ConfidenceBadge(confianza = "Alta")
                ScoreBar(score100 = 72.5)
            }
        }
        composeRule.onNodeWithText("Confianza: Alta").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Score 72.5 de 100").assertIsDisplayed()
    }

    @Test
    fun rankingCardRendersMethodsAndHandlesClick() {
        var clicked = ""
        composeRule.setContent {
            MaterialTheme {
                RankingCard(
                    etiquetaNumero = "#1 · 347",
                    score100 = 81.2,
                    confianza = "Media",
                    metodos = listOf("Frecuencia", "Markov"),
                    onMetodoClick = { clicked = it }
                )
            }
        }
        composeRule.onNodeWithText("#1 · 347").assertIsDisplayed()
        composeRule.onNodeWithText("Markov").performClick()
        assertEquals("Markov", clicked)
    }

    @Test
    fun statCardDisplaysTitleAndValue() {
        composeRule.setContent {
            MaterialTheme {
                StatCard(titulo = "Top-5 global", valor = "50.1%", subtitulo = "vs 50.0% azar")
            }
        }
        composeRule.onNodeWithText("Top-5 global").assertIsDisplayed()
        composeRule.onNodeWithText("50.1%").assertIsDisplayed()
    }
}
