package com.eva.departure.data.repo

import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.dto.JourneyDto
import com.eva.departure.data.remote.dto.StationDto
import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.data.remote.dto.StopDto
import com.eva.departure.domain.DataError
import com.eva.departure.domain.JourneyResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

class JourneyRepositoryImplTest {

    private val api: TransportApi = mockk()
    private val repository = JourneyRepositoryImpl(api)

    /** 21:31 Schweizer Winterzeit = 20:31 UTC. */
    private val departsAt = Instant.parse("2026-12-26T20:31:00Z")

    private fun entry(name: String, to: String) = JourneyDto(
        stop = StopDto(departureTimestamp = departsAt.epochSecond),
        name = name,
        category = "IC",
        number = "1",
        to = to,
        passList = listOf(
            StopDto(
                station = StationDto(id = "8507000", name = "Bern"),
                departureTimestamp = departsAt.epochSecond,
            ),
        ),
    )

    private val board = StationboardResponseDto(
        station = StationDto(id = "8507000", name = "Bern"),
        stationboard = listOf(entry("015380", "Thun"), entry("000735", "St. Gallen")),
    )

    @Test
    fun asksForTheBoardAtTheDepartureTimeInSwissLocalTime() = runTest {
        coEvery { api.getStationboardAt(any(), any(), any()) } returns board

        repository.getJourney("8507000", "000735", departsAt)

        // Nicht 20:31 (UTC) und nicht die Zeitzone des Geräts.
        coVerify { api.getStationboardAt("8507000", "2026-12-26 21:31", any()) }
    }

    @Test
    fun picksTheJourneyByIdAmongDeparturesOfTheSameMinute() = runTest {
        coEvery { api.getStationboardAt(any(), any(), any()) } returns board

        val result = repository.getJourney("8507000", "000735", departsAt)

        assertTrue(result is JourneyResult.Success)
        assertEquals("St. Gallen", (result as JourneyResult.Success).journey.destination)
    }

    @Test
    fun journeyMissingFromTheBoardIsNotFound() = runTest {
        coEvery { api.getStationboardAt(any(), any(), any()) } returns board

        assertEquals(
            JourneyResult.Failure(DataError.NotFound),
            repository.getJourney("8507000", "999999", departsAt),
        )
    }

    @Test
    fun noConnectionIsANetworkError() = runTest {
        coEvery { api.getStationboardAt(any(), any(), any()) } throws IOException("offline")

        assertEquals(
            JourneyResult.Failure(DataError.Network),
            repository.getJourney("8507000", "000735", departsAt),
        )
    }
}
