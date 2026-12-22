package com.rockscoder.abacuskids

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import android.speech.tts.TextToSpeech
import android.os.SystemClock
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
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

    BackHandler { leavePractice() }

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
        feedback = if (right) "\u2705" else "\u2717  ${DrillEngine.answer(item)}"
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

    val inSession = (selected != null || mental) && !finished
    Column(
        modifier.fillMaxSize().background(PracticeSand).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction("\u2715", "Back", ::leavePractice)
            if (inSession) {
                LinearProgressIndicator(
                    progress = { if (sessionDuration == 0) 0f else remaining.toFloat() / sessionDuration },
                    modifier = Modifier.weight(1f).height(10.dp).semantics { contentDescription = "Time: ${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}" }
                )
                Spacer(Modifier.width(8.dp))
                Chip("\u2B50 $correct", "$correct correct, $total answered")
                if (running) IconAction("\u23F8", "Pause") { running = false }
                IconAction("\uD83C\uDFC1", "Finish") { running = false; finished = true }
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (selected == null && !mental) {
                val modes = listOf(
                    Triple(DrillKind.FLASH, "\u26A1", "Flash numbers"),
                    Triple(DrillKind.RHYTHM, "\uD83E\uDD41", "Rhythm challenge"),
                    Triple(DrillKind.LISTENING, "\uD83C\uDFA7", "Listening challenge"),
                    Triple(null, "\uD83E\uDDE0", "Mental arithmetic")
                )
                modes.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (mode, icon, name) ->
                            ModeCard(icon, name, Modifier.weight(1f)) { begin(mode, mode == null) }
                        }
                    }
                }
            } else if (finished) {
                val stars = DrillEngine.starsFor(correct, total)
                Text("\uD83C\uDF89", fontSize = 96.sp)
                Text("\u2605".repeat(stars) + "\u2606".repeat(3 - stars), color = Color(0xFFD99A27), fontSize = 56.sp)
                Text("$correct/$total", color = PracticeOcean, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
            } else {
                if (isMental) {
                    Dots(4, stage, "Stage $stage / 4")
                    if (plan?.kind == MentalQuestionKind.VISUALIZATION) {
                        Text(if (looking) "\uD83D\uDC40" else "\u2753", fontSize = 56.sp)
                    } else {
                        Text("${DrillEngine.text(currentItem ?: DrillItem(listOf(0)))} = ?", color = PracticeOcean, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Dots(5, level, "Level $level / 5")
                    when (kind) {
                        DrillKind.FLASH -> Text(
                            if (flashVisible) currentItem?.let { DrillEngine.answer(it).toString() } ?: "\u2014" else "\u2753",
                            color = PracticeOcean, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.semantics { contentDescription = "Flash" }
                        )
                        DrillKind.RHYTHM -> {
                            val timing = DrillEngine.rhythmTiming(level)
                            Dots(timing.beats, rhythmBeat, "Follow the rhythm, ${timing.bpm} BPM, ${timing.beats} beats")
                            Text(currentItem?.let { DrillEngine.text(it) } ?: "\u2014", color = PracticeOcean, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        DrillKind.LISTENING -> BigButton("\uD83D\uDD0A", "Replay spoken sequence", PracticeOcean, { listeningDone = false; listeningReplay += 1 })
                        null -> Unit
                    }
                }
                if (!isMental || plan?.showAbacus == true) {
                    SorobanBoard(
                        rods = if (isMental) DrillEngine.levelSpec(profile.track, MentalEngine.difficultyFor(stage)).rods else DrillEngine.levelSpec(profile.track, level).rods,
                        value = boardValue,
                        onValueChange = { boardValue = it },
                        enabled = running && !looking && feedback == null && (!isMental || plan?.input == MentalInput.ABACUS),
                        beadOpacity = if (isMental && plan?.fade == MentalFade.FAINT) 0.4f else 1f,
                        hideBeads = isMental && plan?.fade == MentalFade.GHOST,
                        showValue = false
                    )
                }
                if (isMental && plan?.input == MentalInput.PAD && !looking) {
                    OutlinedTextField(
                        value = entry, onValueChange = { value -> entry = value.filter(Char::isDigit).take(5) },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Your answer" },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        }
        if (finished && (selected != null || mental)) {
            val stars = DrillEngine.starsFor(correct, total)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("\u21BB", "Practice another mode", Color(0xFF688092), { recordElapsedTime(); selected = null; mental = false; finished = false }, Modifier.weight(1f))
                BigButton("\u2713", "Save result", PracticeTeal, {
                    if (!resultSaved) {
                        resultSaved = true
                        val elapsed = (sessionDuration - remaining).coerceAtLeast(0)
                        onFinish(DrillSummaryData(if (isMental) "MENTAL" else kind!!.name, correct, total, stars, if (isMental) stage else level), elapsed)
                        timeRecorded = true
                        selected = null; mental = false; finished = false
                    }
                }, Modifier.weight(2f), enabled = !resultSaved)
            }
        } else if (inSession) {
            val needsPad = isMental && plan?.input == MentalInput.PAD
            val answer = feedback
            // The result takes the button's place, so it never gets squeezed under the beads.
            if (answer != null) {
                val right = answer == "\u2705"
                BigButton(if (right) "\u2713" else answer, if (right) "Correct" else "Wrong answer", if (right) Color(0xFF2E9E4F) else Color(0xFFE8833A), {})
            } else if (!running) BigButton("\u25B6", "Resume practice", PracticeTeal, { running = true })
            else BigButton(
                "\u2713", "Check answer", PracticeTeal, { submitAnswer() },
                enabled = running && !looking && if (needsPad) entry.isNotBlank() else (kind != DrillKind.LISTENING || listeningDone)
            )
        }
    }
}

@Composable
private fun ModeCard(icon: String, name: String, modifier: Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier.height(150.dp).semantics { contentDescription = name }, shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(icon, fontSize = 72.sp) }
    }
}
