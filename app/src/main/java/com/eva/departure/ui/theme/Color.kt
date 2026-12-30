package com.eva.departure.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Line colors in the journey detail, per mode of transport. Deliberately fixed
// values instead of colorScheme roles: a train should always be red, even when
// Dynamic Color tints the scheme after the wallpaper. Medium tones so that
// line and dot stay visible on both light and dark backgrounds.
val TrainLine = Color(0xFFE53935)
val BusLine = Color(0xFFF9A825)
val TramLine = Color(0xFF1E88E5)
val ShipLine = Color(0xFF00897B)
