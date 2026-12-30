package com.eva.departure.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.time.Instant

/*
 * The app's destinations. A key describes a screen together with its
 * arguments; the back stack is simply a list of such keys.
 *
 * @Serializable so that rememberNavBackStack can save the back stack: after
 * a rotation, or when Android kills the app in the background, you are back
 * on the same trip.
 */

/** Start destination: the departure board. */
@Serializable
data object DeparturesKey : NavKey

/**
 * Stop search. No arguments: it always starts empty, and its result doesn't
 * go back via the key but via
 * [com.eva.departure.ui.search.StationSelection].
 */
@Serializable
data object SearchKey : NavKey

/**
 * Journey detail. Exactly what [com.eva.departure.domain.JourneyRepository]
 * needs to reload the trip – not a whole Departure, because the key is
 * saved and should stay small.
 *
 * The time as Long instead of Instant: kotlinx.serialization doesn't know
 * Instant without a custom serializer.
 */
@Serializable
data class JourneyKey(
    val stationId: String,
    val departureId: String,
    val scheduledDepartureEpochSecond: Long,
) : NavKey {
    val scheduledDeparture: Instant
        get() = Instant.ofEpochSecond(scheduledDepartureEpochSecond)
}
