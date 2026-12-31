# Review ledger — Tonic

## Basis
- Change set: project `/home/nikita/projects/tonic` — commit `e1f5c0a` (initial commit containing base scaffold, `core/audio`, `core/di/DispatcherModule.kt`, feature `feature/tonic` domain/presentation/ui/di, resources, tests and `.agent-state/Tonic/**`); working tree clean
- Custom task change set: branch `master` @ `7a5a620` + working tree changes moving the A4 reference setting from the main screen into an in-app `NavigationConfig.Settings` destination (`NavigationConfig.kt`, `AppNavGraph.kt`, `TonicUiEvent.kt`, `TonicUiEffect.kt`, `TonicViewModel.kt`, `TonicScreen.kt`, `TonicView.kt`, `SettingsScreen.kt`, `SettingsView.kt`, `values/strings.xml`, `values-ru/strings.xml`, tests, docs)
- Review mode: initial-full → regression recheck (feature); custom task: initial-full → regression after fix
- Acceptance criteria: 12 criteria frozen in `.agent-state/Tonic/contract.md` (single-screen offline note+chord detector; permission flow; note/octave/frequency/cents accuracy; A4 reference 415..466; silence timeout; 24 major/minor triad chords and no chord false positive on single harmonic note; start/stop and mic release; error/retry; Material 3 light/dark + en/ru + accessibility; architecture invariants; tests); custom task supersedes "single-screen" by moving A4 controls to the in-app settings destination while preserving all other criteria
- Out of scope: local persistence/history/settings, network/API/accounts/analytics, recording/playback, chord qualities beyond major/minor triads, polyphonic transcription, MIDI/metronome/instrument presets, tablet/landscape/Wear layouts, localization beyond English/Russian
- UX states: idle, listening, detecting, permissionRequired, permissionDenied, permissionPermanentlyDenied, error, retry, disabled
- Design system: none (`designSystem: null`) — `design-reviewer` skipped
- Data layer: none (`dataSource: none`, `repositoryContract: []`)

## Waivers
| ID | Rule | Reason | Approved by | Date |
|---|---|---|---|---|
| — | — | none | — | — |

## Findings
| ID | Severity | Owner | File:line | Status | Decision | Evidence |
|---|---|---|---|---|---|---|
| CR-1 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/component/TuningGauge.kt:116` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Gauge radius ignores outer tick overhang so top ticks clip at the 150dp Canvas top on wide layouts |
| CR-2 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/TonicScreen.kt:62` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Only ON_RESUME observed; capture not stopped on ON_STOP while ViewModel stays alive in background (system gates background input on API 28+, not on API 26–27) |
| CR-3 | MINOR | test-engineer | `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:268` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Chord-clearing assertion is vacuous (single-sine frames never produce a chord); no test covers triad→silence chord clearing |
| CR-4 | MAJOR | presentation-engineer | `feature/tonic/presentation/ui/SettingsScreen.kt:25-29`, `TonicViewModel.kt:122-132`, `navigation/AppNavGraph.kt:34-42` | fixed | fix in round 1 (custom task) | Buffered `OpenSettingsScreen` effect could duplicate/replay settings navigation on double tap or after Back; fixed with `settingsNavigationPending` guard + `SettingsScreenClosed` reset on dispose + route guard/`launchSingleTop`; verified by tests and regression review |
| CR-5 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:33-74` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Navigation smoke covers open/back/reopen at default 440 Hz but not round-trip of a changed reference across settings → main → settings |
| CR-6 | NIT | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt:1` | deferred | non-blocking; not dispatched (no fix rounds for NIT); backlog | TonicView.kt is 302 lines, over the 300-line composable split signal; no behavioral impact |
| CR-7 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/SettingsScreen.kt:25-29` | deferred | non-blocking; not dispatched (no fix rounds for MINOR); backlog | Pending guard clears only on SettingsScreen disposal after pop transition, so a quick settings-icon tap on re-entered Tonic during that window is ignored |

No architecture findings (`ARCH-###`): arch-reviewer reported 0 ❌ in both feature rounds and both custom-task reviews.
No open `BLOCKER`/`MAJOR` findings.

## Rounds
| Round | Mode | Open blocking | New findings | Outcome |
|---|---|---|---|---|
| 1 | initial-full | 0 | 3 MINOR (CR-1, CR-2, CR-3) | PASS_WITH_NOTES — terminal; MINOR deferred |
| 2 | regression | 0 | 0 | PASS_WITH_NOTES — terminal; previous CR-1..CR-3 re-verified as still open/deferred, 0 regressions, Acceptance PASS |
| custom-1 | initial-full (custom task) | 1 | CR-4 MAJOR, CR-5 MINOR, CR-6 NIT | FAIL — CR-4 routed to presentation-engineer; fix round 1 |
| custom-2 | regression (custom task) | 0 | CR-7 MINOR | PASS_WITH_NOTES — terminal; CR-4 resolved; CR-1..CR-3, CR-5, CR-6, CR-7 deferred; Acceptance PASS |

## Test evidence
- Commands:
  - `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --console=plain`
  - `ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain`
- Result: 69 JVM / 23 instrumented, 0 failures, 0 errors, 0 skipped (EXECUTE, custom task + CR-4 fix)
- Per class: `ObserveTonicAnalysisUseCaseTest` 23, `TonicUiMapperTest` 14, `TonicViewModelTest` 32; `TonicViewTest` 13, `SettingsViewTest` 7, `TonicModuleTest` 1, `MainActivitySmokeTest` 2
- Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36)
- Verified diff: `HEAD` @ `7a5a620` + working tree custom task changes; no production file changed after the test run
- Timestamp: 2026-12-31T12:14:09+03:00
- Token test: N/A (`designSystem: null`)
