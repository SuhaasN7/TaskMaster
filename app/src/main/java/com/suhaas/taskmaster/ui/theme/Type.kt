package com.suhaas.taskmaster.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.suhaas.taskmaster.R

val GoogleSansFontFamily = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

private val BaseTypography = Typography()

val Typography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = GoogleSansFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = GoogleSansFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = GoogleSansFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = GoogleSansFontFamily),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = GoogleSansFontFamily),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = GoogleSansFontFamily),
    // Screen headers like "Inbox" / "Today"
    titleLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = BaseTypography.titleMedium.copy(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = BaseTypography.titleSmall.copy(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    // Task titles in the list
    bodyLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.5.sp,
        lineHeight = 23.sp,
        letterSpacing = 0.sp
    ),
    // Secondary text — dates, hints, notes
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = GoogleSansFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = BaseTypography.labelMedium.copy(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = BaseTypography.labelSmall.copy(
        fontFamily = GoogleSansFontFamily,
        fontWeight = FontWeight.Medium
    )
)
