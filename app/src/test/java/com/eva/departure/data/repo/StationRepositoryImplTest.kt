package com.eva.departure.data.repo

import com.eva.departure.data.remote.TransportApi
import com.eva.departure.data.remote.dto.LocationDto
import com.eva.departure.data.remote.dto.LocationsResponseDto
import com.eva.departure.domain.DataError
import com.eva.departure.domain.StationResult
import com.eva.departure.domain.StationSuggestion
import com.eva.departure.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class StationRepositoryImplTest {

    private val api: TransportApi = mockk()
    private val repository = StationRepositoryImpl(api)

    @Test
    fun returnsNearestStation() = runTest {
        coEvery { api.getLocations(any(), any()) } returns LocationsResponseDto(
            stations = listOf(
                LocationDto(id = "8590048", name = "Bern, Bundesplatz", distance = 8.0),
            ),
        )

        val result = repository.findNearestStation(46.947, 7.444)

        assertEquals(
            "Bern, Bundesplatz",
            (result as StationResult.Success).station.name,
        )
    }

    @Test
    fun rejectsStationsFartherThanTwoKilometres() = runTest {
        // Echte Antwort fuer den Standard-Emulatorstandort in Kalifornien:
        // Die API liefert Brest in der Bretagne, 8659 km entfernt.
        coEvery { api.getLocations(any(), any()) } returns LocationsResponseDto(
            stations = listOf(
                LocationDto(id = "8747400", name = "Brest (F)", distance = 8_659_876.0),
            ),
        )

        val result = repository.findNearestStation(37.422, -122.084)

        assertEquals(StationResult.Failure(DataError.NotFound), result)
    }

    @Test
    fun mapsIoExceptionToNetworkError() = runTest {
        coEvery { api.getLocations(any(), any()) } throws IOException("offline")

        val result = repository.findNearestStation(46.947, 7.444)

        assertEquals(StationResult.Failure(DataError.Network), result)
    }

    @Test
    fun searchReturnsSuggestions() = runTest {
        coEvery { api.searchLocations("Bern", any()) } returns LocationsResponseDto(
            stations = listOf(LocationDto(id = "8507000", name = "Bern")),
        )

        val result = repository.searchStations("  Bern ")

        assertEquals(
            SuggestionsResult.Success(listOf(StationSuggestion("8507000", "Bern"))),
            result,
        )
    }

    @Test
    fun blankSearchDoesNotCallApi() = runTest {
        val result = repository.searchStations("   ")

        assertEquals(SuggestionsResult.Success(emptyList()), result)
        coVerify(exactly = 0) { api.searchLocations(any(), any()) }
    }

    @Test
    fun searchMapsIoExceptionToNetworkError() = runTest {
        coEvery { api.searchLocations(any(), any()) } throws IOException("offline")

        val result = repository.searchStations("Bern")

        assertEquals(SuggestionsResult.Failure(DataError.Network), result)
    }

    @Test(expected = CancellationException::class)
    fun searchRethrowsCancellation() = runTest {
        coEvery { api.searchLocations(any(), any()) } throws CancellationException("newer query")

        repository.searchStations("Bern")
    }
}
