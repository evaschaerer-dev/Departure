package com.eva.abfahrt.domain

import java.time.Instant

/**
 * Eine Abfahrt an einer Haltestelle – das, was eine Zeile der Abfahrtstafel zeigt.
 *
 * Bewusst unabhängig von der API: keine DTOs, kein Retrofit, keine Strings aus
 * dem JSON. Das Mapping von [com.eva.abfahrt.data.remote.dto.JourneyDto] auf
 * diese Klasse passiert in der data-Schicht.
 */
data class Departure(
    /** Fahrtnummer der API (`name`), z. B. "015458" – dient als stabiler Key. */
    val id: String,
    /** Linienbezeichnung aus category + number, z. B. "S 4". */
    val line: String,
    /** Endstation der Fahrt, z. B. "Thun". */
    val destination: String,
    /** Fahrplanmässige Abfahrt als absoluter Zeitpunkt, nicht formatiert. */
    val scheduledDeparture: Instant,
    /** Verspätung in Minuten; 0, wenn pünktlich oder keine Echtzeitdaten. */
    val delayMinutes: Int = 0,
    /** Gleis oder Kante, z. B. "5E-H". Null bei Bussen und Trams. */
    val platform: String? = null,
) {
    /** True, sobald die Verspätung angezeigt werden soll. */
    val isDelayed: Boolean
        get() = delayMinutes > 0

    /** Tatsächlich erwartete Abfahrt inklusive Verspätung. */
    val actualDeparture: Instant
        get() = scheduledDeparture.plusSeconds(delayMinutes * 60L)
}
