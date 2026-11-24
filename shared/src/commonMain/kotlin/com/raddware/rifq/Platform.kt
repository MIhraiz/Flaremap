package com.raddware.rifq

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform