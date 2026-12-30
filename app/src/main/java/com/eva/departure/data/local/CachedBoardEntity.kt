package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Head of a cached departure board: which stop, when it was loaded. */
@Entity(tableName = "cached_board")
data class CachedBoardEntity(
    @PrimaryKey
    @ColumnInfo(name = "station_id")
    val stationId: String,
    /** Canonical name from the API, e.g. "Bern". */
    @ColumnInfo(name = "station_name")
    val stationName: String,
    /** Milliseconds since 1970 – shown in the UI as "as of HH:mm". */
    @ColumnInfo(name = "fetched_at")
    val fetchedAt: Long,
)
