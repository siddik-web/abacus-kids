package com.rockscoder.abacuskids

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.rockscoder.abacuskids.domain.ChildProfile
import org.junit.Rule
import org.junit.Test

class PracticeWorldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val profile = ChildProfile(id = "practice-child", name = "Ari", avatar = "🦊")

    @Test
    fun practiceWorldListsAllFourModes() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Flash numbers").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Rhythm challenge").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Listening challenge").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mental arithmetic").assertIsDisplayed()
    }

    @Test
    fun flashModeStartsTimedQuestionWithSorobanAnswer() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Flash numbers").performClick()
        composeRule.onNodeWithContentDescription("Flash").assertExists()
        composeRule.onNodeWithContentDescription("Check answer").assertExists()
        composeRule.onNodeWithContentDescription("Pause").assertExists()
        composeRule.onNodeWithContentDescription("Finish").assertExists()
    }

    @Test
    fun rhythmModeShowsConfiguredTempoAndBeatCount() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Rhythm challenge").performClick()
        composeRule.onNodeWithContentDescription("Follow the rhythm", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("50 BPM", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("8 beats", substring = true).assertExists()
        composeRule.onNodeWithContentDescription("Pause").assertExists()
    }

    @Test
    fun mentalModeStartsAtFirstStageAndShowsAnswerFlow() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Mental arithmetic").performClick()
        composeRule.onNodeWithContentDescription("Stage 1 / 4").assertExists()
        composeRule.onNodeWithContentDescription("Check answer").assertExists()
    }


    @Test
    fun activePracticeSessionRestoresAfterSavedStateRecreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Flash numbers").performClick()
        composeRule.onNodeWithContentDescription("Pause").performClick()
        composeRule.onNodeWithContentDescription("Resume practice").assertExists()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("Flash").assertExists()
        composeRule.onNodeWithContentDescription("Resume practice").assertExists()
    }

    @Test
    fun finishingPracticeSavesOneResultAndReturnsToModeSelection() {
        var finishCount = 0
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(
                    profile = profile,
                    onBack = {},
                    onFinish = { _, _ -> finishCount += 1 }
                )
            }
        }
        composeRule.onNodeWithContentDescription("Flash numbers").performClick()
        composeRule.onNodeWithContentDescription("Finish").performClick()
        composeRule.onNodeWithContentDescription("Save result").performClick()

        composeRule.runOnIdle { org.junit.Assert.assertEquals(1, finishCount) }
        composeRule.onNodeWithContentDescription("Flash numbers").assertExists()
    }

    @Test
    fun listeningModeProvidesReplayAndAnswerControl() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithContentDescription("Listening challenge").performClick()
        composeRule.onNodeWithContentDescription("Replay spoken sequence").assertExists()
        composeRule.onNodeWithContentDescription("Check answer").assertExists()
    }
}
