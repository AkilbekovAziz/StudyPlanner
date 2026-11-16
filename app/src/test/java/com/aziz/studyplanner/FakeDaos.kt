package com.aziz.studyplanner

import com.aziz.studyplanner.data.OfflineAssignmentRepository
import com.aziz.studyplanner.data.TransactionRunner
import com.aziz.studyplanner.data.local.ActivityDao
import com.aziz.studyplanner.data.local.ActivityEntity
import com.aziz.studyplanner.data.local.AssignmentDao
import com.aziz.studyplanner.data.local.AssignmentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/** In-memory DAOs that behave like Room's: every write re-emits the observing Flows. */
class FakeAssignmentDao : AssignmentDao {
    val rows = MutableStateFlow<List<AssignmentEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<AssignmentEntity>> =
        rows.map { list -> list.sortedWith(compareBy({ it.dueDateEpochDay }, { it.id })) }

    override fun observeById(id: Long): Flow<AssignmentEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun getById(id: Long): AssignmentEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun insert(assignment: AssignmentEntity): Long {
        val id = if (assignment.id == 0L) nextId++ else assignment.id.also { nextId = maxOf(nextId, it + 1) }
        check(rows.value.none { it.id == id }) { "UNIQUE constraint failed" }
        rows.update { it + assignment.copy(id = id) }
        return id
    }

    override suspend fun update(assignment: AssignmentEntity) =
        rows.update { list -> list.map { if (it.id == assignment.id) assignment else it } }

    override suspend fun delete(assignment: AssignmentEntity) = rows.update { list -> list.filterNot { it.id == assignment.id } }
}

class FakeActivityDao : ActivityDao {
    val rows = MutableStateFlow<List<ActivityEntity>>(emptyList())
    private var nextId = 1L

    override fun observeForAssignment(assignmentId: Long): Flow<List<ActivityEntity>> =
        observeAll().map { list -> list.filter { it.assignmentId == assignmentId } }

    override fun observeAll(): Flow<List<ActivityEntity>> =
        rows.map { list -> list.sortedWith(compareByDescending<ActivityEntity> { it.timestamp }.thenByDescending { it.id }) }

    override suspend fun insert(entry: ActivityEntity): Long {
        val id = nextId++
        rows.update { it + entry.copy(id = id) }
        return id
    }

    override suspend fun clear() = rows.update { emptyList() }
}

object NoTransaction : TransactionRunner {
    override suspend fun <R> run(block: suspend () -> R): R = block()
}

val TEST_TODAY: LocalDate = LocalDate.of(2026, 11, 16)

fun testRepository(
    assignmentDao: FakeAssignmentDao = FakeAssignmentDao(),
    activityDao: FakeActivityDao = FakeActivityDao(),
    today: LocalDate = TEST_TODAY,
): OfflineAssignmentRepository {
    var time = 1_000L
    return OfflineAssignmentRepository(assignmentDao, activityDao, NoTransaction, clock = { time++ }, todayProvider = { today })
}
