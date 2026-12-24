package com.example.ikapp.core.designsystem

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Samsung Galaxy Z Flip 8 dahil katlanabilir cihaz duruş modları:
 * - COVER_SCREEN: Kapak ekranı (Flex Window, dar ve kısa)
 * - FLEX_COMPACT: Yarı katlı / yatay kompakt görünüm
 * - TALL_UNFOLDED: Açık uzun 22:9 iç ekran
 * - STANDARD: Klasik telefon ekranı
 */
enum class DevicePostureMode {
    COVER_SCREEN,
    FLEX_COMPACT,
    TALL_UNFOLDED,
    STANDARD
}

object FoldableLayoutPolicy {
    fun classify(widthDp: Int, heightDp: Int): DevicePostureMode {
        if (widthDp <= 0 || heightDp <= 0) return DevicePostureMode.STANDARD
        val aspect = heightDp.toFloat() / widthDp.toFloat()
        return when {
            widthDp <= 360 && heightDp <= 480 -> DevicePostureMode.COVER_SCREEN
            heightDp < 540 -> DevicePostureMode.FLEX_COMPACT
            aspect >= 2.15f -> DevicePostureMode.TALL_UNFOLDED
            else -> DevicePostureMode.STANDARD
        }
    }
}

data class FoldableMetrics(
    val postureMode: DevicePostureMode = DevicePostureMode.STANDARD,
    val widthDp: Int = 412,
    val heightDp: Int = 892
) {
    val isCoverScreen: Boolean get() = postureMode == DevicePostureMode.COVER_SCREEN
    val isCompactHeight: Boolean
        get() = postureMode == DevicePostureMode.COVER_SCREEN || postureMode == DevicePostureMode.FLEX_COMPACT
    val isCompactWidth: Boolean get() = widthDp < 355

    val horizontalPadding: Dp
        get() = when {
            isCoverScreen -> 10.dp
            isCompactWidth -> 14.dp
            else -> 20.dp
        }

    val bottomNavClearance: Dp get() = if (isCompactHeight) 78.dp else 108.dp
    val maxContentWidth: Dp get() = 600.dp
}

fun computeFoldableMetrics(widthDp: Int, heightDp: Int): FoldableMetrics = FoldableMetrics(
    postureMode = FoldableLayoutPolicy.classify(widthDp, heightDp),
    widthDp = widthDp,
    heightDp = heightDp
)

val LocalFoldableMetrics = compositionLocalOf { FoldableMetrics() }
