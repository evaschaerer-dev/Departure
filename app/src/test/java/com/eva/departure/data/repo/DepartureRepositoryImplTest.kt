package com.eva.departure.data.repo

import com.eva.departure.data.local.BoardCacheDao
import com.eva.departure.data.local.CachedBoardEntity
import com.eva.departure.data.local.CachedDepartureEntity
import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.dto.StationDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.domain.DataError
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class DepartureRepositoryImplTest {

    private val api: TransportApi = mockk()
    private val cache: BoardCacheDao = mockk(relaxUnitFun = true)

    /** "Jetzt" im Test: 26.12.2026, 08:15 UTC. */
    private val now = Instant.parse("2026-12-26T08:15:00Z")
    private val repository = DepartureRepositoryImpl(
        api = api,
        cache = cache,
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )

    private val bernBoard = CachedBoardEntity(
        stationId = "8507000",
        stationName = "Bern",
        fetchedAt = now.minusSeconds(20 * 60).toEpochMilli(), // vor 20 Minuten
    )

    private fun cachedDeparture(id: String, departsAt: Instant, delayMinutes: Int = 0) =
        CachedDepartureEntity(
            stationId = "8507000",
            departureId = id,
            line = "S 1",
            destination = "Thun",
            scheduledDeparture = departsAt.epochSecond,
            delayMinutes = delayMinutes,
            platform = "5",
            transportMode = TransportMode.Train,
        )

    @Test
    fun returnsTheStationTheApiResolvedTo() = runTest {
        // Echte Antwort für station=zurich: Die API löst auf "Zürich HB" auf.
        coEvery { api.getStationboard("zurich", any()) } returns StationboardResponseDto(
            station = StationDto(id = "8503000", name = "Zürich HB"),
        )

        val result = repository.getDepartures("zurich") as DepartureResult.Success

        assertEquals(Station(id = "8503000", name = "Zürich HB"), result.station)
        assertNull(result.cachedAt)
    }

    @Test
    fun storesEveryFreshBoard() = runTest {
        coEvery { api.getStationboard(any(), any()) } returns StationboardResponseDto(
            station = StationDto(id = "8507000", name = "Bern"),
        )

        repository.getDepartures("bern")

        coVerify {
            cache.replaceBoard(
                board = CachedBoardEntity("8507000", "Bern", fetchedAt = now.toEpochMilli()),
                departures = emptyList(),
                deleteOlderThan = now.minusSeconds(24 * 60 * 60).toEpochMilli(),
            )
        }
    }

    @Test
    fun unknownStationIsNotFound() = runTest {
        coEvery { api.getStationboard(any(), any()) } returns StationboardResponseDto(station = null)

        assertEquals(
            DepartureResult.Failure(DataError.NotFound),
            repository.getDepartures("xyzqq"),
        )
    }

    @Test
    fun unknownStationDoesNotFallBackToCache() = runTest {
        // Die API hat geantwortet – eine alte Tafel wäre hier falsch.
        coEvery { api.getStationboard(any(), any()) } returns StationboardResponseDto(station = null)
        coEvery { cache.findBoard(any()) } returns bernBoard

        assertEquals(
            DepartureResult.Failure(DataError.NotFound),
            repository.getDepartures("Bern"),
        )
    }

    @Test
    fun stationWithoutIdIsNotFound() = runTest {
        // Ohne id lässt sich die Haltestelle weder speichern noch zwischenspeichern.
        coEvery { api.getStationboard(any(), any()) } returns StationboardResponseDto(
            station = StationDto(id = null, name = "Irgendwo"),
        )

        assertEquals(
            DepartureResult.Failure(DataError.NotFound),
            repository.getDepartures("Irgendwo"),
        )
    }

    @Test
    fun offlineFallsBackToCachedBoard() = runTest {
        coEvery { api.getStationboard(any(), any()) } throws IOException("offline")
        coEvery { cache.findBoard("bern") } returns bernBoard
        coEvery { cache.departuresOf("8507000") } returns listOf(
            cachedDeparture("a", departsAt = now.plusSeconds(5 * 60)),
        )

        val result = repository.getDepartures(" bern ") as DepartureResult.Success

        assertEquals(Station("8507000", "Bern"), result.station)
        assertEquals(Instant.ofEpochMilli(bernBoard.fetchedAt), result.cachedAt)
        assertEquals(listOf("a"), result.departures.map { it.id })
    }

    @Test
    fun cachedBoardLeavesOutDeparturesThatAreGone() = runTest {
        coEvery { api.getStationboard(any(), any()) } throws IOException("offline")
        coEvery { cache.findBoard(any()) } returns bernBoard
        coEvery { cache.departuresOf(any()) } returns listOf(
            // Fahrplan vor 10 Minuten, pünktlich → weg.
            cachedDeparture("gone", departsAt = now.minusSeconds(10 * 60)),
            // Fahrplan vor 3 Minuten, aber 5 Minuten Verspätung → kommt noch.
            cachedDeparture("late", departsAt = now.minusSeconds(3 * 60), delayMinutes = 5),
            cachedDeparture("next", departsAt = now.plusSeconds(60)),
        )

        val result = repository.getDepartures("Bern") as DepartureResult.Success

        assertEquals(listOf("late", "next"), result.departures.map { it.id })
    }

    @Test
    fun offlineWithoutCacheIsNetworkError() = runTest {
        coEvery { api.getStationboard(any(), any()) } throws IOException("offline")
        coEvery { cache.findBoard(any()) } returns null

        assertEquals(
            DepartureResult.Failure(DataError.Network),
            repository.getDepartures("Bern"),
        )
    }

    @Test
    fun serverErrorAlsoFallsBackToCache() = runTest {
        coEvery { api.getStationboard(any(), any()) } throws IllegalStateException("HTTP 503")
        coEvery { cache.findBoard(any()) } returns bernBoard
        coEvery { cache.departuresOf(any()) } returns emptyList()

        val result = repository.getDepartures("Bern")

        assertEquals(Instant.ofEpochMilli(bernBoard.fetchedAt), (result as DepartureResult.Success).cachedAt)
    }
}
