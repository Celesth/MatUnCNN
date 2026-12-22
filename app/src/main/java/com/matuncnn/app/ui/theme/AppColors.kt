package com.matuncnn.app.ui.theme

import androidx.compose.ui.graphics.Color

object AppColors {
    val statusProcessing = Color(0xFF8E8E93)
    val statusSuccess = Color(0xFF34C759)
    val statusError = Color(0xFFFF3B30)
    val statusIdle = Color(0xFF8E8E93)
}

/**
 * Restrained Apple system colours. BitChord's UI is black and white; these
 * are only used where the platform itself carries meaning (destructive
 * actions, the iOS switch) rather than for decorative icon badges.
 */
object IosPalette {
    val blue = Color(0xFF007AFF)
    val green = Color(0xFF34C759)
    val orange = Color(0xFFFF9500)
    val red = Color(0xFFFF3B30)
    val purple = Color(0xFFAF52DE)
    val indigo = Color(0xFF5856D6)
    val teal = Color(0xFF30B0C7)
    val gray = Color(0xFF8E8E93)
    val yellow = Color(0xFFFFCC00)
    val pink = Color(0xFFFF2D55)
}
