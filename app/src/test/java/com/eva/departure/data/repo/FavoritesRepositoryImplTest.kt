package com.eva.departure.data.repo

import com.eva.departure.data.local.FavoriteDao
import com.eva.departure.data.local.FavoriteEntity
import com.eva.departure.domain.Station
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Only checks the mapping between domain and entity. Whether Room really
 * stores and sorts the data is tested by `FavoriteDaoTest` on the device.
 */
class FavoritesRepositoryImplTest {

    private val dao: FavoriteDao = mockk(relaxUnitFun = true)
    private val now = Instant.parse("2026-12-26T08:15:00Z")
    private val repository = FavoritesRepositoryImpl(
        dao = dao,
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )

    @Test
    fun addStoresStationWithCurrentTime() = runTest {
        repository.add(Station(id = "8507000", name = "Bern"))

        coVerify {
            dao.insert(FavoriteEntity(stationId = "8507000", name = "Bern", addedAt = now.toEpochMilli()))
        }
    }

    @Test
    fun observeFavoritesMapsEntitiesToStations() = runTest {
        every { dao.observeAll() } returns flowOf(
            listOf(
                FavoriteEntity(stationId = "8507000", name = "Bern", addedAt = 1),
                FavoriteEntity(stationId = "8503000", name = "Zürich HB", addedAt = 2),
            ),
        )

        val favorites = repository.observeFavorites().first()

        assertEquals(
            listOf(Station("8507000", "Bern"), Station("8503000", "Zürich HB")),
            favorites,
        )
    }

    @Test
    fun removeDeletesById() = runTest {
        coEvery { dao.delete(any()) } returns Unit

        repository.remove("8507000")

        coVerify { dao.delete("8507000") }
    }
}
