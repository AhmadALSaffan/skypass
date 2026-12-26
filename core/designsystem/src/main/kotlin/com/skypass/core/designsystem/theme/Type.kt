package com.skypass.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.skypass.core.designsystem.R

/** One family in three widths, the way airport signs use it. Reading text and controls. */
val Archivo = FontFamily(
    Font(R.font.archivo_regular, FontWeight.Normal),
    Font(R.font.archivo_medium, FontWeight.Medium),
    Font(R.font.archivo_semibold, FontWeight.SemiBold),
    Font(R.font.archivo_bold, FontWeight.Bold),
    Font(R.font.archivo_extrabold, FontWeight.ExtraBold),
)

/** Expanded: titles, airport codes, prices. */
val ArchivoWide = FontFamily(
    Font(R.font.archivo_wide_bold, FontWeight.Bold),
    Font(R.font.archivo_wide_extrabold, FontWeight.ExtraBold),
)

/** Condensed: field labels, flight numbers, small print. */
val ArchivoNarrow = FontFamily(
    Font(R.font.archivo_narrow_medium, FontWeight.Medium),
    Font(R.font.archivo_narrow_semibold, FontWeight.SemiBold),
)

/** Digits all take the same width, so times and prices don't jitter as they change. */
private const val TABULAR = "tnum"

private fun wide(size: Int, lineHeight: Float = 1.2f, tracking: Float = -0.02f) = TextStyle(
    fontFamily = ArchivoWide,
    fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = tracking.em,
)

private fun text(size: Int, weight: FontWeight, lineHeight: Float = 1.25f, tracking: Float = 0f) = TextStyle(
    fontFamily = Archivo,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * lineHeight).sp,
    letterSpacing = tracking.em,
)

private fun narrow(size: Int, weight: FontWeight = FontWeight.Medium, tracking: Float = 0f) = TextStyle(
    fontFamily = ArchivoNarrow,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size * 1.3f).sp,
    letterSpacing = tracking.em,
    fontFeatureSettings = TABULAR,
)

/** Type scale. */
@Immutable
data class SkypassTypography(
    /** 34/800 — boarding pass airport codes. */
    val codeXl: TextStyle = wide(34, 1f),
    /** 32/800 — sign-in title. */
    val displayLg: TextStyle = wide(32, 1.12f),
    /** 30/800 — onboarding title. */
    val display: TextStyle = wide(30, 1.12f),
    /** 28/800 — screen titles. */
    val headline: TextStyle = wide(28, 1.12f),
    /** 26/800 — ticket price, onboarding codes. */
    val price: TextStyle = wide(26, 1.1f),
    /** 24/800 — airport codes in fields and tiles. */
    val code: TextStyle = wide(24, 1.1f),
    /** 22/800 — times, totals, stats. */
    val figure: TextStyle = wide(22, 1.15f),
    /** 20/800 — route codes, card prices. */
    val figureSm: TextStyle = wide(20, 1.15f),
    /** 18/800 — card titles, profile name. */
    val titleLg: TextStyle = wide(18, 1.25f, -0.01f),
    /** 17/800 — top bar titles. */
    val topBar: TextStyle = wide(17, 1.25f, -0.01f),
    /** 16/800 — section headers, wordmark in app. */
    val title: TextStyle = wide(16, 1.25f, -0.01f),
    /** 16/700 — card names, big buttons. */
    val titleSm: TextStyle = text(16, FontWeight.Bold, 1.25f),
    /** 15/700 — buttons, strong body. */
    val label: TextStyle = text(15, FontWeight.Bold, 1.3f),
    /** 15/400 — body copy. */
    val body: TextStyle = text(15, FontWeight.Normal, 1.55f),
    /** 15/600 — list rows. */
    val bodyStrong: TextStyle = text(15, FontWeight.SemiBold, 1.4f),
    /** 14/600 — secondary buttons. */
    val labelMd: TextStyle = text(14, FontWeight.SemiBold, 1.3f),
    /** 13/700 — chips, segments, links. */
    val labelSm: TextStyle = text(13, FontWeight.Bold, 1.3f),
    /** 13/400 — captions. */
    val bodySm: TextStyle = text(13, FontWeight.Normal, 1.4f),
    /** 12/400 — meta text. */
    val caption: TextStyle = text(12, FontWeight.Normal, 1.4f),
    /** 12/600 — perks, stat labels. */
    val captionStrong: TextStyle = text(12, FontWeight.SemiBold, 1.35f),
    /** 11/700 — pills. */
    val pill: TextStyle = text(11, FontWeight.Bold, 1.3f),
    /** Narrow 14 — PNR, step counters. */
    val mono: TextStyle = narrow(14, FontWeight.SemiBold, 0.02f),
    /** Narrow 12 — flight numbers, counters. */
    val monoSm: TextStyle = narrow(12, tracking = 0.01f),
    /** Narrow 12 uppercase-tracked field labels (FROM, DEPART…). */
    val eyebrow: TextStyle = narrow(12, FontWeight.SemiBold, 0.04f),
    /** Narrow 11 — ticket grid labels. */
    val eyebrowSm: TextStyle = narrow(11, FontWeight.SemiBold, 0.04f),
)
