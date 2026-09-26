package com.mobile.unifyhealth

import androidx.compose.ui.window.ComposeUIViewController
import com.mobile.unifyhealth.data.HealthService

fun MainViewController() = ComposeUIViewController { App(HealthService()) }
