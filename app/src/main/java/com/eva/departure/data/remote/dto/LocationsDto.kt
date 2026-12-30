package com.eva.departure.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Response of GET /v1/locations.
 *
 * Caution: the list contains not only stops but also addresses
 * (e.g. "Bundesplatz 8, 3011 Bern"). Addresses have `id = null` and
 * `icon = null` – they have to be filtered out when mapping.
 */
@Serializable
data class LocationsResponseDto(
    val stations: List<LocationDto> = emptyList(),
)

@Serializable
data class LocationDto(
    val id: String? = null,
    val name: String? = null,
    /** Straight-line distance in metres; only set for the coordinate search. */
    val distance: Double? = null,
    /** "bus", "tram", "train" … or null for addresses. */
    val icon: String? = null,
)
