package com.aziz.studyplanner.domain

import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.Course
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class CourseProgress(val course: Course, val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
}

data class DayCount(val date: LocalDate, val count: Int)

data class Stats(
    val total: Int = 0,
    val byStatus: Map<AssignmentStatus, Int> = AssignmentStatus.entries.associateWith { 0 },
    val completionRate: Float = 0f,
    val overdue: Int = 0,
    val onTime: Int = 0,
    val late: Int = 0,
    val averageGrade: Int? = null,
    val perCourse: List<CourseProgress> = emptyList(),
    val submissionsLast7Days: List<DayCount> = emptyList(),
    val streakDays: Int = 0,
)

/** Turns the stored assignments and history into the numbers on the Progress screen. */
object StatsCalculator {

    fun compute(
        assignments: List<Assignment>,
        history: List<ActivityEntry>,
        courses: List<Course>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Stats {
        val done = assignments.filter { it.isDone }
        val grades = assignments.mapNotNull { it.grade }

        // Days on which something was submitted, taken from the history.
        val submissionDays = history
            .filter { it.toStatus == AssignmentStatus.SUBMITTED }
            .map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        val last7 = (6 downTo 0).map { back ->
            val day = today.minusDays(back.toLong())
            DayCount(day, submissionDays.count { it == day })
        }

        // Activity streak: consecutive days, ending today or yesterday, with any recorded activity.
        val activeDays = history.map { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }.toSet()
        var cursor = if (today in activeDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in activeDays) {
            streak++
            cursor = cursor.minusDays(1)
        }

        return Stats(
            total = assignments.size,
            byStatus = AssignmentStatus.entries.associateWith { status -> assignments.count { it.status == status } },
            completionRate = if (assignments.isEmpty()) 0f else done.size.toFloat() / assignments.size,
            overdue = assignments.count { it.isOverdue(today) },
            onTime = done.count { !it.submittedLate },
            late = done.count { it.submittedLate },
            averageGrade = if (grades.isEmpty()) null else grades.average().roundToInt(),
            perCourse = courses.map { course ->
                val inCourse = assignments.filter { it.course.code == course.code }
                CourseProgress(course, inCourse.count { it.isDone }, inCourse.size)
            }.filter { it.total > 0 },
            submissionsLast7Days = last7,
            streakDays = streak,
        )
    }
}
