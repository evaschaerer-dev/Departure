package com.eva.departure.domain

/**
 * Verkehrsmittel einer Abfahrt. Bestimmt, wie die UI die Abfahrtsstelle
 * benennt: Gleis, Kante oder Steg.
 *
 * Abgeleitet aus `category` der API (geprüft gegen echte Antworten): `B` Bus,
 * `T` Tram, `BAT` Schiff; Züge heissen `S`, `IC`, `IR`, `RE`, `R`, `EC`,
 * `ICE` usw. Unbekannte Kategorien gelten als Zug – die meisten Kategorien
 * sind Zugkategorien.
 */
enum class TransportMode {
    Train,
    Bus,
    Tram,
    Ship,
}
