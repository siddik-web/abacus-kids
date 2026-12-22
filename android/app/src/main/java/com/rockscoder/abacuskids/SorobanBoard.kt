package com.rockscoder.abacuskids

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rockscoder.abacuskids.domain.Soroban

private val BoardWood = Color(0xFF8D5A2B)
private val BoardFrame = Color(0xFFF4D9A8)
private val HeavenRed = Color(0xFFE63946)
private val EarthTeal = Color(0xFF2A9D8F)
private val InactiveBead = Color(0xFFE6E2D9)
private val BoardInk = Color(0xFF153C59)

/**
 * Beads slide to the beam like a real soroban.
 * When [guide] is set, a bobbing hand marks every bead that still has to move.
 */
@Composable
fun SorobanBoard(
    rods: Int,
    value: Long,
    onValueChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    beadOpacity: Float = 1f,
    hideBeads: Boolean = false,
    showValue: Boolean = true,
    guide: Long? = null
) {
    val safeRods = rods.coerceIn(1, Soroban.MAX_RODS)
    val state = Soroban.numberToBeads(value.coerceIn(0L, Soroban.maxValue(safeRods)), safeRods)
    val target = guide?.takeIf { it in 0..Soroban.maxValue(safeRods) }?.let { Soroban.numberToBeads(it, safeRods) }
    val bob by rememberInfiniteTransition(label = "hand").animateFloat(
        0f, 10f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "bob"
    )
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    if (showValue) Text(Soroban.beadsToNumber(state).toString(), color = BoardInk, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
    Surface(color = BoardFrame, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
            val rodWidth = minOf(maxWidth / safeRods, 140.dp)
            val beadWidth = minOf(rodWidth - 4.dp, 96.dp)
            val h = 48.dp
            Row(horizontalArrangement = Arrangement.Center) {
                state.forEachIndexed { index, rod ->
                    val place = safeRods - index - 1
                    val goal = target?.get(index)
                    Column(Modifier.width(rodWidth), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.width(rodWidth).height(h * 2), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.width(5.dp).height(h * 2).background(BoardWood.copy(alpha = 0.45f)))
                            SlidingBead(
                                y = if (rod.heaven) h else 0.dp, width = beadWidth, height = h, active = rod.heaven, color = HeavenRed,
                                label = "Heaven bead worth 5, ${placeName(place)} place, ${if (rod.heaven) "active" else "inactive"}",
                                enabled = enabled, opacity = beadOpacity, hidden = hideBeads,
                                hand = if (goal != null && goal.heaven != rod.heaven) (if (goal.heaven) "\uD83D\uDC47" else "\uD83D\uDC46") else null,
                                bob = bob
                            ) { onValueChange(Soroban.beadsToNumber(Soroban.setRod(state, index, Soroban.tapHeaven(rod)))) }
                        }
                        Box(Modifier.width(rodWidth).height(10.dp).background(BoardWood))
                        Box(Modifier.width(rodWidth).height(h * 5), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.width(5.dp).height(h * 5).background(BoardWood.copy(alpha = 0.45f)))
                            (1..4).forEach { bead ->
                                val active = bead <= rod.earth
                                val wanted = goal?.let { bead <= it.earth }
                                SlidingBead(
                                    y = h * (if (active) bead - 1 else bead), width = beadWidth, height = h, active = active, color = EarthTeal,
                                    label = "Earth bead $bead worth 1, ${placeName(place)} place, ${if (active) "active" else "inactive"}",
                                    enabled = enabled, opacity = beadOpacity, hidden = hideBeads,
                                    hand = if (wanted != null && wanted != active) (if (wanted) "\uD83D\uDC46" else "\uD83D\uDC47") else null,
                                    bob = bob
                                ) { onValueChange(Soroban.beadsToNumber(Soroban.setRod(state, index, Soroban.tapEarth(rod, bead)))) }
                            }
                        }
                        if (safeRods > 1) Text(placeLabel(place), color = BoardInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
}

/** Soroban beads are bicones: seen from the front, a wide hexagon. */
private val BeadShape = GenericShape { size, _ ->
    moveTo(0f, size.height / 2)
    lineTo(size.width * 0.32f, 0f)
    lineTo(size.width * 0.68f, 0f)
    lineTo(size.width, size.height / 2)
    lineTo(size.width * 0.68f, size.height)
    lineTo(size.width * 0.32f, size.height)
    close()
}

@Composable
private fun SlidingBead(
    y: Dp, width: Dp, height: Dp, active: Boolean, color: Color, label: String, enabled: Boolean,
    hand: String?, bob: Float, opacity: Float, hidden: Boolean, onClick: () -> Unit
) {
    val slide by animateDpAsState(y, label = "bead")
    Box(Modifier.offset(y = slide).size(width, height).zIndex(if (hand != null) 1f else 0f)) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            color = if (hidden) Color.Transparent else (if (active) color else color.copy(alpha = 0.35f).compositeOver(BoardFrame)).copy(alpha = opacity.coerceIn(0f, 1f)),
            border = if (hidden) BorderStroke(1.dp, BoardInk.copy(alpha = 0.35f)) else null,
            shape = BeadShape,
            modifier = Modifier.fillMaxSize().padding(vertical = 2.dp).semantics {
                contentDescription = label
                selected = active
                role = Role.Button
            }
        ) {}
        if (hand != null) {
            Text(hand, fontSize = 28.sp, modifier = Modifier.align(Alignment.CenterEnd).offset(x = 6.dp, y = (if (hand == "\uD83D\uDC46") -bob else bob).dp))
        }
    }
}

private fun placeLabel(place: Int): String = when (place) {
    0 -> "1"
    1 -> "10"
    2 -> "100"
    3 -> "1K"
    4 -> "10K"
    5 -> "100K"
    6 -> "1M"
    7 -> "10M"
    8 -> "100M"
    9 -> "1B"
    else -> "10^$place"
}

private fun placeName(place: Int): String = when (place) {
    0 -> "ones"
    1 -> "tens"
    2 -> "hundreds"
    3 -> "thousands"
    else -> placeLabel(place)
}
