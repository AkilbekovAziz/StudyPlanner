package com.aziz.studyplanner

import android.app.Application
import com.aziz.studyplanner.data.AppContainer

class StudyPlannerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
