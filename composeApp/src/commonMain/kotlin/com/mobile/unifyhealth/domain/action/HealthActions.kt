package com.mobile.unifyhealth.domain.action

import com.mobile.unifyhealth.model.*
import com.mobile.unifyhealth.util.*

import com.mobile.unifyhealth.data.HealthService
import com.mobile.unifyhealth.model.HealthDataType

internal class RequestHealthAuthorizationAction(
    private val healthService: HealthService?
) {
    suspend operator fun invoke(readTypes: Set<HealthDataType>) {
        healthService?.requestAuthorization(readTypes)
    }
}
