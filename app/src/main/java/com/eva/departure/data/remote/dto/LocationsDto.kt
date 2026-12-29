package com.eva.departure.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Antwort von GET /v1/locations.
 *
 * Achtung: Die Liste enthält nicht nur Haltestellen, sondern auch Adressen
 * (z. B. "Bundesplatz 8, 3011 Bern"). Adressen haben `id = null` und
 * `icon = null` – sie müssen beim Mappen aussortiert werden.
 */
@Serializable
data class LocationsResponseDto(
    val stations: List<LocationDto> = emptyList(),
)

@Serializable
data class LocationDto(
    val id: String? = null,
    val name: String? = null,
    /** Luftlinie in Metern; nur bei Koordinatensuche gesetzt. */
    val distance: Double? = null,
    /** "bus", "tram", "train" … oder null bei Adressen. */
    val icon: String? = null,
)
