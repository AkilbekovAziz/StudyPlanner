package com.aziz.studyplanner.data

import com.aziz.studyplanner.data.local.ActivityDao
import com.aziz.studyplanner.data.local.ActivityEntity
import com.aziz.studyplanner.data.local.AssignmentDao
import com.aziz.studyplanner.data.local.toAssignment
import com.aziz.studyplanner.data.local.toEntity
import com.aziz.studyplanner.data.local.toEntry
import com.aziz.studyplanner.domain.StatusWorkflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Runs a block in one database transaction (Room's `withTransaction` in the app, a plain call in tests). */
interface TransactionRunner {
    suspend fun <R> run(block: suspend () -> R): R
}

/** [AssignmentRepository] backed by the Room database. */
class OfflineAssignmentRepository(
    private val assignmentDao: AssignmentDao,
    private val activityDao: ActivityDao,
    private val transaction: TransactionRunner,
    private val clock: () -> Long = System::currentTimeMillis,
    private val todayProvider: () -> LocalDate = LocalDate::now,
) : AssignmentRepository {

    override val courses: List<Course> = CourseCatalog.courses

    override fun today(): LocalDate = todayProvider()

    override fun observeAssignments(): Flow<List<Assignment>> =
        assignmentDao.observeAll().map { list -> list.map { it.toAssignment() } }

    override fun observeAssignment(id: Long): Flow<Assignment?> =
        assignmentDao.observeById(id).map { it?.toAssignment() }

    override fun observeHistory(assignmentId: Long): Flow<List<ActivityEntry>> =
        activityDao.observeForAssignment(assignmentId).map { list -> list.map { it.toEntry() } }

    override fun observeActivity(): Flow<List<ActivityEntry>> =
        activityDao.observeAll().map { list -> list.map { it.toEntry() } }

    override suspend fun getAssignment(id: Long): Assignment? = assignmentDao.getById(id)?.toAssignment()

    override suspend fun addAssignment(draft: AssignmentDraft): Long = transaction.run {
        val now = clock()
        val assignment = Assignment(
            id = 0,
            title = draft.title.trim(),
            course = CourseCatalog.byCode(draft.courseCode),
            dueDate = draft.dueDate,
            priority = draft.priority,
            notes = draft.notes.trim(),
            createdAt = now,
            updatedAt = now,
        )
        val id = assignmentDao.insert(assignment.toEntity())
        log(assignment.copy(id = id), ActivityType.CREATED, null, AssignmentStatus.TODO, "Created")
        id
    }

    override suspend fun updateAssignment(id: Long, draft: AssignmentDraft) = transaction.run {
        val current = requireNotNull(assignmentDao.getById(id)?.toAssignment()) { "Assignment $id not found" }
        val updated = current.copy(
            title = draft.title.trim(),
            course = CourseCatalog.byCode(draft.courseCode),
            dueDate = draft.dueDate,
            priority = draft.priority,
            notes = draft.notes.trim(),
            updatedAt = clock(),
        )
        if (updated != current.copy(updatedAt = updated.updatedAt)) {
            assignmentDao.update(updated.toEntity())
            log(updated, ActivityType.EDITED, null, null, describeEdit(current, updated))
        }
    }

    override suspend fun changeStatus(id: Long, target: AssignmentStatus, grade: Int?): Assignment = transaction.run {
        val current = requireNotNull(assignmentDao.getById(id)?.toAssignment()) { "Assignment $id not found" }
        val updated = StatusWorkflow.apply(current, target, grade, todayProvider(), clock())
        assignmentDao.update(updated.toEntity())
        val type = if (target == AssignmentStatus.GRADED) ActivityType.GRADED else ActivityType.STATUS_CHANGED
        log(updated, type, current.status, updated.status, StatusWorkflow.describe(current, updated))
        updated
    }

    override suspend fun deleteAssignment(id: Long): Assignment? = transaction.run {
        val entity = assignmentDao.getById(id) ?: return@run null
        assignmentDao.delete(entity)
        val assignment = entity.toAssignment()
        log(assignment, ActivityType.DELETED, assignment.status, null, "Deleted")
        assignment
    }

    override suspend fun restoreAssignment(assignment: Assignment) = transaction.run {
        if (assignmentDao.getById(assignment.id) == null) {
            assignmentDao.insert(assignment.toEntity())
            log(assignment, ActivityType.RESTORED, null, assignment.status, "Restored")
        }
    }

    override suspend fun clearHistory() = activityDao.clear()

    private suspend fun log(
        assignment: Assignment,
        type: ActivityType,
        from: AssignmentStatus?,
        to: AssignmentStatus?,
        message: String,
    ) {
        activityDao.insert(
            ActivityEntity(
                assignmentId = assignment.id,
                assignmentTitle = assignment.title,
                type = type,
                fromStatus = from,
                toStatus = to,
                message = message,
                timestamp = clock(),
            )
        )
    }

    private fun describeEdit(old: Assignment, new: Assignment): String {
        val changed = buildList {
            if (old.title != new.title) add("title")
            if (old.course != new.course) add("course")
            if (old.dueDate != new.dueDate) add("due date")
            if (old.priority != new.priority) add("priority")
            if (old.notes != new.notes) add("notes")
        }
        return "Edited " + changed.joinToString(", ")
    }
}
