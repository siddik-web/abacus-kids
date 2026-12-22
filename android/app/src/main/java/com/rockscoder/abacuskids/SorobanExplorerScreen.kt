package com.rockscoder.abacuskids

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SorobanExplorerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var value by remember { mutableLongStateOf(0L) }
    Column(
        modifier.fillMaxSize().background(Color(0xFFFFF8EC)).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        TextButton(onClick = onBack) { Text("← Back to island") }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("SOROBAN PLAYGROUND", color = Color(0xFF2B9C91), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
            Text("Explore the beads", color = Color(0xFF153C59), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("Try moving beads towards the beam. Each rod shows a different place value.", color = Color(0xFF688092))
        }
        SorobanBoard(rods = 5, value = value, onValueChange = { value = it }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { value = 0L }, modifier = Modifier.weight(1f)) { Text("Reset beads") }
            TextButton(onClick = { value = 12345L }) { Text("Try 12,345") }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Remember", color = Color(0xFF153C59), fontWeight = FontWeight.Bold)
                Text("• One heaven bead is worth 5.", color = Color(0xFF688092))
                Text("• Each earth bead is worth 1.", color = Color(0xFF688092))
                Text("• The leftmost rod is the largest place value.", color = Color(0xFF688092))
                Text("• Only beads touching the middle beam count.", color = Color(0xFF688092))
            }
        }
    }
}
