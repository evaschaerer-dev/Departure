package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import com.eva.departure.domain.TransportMode

/**
 * One row of a cached board.
 *
 * Composite primary key: the same trip (`departure_id`) can appear on the
 * boards of several stops.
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
    /** Scheduled time in seconds since 1970, like the API's `departureTimestamp`. */
    @ColumnInfo(name = "scheduled_departure")
    val scheduledDeparture: Long,
    @ColumnInfo(name = "delay_minutes")
    val delayMinutes: Int,
    val platform: String?,
    /**
     * Room stores an enum as text (`"Bus"`). The default applies to rows that
     * were already in the cache before version 3 – without it, the
     * AutoMigration couldn't add a NOT NULL column.
     */
    @ColumnInfo(name = "transport_mode", defaultValue = "Train")
    val transportMode: TransportMode,
)
