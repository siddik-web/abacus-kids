package com.rockscoder.abacuskids

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Pictures over words: every control is an icon with a spoken [label] for screen readers and tests.

@Composable
internal fun BigButton(icon: String, label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = modifier.height(72.dp).semantics { contentDescription = label }
    ) { Text(icon, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold) }
}

@Composable
internal fun IconAction(icon: String, label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.size(48.dp).semantics { contentDescription = label }, contentPadding = PaddingValues(0.dp)) {
        Text(icon, fontSize = 26.sp)
    }
}

/** An emoji with a number, e.g. ⭐ 12. */
@Composable
internal fun Chip(text: String, label: String) {
    Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp).semantics(mergeDescendants = true) { contentDescription = label }) {
        Text(text, color = Color(0xFF153C59), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun Dots(total: Int, done: Int, label: String, modifier: Modifier = Modifier, color: Color = Color(0xFF2B9C91)) {
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        repeat(total) { Box(Modifier.size(10.dp).clip(CircleShape).background(if (it < done) color else Color(0xFFD9D2C0))) }
    }
}
