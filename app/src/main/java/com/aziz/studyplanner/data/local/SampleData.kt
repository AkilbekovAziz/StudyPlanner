package com.aziz.studyplanner.data.local

import com.aziz.studyplanner.data.ActivityType
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Priority
import java.time.LocalDate
import java.time.ZoneId

/** Inserted once, when the database file is first created. */
object SampleData {

    suspend fun seed(
        assignmentDao: AssignmentDao,
        activityDao: ActivityDao,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault(),
    ) {
        fun millis(daysAgo: Long, hour: Int = 10) =
            today.minusDays(daysAgo).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

        data class Seed(
            val title: String,
            val course: String,
            val dueInDays: Long,
            val priority: Priority,
            val notes: String,
            val status: AssignmentStatus,
            val grade: Int? = null,
            val submittedDaysAgo: Long? = null,
        )

        val seeds = listOf(
            Seed("Task 3: Room and MVVM app", "MP", 7, Priority.HIGH,
                "Room, Navigation Compose, list/detail/form screens.", AssignmentStatus.IN_PROGRESS),
            Seed("Read paper on Raft consensus", "DS", 3, Priority.MEDIUM,
                "Summarise leader election in one page.", AssignmentStatus.TODO),
            Seed("Linear regression lab", "ML", 1, Priority.HIGH,
                "Notebook with gradient descent from scratch.", AssignmentStatus.TODO),
            Seed("Literature review outline", "RM", 12, Priority.LOW, "", AssignmentStatus.TODO),
            Seed("Quiz 1 preparation", "ML", -2, Priority.MEDIUM, "", AssignmentStatus.TODO),
            Seed("Task 2: Jetpack Compose app", "MP", -5, Priority.HIGH,
                "Compose + ViewModel, README and screenshots.", AssignmentStatus.SUBMITTED, submittedDaysAgo = 6),
            Seed("HW1: Kotlin console app", "MP", -30, Priority.MEDIUM,
                "Submitted and graded.", AssignmentStatus.GRADED, grade = 92, submittedDaysAgo = 31),
        )

        seeds.forEachIndexed { index, seed ->
            val created = millis(daysAgo = 35L - index)
            val submittedOn = seed.submittedDaysAgo?.let { today.minusDays(it) }
            val id = assignmentDao.insert(
                AssignmentEntity(
                    title = seed.title,
                    courseCode = seed.course,
                    dueDateEpochDay = today.plusDays(seed.dueInDays).toEpochDay(),
                    priority = seed.priority,
                    notes = seed.notes,
                    status = seed.status,
                    grade = seed.grade,
                    submittedOnEpochDay = submittedOn?.toEpochDay(),
                    createdAt = created,
                    updatedAt = created,
                )
            )

            fun log(type: ActivityType, from: AssignmentStatus?, to: AssignmentStatus?, message: String, at: Long) =
                ActivityEntity(
                    assignmentId = id, assignmentTitle = seed.title, type = type,
                    fromStatus = from, toStatus = to, message = message, timestamp = at,
                )

            activityDao.insert(log(ActivityType.CREATED, null, AssignmentStatus.TODO, "Created", created))
            if (seed.status != AssignmentStatus.TODO) {
                val startedAt = created + 60 * 60 * 1000
                activityDao.insert(log(ActivityType.STATUS_CHANGED, AssignmentStatus.TODO,
                    AssignmentStatus.IN_PROGRESS, "To do → In progress", startedAt))
            }
            if (seed.submittedDaysAgo != null) {
                activityDao.insert(log(ActivityType.STATUS_CHANGED, AssignmentStatus.IN_PROGRESS,
                    AssignmentStatus.SUBMITTED, "In progress → Submitted", millis(seed.submittedDaysAgo, 18)))
            }
            if (seed.grade != null && seed.submittedDaysAgo != null) {
                activityDao.insert(log(ActivityType.GRADED, AssignmentStatus.SUBMITTED, AssignmentStatus.GRADED,
                    "Graded ${seed.grade}/100", millis(seed.submittedDaysAgo - 7, 12)))
            }
        }
    }
}
