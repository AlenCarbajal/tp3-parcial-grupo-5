package ar.edu.ort.vora.ui.workout

import ar.edu.ort.vora.domain.model.DataError
import ar.edu.ort.vora.domain.model.Workout

// Si hay datos (workouts o selectedWorkout) y además un error, lo que se ve es la copia de Room.
data class WorkoutUiState(
    val workouts: List<Workout> = emptyList(),
    val selectedWorkout: Workout? = null,
    val isLoading: Boolean = false,
    val isLoadingDetail: Boolean = false,
    // La última respuesta del servidor fue una lista vacía (Room puede seguir teniendo la copia).
    val serverEmpty: Boolean = false,
    val error: DataError? = null,
    val detailError: DataError? = null
)
