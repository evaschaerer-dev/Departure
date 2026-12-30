package com.eva.departure.data.remote.mapper

import com.eva.departure.data.remote.dto.LocationsResponseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class StationSuggestionMapperTest {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Shortened but otherwise unchanged response from /v1/locations?query=Bundesplatz.
     *
     * What matters about this data: the API orders by relevance (Luzern before
     * Bern), and at the end there is an address without an id.
     */
    private val bundesplatzJson = """
        {"stations":[
          {"id":"8589775","name":"Luzern, Bundesplatz","score":null,
           "coordinate":{"type":"WGS84","x":47.046449,"y":8.308347},"distance":null,"icon":"bus"},
          {"id":"8590048","name":"Bern, Bundesplatz","score":null,
           "coordinate":{"type":"WGS84","x":46.947047,"y":7.443926},"distance":null,"icon":"bus"},
          {"id":"8589301","name":"Basel, Bundesplatz","score":null,
           "coordinate":{"type":"WGS84","x":47.551342,"y":7.574684},"distance":null,"icon":"tram"},
          {"id":null,"name":"Bundesplatz, Bern","score":null,
           "coordinate":{"type":"WGS84","x":46.947253,"y":7.44354},"distance":null,"icon":null}
        ]}
    """.trimIndent()

    @Test
    fun dropsAddressesAndKeepsApiOrder() {
        val suggestions = json.decodeFromString<LocationsResponseDto>(bundesplatzJson)
            .toStationSuggestions()

        assertEquals(
            listOf("Luzern, Bundesplatz", "Bern, Bundesplatz", "Basel, Bundesplatz"),
            suggestions.map { it.name },
        )
    }

    @Test
    fun emptyResponseGivesEmptyList() {
        // Real response for query=Zuer: no error, just no results.
        val suggestions = json.decodeFromString<LocationsResponseDto>("""{"stations":[]}""")
            .toStationSuggestions()

        assertEquals(emptyList<String>(), suggestions.map { it.name })
    }
}
