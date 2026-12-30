package com.eva.departure.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    /** Not `suspend`: a Flow is asynchronous by itself and emits anew on every change. */
    @Query("SELECT * FROM favorite ORDER BY added_at ASC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    /**
     * IGNORE instead of REPLACE: REPLACE would delete and rewrite the row,
     * i.e. overwrite `added_at` and push the favourite to the end.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorite WHERE station_id = :stationId")
    suspend fun delete(stationId: String)
}
