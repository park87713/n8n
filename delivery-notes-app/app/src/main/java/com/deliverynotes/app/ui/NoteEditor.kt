package com.deliverynotes.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.deliverynotes.app.data.DeliveryNote

/**
 * Reusable form for creating/editing a [DeliveryNote]. The caller supplies the
 * coordinates (current GPS for a new note, or the note's stored location).
 */
@Composable
fun NoteEditor(
    initial: DeliveryNote,
    onSave: (DeliveryNote) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var title by remember { mutableStateOf(initial.title) }
    var doorCode by remember { mutableStateOf(initial.doorCode) }
    var entryTips by remember { mutableStateOf(initial.entryTips) }
    var parking by remember { mutableStateOf(initial.parking) }
    var caution by remember { mutableStateOf(initial.caution) }
    var memo by remember { mutableStateOf(initial.memo) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Field("장소 이름 (예: 행복아파트 101동)", title, KeyboardCapitalization.Sentences) { title = it }
        Field("🔑 현관 비밀번호", doorCode, KeyboardCapitalization.None) { doorCode = it }
        Field("🚪 진입 요령 (후문/지하주차장/엘베 위치)", entryTips, KeyboardCapitalization.Sentences) { entryTips = it }
        Field("🅿️ 주차/정차 팁", parking, KeyboardCapitalization.Sentences) { parking = it }
        Field("⚠️ 주의사항 (개 있음, 벨 누르지 마세요)", caution, KeyboardCapitalization.Sentences) { caution = it }
        Field("📝 기타 메모", memo, KeyboardCapitalization.Sentences) { memo = it }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Arrangement.End),
        ) {
            TextButton(onClick = onCancel) { Text("취소") }
            Button(onClick = {
                onSave(
                    initial.copy(
                        title = title.trim(),
                        doorCode = doorCode.trim(),
                        entryTips = entryTips.trim(),
                        parking = parking.trim(),
                        caution = caution.trim(),
                        memo = memo.trim(),
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }) { Text("저장") }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    capitalization: KeyboardCapitalization,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = false,
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = KeyboardType.Text,
        ),
    )
}
