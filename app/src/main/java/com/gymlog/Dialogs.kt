package com.gymlog

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun WorkoutDialog(
    existing: Workout?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    val format = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false } }
    var date by remember(existing) { mutableStateOf(existing?.date ?: format.format(Calendar.getInstance().time)) }
    var invalid by remember { mutableStateOf(false) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новая тренировка" else "Изменить тренировку") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        invalid = false
                    },
                    label = { Text("Название тренировки") },
                    singleLine = true,
                    isError = invalid,
                    supportingText = { if (invalid) Text("Введите название") },
                )
                OutlinedButton(onClick = {
                    val calendar = Calendar.getInstance()
                    format.parse(date)?.let { calendar.time = it }
                    DatePickerDialog(context, { _, year, month, day ->
                        date = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                }, modifier = Modifier.fillMaxWidth()) { Text("Дата: $date") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) invalid = true else onSave(name.trim(), date)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDialog(
    names: List<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val suggestions = names.filter { name.isNotBlank() && it.contains(name, ignoreCase = true) && it != name }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить упражнение") },
        text = {
            ExposedDropdownMenuBox(expanded = expanded && suggestions.isNotEmpty(), onExpandedChange = { expanded = it }) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        invalid = false
                        expanded = true
                    },
                    label = { Text("Название упражнения") },
                    singleLine = true,
                    isError = invalid,
                    supportingText = { if (invalid) Text("Введите название") },
                    modifier = Modifier.menuAnchor(),
                )
                ExposedDropdownMenu(expanded = expanded && suggestions.isNotEmpty(), onDismissRequest = { expanded = false }) {
                    suggestions.forEach { suggestion ->
                        DropdownMenuItem(text = { Text(suggestion) }, onClick = {
                            name = suggestion
                            expanded = false
                        })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (name.isBlank()) invalid = true else onSave(name.trim()) }) { Text("Добавить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun SetDialog(
    existing: ExerciseSet?,
    onDismiss: () -> Unit,
    onSave: (Double, Int) -> Unit,
    onDelete: () -> Unit,
) {
    var weight by remember(existing) { mutableStateOf(existing?.weight?.toString().orEmpty()) }
    var reps by remember(existing) { mutableStateOf(existing?.reps?.toString().orEmpty()) }
    var weightError by remember { mutableStateOf(false) }
    var repsError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Новый подход" else "Изменить подход") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = weight,
                    onValueChange = {
                        weight = it
                        weightError = false
                    },
                    label = { Text("Вес, кг") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = weightError,
                    supportingText = { if (weightError) Text("Введите вес от 0") },
                )
                OutlinedTextField(
                    value = reps,
                    onValueChange = {
                        reps = it
                        repsError = false
                    },
                    label = { Text("Повторения") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = repsError,
                    supportingText = { if (repsError) Text("Введите число больше 0") },
                )
                if (existing != null) TextButton(onClick = onDelete) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val weightValue = weight.replace(',', '.').toDoubleOrNull()
                val repsValue = reps.toIntOrNull()
                weightError = weightValue == null || !weightValue.isFinite() || weightValue < 0
                repsError = repsValue == null || repsValue <= 0
                if (!weightError && !repsError && weightValue != null && repsValue != null) onSave(weightValue, repsValue)
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
