package com.eva.departure.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.eva.departure.ui.departures.DeparturesScreen
import com.eva.departure.ui.journey.JourneyScreen
import com.eva.departure.ui.search.SearchScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Hält den Backstack und zeigt dessen obersten Eintrag.
 *
 * Bei Navigation 3 ist der Backstack eine gewöhnliche Liste: Navigieren heisst
 * `add`, zurück heisst `removeLastOrNull`. Es gibt keinen NavController, der
 * den Zustand versteckt.
 *
 * Der Backstack lebt hier und nicht im ViewModel: rememberNavBackStack
 * speichert ihn selbst (wie rememberSaveable), und er gehört zur Activity.
 */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(DeparturesKey)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        // Systemgeste "zurück" und Zurück-Pfeil landen beide hier.
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            // Scrollposition & Co. pro Eintrag sichern (rememberSaveable).
            rememberSaveableStateHolderNavEntryDecorator(),
            // Jeder Eintrag bekommt seinen eigenen ViewModelStore: Zwei
            // geöffnete Fahrten haben zwei JourneyViewModels, und das
            // DeparturesViewModel überlebt, während das Detail offen ist.
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<DeparturesKey> {
                DeparturesScreen(
                    onDepartureClick = { stationId, departure ->
                        backStack.add(
                            JourneyKey(
                                stationId = stationId,
                                departureId = departure.id,
                                scheduledDepartureEpochSecond = departure.scheduledDeparture.epochSecond,
                            ),
                        )
                    },
                    onSearchClick = { backStack.add(SearchKey) },
                )
            }

            entry<SearchKey> {
                // Zurück zur Tafel, ob mit oder ohne Wahl. Die gewählte
                // Haltestelle ist zu diesem Zeitpunkt schon unterwegs
                // (StationSelection), die Tafel lädt sie bereits.
                SearchScreen(onDone = { backStack.removeLastOrNull() })
            }

            entry<JourneyKey> { key ->
                JourneyScreen(
                    // parametersOf reicht den Key an den Konstruktor weiter,
                    // siehe viewModelModule.
                    viewModel = koinViewModel(parameters = { parametersOf(key) }),
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
