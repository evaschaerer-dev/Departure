package com.eva.departure.domain

import java.time.Instant

/**
 * A departure at a stop – what one row of the departure board shows.
 *
 * Deliberately independent of the API: no DTOs, no Retrofit, no strings from
 * the JSON. The mapping from [com.eva.departure.data.remote.dto.JourneyDto] to
 * this class happens in the data layer.
 */
data class Departure(
    /** Trip number from the API (`name`), e.g. "015458" – serves as a stable key. */
    val id: String,
    /** Line label from category + number, e.g. "S 4". */
    val line: String,
    /** Final stop of the trip, e.g. "Thun". */
    val destination: String,
    /** Scheduled departure as an absolute point in time, not formatted. */
    val scheduledDeparture: Instant,
    /** Delay in minutes; 0 if on time or no real-time data. */
    val delayMinutes: Int = 0,
    /**
     * Platform, bay or pier without its label, e.g. "5E-H" or "F". Buses and
     * trams usually have one too; `null` if the API doesn't provide one.
     */
    val platform: String? = null,
    /** Decides whether [platform] is shown as platform, bay or pier. */
    val mode: TransportMode = TransportMode.Train,
) {
    /** True as soon as the delay should be shown. */
    val isDelayed: Boolean
        get() = delayMinutes > 0

    /** Actually expected departure including the delay. */
    val actualDeparture: Instant
        get() = scheduledDeparture.plusSeconds(delayMinutes * 60L)
}
