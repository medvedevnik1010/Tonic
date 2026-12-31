# Test report — Tonic

Mode: EXECUTE
Task: custom-task — move the A4 reference pitch setting from the main screen into an in-app settings screen
(re-run after CR-4 navigation re-entry guard fix).

Files (tests owned by test-engineer):
- `app/src/test/java/com/tonic/app/core/testing/MainDispatcherRule.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/SyntheticAudio.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/mapper/TonicUiMapperTest.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelTest.kt` (updated: +2 CR-4 guard tests, +3 settings navigation tests earlier)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt` (updated: 3 A4 stepper tests removed, 2 settings-entry tests added)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/SettingsViewTest.kt` (new, 7 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/di/TonicModuleTest.kt`
- `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt` (updated: navigation smoke now covers main → settings → back → reopen settings)
- `.agent-state/Tonic/test-report.md` (this report)

Verified change set: branch `master` @ `7a5a620` (working tree, production changes for this custom task plus CR-4 fix).
By test-engineer: only test files under `app/src/test/**` and `app/src/androidTest/**` plus this report were
modified/created — `TonicViewModelTest.kt`, `TonicViewTest.kt`, `MainActivitySmokeTest.kt` (modified),
`SettingsViewTest.kt` (new), `.agent-state/Tonic/test-report.md`. No production file, Gradle file, contract,
registry, README or review ledger was modified by test-engineer.
Pre-existing production change set under test (custom task + CR-4 fix; not touched by test-engineer):
- `app/src/main/java/com/tonic/app/navigation/NavigationConfig.kt`
- `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt` (CR-4: guard `hasRoute<Settings>` + `launchSingleTop`)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/mvi/TonicUiEvent.kt` (CR-4: `SettingsScreenClosed`)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/mvi/TonicUiEffect.kt`
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModel.kt` (CR-4: pending guard)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicScreen.kt`
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt`
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/SettingsView.kt` (new)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/SettingsScreen.kt` (new; CR-4: required viewModel param + `DisposableEffect` emitting `SettingsScreenClosed` on dispose)
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-ru/strings.xml`

## Commands and results

JVM unit tests:
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --console=plain
```
Result: BUILD SUCCESSFUL — **69 tests, 0 failures, 0 errors, 0 skipped**
- `com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCaseTest` — 23 tests, 0 failures, 0 errors, 0 skipped
- `com.tonic.app.feature.tonic.presentation.mapper.TonicUiMapperTest` — 14 tests, 0 failures, 0 errors, 0 skipped
- `com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModelTest` — 32 tests, 0 failures, 0 errors, 0 skipped

Instrumented tests:
```
ADB=/home/nikita/Android/Sdk/platform-tools/adb; $ADB wait-for-device; until [ "$($ADB shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done; $ADB devices
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain
```
Result: BUILD SUCCESSFUL — **23 tests, 0 failures, 0 errors, 0 skipped**
- Device: `emulator-5554` — AVD `Medium_Phone_API_36.0(AVD) - 16`, Android 16 (API 36), 1080x2400 @ 420 dpi, locale en-US
- `TonicViewTest` — 13 tests, 0 failures
- `SettingsViewTest` — 7 tests, 0 failures
- `TonicModuleTest` — 1 test, 0 failures
- `MainActivitySmokeTest` — 2 tests, 0 failures (includes main → settings → back → reopen settings end-to-end)

Token test: N/A (no design system; contract `designSystem: null`).

Result: 69 JVM tests / 23 instrumented tests / 0 failures / 0 errors / 0 skipped
Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36)

Timestamp: 2026-12-31T12:14:09+03:00

## CR-4 fix verification

- `TonicViewModelTest.repeated SettingsMenuClicked while navigation pending emits only one OpenSettingsScreen`
  — first click stops active capture and emits one `OpenSettingsScreen`; second/third clicks while pending
  produce no additional effects (Turbine `expectNoEvents`), capture stays stopped.
- `TonicViewModelTest.SettingsScreenClosed clears pending guard so SettingsMenuClicked emits OpenSettingsScreen again`
  — pending click ignored, `SettingsScreenClosed` resets guard, next `SettingsMenuClicked` emits
  `OpenSettingsScreen` again (two sequential effects in one Turbine block).
- `MainActivitySmokeTest.settings_icon_opens_settings_screen_and_back_returns_to_main_screen` — real Koin + NavHost
  flow: main → settings (440 Hz shown) → back (main subtitle) → settings icon again → settings (440 Hz shown),
  exercising `SettingsScreenClosed` on `SettingsScreen` disposal and `AppNavGraph` guard. Deterministic via
  `compose.waitForIdle()`, no sleeps.

## Acceptance criteria → tests

| # | Acceptance criterion (contract.md) | Test class / method(s) | Result |
|---|---|---|---|
| 1 | Single-screen Compose offline app; no data layer/repository; `AudioFrameSource` output port; pure-Kotlin DSP in domain | `MainActivitySmokeTest.app_starts_with_koin_navigation_and_tonic_screen_rendered`; `TonicModuleTest`; `ObserveTonicAnalysisUseCaseTest`; `TonicViewTest` states | PASS (custom task adds in-app settings destination sharing the one ViewModel; offline/no-data constraints unchanged) |
| 2 | Microphone permission flow | `TonicViewModelTest` permission/effects tests; `TonicViewTest` permission banner tests | PASS |
| 3 | Clean equal-tempered tones E2..C6 at A4=440 detection | `ObserveTonicAnalysisUseCaseTest` detection/cents tests | PASS |
| 4 | Note display, gauge, input level, jitter suppression | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewTest` detecting/waiting tests | PASS (Canvas needle position not asserted; derived state/semantics tested) |
| 5 | A4 reference default 440; ±1 within 415..466; recalculation/restart; disabled at bounds | `ObserveTonicAnalysisUseCaseTest` reference tests; `TonicViewModelTest` reference tests; `TonicUiMapperTest` bounds flags; `SettingsViewTest` 4 reference/stepper tests; `TonicViewTest.main_screen_hides_A4_stepper_and_settings_icon_forwards_SettingsMenuClicked` | PASS |
| 6 | Silence/noise timeout, no stale note, sanitized UiState | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest` sanitization; `TonicViewTest` waiting state; `TonicViewModelTest` stop/failure clearing | PASS |
| 7 | Chord estimation 24 triads, harmonic-rich single note no chord, card | `ObserveTonicAnalysisUseCaseTest` chord tests; `TonicViewModelTest` chord test; `TonicUiMapperTest`; `TonicViewTest` chord tests | PASS |
| 8 | Start/Stop cancellation, release, clearing, restart | `TonicViewModelTest` stop/clear tests; `TonicViewTest` Listen/Stop tests | PASS (fake `AudioFrameSource` collector cancellation) |
| 9 | Failure handling and Retry, CancellationException | `ObserveTonicAnalysisUseCaseTest` failure/cancellation tests; `TonicUiMapperTest`; `TonicViewModelTest` failure/retry tests; `TonicViewTest` error test | PASS |
| 10 | UI quality: Material 3 light/dark, spacing, strings en/ru, content descriptions, 48dp, 1.3x font, previews | `TonicViewTest` + `SettingsViewTest` (strings via resources, dark theme, 1.3x font, content descriptions); `TonicUiMapperTest` | PASS (ru rendering, 48dp touch metrics, `@Preview` compilation are static/design-review checks) |
| 11 | Architecture: single UseCase invoke, pure domain, ViewModel depends on UseCase only, Channel effects, lifecycle collection | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest.state never carries an effect and effects are delivered through the channel`; `TonicModuleTest` | PASS (static import/immutability checks by arch-reviewer) |
| 12 | Tests: UseCase, ViewModel (`MainDispatcherRule`+Turbine), Compose smoke | 69 JVM (23 UseCase + 14 mapper + 32 ViewModel), 23 instrumented (13 TonicView + 7 SettingsView + 1 Koin + 2 MainActivity). No `Thread.sleep`, `runBlocking`, `first()` on infinite flows. | PASS |
| 13 | Custom task + CR-4: A4 reference moved to in-app settings; settings icon navigates; shared activity-scoped ViewModel preserves reference; back returns; leaving settings while listening stops capture; repeated menu clicks while navigating do not stack destinations; returning resets guard so settings can be reopened | `TonicViewModelTest`: `SettingsMenuClicked while idle emits OpenSettingsScreen and preserves state`, `SettingsMenuClicked while idle preserves an existing error`, `SettingsMenuClicked while listening stops capture clears state and emits OpenSettingsScreen`, `repeated SettingsMenuClicked while navigation pending emits only one OpenSettingsScreen`, `SettingsScreenClosed clears pending guard so SettingsMenuClicked emits OpenSettingsScreen again`; `TonicViewTest`: `main_screen_hides_A4_stepper_and_settings_icon_forwards_SettingsMenuClicked`, `main_screen_settings_icon_is_available_while_listening`; `SettingsViewTest` (7 tests incl. back and bounds); `MainActivitySmokeTest.settings_icon_opens_settings_screen_and_back_returns_to_main_screen` (main → settings → back → reopen) | PASS |

## Defects / blockers

- **Production defects:** none found. No failing test required production changes.
- Observation (not caused by this task): Compose test rules use v1 `createComposeRule`/`createAndroidComposeRule`,
  emitting deprecation warnings recommending v2 APIs; tests compile and pass with existing API.
- Instrumented method names use underscores (D8 rejects spaces for `minSdk 26`).
- No test dependency was missing; `app/build.gradle.kts` and `gradle/libs.versions.toml` untouched.

## Limitations

- No real microphone capture (emulator `-no-audio`); deterministic synthetic PCM16 mono 48 kHz frames.
- System permission dialog and Android Settings intent are not launched on-device; verified at ViewModel/Channel
  and stateless View level. In-app settings navigation IS exercised end-to-end in `MainActivitySmokeTest`.
- Canvas-drawn gauge pixels, Russian locale rendering, 48dp touch metrics, and `@Preview` compilation are not
  asserted by automated tests.
- No design-token test (`designSystem: null`).
- Test files were authored and executed by test-engineer; production code was not modified.
