package com.eva.departure.domain

/**
 * Eine Haltestelle, wie die API sie kennt.
 *
 * [name] ist die kanonische Schreibweise aus `/v1/stationboard`: Die API
 * löst "bern" zu "Bern" und "zurich" zu "Zürich HB" auf. [id] ist stabil und
 * eindeutig – darüber werden Favoriten identifiziert, nicht über den Namen.
 */
data class Station(
    val id: String,
    val name: String,
)
