package com.rockscoder.abacuskids

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.activity.compose.BackHandler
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
        modifier.fillMaxSize().background(MapSand).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = profile.track == Track.JUNIOR, onClick = { onTrackChange(Track.JUNIOR) }, label = { Text("\uD83C\uDF31 Junior") })
            FilterChip(selected = profile.track == Track.SENIOR, onClick = { onTrackChange(Track.SENIOR) }, label = { Text("\uD83D\uDE80 Senior") })
            Spacer(Modifier.weight(1f))
            Chip("$completedCount/${lessons.size}", "$completedCount of ${lessons.size} stops explored")
        }
        val path = listOf(Alignment.Start, Alignment.CenterHorizontally, Alignment.End, Alignment.CenterHorizontally)
        lessons.forEachIndexed { index, lesson ->
            val isComplete = lesson.id in profile.completed
            val isUnlocked = lesson.id in unlocked
            val isNext = next?.id == lesson.id
            val stars = (profile.stars[lesson.id] ?: 0).coerceIn(0, 3)
            Column(
                Modifier.align(path[index % path.size]).width(132.dp).clickable(enabled = isUnlocked) { onLessonSelected(lesson) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(if (isNext) 92.dp else 72.dp).clip(CircleShape)
                        .background(if (isNext) MapGold else if (isComplete) MapTeal else if (isUnlocked) Color(0xFFFFE6B9) else Color(0xFFE2E0D9)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isNext) "\u25B6" else if (isComplete) "\u2713" else if (isUnlocked) "${index + 1}" else "\uD83D\uDD12",
                        color = if (isComplete) Color.White else MapOcean, fontWeight = FontWeight.ExtraBold, fontSize = if (isNext) 36.sp else 26.sp
                    )
                }
                if (isUnlocked) Text("\u2605".repeat(stars) + "\u2606".repeat(3 - stars), color = Color(0xFFD99A27), fontSize = 18.sp)
                Text(lesson.title, color = if (isUnlocked) MapOcean else MapMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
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
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var foreground by remember(lesson.id) { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    var limitHandled by remember(lesson.id) { mutableStateOf(false) }
    var result by remember(lesson.id) { mutableStateOf<LessonSessionResult?>(null) }
    var replayVoice by remember(lesson.id) { mutableIntStateOf(0) }
    var lastCorrect by remember(lesson.id) { mutableStateOf(false) }
    var retrying by remember(lesson.id) { mutableStateOf(false) }
    val voice = lessonVoiceResource(lesson.id)

    // Plays on entry and on every speaker tap.
    DisposableEffect(lesson.id, replayVoice, lifecycleOwner) {
        val player = if (voice != 0) MediaPlayer.create(context, voice)?.apply { start() } else null
        val silence = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) player?.pause() }
        lifecycleOwner.lifecycle.addObserver(silence)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(silence)
            player?.release()
        }
    }

    DisposableEffect(lesson.id, phase, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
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

    BackHandler { leaveLesson() }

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
        retrying = false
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
        lastCorrect = LessonEngine.isCorrect(current, value)
        // Only the first try counts towards the score; retries are guided practice.
        if (!retrying) attempts.add(LessonAttempt(lastCorrect, ((System.currentTimeMillis() - startedAt).coerceAtLeast(0L)) / 1000.0))
        phase = "feedback"
    }

    fun advance() {
        if (index + 1 < problems.size) {
            index += 1
            val nextProblem = problems[index]
            value = LessonEngine.startValue(nextProblem).toLong()
            showHint = false
            retrying = false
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

    fun retry() {
        value = problem?.let { LessonEngine.startValue(it).toLong() } ?: 0L
        showHint = false
        retrying = true
        phase = "problem"
    }

    Column(
        modifier.fillMaxSize().background(MapSand).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction("\u2715", "Exit lesson", ::leaveLesson)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                if (phase == "problem" || phase == "feedback") repeat(problems.size) { dot ->
                    val reached = dot < index || (dot == index && phase == "feedback")
                    Box(Modifier.size(if (dot == index) 14.dp else 10.dp).clip(CircleShape)
                        .background(if (reached) MapTeal else if (dot == index) MapGold else Color(0xFFE3DCCB)))
                }
            }
            if (voice != 0) IconAction("\uD83D\uDD0A", "Play lesson voice") { replayVoice += 1 }
            else Spacer(Modifier.size(48.dp))
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (phase) {
                "intro" -> {
                    Text("\uD83E\uDDED", fontSize = 96.sp)
                    Text(lesson.title, color = MapOcean, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    if (voice == 0) Text(lesson.introVoice, color = MapMuted, fontSize = 16.sp, textAlign = TextAlign.Center)
                    Text("\u2B50 ${lesson.mastery.correct}/${lesson.mastery.of}", color = MapTeal, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                "problem", "feedback" -> problem?.let { current ->
                    val text = if (current.type.name == "SET") current.operands.first().toString() else LessonEngine.problemText(current) + " = ?"
                    Text(text, color = MapOcean, fontSize = if (text.length <= 3) 88.sp else 44.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                    if (showHint) {
                        if (hint != null) {
                            HintGuideScreen(hint = hint, rods = lesson.rods, onClose = { showHint = false })
                        } else {
                            Text(
                                when (current.hint) {
                                    "use-heaven-bead" -> "Not enough bottom beads? Use the top bead, then take some bottom beads away."
                                    "give-back-heaven" -> "Push the top bead away, then add the friend beads at the bottom."
                                    "carry-to-tens" -> "Add one bead on the tens rod, then take the friend away on the ones rod."
                                    "borrow-from-tens" -> "Take one bead from the tens rod, then add the friend on the ones rod."
                                    else -> "Look at the beads carefully and try one move at a time."
                                },
                                color = MapOcean, textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        // Pointing hands: first question, retries, and after a mistake.
                        val showHands = if (phase == "problem") retrying || index == 0 else !lastCorrect
                        SorobanBoard(
                            rods = lesson.rods,
                            value = value,
                            onValueChange = { if (phase == "problem") value = it },
                            enabled = phase == "problem",
                            guide = if (showHands) LessonEngine.expectedAnswer(current).toLong() else null,
                            showValue = false
                        )
                    }
                    if (phase == "problem" && (hint != null || current.hint != null)) {
                        IconAction(if (showHint) "\u2715" else "\uD83D\uDCA1", if (showHint) "Hide hint" else "Hint") { showHint = !showHint }
                    }
                }
                "limit" -> {
                    Text("\uD83C\uDF19", fontSize = 96.sp)
                    Text("Break time!", color = MapOcean, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                }
                "result" -> {
                    val stars = result?.stars ?: 0
                    Text(if (result?.mastered == true) "\uD83C\uDF89" else "\uD83D\uDCAA", fontSize = 96.sp)
                    Text("\u2605".repeat(stars) + "\u2606".repeat(3 - stars), color = Color(0xFFD99A27), fontSize = 56.sp)
                    Text("${result?.correctCount ?: 0}/${result?.total ?: 0}", color = MapOcean, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        when (phase) {
            "intro" -> BigButton("\u25B6", "Start lesson", MapTeal, ::begin)
            "problem" -> BigButton("\u2713", "Check answer", MapTeal, ::checkAnswer)
            "feedback" -> if (lastCorrect) BigButton("\u2713  \u2192", "Correct. Next", Color(0xFF2E9E4F), ::advance)
                else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("\u21BB", "Try again", Color(0xFFE8833A), ::retry, Modifier.weight(2f))
                    BigButton("\u2192", "Skip", MapMuted, ::advance, Modifier.weight(1f))
                }
            "limit" -> BigButton("\u2192", "Continue", MapTeal, onExit)
            "result" -> BigButton("\u2192", "Return to learning map", MapTeal, ::leaveLesson)
        }
    }
}

@Composable
private fun HintGuideScreen(
    hint: HintResult,
    rods: Int,
    onClose: () -> Unit
) {
    var stepIndex by remember(hint) { mutableIntStateOf(0) }
    val step = hint.steps.getOrNull(stepIndex)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Dots(hint.steps.size, stepIndex, step?.let { HintEngine.stepText(it, rods) } ?: "All moves shown", color = MapGold)
        SorobanBoard(
            rods = rods,
            value = step?.before ?: hint.answer,
            onValueChange = {},
            enabled = false,
            guide = step?.after
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("\u25C0", "Previous move", MapMuted, { stepIndex -= 1 }, Modifier.weight(1f), enabled = stepIndex > 0)
            BigButton(if (step != null) "\u25B6" else "\u2715", if (step != null) "Next move" else "Close hint", MapGold, { if (step != null) stepIndex += 1 else onClose() }, Modifier.weight(2f))
        }
    }
}


private fun lessonVoiceResource(lessonId: String): Int = when (lessonId.take(4)) {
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
