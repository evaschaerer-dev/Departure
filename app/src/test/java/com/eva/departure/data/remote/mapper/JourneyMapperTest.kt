package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.domain.Station
import com.eva.departure.domain.TransportMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class JourneyMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Real response from /v1/stationboard?id=8507000&datetime=2026-12-26 21:31,
     * IC 1 to St. Gallen. passList shortened to three of the ten stops.
     */
    private val boardJson = """
        {"station":{"id":"8507000","name":"Bern"},
         "stationboard":[{
           "stop":{"departureTimestamp":1798317060,"delay":1,"platform":"8"},
           "name":"000735","category":"IC","number":"1","to":"St. Gallen",
           "passList":[
             {"station":{"id":"8507000","name":"Bern"},
              "arrivalTimestamp":null,"departureTimestamp":1798317060,"delay":1,"platform":"8"},
             {"station":{"id":"8503000","name":"Zürich HB"},
              "arrivalTimestamp":1798320480,"departureTimestamp":1798321020,"delay":0,"platform":null},
             {"station":{"id":"8506302","name":"St. Gallen"},
              "arrivalTimestamp":1798325520,"departureTimestamp":null,"delay":0,"platform":null}
           ]}]}
    """.trimIndent()

    private fun journey() = json.decodeFromString<StationboardResponseDto>(boardJson)
        .stationboard.single()
        .toJourney()!!

    @Test
    fun takesLineDestinationAndModeLikeTheBoard() {
        val journey = journey()

        assertEquals("IC 1", journey.line)
        assertEquals("St. Gallen", journey.destination)
        assertEquals(TransportMode.Train, journey.mode)
    }

    @Test
    fun mapsAllStopsInOrder() {
        val stops = journey().stops

        assertEquals(
            listOf("Bern", "Zürich HB", "St. Gallen"),
            stops.map { it.station.name },
        )
        assertEquals(Station("8503000", "Zürich HB"), stops[1].station)
    }

    @Test
    fun firstStopHasOnlyDepartureLastOnlyArrival() {
        val stops = journey().stops

        assertNull(stops.first().arrival)
        assertEquals(Instant.ofEpochSecond(1798317060), stops.first().departure)
        assertEquals("8", stops.first().platform)
        assertEquals(1, stops.first().delayMinutes)

        assertEquals(Instant.ofEpochSecond(1798320480), stops[1].arrival)
        assertEquals(Instant.ofEpochSecond(1798321020), stops[1].departure)
        assertNull(stops[1].platform)

        assertEquals(Instant.ofEpochSecond(1798325520), stops.last().arrival)
        assertNull(stops.last().departure)
    }

    @Test
    fun dropsStopsWithoutStationOrTime() {
        val broken = """
            {"stationboard":[{
              "stop":{"departureTimestamp":1798317060},
              "name":"000735","category":"IC","number":"1","to":"St. Gallen",
              "passList":[
                {"station":{"id":"8507000","name":"Bern"},"departureTimestamp":1798317060},
                {"station":null,"arrivalTimestamp":1798320480},
                {"station":{"id":"8503000","name":"Zürich HB"}}
              ]}]}
        """.trimIndent()

        val stops = json.decodeFromString<StationboardResponseDto>(broken)
            .stationboard.single().toJourney()!!.stops

        assertEquals(listOf("Bern"), stops.map { it.station.name })
    }
}
