package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.StationboardResponseDto
import com.eva.departure.domain.TransportMode
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DepartureMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    /** Shortened but otherwise unchanged response from /v1/stationboard?station=Bern. */
    private val stationboardJson = """
        {
          "station": {"id":"8507000","name":"Bern","score":null,
            "coordinate":{"type":"WGS84","x":46.948831,"y":7.439129},"distance":null},
          "stationboard": [
            {
              "stop": {"station":{"id":"8507000","name":"Bern"},
                "arrival":null,"arrivalTimestamp":null,
                "departure":"2026-12-19T16:42:00+0100","departureTimestamp":1797694920,
                "delay":3,"platform":"5E-H",
                "prognosis":{"platform":null,"arrival":null,
                  "departure":"2026-12-19T16:45:00+0100","capacity1st":1,"capacity2nd":2},
                "realtimeAvailability":null},
              "name":"015458","category":"S","subcategory":null,"categoryCode":5,
              "number":"4","operator":"BLS-bls","to":"Thun","passList":[],
              "capacity1st":null,"capacity2nd":null
            },
            {
              "stop": {"departureTimestamp":null,"delay":null,"platform":null},
              "name":"099999","category":"S","number":"9","to":"Thun"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun mapsStationboardEntryToDeparture() {
        val departures = json.decodeFromString<StationboardResponseDto>(stationboardJson)
            .toDepartures()

        // The second entry has no timestamp and is dropped.
        assertEquals(1, departures.size)

        val departure = departures.first()
        assertEquals("015458", departure.id)
        assertEquals("S 4", departure.line)
        assertEquals("Thun", departure.destination)
        assertEquals("5E-H", departure.platform)
        assertEquals(TransportMode.Train, departure.mode)
        assertEquals(3, departure.delayMinutes)
        assertEquals(Instant.ofEpochSecond(1797694920), departure.scheduledDeparture)
    }

    /**
     * Real entries from "Bern, Bahnhof" and "Luzern, Bahnhofquai" (shortened):
     * buses and ships have a departure point too, it's just called differently.
     */
    @Test
    fun derivesTransportModeFromCategory() {
        val busAndShip = """
            {"stationboard":[
              {"stop":{"departureTimestamp":1798319220,"delay":2,"platform":"F"},
               "name":"013711","category":"B","number":"20","to":"Bern, Länggasse"},
              {"stop":{"departureTimestamp":1798319220,"delay":null,"platform":"3"},
               "name":"000831","category":"BAT","number":"3602","to":"Kehrsiten-Bürgenstock"}
            ]}
        """.trimIndent()

        val (bus, ship) = json.decodeFromString<StationboardResponseDto>(busAndShip).toDepartures()

        assertEquals(TransportMode.Bus, bus.mode)
        assertEquals("F", bus.platform)
        assertEquals(TransportMode.Ship, ship.mode)
        assertEquals("3", ship.platform)
    }

    /**
     * Real entries from Bern and Brig (shortened): EC and ICE have no line
     * number, the API repeats the trip number from `name` in `number`.
     */
    @Test
    fun showsOnlyCategoryWhenNumberIsTheTripNumber() {
        val longDistance = """
            {"stationboard":[
              {"stop":{"departureTimestamp":1798627620,"delay":null,"platform":"6"},
               "name":"000101","category":"ICE","number":"000101","to":"Brig"},
              {"stop":{"departureTimestamp":1798627980,"delay":null,"platform":"3"},
               "name":"000066","category":"EC","number":"000066","to":"Basel SBB"},
              {"stop":{"departureTimestamp":1798628040,"delay":null,"platform":"7"},
               "name":"000820","category":"IC","number":"8","to":"Brig"}
            ]}
        """.trimIndent()

        val (ice, ec, ic) = json.decodeFromString<StationboardResponseDto>(longDistance)
            .toDepartures()

        assertEquals("ICE", ice.line)
        assertEquals("EC", ec.line)
        // A real line number stays.
        assertEquals("IC 8", ic.line)
        // The trip number still serves as the id.
        assertEquals("000101", ice.id)
    }

    @Test
    fun mapsCategoriesToTransportModes() {
        assertEquals(TransportMode.Bus, transportModeOf("B"))
        assertEquals(TransportMode.Tram, transportModeOf("T"))
        assertEquals(TransportMode.Ship, transportModeOf("BAT"))
        assertEquals(TransportMode.Train, transportModeOf("IC"))
        assertEquals(TransportMode.Train, transportModeOf("S"))
        // Unknown or missing: train, because most categories are trains.
        assertEquals(TransportMode.Train, transportModeOf("FUN"))
        assertEquals(TransportMode.Train, transportModeOf(null))
    }

    @Test
    fun addsDelayToActualDeparture() {
        val departure = json.decodeFromString<StationboardResponseDto>(stationboardJson)
            .toDepartures()
            .first()

        assertTrue(departure.isDelayed)
        assertEquals(
            departure.scheduledDeparture.plusSeconds(180),
            departure.actualDeparture,
        )
    }

    @Test
    fun treatsBlankPlatformAsMissing() {
        val withBlankPlatform = """
            {"stationboard":[{
              "stop":{"departureTimestamp":1797694920,"platform":"","delay":null},
              "name":"015458","category":"S","number":"4","to":"Thun"
            }]}
        """.trimIndent()

        val departure = json.decodeFromString<StationboardResponseDto>(withBlankPlatform)
            .toDepartures()
            .first()

        assertNull(departure.platform)
        assertEquals(0, departure.delayMinutes)
    }
}
