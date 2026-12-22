package com.rockscoder.abacuskids

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class SorobanBoardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun accessibleHeavenAndEarthControlsUpdateDisplayedNumber() {
        val value = mutableLongStateOf(0L)
        composeRule.setContent {
            MaterialTheme {
                SorobanBoard(rods = 1, value = value.longValue, onValueChange = { value.longValue = it })
            }
        }

        composeRule.onNodeWithContentDescription("Heaven bead worth 5, ones place, inactive").performClick()
        composeRule.onNodeWithText("5").assertExists()

        composeRule.onNodeWithContentDescription("Earth bead 2 worth 1, ones place, inactive").performClick()
        composeRule.onNodeWithText("7").assertExists()
    }

    @Test
    fun disabledBoardKeepsBeadControlsNonInteractive() {
        composeRule.setContent {
            MaterialTheme {
                SorobanBoard(rods = 2, value = 12L, onValueChange = {}, enabled = false)
            }
        }
        composeRule.onNodeWithContentDescription("Heaven bead worth 5, tens place, inactive").assertIsNotEnabled()
    }

    @Test
    fun tappingTheTensRodAppliesPlaceValue() {
        val value = mutableLongStateOf(0L)
        composeRule.setContent {
            MaterialTheme {
                SorobanBoard(rods = 2, value = value.longValue, onValueChange = { value.longValue = it })
            }
        }
        composeRule.onNodeWithContentDescription("Heaven bead worth 5, tens place, inactive").performClick()
        composeRule.onNodeWithText("50").assertExists()
    }
    @Test
    fun mentalDisplayCanHideTheNumericReadoutAndDisableGhostBeads() {
        composeRule.setContent {
            MaterialTheme {
                SorobanBoard(
                    rods = 2,
                    value = 42L,
                    onValueChange = {},
                    enabled = false,
                    beadOpacity = 0.12f,
                    hideBeads = true,
                    showValue = false
                )
            }
        }
        composeRule.onNodeWithText("CURRENT NUMBER").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Heaven bead worth 5, tens place, inactive").assertIsNotEnabled()
    }

}
