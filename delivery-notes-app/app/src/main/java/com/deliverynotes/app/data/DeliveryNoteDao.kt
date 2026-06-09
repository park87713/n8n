package com.deliverynotes.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DeliveryNoteDao {

    @Query("SELECT * FROM delivery_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DeliveryNote>>

    @Query("SELECT * FROM delivery_notes ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DeliveryNote>

    @Query("SELECT * FROM delivery_notes WHERE id = :id")
    suspend fun getById(id: Long): DeliveryNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: DeliveryNote): Long

    @Update
    suspend fun update(note: DeliveryNote)

    @Delete
    suspend fun delete(note: DeliveryNote)

    @Query("DELETE FROM delivery_notes")
    suspend fun clear()
}
