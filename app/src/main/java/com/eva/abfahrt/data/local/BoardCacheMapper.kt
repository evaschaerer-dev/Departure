package com.eva.abfahrt.data.local

import com.eva.abfahrt.domain.Departure
import com.eva.abfahrt.domain.Station
import java.time.Instant

fun Departure.toCachedEntity(stationId: String) = CachedDepartureEntity(
    stationId = stationId,
    departureId = id,
    line = line,
    destination = destination,
    scheduledDeparture = scheduledDeparture.epochSecond,
    delayMinutes = delayMinutes,
    platform = platform,
    transportMode = mode,
)

fun CachedDepartureEntity.toDeparture() = Departure(
    id = departureId,
    line = line,
    destination = destination,
    scheduledDeparture = Instant.ofEpochSecond(scheduledDeparture),
    delayMinutes = delayMinutes,
    platform = platform,
    mode = transportMode,
)

fun CachedBoardEntity.toStation() = Station(id = stationId, name = stationName)
