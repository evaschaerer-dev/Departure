package com.eva.abfahrt.data.repo

import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.remote.dto.LocationDto
import com.eva.abfahrt.data.remote.dto.LocationsResponseDto
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.StationResult
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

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
}
