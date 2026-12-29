package com.eva.departure.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction

@Dao
interface BoardCacheDao {

    /**
     * Sucht eine gespeicherte Tafel über die id oder den Namen.
     *
     * `COLLATE NOCASE` nur auf dem Namen: So findet "bern" die Tafel "Bern".
     * NOCASE faltet nur ASCII – für "zürich" vs. "Zürich" reicht das, weil
     * sich dort nur das Z unterscheidet.
     */
    @Query(
        """
        SELECT * FROM cached_board
        WHERE station_id = :query OR station_name = :query COLLATE NOCASE
        LIMIT 1
        """,
    )
    suspend fun findBoard(query: String): CachedBoardEntity?

    @Query("SELECT * FROM cached_departure WHERE station_id = :stationId ORDER BY scheduled_departure")
    suspend fun departuresOf(stationId: String): List<CachedDepartureEntity>

    /**
     * Ersetzt die Tafel einer Haltestelle vollständig und räumt alte Tafeln weg.
     *
     * `@Transaction`: Alle Schritte gelingen gemeinsam oder gar nicht. Ohne
     * das könnte ein Absturz mittendrin eine Tafel ohne Abfahrten hinterlassen.
     */
    @Transaction
    suspend fun replaceBoard(
        board: CachedBoardEntity,
        departures: List<CachedDepartureEntity>,
        deleteOlderThan: Long,
    ) {
        deleteDeparturesOf(board.stationId)
        insertBoard(board)
        insertDepartures(departures)
        deleteBoardsOlderThan(deleteOlderThan)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBoard(board: CachedBoardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDepartures(departures: List<CachedDepartureEntity>)

    @Query("DELETE FROM cached_departure WHERE station_id = :stationId")
    suspend fun deleteDeparturesOf(stationId: String)

    /** Zwei Schritte statt Fremdschlüssel: erst die Abfahrten, dann die Köpfe. */
    @Transaction
    suspend fun deleteBoardsOlderThan(cutoff: Long) {
        deleteDeparturesOfBoardsOlderThan(cutoff)
        deleteBoardHeadsOlderThan(cutoff)
    }

    @Query(
        """
        DELETE FROM cached_departure WHERE station_id IN
            (SELECT station_id FROM cached_board WHERE fetched_at < :cutoff)
        """,
    )
    suspend fun deleteDeparturesOfBoardsOlderThan(cutoff: Long)

    @Query("DELETE FROM cached_board WHERE fetched_at < :cutoff")
    suspend fun deleteBoardHeadsOlderThan(cutoff: Long)
}
