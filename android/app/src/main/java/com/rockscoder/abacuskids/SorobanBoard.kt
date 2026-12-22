package com.rockscoder.abacuskids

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

@Composable
fun SorobanBoard(
    rods: Int,
    value: Long,
    onValueChange: (Long) -> Unit,
    enabled: Boolean = true,
    beadOpacity: Float = 1f,
    hideBeads: Boolean = false,
    showValue: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeRods = rods.coerceIn(1, Soroban.MAX_RODS)
    val safeValue = value.coerceIn(0L, Soroban.maxValue(safeRods))
    val state = Soroban.numberToBeads(safeValue, safeRods)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showValue) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("CURRENT NUMBER", color = BoardWood, fontSize = 10.sp, letterSpacing = 1.4.sp)
                Text(safeValue.toString(), color = BoardInk, fontSize = 30.sp, style = MaterialTheme.typography.headlineMedium)
            }
        }
        Surface(color = BoardFrame, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                state.forEachIndexed { index, rod ->
                    val place = safeRods - index - 1
                    Column(
                        modifier = Modifier.padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(placeLabel(place), color = BoardInk, fontSize = 10.sp)
                        BeadControl(
                            active = rod.heaven,
                            color = HeavenRed,
                            beadOpacity = beadOpacity,
                            hideBeads = hideBeads,
                            label = "Heaven bead worth 5, ${placeName(place)} place, ${if (rod.heaven) "active" else "inactive"}",
                            enabled = enabled
                        ) {
                            val next = Soroban.setRod(state, index, Soroban.tapHeaven(rod))
                            onValueChange(Soroban.beadsToNumber(next))
                        }
                        Spacer(Modifier.height(7.dp))
                        Surface(color = BoardWood, shape = MaterialTheme.shapes.extraSmall, modifier = Modifier.size(width = 48.dp, height = 7.dp)) {}
                        (1..4).forEach { bead ->
                            BeadControl(
                                active = bead <= rod.earth,
                                color = EarthTeal,
                                beadOpacity = beadOpacity,
                                hideBeads = hideBeads,
                                label = "Earth bead $bead worth 1, ${placeName(place)} place, ${if (bead <= rod.earth) "active" else "inactive"}",
                                enabled = enabled
                            ) {
                                val next = Soroban.setRod(state, index, Soroban.tapEarth(rod, bead))
                                onValueChange(Soroban.beadsToNumber(next))
                            }
                        }
                        Text(placeName(place), color = BoardInk, fontSize = 9.sp)
                    }
                }
            }
        }
        Text("Move a bead towards the beam to count it. Heaven bead = 5 · Earth bead = 1.", color = Color(0xFF688092), fontSize = 12.sp)
    }
}

@Composable
private fun BeadControl(
    active: Boolean,
    color: Color,
    label: String,
    enabled: Boolean,
    beadOpacity: Float,
    hideBeads: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = if (hideBeads) Color.Transparent else (if (active) color else InactiveBead).copy(alpha = beadOpacity.coerceIn(0f, 1f)),
        border = if (hideBeads) BorderStroke(1.dp, BoardInk.copy(alpha = 0.35f)) else null,
        contentColor = (if (active) Color.White else BoardInk).copy(alpha = if (hideBeads) 0.18f else 1f),
        shape = CircleShape,
        modifier = Modifier.size(width = 43.dp, height = 27.dp).semantics(mergeDescendants = true) {
            contentDescription = label
            selected = active
            role = Role.Button
        }
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(if (hideBeads || !active) "○" else "●", fontSize = 12.sp)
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
