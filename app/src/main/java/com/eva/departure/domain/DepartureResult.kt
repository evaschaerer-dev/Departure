package com.eva.departure.domain

import java.time.Instant

/**
 * Ergebnis einer Abfrage von Abfahrten – entweder Daten oder ein [DataError].
 *
 * Ersetzt `kotlin.Result`, weil dieses im Fehlerfall nur ein `Throwable`
 * transportieren kann. So bleibt der Fehler ein Wert und keine Exception.
 */
sealed interface DepartureResult {

    /**
     * [station] ist die Haltestelle, zu der die API die Eingabe aufgelöst hat
     * – mit id und kanonischem Namen. Wer "bern" sucht, bekommt "Bern".
     *
     * [cachedAt] ist `null` für frisch geladene Daten. Sonst kam die API
     * nicht durch, und [departures] stammen aus dem Zwischenspeicher – von
     * diesem Zeitpunkt, ohne die inzwischen abgefahrenen Verbindungen.
     */
    data class Success(
        val station: Station,
        val departures: List<Departure>,
        val cachedAt: Instant? = null,
    ) : DepartureResult

    data class Failure(val error: DataError) : DepartureResult
}
