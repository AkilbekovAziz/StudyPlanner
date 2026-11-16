package com.aziz.studyplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Database(
    entities = [AssignmentEntity::class, ActivityEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class StudyDatabase : RoomDatabase() {

    abstract fun assignmentDao(): AssignmentDao
    abstract fun activityDao(): ActivityDao

    companion object {
        @Volatile
        private var instance: StudyDatabase? = null

        /**
         * Returns the single database instance. The first time the database file
         * is created, a few sample assignments are inserted so the app is not empty.
         */
        fun getInstance(context: Context, scope: CoroutineScope): StudyDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, StudyDatabase::class.java, "study_planner.db")
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch {
                                val database = getInstance(context, scope)
                                database.withTransaction {
                                    SampleData.seed(database.assignmentDao(), database.activityDao())
                                }
                            }
                        }
                    })
                    .build()
                    .also { instance = it }
            }
    }
}
