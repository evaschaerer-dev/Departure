package com.eva.abfahrt.data.repo

import com.eva.abfahrt.data.remote.TransportApi
import com.eva.abfahrt.data.remote.dto.StationDto
import com.eva.abfahrt.data.remote.dto.StationboardResponseDto
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.DepartureResult
import com.eva.abfahrt.domain.Station
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DepartureRepositoryImplTest {

    private val api: TransportApi = mockk()
    private val repository = DepartureRepositoryImpl(api)

    @Test
    fun returnsTheStationTheApiResolvedTo() = runTest {
        // Echte Antwort für station=zurich: Die API löst auf "Zürich HB" auf.
        coEvery { api.getStationboard("zurich", any()) } returns StationboardResponseDto(
            station = StationDto(id = "8503000", name = "Zürich HB"),
        )

        val result = repository.getDepartures("zurich")

        assertEquals(
            Station(id = "8503000", name = "Zürich HB"),
            (result as DepartureResult.Success).station,
        )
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
    fun stationWithoutIdIsNotFound() = runTest {
        // Ohne id lässt sich die Haltestelle nicht als Favorit speichern.
        coEvery { api.getStationboard(any(), any()) } returns StationboardResponseDto(
            station = StationDto(id = null, name = "Irgendwo"),
        )

        assertEquals(
            DepartureResult.Failure(DataError.NotFound),
            repository.getDepartures("Irgendwo"),
        )
    }
}
