package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.Station
import java.time.Instant

/**
 * Gesamter Zustand des Abfahrts-Screens – eine einzige Quelle der Wahrheit.
 *
 * Bewusst eine data class mit einem verschachtelten Sealed Interface statt
 * eines Sealed Interface für den ganzen Screen: Suchleiste, Favoriten und
 * Ortung müssen sichtbar bleiben, während darunter geladen wird oder ein
 * Fehler steht. Wären Loading/Success/Error der äusserste Typ, müsste jeder
 * davon `station`, `favorites` & Co. mitschleppen.
 */
data class DeparturesUiState(
    /**
     * Haltestelle, deren Tafel angezeigt wird – so, wie gewählt, bis die API
     * sie aufgelöst hat ("bern" → "Bern"). Steht in der Suchleiste.
     */
    val station: String = DEFAULT_STATION,
    /** True, solange der Standort ermittelt wird. */
    val isLocating: Boolean = false,
    /** Gesetzt, wenn die Ortung nicht geklappt hat; die UI zeigt einen Hinweis. */
    val locationProblem: LocationProblem? = null,
    val content: Content = Content.Loading,
    /**
     * True während Pull-to-Refresh. Bewusst getrennt von [Content.Loading]:
     * Die alte Tafel bleibt stehen, nur der Indikator dreht sich.
     */
    val isRefreshing: Boolean = false,
    val favorites: List<Station> = emptyList(),
    /** Von der API aufgelöste Haltestelle der angezeigten Tafel; null solange nichts geladen ist. */
    val currentStation: Station? = null,
) {
    val isFavorite: Boolean
        get() = currentStation != null && favorites.any { it.id == currentStation.id }

    sealed interface Content {

        data object Loading : Content

        /**
         * Leere Liste = Haltestelle existiert, hat gerade keine Abfahrten.
         *
         * [cachedAt] ist `null` bei Live-Daten. Sonst stammt die Tafel aus dem
         * Offline-Cache und die UI zeigt "Offline – Stand HH:mm".
         */
        data class Success(
            val departures: List<Departure>,
            val cachedAt: Instant? = null,
        ) : Content

        data class Error(val error: DataError) : Content
    }
}

/** Warum die Ortung nicht zu einer Haltestelle geführt hat. */
sealed interface LocationProblem {

    /** Nutzer hat die Berechtigung nicht erteilt. */
    data object PermissionDenied : LocationProblem

    /** Berechtigung da, aber kein Standort: GPS aus, Emulator, Tunnel. */
    data object NoLocation : LocationProblem

    /** Standort da, aber keine Haltestelle in der Nähe oder Netzfehler. */
    data class NoStationFound(val error: DataError) : LocationProblem
}

const val DEFAULT_STATION = "Bern"
