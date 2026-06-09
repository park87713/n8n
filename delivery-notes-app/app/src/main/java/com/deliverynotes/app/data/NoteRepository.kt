package com.deliverynotes.app.data

import android.content.Context
import com.deliverynotes.app.util.GeoUtils
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

/** A note together with how far it is from a query point. */
data class NearbyNote(val note: DeliveryNote, val distanceMeters: Double)

class NoteRepository(private val dao: DeliveryNoteDao) {

    fun observeAll(): Flow<List<DeliveryNote>> = dao.observeAll()

    suspend fun getById(id: Long): DeliveryNote? = dao.getById(id)

    suspend fun upsert(note: DeliveryNote): Long =
        if (note.id == 0L) {
            dao.insert(note)
        } else {
            dao.update(note.copy(updatedAt = System.currentTimeMillis()))
            note.id
        }

    suspend fun delete(note: DeliveryNote) = dao.delete(note)

    /**
     * Notes within [radiusMeters] of the given point, nearest first.
     * Counts are small for personal use, so we filter in memory.
     */
    suspend fun findNearby(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
    ): List<NearbyNote> =
        dao.getAll()
            .map { note ->
                NearbyNote(
                    note = note,
                    distanceMeters = GeoUtils.distanceMeters(
                        latitude, longitude, note.latitude, note.longitude,
                    ),
                )
            }
            .filter { it.distanceMeters <= radiusMeters }
            .sortedBy { it.distanceMeters }

    // ---- Backup (export / import) ---------------------------------------

    /** Serialises every note to a JSON string suitable for a backup file. */
    suspend fun exportToJson(): String {
        val array = JSONArray()
        for (note in dao.getAll()) {
            array.put(
                JSONObject().apply {
                    put("title", note.title)
                    put("latitude", note.latitude)
                    put("longitude", note.longitude)
                    put("doorCode", note.doorCode)
                    put("entryTips", note.entryTips)
                    put("parking", note.parking)
                    put("caution", note.caution)
                    put("memo", note.memo)
                    put("createdAt", note.createdAt)
                    put("updatedAt", note.updatedAt)
                },
            )
        }
        return JSONObject().apply {
            put("version", 1)
            put("notes", array)
        }.toString(2)
    }

    /** Restores notes from a backup string. Returns how many were imported. */
    suspend fun importFromJson(json: String): Int {
        val array = JSONObject(json).optJSONArray("notes") ?: JSONArray()
        var count = 0
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            dao.insert(
                DeliveryNote(
                    title = o.optString("title"),
                    latitude = o.getDouble("latitude"),
                    longitude = o.getDouble("longitude"),
                    doorCode = o.optString("doorCode"),
                    entryTips = o.optString("entryTips"),
                    parking = o.optString("parking"),
                    caution = o.optString("caution"),
                    memo = o.optString("memo"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                ),
            )
            count++
        }
        return count
    }

    companion object {
        fun from(context: Context): NoteRepository =
            NoteRepository(AppDatabase.get(context).noteDao())
    }
}
