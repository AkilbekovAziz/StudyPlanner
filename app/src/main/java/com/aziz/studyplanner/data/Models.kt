package com.aziz.studyplanner.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Priority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

data class Course(
    val code: String,
    val name: String,
)

data class Assignment(
    val id: Int,
    val title: String,
    val course: Course,
    val dueDate: LocalDate,
    val priority: Priority,
    val notes: String = "",
    val isDone: Boolean = false,
) {
    fun daysLeft(today: LocalDate): Long = ChronoUnit.DAYS.between(today, dueDate)

    fun isOverdue(today: LocalDate): Boolean = !isDone && dueDate.isBefore(today)
}
