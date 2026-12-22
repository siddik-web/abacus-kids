package com.rockscoder.abacuskids

import android.media.MediaPlayer
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rockscoder.abacuskids.domain.ChildProfile
import com.rockscoder.abacuskids.domain.Curriculum
import com.rockscoder.abacuskids.domain.LessonAttempt
import com.rockscoder.abacuskids.domain.LessonDefinition
import com.rockscoder.abacuskids.domain.LessonEngine
import com.rockscoder.abacuskids.domain.LessonSessionResult
import com.rockscoder.abacuskids.domain.HintEngine
import com.rockscoder.abacuskids.domain.HintResult
import com.rockscoder.abacuskids.domain.Track
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

private val MapOcean = Color(0xFF153C59)
private val MapTeal = Color(0xFF2B9C91)
private val MapSand = Color(0xFFFFF8EC)
private val MapMuted = Color(0xFF688092)
private val MapGold = Color(0xFFFFD68A)

@Composable
fun LearningMapScreen(
    profile: ChildProfile,
    onTrackChange: (Track) -> Unit,
    onLessonSelected: (LessonDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    val lessons = Curriculum.forTrack(profile.track)
    val unlocked = LessonEngine.unlockedIds(lessons, profile.completed.toSet()) + profile.unlockedOverride
    val completedCount = lessons.count { it.id in profile.completed }
    val next = lessons.firstOrNull { it.id in unlocked && it.id !in profile.completed }

    Column(
        modifier.fillMaxSize().background(MapSand).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("YOUR LEARNING ISLAND", color = MapTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
            Text("Choose your next adventure", color = MapOcean, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Every stop teaches a new Soroban skill.", color = MapMuted, fontSize = 14.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(selected = profile.track == Track.JUNIOR, onClick = { onTrackChange(Track.JUNIOR) }, label = { Text("🌱 Junior") })
            FilterChip(selected = profile.track == Track.SENIOR, onClick = { onTrackChange(Track.SENIOR) }, label = { Text("🚀 Senior") })
        }
        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MapOcean)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ISLAND PROGRESS", color = MapGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("$completedCount of ${lessons.size} stops explored", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("${completedCount * 100 / lessons.size}%", color = MapGold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                LinearProgressIndicator(
                    progress = { completedCount.toFloat() / lessons.size },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = MapGold,
                    trackColor = Color(0xFF45677A)
                )
                Text(next?.let { "🧭 Next stop: ${it.title}" } ?: "🎉 This track is complete!", color = Color(0xFFD5E8EE), fontSize = 13.sp)
            }
        }
        lessons.forEachIndexed { index, lesson ->
            val isComplete = lesson.id in profile.completed
            val isUnlocked = lesson.id in unlocked
            val isNext = next?.id == lesson.id
            val stars = (profile.stars[lesson.id] ?: 0).coerceIn(0, 3)
            val surface = when {
                isComplete -> Color(0xFFE5F4EF)
                isNext -> Color.White
                else -> Color(0xFFF0EEE8)
            }
            Card(
                modifier = Modifier.fillMaxWidth().clickable(enabled = isUnlocked) { onLessonSelected(lesson) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = surface),
                elevation = CardDefaults.cardElevation(if (isNext) 3.dp else 0.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.size(48.dp).clip(CircleShape)
                            .background(if (isComplete) MapTeal else if (isUnlocked) Color(0xFFFFE6B9) else Color(0xFFE2E0D9)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(if (isComplete) "✓" else if (isUnlocked) "${index + 1}" else "🔒", color = if (isComplete) Color.White else MapOcean, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                    Column(Modifier.weight(1f).padding(start = 13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(lesson.title, color = MapOcean, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            when {
                                isComplete -> "Island explored · Replay lesson"
                                isNext -> "Ready to explore"
                                isUnlocked -> "Opened by a parent"
                                else -> "Complete the previous stop to unlock"
                            },
                            color = MapMuted,
                            fontSize = 11.sp
                        )
                        Text("★".repeat(stars) + "☆".repeat(3 - stars), color = Color(0xFFD99A27), fontSize = 14.sp)
                    }
                    if (isUnlocked) Text(if (isNext) "START" else "OPEN", color = MapTeal, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun LessonPlayerScreen(
    lesson: LessonDefinition,
    onResult: (LessonSessionResult, Int) -> Unit,
    onExit: () -> Unit,
    onTimeSpent: (Int) -> Unit = {},
    remainingAllowedSeconds: Int = Int.MAX_VALUE,
    onLimitReached: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val problems = remember(lesson.id) { LessonEngine.sessionProblems(lesson) }
    val attempts = remember(lesson.id) { mutableStateListOf<LessonAttempt>() }
    var phase by remember(lesson.id) { mutableStateOf("intro") }
    var index by remember(lesson.id) { mutableStateOf(0) }
    var value by remember(lesson.id) { mutableLongStateOf(0L) }
    var showHint by remember(lesson.id) { mutableStateOf(false) }
    var startedAt by remember(lesson.id) { mutableStateOf(0L) }
    val timeTracker = remember(lesson.id) { ForegroundTimeTracker() }
    var sessionElapsedSeconds by remember(lesson.id) { mutableIntStateOf(0) }
    var recordedSeconds by remember(lesson.id) { mutableIntStateOf(0) }
    var sessionLimitSeconds by remember(lesson.id) { mutableIntStateOf(Int.MAX_VALUE) }
    var foreground by remember(lesson.id) { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    var limitHandled by remember(lesson.id) { mutableStateOf(false) }
    var result by remember(lesson.id) { mutableStateOf<LessonSessionResult?>(null) }
    var replayIntro by remember(lesson.id) { mutableIntStateOf(0) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lesson.id, phase, replayIntro, lifecycleOwner) {
        val resource = lessonVoiceResource(lesson.id)
        val player = if (phase == "intro" && replayIntro > 0 && resource != 0) {
            MediaPlayer.create(context, resource)?.apply { start() }
        } else null
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    player?.pause()
                    foreground = false
                    timeTracker.pause(SystemClock.elapsedRealtime())
                    val elapsed = (timeTracker.elapsedMillis(SystemClock.elapsedRealtime()) / 1_000L)
                        .toInt().let { value ->
                            if (sessionLimitSeconds == Int.MAX_VALUE) value else value.coerceAtMost(sessionLimitSeconds)
                        }
                    val unrecorded = (elapsed - recordedSeconds).coerceAtLeast(0)
                    if (unrecorded > 0) {
                        onTimeSpent(unrecorded)
                        recordedSeconds = elapsed
                    }
                    sessionElapsedSeconds = elapsed
                }
                Lifecycle.Event.ON_START -> {
                    foreground = true
                    if (phase == "problem" || phase == "feedback") timeTracker.start(SystemClock.elapsedRealtime())
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player?.release()
        }
    }
    val problem = problems.getOrNull(index)
    val hint = remember(problem, lesson.rods) { problem?.let { HintEngine.buildHint(it, lesson.rods) } }

    fun checkpointTime() {
        val measured = (timeTracker.elapsedMillis(SystemClock.elapsedRealtime()) / 1_000L).toInt()
        val elapsed = if (sessionLimitSeconds == Int.MAX_VALUE) measured else measured.coerceAtMost(sessionLimitSeconds)
        sessionElapsedSeconds = elapsed
        val unrecorded = (elapsed - recordedSeconds).coerceAtLeast(0)
        if (unrecorded > 0) {
            onTimeSpent(unrecorded)
            recordedSeconds = elapsed
        }
    }

    fun leaveLesson() {
        if (phase != "result" && phase != "intro") {
            timeTracker.pause(SystemClock.elapsedRealtime())
            checkpointTime()
        }
        onExit()
    }

    LaunchedEffect(phase, foreground, sessionLimitSeconds) {
        if ((phase == "problem" || phase == "feedback") && foreground) {
            while ((phase == "problem" || phase == "feedback") && foreground) {
                delay(250)
                val elapsed = (timeTracker.elapsedMillis(SystemClock.elapsedRealtime()) / 1_000L).toInt()
                sessionElapsedSeconds = elapsed
                if (sessionLimitSeconds != Int.MAX_VALUE && elapsed >= sessionLimitSeconds) {
                    timeTracker.pause(SystemClock.elapsedRealtime())
                    checkpointTime()
                    if (!limitHandled) {
                        limitHandled = true
                        phase = "limit"
                        onLimitReached()
                    }
                    break
                }
                if (elapsed - recordedSeconds >= 10) checkpointTime()
            }
        }
    }

    fun begin() {
        attempts.clear()
        index = 0
        value = problems.firstOrNull()?.let { LessonEngine.startValue(it).toLong() } ?: 0L
        showHint = false
        startedAt = System.currentTimeMillis()
        timeTracker.reset(SystemClock.elapsedRealtime(), foreground)
        sessionElapsedSeconds = 0
        recordedSeconds = 0
        sessionLimitSeconds = remainingAllowedSeconds.coerceAtLeast(0)
        limitHandled = false
        phase = "problem"
    }

    fun checkAnswer() {
        val current = problem ?: return
        attempts.add(LessonAttempt(LessonEngine.isCorrect(current, value), ((System.currentTimeMillis() - startedAt).coerceAtLeast(0L)) / 1000.0))
        phase = "feedback"
    }

    fun advance() {
        if (index + 1 < problems.size) {
            index += 1
            val nextProblem = problems[index]
            value = LessonEngine.startValue(nextProblem).toLong()
            showHint = false
            startedAt = System.currentTimeMillis()
            phase = "problem"
        } else {
            timeTracker.pause(SystemClock.elapsedRealtime())
            val elapsed = (timeTracker.elapsedMillis(SystemClock.elapsedRealtime()) / 1_000L).toInt()
            sessionElapsedSeconds = elapsed
            val unrecorded = (elapsed - recordedSeconds).coerceAtLeast(0)
            val completed = LessonEngine.evaluateSession(lesson, attempts)
            result = completed
            onResult(completed, unrecorded)
            recordedSeconds = elapsed
            phase = "result"
        }
    }

    Column(
        modifier.fillMaxSize().background(MapSand).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = ::leaveLesson) { Text("← Exit lesson") }
            Spacer(Modifier.weight(1f))
            Text("LESSON", color = MapTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
        }
        when (phase) {
            "intro" -> {
                Text("🧭", fontSize = 54.sp)
                Text(lesson.title, color = MapOcean, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(lesson.introVoice, color = MapMuted, fontSize = 16.sp, textAlign = TextAlign.Center)
                TextButton(onClick = { replayIntro += 1 }) { Text("🔊 Play lesson voice") }
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your mission", color = MapOcean, fontWeight = FontWeight.Bold)
                        Text("${lesson.mastery.correct} correct answers out of ${lesson.mastery.of} to master this lesson.", color = MapMuted)
                        Text("You can take your time. Let's learn one step at a time.", color = MapMuted, fontSize = 13.sp)
                    }
                }
                Button(onClick = ::begin, modifier = Modifier.fillMaxWidth()) { Text("Start lesson  →") }
                TextButton(onClick = ::leaveLesson) { Text("Back to learning map") }
            }
            "problem", "feedback" -> {
                LinearProgressIndicator(
                    progress = { index.toFloat() / problems.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
                Text("QUESTION ${index + 1} OF ${problems.size}", color = MapTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(problem?.let { LessonEngine.problemText(it) + if (it.type.name == "SET") "" else " = ?" } ?: "", color = MapOcean, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(
                    if (problem?.type?.name == "SET") "Move the beads to show this number." else "Use the beads to work it out.",
                    color = MapMuted,
                    textAlign = TextAlign.Center
                )
                if (showHint) {
                    if (hint != null) {
                        HintGuideScreen(hint = hint, rods = lesson.rods, onClose = { showHint = false })
                    } else {
                        Text(
                            when (problem?.hint) {
                                "use-heaven-bead" -> "Not enough bottom beads? Use the top bead, then take some bottom beads away."
                                "give-back-heaven" -> "Push the top bead away, then add the friend beads at the bottom."
                                "carry-to-tens" -> "Add one bead on the tens rod, then take the friend away on the ones rod."
                                "borrow-from-tens" -> "Take one bead from the tens rod, then add the friend on the ones rod."
                                else -> "Look at the beads carefully and try one move at a time."
                            },
                            color = MapOcean
                        )
                    }
                } else {
                    SorobanBoard(
                        rods = lesson.rods,
                        value = value,
                        onValueChange = { if (phase == "problem") value = it },
                        enabled = phase == "problem",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (phase == "problem") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (hint != null || problem?.hint != null) {
                            TextButton(onClick = { showHint = !showHint }) { Text(if (showHint) "Hide hint" else "💡 Hint") }
                        }
                        Button(onClick = ::checkAnswer, modifier = Modifier.weight(1f)) { Text("Check answer  ✓") }
                    }
                } else {
                    val last = attempts.lastOrNull()
                    val correctAnswer = problem?.let { LessonEngine.expectedAnswer(it).toLong().toString() } ?: ""
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (last?.correct == true) Color(0xFFE5F4EF) else Color(0xFFFFEDE7))) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (last?.correct == true) "Great job! ⭐" else "Nice try! 💛", color = MapOcean, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            if (last?.correct != true) Text("The correct answer is $correctAnswer.", color = MapMuted)
                        }
                    }
                    Button(onClick = ::advance, modifier = Modifier.fillMaxWidth()) { Text(if (index + 1 == problems.size) "See my result" else "Next question  →") }
                }
            }
            "limit" -> {
                Text("🌙", fontSize = 58.sp)
                Text("Adventure break time!", color = MapOcean, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                Text("Today's learning time is complete. Your progress is safe. Take a break and come back tomorrow.", color = MapMuted, textAlign = TextAlign.Center)
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Continue") }
            }
            "result" -> {
                val summary = result
                Text(if (summary?.mastered == true) "🎉" else "🌟", fontSize = 58.sp)
                Text(if (summary?.mastered == true) "You did it!" else "Good practice!", color = MapOcean, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                Text("★".repeat(summary?.stars ?: 0) + "☆".repeat(3 - (summary?.stars ?: 0)), color = Color(0xFFD99A27), fontSize = 30.sp)
                Text("${summary?.correctCount ?: 0} of ${summary?.total ?: 0} correct", color = MapOcean, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (summary?.mastered == true) "You mastered this lesson. The next stop is ready!" else "Keep practising. You can try this lesson again whenever you're ready.",
                    color = MapMuted,
                    textAlign = TextAlign.Center
                )
                Button(onClick = ::leaveLesson, modifier = Modifier.fillMaxWidth()) { Text("Return to learning map") }
            }
        }
    }
}

@Composable
private fun HintGuideScreen(
    hint: HintResult,
    rods: Int,
    onClose: () -> Unit
) {
    var stepIndex by remember(hint) { mutableIntStateOf(-1) }
    val currentStep = hint.steps.getOrNull(stepIndex)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("FINGER TECHNIQUE", color = MapTeal, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
        SorobanBoard(
            rods = rods,
            value = currentStep?.after ?: hint.start,
            onValueChange = {},
            enabled = false
        )
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEFCF))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (currentStep == null) "Start with ${hint.start}" else "Step ${stepIndex + 1} of ${hint.steps.size}", color = MapOcean, fontWeight = FontWeight.Bold)
                Text(currentStep?.let { HintEngine.stepText(it, rods) } ?: "Watch how the beads move towards or away from the beam.", color = MapOcean)
                currentStep?.note?.let { note ->
                    Text(
                        when (note.name) {
                            "FRIEND_5" -> "Friend of 5"
                            "CARRY" -> "Carry to the next rod"
                            else -> "Borrow from the next rod"
                        },
                        color = MapTeal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                Text("Number: ${currentStep?.after ?: hint.start}", color = MapMuted, fontSize = 12.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { stepIndex = (stepIndex - 1).coerceAtLeast(-1) }, enabled = stepIndex >= 0) { Text("Previous") }
            Button(
                onClick = { if (stepIndex + 1 < hint.steps.size) stepIndex += 1 else onClose() },
                modifier = Modifier.weight(1f)
            ) { Text(if (stepIndex + 1 < hint.steps.size) "Next move  →" else "Back to practice") }
        }
    }
}


private fun lessonVoiceResource(lessonId: String): Int = when (lessonId) {
    "j-01" -> R.raw.j_01_intro
    "j-02" -> R.raw.j_02_intro
    "j-03" -> R.raw.j_03_intro
    "j-04" -> R.raw.j_04_intro
    "j-05" -> R.raw.j_05_intro
    "j-06" -> R.raw.j_06_intro
    "j-07" -> R.raw.j_07_intro
    "j-08" -> R.raw.j_08_intro
    "s-01" -> R.raw.s_01_intro
    "s-02" -> R.raw.s_02_intro
    "s-03" -> R.raw.s_03_intro
    "s-04" -> R.raw.s_04_intro
    "s-05" -> R.raw.s_05_intro
    "s-06" -> R.raw.s_06_intro
    "s-07" -> R.raw.s_07_intro
    "s-08" -> R.raw.s_08_intro
    else -> 0
}
