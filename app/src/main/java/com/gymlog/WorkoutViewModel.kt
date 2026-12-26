package com.gymlog

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ExerciseDetails(
    val exercise: Exercise,
    val sets: List<ExerciseSet>,
)

data class WorkoutUiState(
    val workouts: List<Workout> = emptyList(),
    val selectedWorkout: Workout? = null,
    val exercises: List<ExerciseDetails> = emptyList(),
    val exerciseNames: List<String> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class WorkoutViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val database = Database(application)
    private val mutex = Mutex()
    private val mutableState = MutableStateFlow(WorkoutUiState())
    val state: StateFlow<WorkoutUiState> = mutableState.asStateFlow()
    private var selectedId: Long? = null

    init {
        refresh()
    }

    fun openWorkout(id: Long) = perform { selectedId = id }

    fun showHistory() = perform { selectedId = null }

    fun saveWorkout(
        id: Long?,
        name: String,
        date: String,
    ) = perform {
        selectedId = database.saveWorkout(id, name, date)
    }

    fun deleteWorkout(id: Long) =
        perform {
            database.deleteWorkout(id)
            selectedId = null
        }

    fun addExercise(
        workoutId: Long,
        name: String,
    ) = perform { database.addExercise(workoutId, name) }

    fun deleteExercise(id: Long) = perform { database.deleteExercise(id) }

    fun saveSet(
        exerciseId: Long,
        id: Long?,
        weight: Double,
        reps: Int,
    ) = perform {
        database.saveSet(exerciseId, id, weight, reps)
    }

    fun deleteSet(id: Long) = perform { database.deleteSet(id) }

    fun refresh() = perform { }

    private fun perform(action: () -> Unit) {
        viewModelScope.launch {
            mutex.withLock {
                try {
                    val updated =
                        withContext(Dispatchers.IO) {
                            action()
                            val workout = selectedId?.let(database::workout)
                            val exercises =
                                workout
                                    ?.let { current ->
                                        database.exercises(current.id).map { ExerciseDetails(it, database.sets(it.id)) }
                                    }.orEmpty()
                            WorkoutUiState(
                                workouts = database.workouts(),
                                selectedWorkout = workout,
                                exercises = exercises,
                                exerciseNames = database.exerciseNames(),
                                loading = false,
                            )
                        }
                    mutableState.value = updated
                } catch (error: Exception) {
                    if (error is kotlinx.coroutines.CancellationException) throw error
                    mutableState.value = mutableState.value.copy(loading = false, error = "Не удалось сохранить или загрузить данные")
                }
            }
        }
    }

    fun dismissError() {
        mutableState.value = mutableState.value.copy(error = null)
    }

    override fun onCleared() {
        super.onCleared()
        database.close()
    }
}
