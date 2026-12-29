package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import com.eva.departure.domain.TransportMode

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
    /**
     * Room speichert ein enum als Text (`"Bus"`). Der Default gilt für
     * Zeilen, die schon vor Version 3 im Cache lagen – ohne ihn könnte die
     * AutoMigration keine NOT-NULL-Spalte anfügen.
     */
    @ColumnInfo(name = "transport_mode", defaultValue = "Train")
    val transportMode: TransportMode,
)
