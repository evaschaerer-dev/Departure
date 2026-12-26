package com.eva.abfahrt.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity

/**
 * Eine Zeile einer zwischengespeicherten Tafel.
 *
 * Zusammengesetzter Primärschlüssel: Dieselbe Fahrt (`departure_id`) kann an
 * mehreren Haltestellen auf der Tafel stehen.
 */
@Entity(
    tableName = "cached_departure",
    primaryKeys = ["station_id", "departure_id"],
)
data class CachedDepartureEntity(
    @ColumnInfo(name = "station_id")
    val stationId: String,
    @ColumnInfo(name = "departure_id")
    val departureId: String,
    val line: String,
    val destination: String,
    /** Fahrplanzeit in Sekunden seit 1970, wie `departureTimestamp` der API. */
    @ColumnInfo(name = "scheduled_departure")
    val scheduledDeparture: Long,
    @ColumnInfo(name = "delay_minutes")
    val delayMinutes: Int,
    val platform: String?,
)
