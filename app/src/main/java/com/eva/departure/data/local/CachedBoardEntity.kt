package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Kopf einer zwischengespeicherten Abfahrtstafel: welche Haltestelle, wann geladen. */
@Entity(tableName = "cached_board")
data class CachedBoardEntity(
    @PrimaryKey
    @ColumnInfo(name = "station_id")
    val stationId: String,
    /** Kanonischer Name aus der API, z. B. "Bern". */
    @ColumnInfo(name = "station_name")
    val stationName: String,
    /** Millisekunden seit 1970 – wird in der UI als "Stand HH:mm" angezeigt. */
    @ColumnInfo(name = "fetched_at")
    val fetchedAt: Long,
)
