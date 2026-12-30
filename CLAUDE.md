# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# Departure – ÖV-Abfahrtsmonitor (Android)

## Ziel
Portfolio-Projekt: Kotlin + Jetpack Compose, Daten von transport.opendata.ch/v1
(/locations, /stationboard).

Die App heisst **Departure** (`app_name`, in allen Sprachen gleich). Package und
Klassen heissen ebenso (`com.eva.departure`, auch `applicationId` und `namespace`,
`DepartureApplication`, `DepartureTheme`). Die `applicationId` ist nach der
ersten Veröffentlichung im Play Store nicht mehr änderbar.
Der Room-Schemaordner heisst nach der Datenbankklasse
(`app/schemas/com.eva.departure.data.local.AppDatabase`) – bei einer
Umbenennung mitziehen, sonst fehlen die alten Schemas für die AutoMigrations.

## Stand (Dezember 2026)
Alle geplanten Funktionen laufen: Haltestelle im eigenen Suchscreen suchen
(mit Vorschlägen) oder orten → Abfahrtstafel → Fahrtdetail. Beide
API-Endpunkte sind angebunden, 81 Unit-Tests grün, 14 instrumentierte Tests
(davon 6 Compose-UI-Tests in `DeparturesContentTest`) zuletzt vor
Fahrtdetail-UI und Suchscreen grün gelaufen. UI viersprachig. Favoriten laufen (Herz neben der
Haltestelle, Chips darunter). Offline-Anzeige läuft („Offline – Stand HH:mm“
über der Tafel). Pull-to-Refresh läuft (`PullToRefreshBox` um die Tafel), ebenso die
automatische Aktualisierung alle 60 s. Jede Abfahrt steht auf einer `Card`,
mit Abfahrtsstelle als „Gleis 7“, „Kante F“ oder „Steg 3“. Navigation 3 ist
eingebaut: Antippen einer Karte öffnet das Fahrtdetail mit allen Halten an
einer senkrechten Linie (volle Punkte für Start/Ziel, Ringe dazwischen) und
einem Kopf mit farbigem Linien-Badge. Farbe je Verkehrsmittel.

- `domain/`: `Departure`, `DataError`, `DepartureResult`, `DepartureRepository`,
  `Station`, `NearbyStation`, `StationResult`, `StationSuggestion`,
  `SuggestionsResult`, `StationRepository`, `FavoritesRepository`,
  `LocationProvider`, `TransportMode` (Train/Bus/Tram/Ship), `Journey`,
  `JourneyStop`, `JourneyResult`, `JourneyRepository`
- `data/remote/`: `TransportApi` (`getStationboard`, `getLocations`,
  `searchLocations`, `getStationboardAt`), DTOs und Mapper für beide
  Endpunkte, `JourneyMapper` (aus `passList`)
- `data/repo/`: `DepartureRepositoryImpl`, `StationRepositoryImpl`
  (verwirft Treffer über 2 km, sonst meldet der Emulator Brest;
  `searchStations` fragt bei leerer Eingabe gar nicht erst an),
  `FavoritesRepositoryImpl`, `JourneyRepositoryImpl` (kein Offline-Cache)
- `data/local/`: Room 3 – `AppDatabase` (Version 3), `FavoriteEntity`,
  `FavoriteDao`, `CachedBoardEntity`, `CachedDepartureEntity`, `BoardCacheDao`
- `data/location/`: `FusedLocationProvider` (Play Services, Interface in domain)
- `ui/departures/`: `DeparturesViewModel`, `DeparturesScreen`,
  `StationSearchField.kt` (`StationSearchBar` öffnet die Suche, rechts
  darin das Ortungs-Icon), `Favorites.kt` (`CurrentStationRow`, `FavoritesRow`), `DeparturesHeader` (Hero-Bild `res/drawable-nodpi/hero_train.jpg`)
- `ui/navigation/`: `NavKeys.kt` (`DeparturesKey`, `SearchKey`, `JourneyKey`),
  `AppNavigation` (`NavDisplay`, von `MainActivity` gehostet)
- `ui/journey/`: `JourneyUiState` (Sealed Interface aussen, reine Anzeige),
  `JourneyViewModel`, `JourneyScreen`/`JourneyContent`
- `ui/search/`: `StationSelection` (Ergebnis-Speicher), `SearchUiState`,
  `SearchViewModel`, `SearchScreen`/`SearchContent`
- `di/`: NetworkModule, DatabaseModule, RepositoryModule, LocationModule,
  ViewModelModule

Vorschläge im `SearchViewModel`: eigener `searchQuery`-Flow, in den nur
`onQueryChange` schreibt. Kette: `debounce` (300 ms, unter 2 Zeichen 0 ms) →
`trim` → `distinctUntilChanged` → `mapLatest`. Die 0 ms lassen die Liste
beim Leeren des Felds sofort verschwinden. `onSubmit()` gibt `Boolean`
zurück (leer → `false`, Screen bleibt offen). Ein ViewModel kennt nie ein
anderes – Konstanten wie `MIN_QUERY_LENGTH` hat jedes selbst. Die Suche
beginnt immer leer (eigener ViewModelStore pro Backstack-Eintrag); der
`FocusRequester` hängt am Textfeld, an einem nicht fokussierbaren Element
würde `requestFocus()` werfen.

Favoriten werden über die **id** gespeichert, nicht über den eingetippten
Namen. `DepartureResult.Success.station` liefert die von der API aufgelöste
Haltestelle (id + kanonischer Name). Reihenfolge = Zeitpunkt des Hinzufügens;
`insert` mit `IGNORE`, damit erneutes Hinzufügen die Position nicht ändert.

Offline-Cache: `DepartureRepositoryImpl` speichert jede erfolgreich geladene
Tafel. Bei `Network`/`Unknown` antwortet der Cache, **nicht** bei `NotFound`
(dann hat die API geantwortet). Abfahrten, deren `actualDeparture` vorbei ist,
werden herausgefiltert. `DepartureResult.Success.cachedAt` ist `null` für
Live-Daten, sonst der Abrufzeitpunkt. Suche im Cache über id oder Name
(`COLLATE NOCASE`) – „zurich“ findet offline nichts, das löst nur die API auf.
Tafeln älter als 1 Tag werden beim Schreiben weggeräumt.

Pull-to-Refresh: `isRefreshing` im UiState, getrennt von `Content.Loading` –
die alte Tafel bleibt stehen. `load(station, isRefresh)` setzt `isRefreshing`
im Ergebnis zurück, **ohne `finally`**: Ein `finally` im abgebrochenen Job
liefe nach dem Start des neuen und schaltete dessen Indikator aus. Auch die
leere Tafel ist eine `LazyColumn` (ein `item` mit `fillParentMaxSize`), sonst
kommt die Ziehgeste nicht an. In Compose-Tests über `onRoot()` wischen –
`swipeDown()` auf einer Textzeile bleibt unter der Schwelle von 80 dp.

Automatische Aktualisierung: `LifecycleStartEffect` im Screen ruft
`startAutoRefresh()`/`stopAutoRefresh()` – nur solange sichtbar. Schleife in
`autoRefreshJob`: auf laufenden `loadJob` warten (`join`), dann Restzeit bis
60 s nach `lastLoaded` (`ComparableTimeMark` aus injizierter `TimeSource`,
im Test `testScheduler.timeSource`), dann `load(…, LoadMode.Silent)`.
`lastLoaded` wird auch nach Fehlern gesetzt, sonst fragt die Schleife ohne
Pause an. `load()` hat `LoadMode { Initial, PullToRefresh, Silent }`.
ViewModel wird in Koin mit `viewModel { }` gebaut, nicht `viewModelOf`, damit
der Default von `timeSource` gilt. In Tests mit laufender Schleife nie
`advanceUntilIdle()` – es wird nie idle, der Test hängt.

Navigation 3: Back-Stack ist eine Liste von `@Serializable`-`NavKey`s
(`rememberNavBackStack(DeparturesKey)`), Navigieren = `add`, Zurück =
`removeLastOrNull()`. `entryDecorators` mit
`rememberSaveableStateHolderNavEntryDecorator()` und
`rememberViewModelStoreNavEntryDecorator()` (aus
`lifecycle-viewmodel-navigation3`) – ohne den zweiten lebt das
`JourneyViewModel` so lange wie die Activity und zeigt beim nächsten Öffnen
die alte Fahrt. Der Key kommt per `koinViewModel(parameters = {
parametersOf(key) })` ins ViewModel, im Modul `viewModel { params -> … }`.
`JourneyKey` trägt die Abfahrtszeit als `Long` (Epoch-Sekunden), weil
`Instant` nicht serialisierbar ist.

Fahrtdetail: Es gibt keinen Endpunkt für eine einzelne Fahrt. Das
Repository fragt `/v1/stationboard?id=…&datetime=yyyy-MM-dd HH:mm` zur
geplanten Abfahrtszeit und sucht die Fahrt über `Departure.id`; fehlt sie →
`NotFound` („Diese Fahrt ist nicht mehr verfügbar.“).

Fahrtdetail-UI: `StopMarker` zeichnet pro Zeile ein Linienstück mit
`drawBehind`; die Zeile hat `height(IntrinsicSize.Min)` und **kein
vertikales Padding** (das sitzt an der Zeit-Spalte), sonst hätte die Linie
zwischen den Halten Lücken. `itemsIndexed` liefert `isFirst`/`isLast`.
Linienfarben (`TrainLine`, `BusLine`, `TramLine`, `ShipLine` in
`ui/theme/Color.kt`) sind bewusst feste Werte, nicht `colorScheme` – Dynamic
Color soll einen Zug nicht umfärben. Schrift im `LineBadge` per
`luminance() > 0.4f` schwarz oder weiss (Bus-Gelb braucht schwarz).
`timeFormatter` und `platformLabelRes` in `DeparturesScreen.kt` sind
`internal`, weil der `JourneyScreen` sie mitbenutzt.

Suchscreen: Navigation 3 hat kein „Ergebnis zurückgeben“. `StationSelection`
(Koin-`single`, im `viewModelModule`) trägt den gewählten Namen von
`SearchViewModel` zu `DeparturesViewModel`. Ein `Channel(CONFLATED)` statt
`StateFlow`: Eine Wahl ist ein Ereignis – genau einmal zustellen, auch
zweimal „Bern“ hintereinander. `DeparturesViewModel` sammelt in
`observeStationSelection()` so lange es lebt, also auch unter dem Suchscreen.
In Koin `stationSelection = get()` **ausdrücklich übergeben**: Der Default
im Konstruktor (nur für Tests) wäre ein zweites Exemplar. Die Tafel zeigt
statt des Eingabefelds `StationSearchBar` (ein Knopf im Look eines
Suchfelds, rechts darin das Ortungs-Icon als eigener `IconButton` – zwei
Klickflächen nebeneinander, nicht verschachtelt). Im Suchscreen löscht ein
X (`trailingIcon`, nur bei nicht leerer Eingabe) das Feld über
`onQueryChange("")`.

API-Eigenheiten (geprüft, nicht vermutet):
- Unbekannte Haltestelle → HTTP 200 mit `station: null`, **kein 404**
- `/v1/locations` liefert auch Adressen (`id: null`) und ist nicht nach
  Distanz sortiert – beides filtert `NearbyStationMapper`
- In `/v1/locations` ist `x` die Breite und `y` die Länge, nicht umgekehrt
- Textsuche (`?query=…&type=station`): nach Relevanz sortiert, `distance`
  ist `null`, Adressen trotz `type=station` möglich. Leere Eingabe → HTTP 200
  mit leerer Liste. `zurich` findet „Zürich HB“, `Zuer` nichts.
- `/v1/stationboard` löst die Eingabe auf: `station=bern` →
  `{id: "8507000", name: "Bern"}`, `station=zurich` → „Zürich HB“.
- `category` im Stationboard: `B` Bus, `T` Tram, `BAT` Schiff, `FUN`
  Standseilbahn, `SL` Sesselbahn, Züge `S`/`IC`/`IR`/`RE`/`R`/`EC`/`ICE`.
  EC, ICE und einzelne IC haben keine Liniennummer: `number` enthält dann
  die Zugnummer und ist gleich `name` („000066“) – angezeigt wird nur die
  Kategorie. **Auch Busse und Trams haben `platform`** („A“, „F“, „K1“), Schiffe teils
  („3“). `transportModeOf()` bildet unbekannte Kategorien auf `Train` ab.
- Das Stationboard enthält pro Fahrt eine `passList`: erster Eintrag die
  Abfahrtshaltestelle (nur `departure`), letzter das Ziel (nur `arrival`).
  `platform` ist ausser beim ersten Halt meist `null`.
- `datetime` ist Schweizer Ortszeit, schliesst die angegebene Minute ein und
  liefert auch schon abgefahrene Fahrten.

Offen:
- Instrumentierte Tests seit Fahrtdetail-UI und Suchscreen nicht mehr
  gelaufen (kompilieren aber)
- Compose-UI-Tests für `JourneyContent` und `SearchContent`, analog zu
  `DeparturesContentTest`
- Auf dem Gerät prüfen: Fahrtdetail im Dark Mode, Suche (Vorschlag wählen,
  Lupe, Zurück), Zurück-Geste
- Release-Build mit R8: Backstack nach Prozess-Tod („Aktivitäten nicht
  speichern“) wiederhergestellt?
- Übersetzungen von Gleis/Kante/Steg (fr/it/en) gegenlesen lassen

## Sprachen
Deutsch (`values/`, Schweizer Orthografie ohne ß), Französisch (`values-fr/`),
Italienisch (`values-it/`), Englisch (`values-en/`). Regeln:

- **Keine Literale in Composables**, alles über `stringResource(R.string.…)`.
  `when` über Sealed Types liefert die `@StringRes`-ID, nicht den fertigen
  Text – so bleibt die Prüfung auf Vollständigkeit erhalten.
- Eigennamen (`app_name`) mit `translatable="false"` markieren, sonst meldet
  Lint `MissingTranslation`.
- Im Französischen steht vor `?` und `!` ein geschütztes Leerzeichen,
  geschrieben als ` `. Apostroph als `’`, nicht `'` – das gerade
  Zeichen müsste in XML escaped werden.
- Haltestellennamen bleiben unübersetzt: Sie gehen so an die API zurück.
  `DEFAULT_STATION` ist deshalb „Bern“, nicht „Berne“.
- Uhrzeit bewusst fest auf `HH:mm` statt `ofLocalizedTime` – Schweizer
  Fahrpläne sind in allen drei Sprachregionen 24-Stunden-Zeiten.
- `androidResources { generateLocaleConfig = true }` plus
  `res/resources.properties` (`unqualifiedResLocale=de-CH`) erzeugen
  `locales_config.xml` und das `android:localeConfig` im Manifest. Damit
  erscheint die App ab Android 13 in der systemweiten Sprachwahl. Die
  Option ist in AGP 9 noch `@Incubating`.

## Launcher-Icon
Quelle ist `art/OEV-App-Logo.svg`. Daraus abgeleitet:
`drawable/ic_launcher_foreground.xml` und `ic_launcher_monochrome.xml`
(Vektoren, kein PNG), Hintergrund als `@color/ic_launcher_background`
(`#050A24`, Wert stammt aus dem SVG). Fenster und Räder sind `evenOdd`-Löcher,
nicht übermalte Flächen – nur so funktioniert die Monochrome-Ebene.
Das Motiv liegt auf 72 dp der 108-dp-Fläche; Launcher-Masken schneiden
alles ausserhalb von 72 dp weg.

## Stack (Ziel)
Kotlin (kein Java), Compose Material 3, Navigation 3 (statt Navigation Compose), Koin,
Retrofit + kotlinx.serialization, Room, Coroutines/Flow,
Tests: JUnit, Turbine, MockK

## Architektur
- MVVM mit unidirektionalem Datenfluss, ein `app`-Modul
- Packages unter `com.eva.departure`: data (remote, repo, location), domain, ui, di
- Repository als Interface in `domain`, Impl in `data`, in Tests gefaket.
  Gilt auch für Plattformzugriffe wie `LocationProvider`.
- **ViewModel: `StateFlow<UiState>`, wobei `UiState` eine `data class` ist
  mit einem verschachtelten `sealed interface Content`
  (Loading/Success/Error).** Wäre der Sealed Type aussen, müsste jede
  Variante die Eingabefelder (`query`, `station`) mitschleppen – sie sollen
  sichtbar bleiben, während darunter geladen wird oder ein Fehler steht.
  Reine Anzeige-Screens ohne Eingaben dürfen weiter ein Sealed Interface
  als äusseren Typ haben.
- Zustand gehört ins ViewModel, nicht in `remember`/`rememberSaveable`.
  Ausnahme: alles, was an die Activity gebunden ist – etwa der
  Berechtigungs-Launcher (`rememberLauncherForActivityResult`). Ein
  ViewModel darf keine Activity kennen.
- Feldänderungen mit `_uiState.update { it.copy(…) }`, nie `.value =`
  mit neu gebautem Zustand.

## Build-Setup
AGP 9.5.3, Gradle 9.6, Kotlin 2.5.0, JVM-Toolchain 25 (Java-11-Bytecode),
compileSdk/targetSdk 37, minSdk 28. Konfigurationsspezifisches, das von
älteren Android-Projekten abweicht:

- **Alle Dependencies über den Version Catalog** `gradle/libs.versions.toml`,
  nie hartkodierte Versionen in `app/build.gradle.kts`.
- **Kein `kotlin-android`-Plugin**: AGP 9 bringt Kotlin-Support mit, applied
  wird nur `alias(libs.plugins.kotlin.compose)`.
- **compileSdk als Block**: `compileSdk { version = release(37) }`.
- **R8 über den `optimization`-Block** im Release-Build-Type, nicht über
  `isMinifyEnabled`/`proguardFiles`.
- **Keep-Rules liegen in `app/src/main/keepRules/*.keep`**, nicht in
  `proguard-rules.pro`; AGP führt alle Dateien dort zusammen.
- Configuration Cache und Build Cache sind in `gradle.properties` aktiviert.
- **Kotlin nicht unter 2.4 absenken**: kotlinx-serialization ab 1.13 bringt
  kotlin-stdlib 2.4.x mit, dessen Metadaten ein älterer Compiler nicht lesen
  kann (dann scheitern schon `apply` und `::class.java`).
- `buildConfig = true` ist aktiv, `BuildConfig.DEBUG` steuert das OkHttp-Logging.
- **Room 3** (`androidx.room3`, nicht `androidx.room`) über KSP. Imports
  aus `androidx.room3.*`; DAO-Funktionen müssen `suspend` sein oder `Flow`
  liefern; der Builder braucht `.setDriver(AndroidSQLiteDriver())`.
  Das Schema landet in `app/schemas/` und gehört ins Repo. Bei jeder
  Schemaänderung `version` erhöhen und eine Migration schreiben
  (1→2 und 2→3 sind `AutoMigration`s: neue Tabellen bzw. eine neue Spalte
  mit `defaultValue`). Enums speichert Room als Text.
- **`kotlinx-coroutines-android` explizit deklariert**: Sonst kommt über
  Transitive nur 1.9.0, und `coroutines-test` 1.11 wirft in instrumentierten
  Tests `NoSuchMethodError: runBlockingK`. Beide teilen sich `coroutines`
  im Catalog.
- **Espresso mindestens 3.6**: 3.5.1 aus der Projektvorlage greift per
  Reflection auf `InputManager.getInstance` zu, das es ab API 35 nicht mehr
  gibt – dann scheitern alle Compose-UI-Tests in `onIdle`.
- Instrumentierte Tests mit
  `-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true` laufen
  lassen, sonst deinstalliert Gradle die App samt Favoriten.

## Regeln
- `collectAsStateWithLifecycle`, nie `collectAsState`
- Stabile Keys in LazyColumn, `remember`/`derivedStateOf` bewusst einsetzen
- Keine Exceptions bis in die UI, Fehler als Result/sealed class.
  In Repositories `CancellationException` **vor** `catch (e: Exception)`
  abfangen und weiterwerfen – sonst wird ein abgebrochener Screen als
  Fehler gemeldet.
- Kein Business-Code in Composables
- Zu jedem Screen ein zustandsloses Composable, das alles als Parameter
  bekommt und Ereignisse als Lambda meldet – nur das ist previewbar.
  Previews rufen nie die ViewModel-Variante auf (`koinViewModel()` wirft dort).
- `when` über Sealed Types als Zuweisung schreiben (`x = when (…)`), nicht
  als Anweisung: nur dann prüft der Compiler auf Vollständigkeit.
- Idiomatisches Kotlin bevorzugen (sealed, data class, Scope-Functions mit Mass)

## API-Besonderheiten beachten
Das Verhalten von transport.opendata.ch gegen die echte API prüfen, nicht
annehmen, was eine REST-API üblicherweise täte. Konkret schon passiert:
404 wird nie geliefert, und `/v1/locations` mischt Adressen unter die
Haltestellen. Beide Eigenheiten sind in Tests mit echten Antworten
festgehalten.

## Arbeitsweise
- Ich schreibe ViewModels, Flow-Logik und Screens selbst (Lernziel Kotlin).
  Claude erstellt Gerüst, DTOs, Gradle-Setup und reviewt meinen Code.
- Bei neuen Konstrukten kurz erklären, warum.
- Kleine, committbare Schritte.

## Befehle
- Build: `./gradlew assembleDebug`
- Unit-Tests: `./gradlew test` (bzw. `./gradlew :app:testDebugUnitTest`)
- Einzelner Test: `./gradlew :app:testDebugUnitTest --tests "com.eva.departure.ExampleUnitTest"`
  (Methode: `--tests "com.eva.departure.ExampleUnitTest.addition_isCorrect"`)
- Instrumentierte Tests (Gerät/Emulator nötig): `./gradlew :app:connectedDebugAndroidTest`
- Lint: `./gradlew lint` – Report unter `app/build/reports/lint-results-debug.html`
