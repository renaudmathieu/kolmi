package com.renaudmathieu.kolmi.ui.screens

import kotlin.random.Random

/**
 * JS/WASM-specific user ID generation
 */
actual fun generateUserId(): String = "web-${Random.nextInt(10000, 99999)}"
