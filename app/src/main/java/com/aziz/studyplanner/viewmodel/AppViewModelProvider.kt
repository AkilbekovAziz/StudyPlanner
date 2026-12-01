package com.aziz.studyplanner.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aziz.studyplanner.StudyPlannerApplication

/** Creates every ViewModel with the repositories from [StudyPlannerApplication.container]. */
object AppViewModelProvider {
    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { PlannerViewModel(repository()) }
        initializer { AssignmentDetailViewModel(createSavedStateHandle(), repository()) }
        initializer { AssignmentFormViewModel(createSavedStateHandle(), repository()) }
        initializer { StatsViewModel(repository()) }
        initializer { LibraryViewModel(container().bookRepository, repository()) }
        initializer { StateLabViewModel() }
    }

    private fun CreationExtras.container() = (this[APPLICATION_KEY] as StudyPlannerApplication).container

    private fun CreationExtras.repository() = container().assignmentRepository
}
