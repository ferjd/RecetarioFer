package com.fernandodiaz.recetario

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

data class Pal(
    val dark: Boolean,
    val bg: Color,
    val sf: Color,
    val tx: Color,
    val mu: Color,
    val ln: Color,
    val ac: Color,
    val ac2: Color,
    val on: Color,
    val dg: Color,
    val st: Color,
    val off: Color
)

val DarkPal = Pal(
    true, Color(0xFF171614), Color(0xFF211F1C), Color(0xFFEFEBE4), Color(0xFF9A9388), Color(0xFF33302B),
    Color(0xFF8BC3A0), Color(0xFF243129), Color(0xFF10201A), Color(0xFFE07A68), Color(0xFFFFC247), Color(0xFF4A463F)
)

val LightPal = Pal(
    false, Color(0xFFFAF8F5), Color(0xFFFFFFFF), Color(0xFF1F1D1A), Color(0xFF7A746B), Color(0xFFE8E3DB),
    Color(0xFF3F6B4E), Color(0xFFE6EFE9), Color(0xFFFFFFFF), Color(0xFFB3402F), Color(0xFFF2A900), Color(0xFFD9D3C9)
)

val RosePal = Pal(
    false, Color(0xFFFFF4F7), Color(0xFFFFFFFF), Color(0xFF4A2330), Color(0xFFA2707F), Color(0xFFF6D3DE),
    Color(0xFFD6457A), Color(0xFFFDE3EC), Color(0xFFFFFFFF), Color(0xFFC0322F), Color(0xFFF0A020), Color(0xFFF2C6D4)
)

fun palFor(theme: String): Pal = when (theme) {
    "rose" -> RosePal
    "light" -> LightPal
    else -> DarkPal
}

val LocalPal = compositionLocalOf { DarkPal }
