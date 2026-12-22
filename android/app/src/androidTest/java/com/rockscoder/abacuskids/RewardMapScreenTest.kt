package com.rockscoder.abacuskids

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.rockscoder.abacuskids.domain.ChildProfile
import org.junit.Rule
import org.junit.Test

class RewardMapScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsInitialStopAndNextDiscovery() {
        composeRule.setContent {
            MaterialTheme {
                RewardMapScreen(ChildProfile(id = "reward-kid", name = "Ari", avatar = "🦊"))
            }
        }
        composeRule.onNodeWithContentDescription("Sandy Beach, discovered").assertExists()
        composeRule.onNodeWithContentDescription("Next: Shiny Shell, 3 more stars").assertExists()
    }

    @Test
    fun unlocksStopsAtOriginalCumulativeThresholds() {
        composeRule.setContent {
            MaterialTheme {
                RewardMapScreen(ChildProfile(id = "reward-kid", name = "Ari", avatar = "🦊", starsEarned = 8))
            }
        }
        composeRule.onNodeWithContentDescription("Crabby Cove, discovered").assertExists()
        composeRule.onNodeWithContentDescription("Next: Fish Reef, 7 more stars").assertExists()
    }

    @Test
    fun showsTreasureCompleteAtFinalThreshold() {
        composeRule.setContent {
            MaterialTheme {
                RewardMapScreen(ChildProfile(id = "reward-kid", name = "Ari", avatar = "🦊", starsEarned = 150))
            }
        }
        composeRule.onNodeWithContentDescription("Treasure Island discovered! You found every island reward.").assertIsDisplayed()
    }
}
