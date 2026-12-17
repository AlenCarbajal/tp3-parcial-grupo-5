package ar.edu.ort.vora.ui.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.ort.vora.data.repository.DetailResult
import ar.edu.ort.vora.data.repository.RefreshResult
import ar.edu.ort.vora.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val repository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState = _uiState.asStateFlow()

    init {
        observeWorkouts()
        refreshWorkouts()
    }

    private fun observeWorkouts() {
        viewModelScope.launch {
            repository.observeWorkouts().collect { workouts ->
                _uiState.update { state ->
                    state.copy(workouts = workouts)
                }
            }
        }
    }

    fun refreshWorkouts() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            val result = repository.refreshWorkouts()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    serverEmpty = result is RefreshResult.Empty,
                    error = (result as? RefreshResult.Failed)?.error
                )
            }
        }
    }

    fun loadWorkoutDetail(workoutId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingDetail = true, detailError = null)
            }

            val result = repository.getWorkoutDetail(workoutId)

            _uiState.update {
                when (result) {
                    is DetailResult.Fresh ->
                        it.copy(isLoadingDetail = false, selectedWorkout = result.workout, detailError = null)
                    is DetailResult.Cached ->
                        it.copy(isLoadingDetail = false, selectedWorkout = result.workout, detailError = result.error)
                    is DetailResult.Failed ->
                        it.copy(isLoadingDetail = false, selectedWorkout = null, detailError = result.error)
                }
            }
        }
    }

    fun clearSelectedWorkout() {
        _uiState.update {
            it.copy(selectedWorkout = null, detailError = null)
        }
    }
}
