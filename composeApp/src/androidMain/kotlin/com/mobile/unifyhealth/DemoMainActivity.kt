package com.mobile.unifyhealth

import android.os.Bundle

class DemoMainActivity : MainActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        intent.putExtra(EXTRA_USE_MOCK_HEALTH_DATA, true)
        super.onCreate(savedInstanceState)
    }
}
