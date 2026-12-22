package com.rockscoder.abacuskids

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val Ocean = Color(0xFF153C59)
private val Teal = Color(0xFF2B9C91)
private val Coral = Color(0xFFFF866D)
private val Sand = Color(0xFFFFF8EC)
private val Muted = Color(0xFF688092)

class MainActivity : ComponentActivity() {
    private val homeViewModel by lazy {
        ViewModelProvider(this, AdventureHomeViewModel.Factory((application as AbacusKidsApplication).container))
            .get(AdventureHomeViewModel::class.java)
    }
    private val parentViewModel by lazy {
        ViewModelProvider(this, ParentDashboardViewModel.Factory((application as AbacusKidsApplication).container))
            .get(ParentDashboardViewModel::class.java)
    }
    private val practiceViewModel by lazy {
        ViewModelProvider(this, PracticeViewModelFactory((application as AbacusKidsApplication).container))
            .get(PracticeViewModel::class.java)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = Teal, secondary = Coral, background = Sand, surface = Color.White)) {
                AdventureHome(homeViewModel, practiceViewModel, parentViewModel)
            }
        }
    }
}

@Composable
private fun AdventureHome(viewModel: AdventureHomeViewModel, practiceViewModel: PracticeViewModel, parentViewModel: ParentDashboardViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }
    var activeLesson by remember { mutableStateOf<com.rockscoder.abacuskids.domain.LessonDefinition?>(null) }
    var profileDialog by remember { mutableStateOf(false) }
    var createDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    LaunchedEffect(state.activeProfile?.id, state.dailyLimitReached) {
        if (state.dailyLimitReached && tab != 4) {
            activeLesson = null
            tab = 6
        } else if (!state.dailyLimitReached && tab == 6) tab = 0
    }
    val context = androidx.compose.ui.platform.LocalContext.current

    if (createDialog) AlertDialog(
        onDismissRequest = { createDialog = false },
        title = { Text("Add a child") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Create a local profile to keep learning progress separate.")
                OutlinedTextField(newName, { newName = it.take(20) }, label = { Text("Child's name") }, singleLine = true)
                Text("${state.profiles.size} of 6 profiles used", color = Muted)
            }
        },
        confirmButton = {
            TextButton(enabled = newName.isNotBlank() && state.profiles.size < 6, onClick = {
                viewModel.createProfile(newName); newName = ""; createDialog = false
            }) { Text("Create profile") }
        },
        dismissButton = { TextButton(onClick = { createDialog = false }) { Text("Cancel") } }
    )

    state.error?.let { message ->
        AlertDialog(onDismissRequest = viewModel::dismissError, title = { Text("Something went wrong") },
            text = { Text(message) }, confirmButton = { TextButton(onClick = viewModel::dismissError) { Text("OK") } })
    }

    if (profileDialog) AlertDialog(
        onDismissRequest = { profileDialog = false },
        title = { Text("Choose explorer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.profiles.forEach { profile ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (profile.id == state.activeProfile?.id) Color(0xFFE5F4EF) else Color.Transparent)
                            .clickable { viewModel.selectProfile(profile.id); profileDialog = false }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(profile.avatar, fontSize = 23.sp); Spacer(Modifier.width(12.dp))
                        Text(profile.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (profile.id == state.activeProfile?.id) Text("Active", color = Teal)
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = state.profiles.size < 6, onClick = { profileDialog = false; createDialog = true }) { Text("Add child") } },
        dismissButton = { TextButton(onClick = { profileDialog = false }) { Text("Close") } }
    )

    Scaffold(
        containerColor = Sand,
        bottomBar = {
            if (activeLesson == null) NavigationBar(containerColor = Color.White, windowInsets = WindowInsets.navigationBars) {
                val tabs = listOf(Triple("Home", Icons.Rounded.Home, 0), Triple("Explore", Icons.Rounded.Explore, 1), Triple("Practice", Icons.Rounded.PlayArrow, 2), Triple("Rewards", Icons.Rounded.Stars, 3), Triple("Parents", Icons.Rounded.FamilyRestroom, 4))
                tabs.forEach { (label, icon, index) ->
                    NavigationBarItem(selected = tab == index, onClick = {
                        tab = if (state.dailyLimitReached && index != 4) 6 else index
                    }, icon = { Icon(icon, contentDescription = label) }, label = { Text(label) })
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> HomeDashboard(state, Modifier.padding(padding), { profileDialog = true }, { createDialog = true }, {
                if (state.dailyLimitReached) tab = 6 else { tab = 1; activeLesson = state.nextLesson }
            }, { if (state.dailyLimitReached) tab = 6 else tab = 5 })
            1 -> {
                if (activeLesson != null) {
                    LessonPlayerScreen(
                        lesson = activeLesson!!,
                        onResult = { result, elapsed -> viewModel.recordLessonResult(activeLesson!!.id, result, elapsed) },
                        onExit = { activeLesson = null },
                        onTimeSpent = viewModel::recordTimeSpent,
                        remainingAllowedSeconds = state.remainingSeconds,
                        onLimitReached = { activeLesson = null; tab = 6 },
                        modifier = Modifier.padding(padding)
                    )
                } else if (state.activeProfile != null) {
                    LearningMapScreen(
                        profile = state.activeProfile!!,
                        onTrackChange = { track -> activeLesson = null; viewModel.setTrack(track) },
                        onLessonSelected = { activeLesson = it },
                        modifier = Modifier.padding(padding)
                    )
                }
            }
            2 -> state.activeProfile?.let { profile ->
                PracticeWorldScreen(
                    profile = profile,
                    onBack = { tab = 0 },
                    onFinish = { summary, elapsed -> practiceViewModel.record(summary, elapsed) },
                    onTimeSpent = practiceViewModel::recordTimeSpent,
                    remainingAllowedSeconds = state.remainingSeconds,
                    modifier = Modifier.padding(padding)
                )
            }
            3 -> state.activeProfile?.let { profile -> RewardMapScreen(profile = profile, modifier = Modifier.padding(padding)) }
            4 -> ParentDashboardScreen(parentViewModel, onExit = { tab = if (state.dailyLimitReached) 6 else 0 }, onBackup = { context.startActivity(Intent(context, BackupActivity::class.java)) }, modifier = Modifier.padding(padding))
            5 -> SorobanExplorerScreen(onBack = { tab = 0 }, modifier = Modifier.padding(padding))
            6 -> DailyRestScreen(onParentAccess = { tab = 4 }, modifier = Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeDashboard(state: AdventureHomeState, modifier: Modifier, onProfile: () -> Unit, onAdd: () -> Unit, onContinue: () -> Unit, onSoroban: () -> Unit) {
    Column(
        modifier.fillMaxSize().background(Sand).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ADVENTURE ISLAND", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                Text(if (state.loading) "Welcome, Explorer!" else "Hello, ${state.activeProfile?.name ?: "Explorer"}!", color = Ocean, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("Ready for a little number magic?", color = Muted, fontSize = 14.sp)
            }
            Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFFFFE0B7)).clickable(onClick = onProfile), contentAlignment = Alignment.Center) {
                Text(state.activeProfile?.avatar ?: "🧒", fontSize = 27.sp)
            }
        }
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Ocean), elevation = CardDefaults.cardElevation(4.dp)) {
            Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1D5873), Ocean, Color(0xFF235B68)))).padding(22.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("TODAY'S QUEST", color = Color(0xFFFFD68A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(state.nextLesson?.title ?: if (state.loading) "Preparing your adventure…" else "Your learning trail awaits", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(state.nextLesson?.let { "Lesson ${state.completedCount + 1} of ${state.trackLessons.size} · ${state.activeProfile?.track?.name?.lowercase()?.replaceFirstChar { c -> c.uppercase() } ?: "Junior"} track" } ?: "Choose a lesson and begin your number adventure.", color = Color(0xFFD5E8EE), fontSize = 13.sp)
                    Button(onClick = onContinue, enabled = !state.loading, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD68A), contentColor = Ocean), shape = RoundedCornerShape(15.dp)) {
                        Text(if (state.nextLesson == null) "Explore lessons" else "Continue learning"); Spacer(Modifier.width(6.dp)); Icon(Icons.Rounded.PlayArrow, null)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("${state.activeProfile?.starsEarned ?: 0}", "Stars earned", "⭐", Modifier.weight(1f))
            StatCard("${state.visibleStreak} days", "Daily streak", "🔥", Modifier.weight(1f))
        }
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Your learning trail", color = Ocean, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Text("${state.progressPercent}%", color = Teal, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(progress = { state.progressPercent / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Teal, trackColor = Color(0xFFE7EFED))
                Text("${state.completedCount} of ${state.trackLessons.size} lessons completed", color = Muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Today: ${state.todayMinutes} min practiced", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onAdd, enabled = state.profiles.size < 6) { Text("Add child") }
                }
            }
        }
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onSoroban).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🧮", fontSize = 27.sp); Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Soroban explorer", fontWeight = FontWeight.Bold, color = Ocean)
                    Text("Numbers are your superpower", fontSize = 12.sp, color = Muted)
                }
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Open Soroban explorer", tint = Teal)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Coral)
            Spacer(Modifier.width(7.dp)); Text("A little practice every day makes you a number hero.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun Destination(title: String, description: String, modifier: Modifier, onBack: () -> Unit) {
    Column(modifier.fillMaxSize().background(Sand).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Ocean, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp)); Text(description, color = Muted, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(20.dp)); Button(onClick = onBack) { Text("Back to home") }
    }
}

@Composable
private fun StatCard(value: String, label: String, emoji: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(emoji, fontSize = 20.sp); Text(value, color = Ocean, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold); Text(label, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

 
@Composable
private fun DailyRestScreen(onParentAccess: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().background(Sand).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🌙", fontSize = 64.sp)
        Spacer(Modifier.height(18.dp))
        Text("Adventure break time!", color = Ocean, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(10.dp))
        Text("You have reached today's learning time limit. Take a break and come back tomorrow.", color = Muted, fontSize = 15.sp)
        Spacer(Modifier.height(22.dp))
        Button(onClick = onParentAccess, modifier = Modifier.fillMaxWidth()) { Text("Grown-up access") }
    }
}
