
package com.example.healthhub.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthhub.data.HealthConnectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val HEALTH_HUB_PACKAGE_NAME = "com.example.healthhub"

val StepEntry.isOwnedByApp: Boolean
    get() = source == HEALTH_HUB_PACKAGE_NAME

val WeightEntry.isOwnedByApp: Boolean
    get() = source == HEALTH_HUB_PACKAGE_NAME

data class StepEntry(
    val id: String,
    val count: Long,
    val startTime: Instant,
    val endTime: Instant,
    val source: String
)

data class WeightEntry(
    val id: String,
    val weightKg: Double,
    val time: Instant,
    val source: String
)

data class HealthHubUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val stepsTotal: Long = 0,
    val stepRecords: List<StepEntry> = emptyList(),
    val weightRecords: List<WeightEntry> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class HealthHubViewModel(
    private val repository: HealthConnectRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(HealthHubUiState())
    val uiState: StateFlow<HealthHubUiState> = _uiState.asStateFlow()

    fun loadData(date: LocalDate = _uiState.value.selectedDate) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(selectedDate = date, isLoading = true, error = null)
            }

            try {
                val zone = ZoneId.systemDefault()
                val start = date.atStartOfDay(zone).toInstant()
                val end = date.plusDays(1).atStartOfDay(zone).toInstant()

                val stepsTotal = repository.getStepsTotal(start, end)
                val steps = repository.getSteps(start, end)
                val weights = repository.getWeight(start, end)

                _uiState.update {
                    it.copy(
                        stepsTotal = stepsTotal,
                        stepRecords = steps.map { record ->
                            StepEntry(
                                id = record.metadata.id,
                                count = record.count,
                                startTime = record.startTime,
                                endTime = record.endTime,
                                source = record.metadata.dataOrigin.packageName
                            )
                        },
                        weightRecords = weights.map { record ->
                            WeightEntry(
                                id = record.metadata.id,
                                weightKg = record.weight.inKilograms,
                                time = record.time,
                                source = record.metadata.dataOrigin.packageName
                            )
                        },
                        isLoading = false,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Не удалось загрузить данные"
                    )
                }
            }
        }
    }

    fun changeDate(days: Long) {
        val newDate = _uiState.value.selectedDate.plusDays(days)
        loadData(newDate)
    }

    fun addSteps(count: Long) {
        viewModelScope.launch {
            try {
                val end = Instant.now()
                val start = end.minusSeconds(1)
                repository.addSteps(count, start, end)
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    fun addWeight(weightKg: Double) {
        viewModelScope.launch {
            try {
                repository.addWeight(weightKg, Instant.now())
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    fun editSteps(entry: StepEntry, count: Long) {
        if (!entry.isOwnedByApp) {
            showError(IllegalArgumentException("Можно изменять только собственные записи Health Hub"))
            return
        }

        viewModelScope.launch {
            try {
                repository.editSteps(
                    recordId = entry.id,
                    count = count,
                    startTime = entry.startTime,
                    endTime = entry.endTime
                )
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    fun editWeight(entry: WeightEntry, weightKg: Double) {
        if (!entry.isOwnedByApp) {
            showError(IllegalArgumentException("Можно изменять только собственные записи Health Hub"))
            return
        }

        viewModelScope.launch {
            try {
                repository.editWeight(
                    recordId = entry.id,
                    weightKg = weightKg,
                    time = entry.time
                )
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    fun deleteSteps(entry: StepEntry) {
        if (!entry.isOwnedByApp) {
            showError(IllegalArgumentException("Можно удалять только собственные записи Health Hub"))
            return
        }

        viewModelScope.launch {
            try {
                repository.removeSteps(entry.id)
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    fun deleteWeight(entry: WeightEntry) {
        if (!entry.isOwnedByApp) {
            showError(IllegalArgumentException("Можно удалять только собственные записи Health Hub"))
            return
        }

        viewModelScope.launch {
            try {
                repository.removeWeight(entry.id)
                loadData()
            } catch (e: Exception) {
                showError(e)
            }
        }
    }

    private fun showError(e: Exception) {
        _uiState.update {
            it.copy(error = e.message ?: "Произошла ошибка")
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(error = null)
        }
    }
}
