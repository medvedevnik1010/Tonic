# Review report — Tonic (custom task: predictive swipe-back animation direction — regression)

## Summary
54 checklist items checked: **35 ✅ / 0 ❌ / 19 N/A / 0 ?**. Mode: **regression**. Test mode: **EXECUTE** (fresh report `.agent-state/Tonic/test-report.md`: **78 JVM + 24 instrumented, 0 failures, 0 errors, 0 skipped**, `emulator-5554` AVD `Medium_Phone_API_36.0` API 36, timestamp `2027-01-02T13:29:02+03:00`). No open `BLOCKER`/`MAJOR` findings; **0 new `ARCH-###` findings**. Verified delta: `AppNavGraph.kt` predictive pop now always uses `SlideDirection.End` with `tween(300)` and the edge/RTL helper, `NavigationEvent`, `LocalLayoutDirection` and `layoutDirection` are removed; docs updated (`README.md:29`, `README.md:132`, `class-registry.presentation.md` `AppNavGraph` row). **CR-13 is closed/superseded by the explicit user product decision** (always left-to-right pop, Tonic below Settings in stack); **CR-7, CR-10 remain deferred**; **ARCH-001, CR-1, CR-2, CR-3, CR-4, CR-5, CR-6, CR-8, CR-9, CR-11, CR-12 remain resolved/fixed with no regression**. Counts, line counts and production tree match the fresh test report.

## Checklist

### Common (4 ✅ / 2 N/A)
- ✅ No import from another `feature/` directory; `core/` does not import `feature/` — single feature; grep for `import com.tonic.app.feature.` under `core/` finds none; `App.kt:4-5` is root wiring only.
- N/A Repository interface in `domain/repository/` and impl in `data/repository/` — `dataSource: none`, no repository.
- N/A Repository contract matches DataSources — `repositoryContract: []`.
- ✅ No `!!` in production code — grep over `app/src/main` finds none; no `TODO(`/`FIXME`/`NotImplementedError`/stubs.
- ✅ One class - one file — no production file declares more than one top-level class/enum/interface; changed `AppNavGraph.kt` adds no class (only `private const val` and the existing composable).
- ✅ No files > 1000 lines — production: `TonicViewModel.kt` 267, `TonicView.kt` 243, `TuningGauge.kt` 201, `SettingsView.kt` 146, `AppNavGraph.kt` 127 (reduced from 154 by removing the helper), `ObserveTonicAnalysisUseCase.kt` 51; largest test: `TonicViewModelTest.kt` 582.

### Domain (8 ✅ / 1 N/A)
- ✅ All `UseCase.invoke()` return `Result<T>` / `Flow<Result<T>>` — `ObserveTonicAnalysisUseCase.kt:28-30` returns `Flow<Result<TonicAnalysis>>`.
- ✅ UseCase exposes a single `suspend operator fun invoke()` entry point — `ObserveTonicAnalysisUseCase.kt:28` sole public member.
- N/A `domain/repository/` does not import `data/` — no `domain/repository/`, no data layer.
- ✅ `<FeatureName>Error.kt` sealed class — `TonicError.kt:8-18`.
- ✅ UseCase maps exceptions to `TonicError`, no raw exception — `ObserveTonicAnalysisUseCase.kt:40-51` (`SecurityException` → `PermissionDenied`, `AudioCaptureException` → `AudioUnavailable`, else `UnknownError`).
- ✅ `throw` only where permitted — production throws are only `CancellationException` rethrows (`ObserveTonicAnalysisUseCase.kt:41`, `TonicViewModel.kt:225`) and scaffold `core/audio/AndroidAudioFrameSource.kt`; no `getOrThrow()`, no `runCatching` around suspend calls in `app/src/main`.
- ✅ `CancellationException` rethrown before mapping in suspend/Flow `catch` — `ObserveTonicAnalysisUseCase.kt:41`, `TonicViewModel.kt:225`.
- ✅ Streams return `Flow<Result<T>>`; `Result<Flow<T>>` absent — `ObserveTonicAnalysisUseCase.kt:28-44`.
- ✅ Domain errors contain no text and no `R`; ViewModel maps via `toUiText()` — `TonicError.kt` has no strings/resources; mapping in `TonicUiMapper.kt:19-23`, called from `TonicViewModel.kt` failure handler.

### Data (15 N/A)
- N/A all 15 data items — no data layer (`dataSource: none`, `pagination: false`), no DTOs/Room/Paging.

### Presentation (7 ✅)
- ✅ ViewModel is sole source of state, exposes `StateFlow` — `TonicViewModel.kt:38-39`; `TonicScreen.kt:40` / `SettingsScreen.kt:23` collect it; Views are stateless.
- ✅ Artifacts named `<FeatureName>UiState/UiEvent/UiEffect` — `TonicUiState.kt`, `TonicUiEvent.kt`, `TonicUiEffect.kt`.
- ✅ `UiState` `@Immutable`; collections immutable — `TonicUiState.kt:35-44` holds primitives/nullable immutable models only, no mutable collections.
- ✅ Presentation models in `presentation/model/<Model>Ui.kt`; no domain logic — `NoteUi.kt`, `ChordUi.kt`, `PermissionStatusUi.kt`, `ChordQualityUi.kt` are plain data/enums.
- ✅ One-time events via `Channel`, not `StateFlow` — `TonicViewModel.kt:41-42` (`Channel<TonicUiEffect>(Channel.BUFFERED).receiveAsFlow()`).
- ✅ No navigation lambdas in ViewModel constructor; navigation via `UiEffect` — `TonicViewModel.kt:35-37` takes only `ObserveTonicAnalysisUseCase`; `OpenSettingsScreen` effect handled in `TonicScreen.kt:99` and `AppNavGraph.kt:103-112`; no `NavController` passed to ViewModel.
- ✅ Formatting in ViewModel/mapper, not View — `TonicUiMapper.kt` formats frequency/cents/confidence; `TonicUiState.kt` computes `inputLevelPercent`; Views render pre-formatted values.

### Compose (9 ✅)
- ✅ `ImmutableList` only in presentation; domain uses `List` — immutable collections unused in state; domain helpers use `List`.
- ✅ Screen uses `collectAsStateWithLifecycle()`; no `collectAsState()` — `TonicScreen.kt:40`, `SettingsScreen.kt:23`; grep confirms no `collectAsState(` in production.
- ✅ `AppNavGraph` owns `NavController`; `MainActivity` does not pass one — `AppNavGraph.kt:32` `rememberNavController()`; `MainActivity.kt:17-20` passes only `modifier`.
- ✅ View does not call UseCase/Repository directly — `TonicView`/`SettingsView` accept only state/callbacks.
- ✅ UiEffects handled in Screen via `LaunchedEffect`, not View — `TonicScreen.kt:80-102`.
- ✅ Every composable takes `modifier: Modifier = Modifier` — all feature Views/components/private composables (`TonicView`, `SettingsView`, `SettingsScreen`, `TuningGauge`, `GaugeLabel`, `NoteHeroPanel`, `HeroStatusChip`, `NoteReadout`, `NotePlaceholder`, `ChordCard`, `ChordContent`, `ReferenceStepperCard`, `TonicNoticeCard`, `TonicLogo`, `TonicStatusChip`, `InputLevelMeter`, `TonicHeader`, `SettingsHeader`); `TonicScreen` is the thin Screen adapter (permitted exemption).
- ✅ No hardcoded user-visible strings except previews — production text via `stringResource`/`UiText.asString()`; literals only in `TonicPreviewSamples.kt`, `@Preview` bodies, pitch/chord notation in `TonicUiMapper.kt`, and `Uri.fromParts("package", …)` (`TonicScreen.kt:90`); `AppNavGraph.kt` has no string literals; en/ru `strings.xml` both 46 keys, identical key sets.
- ✅ Previews light + dark, no ViewModel/Koin — `TonicView.kt:148-243` (light/dark detecting, waiting, error, permission blocked, 1.3x font) and `SettingsView.kt:108-146`; sample factories + `AppTheme`.
- ✅ Colors/typography from `MaterialTheme`; spacing from `Spacing.kt` — all components use `MaterialTheme`/`Spacing`; fixed geometry offsets in Canvas and fixed component dimensions only.

### DI (1 ✅)
- ✅ Dispatchers are injected; no `Dispatchers.*` outside DI modules — only `core/di/DispatcherModule.kt:12-13` references `Dispatchers.IO/Default`; `TonicModule.kt:14-31` injects `ioDispatcher`/`defaultDispatcher` qualifiers; grep finds no other production `Dispatchers.` usage.

### Testing (6 ✅ / 1 N/A)
- ✅ Test for each UseCase — `ObserveTonicAnalysisUseCaseTest.kt` **24 tests** (note/cents/reference/chord/silence/error/cancellation, including CR-3 `detected triad chord is cleared by silence frames` at `:432-452`).
- ✅ Critical negative paths covered: error, empty state, cancellation, retry — empty source `:312-318`, cancellation rethrow `:507-526`, error mappings `:456-505`; ViewModel permission-denial, failure, retry and lifecycle tests in `TonicViewModelTest.kt`/`TonicViewModelLifecycleTest.kt`.
- ✅ ViewModel tests declare `MainDispatcherRule` — `TonicViewModelTest.kt:34-35`, `TonicViewModelLifecycleTest.kt:25-26`; helper `core/testing/MainDispatcherRule.kt`.
- ✅ Flow/StateFlow/UiEffect tests use Turbine when emissions/ordering checked; `state.value` only for settled/final states — effects assertions use `.test {}`/`awaitItem()`/`expectNoEvents()` throughout both ViewModel test classes and UseCase tests; state assertions follow `advanceUntilIdle()`/synchronous handlers.
- N/A Room in-memory test / migrations — no Room, no DAO SQL, no migrations.
- ✅ Each View has a Compose smoke test — `TonicViewTest.kt` **13 tests**, `SettingsViewTest.kt` **7 tests**; plus `MainActivitySmokeTest.kt` **3** and `TonicModuleTest.kt` **1**.
- ✅ No `Thread.sleep`, `runBlocking`, `first()`/`toList()` on infinite flows — grep over `app/src/test` and `app/src/androidTest` finds none.

## Changed-code delta verification (this round)
- **Predictive pop direction** — `AppNavGraph.kt`: `predictivePopEnterTransition` (`:87-91`) uses `slideIntoContainer(towards = SlideDirection.End, animationSpec = tween(SCREEN_TRANSITION_DURATION_MS))` and `predictivePopExitTransition` (`:93-97`) uses `slideOutOfContainer(towards = SlideDirection.End, animationSpec = tween(SCREEN_TRANSITION_DURATION_MS))`. Constant `SCREEN_TRANSITION_DURATION_MS = 300` at `:21`. Both match `popEnterTransition` (`:73-77`) and `popExitTransition` (`:79-83`), so pop always reveals the previous destination left-to-right (current screen exits toward `End`/right, previous screen enters from `Start`/left), independent of swipe edge/direction.
- **Removed helper and imports** — no `predictiveSlideDirection`, `NavigationEvent`, `LocalLayoutDirection`, `layoutDirection` or `swipeEdge` remain in `app/src/main`; grep over `app/src` (production + tests) finds those symbols only in `.agent-state/Tonic/*.md` documentation. `AppNavGraph.kt` imports contain only `SlideDirection` (`:3`), `tween` (`:4`) and the existing navigation/lifecycle/feature symbols; no unused imports.
- **Earlier working-tree fixes remain intact** — opaque root backgrounds (`TonicView.kt:65`, `SettingsView.kt:51`), guarded `onOpenSettings` (`AppNavGraph.kt:103-112`), guarded `onNavigateBack` (`AppNavGraph.kt:117-123`), lifecycle observer (`AppNavGraph.kt:35-55`), CR-1 gauge tick overhang (`TuningGauge.kt:85-94`), CR-8 stale-error clear (`TonicViewModel.kt:130-143`).
- **Docs updated** — `README.md:29` and `README.md:132` describe always-left-to-right predictive pop toward `SlideDirection.End` regardless of swipe direction; `class-registry.presentation.md` `AppNavGraph` row matches current signature/behavior. No production or test source change beyond `AppNavGraph.kt`.

## Previous findings
- **ARCH-001** — **resolved** (re-verified): `TonicViewModelTest.kt` 582 lines / 23 tests, `TonicViewModelLifecycleTest.kt` 484 lines / 17 tests, `ObserveTonicAnalysisUseCaseTest.kt` 527 lines / 24 tests, `MainActivitySmokeTest.kt` 156 lines / 3 tests, `TonicUiMapperTest.kt` 256 / 14, `TonicViewTest.kt` 411 / 13, `SettingsViewTest.kt` 189 / 7; no test file exceeds 1000 lines.
- **CR-1** — **fixed**, no regression: `TuningGauge.kt:85-94` still has `topTickOverhang = tickGap + majorTickStrokeHalf` and radius subtraction; gauge render tests present.
- **CR-2** — **resolved**, no regression: lifecycle observer `AppNavGraph.kt:35-55` dispatches `AppActiveChanged(true/false)`; `TonicViewModel.onAppActiveChanged` starts/stops capture; lifecycle tests intact.
- **CR-3** — **fixed**, no regression: `ObserveTonicAnalysisUseCaseTest.kt:432-452` `detected triad chord is cleared by silence frames` present; vacuous sine-only chord assertion absent.
- **CR-4** — **fixed**, no regression: `settingsNavigationPending` guard (`TonicViewModel.kt:48, 163-169`), `SettingsScreenClosed` reset (`SettingsScreen.kt:25-29`), route guard + `launchSingleTop` (`AppNavGraph.kt:103-112`) intact; tests and smoke flow intact.
- **CR-5** — **fixed**, no regression: `MainActivitySmokeTest.kt:104-131` 440 → 441 → back → reopen 441 persists.
- **CR-6** — **resolved**: `TonicView.kt` 243 lines (< 300).
- **CR-7** — **still deferred** (non-blocking): `SettingsScreen.kt:25-29` still clears the navigation guard only in `DisposableEffect.onDispose`; unchanged this round.
- **CR-8** — **fixed**, no regression: `TonicViewModel.kt:130-143` clears `lastError`/`error` on `GRANTED → denied` even when capture already stopped; test `TonicViewModelLifecycleTest.kt:272-317` present.
- **CR-9** — **fixed**, no regression: `MainActivitySmokeTest.kt:134-155` `lifecycle_observer_stops_capture_on_stop_and_restarts_it_on_resume` present and exercises real `ActivityScenario` ↔ `AppNavGraph` observer wiring.
- **CR-10** — **still deferred** (non-blocking): opaque root backgrounds and transitions remain unasserted by pixel/gesture tests; limitations disclosed in `test-report.md`.
- **CR-11** — **fixed**, no regression: `AppNavGraph.kt:117-123` guards `popBackStack()` behind `currentDestination?.hasRoute<NavigationConfig.Settings>() == true`.
- **CR-12** — **fixed**: `class-registry.presentation.md` build notes current (`compileSdk = 37`/`37.2`, `isActive` import, JDK 17); registry `AppNavGraph` row updated for the always-`End` predictive pop.
- **CR-13** — **closed / superseded** by explicit user product decision (not a blocker, not regressed): the former edge/RTL-aware mapping is intentionally replaced by always `SlideDirection.End`, so pop transition is uniform left-to-right regardless of swipe edge/direction, matching the regular pop transitions.

## New findings
None. **0 new `ARCH-###` findings**; no checklist item is `❌` or `?`. No regression in `ARCH-001`/`CR-1`/`CR-2`/`CR-3`/`CR-4`/`CR-5`/`CR-6`/`CR-8`/`CR-9`/`CR-11`/`CR-12` or in the previously deferred CR-7/CR-10 files.

## Test evidence verification
- Report `.agent-state/Tonic/test-report.md`: **Mode: EXECUTE**, timestamp `2027-01-02T13:29:02+03:00`; commands recorded (JVM `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain`; instrumented `:app:installDebug` + `adb -s emulator-5554 shell pm grant com.tonic.app android.permission.RECORD_AUDIO` + `ANDROID_SERIAL=emulator-5554 JAVA_HOME=… ./gradlew :app:connectedDebugAndroidTest --console=plain`); device `emulator-5554` AVD `Medium_Phone_API_36.0` API 36; result **78 JVM / 24 instrumented, 0 failures, 0 errors, 0 skipped**.
- Counts verified directly from `@Test` annotations: JVM — 24 `ObserveTonicAnalysisUseCaseTest` + 14 `TonicUiMapperTest` + 23 `TonicViewModelTest` + 17 `TonicViewModelLifecycleTest` = **78**; instrumented — 3 `MainActivitySmokeTest` + 13 `TonicViewTest` + 7 `SettingsViewTest` + 1 `TonicModuleTest` = **24**. Matches the report per-class counts.
- Production tree matches the report's stated change set: `AppNavGraph.kt` now 127 lines with uniform `SlideDirection.End` predictive transitions (`:87-97`) and no edge/RTL helper/imports; CR-1/CR-8/CR-11/opaque backgrounds intact; `README.md` and registry match. Test sources are unchanged from the prior verified run (same line counts and test names).
- Prohibited test patterns: none — grep finds no `Thread.sleep`, `runBlocking`, `.first()`, `.toList()` in `app/src/test` or `app/src/androidTest`.
- Gradle files unchanged: `app/build.gradle.kts` has `compileSdk = 37`, `compileSdkMinor = 2`, no new dependencies; no `androidx-navigationevent` direct import remains.
- Report limitations match the tree: predictive-pop direction is verified by static inspection plus the compiled/exercised `NavHost` smoke flow, not by a driven system gesture or pixel assertion; CR-7/CR-10 remain deferred; no real microphone audio (emulator `-no-audio`).
- Read-only environment limitation: `git status`/`git diff a1caf45` cannot be executed here; the inspected production/test files match the report's described change set and no newer production edit is visible.

## Routed fixes
- domain-engineer: 0 items
- data-engineer: 0 items
- presentation-engineer: 0 items
- di-engineer: 0 items
- test-engineer: 0 items
- orchestrator: 0 items (no common checklist failures; housekeeping only — update `review-ledger.md`: mark **CR-13** closed/superseded by the user's product decision with the new evidence (predictive pop always `SlideDirection.End`, edge/RTL helper removed), keep CR-7/CR-10 `deferred`, refresh test evidence to 78 JVM / 24 instrumented @ `2027-01-02T13:29:02+03:00`, update the Basis change-set description to remove the stale `predictiveSlideDirection` reference, add the regression round result)

## Acceptance
Acceptance: PASS — the user-reported behavior is implemented in the working tree: `AppNavGraph.kt:87-97` sets both `predictivePopEnterTransition` and `predictivePopExitTransition` to `SlideDirection.End` with a 300 ms `tween`, matching `popEnterTransition`/`popExitTransition` (`:73-83`), so the pop transition always goes left-to-right regardless of swipe edge or layout direction; the edge/RTL helper, `NavigationEvent`, `LocalLayoutDirection` and `layoutDirection` are removed with no remaining references in `app/src/main` or tests; `README.md` and `class-registry.presentation.md` are updated to match; fresh EXECUTE evidence reports 78 JVM + 24 instrumented tests with 0 failures and counts/line counts match the source tree; CR-13 is closed/superseded by explicit user decision, CR-7/CR-10 remain deferred, all other previous findings remain resolved with no regression, and no new architecture findings were raised. Limitation: the animation direction is verified by static inspection and the passing `NavHost` navigation smoke flow, not by a driven predictive-back gesture or pixel assertion (CR-10 remains deferred).
