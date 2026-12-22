package com.rockscoder.abacuskids

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier as UiModifier
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.ProfileRules
import java.time.LocalDate

private data class IslandStop(val id: String, val icon: String, val name: String, val stars: Int)

private val islandStops = listOf(
    IslandStop("start", "🏖️", "Sandy Beach", 0),
    IslandStop("shell", "🐚", "Shiny Shell", 3),
    IslandStop("crab", "🦀", "Crabby Cove", 8),
    IslandStop("fish", "🐠", "Fish Reef", 15),
    IslandStop("boat", "⛵", "Sailboat Bay", 25),
    IslandStop("palm", "🌴", "Palm Jungle", 40),
    IslandStop("dolphin", "🐬", "Dolphin Lagoon", 60),
    IslandStop("volcano", "🌋", "Volcano Peak", 85),
    IslandStop("rainbow", "🌈", "Rainbow Falls", 115),
    IslandStop("treasure", "👑", "Treasure Island", 150)
)

@Composable
fun RewardMapScreen(profile: ChildProfile, modifier: UiModifier = UiModifier) {
    val earned = profile.starsEarned.coerceAtLeast(0)
    val reached = islandStops.count { earned >= it.stars }
    val next = islandStops.firstOrNull { earned < it.stars }
    val lastReached = islandStops[(reached - 1).coerceAtLeast(0)]
    val progress = if (next == null) 1f else
        ((earned - lastReached.stars).toFloat() / (next.stars - lastReached.stars)).coerceIn(0f, 1f)
    val streak = ProfileRules.visibleStreak(profile.streak, LocalDate.now().toString())

    Column(
        modifier.fillMaxSize().background(Color(0xFFFFF8EC)).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Chip("\u2B50 $earned", "$earned stars collected")
            Chip("\uD83D\uDD25 $streak", "$streak day streak")
            Chip("\uD83C\uDFC6 ${profile.streak.best}", "Best streak ${profile.streak.best}")
        }
        val goal = next ?: islandStops.last()
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF153C59))) {
            Column(
                UiModifier.fillMaxWidth().padding(18.dp).semantics(mergeDescendants = true) {
                    contentDescription = if (next == null) "Treasure Island discovered! You found every island reward."
                    else "Next: ${next.name}, ${next.stars - earned} more ${if (next.stars - earned == 1) "star" else "stars"}"
                },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(goal.icon, fontSize = 72.sp)
                Text(if (next == null) "\uD83C\uDF89" else "\u2B50 ${next.stars - earned}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                LinearProgressIndicator(progress = { progress }, modifier = UiModifier.fillMaxWidth().height(12.dp), color = Color(0xFFFFD68A), trackColor = Color(0xFF41647A))
            }
        }
        islandStops.chunked(3).forEach { row ->
            Row(UiModifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { stop ->
                    val unlocked = earned >= stop.stars
                    Column(
                        UiModifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (unlocked) Color.White else Color(0xFFEDEAE2)).padding(vertical = 12.dp)
                            .semantics(mergeDescendants = true) { contentDescription = if (unlocked) "${stop.name}, discovered" else "Locked treasure, ${stop.stars} stars" },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (unlocked) stop.icon else "\uD83D\uDD12", fontSize = 36.sp)
                        Text(if (unlocked) "\u2713" else "\u2B50 ${stop.stars}", color = Color(0xFF2B9C91), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                repeat(3 - row.size) { Spacer(UiModifier.weight(1f)) }
            }
        }
    }
}
