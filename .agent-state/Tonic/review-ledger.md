# Review ledger — Tonic

## Basis
- Change set: project `/home/nikita/projects/tonic` — commit `e1f5c0a` (initial commit containing base scaffold, `core/audio`, `core/di/DispatcherModule.kt`, feature `feature/tonic` domain/presentation/ui/di, resources, tests and `.agent-state/Tonic/**`); working tree clean
- Latest custom task change set: `master @ a1caf45` ("Listening mode when applications are active", includes user subtitle removal + `TonicUiState` KDoc) + working tree fixes: opaque backgrounds on `TonicView.kt`/`SettingsView.kt`, explicit 300 ms slide transitions and predictive-back pop transitions in `AppNavGraph.kt` (`predictivePopEnterTransition`/`predictivePopExitTransition` always `SlideDirection.End`, matching regular pop, independent of swipe direction), guarded `onNavigateBack` pop; `TuningGauge.kt` radius reserves top tick overhang; `TonicViewModel.kt` clears `lastError`/`error` on `GRANTED → denied`; ARCH-001 test split (`TonicViewModelTest.kt` 582 lines/23 tests, `TonicViewModelLifecycleTest.kt` 484 lines/17 tests, `ControllableAudioFrameSource.kt`, `TonicViewModelTestSupport.kt`), test additions (`ObserveTonicAnalysisUseCaseTest.kt` triad→silence 24 tests, `MainActivitySmokeTest.kt` A4 round-trip + lifecycle observer 3 tests), docs
- Review mode: initial-full → regression recheck (feature); custom tasks: initial-full → regression after fix; latest custom task (always-End predictive pop) reviewed by regression `arch-reviewer` (PASS) and regression `code-reviewer` (PASS_WITH_NOTES), no blocking findings
- Acceptance criteria: 12 criteria frozen in `.agent-state/Tonic/contract.md` (single-screen offline note+chord detector; permission flow; note/octave/frequency/cents accuracy; A4 reference 415..466; silence timeout; 24 major/minor triad chords and no chord false positive on single harmonic note; start/stop and mic release; error/retry; Material 3 light/dark + en/ru + accessibility; architecture invariants; tests); custom task supersedes "single-screen" by moving A4 controls to the in-app settings destination while preserving all other criteria
- Out of scope: local persistence/history/settings, network/API/accounts/analytics, recording/playback, chord qualities beyond major/minor triads, polyphonic transcription, MIDI/metronome/instrument presets, tablet/landscape/Wear layouts, localization beyond English/Russian
- UX states: idle, listening, detecting, permissionRequired, permissionDenied, permissionPermanentlyDenied, error, retry, disabled
- Custom-task supersessions: Listen/Stop button removed (always-listening foreground lifecycle, stop on `ON_STOP`); A4 reference lives in Settings; main header has lowercase handwritten `tonic` wordmark + `TonicLogo` with **no subtitle**
- Design system: none (`designSystem: null`) — `design-reviewer` skipped
- Data layer: none (`dataSource: none`, `repositoryContract: []`)

## Waivers
| ID | Rule | Reason | Approved by | Date |
|---|---|---|---|---|
| — | — | none | — | — |

## Findings
| ID | Severity | Owner | File:line | Status | Decision | Evidence |
|---|---|---|---|---|---|---|
| CR-1 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/component/TuningGauge.kt:85-93` | fixed | fixed in MINOR-cleanup round on user request ("unambiguous correct approach") | Radius reserves `topTickOverhang = tickGap + majorTickStrokeHalf`; top tick cap lands at `y = 0`; regression architecture/code reviews confirmed |
| CR-2 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/TonicScreen.kt:62` | fixed | resolved by always-listening lifecycle task (`ON_STOP` → `AppActiveChanged(false)` → `stopListening()`/`cancelCapture()`) | `AppNavGraph.kt:65-84`, `TonicViewModel.kt:66-82`, `TonicViewModelLifecycleTest.kt` background cancel/no-restart/repeated lifecycle tests; latest regression reviews confirmed |
| CR-3 | MINOR | test-engineer | `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:432-452` | fixed | fixed in MINOR-cleanup round on user request | Added non-vacuous `detected triad chord is cleared by silence frames` (C major on frame 1, null from first silence frame); removed vacuous sine-only assertion; 24 UseCase tests |
| CR-4 | MAJOR | presentation-engineer | `feature/tonic/presentation/ui/SettingsScreen.kt:25-29`, `TonicViewModel.kt:161-168`, `navigation/AppNavGraph.kt:130-138` | fixed | fix in round 1 (custom task); no regression in latest regression reviews | Buffered `OpenSettingsScreen` effect could duplicate/replay settings navigation on double tap or after Back; fixed with `settingsNavigationPending` guard + `SettingsScreenClosed` reset on dispose + route guard/`launchSingleTop`; verified by tests and regression reviews |
| CR-5 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:104-131` | fixed | fixed in MINOR-cleanup round on user request | Smoke flow extended: 440 → increase to 441 → back to main → reopen Settings → 441 persists across shared activity-scoped ViewModel |
| CR-6 | NIT | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt:1` | fixed | resolved while removing Listen/Stop button and redesigning header | TonicView.kt is now 243 lines (< 300 composable split signal); regression review confirmed |
| CR-7 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/SettingsScreen.kt:25-29` | deferred | non-blocking; left deferred in MINOR-cleanup round (no unambiguous correct approach without navigation-event architectural change) | Pending guard clears only on SettingsScreen disposal after pop transition (300 ms slide), so a quick settings-icon tap on re-entered Tonic during that window is ignored |
| CR-8 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/viewmodel/TonicViewModel.kt:130-143` | fixed | fixed in MINOR-cleanup round on user request | `onPermissionStateChecked(granted=false)` from `GRANTED` now clears `lastError = null` and state `error = null` even when capture already stopped; `TonicViewModelLifecycleTest.kt:272-317` covers stale error clearing + clean re-grant/restart |
| CR-9 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:134-155`; `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt:65-84` | fixed | fixed in MINOR-cleanup round on user request | Added instrumented `lifecycle_observer_stops_capture_on_stop_and_restarts_it_on_resume`: real `ActivityScenario` CREATED↔RESUMED asserts shared ViewModel `isListening` true→false→true through `AppNavGraph` observer wiring |
| CR-10 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt:38-61`; `SettingsViewTest.kt:33-65`; `TonicView.kt:65`; `SettingsView.kt:51` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Opaque root backgrounds and explicit `NavHost` slide transitions are not pixel/behavior asserted; removing the fix would not fail tests (disclosed in test report limitations) |
| CR-11 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt:144-150` | fixed | fixed in MINOR-cleanup round on user request | `onNavigateBack` now guards `popBackStack()` behind `currentDestination?.hasRoute<NavigationConfig.Settings>() == true`; rapid double-back false branch not directly driven (disclosed) |
| CR-12 | NIT | presentation-engineer | `.agent-state/Tonic/class-registry.presentation.md:110-114` | fixed | docs-only stale build notes corrected in this round | Removed outdated notes about missing `isActive` import and `compileSdk = 36`; registry now points to current `compileSdk 37.2` state |
| CR-13 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt:87-98` | accepted | closed by explicit user product decision: pop transition always goes left-to-right toward `SlideDirection.End` regardless of swipe direction (Tonic below Settings in back stack); edge/RTL helper removed; user decision supersedes finger-following behavior | `AppNavGraph.kt:87-98` predictive pop enter/exit use `SlideDirection.End` + `tween(300)` identical to regular pop; `predictiveSlideDirection`/`NavigationEvent`/`LocalLayoutDirection` removed; regression architecture/code reviews confirmed |
| CR-14 | MINOR | orchestrator | `README.md:77`, `:80`, `:141-146` | fixed | docs-only stale test counts (76/23) and stale deferred list in README corrected after code review | README now states 78 JVM / 24 instrumented tests and deferred CR-7/CR-10, with resolved/closed items summarized |

Architecture finding **ARCH-001** (test-engineer, `TonicViewModelTest.kt` 1081 lines > 1000-line hard limit) was raised by the first custom-task architecture review and **fixed** by splitting into `TonicViewModelTest.kt` (582 lines/23 tests) + `TonicViewModelLifecycleTest.kt` (484 lines/17 tests after CR-8) + `ControllableAudioFrameSource.kt` (58) + `TonicViewModelTestSupport.kt` (58), preserving all 39 ViewModel tests. Latest regression architecture review: **35 ✅ / 0 ❌ / 19 N/A**, ARCH-001 resolved, 0 new findings.
No open `BLOCKER`/`MAJOR` findings.

## Rounds
| Round | Mode | Open blocking | New findings | Outcome |
|---|---|---|---|---|
| 1 | initial-full | 0 | 3 MINOR (CR-1, CR-2, CR-3) | PASS_WITH_NOTES — terminal; MINOR deferred |
| 2 | regression | 0 | 0 | PASS_WITH_NOTES — terminal; previous CR-1..CR-3 re-verified as still open/deferred, 0 regressions, Acceptance PASS |
| custom-1 | initial-full (custom task) | 1 | CR-4 MAJOR, CR-5 MINOR, CR-6 NIT | FAIL — CR-4 routed to presentation-engineer; fix round 1 |
| custom-2 | regression (custom task) | 0 | CR-7 MINOR | PASS_WITH_NOTES — terminal; CR-4 resolved; CR-1..CR-3, CR-5, CR-6, CR-7 deferred; Acceptance PASS |
| custom-3 | initial-full (always-listening + branding custom task) | 1 | ARCH-001 ❌ (test file > 1000 lines); CR-2/CR-6 resolved | FAIL — ARCH-001 routed to test-engineer; code review attempt hit provider usage limit |
| custom-4 | regression (custom task: subtitle removal + swipe-back overlay fix + ARCH-001 split) | 0 | 0 | PASS — arch-reviewer 35 ✅ / 0 ❌ / 19 N/A; ARCH-001 resolved; CR-2/CR-6 resolved no regression; Acceptance PASS |
| custom-5 | initial-full code review of custom-3/4 change set | 0 | CR-8..CR-11 MINOR, CR-12 NIT | PASS_WITH_NOTES — terminal; no BLOCKER/MAJOR; MINOR/NIT deferred except docs NIT CR-12 fixed; CR-4 no regression |
| custom-6 | regression architecture (predictive-back transition alignment) | 0 | 0 | PASS — 35 ✅ / 0 ❌ / 19 N/A; ARCH-001 resolved; CR-2/CR-4/CR-6/CR-12 verified; Acceptance PASS |
| custom-7 | regression code review (predictive-back transition alignment) | 0 | CR-13 MINOR | PASS_WITH_NOTES — terminal; 4 resolved / 8 open deferred / 0 regressed; CR-13 deferred; no BLOCKER/MAJOR |
| custom-8 | regression architecture (MINOR cleanup: CR-1/3/5/8/9/11/13) | 0 | 0 | PASS — 35 ✅ / 0 ❌ / 19 N/A; 11 findings resolved/fixed, CR-7/CR-10 deferred, 0 new ARCH findings, Acceptance PASS |
| custom-9 | regression code review (MINOR cleanup: CR-1/3/5/8/9/11/13) | 0 | 0 | PASS_WITH_NOTES — terminal; 11 resolved / 2 open deferred (CR-7, CR-10) / 0 regressed; 0 new findings; no BLOCKER/MAJOR |
| custom-10 | regression architecture (predictive pop always SlideDirection.End) | 0 | 0 | PASS — 35 ✅ / 0 ❌ / 19 N/A; CR-13 closed by user decision; CR-7/CR-10 deferred; 0 new ARCH findings; Acceptance PASS |
| custom-11 | regression code review (predictive pop always SlideDirection.End) | 0 | CR-14 MINOR (docs) | PASS_WITH_NOTES — terminal; 11 resolved/closed / 2 deferred / 0 regressed; CR-14 README docs fixed after review; no BLOCKER/MAJOR |

## Test evidence
- Commands:
  - `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --rerun-tasks --console=plain`
  - `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:installDebug --console=plain` + `adb -s emulator-5554 shell pm grant com.tonic.app android.permission.RECORD_AUDIO`
  - `ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain`
- Result: **78 JVM / 24 instrumented, 0 failures, 0 errors, 0 skipped** (EXECUTE, latest custom task: predictive pop always `SlideDirection.End` + previous MINOR cleanup/swipe-back/ARCH-001 work)
- Per class: `ObserveTonicAnalysisUseCaseTest` 24, `TonicUiMapperTest` 14, `TonicViewModelTest` 23, `TonicViewModelLifecycleTest` 17; `TonicViewTest` 13, `SettingsViewTest` 7, `TonicModuleTest` 1, `MainActivitySmokeTest` 3
- Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36)
- Verified diff: `master @ a1caf45` + working tree fixes (opaque backgrounds + slide transitions + predictive pop always `SlideDirection.End` independent of swipe direction + CR-1/3/5/8/9/11 fixes/tests + test split/docs); no production file changed after the test run (only README docs corrected afterwards)
- Timestamp: 2027-01-02T13:29:02+03:00
- Token test: N/A (`designSystem: null`)
