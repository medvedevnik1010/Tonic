# Test report — Tonic

Mode: EXECUTE
Task: custom-task — remove Listen/Stop button, make listening lifecycle-driven (auto-start in
foreground, stop in background), and redesign the header with a lowercase handwritten wordmark
(bundled Caveat SemiBold) plus decorative tuning-fork `TonicLogo`.

Files (tests owned by test-engineer):
- `app/src/test/java/com/tonic/app/core/testing/MainDispatcherRule.kt` (unchanged)
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/SyntheticAudio.kt` (unchanged)
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt` (unchanged, 23 tests)
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/mapper/TonicUiMapperTest.kt` (unchanged, 14 tests)
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelTest.kt`
  (rewritten for `AppActiveChanged` lifecycle + new permission sync semantics; 39 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt`
  (updated: removed Listen/Stop/permission-hint assertions; header wordmark/subtitle, no-action
  normal states, denied banner Retry forwarding, no-scroll detecting/waiting fit; 13 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/SettingsViewTest.kt` (unchanged, 7 tests)
- `app/src/androidTest/java/com/tonic/app/feature/tonic/di/TonicModuleTest.kt` (unchanged, 1 test)
- `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt`
  (updated: header wordmark/subtitle assertions; grants RECORD_AUDIO before smoke tests; 2 tests)
- `.agent-state/Tonic/test-report.md` (this report)

Verified change set: branch `master` @ `a18a006` + working tree (uncommitted custom-task changes).
`git diff --stat` (test-engineer files):
- `app/src/test/.../TonicViewModelTest.kt` (+~340 changed)
- `app/src/androidTest/.../TonicViewTest.kt`
- `app/src/androidTest/.../MainActivitySmokeTest.kt`
By test-engineer: only files under `app/src/test/**`, `app/src/androidTest/**` and this report were
modified. No production code, Gradle file, contract, registry, README or ledger was edited by
test-engineer.
Production change set under test (frozen; not touched by test-engineer):
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/mvi/TonicUiEvent.kt`
  (removed `StartClicked`/`StopClicked`, added `AppActiveChanged`)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModel.kt`
  (isActive/initial-permission tracking, auto-start/stop, permission sync, settings keeps capture)
- `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt`
  (ON_START/ON_STOP lifecycle observer dispatching `AppActiveChanged`)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt`
  (removed primary action area; header with `TonicLogo` + lowercase wordmark + gear; denied banner Retry)
- `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/component/TonicLogo.kt` (new)
- `app/src/main/java/com/tonic/app/core/ui/theme/Type.kt` (`TonicWordmarkFontFamily`, Caveat SemiBold)
- `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ru/strings.xml`
  (added `tonic_wordmark`; removed `tonic_listen_action`/`tonic_stop_action`/`tonic_permission_required_hint`;
  updated `tonic_idle_hint`/`tonic_permission_denied_message`)

## Commands and results

JVM unit tests (final run after all test edits):
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain
```
Result: BUILD SUCCESSFUL — **76 tests, 0 failures, 0 errors, 0 skipped**
- `com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCaseTest` — 23 tests, 0 failures
- `com.tonic.app.feature.tonic.presentation.mapper.TonicUiMapperTest` — 14 tests, 0 failures
- `com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModelTest` — 39 tests, 0 failures

Instrumented tests (final run after all test edits):
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:installDebug --console=plain
/home/nikita/Android/Sdk/platform-tools/adb shell pm grant com.tonic.app android.permission.RECORD_AUDIO
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain
```
Result: BUILD SUCCESSFUL — **23 tests, 0 failures, 0 errors, 0 skipped**
- Device: `emulator-5554` — AVD `Medium_Phone_API_36.0(AVD) - 16`, Android 16 (API 36), 1080x2400 @ 420 dpi
- `TonicViewTest` — 13 tests, 0 failures (incl. no-scroll detecting/waiting fit, header wordmark/subtitle,
  no Listen/Stop action, denied Retry/Open settings forwarding, dark theme, 1.3x font scale)
- `SettingsViewTest` — 7 tests, 0 failures
- `TonicModuleTest` — 1 test, 0 failures
- `MainActivitySmokeTest` — 2 tests, 0 failures (header smoke + main → settings → back → reopen settings)

Permission handling for smoke tests: the app now auto-requests RECORD_AUDIO and auto-starts listening
on first foreground activation. Before the instrumented run the debug APK was installed and
`adb shell pm grant com.tonic.app android.permission.RECORD_AUDIO` was executed; additionally
`MainActivitySmokeTest` grants the permission in `@BeforeClass` through
`UiAutomation.executeShellCommand("pm grant <package> android.permission.RECORD_AUDIO")` so the
system dialog does not interfere after Gradle reinstalls the APK. No new Gradle dependencies were added.

Token test: N/A (no design system; contract `designSystem: null`).

Result: 76 JVM tests / 23 instrumented tests / 0 failures / 0 errors / 0 skipped
Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36), 1080x2400 @ 420 dpi

Timestamp: 2026-12-31T12:36:09+03:00

## Custom-task test coverage

### Always-listening lifecycle (`TonicViewModelTest`)

- `AppActiveChanged true with UNKNOWN permission emits RequestMicrophonePermission once and repeats are deduped`
  — foreground activation with UNKNOWN emits one `RequestMicrophonePermission`; repeated active events,
  `PermissionStateChecked(false)`, and background/foreground cycles emit no duplicate; no capture starts.
- `AppActiveChanged true with DENIED_CAN_ASK_AGAIN does not auto request or listen`
- `AppActiveChanged true with DENIED_PERMANENTLY does not auto request or listen`
- `AppActiveChanged true with GRANTED permission auto starts listening`
  — `PermissionResult(granted=true)` while inactive sets GRANTED without capture
  (`PermissionResult granted while inactive sets GRANTED without starting capture`), then foreground starts capture.
- `PermissionResult granted while active auto starts listening`
- `PermissionStateChecked true while active auto starts listening`
- `PermissionStateChecked true while inactive sets GRANTED without starting capture`
- `PermissionStateChecked true after settings grant clears PermissionDenied error and starts listening`
- `PermissionStateChecked false while GRANTED stops capture clears note chord and level and sets DENIED_CAN_ASK_AGAIN`
- `PermissionStateChecked false while UNKNOWN and active does not duplicate the initial permission request`
- `PermissionStateChecked false while UNKNOWN and inactive emits nothing until activation requests once`
- `PermissionStateChecked false leaves UNKNOWN and denied states unchanged`
- `AppActiveChanged false cancels active capture clears state and does not restart while inactive`
  — background stops capture, clears note/chord/level/error, and a permission sync while still inactive
  does not restart capture.
- `background then foreground cancels and restarts capture repeatedly`
- `background then foreground after an error restarts listening and clears the error`
- `failure while listening clears a previously detected note chord and input level`
  — mid-stream `AudioCaptureException` after frames emitted clears note/chord/level and stops capture.
- Settings no longer stops listening:
  `SettingsMenuClicked while listening keeps capture active and emits OpenSettingsScreen`,
  `repeated SettingsMenuClicked while navigation pending emits only one OpenSettingsScreen and keeps capture active`,
  `SettingsScreenClosed clears pending guard so SettingsMenuClicked emits OpenSettingsScreen again`.
- All existing error/retry, A4 reference restart, clamp, ViewModel clear, channel-effect tests still pass.

### Header / no Listen button (`TonicViewTest`, `MainActivitySmokeTest`)

- `TonicViewTest.idle_state_renders_wordmark_idle_hint_chord_card_and_only_settings_action`
  — lowercase wordmark (`tonic`), subtitle, idle hint (`Tuning paused`), chord card; settings gear is
  the only clickable control (asserts absence of Listen/Stop buttons via click-action count).
- `TonicViewTest.waiting_state_shows_listener_hint_no_chord_gauge_input_level_and_only_settings_action`
  — waiting state has no Stop button; gauge/input level/chord shown.
- `TonicViewTest.detecting_state_renders_note_frequency_cents_gauge_and_chord_details_without_scrolling`
  — note/frequency/cents/gauge/chord card all `assertIsDisplayed()` without `performScrollTo()`;
  only settings gear clickable.
- `TonicViewTest.main_screen_header_shows_lowercase_wordmark_subtitle_hides_A4_stepper_and_settings_icon_forwards_SettingsMenuClicked`
  — wordmark is `"tonic"` lowercase, subtitle shown, A4 stepper hidden, gear forwards `SettingsMenuClicked`.
- `TonicViewTest.denied_permission_with_can_ask_again_shows_explanation_and_Retry_forwards_RetryClicked`
  — denied banner Retry forwards `RetryClicked`; Open settings absent.
- `TonicViewTest.permanently_denied_permission_shows_Open_settings_action_and_forwards_OpenSettingsClicked`
  — permanent denied forwards `OpenSettingsClicked`; screen remains usable (settings gear + chord card).
- `TonicViewTest.error_state_shows_message_and_Retry_forwards_RetryClicked` — error Retry unchanged;
  only Retry and settings gear interactive.
- `MainActivitySmokeTest.app_starts_with_koin_navigation_and_tonic_header_rendered`
  — real Koin/NavHost launch shows lowercase wordmark, subtitle and settings gear.
- Dark theme and 1.3x font scale tests retained; 1.3x scrolls to chord card proving scroll fallback.

## Acceptance criteria → tests

| # | Acceptance criterion (contract.md / custom task) | Test class / method(s) | Result |
|---|---|---|---|
| 1 | Single-screen Compose offline app; no data layer/repository; `AudioFrameSource`; pure-Kotlin DSP | `MainActivitySmokeTest.app_starts_with_koin_navigation_and_tonic_header_rendered`; `TonicModuleTest`; `ObserveTonicAnalysisUseCaseTest`; `TonicViewTest` states | PASS (header/nav custom task applied; offline/no-data unchanged) |
| 2 | Microphone permission flow (now automatic on foreground activation; no Listen tap) | `TonicViewModelTest` app-active/permission tests: UNKNOWN one-shot request + dedupe, denied states no auto-request, `PermissionResult` active/inactive, `PermissionStateChecked` true/false all states and settings-grant error clearing; `TonicViewTest` denied banners | PASS |
| 3 | Clean equal-tempered tones E2..C6 at A4=440 detection | `ObserveTonicAnalysisUseCaseTest` detection/cents tests | PASS |
| 4 | Note display, gauge, input level, jitter suppression | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewTest` detecting/waiting tests (note/gauge/input displayed) | PASS (Canvas needle pixels not asserted) |
| 5 | A4 reference default 440; ±1 within 415..466; restart while listening; disabled at bounds | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest` reference tests (incl. active stream restart and at-bound no-restart); `TonicUiMapperTest`; `SettingsViewTest` 4 reference/stepper tests | PASS |
| 6 | Silence/noise timeout, no stale note, sanitized UiState | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewTest` waiting state; `TonicViewModelTest` failure/background clearing | PASS |
| 7 | Chord estimation 24 triads, harmonic-rich single note no chord, card | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest` chord test; `TonicUiMapperTest`; `TonicViewTest` chord tests | PASS |
| 8 | Start/Stop → now background/foreground lifecycle (stop cancels capture, clears state; foreground restarts; ViewModel clear stops) | `TonicViewModelTest`: `AppActiveChanged false cancels active capture clears state and does not restart while inactive`, `background then foreground cancels and restarts capture repeatedly`, `background then foreground after an error restarts listening and clears the error`, `clearing the ViewModel cancels active capture`; `TonicViewTest`: no Stop action in waiting/detecting | PASS |
| 9 | Failure handling and Retry, CancellationException | `ObserveTonicAnalysisUseCaseTest`; `TonicUiMapperTest`; `TonicViewModelTest` SecurityException/AudioCaptureException/UnknownError + mid-stream failure + Retry; `TonicViewTest` error Retry | PASS |
| 10 | UI quality: Material 3 light/dark, spacing, strings en/ru, content descriptions, 48dp, 1.3x font, previews | `TonicViewTest` + `SettingsViewTest` (resources, dark theme, 1.3x font, content descriptions); `TonicUiMapperTest`; `@Preview` compilation | PASS (ru rendering, 48dp metrics, preview rendering static/design review) |
| 11 | Architecture: single UseCase invoke, pure domain, ViewModel depends on UseCase only, Channel effects, lifecycle collection | `ObserveTonicAnalysisUseCaseTest`; `TonicViewModelTest.state never carries an effect and effects are delivered through the channel`; `TonicModuleTest` | PASS |
| 12 | Tests: UseCase, ViewModel (`MainDispatcherRule`+Turbine), Compose smoke | 76 JVM (23 UseCase + 14 mapper + 39 ViewModel), 23 instrumented (13 TonicView + 7 SettingsView + 1 Koin + 2 MainActivity). No `Thread.sleep`, `runBlocking`, `first()` on infinite flows. | PASS |
| 13 | **Custom task:** listening active automatically in foreground / stopped in background; no Listen/Stop button; header lowercase handwritten wordmark (`tonic`, Caveat SemiBold) + `TonicLogo` + subtitle + gear; normal detecting/waiting fits without scrolling; denied can-ask-again Retry action; settings keeps capture | `TonicViewModelTest` lifecycle/permission/settings tests; `TonicViewTest` wordmark/subtitle/no-action/click-count and no-scroll chord assertions; `MainActivitySmokeTest` header + settings navigation; `AppNavGraph` ON_START/ON_STOP wired (`MainActivitySmokeTest` launch exercises it) | PASS |

## Defects / blockers

- **Production defects:** none found. No failing test required production changes.
- Observation: Compose test rules use v1 `createComposeRule`/`createAndroidComposeRule`, emitting
  deprecation warnings recommending v2 APIs; tests compile and pass with existing API.
- Instrumented method names use underscores (D8 rejects spaces for `minSdk 26`).
- No test dependency was missing; `app/build.gradle.kts` and `gradle/libs.versions.toml` untouched.

## Limitations

- No real microphone capture (emulator `-no-audio`); deterministic synthetic PCM16 mono 48 kHz frames.
- System permission dialog and Android Settings intent are not launched on-device; verified at
  ViewModel/Channel and stateless View level. Real Koin + NavHost navigation and activity lifecycle
  wiring are exercised in `MainActivitySmokeTest`.
- Canvas-drawn tuning-fork logo, gauge pixels, Caveat font glyph rendering and Russian locale rendering
  are not pixel-asserted; `TonicLogo` is intentionally decorative with no semantics.
- No-scroll fit is asserted on the reference emulator viewport (1080x2400 @ 420 dpi, default font scale);
  the 1.3x font-scale test still scrolls to verify the retained scroll fallback.
- No design-token test (`designSystem: null`).
- Test files were authored and executed by test-engineer; production code was not modified.
