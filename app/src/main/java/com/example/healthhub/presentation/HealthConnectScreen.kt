package com.example.healthhub.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthhub.data.HealthConnectManager
import com.example.healthhub.data.HealthConnectRepository
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HealthConnectScreen() {
    val context = LocalContext.current
    val manager = remember { HealthConnectManager(context) }
    val repository = remember(manager) { HealthConnectRepository(manager) }
    val factory = remember(repository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {
                return HealthHubViewModel(repository) as T
            }
        }
    }

    val viewModel: HealthHubViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    var permissionsGranted by remember { mutableStateOf(false) }
    var permissionsChecked by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        scope.launch {
            permissionsGranted = manager.hasAllPermissions()
            permissionsChecked = true

            if (permissionsGranted) {
                viewModel.loadData()
            }
        }
    }

    LaunchedEffect(Unit) {
        permissionsGranted = manager.hasAllPermissions()
        permissionsChecked = true

        if (permissionsGranted) viewModel.loadData()
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<StepEntry?>(null) }
    var editingWeight by remember { mutableStateOf<WeightEntry?>(null) }
    var selectedStep by remember { mutableStateOf<StepEntry?>(null) }
    var selectedWeight by remember { mutableStateOf<WeightEntry?>(null) }
    var stepToDelete by remember { mutableStateOf<StepEntry?>(null) }
    var weightToDelete by remember { mutableStateOf<WeightEntry?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            modifier = Modifier.padding(top = 16.dp),
            text = "Health Hub",
            style = MaterialTheme.typography.headlineMedium
        )

        if (!permissionsChecked) {
            Text("Проверяем доступ к Health Connect...")
            return@Column
        }

        if (!manager.isAvailable()) {
            Text("Health Connect недоступен на устройстве.")
            return@Column
        }

        if (!permissionsGranted) {
            Text("Для работы необходимо предоставить разрешения Health Connect.")

            Button(
                onClick = { permissionLauncher.launch(manager.requiredPermissions) }
            ) {
                Text("Предоставить разрешения")
            }

            return@Column
        }

        Text("Приложение готово к работе с данными")

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Шаги") }
            )

            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Вес") }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { viewModel.changeDate(-1) }
            ) {
                Text("←")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(
                    onClick = { showDatePicker = true }
                ) {
                    Text(
                        text = uiState.selectedDate.format(
                            DateTimeFormatter.ofPattern("dd.MM.yyyy")
                        )
                    )
                }

                if (uiState.selectedDate != LocalDate.now()) {
                    TextButton(
                        onClick = {
                            viewModel.loadData(LocalDate.now())
                        }
                    ) {
                        Text("Сегодня")
                    }
                }
            }

            OutlinedButton(
                onClick = { viewModel.changeDate(1) }
            ) {
                Text("→")
            }
        }

        if (uiState.isLoading) {
            Text("Загружаем данные...")
        }

        if (uiState.error != null) {
            Text(
                text = "Ошибка: ${uiState.error}",
                color = MaterialTheme.colorScheme.error
            )

            TextButton(onClick = { viewModel.clearError() }) {
                Text("Закрыть")
            }
        }

        if (selectedTab == 0) {
            Text(
                text = "Всего шагов: ${uiState.stepsTotal}",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(text = "Количество записей: ${uiState.stepRecords.size}")
            Text("Записи шагов:")
            if (uiState.stepRecords.isEmpty()) Text("За этот день записей нет")

            uiState.stepRecords.forEach { entry ->
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedStep = entry
                            }
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        StepRecord(entry)
                    }

                    if (entry.isOwnedByApp) {
                        TextButton(
                            onClick = { editingStep = entry }
                        ) {
                            Text("Изменить")
                        }

                        TextButton(
                            onClick = { stepToDelete = entry }
                        ) {
                            Text("Удалить")
                        }
                    }
                }
            }
        } else {
            Text(
                text = "Записи веса",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(text = "Количество записей: ${uiState.weightRecords.size}")

            uiState.weightRecords.maxByOrNull { it.time }?.let { latest ->
                Text(text = "Последнее измерение: ${latest.weightKg} кг")
            }

            if (uiState.weightRecords.isEmpty()) Text("За этот день записей нет")

            uiState.weightRecords.forEach { entry ->
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedWeight = entry }
                    ) {
                        WeightRecord(entry)
                    }

                    if (entry.isOwnedByApp) {
                        TextButton(onClick = { editingWeight = entry }) {
                            Text("Изменить")
                        }

                        TextButton(onClick = { weightToDelete = entry }) {
                            Text("Удалить")
                        }
                    }
                }
            }
        }

        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (selectedTab == 0) "Добавить шаги" else "Добавить вес"
            )
        }

        OutlinedButton(
            onClick = { viewModel.loadData() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Обновить данные")
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showAddDialog) {
        RecordEditorDialog(
            title = if (selectedTab == 0) "Добавить шаги" else "Добавить вес",
            label = if (selectedTab == 0) "Количество шагов" else "Вес в кг",
            initialValue = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { value ->
                val number = value.toDoubleOrNull()

                if (number != null && number > 0) {
                    if (selectedTab == 0 && number % 1.0 == 0.0) {
                        viewModel.addSteps(number.toLong())
                    } else if (selectedTab == 1) {
                        viewModel.addWeight(number)
                    }
                    showAddDialog = false
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.selectedDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()

                            viewModel.loadData(selectedDate)
                        }

                        showDatePicker = false
                    }
                ) {
                    Text("Выбрать")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false }
                ) {
                    Text("Отмена")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    editingStep?.let { entry ->
        RecordEditorDialog(
            title = "Изменить шаги",
            label = "Количество шагов",
            initialValue = entry.count.toString(),
            onDismiss = { editingStep = null },
            onConfirm = { value ->
                val count = value.toLongOrNull()

                if (count != null && count > 0) {
                    viewModel.editSteps(entry, count)
                    editingStep = null
                }
            }
        )
    }

    editingWeight?.let { entry ->
        RecordEditorDialog(
            title = "Изменить вес",
            label = "Вес в кг",
            initialValue = entry.weightKg.toString(),
            onDismiss = { editingWeight = null },
            onConfirm = { value ->
                val weight = value.replace(',', '.').toDoubleOrNull()

                if (weight != null && weight > 0) {
                    viewModel.editWeight(entry, weight)
                    editingWeight = null
                }
            }
        )
    }

    selectedStep?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedStep = null },
            title = {
                Text("Информация о шагах")
            },
            text = {
                Column {
                    Text("Количество: ${entry.count}")

                    Text(
                        "Начало: ${
                            entry.startTime
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
                        }"
                    )

                    Text(
                        "Окончание: ${
                            entry.endTime
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
                        }"
                    )

                    Text("Источник: ${entry.source}")
                }
            },
            confirmButton = {
                if (entry.isOwnedByApp) {
                    TextButton(
                        onClick = {
                            editingStep = entry
                            selectedStep = null
                        }
                    ) {
                        Text("Изменить")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedStep = null }) {
                    Text("Закрыть")
                }
            }
        )
    }

    selectedWeight?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedWeight = null },
            title = {
                Text("Информация о весе")
            },
            text = {
                Column {
                    Text("Вес: ${entry.weightKg} кг")

                    Text(
                        "Дата и время: ${
                            entry.time
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss"))
                        }"
                    )

                    Text("Источник: ${entry.source}")
                }
            },
            confirmButton = {
                if (entry.isOwnedByApp) {
                    TextButton(
                        onClick = {
                            editingWeight = entry
                            selectedWeight = null
                        }
                    ) {
                        Text("Изменить")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedWeight = null }) {
                    Text("Закрыть")
                }
            }
        )
    }

    stepToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { stepToDelete = null },
            title = {
                Text("Удалить запись?")
            },
            text = {
                Text("Запись на ${formatSteps(entry.count)} будет удалена из Health Connect.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSteps(entry)
                        stepToDelete = null
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { stepToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    weightToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { weightToDelete = null },
            title = {
                Text("Удалить запись?")
            },
            text = {
                Text("Запись веса ${entry.weightKg} кг будет удалена из Health Connect.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWeight(entry)
                        weightToDelete = null
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { weightToDelete = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun StepRecord(step: StepEntry) {
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = formatSteps(step.count),
        fontWeight = FontWeight.Bold
    )
    Text(
        "${step.startTime.atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH:mm"))
        } – " + step.endTime.atZone(ZoneId.systemDefault()).format(
                    DateTimeFormatter.ofPattern("HH:mm")
                )
    )
}

@Composable
private fun WeightRecord(weight: WeightEntry) {
    Text(
        text = "${String.format(Locale.getDefault(), "%.1f", weight.weightKg)} кг",
        fontWeight = FontWeight.Bold
    )
    Text(
        weight.time.atZone(ZoneId.systemDefault()).format(
            DateTimeFormatter.ofPattern("HH:mm")
        )
    )
}


@Composable
private fun RecordEditorDialog(
    title: String,
    label: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember(initialValue) {
        mutableStateOf(initialValue)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value) }
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

private fun formatSteps(count: Long): String {
    val lastTwoDigits = count % 100
    val lastDigit = count % 10

    val word = when {
        lastTwoDigits in 11..14 -> "шагов"
        lastDigit == 1L -> "шаг"
        lastDigit in 2L..4L -> "шага"
        else -> "шагов"
    }

    return "$count $word"
}
