package com.aziz.studyplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.aziz.studyplanner.data.Assignment
import com.aziz.studyplanner.data.AssignmentStatus
import com.aziz.studyplanner.data.CourseCatalog
import com.aziz.studyplanner.data.Priority
import java.time.LocalDate

/** Room table that stores assignments. Dates are stored as epoch days. */
@Entity(tableName = "assignments")
data class AssignmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "course_code") val courseCode: String,
    @ColumnInfo(name = "due_date") val dueDateEpochDay: Long,
    val priority: Priority,
    val notes: String,
    val status: AssignmentStatus,
    val grade: Int?,
    @ColumnInfo(name = "submitted_on") val submittedOnEpochDay: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

fun AssignmentEntity.toAssignment() = Assignment(
    id = id,
    title = title,
    course = CourseCatalog.byCode(courseCode),
    dueDate = LocalDate.ofEpochDay(dueDateEpochDay),
    priority = priority,
    notes = notes,
    status = status,
    grade = grade,
    submittedOn = submittedOnEpochDay?.let(LocalDate::ofEpochDay),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Assignment.toEntity() = AssignmentEntity(
    id = id,
    title = title,
    courseCode = course.code,
    dueDateEpochDay = dueDate.toEpochDay(),
    priority = priority,
    notes = notes,
    status = status,
    grade = grade,
    submittedOnEpochDay = submittedOn?.toEpochDay(),
    createdAt = createdAt,
    updatedAt = updatedAt,
)
