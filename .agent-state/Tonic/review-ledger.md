# Review ledger — Tonic

## Basis
- Change set: project `/home/nikita/projects/tonic` — commit `e1f5c0a` (initial commit containing base scaffold, `core/audio`, `core/di/DispatcherModule.kt`, feature `feature/tonic` domain/presentation/ui/di, resources, tests and `.agent-state/Tonic/**`); working tree clean
- Review mode: initial-full → regression recheck
- Acceptance criteria: 12 criteria frozen in `.agent-state/Tonic/contract.md` (single-screen offline note+chord detector; permission flow; note/octave/frequency/cents accuracy; A4 reference 415..466; silence timeout; 24 major/minor triad chords and no chord false positive on single harmonic note; start/stop and mic release; error/retry; Material 3 light/dark + en/ru + accessibility; architecture invariants; tests)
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

No architecture findings (`ARCH-###`): arch-reviewer reported 0 ❌.
No `BLOCKER`/`MAJOR` findings.

## Rounds
| Round | Mode | Open blocking | New findings | Outcome |
|---|---|---|---|---|
| 1 | initial-full | 0 | 3 MINOR (CR-1, CR-2, CR-3) | PASS_WITH_NOTES — terminal; MINOR deferred |
| 2 | regression | 0 | 0 | PASS_WITH_NOTES — terminal; previous CR-1..CR-3 re-verified as still open/deferred, 0 regressions, Acceptance PASS |

## Test evidence
- Commands:
  - `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --console=plain`
  - `ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:connectedDebugAndroidTest --console=plain`
- Result: 64 JVM / 16 instrumented, 0 failures, 0 errors, 0 skipped (EXECUTE)
- Device: `emulator-5554` AVD `Medium_Phone_API_36.0`, Android 16 (API 36)
- Verified diff: `HEAD` (tree clean; commit `e1f5c0a` contains all feature/test/report files)
- Timestamp: 2026-12-30T13:43:41+03:00
- Token test: N/A (`designSystem: null`)
