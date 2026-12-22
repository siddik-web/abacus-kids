package com.rockscoder.abacuskids

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.rockscoder.abacuskids.data.backup.BackupCodec
import com.rockscoder.abacuskids.data.backup.BackupResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class BackupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AbacusKidsApplication).container
        setContent {
            var status by remember { mutableStateOf("Keep a safe copy of every child's learning progress.") }
            var pendingBackup by remember { mutableStateOf<String?>(null) }
            var busy by remember { mutableStateOf(false) }

            val exportPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                val json = pendingBackup
                if (uri != null && json != null) {
                    lifecycleScope.launch {
                        busy = true
                        status = runCatching {
                            withContext(Dispatchers.IO) {
                                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                                    ?: error("Could not open the selected file.")
                            }
                            "Backup exported successfully."
                        }.getOrElse { "Export failed: ${it.message ?: "unknown error"}" }
                        pendingBackup = null
                        busy = false
                    }
                } else {
                    pendingBackup = null
                    status = "Export cancelled."
                }
            }

            val importPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    lifecycleScope.launch {
                        busy = true
                        status = runCatching {
                            val json = withContext(Dispatchers.IO) {
                                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                                    ?: error("Could not read the selected file.")
                            }
                            when (val result = BackupCodec.parse(json)) {
                                is BackupResult.Failure -> error(result.reason)
                                is BackupResult.Success -> {
                                    container.profiles.replaceProfiles(result.backup.profiles)
                                    container.settings.setActiveProfile(result.backup.activeId)
                                    "Restore complete. Your profiles and progress are back."
                                }
                            }
                        }.getOrElse { "Restore failed: ${it.message ?: "unknown error"}" }
                        busy = false
                    }
                }
            }

            MaterialTheme {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("Parent tools", style = MaterialTheme.typography.headlineMedium)
                    Text("Back up your family's progress to a file, or restore it on this device.")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Your data stays on your device. Backup files are saved only when you choose a location.")
                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !busy,
                                onClick = {
                                    lifecycleScope.launch {
                                        busy = true
                                        runCatching {
                                            container.initialize()
                                            val profiles = container.profiles.profiles()
                                            val active = container.settings.settings.first().activeProfileId
                                            pendingBackup = BackupCodec.export(profiles, active)
                                            status = "Choose where to save your backup."
                                            exportPicker.launch("abacus-kids-backup.json")
                                        }.onFailure { status = "Export failed: ${it.message ?: "unknown error"}" }
                                        busy = false
                                    }
                                }
                            ) { Text("Export backup") }
                            OutlinedButton(
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !busy,
                                onClick = { importPicker.launch(arrayOf("application/json", "text/*")) }
                            ) { Text("Restore from backup") }
                        }
                    }
                    Text(status, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) { Text("Back to Adventure Island") }
                }
            }
        }
    }
}
