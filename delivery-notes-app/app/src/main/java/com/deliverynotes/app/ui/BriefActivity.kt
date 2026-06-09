package com.deliverynotes.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.lifecycleScope
import com.deliverynotes.app.DeliveryNotesApp
import com.deliverynotes.app.data.DeliveryNote
import com.deliverynotes.app.data.NearbyNote
import com.deliverynotes.app.location.LocationProvider
import com.deliverynotes.app.tts.Speaker
import kotlinx.coroutines.launch

/**
 * Transparent activity opened by the floating button. It reads the current
 * location once, then decides what to show:
 *  - exactly one nearby note  -> briefing (spoken if enabled)
 *  - several nearby notes      -> picker
 *  - none                      -> save form for a new note here
 */
class BriefActivity : ComponentActivity() {

    private sealed interface UiState {
        data object Loading : UiState
        data object NoLocation : UiState
        data class Briefing(val note: DeliveryNote) : UiState
        data class Picker(val notes: List<NearbyNote>) : UiState
        data class SaveNew(val lat: Double, val lon: Double) : UiState
    }

    private lateinit var speaker: Speaker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as DeliveryNotesApp
        speaker = Speaker(this)

        setContent {
            MaterialTheme {
                var state by remember { mutableStateOf<UiState>(UiState.Loading) }

                // Resolve location + nearby notes once.
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    val loc = LocationProvider(this@BriefActivity).current()
                    if (loc == null) {
                        state = UiState.NoLocation
                        return@LaunchedEffect
                    }
                    val (lat, lon) = loc
                    val nearby = app.repository.findNearby(lat, lon, app.settings.matchRadiusMeters.toDouble())
                    state = when {
                        nearby.isEmpty() -> UiState.SaveNew(lat, lon)
                        nearby.size == 1 -> UiState.Briefing(nearby.first().note).also {
                            if (app.settings.voiceEnabled) speaker.speak(nearby.first().note.briefingText())
                        }
                        else -> UiState.Picker(nearby)
                    }
                }

                Dialog(onDismissRequest = { finish() }) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            when (val s = state) {
                                UiState.Loading -> LoadingView()
                                UiState.NoLocation -> MessageView("위치를 가져올 수 없습니다.\n위치 권한과 GPS를 확인해 주세요.") { finish() }
                                is UiState.Briefing -> BriefingView(s.note) { finish() }
                                is UiState.Picker -> PickerView(
                                    notes = s.notes,
                                    onPick = { picked ->
                                        if (app.settings.voiceEnabled) speaker.speak(picked.briefingText())
                                        state = UiState.Briefing(picked)
                                    },
                                    onDismiss = { finish() },
                                )
                                is UiState.SaveNew -> Column {
                                    Text("이 위치에 메모 저장", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "근처에 저장된 메모가 없습니다. 새로 기록해 두면 다음에 자동으로 보여드려요.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                    NoteEditor(
                                        initial = DeliveryNote(latitude = s.lat, longitude = s.lon),
                                        onSave = { note ->
                                            lifecycleScope.launch {
                                                app.repository.upsert(note)
                                                finish()
                                            }
                                        },
                                        onCancel = { finish() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        speaker.shutdown()
    }
}

@Composable
private fun LoadingView() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator()
        Text("현재 위치 확인 중…")
    }
}

@Composable
private fun MessageView(message: String, onDismiss: () -> Unit) {
    Column {
        Text(message)
        TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) { Text("닫기") }
    }
}

@Composable
private fun BriefingView(note: DeliveryNote, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(note.title.ifBlank { "메모" }, style = MaterialTheme.typography.titleLarge)
        if (note.doorCode.isNotBlank()) BriefLine("🔑 현관 비번", note.doorCode)
        if (note.entryTips.isNotBlank()) BriefLine("🚪 진입", note.entryTips)
        if (note.parking.isNotBlank()) BriefLine("🅿️ 주차", note.parking)
        if (note.caution.isNotBlank()) BriefLine("⚠️ 주의", note.caution)
        if (note.memo.isNotBlank()) BriefLine("📝", note.memo)
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("확인")
        }
    }
}

@Composable
private fun BriefLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PickerView(notes: List<NearbyNote>, onPick: (DeliveryNote) -> Unit, onDismiss: () -> Unit) {
    Column {
        Text("근처 메모 선택", style = MaterialTheme.typography.titleLarge)
        Text("가까운 순서입니다.", style = MaterialTheme.typography.bodySmall)
        LazyColumn(
            modifier = Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(notes, key = { it.note.id }) { nearby ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .clickableRow { onPick(nearby.note) },
                    ) {
                        Text(
                            nearby.note.title.ifBlank { "(이름 없음)" },
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${nearby.distanceMeters.toInt()}m · ${nearby.note.briefingText()}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.padding(top = 8.dp)) { Text("닫기") }
    }
}

private fun Modifier.clickableRow(onClick: () -> Unit): Modifier =
    this.then(androidx.compose.foundation.clickable(onClick = onClick))
