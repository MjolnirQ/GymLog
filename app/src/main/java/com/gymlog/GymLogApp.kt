package com.gymlog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val Green = Color(0xFF1F533D)
private val Background = Color(0xFFF5F7F2)
private val Muted = Color(0xFF66746C)

@Composable
fun GymLogApp(viewModel: WorkoutViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editingWorkout by remember { mutableStateOf(false) }
    var addingExercise by remember { mutableStateOf(false) }
    var editingSet by remember { mutableStateOf<Pair<Long, ExerciseSet?>?>(null) }
    var confirmation by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val workout = state.selectedWorkout

    BackHandler(enabled = workout != null && !editingWorkout && !addingExercise && editingSet == null && confirmation == null) {
        viewModel.showHistory()
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = Green, background = Background, surface = Color.White)) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            if (state.loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (workout == null) {
                HistoryScreen(state.workouts, { editingWorkout = true }, viewModel::openWorkout)
            } else {
                WorkoutScreen(
                    workout = workout,
                    exercises = state.exercises,
                    onBack = viewModel::showHistory,
                    onEdit = { editingWorkout = true },
                    onAddExercise = { addingExercise = true },
                    onEditSet = { exerciseId, set -> editingSet = exerciseId to set },
                    onDeleteExercise = { id -> confirmation = "Удалить упражнение и его подходы?" to { viewModel.deleteExercise(id) } },
                    onDeleteWorkout = {
                        confirmation =
                            "Удалить тренировку со всеми упражнениями и подходами?" to { viewModel.deleteWorkout(workout.id) }
                    },
                )
            }
        }
        if (editingWorkout) {
            WorkoutDialog(workout, onDismiss = { editingWorkout = false }) { name, date ->
                viewModel.saveWorkout(workout?.id, name, date)
                editingWorkout = false
            }
        }
        if (addingExercise && workout != null) {
            ExerciseDialog(state.exerciseNames, onDismiss = { addingExercise = false }) { name ->
                viewModel.addExercise(workout.id, name)
                addingExercise = false
            }
        }
        editingSet?.let { (exerciseId, set) ->
            SetDialog(set, onDismiss = { editingSet = null }, onSave = { weight, reps ->
                viewModel.saveSet(exerciseId, set?.id, weight, reps)
                editingSet = null
            }, onDelete = {
                editingSet = null
                if (set != null) confirmation = "Удалить подход?" to { viewModel.deleteSet(set.id) }
            })
        }
        confirmation?.let { (message, action) ->
            AlertDialog(
                onDismissRequest = { confirmation = null },
                title = { Text(message) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmation = null
                        action()
                    }) { Text("Удалить") }
                },
                dismissButton = { TextButton(onClick = { confirmation = null }) { Text("Отмена") } },
            )
        }
        state.error?.let { message ->
            AlertDialog(
                onDismissRequest = viewModel::dismissError,
                text = { Text(message) },
                confirmButton = { TextButton(onClick = viewModel::dismissError) { Text("OK") } },
            )
        }
    }
}

@Composable
private fun HistoryScreen(
    workouts: List<Workout>,
    onCreate: () -> Unit,
    onOpen: (Long) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
    ) {
        item {
            Text("GYMLOG", color = Green, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(12.dp))
            Text("Тренировки", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Ваш дневник тренировок", color = Muted)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onCreate,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) { Text("+  Новая тренировка") }
            Spacer(Modifier.height(20.dp))
            Text("ИСТОРИЯ", color = Muted, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
        if (workouts.isEmpty()) {
            item { InfoCard("Пока тренировок нет", "Создайте первую тренировку, чтобы записать упражнения и подходы.") }
        }
        items(workouts, key = { it.id }) { workout ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpen(workout.id) },
                colors = CardDefaults.cardColors(containerColor = Color.White),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(workout.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${workout.date}   ·   Открыть →", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    description: String,
) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, color = Muted)
        }
    }
}

@Composable
private fun WorkoutScreen(
    workout: Workout,
    exercises: List<ExerciseDetails>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onAddExercise: () -> Unit,
    onEditSet: (Long, ExerciseSet?) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onDeleteWorkout: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
    ) {
        item {
            TextButton(onClick = onBack) { Text("←  К тренировкам") }
            Text(workout.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(workout.date, color = Muted)
            TextButton(onClick = onEdit) { Text("Изменить название и дату") }
            Spacer(Modifier.height(12.dp))
            Text("УПРАЖНЕНИЯ", color = Muted, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onAddExercise, modifier = Modifier.fillMaxWidth()) { Text("+  Добавить упражнение") }
        }
        if (exercises.isEmpty()) item { InfoCard("Упражнений пока нет", "Добавьте упражнение, чтобы записать подходы.") }
        items(exercises, key = { it.exercise.id }) { detail ->
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(detail.exercise.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (detail.sets.isEmpty()) Text("Подходов пока нет", color = Muted)
                    detail.sets.forEachIndexed { index, set ->
                        OutlinedButton(onClick = { onEditSet(detail.exercise.id, set) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Подход ${index + 1}   ·   ${set.weight} кг × ${set.reps}   ›")
                        }
                    }
                    TextButton(onClick = { onEditSet(detail.exercise.id, null) }) { Text("+  Добавить подход") }
                    TextButton(
                        onClick = { onDeleteExercise(detail.exercise.id) },
                    ) { Text("Удалить упражнение", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
        item { TextButton(onClick = onDeleteWorkout) { Text("Удалить тренировку", color = MaterialTheme.colorScheme.error) } }
    }
}
