package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EditHistoryDao {

    @Query("SELECT * FROM edit_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<EditHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: EditHistoryEntity)

    @Query("DELETE FROM edit_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM edit_history")
    suspend fun clearAll()
}
