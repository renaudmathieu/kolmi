package com.renaudmathieu.kolmi

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform