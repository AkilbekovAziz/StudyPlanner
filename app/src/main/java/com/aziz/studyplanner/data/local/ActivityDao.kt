package com.aziz.studyplanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Access to the `activity_log` table (history of every change). */
@Dao
interface ActivityDao {

    @Query("SELECT * FROM activity_log WHERE assignment_id = :assignmentId ORDER BY timestamp DESC, id DESC")
    fun observeForAssignment(assignmentId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity_log ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<ActivityEntity>>

    @Insert
    suspend fun insert(entry: ActivityEntity): Long

    @Query("DELETE FROM activity_log")
    suspend fun clear()
}
