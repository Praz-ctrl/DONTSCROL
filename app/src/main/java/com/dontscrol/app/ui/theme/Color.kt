package com.dontscrol.app.ui.theme

import androidx.compose.ui.graphics.Color

// Light palette — calm sage & warm mist
val SagePrimaryLight = Color(0xFF2B6E5C)
val OnSagePrimaryLight = Color(0xFFFFFFFF)
val SagePrimaryContainerLight = Color(0xFFD2EDE4)
val OnSagePrimaryContainerLight = Color(0xFF0C382D)

val SageSecondaryLight = Color(0xFF4E635B)
val OnSageSecondaryLight = Color(0xFFFFFFFF)
val SageSecondaryContainerLight = Color(0xFFD9E6DF)
val OnSageSecondaryContainerLight = Color(0xFF1B2C26)

val BackgroundLight = Color(0xFFF6F8F6)
val SurfaceLight = Color(0xFFF6F8F6)
val SurfaceContainerLowLight = Color(0xFFFFFFFF)
val SurfaceContainerLight = Color(0xFFEDF2EE)
val SurfaceContainerHighLight = Color(0xFFE3EBE5)
val SurfaceVariantLight = Color(0xFFDCE5DF)
val OnSurfaceLight = Color(0xFF181D1B)
val OnSurfaceVariantLight = Color(0xFF525E59)
val OutlineLight = Color(0xFF818E88)
val OutlineVariantLight = Color(0xFFD4DDD8)

// Dark palette — deep forest slate & soft seafoam
val SagePrimaryDark = Color(0xFF76CBB1)
val OnSagePrimaryDark = Color(0xFF08382B)
val SagePrimaryContainerDark = Color(0xFF1D5042)
val OnSagePrimaryContainerDark = Color(0xFFC7F2E4)

val SageSecondaryDark = Color(0xFFB3CBC1)
val OnSageSecondaryDark = Color(0xFF1F332C)
val SageSecondaryContainerDark = Color(0xFF32453E)
val OnSageSecondaryContainerDark = Color(0xFFD4E8DF)

val BackgroundDark = Color(0xFF101513)
val SurfaceDark = Color(0xFF101513)
val SurfaceContainerLowDark = Color(0xFF171D1A)
val SurfaceContainerDark = Color(0xFF1C2420)
val SurfaceContainerHighDark = Color(0xFF252F2A)
val SurfaceVariantDark = Color(0xFF2A3530)
val OnSurfaceDark = Color(0xFFE6ECE9)
val OnSurfaceVariantDark = Color(0xFFA8B5AF)
val OutlineDark = Color(0xFF6E7B75)
val OutlineVariantDark = Color(0xFF2D3833)

// Usage-level accent colors
val UsageCalmLight = Color(0xFF2B6E5C)
val UsageCalmDark = Color(0xFF76CBB1)

val UsageAmberLight = Color(0xFFC77D1A)
val UsageAmberDark = Color(0xFFF0B45A)

val UsageHighLight = Color(0xFFC94A38)
val UsageHighDark = Color(0xFFEE7D6C)

fun usageAccentColor(fraction: Float, darkTheme: Boolean): Color = when {
    fraction < 0.50f -> if (darkTheme) UsageCalmDark else UsageCalmLight
    fraction <= 0.80f -> if (darkTheme) UsageAmberDark else UsageAmberLight
    else -> if (darkTheme) UsageHighDark else UsageHighLight
}
