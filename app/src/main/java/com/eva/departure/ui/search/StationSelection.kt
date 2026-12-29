package com.eva.departure.ui.search

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Überbringt die im Suchscreen gewählte Haltestelle an die Abfahrtstafel.
 *
 * Navigation 3 kennt kein "Ergebnis zurückgeben". Stattdessen teilen sich
 * SearchViewModel und DeparturesViewModel dieses Objekt (in Koin ein
 * `single`): Die Suche legt den Namen hinein, die Tafel nimmt ihn heraus.
 * Keiner der beiden kennt den anderen.
 *
 * Ein [Channel] statt eines StateFlow, weil eine Auswahl ein Ereignis ist und
 * kein Zustand:
 * - Jede Auswahl kommt genau einmal an. Ein StateFlow würde seinen letzten
 *   Wert jedem neuen Sammler nochmals geben.
 * - Zweimal nacheinander "Bern" wählen kommt zweimal an. Ein StateFlow
 *   verschluckt gleiche Werte.
 *
 * `CONFLATED`: Sammelt gerade niemand, wird die Auswahl aufbewahrt – aber nur
 * die letzte. `send` muss so nie warten, darum reicht `trySend`.
 */
class StationSelection {

    private val channel = Channel<String>(Channel.CONFLATED)

    /** Die gewählten Haltestellennamen, jeder genau einmal. */
    val selections: Flow<String> = channel.receiveAsFlow()

    /** [stationName] geht unverändert an `/v1/stationboard`, wie bisher. */
    fun select(stationName: String) {
        channel.trySend(stationName)
    }
}
