package com.eva.departure.domain

/**
 * Ein Vorschlag aus der Haltestellensuche während der Eingabe.
 *
 * Anders als [NearbyStation] ohne Distanz: Bei der Textsuche liefert die API
 * keine (`distance: null`). [name] geht unverändert an `/v1/stationboard`.
 */
data class StationSuggestion(
    val id: String,
    val name: String,
)
