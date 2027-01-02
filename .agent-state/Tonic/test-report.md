# Test report — Tonic

Mode: EXECUTE
Task: custom-task — user-reported predictive swipe-back animation direction fix in
`AppNavGraph.kt`: right-edge swipe-back followed the swipe (screen moved right-to-left) and the
user asked for the pop transition to always go left-to-right because Tonic is below Settings in
the back stack.

## Production change (by orchestrator; **not edited by test-engineer**)

- `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt`:
  - Removed the edge/RTL helper `predictiveSlideDirection`, the `NavigationEvent` import,
    `LocalLayoutDirection` import and `layoutDirection` value.
  - `predictivePopEnterTransition` now always calls
    `slideIntoContainer(towards = SlideDirection.End, animationSpec = tween(300))`.
  - `predictivePopExitTransition` now always calls
    `slideOutOfContainer(towards = SlideDirection.End, animationSpec = tween(300))`.
  - Predictive pop therefore always slides left-to-right toward `End` (current screen exits to
    the right, previous stack destination enters from the left), matching
    `popEnterTransition`/`popExitTransition` and their 300 ms `tween`, regardless of the swipe
    edge or layout direction.
  - **CR-13 edge/RTL-aware behavior is superseded by the user's product decision:** the previous
    `EDGE_LEFT`/`EDGE_RIGHT` + `LocalLayoutDirection` mapping is intentionally removed. This
    report updates its acceptance mapping and limitations accordingly.
- Other working-tree changes from earlier rounds (opaque destination roots in `TonicView.kt` /
  `SettingsView.kt`, `TuningGauge.kt` tick-overhang radius, `TonicViewModel.kt` stale-error clear,
  guarded `onNavigateBack` in `AppNavGraph.kt`) remain frozen for this run.
- No test source change was needed: no test references `predictiveSlideDirection`,
  `NavigationEvent`, `swipeEdge`, `layoutDirection` or the removed edge/RTL behavior (verified by
  grep over `app/src/test` and `app/src/androidTest`). No flaky gesture tests were added.

## Files

### Production files changed by the orchestrator (frozen for this run; **not edited by test-engineer**)
- `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt` — predictive pop always
  `SlideDirection.End`; removed `predictiveSlideDirection`, `NavigationEvent`,
  `LocalLayoutDirection`, `layoutDirection` (plus earlier CR-11 guarded back).
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TuningGauge.kt` — earlier CR-1.
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModel.kt` — earlier CR-8.
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt` and
  `SettingsView.kt` — earlier opaque root backgrounds.

### Test files (unchanged this round — all pre-existing, re-executed fresh)
- `app/src/test/java/com/tonic/app/core/testing/MainDispatcherRule.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/SyntheticAudio.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt` (24 tests)
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/mapper/TonicUiMapperTest.kt` (14 tests)
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/ControllableAudioFrameSource.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelTestSupport.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelTest.kt` (23 tests)
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelLifecycleTest.kt` (17 tests)
- `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt` (3 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt` (13 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/SettingsViewTest.kt` (7 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/di/TonicModuleTest.kt` (1 test)

### Report touched by test-engineer
- `.agent-state/Tonic/test-report.md` (this file, overwritten with fresh EXECUTE evidence).

Verified change set: branch `master` @ `a1caf45` + uncommitted working tree.
`git diff a1caf45 --stat -- app/src/main app/src/test app/src/androidTest` at verification time:
```
 .../java/com/tonic/app/MainActivitySmokeTest.kt    |  58 +++
 .../feature/tonic/presentation/TonicViewTest.kt    |   2 +-
 .../feature/tonic/presentation/ui/SettingsView.kt  |   2 +
 .../app/feature/tonic/presentation/ui/TonicView.kt |   2 +
 .../tonic/presentation/ui/component/TuningGauge.kt |  11 +-
 .../tonic/presentation/viewmodel/TonicViewModel.kt |   2 +
 .../java/com/tonic/app/navigation/AppNavGraph.kt   |  50 +-
 .../usecase/ObserveTonicAnalysisUseCaseTest.kt     |  23 +-
 .../presentation/viewmodel/TonicViewModelTest.kt   | 509 +--------------------
 9 files changed, 149 insertions(+), 510 deletions(-)
```
Untracked test files (not in `git diff --stat`):
`TonicViewModelLifecycleTest.kt` (17 tests), `ControllableAudioFrameSource.kt`,
`TonicViewModelTestSupport.kt`.
No build file or dependency changes (`app/build.gradle.kts`, `gradle/libs.versions.toml` untouched).
By test-engineer: only `.agent-state/Tonic/test-report.md` was written this round; test sources
are byte-identical to the prior verified run. No production file, Gradle file, contract, registry,
review report, ledger or README was edited by test-engineer.

## Commands and results

Device wait (emulator `emulator-5554`, AVD `Medium_Phone_API_36.0`):
```
ADB=/home/nikita/Android/Sdk/platform-tools/adb
$ADB wait-for-device
until [ "$($ADB shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
```
Result: `emulator-5554` became `device`; `sys.boot_completed = 1`; API 36; Android 16;
1080x2400 @ 420 dpi; `x86_64` (`sdk_gphone64_x86_64`).

JVM unit tests (fresh run with `--rerun-tasks` after the frozen production tree):
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain
```
Result: BUILD SUCCESSFUL in 18s — **78 tests, 0 failures, 0 errors, 0 skipped**
(from `app/build/test-results/testDebugUnitTest/*.xml`):
- `com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCaseTest` — **24 tests**, 0 failures
- `com.tonic.app.feature.tonic.presentation.mapper.TonicUiMapperTest` — **14 tests**, 0 failures
- `com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModelTest` — **23 tests**, 0 failures
- `com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModelLifecycleTest` — **17 tests**, 0 failures
- Total: 24 + 14 + 23 + 17 = **78**

Instrumented tests (fresh `installDebug` + permission grant + connected run on emulator):
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:installDebug --console=plain
/home/nikita/Android/Sdk/platform-tools/adb -s emulator-5554 shell pm grant com.tonic.app android.permission.RECORD_AUDIO
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain
```
Result: `installDebug` BUILD SUCCESSFUL in 3s (`Installed on 1 device`);
`connectedDebugAndroidTest` BUILD SUCCESSFUL in 46s — **24 tests, 0 failures, 0 errors, 0 skipped**
(from `app/build/outputs/androidTest-results/connected/debug/TEST-Medium_Phone_API_36.0(AVD) - 16.xml`):
- Device: `emulator-5554` — AVD `Medium_Phone_API_36.0(AVD) - 16`, Android 16 (API 36),
  1080x2400 @ 420 dpi, `x86_64` (`sdk_gphone64_x86_64`), `sys.boot_completed = 1`.
- `com.tonic.app.MainActivitySmokeTest` — **3 tests**, 0 failures (header smoke; main → settings →
  back → reopen → A4 440 → increase to 441 → back → reopen 441 persists; lifecycle
  CREATED↔RESUMED listener stop/restart)
- `com.tonic.app.feature.tonic.presentation.TonicViewTest` — **13 tests**, 0 failures
- `com.tonic.app.feature.tonic.presentation.SettingsViewTest` — **7 tests**, 0 failures
- `com.tonic.app.feature.tonic.di.TonicModuleTest` — **1 test**, 0 failures
- Total: 3 + 13 + 7 + 1 = **24**

Quality checks:
- No test file references removed `predictiveSlideDirection`, `NavigationEvent`, `swipeEdge`,
  `layoutDirection` or edge-aware behavior.
- No prohibited patterns in tests: no `Thread.sleep`, `runBlocking`, `.first()`/`.toList()`
  in `app/src/test` or `app/src/androidTest` (grep returned no matches).
- No new Gradle dependencies.

Token test: N/A (no design system; contract `designSystem: null`).

Result: 78 JVM tests / 24 instrumented tests / 0 failures / 0 errors / 0 skipped
Device: `emulator-5554`, AVD `Medium_Phone_API_36.0`, Android 16 (API 36), 1080x2400 @ 420 dpi

Timestamp: 2027-01-02T13:29:02+03:00

## Acceptance criteria → tests

| # | Acceptance criterion (contract.md / custom task) | Test class / method(s) | Result |
|---|---|---|---|
| 1 | Single-screen Compose offline app; no data layer/repository; `AudioFrameSource`; pure-Kotlin DSP | `MainActivitySmokeTest.app_starts_with_koin_navigation_and_tonic_header_rendered`; `TonicModuleTest`; `ObserveTonicAnalysisUseCaseTest`; `TonicViewTest` states | PASS |
| 2 | Microphone permission flow (one-time request on foreground activation; denial explanation; settings return grants; ViewModel owns permission UI state) | `TonicViewModelLifecycleTest` (UNKNOWN dedupe, denied states, `PermissionResult` active/inactive, `PermissionStateChecked` all paths, settings-grant error clearing, stale-error clear on granted→denied); `TonicViewTest` denied/permanent-denied banners; `MainActivitySmokeTest` grants through real activity | PASS |
| 3 | Clean equal-tempered tones E2..C6 at A4=440 detection | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest.analysis frames flow into state...` | PASS |
| 4 | Note display, tuning gauge, input level, jitter suppression | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewTest` detecting/waiting states; **CR-1** `TuningGauge.kt` radius reserves tick overhang (static inspection + Canvas render in smoke) | PASS (Canvas tick/needle pixels not asserted) |
| 5 | A4 reference default 440; ±1 within 415..466; restart while listening; disabled at bounds | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest` 4 reference tests; `TonicUiMapperTest`; `SettingsViewTest` reference tests; **CR-5** `MainActivitySmokeTest` 440→441 round-trip across back/reopen | PASS |
| 6 | Silence/noise timeout, no stale note, sanitized UiState | `ObserveTonicAnalysisUseCaseTest` (incl. **CR-3** triad→silence chord clearing); `TonicUiMapperTest`; `TonicViewModelTest.failure while listening clears...`; `TonicViewModelLifecycleTest` background clearing; `TonicViewTest` waiting state | PASS |
| 7 | Chord estimation 24 triads, harmonic-rich single note no chord, chord card | `ObserveTonicAnalysisUseCaseTest` (24 triads, harmonic single note, triad→silence clearing); `TonicViewModelTest.chord frames update...`; `TonicUiMapperTest`; `TonicViewTest` chord tests | PASS |
| 8 | Start/Stop → lifecycle-driven listening (stop cancels capture and clears state; foreground restarts; ViewModel clear stops) | `TonicViewModelLifecycleTest`: `AppActiveChanged false cancels...`, `background then foreground...`, `background then foreground after an error...`; `TonicViewModelTest.clearing the ViewModel cancels active capture`; **CR-9** `MainActivitySmokeTest.lifecycle_observer_stops_capture_on_stop_and_restarts_it_on_resume` | PASS |
| 9 | Failure handling and Retry, CancellationException rethrown | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewModelTest` SecurityException/AudioCaptureException/UnknownError/mid-stream failure/Retry; `TonicViewModelLifecycleTest` foreground-after-error and **CR-8 stale PermissionDenied clear**; `TonicViewTest` error Retry | PASS |
| 10 | UI quality: Material 3 light/dark, spacing, strings en/ru, content descriptions, 48dp, 1.3x font, previews | `TonicViewTest` + `SettingsViewTest` (resources, dark theme, 1.3x font, content descriptions); `TonicUiMapperTest`; `@Preview` compilation | PASS (ru rendering, 48dp metrics, preview rendering covered by review/static) |
| 11 | Architecture: single UseCase invoke, pure domain, ViewModel depends on UseCase only, Channel effects, lifecycle collection | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest.state never carries an effect...`; `TonicModuleTest`; `TonicViewModelLifecycleTest`; **CR-9** real `AppNavGraph` `ON_START`/`ON_STOP` observer wiring exercised through `ActivityScenario` in `MainActivitySmokeTest` | PASS |
| 12 | Tests: UseCase, ViewModel (`MainDispatcherRule`+Turbine), Compose smoke | 78 JVM (24 UseCase + 14 mapper + 23 `TonicViewModelTest` + 17 `TonicViewModelLifecycleTest`), 24 instrumented (13 `TonicViewTest` + 7 `SettingsViewTest` + 1 `TonicModuleTest` + 3 `MainActivitySmokeTest`) | PASS |
| 13 | **Custom:** always-listening in foreground / stopped in background; no Listen/Stop button; settings keeps capture; lowercase handwritten `tonic` wordmark + `TonicLogo` + gear; **no main-screen subtitle**; detecting/waiting fit without scrolling | `TonicViewModelLifecycleTest`; `TonicViewModelTest` settings tests; `TonicViewTest` header no-scroll tests; `MainActivitySmokeTest` wordmark + gear; **CR-9** lifecycle observer test | PASS |
| 14 | **Custom (updated):** swipe-back animation overlay fix — opaque `colorScheme.background` on both destination roots; explicit `NavHost` transitions; **predictive pop always slides left-to-right toward `SlideDirection.End`** (current screen exits right, previous stack destination enters from left) via `predictivePopEnterTransition`/`predictivePopExitTransition` with `tween(300)`, regardless of swipe edge/direction — same as regular pop, per user product decision (supersedes CR-13 edge/RTL-aware behavior); **CR-11** guarded back pop only while on Settings | `MainActivitySmokeTest` settings flow (real Koin/`NavHost` navigation, back, reopen, A4 round-trip, `waitForIdle()` after navigation); `TonicViewTest`/`SettingsViewTest` render both roots; uniform `SlideDirection.End` predictive config + removal of edge helper verified by static inspection of `AppNavGraph.kt` + compiled/exercised `NavHost` flow | PASS (visual gesture animation not pixel-asserted) |
| 15 | **Custom CR-3:** chord-clearing assertion is non-vacuous; triad detector cleared by silence | `ObserveTonicAnalysisUseCaseTest.detected triad chord is cleared by silence frames`; vacuous sine-only assertion removed | PASS |
| 16 | **Custom CR-8:** `GRANTED → denied` sync clears stale `error`/`lastError` when capture already stopped | `TonicViewModelLifecycleTest.PermissionStateChecked false after a permission failure clears stale error and lastError` | PASS |
| 17 | **Custom CR-5:** changed A4 reference persists across settings → main → settings | `MainActivitySmokeTest.settings_icon_opens_settings_screen_and_back_returns_to_main_screen` (440 → 441 → back → reopen 441) | PASS |
| 18 | **Custom CR-9:** instrumented lifecycle test exercises `AppNavGraph` observer wiring | `MainActivitySmokeTest.lifecycle_observer_stops_capture_on_stop_and_restarts_it_on_resume` | PASS |
| 19 | **Custom CR-1:** gauge radius reserves outer tick overhang | `TuningGauge.kt` static inspection + `TonicViewTest` gauge render tests | PASS (pixel-level tick clip not asserted) |
| 20 | **Custom ARCH-001:** every test file < 1000 lines; `MainDispatcherRule` + Turbine; no prohibited patterns | Source counts; JVM + instrumented runs green; grep clean | PASS |

## Defects / blockers

- **Production defects found by tests:** none. No failing test required production changes; all
  tests pass against the frozen production tree (including the always-`End` predictive pop in
  `AppNavGraph.kt`, CR-1 gauge radius, CR-8 error clearing, CR-11 guarded back).
- Instrumented method names use underscores (D8 rejects spaces for `minSdk 26`).
- Compose test rules still use v1 `createComposeRule`/`createAndroidComposeRule` (deprecation
  warnings only); tests compile and pass, no Gradle changes made.
- No missing test dependency; `MISSING_INPUT` not required.

## Limitations

- **Visual gesture animation is not pixel-asserted:** the predictive-pop transition direction is
  verified by static inspection of `AppNavGraph.kt` (`predictivePopEnterTransition`/
  `predictivePopExitTransition` both use `SlideDirection.End` with `tween(300)`; no edge/RTL
  branching remains) and by the passing real `NavHost` navigation smoke flow with
  `waitForIdle()`. No driven system predictive-back gesture, frame capture, or screenshot
  assertion was performed, and no flaky gesture test was added. CR-11 guarded back is exercised by
  normal back/reopen but a rapid double-back during the 300 ms exit transition is not directly
  driven.
- **CR-13 superseded:** the former edge/RTL-aware predictive slide is intentionally removed by
  the orchestrator's product decision; there is no remaining edge-aware behavior to assert.
- CR-1 tick-overhang fix is verified statically (radius now subtracts `topTickOverhang`) and by
  gauge rendering tests, not by pixel-diffing the Canvas top edge; needle/tick pixels remain
  unasserted.
- CR-7 (settings guard reset timing) and CR-10 (background/transition pixel assertions) remain
  deferred and unchanged.
- `lastError` is private; CR-8 test asserts the observable stale `error` clearing and a clean
  subsequent grant/restart, which is the behaviorally distinguishable path.
- No real microphone capture (emulator `-no-audio`); ViewModel/use-case analysis uses
  deterministic synthetic PCM16 mono 48 kHz frames. Real `AudioRecord` starts on the emulator and
  the lifecycle test observes `isListening` state transitions, not audio content.
- System permission dialog and Android Settings intent are not launched on-device; verified at
  ViewModel/Channel and stateless View level plus real Koin/`NavHost`/Activity lifecycle smoke.
- Canvas-drawn tuning-fork logo, gauge pixels, Caveat font glyph rendering and Russian locale
  rendering are not pixel-asserted.
- No design-token test (`designSystem: null`).
- Tests were authored earlier and re-executed fresh by test-engineer; no production code
  (including the predictive-pop change) was modified by test-engineer.
