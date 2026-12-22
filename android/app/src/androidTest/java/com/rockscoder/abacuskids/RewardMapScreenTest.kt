package com.rockscoder.abacuskids

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertExists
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
        composeRule.onNodeWithText("Sandy Beach").assertExists()
        composeRule.onNodeWithText("Shiny Shell").assertExists()
        composeRule.onNodeWithText("3 more stars to reach this stop").assertIsDisplayed()
    }

    @Test
    fun unlocksStopsAtOriginalCumulativeThresholds() {
        composeRule.setContent {
            MaterialTheme {
                RewardMapScreen(ChildProfile(id = "reward-kid", name = "Ari", avatar = "🦊", starsEarned = 8))
            }
        }
        composeRule.onNodeWithText("Crabby Cove").assertExists()
        composeRule.onNodeWithText("7 more stars to reach this stop").assertIsDisplayed()
        composeRule.onNodeWithText("Fish Reef").assertExists()
    }

    @Test
    fun showsTreasureCompleteAtFinalThreshold() {
        composeRule.setContent {
            MaterialTheme {
                RewardMapScreen(ChildProfile(id = "reward-kid", name = "Ari", avatar = "🦊", starsEarned = 150))
            }
        }
        composeRule.onNodeWithText("Treasure Island discovered! You found every island reward.").assertIsDisplayed()
    }
}
