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
 * Holds the back stack and shows its top entry.
 *
 * With Navigation 3 the back stack is an ordinary list: navigating means
 * `add`, going back means `removeLastOrNull`. There is no NavController
 * hiding the state.
 *
 * The back stack lives here and not in the ViewModel: rememberNavBackStack
 * saves it itself (like rememberSaveable), and it belongs to the activity.
 */
@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(DeparturesKey)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        // The system back gesture and the back arrow both end up here.
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            // Save scroll position & co. per entry (rememberSaveable).
            rememberSaveableStateHolderNavEntryDecorator(),
            // Every entry gets its own ViewModelStore: two open trips have
            // two JourneyViewModels, and the DeparturesViewModel survives
            // while the detail is open.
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
                // Back to the board, with or without a choice. The chosen
                // stop is already on its way at this point (StationSelection),
                // the board is already loading it.
                SearchScreen(onDone = { backStack.removeLastOrNull() })
            }

            entry<JourneyKey> { key ->
                JourneyScreen(
                    // parametersOf passes the key on to the constructor,
                    // see viewModelModule.
                    viewModel = koinViewModel(parameters = { parametersOf(key) }),
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}
