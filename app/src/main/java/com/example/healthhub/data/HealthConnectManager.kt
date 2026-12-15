package com.example.healthhub.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.deleteRecords
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.readRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.units.Mass
import java.time.Instant
import java.time.ZoneOffset

class HealthConnectManager(context: Context) {
    private val appContext = context.applicationContext
    val sdkStatus: Int = HealthConnectClient.getSdkStatus(appContext)
    val healthConnectClient: HealthConnectClient? =
        if (sdkStatus == HealthConnectClient.SDK_AVAILABLE) {
            HealthConnectClient.getOrCreate(appContext)
        } else {
            null
        }

    val requiredPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class)
    )

    fun isAvailable(): Boolean {
        return sdkStatus == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(): Boolean {
        val client = healthConnectClient ?: return false
        val grantedPermissions = client.permissionController.getGrantedPermissions()
        return grantedPermissions.containsAll(requiredPermissions)
    }

    suspend fun readStepsTotal(
        startTime: Instant,
        endTime: Instant
    ): Long {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response[StepsRecord.COUNT_TOTAL] ?: 0L
    }

    suspend fun readStepsRecords(
        startTime: Instant,
        endTime: Instant
    ): List<StepsRecord> {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        val response = client.readRecords(
            ReadRecordsRequest<StepsRecord>(
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records
    }

    suspend fun readWeightRecords(
        startTime: Instant,
        endTime: Instant
    ): List<WeightRecord> {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        val response = client.readRecords(
            ReadRecordsRequest<WeightRecord>(
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records
    }

    suspend fun insertSteps(
        count: Long,
        startTime: Instant,
        endTime: Instant
    ) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        require(count > 0) { "Количество шагов должно быть больше нуля" }
        require(endTime > startTime) { "Некорректный период записи" }

        val zoneOffset = ZoneOffset.systemDefault().rules.getOffset(startTime)
        val record = StepsRecord(
            count = count,
            startTime = startTime,
            endTime = endTime,
            startZoneOffset = zoneOffset,
            endZoneOffset = zoneOffset,
            metadata = Metadata.manualEntry()
        )
        client.insertRecords(listOf(record))
    }

    suspend fun insertWeight(
        weightKg: Double,
        time: Instant
    ) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        require(weightKg > 0) { "Вес должен быть больше нуля" }

        val record = WeightRecord(
            weight = Mass.kilograms(weightKg),
            time = time,
            zoneOffset = ZoneOffset.systemDefault().rules.getOffset(time),
            metadata = Metadata.manualEntry()
        )

        client.insertRecords(listOf(record))
    }

    suspend fun updateSteps(
        recordId: String,
        count: Long,
        startTime: Instant,
        endTime: Instant
    ) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        require(count > 0) { "Количество шагов должно быть больше нуля" }
        require(endTime > startTime) { "Некорректный период записи" }

        val existing = client.readRecord<StepsRecord>(recordId).record

        val zoneOffset = ZoneOffset.systemDefault().rules.getOffset(startTime)

        val updated = StepsRecord(
            count = count,
            startTime = startTime,
            endTime = endTime,
            startZoneOffset = zoneOffset,
            endZoneOffset = zoneOffset,
            metadata = existing.metadata
        )

        client.updateRecords(listOf(updated))
    }

    suspend fun updateWeight(
        recordId: String,
        weightKg: Double,
        time: Instant
    ) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        require(weightKg > 0) { "Вес должен быть больше нуля" }

        val existing = client.readRecord<WeightRecord>(recordId).record

        val updated = WeightRecord(
            weight = Mass.kilograms(weightKg),
            time = time,
            zoneOffset = ZoneOffset.systemDefault().rules.getOffset(time),
            metadata = existing.metadata
        )

        client.updateRecords(listOf(updated))
    }

    suspend fun deleteSteps(recordId: String) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        client.deleteRecords<StepsRecord>(
            recordIdsList = listOf(recordId),
            clientRecordIdsList = emptyList()
        )
    }

    suspend fun deleteWeight(recordId: String) {
        val client = healthConnectClient
            ?: throw IllegalStateException("Health Connect недоступен")

        client.deleteRecords<WeightRecord>(
            recordIdsList = listOf(recordId),
            clientRecordIdsList = emptyList()
        )
    }
}