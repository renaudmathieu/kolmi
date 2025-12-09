package com.renaudmathieu.kolmi.ui.screens

import java.util.UUID

/**
 * JVM-specific user ID generation
 */
actual fun generateUserId(): String = "desktop-${UUID.randomUUID().toString().take(8)}"
