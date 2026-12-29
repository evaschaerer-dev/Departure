package com.eva.departure.ui.departures

import com.eva.departure.domain.Station

/**
 * Aufgelöste Haltestelle für `DepartureResult.Success` in ViewModel-Tests.
 * Die meisten Tests prüfen nur die Abfahrten; welche Station dabei steht,
 * spielt dort keine Rolle.
 */
internal val TEST_STATION = Station(id = "8507000", name = "Bern")
