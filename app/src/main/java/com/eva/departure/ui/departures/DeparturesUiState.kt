package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.Station
import java.time.Instant

/**
 * Entire state of the departures screen – a single source of truth.
 *
 * Deliberately a data class with a nested sealed interface instead of one
 * sealed interface for the whole screen: the search bar, favorites and
 * location must stay visible while the board below is loading or shows an
 * error. If Loading/Success/Error were the outermost type, each of them
 * would have to carry `station`, `favorites` and the rest.
 */
data class DeparturesUiState(
    /**
     * Stop whose board is shown – as chosen, until the API has resolved it
     * ("bern" → "Bern"). Shown in the search bar.
     */
    val station: String = DEFAULT_STATION,
    /** True while the location is being determined. */
    val isLocating: Boolean = false,
    /** Set when locating failed; the UI shows a hint. */
    val locationProblem: LocationProblem? = null,
    val content: Content = Content.Loading,
    /**
     * True during pull-to-refresh. Deliberately separate from [Content.Loading]:
     * the old board stays in place, only the indicator spins.
     */
    val isRefreshing: Boolean = false,
    val favorites: List<Station> = emptyList(),
    /** Stop of the shown board as resolved by the API; null while nothing is loaded. */
    val currentStation: Station? = null,
) {
    val isFavorite: Boolean
        get() = currentStation != null && favorites.any { it.id == currentStation.id }

    sealed interface Content {

        data object Loading : Content

        /**
         * Empty list = the stop exists but has no departures right now.
         *
         * [cachedAt] is `null` for live data. Otherwise the board comes from
         * the offline cache and the UI shows "Offline – as of HH:mm".
         */
        data class Success(
            val departures: List<Departure>,
            val cachedAt: Instant? = null,
        ) : Content

        data class Error(val error: DataError) : Content
    }
}

/** Why locating did not lead to a stop. */
sealed interface LocationProblem {

    /** The user did not grant the permission. */
    data object PermissionDenied : LocationProblem

    /** Permission granted, but no location: GPS off, emulator, tunnel. */
    data object NoLocation : LocationProblem

    /** Location known, but no stop nearby or a network error. */
    data class NoStationFound(val error: DataError) : LocationProblem
}

const val DEFAULT_STATION = "Bern"
