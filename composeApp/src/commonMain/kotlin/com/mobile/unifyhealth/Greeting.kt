package com.mobile.unifyhealth

import com.mobile.unifyhealth.platform.getPlatform

class Greeting {
    private val platform = getPlatform()

    fun greet(): String {
        return "Hello, ${platform.name}!"
    }
}
