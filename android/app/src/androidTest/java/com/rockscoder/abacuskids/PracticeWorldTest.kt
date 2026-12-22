package com.rockscoder.abacuskids

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertExists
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
        composeRule.onNodeWithText("⚡ Flash numbers").assertIsDisplayed()
        composeRule.onNodeWithText("🥁 Rhythm challenge").assertIsDisplayed()
        composeRule.onNodeWithText("🎧 Listening challenge").assertIsDisplayed()
        composeRule.onNodeWithText("🧠 Mental arithmetic").assertIsDisplayed()
    }

    @Test
    fun flashModeStartsTimedQuestionWithSorobanAnswer() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("⚡ Flash numbers").performClick()
        composeRule.onNodeWithText("Flash").assertExists()
        composeRule.onNodeWithText("Check answer  ✓").assertExists()
        composeRule.onNodeWithText("Pause").assertExists()
        composeRule.onNodeWithText("Finish").assertExists()
    }

    @Test
    fun rhythmModeShowsConfiguredTempoAndBeatCount() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("🥁 Rhythm challenge").performClick()
        composeRule.onNodeWithText("Rhythm", substring = true).assertExists()
        composeRule.onNodeWithText("50 BPM").assertExists()
        composeRule.onNodeWithText("8 beats").assertExists()
        composeRule.onNodeWithText("Pause").assertExists()
    }

    @Test
    fun mentalModeStartsAtFirstStageAndShowsAnswerFlow() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("🧠 Mental arithmetic").performClick()
        composeRule.onNodeWithText("Mental arithmetic").assertExists()
        composeRule.onNodeWithText("Stage 1 / 4").assertExists()
        composeRule.onNodeWithText("Check answer  ✓").assertExists()
    }


    @Test
    fun activePracticeSessionRestoresAfterSavedStateRecreation() {
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("⚡ Flash numbers").performClick()
        composeRule.onNodeWithText("Pause").performClick()
        composeRule.onNodeWithText("Resume practice").assertExists()

        restorationTester.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Flash").assertExists()
        composeRule.onNodeWithText("Resume practice").assertExists()
        composeRule.onNodeWithText("Check answer  ✓").assertExists()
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
        composeRule.onNodeWithText("⚡ Flash numbers").performClick()
        composeRule.onNodeWithText("Finish").performClick()
        composeRule.onNodeWithText("Save result & continue").performClick()

        composeRule.runOnIdle { org.junit.Assert.assertEquals(1, finishCount) }
        composeRule.onNodeWithText("Choose your challenge").assertExists()
    }

    @Test
    fun listeningModeProvidesReplayAndAnswerControl() {
        composeRule.setContent {
            MaterialTheme {
                PracticeWorldScreen(profile = profile, onBack = {}, onFinish = { _, _ -> })
            }
        }
        composeRule.onNodeWithText("🎧 Listening challenge").performClick()
        composeRule.onNodeWithText("Replay spoken sequence").assertExists()
        composeRule.onNodeWithText("Check answer  ✓").assertExists()
    }
}
