package com.rockscoder.abacuskids

import android.speech.tts.TextToSpeech
import android.os.SystemClock
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rockscoder.abacuskids.domain.*
import kotlinx.coroutines.delay
import java.util.Locale

private val PracticeOcean = Color(0xFF153C59)
private val PracticeTeal = Color(0xFF2B9C91)
private val PracticeSand = Color(0xFFFFF8EC)

@Composable
fun PracticeWorldScreen(
    profile: ChildProfile,
    onBack: () -> Unit,
    onFinish: (DrillSummaryData, Int) -> Unit,
    onTimeSpent: (Int) -> Unit = {},
    remainingAllowedSeconds: Int = 180,
    modifier: Modifier = Modifier
) {
    var selected by rememberSaveable(profile.id) { mutableStateOf<DrillKind?>(null) }
    var mental by rememberSaveable(profile.id) { mutableStateOf(false) }
    var level by rememberSaveable(profile.id, profile.track) { mutableIntStateOf(1) }
    var stage by rememberSaveable(profile.id) { mutableIntStateOf(1) }
    var pendingLevel by rememberSaveable(profile.id) { mutableIntStateOf(1) }
    var pendingStage by rememberSaveable(profile.id) { mutableIntStateOf(1) }
    var itemIndex by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    var correct by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    var total by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    var entry by rememberSaveable(profile.id) { mutableStateOf("") }
    var feedback by rememberSaveable(profile.id) { mutableStateOf<String?>(null) }
    var flashVisible by rememberSaveable(profile.id) { mutableStateOf(true) }
    var rhythmBeat by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    var boardValue by rememberSaveable(profile.id) { mutableLongStateOf(0L) }
    var listeningDone by rememberSaveable(profile.id) { mutableStateOf(false) }
    var listeningReplay by rememberSaveable(profile.id) { mutableIntStateOf(0) }
    val metronome = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 55) }
    var sessionDuration by rememberSaveable(profile.id) { mutableIntStateOf(minOf(180, remainingAllowedSeconds.coerceAtLeast(0))) }
    var remaining by rememberSaveable(profile.id) { mutableIntStateOf(sessionDuration) }
    var running by rememberSaveable(profile.id) { mutableStateOf(false) }
    var finished by rememberSaveable(profile.id) { mutableStateOf(false) }
    var resultSaved by rememberSaveable(profile.id) { mutableStateOf(false) }
    var timeRecorded by rememberSaveable(profile.id) { mutableStateOf(false) }
    var looking by rememberSaveable(profile.id) { mutableStateOf(false) }
    var recent by rememberSaveable(profile.id) { mutableStateOf(emptyList<Boolean>()) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun playVoiceClip(resourceId: Int) {
        voicePlayer?.setOnCompletionListener(null)
        voicePlayer?.release()
        voicePlayer = MediaPlayer.create(context, resourceId)?.apply {
            setOnCompletionListener { player ->
                player.release()
                if (voicePlayer === player) voicePlayer = null
            }
            start()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) running = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            tts?.stop()
            voicePlayer?.setOnCompletionListener(null)
            voicePlayer?.release()
            metronome.stopTone()
        }
    }

    LaunchedEffect(running) {
        if (!running) {
            tts?.stop()
            voicePlayer?.pause()
            metronome.stopTone()
        }
    }

    DisposableEffect(metronome) {
        onDispose { metronome.release() }
    }

    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) engine?.language = Locale.US
        }
        engine = instance
        tts = instance
        onDispose { instance.stop(); instance.shutdown(); tts = null }
    }

    val kind = selected
    val isMental = mental
    val currentItem = remember(kind, isMental, profile.track, level, stage, itemIndex) {
        if (isMental) {
            val mentalKind = if (MentalEngine.isVisualizationTurn(itemIndex)) DrillKind.FLASH else DrillKind.RHYTHM
            DrillEngine.makeItem(
                mentalKind,
                profile.track,
                MentalEngine.difficultyFor(stage),
                SeededRandom(0xABAC + itemIndex * 97 + stage * 13)
            )
        } else if (kind != null) {
            DrillEngine.makeItem(kind, profile.track, level, SeededRandom(0xABAC + itemIndex * 97 + level * 13))
        } else null
    }
    val plan = if (isMental) MentalEngine.questionPlan(stage, itemIndex, looking) else null

    LaunchedEffect(running, finished) {
        if (running && !finished) {
            var lastTick = SystemClock.elapsedRealtime()
            while (remaining > 0 && running && !finished) {
                delay(250)
                val now = SystemClock.elapsedRealtime()
                val elapsedWholeSeconds = ((now - lastTick) / 1_000L).toInt()
                if (elapsedWholeSeconds > 0) {
                    remaining = (remaining - elapsedWholeSeconds).coerceAtLeast(0)
                    lastTick += elapsedWholeSeconds * 1_000L
                }
            }
            if (remaining <= 0) {
                running = false
                finished = true
            }
        }
    }

    LaunchedEffect(isMental, stage, running) {
        if (isMental && running) {
            val clip = when (stage) {
                1 -> R.raw.mental_stage_1
                2 -> R.raw.mental_stage_2
                3 -> R.raw.mental_stage_3
                else -> R.raw.mental_stage_4
            }
            playVoiceClip(clip)
        }
    }

    LaunchedEffect(isMental, itemIndex, running, feedback) {
        if (isMental && running && feedback == null && MentalEngine.isVisualizationTurn(itemIndex)) {
            looking = true
            playVoiceClip(R.raw.look_at_beads)
            delay(MentalEngine.LOOK_MS)
            looking = false
            playVoiceClip(R.raw.what_number)
        }
    }

    LaunchedEffect(kind, itemIndex, running, feedback) {
        if (kind == DrillKind.FLASH && running && feedback == null) {
            flashVisible = true
            delay(1_200)
            flashVisible = false
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(MentalEngine.FEEDBACK_MS)
            if (isMental) stage = pendingStage else level = pendingLevel
            itemIndex += 1
            feedback = null
        }
    }

    LaunchedEffect(kind, itemIndex, running, feedback, listeningReplay) {
        if (kind == DrillKind.LISTENING && running && feedback == null) {
            val item = currentItem ?: return@LaunchedEffect
            listeningDone = false
            tts?.stop()
            item.terms.forEachIndexed { index, _ ->
                tts?.speak(DrillEngine.termSpeech(item, index), if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "auto-term-$index")
                delay(if (index == 0) 900 else 1_700)
            }
            listeningDone = true
        }
    }

    LaunchedEffect(kind, isMental, itemIndex, level, stage) {
        val item = currentItem ?: return@LaunchedEffect
        boardValue = when {
            isMental && MentalEngine.isVisualizationTurn(itemIndex) -> item.terms.firstOrNull()?.toLong() ?: 0L
            isMental -> DrillEngine.startValue(DrillKind.RHYTHM, item).toLong()
            kind != null -> DrillEngine.startValue(kind, item).toLong()
            else -> 0L
        }
        listeningDone = kind != DrillKind.LISTENING
    }

    fun begin(mode: DrillKind?, mentalMode: Boolean) {
        selected = mode
        mental = mentalMode
        level = if (mentalMode) stage else 1
        pendingLevel = level
        pendingStage = stage
        itemIndex = 0
        correct = 0
        total = 0
        entry = ""
        feedback = null
        recent = emptyList()
        sessionDuration = minOf(180, remainingAllowedSeconds.coerceAtLeast(0))
        remaining = sessionDuration
        finished = false
        resultSaved = false
        timeRecorded = false
        flashVisible = true
        rhythmBeat = 0
        running = true
    }

    fun recordElapsedTime() {
        if (!timeRecorded) {
            onTimeSpent((sessionDuration - remaining).coerceAtLeast(0))
            timeRecorded = true
        }
    }

    fun leavePractice() {
        recordElapsedTime()
        onBack()
    }

    fun submitAnswer(timedOut: Boolean = false) {
        val item = currentItem ?: return
        val needsPad = isMental && plan?.input == MentalInput.PAD
        if (!running || feedback != null || looking || (!timedOut && needsPad && entry.isBlank()) ||
            (!timedOut && kind == DrillKind.LISTENING && !listeningDone)) return
        val value = if (timedOut) Int.MIN_VALUE else if (needsPad) entry.toIntOrNull() ?: return else boardValue.toInt()
        val right = value == DrillEngine.answer(item)
        total += 1
        if (right) correct += 1
        val updated = recent + right
        recent = updated.takeLast(5)
        if (isMental) {
            pendingStage = MentalEngine.stageStep(stage, updated)
            if (pendingStage != stage) recent = emptyList()
        } else {
            pendingLevel = DrillEngine.nextLevel(level, updated)
            if (pendingLevel != level) recent = emptyList()
        }
        feedback = if (right) "Excellent! That's right." else "Good try! The answer was ${DrillEngine.answer(item)}."
        entry = ""
        rhythmBeat = 0
    }

    LaunchedEffect(kind, itemIndex, running, feedback, level) {
        if (kind == DrillKind.RHYTHM && running && feedback == null) {
            val timing = DrillEngine.rhythmTiming(level)
            rhythmBeat = 0
            repeat(timing.beats) { beatIndex ->
                metronome.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                rhythmBeat = beatIndex + 1
                delay(timing.beatMs.toLong())
            }
            if (running && feedback == null) submitAnswer(timedOut = true)
        }
    }

    Column(
        modifier.fillMaxSize().background(PracticeSand).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = ::leavePractice) { Text("← Back") }
            Spacer(Modifier.weight(1f))
            Text("PRACTICE WORLD", color = PracticeTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
        }
        if (selected == null && !mental) {
            Text("Choose your challenge", color = PracticeOcean, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text("Short, focused adventures to sharpen your number skills.", color = Color(0xFF688092))
            listOf(
                Triple(DrillKind.FLASH, "⚡ Flash numbers", "See a number, then solve it."),
                Triple(DrillKind.RHYTHM, "🥁 Rhythm challenge", "Follow the beat and keep the number moving."),
                Triple(DrillKind.LISTENING, "🎧 Listening challenge", "Listen carefully to each spoken term.")
            ).forEach { (mode, title, subtitle) ->
                ModeCard(title, subtitle, onClick = { begin(mode, false) })
            }
            ModeCard("🧠 Mental arithmetic", "Picture the beads, then solve in your head.", onClick = { begin(null, true) })
        } else if (finished) {
            val stars = if (isMental) DrillEngine.starsFor(correct, total) else DrillEngine.starsFor(correct, total)
            Text(if (isMental) "Mental quest complete!" else "Practice complete!", color = PracticeOcean, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("⭐ $stars stars", color = PracticeTeal, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("$correct correct answers out of $total", color = PracticeOcean)
            Text(if (isMental) "You reached mental stage $stage." else "You finished at level $level.", color = Color(0xFF688092))
            Button(onClick = {
                if (!resultSaved) {
                    resultSaved = true
                    val elapsed = (sessionDuration - remaining).coerceAtLeast(0)
                    onFinish(DrillSummaryData(if (isMental) "MENTAL" else kind!!.name, correct, total, stars, if (isMental) stage else level), elapsed)
                    timeRecorded = true
                    selected = null; mental = false; finished = false
                }
            }, enabled = !resultSaved, modifier = Modifier.fillMaxWidth()) { Text(if (resultSaved) "Result saved" else "Save result & continue") }
            OutlinedButton(onClick = { recordElapsedTime(); selected = null; mental = false; finished = false }, modifier = Modifier.fillMaxWidth()) { Text("Practice another mode") }
        } else {
            val title = if (isMental) "Mental arithmetic" else kind!!.name.lowercase().replaceFirstChar { it.uppercase() }
            Text(title, color = PracticeOcean, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            LinearProgressIndicator(progress = { if (sessionDuration == 0) 0f else remaining.toFloat() / sessionDuration }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Time: ${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}", color = PracticeOcean, fontWeight = FontWeight.Bold)
                Text(if (isMental) "Stage $stage / 4" else "Level $level / 5", color = PracticeTeal, fontWeight = FontWeight.Bold)
            }
            Text("⭐ $correct correct  ·  $total answered", color = Color(0xFF688092))
            if (isMental) {
                Text(MentalEngine.stageById(stage).voice, color = Color(0xFF688092))
                if (plan?.kind == MentalQuestionKind.VISUALIZATION) {
                    Text(
                        if (looking) "Look closely — remember the beads!" else "What number did you see?",
                        color = PracticeTeal,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        "${DrillEngine.text(currentItem ?: DrillItem(listOf(0)))} = ?",
                        color = PracticeOcean,
                        fontSize = 29.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            } else when (kind) {
                DrillKind.FLASH -> {
                    Text("Look at this number", color = Color(0xFF688092))
                    Text(if (flashVisible) currentItem?.let { DrillEngine.answer(it).toString() } ?: "—" else "Your turn!", color = PracticeOcean, fontSize = if (flashVisible) 54.sp else 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                DrillKind.RHYTHM -> {
                    val timing = DrillEngine.rhythmTiming(level)
                    Text("Follow the rhythm · ${timing.bpm} BPM · ${timing.beats} beats", color = PracticeTeal, fontWeight = FontWeight.Bold)
                    Text("${rhythmBeat.coerceAtMost(timing.beats)} / ${timing.beats}", color = PracticeTeal, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text(currentItem?.let { DrillEngine.text(it) } ?: "—", color = PracticeOcean, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                DrillKind.LISTENING -> {
                    Text("Listen to the number sequence", color = Color(0xFF688092))
                    Button(
                        onClick = { listeningDone = false; listeningReplay += 1 },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("▶ Replay spoken sequence") }
                    Text("Use replay as often as you need.", color = Color(0xFF688092), fontSize = 12.sp)
                }
                null -> Unit
            }
            if (!isMental || plan?.showAbacus == true) {
                SorobanBoard(
                    rods = if (isMental) DrillEngine.levelSpec(profile.track, MentalEngine.difficultyFor(stage)).rods else DrillEngine.levelSpec(profile.track, level).rods,
                    value = boardValue,
                    onValueChange = { boardValue = it },
                    enabled = running && !looking && feedback == null && (!isMental || plan?.input == MentalInput.ABACUS),
                    beadOpacity = if (isMental && plan?.fade == MentalFade.FAINT) 0.4f else 1f,
                    hideBeads = isMental && plan?.fade == MentalFade.GHOST,
                    showValue = !isMental,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val needsPad = isMental && plan?.input == MentalInput.PAD
            if (needsPad && !looking) {
                OutlinedTextField(
                    value = entry, onValueChange = { value -> entry = value.filter(Char::isDigit).take(5) },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Your answer" },
                    label = { Text("Your answer") }, singleLine = true
                )
            }
            Button(
                onClick = { submitAnswer() },
                enabled = running && feedback == null && !looking && if (needsPad) entry.isNotBlank() else (kind != DrillKind.LISTENING || listeningDone),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Check answer  ✓") }
            feedback?.let { Text(it, color = PracticeTeal, fontWeight = FontWeight.SemiBold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { running = false }, enabled = running, modifier = Modifier.weight(1f)) { Text("Pause") }
                OutlinedButton(onClick = { running = false; finished = true }, modifier = Modifier.weight(1f)) { Text("Finish") }
            }
            if (!running && !finished && feedback == null) {
                Button(onClick = { running = true }, modifier = Modifier.fillMaxWidth()) { Text("Resume practice") }
            }
        }
    }
}

@Composable
private fun ModeCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = PracticeOcean, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFF688092), fontSize = 13.sp)
        }
    }
}
