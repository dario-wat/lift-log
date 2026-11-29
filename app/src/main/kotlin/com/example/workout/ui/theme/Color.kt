package com.example.workout.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.workout.data.Category

object Palette {
  val Background = Color(0xFF0D0F14)
  val Surface = Color(0xFF161A22)
  val SurfaceHigh = Color(0xFF1E2330)
  val SurfaceHigher = Color(0xFF272D3C)
  val Outline = Color(0xFF2A3040)
  val TextPrimary = Color(0xFFF2F4F8)
  val TextSecondary = Color(0xFF8A93A6)
  val TextTertiary = Color(0xFF5A6275)
  val Accent = Color(0xFFFF8A3D)
  val AccentSoft = Color(0xFFFFB37A)
  val OnAccent = Color(0xFF1A0F06)
  val Danger = Color(0xFFFF6B6B)
}

val Category.color: Color
  get() =
    when (this) {
      Category.CHEST -> Color(0xFFFF6B6B)
      Category.BACK -> Color(0xFF4DABF7)
      Category.LEGS -> Color(0xFF69DB7C)
      Category.SHOULDERS -> Color(0xFFFFD43B)
      Category.ARMS -> Color(0xFFB197FC)
      Category.CORE -> Color(0xFF38D9A9)
      Category.OTHER -> Color(0xFFADB5BD)
    }
