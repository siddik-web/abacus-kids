package com.rockscoder.abacuskids

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

/**
 * Initial shell smoke test only. Feature behavior tests will be added alongside
 * the corresponding native domain and screen implementations.
 */
class AdventureHomeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun adventureHomeShowsPrimaryLearningEntryPoints() {
        composeRule.onNodeWithText("Hello, Explorer!").assertIsDisplayed()
        composeRule.onNodeWithText("TODAY'S QUEST").assertIsDisplayed()
        composeRule.onNodeWithText("Continue learning").assertIsDisplayed()
        composeRule.onNodeWithText("Your learning trail").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertIsDisplayed()
        composeRule.onNodeWithText("Explore").assertIsDisplayed()
        composeRule.onNodeWithText("Rewards").assertIsDisplayed()
        composeRule.onNodeWithText("Parents").assertIsDisplayed()
    }
}
