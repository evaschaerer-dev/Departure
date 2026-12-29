package com.eva.departure.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import java.time.Instant

/*
 * Die Ziele der App. Ein Key beschreibt einen Screen samt seinen Argumenten;
 * der Backstack ist schlicht eine Liste solcher Keys.
 *
 * @Serializable, damit rememberNavBackStack den Backstack speichern kann:
 * Nach Drehen oder wenn Android die App im Hintergrund beendet, steht man
 * wieder auf derselben Fahrt.
 */

/** Startziel: die Abfahrtstafel. */
@Serializable
data object DeparturesKey : NavKey

/**
 * Haltestellensuche. Ohne Argumente: Sie beginnt immer leer, und ihr Ergebnis
 * geht nicht über den Key zurück, sondern über
 * [com.eva.departure.ui.search.StationSelection].
 */
@Serializable
data object SearchKey : NavKey

/**
 * Fahrtdetail. Genau das, was [com.eva.departure.domain.JourneyRepository]
 * braucht, um die Fahrt neu zu laden – keine ganze Departure, denn der Key
 * wird gespeichert und soll klein bleiben.
 *
 * Die Zeit als Long statt Instant: kotlinx.serialization kennt Instant nicht
 * ohne eigenen Serializer.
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
