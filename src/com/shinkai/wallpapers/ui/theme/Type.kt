package com.shinkai.wallpapers.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.shinkai.wallpapers.R

private const val GoogleSansFlexRond = 100f

@OptIn(ExperimentalTextApi::class)
val GoogleSansRounded =
    FontFamily(
        Font(
            resId = R.font.gflex_variable,
            weight = FontWeight.Light,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.weight(FontWeight.Light.weight),
                    FontVariation.Setting("ROND", GoogleSansFlexRond),
                ),
        ),
        Font(
            resId = R.font.gflex_variable,
            weight = FontWeight.Normal,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.weight(FontWeight.Normal.weight),
                    FontVariation.Setting("ROND", GoogleSansFlexRond),
                ),
        ),
        Font(
            resId = R.font.gflex_variable,
            weight = FontWeight.Medium,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.weight(FontWeight.Medium.weight),
                    FontVariation.Setting("ROND", GoogleSansFlexRond),
                ),
        ),
        Font(
            resId = R.font.gflex_variable,
            weight = FontWeight.SemiBold,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.weight(FontWeight.SemiBold.weight),
                    FontVariation.Setting("ROND", GoogleSansFlexRond),
                ),
        ),
        Font(
            resId = R.font.gflex_variable,
            weight = FontWeight.Bold,
            variationSettings =
                FontVariation.Settings(
                    FontVariation.weight(FontWeight.Bold.weight),
                    FontVariation.Setting("ROND", GoogleSansFlexRond),
                ),
        ),
    )

val LinotteFontFamily = GoogleSansRounded

@OptIn(ExperimentalTextApi::class)
val MontserratFamily =
    FontFamily(
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.Light,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Light.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Normal.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Medium.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.SemiBold.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.ExtraBold.weight)),
        ),
        Font(
            resId = R.font.montserrat_variable,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Black.weight)),
        ),
    )

val EditorialDisplaySerif =
    FontFamily(
        Font(
            resId = R.font.noto_serif_display_semicondensed_bold,
            weight = FontWeight.Bold,
        ),
        Font(
            resId = R.font.noto_serif_display_semicondensed_black_italic,
            weight = FontWeight.Black,
            style = FontStyle.Italic,
        ),
    )

val NimbusSansDisplay =
    FontFamily(
        Font(
            resId = R.font.nimbus_sans_bold,
            weight = FontWeight.Bold,
        ),
    )

/**
 * Auriya-style wide expressive Montserrat display typography for screen headers, hero titles, and sheets.
 */
val ExpTitleTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 40.sp,
                textGeometricTransform = TextGeometricTransform(scaleX = 1.15f),
                letterSpacing = (-0.025).em,
                lineHeight = 1.0.em,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        displayMedium =
            TextStyle(
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 34.sp,
                textGeometricTransform = TextGeometricTransform(scaleX = 1.13f),
                letterSpacing = (-0.025).em,
                lineHeight = 1.02.em,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        titleLarge =
            TextStyle(
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                textGeometricTransform = TextGeometricTransform(scaleX = 1.12f),
                letterSpacing = (-0.02).em,
                lineHeight = 1.04.em,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        titleMedium =
            TextStyle(
                fontFamily = MontserratFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                textGeometricTransform = TextGeometricTransform(scaleX = 1.10f),
                letterSpacing = (-0.02).em,
                lineHeight = 1.06.em,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
    )

val ShinkaiTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Bold,
                fontSize = 48.sp,
                lineHeight = 56.sp,
                letterSpacing = 0.sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 44.sp,
                letterSpacing = 0.sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Normal,
                fontSize = 30.sp,
                lineHeight = 38.sp,
                letterSpacing = 0.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                letterSpacing = 0.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                letterSpacing = 0.sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 32.sp,
                letterSpacing = 0.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
    )
