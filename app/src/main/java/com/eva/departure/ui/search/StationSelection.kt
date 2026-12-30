package com.eva.departure.ui.search

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Delivers the stop chosen in the search screen to the departure board.
 *
 * Navigation 3 has no "return a result". Instead, SearchViewModel and
 * DeparturesViewModel share this object (a `single` in Koin): the search
 * puts the name in, the board takes it out. Neither of them knows the other.
 *
 * A [Channel] instead of a StateFlow, because a choice is an event and not
 * state:
 * - Every choice arrives exactly once. A StateFlow would hand its last value
 *   to every new collector again.
 * - Choosing "Bern" twice in a row arrives twice. A StateFlow swallows equal
 *   values.
 *
 * `CONFLATED`: if nobody is collecting at the moment, the choice is kept –
 * but only the latest one. `send` never has to wait, so `trySend` is enough.
 */
class StationSelection {

    private val channel = Channel<String>(Channel.CONFLATED)

    /** The chosen stop names, each exactly once. */
    val selections: Flow<String> = channel.receiveAsFlow()

    /** [stationName] is passed unchanged to `/v1/stationboard`. */
    fun select(stationName: String) {
        channel.trySend(stationName)
    }
}
