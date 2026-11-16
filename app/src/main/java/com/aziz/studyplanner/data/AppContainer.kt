package com.aziz.studyplanner.data

import android.content.Context
import androidx.room.withTransaction
import com.aziz.studyplanner.data.local.StudyDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Simple manual dependency injection: creates the database and the repository once per app process. */
class AppContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: StudyDatabase by lazy { StudyDatabase.getInstance(context, applicationScope) }

    val assignmentRepository: AssignmentRepository by lazy {
        OfflineAssignmentRepository(
            assignmentDao = database.assignmentDao(),
            activityDao = database.activityDao(),
            transaction = object : TransactionRunner {
                override suspend fun <R> run(block: suspend () -> R): R = database.withTransaction { block() }
            },
        )
    }
}
