package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationsResponseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class NearbyStationMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Gekürzte, aber unveränderte Antwort von
     * /v1/locations?x=46.9470&y=7.4440 (Bern, Bundesplatz).
     *
     * Wichtig an diesen Daten: Der erste Eintrag ist eine Adresse ohne id,
     * und er steht trotz grösserer Distanz vor der Haltestelle.
     */
    private val locationsJson = """
        {"stations":[
          {"id":null,"name":"Bundesplatz 8, 3011 Bern","score":null,
           "coordinate":{"type":"WGS84","x":46.947157,"y":7.44361},
           "distance":34.36879857977274,"icon":null},
          {"id":"8590048","name":"Bern, Bundesplatz","score":null,
           "coordinate":{"type":"WGS84","x":46.947047,"y":7.443926},
           "distance":8,"icon":"bus"},
          {"id":"8588989","name":"Bern, Bärenplatz","score":null,
           "coordinate":{"type":"WGS84","x":46.948126,"y":7.442866},
           "distance":152,"icon":"tram"}
        ]}
    """.trimIndent()

    @Test
    fun dropsAddressesWithoutId() {
        val stations = json.decodeFromString<LocationsResponseDto>(locationsJson)
            .toNearbyStations()

        assertEquals(2, stations.size)
        assertEquals(listOf("Bern, Bundesplatz", "Bern, Bärenplatz"), stations.map { it.name })
    }

    @Test
    fun sortsByDistanceSoFirstIsNearest() {
        val stations = json.decodeFromString<LocationsResponseDto>(locationsJson)
            .toNearbyStations()

        assertEquals("8590048", stations.first().id)
        assertEquals(8, stations.first().distanceMeters)
    }

    @Test
    fun returnsEmptyListWhenOnlyAddressesAreFound() {
        val onlyAddresses = """
            {"stations":[{"id":null,"name":"Irgendwo 1","distance":12,"icon":null}]}
        """.trimIndent()

        val stations = json.decodeFromString<LocationsResponseDto>(onlyAddresses)
            .toNearbyStations()

        assertEquals(emptyList<String>(), stations.map { it.name })
    }
}
