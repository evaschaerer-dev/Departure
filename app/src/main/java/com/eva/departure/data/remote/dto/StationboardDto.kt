package com.eva.departure.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Response of GET /v1/stationboard.
 *
 * All fields are nullable with a default, because the API returns `null` for
 * many connections (e.g. no platform at intermediate stops). API fields not
 * listed here – capacity1st/2nd, score, distance – are deliberately left out;
 * the `Json` setup ignores unknown keys.
 */
@Serializable
data class StationboardResponseDto(
    val station: StationDto? = null,
    val stationboard: List<JourneyDto> = emptyList(),
)

@Serializable
data class StationDto(
    val id: String? = null,
    val name: String? = null,
    val coordinate: CoordinateDto? = null,
)

@Serializable
data class CoordinateDto(
    val type: String? = null,
    val x: Double? = null,
    val y: Double? = null,
)

/** One departure: line, destination and the matching stop at this station. */
@Serializable
data class JourneyDto(
    val stop: StopDto? = null,
    val name: String? = null,
    val category: String? = null,
    val number: String? = null,
    val operator: String? = null,
    val to: String? = null,
    /**
     * All stops of the trip from this stop on, part of the stationboard
     * response (checked). First entry = this stop (departure only), last one
     * = destination (arrival only).
     */
    val passList: List<StopDto> = emptyList(),
)

/** A stop – as the departure's `stop` or as an entry of the `passList`. */
@Serializable
data class StopDto(
    val station: StationDto? = null,
    val arrivalTimestamp: Long? = null,
    val departure: String? = null,
    val departureTimestamp: Long? = null,
    val delay: Int? = null,
    val platform: String? = null,
    val prognosis: PrognosisDto? = null,
)

/** Real-time prognosis; fields are null as long as there is no live data. */
@Serializable
data class PrognosisDto(
    val platform: String? = null,
    val departure: String? = null,
)
