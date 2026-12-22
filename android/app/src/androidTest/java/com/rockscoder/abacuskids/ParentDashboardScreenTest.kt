package com.rockscoder.abacuskids

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class ParentDashboardScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun parentDashboardRequiresGateAndShowsSafetyAndProgressSections() {
        composeRule.onNodeWithText("Parents").performClick()

        composeRule.onNodeWithText("Grown-ups only").assertIsDisplayed()
        composeRule.onNodeWithText("FAMILY CONTROL CENTRE").assertDoesNotExist()

        // A wrong answer must keep the dashboard locked and issue a fresh question.
        val firstQuestion = composeRule.onNode(hasText("What is", substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        val firstNumbers = Regex("""What is (\d+) × (\d+)\?""").find(firstQuestion)!!.destructured
        val wrongAnswer = firstNumbers.component1().toInt() * firstNumbers.component2().toInt() + 1
        composeRule.onNodeWithText("Your answer").performTextInput(wrongAnswer.toString())
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Not quite. Here is a new question.").assertIsDisplayed()
        composeRule.onNodeWithText("FAMILY CONTROL CENTRE").assertDoesNotExist()

        // The newly generated challenge must be answered before parent controls appear.
        composeRule.onNodeWithText("Your answer").performTextInput("")
        val nextQuestion = composeRule.onNode(hasText("What is", substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.Text].first().text
        val nextNumbers = Regex("""What is (\d+) × (\d+)\?""").find(nextQuestion)!!.destructured
        val correctAnswer = nextNumbers.component1().toInt() * nextNumbers.component2().toInt()
        composeRule.onNodeWithText("Your answer").performTextInput(correctAnswer.toString())
        composeRule.onNodeWithText("Continue").performClick()

        composeRule.onNodeWithText("FAMILY CONTROL CENTRE").assertIsDisplayed()
        composeRule.onNodeWithText("Parent dashboard").assertIsDisplayed()
        composeRule.onNodeWithText("Last 7 days").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Areas to practise").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Daily time limit").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Backup & data").performScrollTo().assertIsDisplayed()
    }
}
