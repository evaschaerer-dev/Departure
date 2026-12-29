package com.eva.departure.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    /** Nicht `suspend`: Ein Flow liefert selbst asynchron, bei jeder Änderung neu. */
    @Query("SELECT * FROM favorite ORDER BY added_at ASC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    /**
     * IGNORE statt REPLACE: REPLACE würde die Zeile löschen und neu schreiben,
     * also `added_at` überschreiben und den Favoriten ans Ende schieben.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE station_id = :stationId")
    suspend fun delete(stationId: String)
}
