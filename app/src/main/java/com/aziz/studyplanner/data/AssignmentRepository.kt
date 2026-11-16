package com.aziz.studyplanner.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The single entry point the ViewModels use for assignment data. The UI never
 * talks to Room directly; it only sees this interface and the domain models.
 */
interface AssignmentRepository {
    val courses: List<Course>

    fun observeAssignments(): Flow<List<Assignment>>
    fun observeAssignment(id: Long): Flow<Assignment?>
    fun observeHistory(assignmentId: Long): Flow<List<ActivityEntry>>
    fun observeActivity(): Flow<List<ActivityEntry>>

    suspend fun getAssignment(id: Long): Assignment?

    /** Creates an assignment and returns its new id. */
    suspend fun addAssignment(draft: AssignmentDraft): Long
    suspend fun updateAssignment(id: Long, draft: AssignmentDraft)

    /** Moves an assignment through the workflow and records the change in the history. */
    suspend fun changeStatus(id: Long, target: AssignmentStatus, grade: Int? = null): Assignment

    /** Deletes an assignment and returns it so the deletion can be undone. */
    suspend fun deleteAssignment(id: Long): Assignment?
    suspend fun restoreAssignment(assignment: Assignment)

    suspend fun clearHistory()

    fun today(): LocalDate
}
