package com.eva.departure.domain

/**
 * A stop as the API knows it.
 *
 * [name] is the canonical spelling from `/v1/stationboard`: the API resolves
 * "bern" to "Bern" and "zurich" to "Zürich HB". [id] is stable and unique –
 * favourites are identified by it, not by the name.
 */
data class Station(
    val id: String,
    val name: String,
)
