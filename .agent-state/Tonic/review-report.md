# Review report — Tonic

## Summary
54 items checked, 36 ✅, 0 ❌, 18 N/A, 0 ?. Mode: initial-full. Observed test mode: **EXECUTE** (test-report.md records 64 JVM + 16 instrumented tests, 0 failures, device `emulator-5554` AVD Medium_Phone_API_36.0, API 36; timestamps match Gradle outputs — unit suites at 2026-12-30T10:43:05–06Z, instrumented suite at 2026-12-30T10:43:40Z, report timestamp 2026-12-30T13:43:41+03:00; no evidence of production edits after the run).

This is a `dataSource: none` feature (`repositoryContract: []`), so the data-layer items and Repository items are N/A per the contract. All findings below are from reading the generated source, resources, build files, tests and artifacts directly.

## Checklist

### common (orchestrator)
- ✅ No import from another `feature/` directory; `core/` does not import `feature/` — only `core/` → no `feature.` imports (`app/src/main/java/com/tonic/app/core/**`), single feature `feature/tonic`, `navigation/AppNavGraph.kt:8` imports the feature screen as intended
- N/A Repository is an interface in `domain/repository/` and `<FeatureName>RepositoryImpl` is in `data/repository/` — contract `dataSource: none`, `repositoryContract: []`; no data layer/repository expected
- N/A Repository contract matches the existing DataSources: no `refresh()` without Remote, no `observe()` without Local — no repository/DataSources; `ObserveTonicAnalysisUseCase` injects `core.audio.AudioFrameSource` directly per contract
- ✅ No `!!` in production code — no matches in `app/src/main`
- ✅ One class - one file — all main source files define a single class/interface/object (sealed subtypes allowed in their sealed file; mapper/sample/module files contain only functions/values)
- ✅ No files > 1000 lines — largest production file is `feature/tonic/presentation/ui/TonicView.kt` (289 lines)

### domain (domain-engineer)
- ✅ All `UseCase.invoke()` return `Result<T>` (`Flow<Result<T>>` for streams) — `ObserveTonicAnalysisUseCase.kt:28-30` returns `Flow<Result<TonicAnalysis>>`
- ✅ UseCase exposes a single `suspend operator fun invoke()` entry point — `ObserveTonicAnalysisUseCase.kt:23-45`; only `invoke` is public
- ✅ `domain/repository/` does not import anything from `data/` — no `domain/repository` exists; domain sources import only `core.audio`, domain packages and kotlinx.coroutines; no `data/` package exists
- ✅ Has `<FeatureName>Error.kt` sealed class — `domain/error/TonicError.kt:8` `sealed class TonicError : Exception()`
- ✅ UseCase maps exceptions to `<FeatureName>Error`, does not pass raw Exception — `ObserveTonicAnalysisUseCase.kt:47-51` (`SecurityException` → `PermissionDenied`, `AudioCaptureException` → `AudioUnavailable`, else `UnknownError(throwable)`)
- ✅ `throw` only in the data layer; no `getOrThrow()`, no `runCatching` around suspend calls — production `throw`s are only the mandated `CancellationException` rethrows (`ObserveTonicAnalysisUseCase.kt:41`, `TonicViewModel.kt:174`) and scaffold capture errors in `core/audio/AndroidAudioFrameSource.kt`; no `getOrThrow`/`runCatching` in `app/src/main`
- ✅ `CancellationException` is rethrown before mapping other errors — `ObserveTonicAnalysisUseCase.kt:40-43`, `TonicViewModel.kt:173-175`; never converted to `TonicError`
- ✅ Streams return `Flow<Result<T>>`; `Result<Flow<T>>` is absent — `ObserveTonicAnalysisUseCase.kt:28-44`
- ✅ Domain errors contain no text and no `R`; ViewModel maps them to `UiText` — `TonicError.kt` has no text/`R`; `TonicUiMapper.kt:19-23`; called at `TonicViewModel.kt:212`

### data (data-engineer) — all N/A: `dataSource: none`, no `feature/tonic/data/`, no DTO/DataSource/Room/Paging
- N/A Repository does not import another Repository — no data layer in contract
- N/A DataSource does not import another DataSource — no data layer in contract
- N/A DataSource does not import UseCase or ViewModel — no data layer in contract
- N/A DTOs are marked `@Serializable` — no DTOs
- N/A DTO → Domain mapping occurs in the Repository via the Mapper, not in the DataSource — no DTOs/Repository
- N/A DTOs do not extend beyond `data/` — no DTOs
- N/A Every `@ForeignKey` child column has an `@Index` — no Room
- N/A `onConflict` is specified explicitly on every insert — no Room
- N/A Multi-step writes use `@Transaction` or `withTransaction` — no Room
- N/A `exportSchema = true`; schemas are committed — no Room
- N/A Migrations are manual `Migration(from, to)` in separate files, added to `addMigrations` — no Room
- N/A No `@AutoMigration`, no `fallbackToDestructiveMigration()` in release — no Room
- N/A Every migration has a `MigrationTestHelper` test — no migrations
- N/A Paginated lists use Paging 3 (`PagingSource`/`RemoteMediator`, `cachedIn`) — `pagination: false`, no paging
- N/A TypeConverters are explicit; enums stored as `String`; dates as epoch millis — no Room

### presentation (presentation-engineer)
- ✅ ViewModel is the sole source of state and exposes `StateFlow` — `TonicViewModel.kt:39-40`, `TonicScreen.kt:38`; `TonicView` is stateless
- ✅ Artifacts are named `<FeatureName>UiState`, `<FeatureName>UiEvent`, `<FeatureName>UiEffect` — `TonicUiState.kt`, `TonicUiEvent.kt`, `TonicUiEffect.kt`
- ✅ `UiState` is `@Immutable`; no `MutableList` — `TonicUiState.kt:35-44` (`@Immutable`, no collection fields; `UiText.Resource.args` is the rule-template read-only `List`)
- ✅ Presentation models live in `presentation/model/<Model>Ui.kt`; no domain logic there — `PermissionStatusUi.kt`, `ChordQualityUi.kt`, `NoteUi.kt`, `ChordUi.kt`
- ✅ One-time events are handled via `Channel`, not `StateFlow` — `TonicViewModel.kt:42-43` (`Channel<TonicUiEffect>(Channel.BUFFERED).receiveAsFlow()`)
- ✅ No navigation lambdas in the ViewModel constructor; navigation goes through `UiEffect` — `TonicViewModel.kt:35-37` takes only `ObserveTonicAnalysisUseCase`; effects are `RequestMicrophonePermission`/`OpenAppSettings` (single-destination app)
- ✅ Data formatting happens in the ViewModel, not in the View — `TonicViewModel.kt:167-169` calls `toNoteUi()`/`toChordUi()`/`sanitizeInputLevel()`; View renders `frequencyText`, `centsText`, `symbol`, `confidencePercent`, `inputLevelPercent` (`NoteHeroPanel.kt`, `ChordCard.kt`, `InputLevelMeter.kt`)

### compose (presentation-engineer)
- ✅ `ImmutableList` appears only in presentation; domain and data use `List` — no `ImmutableList` in domain (models hold no collections; none in data)
- ✅ Screen uses `collectAsStateWithLifecycle()`; no `collectAsState()` — `TonicScreen.kt:38`; grep finds no `collectAsState(`
- ✅ `AppNavGraph` owns the `NavController`; `MainActivity` does not pass one — `AppNavGraph.kt:16`; `MainActivity.kt:19`
- ✅ View does not call UseCase/Repository directly — `TonicView.kt:56-60` takes `state` and `onEvent` only
- ✅ UiEffects are handled in Screen via `LaunchedEffect`, not in View — `TonicScreen.kt:76-96`
- ✅ Every composable takes `modifier: Modifier = Modifier` — all View/components and private composables; `TonicScreen` omits it as the rules allow; `AppTheme` keeps the contract-fixed `AppTheme(darkTheme, content)` signature
- ✅ No hardcoded user-visible strings (except inside `@Preview`); text goes through `stringResource`/`UiText` — all copy via `stringResource` or `UiText`; literals only in `TonicPreviewSamples.kt` and `@Preview` arguments; note/chord symbols in `TonicUiMapper.kt:57-85` are contract-defined Latin notation, not localized copy
- ✅ Previews are light + dark, contain no ViewModel/Koin — `TonicView.kt:194-289` (detecting light/dark, waiting, error, permission-blocked, 1.3x font); sample factory `TonicPreviewSamples.kt`; previews absent from `TonicScreen.kt`
- ✅ Colors/typography come from `MaterialTheme`; spacing from `Spacing.kt` — all components use `MaterialTheme.colorScheme`/`typography` and `Spacing.*` (`NoteHeroPanel.kt`, `TuningGauge.kt`, `InputLevelMeter.kt`, `ChordCard.kt`, `ReferenceStepperCard.kt`, `TonicNoticeCard.kt`, `TonicStatusChip.kt`, `TonicView.kt`)

### di (di-engineer)
- ✅ Dispatchers are injected; no `Dispatchers.*` outside DI modules — only `core/di/DispatcherModule.kt:12-13`; `TonicModule.kt:14-32` injects `IO_DISPATCHER_QUALIFIER` / `DEFAULT_DISPATCHER_QUALIFIER`; `App.kt:13-19` registers `dispatcherModule` + `tonicModule`

### testing (test-engineer)
- ✅ Test for each UseCase — `ObserveTonicAnalysisUseCaseTest.kt` (23 tests)
- ✅ Critical negative paths are covered: error, empty state, cancellation, retry — error/capture failures (`ObserveTonicAnalysisUseCaseTest.kt:435-484`), empty source (`:313-319`), cancellation (`:486-505`), Stop/VM-clear cancellation (`TonicViewModelTest.kt:385-420`, `:701-720`), retry/error flows (`:543-699`)
- ✅ ViewModel tests declare `MainDispatcherRule` — `TonicViewModelTest.kt:43-44`
- ✅ Flow/StateFlow/UiEffect tests use Turbine when emissions or ordering are checked; `state.value` only for a final state — effects and UseCase stream via `test {}`/`awaitItem()`/`expectNoEvents()`/`awaitComplete()`; async `state.value` assertions follow `advanceUntilIdle()`, remaining `state.value` reads are final synchronous state updates
- N/A Non-trivial DAO SQL or migrations are covered with a Room in-memory test — no DAO, no Room, no migrations
- ✅ Each View has a Compose smoke test — `TonicViewTest.kt` (14 tests) covering idle/waiting/detecting/error/permission/stepper/dark/1.3x font; plus `MainActivitySmokeTest.kt` and `TonicModuleTest.kt`
- ✅ No `Thread.sleep`, `runBlocking`, `first()` on infinite flows — grep clean in `app/src/test` and `app/src/androidTest`

## Previous findings
- None — ledger has no findings, waivers or accepted/deferred decisions (round 1, initial-full). Waivers table empty.

## Routed fixes
- domain-engineer: 0 items
- data-engineer: 0 items
- presentation-engineer: 0 items
- di-engineer: 0 items
- test-engineer: 0 items
- orchestrator: 0 items

## Notes (non-scored)
- Build-config deviation: `app/build.gradle.kts:9-10` uses `compileSdk = 37` with `compileSdkMinor = 2` (`targetSdk = 36`, `minSdk = 26`) while `contract.md`/`project-facts.md` record `compileSdk = 36`. No checklist item covers `compileSdk`; dependency versions remain catalog aliases only (`app/build.gradle.kts:42-71`), so no rule is violated. `project-facts.md`/contract `projectFacts` text is stale on this point.
- `core/audio/AndroidAudioFrameSource.kt:13` has the added `import kotlinx.coroutines.isActive`; required to compile; no checklist impact.
- Unexpected failures map to `TonicError.UnknownError` → `R.string.tonic_error_unknown` ("Something went wrong while listening. Please try again.") while `AudioCaptureException` maps to `TonicError.AudioUnavailable` → `R.string.tonic_error_audio_unavailable`; both are friendly, stop listening and support Retry, consistent with `signatures.md` and criterion 11's typed-error contract.
- Capture lifetime is tied to the ViewModel (`viewModelScope`); in this single-destination app, leaving the screen (back-stack/activity destruction) clears the ViewModel and cancels collection (`ObserveTonicAnalysisUseCase` → `AndroidAudioFrameSource` finally releases `AudioRecord`).

Acceptance: PASS — all 12 frozen acceptance criteria are implemented in production code and supported by the executed test evidence (EXECUTE: 64 JVM + 16 instrumented, 0 failures); no architecture checklist violations found.
