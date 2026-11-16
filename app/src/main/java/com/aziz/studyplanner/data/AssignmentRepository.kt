package com.aziz.studyplanner.data

import java.time.LocalDate

/**
 * In-memory data source. Holds the course catalogue and creates the
 * starting list of assignments relative to [today].
 */
class AssignmentRepository(private val today: LocalDate) {

    val courses = listOf(
        Course("MP", "Mobile Programming"),
        Course("ML", "Machine Learning"),
        Course("DS", "Distributed Systems"),
        Course("RM", "Research Methods"),
    )

    private var nextId = 1

    fun newId(): Int = nextId++

    fun initialAssignments(): List<Assignment> {
        val (mp, ml, ds, rm) = courses
        return listOf(
            Assignment(newId(), "Task 2: Jetpack Compose app", mp, today.plusDays(7), Priority.HIGH,
                notes = "Kotlin + Compose + ViewModel, README and screenshots."),
            Assignment(newId(), "Read paper on Raft consensus", ds, today.plusDays(3), Priority.MEDIUM,
                notes = "Summarise leader election in one page."),
            Assignment(newId(), "Linear regression lab", ml, today.plusDays(1), Priority.HIGH,
                notes = "Notebook with gradient descent from scratch."),
            Assignment(newId(), "Literature review outline", rm, today.plusDays(12), Priority.LOW),
            Assignment(newId(), "HW1: Kotlin console app", mp, today.minusDays(14), Priority.MEDIUM,
                notes = "Submitted.", isDone = true),
            Assignment(newId(), "Quiz 1 preparation", ml, today.minusDays(2), Priority.MEDIUM),
        )
    }
}
