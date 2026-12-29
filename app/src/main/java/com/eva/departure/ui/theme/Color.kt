package com.eva.departure.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Linienfarben im Fahrtdetail, je Verkehrsmittel. Bewusst feste Werte statt
// colorScheme-Rollen: Ein Zug soll immer rot sein, auch wenn Dynamic Color
// das Farbschema nach dem Hintergrundbild einfärbt. Mittlere Töne, damit
// Linie und Punkt auf hellem wie dunklem Hintergrund sichtbar bleiben.
val TrainLine = Color(0xFFE53935)
val BusLine = Color(0xFFF9A825)
val TramLine = Color(0xFF1E88E5)
val ShipLine = Color(0xFF00897B)
