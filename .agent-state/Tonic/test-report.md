# Test report — Tonic

Mode: EXECUTE

Files:
- `app/src/test/java/com/tonic/app/core/testing/MainDispatcherRule.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/SyntheticAudio.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/mapper/TonicUiMapperTest.kt`
- `app/src/test/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModelTest.kt`
- `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt`
- `app/src/androidTest/java/com/tonic/app/feature/tonic/di/TonicModuleTest.kt`
- `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt`

Verified change set: no git repository in `/home/nikita/projects/tonic`; verified by file inventory —
only test source files under `app/src/test/**` and `app/src/androidTest/**` plus this report were
created. No production source, Gradle build file, contract, registry or review ledger was modified.
No test-only dependency was added.

## Commands and results

JVM unit tests:
```
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --console=plain
```
Result: BUILD SUCCESSFUL — **64 tests, 0 failures, 0 errors, 0 skipped**
- `com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCaseTest` — 23 tests, 0 failures, 0 errors, 0 skipped (0.78 s)
- `com.tonic.app.feature.tonic.presentation.mapper.TonicUiMapperTest` — 14 tests, 0 failures, 0 errors, 0 skipped
- `com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModelTest` — 27 tests, 0 failures, 0 errors, 0 skipped

Instrumented tests:
```
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain
```
Result: BUILD SUCCESSFUL — **16 tests, 0 failures, 0 errors, 0 skipped**
- Device: `emulator-5554` — AVD `Medium_Phone_API_36.0(AVD) - 16`, Android 16 (API 36), 1080x2400 @ 420 dpi, locale en-US
- `TonicViewTest` — 14 tests, 0 failures (stateless `TonicView` states under `AppTheme`)
- `TonicModuleTest` — 1 test, 0 failures (`dispatcherModule` + `tonicModule` resolve in `koinApplication`)
- `MainActivitySmokeTest` — 1 test, 0 failures (Koin startup + `AppNavGraph` + `TonicScreen` render)

Token test: N/A (contract `designSystem: null`; no design system tokens in project).

Result: 64 JVM tests / 16 instrumented tests / 0 failures / 0 errors / 0 skipped
Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36)

Timestamp: 2026-12-30T13:43:41+03:00

## Acceptance criteria → tests

| # | Acceptance criterion (contract.md) | Test class / method(s) | Result |
|---|---|---|---|
| 1 | Single-screen Compose offline app; no data layer/repository; `AudioFrameSource` output port; pure-Kotlin DSP in domain | `MainActivitySmokeTest.app_starts_with_koin_navigation_and_tonic_screen_rendered`; `TonicModuleTest.tonic_module_and_dispatcher_module_resolve_all_bindings`; `ObserveTonicAnalysisUseCaseTest` (all via `AudioFrameSource` fake); `TonicViewTest` states | PASS |
| 2 | Microphone permission flow: Listen without RECORD_AUDIO emits permission effect; grant auto-starts; denial explanation; permanent denial Open settings; return from settings/recreate allows listening; ViewModel owns permission state; Screen syncs system state | `TonicViewModelTest`: `StartClicked with UNKNOWN permission emits RequestMicrophonePermission once`, `StartClicked while DENIED_CAN_ASK_AGAIN requests permission again`, `PermissionResult granted sets GRANTED and auto starts listening`, `PermissionResult denied with canAskAgain true sets DENIED_CAN_ASK_AGAIN`, `PermissionResult denied with canAskAgain false sets DENIED_PERMANENTLY`, `StartClicked in DENIED_PERMANENTLY emits OpenAppSettings`, `OpenSettingsClicked emits OpenAppSettings effect`, `PermissionStateChecked true sets GRANTED without auto starting`, `PermissionStateChecked false revokes GRANTED and leaves other states unchanged`, `PermissionStateChecked true after settings grant clears PermissionDenied error`; `TonicViewTest`: idle/permission denied/permanently denied tests (Listen, Open settings → `OpenSettingsClicked`, explanation) | PASS |
| 3 | Clean equal-tempered tones E2 (82.41 Hz) .. C6 (1046.50 Hz) at A4=440 detected with correct note/octave, frequency and cents within ±10 ct; 440→A4 0 ct, 329.63→E4, 82.41→E2 | `ObserveTonicAnalysisUseCaseTest`: `440 Hz tone is detected as A4 with zero cents` (≤2 ct), `329_63 Hz tone is detected as E4`, `82_41 Hz tone is detected as E2`, `clean equal tempered tones from E2 to C6 are detected with accurate cents` (12 notes, ±10 ct), `sharp notes are detected with sharp spelling` (F#, C#, D#, G#, A#) | PASS |
| 4 | Note display: large note name/octave, frequency, cents, tuning gauge -50..+50 centered within ±5 ct, input-level indicator; stable note only (jitter suppressed) | `ObserveTonicAnalysisUseCaseTest`: `440 Hz tone...` / `clean equal tempered tones...` (first frame has no note, second frame stable); `TonicUiMapperTest`: `toNoteUi formats...`, `...in tune... exactly 5 cents...`, `...clamps cents...`, `inputLevelPercent rounds and clamps`; `TonicViewTest`: `detecting state renders note frequency cents gauge and chord details` (note, octave, "440.0 Hz", "0 ct", "In tune", gauge contentDescription, input level 42%), `...out of tune sharp note negative cents...` (F#3, "185.0 Hz", "-14 ct", "Out of tune", gauge contentDescription), `waiting state...` (empty gauge description) | PASS (gauge needle is Canvas-drawn: state logic and semantics description tested; pixel needle position not asserted) |
| 5 | A4 reference default 440; ±1 steps within 415..466; cents/note recalculated; active stream restarts seamlessly while listening; controls disabled at bounds | `ObserveTonicAnalysisUseCaseTest`: `same 440 Hz tone changes cents and note with different A4 references` (440→A4 0 ct, 442→A4 −7.85 ct, 415→A#4 +1.28 ct, 466→G#4 +0.61 ct), `non finite reference falls back to 440 Hz`; `TonicViewModelTest`: `reference steps clamp to 415 and 466 and flags reflect the bounds`, `reference step while idle does not start capture`, `reference step while listening restarts stream with new reference and stays listening` (restart clears note, 2 collections, 1 active, 440 Hz at A4=442 → −8 ct), `reference step at bound while listening does not restart capture`; `TonicUiMapperTest.reference bounds drive canIncrease and canDecrease flags`; `TonicViewTest`: `A4 stepper shows reference value and forwards increase and decrease events`, `...disables decrease at 415...`, `...disables increase at 466...` | PASS |
| 6 | Silence/noise/transient clears stale note within 1.0 s; waiting state instead of stale note; chord cleared; no NaN/Infinity in UiState; inputLevel 0..1 | `ObserveTonicAnalysisUseCaseTest`: `silence clears a stable note within one second` (clears at 512 ms), `noise clears a stable note within one second and never emits non finite values`, `single transient frame does not produce a stable note`, `empty source completes without emitting`; every test asserts finite values and ranges via `assertSanitized`; `TonicUiMapperTest.toNoteUi sanitizes non finite and out of range values`, `toChordUi sanitizes...`, `sanitizeInputLevel clamps and replaces non finite values`; `TonicViewTest` waiting state shows waiting hint / "No chord detected"; `TonicViewModelTest` stop/failure tests clear note/chord/inputLevel | PASS |
| 7 | Chord estimation: 24 major/minor triads roots C..B; A3+C4+E4→Am, C4+E4+G4→C, E3+G3+B3→Em within 2 s; single harmonic-rich note not a chord; chord card shows symbol/quality/confidence and "no chord" state | `ObserveTonicAnalysisUseCaseTest`: `A3 C4 E4 triad is detected as A minor within two frames`, `C4 E4 G4 triad is detected as C major within two frames`, `E3 G3 B3 triad is detected as E minor within two frames`, `additional triads Dm F G F sharp minor and B major are detected`, `all 24 major and minor triads from C to B are detected within two frames`, `harmonic rich single note keeps chord null while note is detected`; `TonicViewModelTest.chord frames update chord state with symbol quality and confidence`; `TonicUiMapperTest` chord mapping/sanitization; `TonicViewTest`: `detecting state renders note...chord details` (Am + Minor + Confidence 84%), `...major chord shows major quality`, `waiting state...` ("No chord detected") | PASS |
| 8 | Start/Stop: Stop cancels, releases mic, clears note/chord/level, returns idle; leaving screen/clearing ViewModel stops capture; restarting works repeatedly | `TonicViewModelTest`: `StopClicked cancels capture clears state and starting again works repeatedly` (active collectors 0 after stop, restart reopens collection), `StopClicked clears a previous failure and returns idle`, `clearing the ViewModel cancels active capture` (ViewModelStore.clear → active collectors 0); `TonicViewTest`: `idle state...` Listen→StartClicked, `waiting state...` Stop→StopClicked | PASS (cancellation verified against fake `AudioFrameSource` collector; real `AudioRecord` release belongs to scaffold `AndroidAudioFrameSource` and was not exercised on `-no-audio` emulator) |
| 9 | Failure handling: SecurityException→permission error; AudioCaptureException / unexpected→friendly error; listening stops; Retry restarts; CancellationException rethrown never shown | `ObserveTonicAnalysisUseCaseTest`: `SecurityException maps to PermissionDenied failure`, `AudioCaptureException maps to AudioUnavailable failure`, `RuntimeException maps to UnknownError carrying the cause`, `mid stream failure emits a failure result after earlier successes`, `CancellationException from source is rethrown and not wrapped in Result`; `TonicUiMapperTest.toUiText maps each TonicError to its localized resource`; `TonicViewModelTest`: `PermissionDenied failure stops listening clears state and Retry requests permission`, `AudioUnavailable failure stops listening and Retry restarts clearing the error`, `UnknownError failure stops listening and Retry restarts clearing the error`, `RetryClicked with DENIED_PERMANENTLY emits OpenAppSettings`, `RetryClicked with UNKNOWN permission emits RequestMicrophonePermission`, `failure clears a previously detected note chord and input level`; `TonicViewTest.error state shows message and Retry forwards RetryClicked` | PASS |
| 10 | UI quality: Material 3 light/dark, spacing from core Spacing, no hardcoded user strings, en + ru resources, content descriptions, touch targets ≥48dp, usable at font scale 1.3x, light+dark previews | `TonicViewTest` assertions resolve all user-visible text via string resources (no hardcoded strings in test expectations), `dark theme renders detecting state`, `view remains usable at 1_3x font scale`, gauge/input level content descriptions asserted; `TonicUiMapperTest` error mapping to resource IDs | PASS (automated coverage for en strings, dark theme, font scale 1.3x, content descriptions; ru locale rendering, 48dp touch-target measurement, `@Preview` compilation are static/design-review checks not asserted by these tests) |
| 11 | Architecture: one public `suspend operator fun invoke(Flow<Result<TonicAnalysis>>)`; maps failures; never throws except CancellationException; pure-Kotlin domain; ViewModel depends only on UseCase; `@Immutable` state; Channel effects; `collectAsStateWithLifecycle()` | `ObserveTonicAnalysisUseCaseTest` invokes only `operator fun invoke` and verifies emission/error/cancellation semantics; `TonicViewModelTest.state never carries an effect and effects are delivered through the channel`; `TonicViewModelTest` constructs ViewModel with only `ObserveTonicAnalysisUseCase`; `TonicModuleTest` wiring | PASS (source-level import/immutability/collect rules verified by compile + review; static checks belong arch-reviewer) |
| 12 | Tests: UseCase scenario tests, ViewModel tests with `MainDispatcherRule` + Turbine, Compose smoke test for `TonicView` states | All files listed above: 64 JVM tests (23 UseCase/DSP + 27 ViewModel + 14 mapper/state), 16 instrumented tests (14 `TonicView` Compose states + Koin module + MainActivity smoke). No `Thread.sleep`, `runBlocking`, or `first()` on infinite flows. | PASS |

## Defects / blockers

- **Production defects:** none found. No failing test required production changes.
- Test-side adjustments made during authoring (not production defects):
  1. `ObserveTonicAnalysisUseCaseTest` originally used `assertSame` for the `UnknownError.throwable`
     identity. Kotlin coroutines copies exceptions across dispatcher boundaries
     (stack-trace recovery), so the wrapped `IllegalStateException` is an equal copy, not the same
     instance. The test now asserts the wrapped cause type and message; production mapping in
     `ObserveTonicAnalysisUseCase.kt:47-51` is correct.
  2. Instrumented test method names were changed from spaces to underscores because D8 rejects
     space characters in method names for `minSdk 26` (DEX version < 040).
  3. The idle-state permission hint sits below the fold at 1080x2400; the test scrolls to it before
     asserting it is displayed.
- No test dependency was missing; `app/build.gradle.kts` and `gradle/libs.versions.toml` untouched.

## Limitations

- No real microphone capture: emulator was started with `-no-audio`; audio analysis is exercised
  with deterministic synthetic PCM16 mono 48 kHz / 8192-sample frames (equal-tempered sines, triads,
  harmonic-rich note, silence, seeded white noise).
- System permission dialog and Settings intent are not launched on-device in tests (to avoid OS
  dialogs and app-settings navigation); permission request/settings effects are verified at the
  ViewModel/Channel level and the stateless View, plus a real `MainActivity` + Koin + navigation
  smoke test. Screen-level lifecycle permission sync is wired by presentation code and not
  instrumented separately.
- `TuningGauge` needle pixel position is drawn on a Canvas; tests assert the derived state
  (`cents`, `isInTune`, gauge `contentDescription`) rather than pixels.
- Russian locale rendering, 48dp touch-target measurement and `@Preview` functions are not
  asserted by automated tests.
- No design-token test (`designSystem: null`).
- No git repository exists in `/home/nikita/projects/tonic`, so the change set is documented by
  file list rather than `git diff --stat` / branch@commit.
- Test files were authored and executed by test-engineer; production code was not modified.
