package com.mobile.unifyhealth.domain.usecase

import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.util.*

import com.mobile.unifyhealth.data.HealthService
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlin.time.Instant

internal class CheckHealthAvailabilityUseCase(
    private val healthService: HealthService?
) {
    suspend operator fun invoke(): Boolean = healthService?.isAvailable() ?: false
}

internal class HasHealthPermissionsUseCase(
    private val healthService: HealthService?
) {
    suspend operator fun invoke(readTypes: Set<HealthDataType>): Boolean =
        healthService?.hasPermissions(readTypes) ?: false
}

internal class ReadHealthDataUseCase(
    private val healthService: HealthService?
) {
    suspend operator fun invoke(
        startTime: Instant,
        endTime: Instant,
        type: HealthDataType
    ): List<HealthData> = healthService?.readData(startTime, endTime, type).orEmpty()
}
