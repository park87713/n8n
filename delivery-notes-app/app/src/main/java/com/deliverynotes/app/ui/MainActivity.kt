package com.deliverynotes.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deliverynotes.app.data.DeliveryNote
import androidx.compose.foundation.clickable
import com.deliverynotes.app.overlay.OverlayService

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { HomeScreen(vm) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val notes by vm.notes.collectAsStateWithLifecycle()

    var overlayGranted by remember { mutableStateOf(canDrawOverlays(context)) }
    var locationGranted by remember { mutableStateOf(hasLocationPermission(context)) }
    var serviceRunning by remember { mutableStateOf(false) }

    var editing by remember { mutableStateOf<DeliveryNote?>(null) }
    var radius by remember { mutableFloatStateOf(vm.radius) }
    var voice by remember { mutableStateOf(vm.voiceEnabled) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result -> locationGranted = result.values.any { it } }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { overlayGranted = canDrawOverlays(context) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let { vm.exportTo(it) {} } }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { vm.importFrom(it) {} } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("배달 메모") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                // Manual add: starts with no coordinates yet (0,0). The rider can
                // fix it later; the usual path is saving from the floating button.
                editing = DeliveryNote(latitude = 0.0, longitude = 0.0)
            }) { Icon(Icons.Default.Add, contentDescription = "메모 추가") }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PermissionCard(
                    overlayGranted = overlayGranted,
                    locationGranted = locationGranted,
                    onGrantOverlay = {
                        overlayLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    },
                    onGrantLocation = {
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }

            item {
                ServiceCard(
                    enabled = overlayGranted && locationGranted,
                    running = serviceRunning,
                    onStart = { OverlayService.start(context); serviceRunning = true },
                    onStop = { OverlayService.stop(context); serviceRunning = false },
                )
            }

            item {
                SettingsCard(
                    radius = radius,
                    onRadiusChange = { radius = it; vm.radius = it },
                    voice = voice,
                    onVoiceChange = { voice = it; vm.voiceEnabled = it },
                    onExport = { exportLauncher.launch("delivery-notes-backup.json") },
                    onImport = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                )
            }

            item {
                Text(
                    "저장된 메모 (${notes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            items(notes, key = { it.id }) { note ->
                NoteRow(note = note, onEdit = { editing = note }, onDelete = { vm.delete(note) })
            }
        }
    }

    editing?.let { note ->
        Dialog(onDismissRequest = { editing = null }) {
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        if (note.id == 0L) "새 메모" else "메모 편집",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    NoteEditor(
                        initial = note,
                        onSave = { vm.save(it); editing = null },
                        onCancel = { editing = null },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard(
    overlayGranted: Boolean,
    locationGranted: Boolean,
    onGrantOverlay: () -> Unit,
    onGrantLocation: () -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("권한 설정", fontWeight = FontWeight.Bold)
            PermissionRow("다른 앱 위에 표시", overlayGranted, onGrantOverlay)
            PermissionRow("위치 권한", locationGranted, onGrantLocation)
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (granted) "✅ $label" else "⬜ $label")
        if (!granted) OutlinedButton(onClick = onGrant) { Text("허용") }
    }
}

@Composable
private fun ServiceCard(
    enabled: Boolean,
    running: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("플로팅 버튼", fontWeight = FontWeight.Bold)
            Text(
                "켜면 다른 앱 위에 반투명 버튼이 떠 있습니다. 배달지에서 버튼을 누르면 이 위치의 메모를 보여주거나 새로 저장합니다.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (running) {
                Button(onClick = onStop, modifier = Modifier.fillMaxWidth()) { Text("버튼 끄기") }
            } else {
                Button(onClick = onStart, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text(if (enabled) "버튼 켜기" else "권한을 먼저 허용하세요")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    radius: Float,
    onRadiusChange: (Float) -> Unit,
    voice: Boolean,
    onVoiceChange: (Boolean) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("설정", fontWeight = FontWeight.Bold)
            Text("이 위치로 인식하는 반경: ${radius.toInt()}m")
            Slider(value = radius, onValueChange = onRadiusChange, valueRange = 10f..100f, steps = 8)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("음성으로 읽어주기")
                Switch(checked = voice, onCheckedChange = onVoiceChange)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("백업 내보내기") }
                OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) { Text("가져오기") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteRow(note: DeliveryNote, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onEdit) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    note.title.ifBlank { "(이름 없음)" },
                    fontWeight = FontWeight.Bold,
                )
                Text(note.briefingText(), style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            Icon(
                Icons.Default.Delete,
                contentDescription = "삭제",
                modifier = Modifier.padding(start = 8.dp).clickable(onClick = onDelete),
            )
        }
    }
}

// --- small helpers ---------------------------------------------------------

private fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

private fun hasLocationPermission(context: Context): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
