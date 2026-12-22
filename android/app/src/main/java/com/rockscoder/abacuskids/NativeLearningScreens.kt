package com.rockscoder.abacuskids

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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.rockscoder.abacuskids.domain.Track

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
    onResult: (LessonSessionResult) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val problems = remember(lesson.id) { LessonEngine.sessionProblems(lesson) }
    val attempts = remember(lesson.id) { mutableStateListOf<LessonAttempt>() }
    var phase by remember(lesson.id) { mutableStateOf("intro") }
    var index by remember(lesson.id) { mutableStateOf(0) }
    var answer by remember(lesson.id) { mutableStateOf("") }
    var startedAt by remember(lesson.id) { mutableStateOf(0L) }
    var result by remember(lesson.id) { mutableStateOf<LessonSessionResult?>(null) }
    val problem = problems.getOrNull(index)

    fun begin() {
        attempts.clear()
        index = 0
        answer = problems.firstOrNull()?.let { LessonEngine.startValue(it).takeIf { value -> value != 0 }?.toString() ?: "" } ?: ""
        startedAt = System.currentTimeMillis()
        phase = "problem"
    }

    fun checkAnswer() {
        val current = problem ?: return
        val value = answer.toLongOrNull() ?: return
        attempts.add(LessonAttempt(LessonEngine.isCorrect(current, value), ((System.currentTimeMillis() - startedAt).coerceAtLeast(0L)) / 1000.0))
        phase = "feedback"
    }

    fun advance() {
        if (index + 1 < problems.size) {
            index += 1
            val nextProblem = problems[index]
            answer = LessonEngine.startValue(nextProblem).takeIf { it != 0 }?.toString() ?: ""
            startedAt = System.currentTimeMillis()
            phase = "problem"
        } else {
            val completed = LessonEngine.evaluateSession(lesson, attempts)
            result = completed
            onResult(completed)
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
            TextButton(onClick = onExit) { Text("← Exit lesson") }
            Spacer(Modifier.weight(1f))
            Text("LESSON", color = MapTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
        }
        when (phase) {
            "intro" -> {
                Text("🧭", fontSize = 54.sp)
                Text(lesson.title, color = MapOcean, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(lesson.introVoice, color = MapMuted, fontSize = 16.sp, textAlign = TextAlign.Center)
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your mission", color = MapOcean, fontWeight = FontWeight.Bold)
                        Text("${lesson.mastery.correct} correct answers out of ${lesson.mastery.of} to master this lesson.", color = MapMuted)
                        Text("You can take your time. Let's learn one step at a time.", color = MapMuted, fontSize = 13.sp)
                    }
                }
                Button(onClick = ::begin, modifier = Modifier.fillMaxWidth()) { Text("Start lesson  →") }
                TextButton(onClick = onExit) { Text("Back to learning map") }
            }
            "problem", "feedback" -> {
                LinearProgressIndicator(
                    progress = { index.toFloat() / problems.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
                Text("QUESTION ${index + 1} OF ${problems.size}", color = MapTeal, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                Text(problem?.let { LessonEngine.problemText(it) + if (it.type.name == "SET") "" else " = ?" } ?: "", color = MapOcean, fontSize = 31.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(
                    if (problem?.type?.name == "SET") "Enter the number you would show on your abacus." else "Work it out, then enter your answer.",
                    color = MapMuted,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { if (phase == "problem" && it.length <= 6 && (it.isEmpty() || it.all(Char::isDigit))) answer = it },
                    label = { Text("Your answer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Answer for question ${index + 1}" }
                )
                if (phase == "problem") {
                    Button(onClick = ::checkAnswer, enabled = answer.toLongOrNull() != null, modifier = Modifier.fillMaxWidth()) { Text("Check answer  ✓") }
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
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("Return to learning map") }
            }
        }
    }
}
