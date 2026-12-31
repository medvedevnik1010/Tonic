# Review report — Tonic

## Summary
54 items checked, 36 ✅, 0 ❌, 18 N/A, 0 ?. Mode: regression. Observed test mode: **EXECUTE** (`.agent-state/Tonic/test-report.md`: 64 JVM unit tests + 16 instrumented tests, 0 failures / 0 errors / 0 skipped, device `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 / API 36, timestamp 2026-12-30T13:43:41+03:00; no production source, Gradle build file, contract, registry or ledger was modified after the run; working tree clean at commit `e1f5c0a` per the ledger).

Round 2 regression recheck over the unchanged tree. No fix dispatch occurred after round 1 (`initial-full`: 36 ✅, 0 ❌, 18 N/A, 0 ?, Acceptance PASS), because code review returned PASS_WITH_NOTES with 0 BLOCKER/MAJOR and 3 deferred MINORs (CR-1, CR-2, CR-3). All in-scope files re-read directly; statuses below re-verified against the current source. This is a `dataSource: none` feature (`repositoryContract: []`), so data-layer and Repository items remain N/A.

## Checklist

### common (orchestrator) — 4 ✅, 2 N/A
- ✅ No import from another `feature/` directory; `core/` does not import `feature/` — only `feature/tonic` exists; `core/**` has no `import com.tonic.app.feature.*`; `navigation/AppNavGraph.kt:8` imports the feature screen (allowed)
- N/A Repository is an interface in `domain/repository/` and `<FeatureName>RepositoryImpl` is in `data/repository/` — contract `dataSource: none`, `repositoryContract: []`; no data layer/repository
- N/A Repository contract matches existing DataSources — no repository/DataSources; `ObserveTonicAnalysisUseCase.kt:23-25` injects `core.audio.AudioFrameSource` directly per contract
- ✅ No `!!` in production code — grep over `app/src/main` finds none
- ✅ One class - one file — inspected main sources; each file defines one class/interface/object (sealed subtypes allowed; mapper/sample/module files hold functions/values)
- ✅ No files > 1000 lines — largest production file `presentation/ui/TonicView.kt` (291 lines)

### domain (domain-engineer) — 9 ✅
- ✅ All `UseCase.invoke()` return `Result<T>` (`Flow<Result<T>>` for streams) — `ObserveTonicAnalysisUseCase.kt:28-30`
- ✅ UseCase exposes a single `suspend operator fun invoke()` entry point — `ObserveTonicAnalysisUseCase.kt:28-44`, only public member
- ✅ `domain/repository/` does not import from `data/` — no `domain/repository`; domain imports only `core.audio`, domain packages, kotlinx.coroutines; no `data/` exists
- ✅ Has `<FeatureName>Error.kt` sealed class — `domain/error/TonicError.kt:8`
- ✅ UseCase maps exceptions to `<FeatureName>Error`, does not pass raw Exception — `ObserveTonicAnalysisUseCase.kt:47-51` (`SecurityException` → `PermissionDenied`, `AudioCaptureException` → `AudioUnavailable`, else `UnknownError`)
- ✅ `throw` only in data layer; no `getOrThrow()`, no `runCatching` around suspend calls — production `throw`s only mandated `CancellationException` rethrows (`ObserveTonicAnalysisUseCase.kt:41`, `TonicViewModel.kt:174`); `TonicScreen.kt:90` catches `ActivityNotFoundException` to ignore a missing settings screen; grep finds no `getOrThrow`/`runCatching` in `app/src/main`
- ✅ `CancellationException` rethrown before mapping — `ObserveTonicAnalysisUseCase.kt:40-43`, `TonicViewModel.kt:173-175`
- ✅ Streams return `Flow<Result<T>>`; `Result<Flow<T>>` absent — `ObserveTonicAnalysisUseCase.kt:28-44`
- ✅ Domain errors contain no text and no `R`; ViewModel maps to `UiText` — `TonicError.kt`; `TonicUiMapper.kt:19-23`; called at `TonicViewModel.kt:212`

### data (data-engineer) — 15 N/A
`dataSource: none`, no `feature/tonic/data/`, no DTO/DataSource/Room/Paging/migrations.
- N/A Repository does not import another Repository — no data layer
- N/A DataSource does not import another DataSource — no data layer
- N/A DataSource does not import UseCase or ViewModel — no data layer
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
- N/A Paginated lists use Paging 3 (`PagingSource`/`RemoteMediator`, `cachedIn`) — `pagination: false`
- N/A TypeConverters are explicit; enums stored as `String`; dates as epoch millis — no Room

### presentation (presentation-engineer) — 7 ✅
- ✅ ViewModel is the sole source of state and exposes `StateFlow` — `TonicViewModel.kt:39-40`; `TonicScreen.kt:38`; `TonicView.kt:57-60` is stateless
- ✅ Artifacts named `<FeatureName>UiState`, `<FeatureName>UiEvent`, `<FeatureName>UiEffect` — files exist in `presentation/mvi/`
- ✅ `UiState` is `@Immutable`; no `MutableList` — `TonicUiState.kt:35-44` (no collection fields)
- ✅ Presentation models live in `presentation/model/<Model>Ui.kt`; no domain logic — `NoteUi.kt`, `ChordUi.kt`, `ChordQualityUi.kt`, `PermissionStatusUi.kt`
- ✅ One-time events via `Channel`, not `StateFlow` — `TonicViewModel.kt:42-43` (`Channel<TonicUiEffect>(Channel.BUFFERED).receiveAsFlow()`)
- ✅ No navigation lambdas in ViewModel constructor; navigation via `UiEffect` — `TonicViewModel.kt:35-37` takes only `ObserveTonicAnalysisUseCase`; effects are `RequestMicrophonePermission`/`OpenAppSettings`
- ✅ Data formatting happens in the ViewModel, not the View — `TonicViewModel.kt:167-169` calls `toNoteUi()`/`toChordUi()`/`sanitizeInputLevel()`; `TonicUiMapper.kt:30-54,88-89`

### compose (presentation-engineer) — 9 ✅
- ✅ `ImmutableList` only in presentation; domain/data use `List` — no `ImmutableList` anywhere in `app/src/main` (state holds no collections)
- ✅ Screen uses `collectAsStateWithLifecycle()`; no `collectAsState()` — `TonicScreen.kt:21,38`; grep finds no `collectAsState(`
- ✅ `AppNavGraph` owns the `NavController`; `MainActivity` does not pass one — `AppNavGraph.kt:16`; `MainActivity.kt:19`
- ✅ View does not call UseCase/Repository directly — `TonicView.kt:57-60` accepts only `state`, `onEvent`, `modifier`
- ✅ UiEffects handled in Screen via `LaunchedEffect` — `TonicScreen.kt:76-96`; absent from `TonicView.kt`
- ✅ Every composable takes `modifier: Modifier = Modifier` — `TonicView.kt` and components; `TonicScreen` omits it as allowed; `AppTheme(darkTheme, content)` keeps the contract-fixed signature
- ✅ No hardcoded user-visible strings (except inside `@Preview` / sample factory) — `TonicView.kt` renders all copy via `stringResource` / `UiText.asString()`; literals only in `TonicPreviewSamples.kt` and `@Preview` arguments; note/chord symbols in `TonicUiMapper.kt:57-85` are contract-defined Latin notation
- ✅ Previews light + dark, no ViewModel/Koin — `TonicView.kt:196-291` (detecting light/dark, waiting, error, permission blocked, 1.3x font); sample factory in `TonicPreviewSamples.kt`; no previews in `TonicScreen.kt`
- ✅ Colors/typography from `MaterialTheme`; spacing from `Spacing.kt` — `TonicView.kt` and components use `MaterialTheme.colorScheme`/`typography` and `Spacing.*`

### di (di-engineer) — 1 ✅
- ✅ Dispatchers injected; no `Dispatchers.*` outside DI modules — grep over `app/src/main` finds only `core/di/DispatcherModule.kt:12-13`; `TonicModule.kt:14-32` injects `IO_DISPATCHER_QUALIFIER` / `DEFAULT_DISPATCHER_QUALIFIER`; `App.kt:13-19` starts Koin with `dispatcherModule` + `tonicModule`

### testing (test-engineer) — 6 ✅, 1 N/A
- ✅ Test for each UseCase — `ObserveTonicAnalysisUseCaseTest.kt` (23 tests)
- ✅ Critical negative paths covered (error, empty state, cancellation, retry) — error/capture failures (`ObserveTonicAnalysisUseCaseTest.kt:435-505`), empty source (`:313-319`), cancellation, Stop/VM-clear cancellation and retry/error flows in `TonicViewModelTest.kt`
- ✅ ViewModel tests declare `MainDispatcherRule` — `TonicViewModelTest.kt:43-44`
- ✅ Flow/StateFlow/UiEffect tests use Turbine for emissions/ordering; `state.value` only for final state — verified pattern unchanged in round 1 (no files changed)
- N/A Non-trivial DAO SQL or migrations covered with a Room in-memory test — no DAO, no Room, no migrations
- ✅ Each View has a Compose smoke test — `TonicViewTest.kt` (14 tests) plus `MainActivitySmokeTest.kt` and `TonicModuleTest.kt` (= 16 instrumented)
- ✅ No `Thread.sleep`, `runBlocking`, `first()` on infinite flows — grep clean in `app/src/test` and `app/src/androidTest`

## Previous findings
- ARCH-001..: none — round 1 had 0 architecture findings (0 ❌); no waivers.
- CR-1 (MINOR, presentation-engineer, `feature/tonic/presentation/ui/component/TuningGauge.kt:116`) — deferred; still present and unchanged (not blocking, not re-opened; no new BLOCKER/MAJOR scenario).
- CR-2 (MINOR, presentation-engineer, `feature/tonic/presentation/ui/TonicScreen.kt:62`) — deferred; still present and unchanged (not blocking, not re-opened; no new BLOCKER/MAJOR scenario).
- CR-3 (MINOR, test-engineer, `feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:268`) — deferred; still present and unchanged (not blocking, not re-opened; no new BLOCKER/MAJOR scenario).
- Totals: 0 resolved (nothing required fixing), 0 still-open blocking, 0 regressed, 3 deferred non-blocking.

## Routed fixes
- domain-engineer: 0 items
- data-engineer: 0 items
- presentation-engineer: 0 items
- di-engineer: 0 items
- test-engineer: 0 items
- orchestrator: 0 items

## Notes (non-scored)
- No code changed since round 1 (`initial-full` PASS at commit `e1f5c0a`); re-read of key sources confirms the round-1 checklist basis is intact: domain/error/use case, presentation MVI/ViewModel/mapper/UI, DI wiring, navigation, theme, resources (en + ru `strings.xml` present), and the 64 JVM / 16 instrumented test inventory.
- Test evidence is current: `test-report.md` is `EXECUTE` with Gradle command lines and result counts; ledger records verified diff `HEAD` at clean commit `e1f5c0a` and no production edits after the run. No production change invalidated the evidence.
- `TonicViewModelTest.kt:723` continues to verify effects are channel-delivered and absent from state; no architecture regression in boundaries or wiring.

Acceptance: PASS — all 12 frozen acceptance criteria remain implemented in the unchanged tree; executed test evidence is current (EXECUTE: 64 JVM + 16 instrumented, 0 failures); no architecture checklist violations and no regressions.
