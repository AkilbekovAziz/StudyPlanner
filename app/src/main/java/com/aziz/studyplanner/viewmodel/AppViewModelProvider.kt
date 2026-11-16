package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aziz.studyplanner.StudyPlannerApplication

/** Creates every ViewModel with the repository from [StudyPlannerApplication.container]. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { PlannerViewModel(repository()) }
        initializer { AssignmentDetailViewModel(createSavedStateHandle(), repository()) }
        initializer { AssignmentFormViewModel(createSavedStateHandle(), repository()) }
        initializer { StatsViewModel(repository()) }
        initializer { StateLabViewModel() }
    }

    private fun CreationExtras.repository() =
        (this[APPLICATION_KEY] as StudyPlannerApplication).container.assignmentRepository
}
