package com.renaudmathieu.kolmi.ui.screens

/**
 * Android-specific user ID generation
 */
actual fun generateUserId(): String = "android-${System.currentTimeMillis()}"
