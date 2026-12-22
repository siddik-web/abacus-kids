package com.rockscoder.abacuskids

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.Curriculum
import com.rockscoder.abacuskids.domain.LessonDefinition
import com.rockscoder.abacuskids.domain.LessonProblem
import com.rockscoder.abacuskids.domain.ProblemType
import com.rockscoder.abacuskids.domain.Track
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LearningMapAndLessonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mapShowsTrackAndOpensFirstLesson() {
        val profile = ChildProfile(id = "test-child", name = "Ari", avatar = "🦊")
        val selected = mutableStateOf<LessonDefinition?>(null)
        val firstLesson = Curriculum.forTrack(Track.JUNIOR).first()

        composeRule.setContent {
            MaterialTheme {
                LearningMapScreen(
                    profile = profile,
                    onTrackChange = {},
                    onLessonSelected = { selected.value = it }
                )
            }
        }

        composeRule.onNodeWithText("🌱 Junior").assertIsDisplayed()
        composeRule.onNodeWithText(firstLesson.title).performClick()
        composeRule.runOnIdle { assertEquals(firstLesson.id, selected.value?.id) }
    }

    @Test
    fun lessonStartsWithInteractiveSorobanInsteadOfNumericField() {
        val lesson = Curriculum.forTrack(Track.JUNIOR).first()
        composeRule.setContent {
            MaterialTheme {
                LessonPlayerScreen(lesson = lesson, onResult = { _, _ -> }, onExit = {})
            }
        }

        composeRule.onNodeWithText(lesson.title).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Start lesson").performClick()
        composeRule.onNodeWithContentDescription("Heaven bead worth 5, ones place, inactive").assertExists()
        composeRule.onNodeWithContentDescription("Check answer").assertIsDisplayed()
    }

    @Test
    fun wrongAnswerCanBeRetriedWithTheBeads() {
        val lesson = Curriculum.forTrack(Track.JUNIOR).first()
        .copy(problems = listOf(LessonProblem(ProblemType.SET, listOf(3))))
        composeRule.setContent {
            MaterialTheme {
                LessonPlayerScreen(lesson = lesson, onResult = { _, _ -> }, onExit = {})
            }
        }

        composeRule.onNodeWithContentDescription("Start lesson").performClick()
        composeRule.onNodeWithContentDescription("Check answer").performClick()
        composeRule.onNodeWithContentDescription("Try again").performClick()
        composeRule.onNodeWithContentDescription("Earth bead 3 worth 1, ones place, inactive").performClick()
        composeRule.onNodeWithContentDescription("Check answer").performClick()
        composeRule.onNodeWithContentDescription("Correct. Next").assertIsDisplayed()
    }
}
