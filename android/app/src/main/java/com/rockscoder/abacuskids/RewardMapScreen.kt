package com.rockscoder.abacuskids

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
        modifier.fillMaxSize().background(Color(0xFFFFF8EC)).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("YOUR TREASURE JOURNEY", color = Color(0xFF2B9C91), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
        Text("Every star tells a story!", color = Color(0xFF153C59), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
        Text("Keep learning and practising to discover new places around the island.", color = Color(0xFF688092))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RewardStat("⭐ $earned", "Stars collected", UiModifier.weight(1f))
            RewardStat("🔥 $streak", "Day streak", UiModifier.weight(1f))
            RewardStat("🏆 ${profile.streak.best}", "Best streak", UiModifier.weight(1f))
        }
        if (next != null) {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF153C59))) {
                Column(UiModifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("YOUR NEXT DISCOVERY", color = Color(0xFFFFD68A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${next.icon} ${next.name}", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${next.stars - earned} more ${if (next.stars - earned == 1) "star" else "stars"} to reach this stop", color = Color(0xFFD5E8EE))
                    LinearProgressIndicator(progress = { progress }, modifier = UiModifier.fillMaxWidth(), color = Color(0xFFFFD68A), trackColor = Color(0xFF41647A))
                    Text("$reached of ${islandStops.size} treasures discovered", color = Color(0xFFD5E8EE), fontSize = 12.sp)
                }
            }
        } else {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFE5F4EF))) {
                Text("👑 Treasure Island discovered! You found every island reward.", modifier = UiModifier.padding(18.dp), color = Color(0xFF153C59), fontWeight = FontWeight.Bold)
            }
        }
        Text("Island treasure collection", color = Color(0xFF153C59), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            islandStops.forEach { stop ->
                val unlocked = earned >= stop.stars
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = if (unlocked) Color.White else Color(0xFFF0EEE9))
                ) {
                    Row(UiModifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (unlocked) stop.icon else "🔒", fontSize = 25.sp)
                        Spacer(UiModifier.width(8.dp))
                        Column(UiModifier.weight(1f)) {
                            Text(if (unlocked) stop.name else "Mystery treasure", color = Color(0xFF153C59), fontWeight = FontWeight.Bold)
                            Text(if (unlocked) "Discovered ✓" else "${stop.stars} ⭐ needed", color = Color(0xFF688092), fontSize = 12.sp)
                        }
                        if (unlocked) Text("✓", color = Color(0xFF2B9C91), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardStat(value: String, label: String, modifier: UiModifier = UiModifier) {
    Card(modifier, shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(UiModifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(value, color = Color(0xFF153C59), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Color(0xFF688092), fontSize = 10.sp)
        }
    }
}
