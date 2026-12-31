# Code review report — Tonic

Mode: full-feature
Review mode: regression
Verdict: PASS_WITH_NOTES

## Summary
0 blocker, 0 major, 3 minor, 0 nit.

Test report: **EXECUTE** with real result — 64 JVM unit tests and 16 instrumented tests passed on `emulator-5554` (AVD `Medium_Phone_API_36.0`, Android 16 / API 36), 0 failures, 0 errors, 0 skipped, per `.agent-state/Tonic/test-report.md` (timestamp 2026-12-30T13:43:41+03:00). No production source, Gradle file, or test file changed after the test run; the working tree is clean at commit `e1f5c0a` and no diff exists since round 1. Review basis: `.agent-state/Tonic/contract.md` (frozen), `.agent-state/Tonic/review-ledger.md`, and the focused re-read of the feature tree, shared wiring (`App.kt`, `AppNavGraph.kt`, `TonicModule.kt`) and tests. Regression-mode cap applies (max 2 MINOR, 0 NIT); no new findings were raised and no scope was expanded.

## Findings
| ID | Severity | Owner | File:line | Problem | Scenario | Confidence | Fix direction |
|----|----------|-------|-----------|---------|----------|------------|---------------|
| CR-1 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/component/TuningGauge.kt:116` | Status: **still open** (deferred, non-blocking). Gauge radius ignores the outer tick extent, so the top ticks are drawn outside the 150dp `Canvas` and clipped on wide layouts. Confirmed at line 116: `val tickOuterRadius = radius + strokeWidth / 2f + 3.dp.toPx()`; `radius` is capped at `size.height - bottomPadding - strokeWidth/2f` (lines 85-88). | On a 411dp-wide phone (the tested API 36 AVD), the gauge content width is ~331dp, so `radius` hits the height cap `135dp`; `center.y` is `140dp` and `tickOuterRadius` is `135 + 5 + 3 = 143dp`, placing the 0-cent major tick and adjacent ticks at `y = -3dp`, clipped by the Canvas top edge. | high | Include the tick overhang (`strokeWidth/2 + tick length + gap`) in the height-bound radius or add top inset/height so all ticks stay inside the Canvas. |
| CR-2 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicScreen.kt:62` | Status: **still open** (deferred, non-blocking). Only `ON_RESUME` is observed; no `ON_STOP` handling stops capture, and the collection lives in `viewModelScope`, so microphone capture continues while the screen is backgrounded. Confirmed at lines 62-66: the `LifecycleEventObserver` only calls `syncPermissionState()` on `ON_RESUME`. | Start listening and press Home: the screen leaves `RESUMED` but stays composed, no stop event is sent, and `TonicViewModel.kt:160` keeps collecting `AudioFrameSource`; on API 26–27 `AudioRecord` continues capturing/analyzing in the background (on API 28+ the system gates background input) instead of stopping capture when the screen is left, contrary to criterion 8. | medium | Stop capture when the lifecycle leaves the foreground (e.g., send `StopClicked` on `ON_STOP`, accounting for configuration changes so rotation does not drop listening). |
| CR-3 | MINOR | test-engineer | `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:268` | Status: **still open** (deferred, non-blocking). The chord-clearing assertion is vacuous: the test feeds single-sine frames that never produce a chord, so it cannot fail if a detected chord is never cleared. Confirmed at line 268 (`assertTrue(analyses.drop(2).all { it.chord == null })`) within the `silence clears a stable note within one second` test, whose frames are `sineFrame(440.0)` x2 followed by `silenceFrame()` x4 (lines 250-257) — none can produce a chord. | If `TonicAudioAnalyzer.updateChord` were changed to latch a detected chord instead of clearing it when the candidate becomes `null`, all existing tests still pass; no test emits triad frames (chord detected) followed by silence/noise and asserts `chord == null` (criterion 6 requires the chord to clear). | high | Add a use-case test that emits at least two triad frames until a chord is reported, then silence/noise frames, and asserts the chord returns to `null` within the hold timeout. |

## Routed fixes
- domain-engineer: 0 blocker, 0 major
- data-engineer: 0 blocker, 0 major (N/A — `dataSource: none`)
- presentation-engineer: 0 blocker, 0 major (0 minor routed — CR-1, CR-2 remain deferred/non-blocking)
- di-engineer: 0 blocker, 0 major
- test-engineer: 0 blocker, 0 major (0 minor routed — CR-3 remains deferred/non-blocking)
- orchestrator: 0 blocker, 0 major

## Regression review
Previous findings: 0 resolved / 3 still open / 0 regressed.
New findings: 0.

### Previous-findings status
| ID | Severity | Owner | File:line | Status | Ledger decision | Blocks completion |
|----|----------|-------|-----------|--------|-----------------|-------------------|
| CR-1 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/component/TuningGauge.kt:116` | still open | deferred (non-blocking; no fix round for MINOR) | No |
| CR-2 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/TonicScreen.kt:62` | still open | deferred (non-blocking; no fix round for MINOR) | No |
| CR-3 | MINOR | test-engineer | `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:268` | still open | deferred (non-blocking; no fix round for MINOR) | No |

No code changed since the `initial-full` verdict (`PASS_WITH_NOTES`, 0 BLOCKER / 0 MAJOR); per `rules-review.md` §6.1 and `review-ledger.md`, the ledger verdict is returned unchanged. The three deferred `MINOR` findings are re-verified against the current code at their cited lines and remain accurate. `PASS_WITH_NOTES` is terminal; remaining items stay accepted/deferred in the ledger and do not trigger another round.
