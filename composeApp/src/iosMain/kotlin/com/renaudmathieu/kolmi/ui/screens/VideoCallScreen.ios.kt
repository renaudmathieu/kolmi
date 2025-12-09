package com.renaudmathieu.kolmi.ui.screens

import platform.Foundation.NSUUID

/**
 * iOS-specific user ID generation using NSUUID
 */
actual fun generateUserId(): String = "ios-${NSUUID().UUIDString.take(8)}"
