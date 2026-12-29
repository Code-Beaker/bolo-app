package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.models.FontMode

@OptIn(ExperimentalTextApi::class)
private fun notoSerifFont(weight: FontWeight): Font = Font(
    resId = R.font.noto_serif,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
    ),
)

@OptIn(ExperimentalTextApi::class)
private fun googleSansFlexFont(weight: FontWeight): Font = Font(
    resId = R.font.google_sans_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("ROND", 100f),
    ),
)

val NotoSerif = FontFamily(
    notoSerifFont(FontWeight.Normal),
    notoSerifFont(FontWeight.Medium),
    notoSerifFont(FontWeight.SemiBold),
    notoSerifFont(FontWeight.Bold),
)

val GoogleSansFlex = FontFamily(
    googleSansFlexFont(FontWeight.Normal),
    googleSansFlexFont(FontWeight.Medium),
    googleSansFlexFont(FontWeight.SemiBold),
    googleSansFlexFont(FontWeight.Bold),
    googleSansFlexFont(FontWeight.ExtraBold),
)

private val EditorialTypography = buildTypography(
    serifFamily = NotoSerif,
    sansFamily = GoogleSansFlex,
)

private val SystemTypography = buildTypography(
    serifFamily = FontFamily.Serif,
    sansFamily = FontFamily.SansSerif,
)

val SuperWhisperTypography: Typography = EditorialTypography

fun typographyFor(fontMode: FontMode): Typography = when (fontMode) {
    FontMode.EDITORIAL -> EditorialTypography
    FontMode.SYSTEM -> SystemTypography
}

private fun buildTypography(
    serifFamily: FontFamily,
    sansFamily: FontFamily,
): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = serifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = serifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = serifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = serifFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = sansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

val MonoTimerStyle = TextStyle(
    fontFamily = GoogleSansFlex,
    fontWeight = FontWeight.Medium,
    fontSize = 13.5.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.3.sp,
)

val SerifItalicEmptyStyle = TextStyle(
    fontFamily = NotoSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    fontStyle = FontStyle.Italic,
)
