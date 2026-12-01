package com.team0.queuecare

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
