package com.eva.abfahrt.domain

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
     */
    data class Success(
        val station: Station,
        val departures: List<Departure>,
    ) : DepartureResult

    data class Failure(val error: DataError) : DepartureResult
}
