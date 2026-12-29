package com.eva.departure.data.local

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Läuft auf Gerät oder Emulator gegen eine echte, aber flüchtige Datenbank:
 * Nur so lässt sich prüfen, was Room und SQLite tatsächlich tun.
 */
@RunWith(AndroidJUnit4::class)
class FavoriteDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: FavoriteDao

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder<AppDatabase>(context)
            .setDriver(AndroidSQLiteDriver())
            .build()
        dao = db.favoriteDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun returnsFavoritesInOrderAdded() = runTest {
        dao.insert(FavoriteEntity("8503000", "Zürich HB", addedAt = 2))
        dao.insert(FavoriteEntity("8507000", "Bern", addedAt = 1))

        assertEquals(listOf("Bern", "Zürich HB"), dao.observeAll().first().map { it.name })
    }

    @Test
    fun addingAnExistingFavoriteKeepsItsPosition() = runTest {
        dao.insert(FavoriteEntity("8507000", "Bern", addedAt = 1))
        dao.insert(FavoriteEntity("8503000", "Zürich HB", addedAt = 2))
        dao.insert(FavoriteEntity("8507000", "Bern", addedAt = 3))

        val favorites = dao.observeAll().first()
        assertEquals(listOf("8507000", "8503000"), favorites.map { it.stationId })
        assertEquals(1L, favorites.first().addedAt)
    }

    @Test
    fun deleteRemovesOnlyThatStation() = runTest {
        dao.insert(FavoriteEntity("8507000", "Bern", addedAt = 1))
        dao.insert(FavoriteEntity("8503000", "Zürich HB", addedAt = 2))

        dao.delete("8507000")

        assertEquals(listOf("8503000"), dao.observeAll().first().map { it.stationId })
    }
}
