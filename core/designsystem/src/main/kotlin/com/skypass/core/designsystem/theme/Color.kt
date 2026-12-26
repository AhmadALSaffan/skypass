package com.skypass.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Raw palette: airport wayfinding. Ink black and white with signal yellow, and cobalt for links.
 * Features never use these directly — they read [SkypassColors].
 */
internal object Palette {
    val Ink = Color(0xFF101114)
    val Signal = Color(0xFFFFC800)
    val SignalDeep = Color(0xFFE8B200)
    val Cobalt = Color(0xFF1B45E6)
    val CobaltDeep = Color(0xFF12309E)
    val Canvas = Color(0xFFF2F3F5)
    val White = Color(0xFFFFFFFF)

    val Slate = Color(0xFF5F636E)
    val SlateDeep = Color(0xFF3A3D45)
    val SlateMuted = Color(0xFF7B808C)

    val Line = Color(0xFFE3E5EA)
    val LineSoft = Color(0xFFECEEF1)
    val LineStrong = Color(0xFFC4C8D0)
    val Perforation = Color(0xFFD9DBE0)

    // Tints. The names are the design system's roles; the hues follow the palette.
    val Mint = Color(0xFFDDE6FF)
    val Lavender = Color(0xFFE4E6EB)
    val Peach = Color(0xFFFFDDD3)
    val Butter = Color(0xFFFFEDB0)
    val Sky = Color(0xFFD3EBF8)
    val MintPale = Color(0xFFEDF2FF)
    val Lilac = Color(0xFFE8EAEE)
    val MintBorder = Color(0xFFA6BAFF)

    val Alert = Color(0xFFE5383B)
    val Danger = Color(0xFFBF2A2A)
    val Star = Color(0xFFF5B400)
    val GoldInk = Color(0xFF5C4300)

    val Night = Color(0xFF0B0C0F)
    val NightSurface = Color(0xFF17181D)
    val NightSunken = Color(0xFF212329)
    val NightLine = Color(0xFF2C2F37)
    val NightText = Color(0xFFF4F5F7)
    val NightText2 = Color(0xFFA6ABB7)
    val CobaltBright = Color(0xFF8FA8FF)
}

@Immutable
data class SkypassColors(
    val isDark: Boolean,
    /** Screen background. */
    val bg: Color,
    /** Cards, bars, sheets. */
    val surface: Color,
    /** Tracks, stepper buttons, chips, icon tiles. */
    val surfaceSunken: Color,
    /** Near-black: primary text, selected chips and tabs. */
    val ink: Color,
    val onInk: Color,
    /** Cobalt: links, toggles, success. */
    val brand: Color,
    val onBrand: Color,
    /** Text on mint pills ("On time", "Best value"). */
    val brandDeep: Color,
    val text2: Color,
    val text3: Color,
    val icon2: Color,
    val border: Color,
    val borderSoft: Color,
    val borderStrong: Color,
    val perforation: Color,
    val mint: Color,
    val lavender: Color,
    val peach: Color,
    val butter: Color,
    val sky: Color,
    val mintPale: Color,
    val lilac: Color,
    val mintBorder: Color,
    val alert: Color,
    val danger: Color,
    val star: Color,
    val goldInk: Color,
    /** Text on pastel tiles: pastels stay light in both themes. */
    val onPastel: Color,
    val onPastel2: Color,
    val scrim: Color,
    /** Signal yellow, as on airport signs: the one main action on a screen, and what's selected. Never text on light. */
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    /** The departure board: dark in both themes. */
    val board: Color,
    val boardRaised: Color,
    val onBoard: Color,
    val onBoard2: Color,
)

internal val LightSkypassColors = SkypassColors(
    isDark = false,
    bg = Palette.Canvas,
    surface = Palette.White,
    surfaceSunken = Palette.Canvas,
    ink = Palette.Ink,
    onInk = Palette.White,
    brand = Palette.Cobalt,
    onBrand = Palette.White,
    brandDeep = Palette.CobaltDeep,
    text2 = Palette.Slate,
    text3 = Palette.SlateDeep,
    icon2 = Palette.SlateMuted,
    border = Palette.Line,
    borderSoft = Palette.LineSoft,
    borderStrong = Palette.LineStrong,
    perforation = Palette.Perforation,
    mint = Palette.Mint,
    lavender = Palette.Lavender,
    peach = Palette.Peach,
    butter = Palette.Butter,
    sky = Palette.Sky,
    mintPale = Palette.MintPale,
    lilac = Palette.Lilac,
    mintBorder = Palette.MintBorder,
    alert = Palette.Alert,
    danger = Palette.Danger,
    star = Palette.Star,
    goldInk = Palette.GoldInk,
    onPastel = Palette.Ink,
    onPastel2 = Palette.SlateDeep,
    scrim = Color(0xB80B0C0F),
    accent = Palette.Signal,
    accentPressed = Palette.SignalDeep,
    onAccent = Palette.Ink,
    board = Palette.Ink,
    boardRaised = Color(0xFF26282E),
    onBoard = Palette.White,
    onBoard2 = Color(0xFFA6ABB7),
)

internal val DarkSkypassColors = LightSkypassColors.copy(
    isDark = true,
    bg = Palette.Night,
    surface = Palette.NightSurface,
    surfaceSunken = Palette.NightSunken,
    ink = Palette.NightText,
    onInk = Palette.Night,
    brand = Palette.CobaltBright,
    onBrand = Palette.Night,
    text2 = Palette.NightText2,
    text3 = Palette.NightText2,
    icon2 = Color(0xFF7B808C),
    border = Palette.NightLine,
    borderSoft = Color(0xFF24262D),
    borderStrong = Color(0xFF454954),
    perforation = Color(0xFF3A3D46),
    scrim = Color(0xD9000000),
    board = Color(0xFF000000),
)
