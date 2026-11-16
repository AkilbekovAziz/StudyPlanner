package com.aziz.studyplanner.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.aziz.studyplanner.data.ActivityEntry
import com.aziz.studyplanner.data.ActivityType
import com.aziz.studyplanner.data.AssignmentStatus

/**
 * Room table for the activity history. There is deliberately no foreign key to
 * `assignments`: the log keeps "Deleted" entries, and an undone delete finds
 * its old history again because the assignment comes back with the same id.
 */
@Entity(
    tableName = "activity_log",
    indices = [Index(value = ["assignment_id"])],
)
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "assignment_id") val assignmentId: Long,
    @ColumnInfo(name = "assignment_title") val assignmentTitle: String,
    val type: ActivityType,
    @ColumnInfo(name = "from_status") val fromStatus: AssignmentStatus?,
    @ColumnInfo(name = "to_status") val toStatus: AssignmentStatus?,
    val message: String,
    val timestamp: Long,
)

fun ActivityEntity.toEntry() = ActivityEntry(
    id = id,
    assignmentId = assignmentId,
    assignmentTitle = assignmentTitle,
    type = type,
    fromStatus = fromStatus,
    toStatus = toStatus,
    message = message,
    timestamp = timestamp,
)
