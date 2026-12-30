package com.eva.departure.ui.departures

import com.eva.departure.domain.Station

/**
 * Resolved stop for `DepartureResult.Success` in ViewModel tests.
 * Most tests only check the departures; which station comes with them
 * doesn't matter there.
 */
internal val TEST_STATION = Station(id = "8507000", name = "Bern")
