package com.example.healthhub.data

import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import java.time.Instant

class HealthConnectRepository(
    private val manager: HealthConnectManager
) {

    suspend fun getSteps(
        startTime: Instant,
        endTime: Instant
    ) = manager.readStepsRecords(startTime, endTime)

    suspend fun getStepsTotal(
        startTime: Instant,
        endTime: Instant
    ) = manager.readStepsTotal(startTime, endTime)

    suspend fun getWeight(
        startTime: Instant,
        endTime: Instant
    ) = manager.readWeightRecords(startTime, endTime)

    suspend fun addSteps(
        count: Long,
        startTime: Instant,
        endTime: Instant
    ) = manager.insertSteps(count, startTime, endTime)

    suspend fun addWeight(
        weightKg: Double,
        time: Instant
    ) = manager.insertWeight(weightKg, time)

    suspend fun editSteps(
        recordId: String,
        count: Long,
        startTime: Instant,
        endTime: Instant
    ) = manager.updateSteps(recordId, count, startTime, endTime)

    suspend fun editWeight(
        recordId: String,
        weightKg: Double,
        time: Instant
    ) = manager.updateWeight(recordId, weightKg, time)

    suspend fun removeSteps(recordId: String) = manager.deleteSteps(recordId)

    suspend fun removeWeight(recordId: String) = manager.deleteWeight(recordId)
}