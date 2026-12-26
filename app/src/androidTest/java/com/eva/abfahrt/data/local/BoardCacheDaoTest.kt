package com.eva.abfahrt.data.local

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Gegen echtes SQLite: NOCASE, Transaktion und Aufräumen lassen sich nur so prüfen. */
@RunWith(AndroidJUnit4::class)
class BoardCacheDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: BoardCacheDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder<AppDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        dao = db.boardCacheDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun departure(stationId: String, id: String) = CachedDepartureEntity(
        stationId = stationId,
        departureId = id,
        line = "S 1",
        destination = "Thun",
        scheduledDeparture = 1_800_000_000,
        delayMinutes = 0,
        platform = null,
    )

    @Test
    fun findsBoardByIdOrByNameIgnoringCase() = runTest {
        dao.replaceBoard(CachedBoardEntity("8507000", "Bern", 1_000), emptyList(), deleteOlderThan = 0)

        assertEquals("8507000", dao.findBoard("8507000")?.stationId)
        assertEquals("8507000", dao.findBoard("bern")?.stationId)
        assertEquals("8507000", dao.findBoard("BERN")?.stationId)
        assertNull(dao.findBoard("Bern Wankdorf"))
    }

    @Test
    fun replaceBoardDropsTheOldDepartures() = runTest {
        val board = CachedBoardEntity("8507000", "Bern", 1_000)
        dao.replaceBoard(board, listOf(departure("8507000", "a"), departure("8507000", "b")), 0)

        dao.replaceBoard(board.copy(fetchedAt = 2_000), listOf(departure("8507000", "c")), 0)

        assertEquals(listOf("c"), dao.departuresOf("8507000").map { it.departureId })
        assertEquals(2_000L, dao.findBoard("8507000")?.fetchedAt)
    }

    @Test
    fun replaceBoardRemovesBoardsOlderThanCutoff() = runTest {
        dao.replaceBoard(CachedBoardEntity("8503000", "Zürich HB", 1_000), listOf(departure("8503000", "z")), 0)

        dao.replaceBoard(CachedBoardEntity("8507000", "Bern", 5_000), emptyList(), deleteOlderThan = 2_000)

        assertNull(dao.findBoard("8503000"))
        assertEquals(emptyList<CachedDepartureEntity>(), dao.departuresOf("8503000"))
    }
}
