package com.aziz.studyplanner.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** CRUD access to the `assignments` table. Flow queries re-emit whenever the table changes. */
@Dao
interface AssignmentDao {

    @Query("SELECT * FROM assignments ORDER BY due_date ASC, id ASC")
    fun observeAll(): Flow<List<AssignmentEntity>>

    @Query("SELECT * FROM assignments WHERE id = :id")
    fun observeById(id: Long): Flow<AssignmentEntity?>

    @Query("SELECT * FROM assignments WHERE id = :id")
    suspend fun getById(id: Long): AssignmentEntity?

    @Insert
    suspend fun insert(assignment: AssignmentEntity): Long

    @Update
    suspend fun update(assignment: AssignmentEntity)

    @Delete
    suspend fun delete(assignment: AssignmentEntity)
}
