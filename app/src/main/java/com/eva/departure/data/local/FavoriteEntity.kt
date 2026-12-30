package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * One row of the `favorite` table.
 *
 * A separate class instead of [com.eva.departure.domain.Station] with Room
 * annotations: this keeps the domain free of Room, and columns like
 * [addedAt] don't show up in the rest of the app.
 */
@Entity(tableName = "favorite")
data class FavoriteEntity(
    /** id from the API, e.g. "8507000" for Bern. */
    @PrimaryKey
    @ColumnInfo(name = "station_id")
    val stationId: String,
    val name: String,
    /** Milliseconds since 1970; only used for sorting. */
    @ColumnInfo(name = "added_at")
    val addedAt: Long,
)
