package com.mobile.unifyhealth

import com.mobile.unifyhealth.data.HealthService

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle

open class MainActivity : ComponentActivity() {
    private lateinit var healthService: HealthService
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        healthService = HealthService(this)

        setContent {
            // Create the launcher using the more stable PermissionController method
            val requestPermission = rememberLauncherForActivityResult(
                contract = PermissionController.createRequestPermissionResultContract()
            ) { grantedPermissions ->
                healthService.permissionsAvailable.value =
                    grantedPermissions.containsAll(healthService.permissionsToRequest)
                // After the user responds, hide the sheet signal
                healthService.hidePermissionSheet()
                // You can now re-check permissions or update the UI
            }
            val sheetVisible =
                healthService.isPermissionSheetVisible.collectAsStateWithLifecycle(false)

            // This effect observes the signal from your HealthService
            LaunchedEffect(sheetVisible.value) {
                if (sheetVisible.value) {
                    requestPermission.launch(healthService.permissionsToRequest)
                }
            }
            App(
                healthService = healthService,
                launchSamsungSleep = intent.getBooleanExtra(EXTRA_LAUNCH_SAMSUNG_SLEEP, false)
            )
        }
    }
}
