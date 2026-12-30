package com.eva.departure.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction

@Dao
interface BoardCacheDao {

    /**
     * Finds a stored board by id or name.
     *
     * `COLLATE NOCASE` only on the name: this way "bern" finds the board
     * "Bern". NOCASE only folds ASCII – that's enough for "zürich" vs.
     * "Zürich", because only the Z differs there.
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
     * Replaces a stop's board completely and clears out old boards.
     *
     * `@Transaction`: all steps succeed together or not at all. Without it, a
     * crash halfway through could leave a board without departures.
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

    /** Two steps instead of a foreign key: first the departures, then the heads. */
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
