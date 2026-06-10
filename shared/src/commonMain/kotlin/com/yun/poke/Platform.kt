package com.yun.poke

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform