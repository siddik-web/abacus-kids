package com.rockscoder.abacuskids

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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

    // Screens with their own BackHandler (lesson, practice) are composed later and take precedence.
    BackHandler(enabled = tab != 0 && tab != 6) { tab = if (state.dailyLimitReached) 6 else 0 }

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
            0 -> HomeDashboard(state, Modifier.padding(padding), { profileDialog = true }, {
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
private fun HomeDashboard(state: AdventureHomeState, modifier: Modifier, onProfile: () -> Unit, onContinue: () -> Unit, onSoroban: () -> Unit) {
    val total = state.trackLessons.size
    Column(
        modifier.fillMaxSize().background(Sand).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFFFE0B7)).clickable(onClick = onProfile).semantics(mergeDescendants = true) { contentDescription = "Choose explorer" }, contentAlignment = Alignment.Center) {
                Text(state.activeProfile?.avatar ?: "\uD83E\uDDD2", fontSize = 30.sp)
            }
            Text(state.activeProfile?.name ?: "Explorer", color = Ocean, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f), maxLines = 1)
            Chip("\u2B50 ${state.activeProfile?.starsEarned ?: 0}", "Stars earned")
            Chip("\uD83D\uDD25 ${state.visibleStreak}", "Daily streak")
        }
        Card(
            onClick = onContinue, enabled = !state.loading, shape = RoundedCornerShape(32.dp),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Continue learning" }
        ) {
            Column(
                Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF1D5873), Ocean, Color(0xFF235B68)))).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(state.nextLesson?.title ?: "\uD83C\uDF89", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Box(Modifier.size(120.dp).clip(CircleShape).background(Color(0xFFFFD68A)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Ocean, modifier = Modifier.size(80.dp))
                }
                Dots(total, state.completedCount, "${state.completedCount} of $total lessons completed", color = Color(0xFFFFD68A))
            }
        }
        Card(
            onClick = onSoroban, shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Open Soroban explorer" }
        ) {
            Text("\uD83E\uDDEE", fontSize = 64.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp))
        }
    }
}

@Composable
private fun DailyRestScreen(onParentAccess: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Sand).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("\uD83C\uDF19", fontSize = 120.sp)
            Text("Break time!", color = Ocean, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            Text("\uD83D\uDE34 \u2192 \u2600\uFE0F", fontSize = 40.sp)
        }
        BigButton("\uD83D\uDD12", "Grown-up access", Muted, onParentAccess)
    }
}
