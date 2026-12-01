package com.aziz.studyplanner.ui.navigation

/** Navigation Compose routes. Arguments are passed as `id` and read through SavedStateHandle. */
object Routes {
    const val ARG_ID = "id"

    const val PLANNER = "planner"
    const val LIBRARY = "library"
    const val PROGRESS = "progress"
    const val STATE_LAB = "state_lab"

    const val DETAIL = "assignment/{$ARG_ID}"
    const val FORM = "form?$ARG_ID={$ARG_ID}"

    fun detail(id: Long) = "assignment/$id"
    fun newAssignment() = "form"
    fun editAssignment(id: Long) = "form?$ARG_ID=$id"
}
