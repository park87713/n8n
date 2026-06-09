package com.deliverynotes.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A delivery note pinned to a physical location.
 *
 * Fields are split into the things a rider actually needs at the door so the
 * spoken briefing can be short and useful (e.g. "현관 비번 1234, 후문으로 진입").
 * Any field may be blank.
 */
@Entity(tableName = "delivery_notes")
data class DeliveryNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,

    /** Human label for the place, e.g. "행복아파트 101동". */
    val title: String = "",

    val latitude: Double,
    val longitude: Double,

    /** 공동현관 비밀번호 */
    val doorCode: String = "",
    /** 진입 요령 (후문, 지하주차장, 엘리베이터 위치 등) */
    val entryTips: String = "",
    /** 주차/정차 팁 */
    val parking: String = "",
    /** 주의사항 (개 있음, 벨 누르지 마세요 등) */
    val caution: String = "",
    /** 그 외 자유 메모 */
    val memo: String = "",

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    /** Builds a single spoken/printed briefing line from the non-empty fields. */
    fun briefingText(): String {
        val parts = buildList {
            if (title.isNotBlank()) add(title)
            if (doorCode.isNotBlank()) add("현관 비번 $doorCode")
            if (entryTips.isNotBlank()) add(entryTips)
            if (parking.isNotBlank()) add("주차 $parking")
            if (caution.isNotBlank()) add("주의, $caution")
            if (memo.isNotBlank()) add(memo)
        }
        return if (parts.isEmpty()) "저장된 메모 내용이 없습니다." else parts.joinToString(". ")
    }
}
