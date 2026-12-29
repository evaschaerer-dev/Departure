package com.eva.departure.domain

/**
 * Eine Haltestelle in der Nähe eines Standorts.
 *
 * [name] ist genau der Wert, den `/v1/stationboard?station=` erwartet –
 * damit lässt sich direkt die Abfahrtstafel laden.
 */
data class NearbyStation(
    val id: String,
    val name: String,
    val distanceMeters: Int,
)
