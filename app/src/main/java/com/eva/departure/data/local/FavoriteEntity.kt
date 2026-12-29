package com.eva.departure.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * Eine Zeile der Tabelle `favorite`.
 *
 * Eigene Klasse statt [com.eva.departure.domain.Station] mit Room-Annotationen:
 * So bleibt die Domain frei von Room, und Spalten wie [addedAt] tauchen
 * nicht im Rest der App auf.
 */
@Entity(tableName = "favorite")
data class FavoriteEntity(
    /** id der API, z. B. "8507000" für Bern. */
    @PrimaryKey
    @ColumnInfo(name = "station_id")
    val stationId: String,
    val name: String,
    /** Millisekunden seit 1970; nur für die Sortierung. */
    @ColumnInfo(name = "added_at")
    val addedAt: Long,
)
