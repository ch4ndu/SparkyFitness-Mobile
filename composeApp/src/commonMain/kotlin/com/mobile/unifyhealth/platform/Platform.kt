package com.mobile.unifyhealth.platform

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform