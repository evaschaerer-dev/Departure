package com.eva.abfahrt.domain

/**
 * Ergebnis einer Abfrage von Abfahrten – entweder Daten oder ein [DataError].
 *
 * Ersetzt `kotlin.Result`, weil dieses im Fehlerfall nur ein `Throwable`
 * transportieren kann. So bleibt der Fehler ein Wert und keine Exception.
 */
sealed interface DepartureResult {

    data class Success(val departures: List<Departure>) : DepartureResult

    data class Failure(val error: DataError) : DepartureResult
}
