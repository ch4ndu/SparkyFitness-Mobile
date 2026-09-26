@file:Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")

package com.mobile.unifyhealth.data

import com.mobile.unifyhealth.EXTRA_USE_MOCK_HEALTH_DATA
import com.mobile.unifyhealth.model.*

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import com.mobile.unifyhealth.model.HealthData
import com.mobile.unifyhealth.model.HealthDataType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Instant

actual class HealthService(private val context: Context) {
    private val useMockData: Boolean =
        context.isDebuggable() && (context as? Activity)?.intent?.getBooleanExtra(EXTRA_USE_MOCK_HEALTH_DATA, false) == true
    private val activeProvider: HealthDataProvider by lazy { HealthConnectProvider(context) }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _permissionsAvailable = MutableStateFlow(false)

    init {
        if (useMockData) {
            _permissionsAvailable.value = true
        } else {
            serviceScope.launch {
                hasPermissions(dashboardTypes.toSet())
            }
        }
//        activeProvider = SamsungSdkProvider(context)
    }

    actual suspend fun isAvailable(): Boolean {
        if (useMockData) return true
//        return true

        return withContext(Dispatchers.IO) {
            activeProvider.connect()
        }
//        if (activeProvider != null) return true

//        val samsungProvider = SamsungSdkProvider(context)
//        if (samsungProvider.connect()) {
//            activeProvider = samsungProvider
//            return true
//        }

//        val healthConnectStatus = HealthConnectClient.getSdkStatus(context)
//        Log.d("chandu", "healthConnectStatus:$healthConnectStatus")
//        when (healthConnectStatus) {
//            HealthConnectClient.SDK_AVAILABLE -> {
//
////                val provider = HealthConnectProvider(context)
//                val provider = activeProvider
//                if (provider.connect()) {
////                    activeProvider = provider
//                    return true
//                }
//            }
//
//            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> {
//                return false
//            }
//
//            else -> {
//                return false
//            }
//        }
//
//        return false
    }

    actual val permissionsToRequest: Set<String>
        get() = if (useMockData) emptySet() else activeProvider.permissionsToRequest

    actual val isPermissionSheetVisible: StateFlow<Boolean> =
        if (useMockData) MutableStateFlow(false) else activeProvider.isPermissionSheetVisible

    actual fun showPermissionSheet() {
        if (useMockData) return
        activeProvider.showPermissionSheet()
    }

    actual fun hidePermissionSheet() {
        if (useMockData) return
        activeProvider.hidePermissionSheet()
    }

    actual suspend fun hasPermissions(readTypes: Set<HealthDataType>): Boolean {
        if (useMockData) {
            _permissionsAvailable.value = true
            return true
        }
        return withContext(Dispatchers.IO) {
            activeProvider.hasPermissions(readTypes)
        }.also {
            _permissionsAvailable.value = it
        }
    }

    actual suspend fun requestAuthorization(readTypes: Set<HealthDataType>) {
        if (useMockData) {
            _permissionsAvailable.value = true
            return
        }
        activeProvider.requestAuthorization(readTypes)
    }

    actual suspend fun readData(
        startTime: Instant,
        endTime: Instant,
        type: HealthDataType
    ): List<HealthData> {
        if (useMockData) {
            return withContext(Dispatchers.Default) {
                MockHealthDataFactory.readData(startTime = startTime, endTime = endTime, type = type)
            }
        }
        return withContext(Dispatchers.IO) {
            activeProvider.readData(startTime, endTime, type)
        }
    }

    actual val permissionsAvailable: MutableStateFlow<Boolean>
        get() = _permissionsAvailable

    private fun Context.isDebuggable(): Boolean =
        (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}
