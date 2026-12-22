package com.rockscoder.abacuskids

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rockscoder.abacuskids.domain.Curriculum
import com.rockscoder.abacuskids.domain.ProfileRules

private val ParentNavy = Color(0xFF153C59)
private val ParentTeal = Color(0xFF2B9C91)
private val ParentSand = Color(0xFFFFF8EC)

@Composable
fun ParentDashboardScreen(
    viewModel: ParentDashboardViewModel,
    onExit: () -> Unit,
    onBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var passed by remember { mutableStateOf(false) }
    var challenge by remember { mutableStateOf(ParentGateChallenge.create()) }
    var answer by rememberSaveable { mutableStateOf("") }
    var gateError by rememberSaveable { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    var childName by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var editName by remember(state.active?.id) { mutableStateOf(state.active?.name.orEmpty()) }
    var editAvatar by remember(state.active?.id) { mutableStateOf(state.active?.avatar ?: ProfileRules.avatars.first()) }

    if (!passed) {
        Column(modifier.fillMaxSize().background(ParentSand).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔒", fontSize = 42.sp)
            Text("Grown-ups only", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = ParentNavy)
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(challenge.question, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = ParentNavy)
                    OutlinedTextField(answer, { answer = it.filter(Char::isDigit).take(3) }, label = { Text("Your answer") }, singleLine = true)
                    if (gateError) Text("Not quite. Here is a new question.", color = MaterialTheme.colorScheme.error)
                    Button(onClick = {
                        if (answer.toIntOrNull() == challenge.answer) passed = true
                        else { challenge = ParentGateChallenge.create(); answer = ""; gateError = true }
                    }, enabled = answer.isNotBlank()) { Text("Continue") }
                }
            }
            TextButton(onClick = onExit) { Text("Back") }
        }
        return
    }

    val child = state.active
    val today = java.time.LocalDate.now().toString()
    val todaySeconds = child?.time?.get(today)?.seconds ?: 0
    val streak = child?.let { ProfileRules.visibleStreak(it.streak, today) } ?: 0
    val lessons = child?.let { Curriculum.forTrack(it.track) }.orEmpty()
    val completed = lessons.count { it.id in child?.completed.orEmpty() }
    val progress = if (lessons.isEmpty()) 0f else completed.toFloat() / lessons.size
    val removeId = confirmAction?.takeIf { it.startsWith("remove:") }?.removePrefix("remove:")
    val week = child?.let { ProfileRules.weeklyActivity(it, java.time.LocalDate.now()) }.orEmpty()
    val maxWeekSeconds = week.maxOfOrNull { it.seconds }?.coerceAtLeast(1) ?: 1
    val weakSpots = child?.let(ProfileRules::weakSpots).orEmpty()

    if (showAdd) AlertDialog(
        onDismissRequest = { showAdd = false },
        title = { Text("Add a child") },
        text = { OutlinedTextField(childName, { childName = it.take(20) }, label = { Text("Child's name") }, singleLine = true) },
        confirmButton = { TextButton(enabled = childName.isNotBlank() && state.profiles.size < ProfileRules.MAX_CHILDREN, onClick = { viewModel.add(childName); childName = ""; showAdd = false }) { Text("Add child") } },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
    )
    if (confirmAction != null && removeId == null) AlertDialog(
        onDismissRequest = { confirmAction = null },
        title = { Text("Please confirm") },
        text = { Text(if (confirmAction == "all") "Reset all child profiles and learning progress?" else "Reset this child's stars, lessons and progress?") },
        confirmButton = { TextButton(onClick = { if (confirmAction == "all") viewModel.resetAll() else viewModel.resetChild(); confirmAction = null }) { Text("Yes, continue") } },
        dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Cancel") } }
    )
    if (removeId != null) AlertDialog(
        onDismissRequest = { confirmAction = null }, title = { Text("Remove child?") },
        text = { Text("This permanently removes this child's local progress.") },
        confirmButton = { TextButton(onClick = { viewModel.remove(removeId); confirmAction = null }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Cancel") } }
    )

    Column(modifier.fillMaxSize().background(ParentSand).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("FAMILY CONTROL CENTRE", color = ParentTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.3.sp)
                Text("Parent dashboard", color = ParentNavy, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            }
            TextButton(onClick = onExit) { Text("Done") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.notice?.let { Text(it, color = ParentTeal) }
        ParentCard("Learning at a glance") {
            Text("${child?.avatar.orEmpty()} ${child?.name ?: "Explorer"}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ParentNavy)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = ParentTeal)
            Text("$completed of ${lessons.size} ${child?.track?.name?.lowercase() ?: "junior"} lessons completed")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("⭐ ${child?.starsEarned ?: 0}")
                Text("🔥 $streak day streak")
                Text("⏱ ${todaySeconds / 60} min today")
            }
        }
        ParentCard("Last 7 days") {
            Text("Daily learning time", color = ParentNavy, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().height(124.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.Bottom) {
                week.forEach { day ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Text(if (day.seconds == 0) "–" else "${day.seconds / 60}m", fontSize = 10.sp, color = ParentNavy)
                        Box(Modifier.fillMaxWidth().height(88.dp).background(Color(0xFFF0F4F2), RoundedCornerShape(8.dp)), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth(0.72f).height((day.seconds.toFloat() / maxWeekSeconds * 82f).coerceAtLeast(if (day.seconds > 0) 5f else 0f).dp).background(ParentTeal, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)))
                        }
                        Text(java.time.LocalDate.parse(day.date).dayOfWeek.name.take(1), fontSize = 10.sp, color = ParentNavy)
                    }
                }
            }
            Text("${week.sumOf { it.sessions }} sessions this week", fontSize = 12.sp, color = ParentNavy)
        }
        ParentCard("Areas to practise") {
            if (weakSpots.isEmpty()) {
                Text("No weak areas yet. Keep practising — we’ll highlight topics after at least five answers.", color = ParentNavy)
            } else {
                weakSpots.take(5).forEach { spot ->
                    val lessonTitle = lessons.firstOrNull { it.id == spot.id }?.title
                    val title = lessonTitle ?: if (spot.kind == "practice") spot.id.substringAfter(":").lowercase().replaceFirstChar { it.uppercase() } else spot.id
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(title, modifier = Modifier.weight(1f), color = ParentNavy, fontWeight = FontWeight.SemiBold)
                            Text("${(spot.accuracy * 100).toInt()}%", color = ParentTeal, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(progress = { spot.accuracy.toFloat() }, modifier = Modifier.fillMaxWidth(), color = ParentTeal)
                        Text("${spot.answered} answers · ${spot.kind}", fontSize = 11.sp, color = ParentNavy)
                    }
                }
            }
        }
        ParentCard("Children & profiles", folded = true) {
            state.profiles.forEach { profile ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewModel.select(profile.id) }) { Text("${profile.avatar} ${profile.name}") }
                    if (profile.id == child?.id) Text("Active", color = ParentTeal, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    if (state.profiles.size > 1) TextButton(onClick = { confirmAction = "remove:${profile.id}" }) { Text("Remove") }
                }
            }
            OutlinedButton(onClick = { showAdd = true }, enabled = state.profiles.size < ProfileRules.MAX_CHILDREN) { Text("Add child") }
            OutlinedTextField(editName, { editName = it.take(20) }, label = { Text("Child name") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ProfileRules.avatars.forEach { avatar ->
                    TextButton(onClick = { editAvatar = avatar }) { Text(if (editAvatar == avatar) "✓$avatar" else avatar) }
                }
            }
            Button(onClick = { viewModel.rename(editName, editAvatar) }) { Text("Save profile") }
            Text("${state.profiles.size} of ${ProfileRules.MAX_CHILDREN} profiles used")
        }
        ParentCard("Daily time limit") {
            var expanded by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { expanded = true }) { Text(child?.dailyLimitMin?.let { "$it minutes per day" } ?: "No limit") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("No limit") }, onClick = { viewModel.setDailyLimit(null); expanded = false })
                    ProfileRules.limitOptions.forEach { mins ->
                        DropdownMenuItem(text = { Text("$mins minutes") }, onClick = { viewModel.setDailyLimit(mins); expanded = false })
                    }
                }
            }
        }
        ParentCard("Lesson access · ${child?.track?.name?.lowercase() ?: "junior"}", folded = true) {
            OutlinedButton(onClick = viewModel::unlockAll) { Text("Unlock all lessons") }
            lessons.forEach { lesson ->
                val override = lesson.id in child?.unlockedOverride.orEmpty()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = override, onCheckedChange = { viewModel.toggleUnlock(lesson.id) })
                    Column(Modifier.weight(1f)) {
                        Text(lesson.title, color = ParentNavy, fontWeight = FontWeight.SemiBold)
                        Text(if (lesson.id in child?.completed.orEmpty()) "Completed" else if (override) "Parent unlocked" else "Standard access")
                    }
                }
            }
        }
        ParentCard("Sound & accessibility", folded = true) {
            SettingRow("Sounds", state.settings.sound, viewModel::setSound)
            SettingRow("Spoken instructions", state.settings.voice, viewModel::setVoice)
            SettingRow("Reduce motion", state.settings.reduceMotion, viewModel::setReduceMotion)
            Text("Voice selection")
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf("Kore", "Puck", "Zephyr", "Aoede").forEach { name ->
                    TextButton(enabled = state.settings.voice && state.settings.sound, onClick = { viewModel.setVoiceName(name) }) {
                        Text(if (state.settings.voiceName == name) "✓ $name" else name)
                    }
                }
            }
        }
        ParentCard("Backup & data", folded = true) {
            Button(onClick = onBackup) { Text("Backup, restore & reset tools") }
            OutlinedButton(onClick = { confirmAction = "child" }) { Text("Reset this child's progress") }
            OutlinedButton(onClick = { confirmAction = "all" }) { Text("Reset all profiles") }
        }
    }
}

@Composable
private fun ParentCard(title: String, folded: Boolean = false, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(!folded) }
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth().clickable(enabled = folded) { open = !open }) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = ParentNavy, modifier = Modifier.weight(1f))
                if (folded) Text(if (open) "\u25B2" else "\u25BC", color = ParentTeal)
            }
            if (open) content()
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
