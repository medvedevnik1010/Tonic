# Code review report — Tonic (custom-task regression: always-`End` predictive-pop transition)

Mode: custom-task
Review mode: regression
Verdict: PASS_WITH_NOTES

## Summary
0 blocker, 0 major, 1 new minor (CR-14, docs-only, fixed after review), 0 nit. Previous findings: 11 resolved/closed (CR-1, CR-2, CR-3, CR-4, CR-5, CR-6, CR-8, CR-9, CR-11, CR-12; CR-13 closed as superseded by explicit user product decision), 2 still open deferred (CR-7, CR-10), 0 regressed; ARCH-001 remains resolved. New findings: CR-14 only (README stale test counts/stale deferred list — corrected after review).

Regression delta reviewed: `app/src/main/java/com/tonic/app/navigation/AppNavGraph.kt` — removed private `predictiveSlideDirection`, `NavigationEvent`/`LocalLayoutDirection`/`LayoutDirection` imports and `layoutDirection`; `predictivePopEnterTransition`/`predictivePopExitTransition` now unconditionally use `slideIntoContainer`/`slideOutOfContainer(SlideDirection.End, tween(300))` identical to `popEnterTransition`/`popExitTransition`. Docs touched: `README.md`, `.agent-state/Tonic/class-registry.presentation.md`. Direct boundaries read: `NavigationConfig.kt`, `TonicScreen.kt`, `SettingsScreen.kt`, `TonicView.kt`, `SettingsView.kt`, `TonicViewModel.kt`, `TuningGauge.kt`, `MainActivitySmokeTest.kt`, test tree counts, `test-report.md`, `review-ledger.md`, prior `code-review-report.md`.

Correctness review of the delta:
- **Both pop directions are physically consistent with the user's decision:** `predictivePopExitTransition` = `slideOutOfContainer(towards = End)` — current destination (Settings) exits toward End (right in LTR); `predictivePopEnterTransition` = `slideIntoContainer(towards = End)` — previous destination (Tonic) enters from Start (left) moving toward End. Identical direction and `tween(300)` to regular `popEnterTransition`/`popExitTransition` (`AppNavGraph.kt:73-98`), independent of `swipeEdge`. In supported locales (en/ru, both LTR) this is left-to-right; RTL mirrors to End-left layout direction, matching the regular pop transitions and `SlideDirection.End` semantics — no defect.
- **Dead code/imports removed cleanly:** `AppNavGraph.kt` imports (lines 3-19) are all used; no `NavigationEvent`, `LocalLayoutDirection`, `LayoutDirection`, `predictiveSlideDirection`, `swipeEdge`, or `layoutDirection` remains in any production or test source (grep: only historical mentions in `.agent-state` docs/ledger/report).
- **No regressions in previously fixed code:** `TuningGauge.kt:85-94` tick-overhang radius intact; `TonicViewModel.kt:130-143` `GRANTED → denied` error/lastError clear intact; `SettingsScreen.kt:25-29` `SettingsScreenClosed` reset intact; `TonicView.kt:65` / `SettingsView.kt:51` opaque backgrounds intact; guarded `onOpenSettings` (`AppNavGraph.kt:103-111`) and guarded `onNavigateBack` (`:117-123`) intact; `AppNavGraph.kt:36-55` lifecycle observer intact.
- **Docs:** `class-registry.presentation.md:24`, `README.md:29`, `README.md:132` accurately describe the uniform `SlideDirection.End` predictive pop. `README.md` initially carried stale test counts and deferred-findings list (CR-14); corrected after review to 78 JVM / 24 instrumented and deferred CR-7/CR-10.

## Findings
| ID | Severity | Owner | File:line | Problem | Scenario | Confidence | Fix direction | Status |
|----|----------|-------|-----------|---------|----------|------------|---------------|--------|
| CR-1 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/component/TuningGauge.kt:85-94` | Outer gauge ticks could clip at the top of the 150dp Canvas | Height-limited radius; top tick cap extended above `y = 0` | high | Radius reserves `tickGap + majorTickStrokeHalf` (applied) | resolved |
| CR-2 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/TonicScreen.kt:62` | Capture was not stopped on `ON_STOP` | App backgrounded while listening left capture running | high | `ON_STOP` → `AppActiveChanged(false)` → `stopListening()` (applied earlier) | resolved |
| CR-3 | MINOR | test-engineer | `app/src/test/java/com/tonic/app/feature/tonic/domain/usecase/ObserveTonicAnalysisUseCaseTest.kt:432-452` | Chord-clearing assertion was vacuous; no triad→silence chord-clearing test | Sine-only silence test never produced a chord | high | Add triad→silence test asserting chord becomes null (applied) | resolved |
| CR-4 | MAJOR | presentation-engineer | `feature/tonic/presentation/ui/SettingsScreen.kt:25-29`, `TonicViewModel.kt:161-168`, `navigation/AppNavGraph.kt:103-111` | Buffered `OpenSettingsScreen` effect could duplicate/replay settings navigation | Double tap settings icon or tap after back | high | `settingsNavigationPending` guard + `SettingsScreenClosed` reset + route guard/`launchSingleTop` (applied earlier) | resolved |
| CR-5 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:104-131` | Smoke flow only covered default 440 Hz | Change A4 on Settings, back, reopen: not asserted | high | Extend smoke flow with 440→441 round-trip (applied) | resolved |
| CR-6 | NIT | presentation-engineer | `feature/tonic/presentation/ui/TonicView.kt:1` | Oversized view file split signal | File was >300 lines | high | View reduced by redesign (applied earlier) | resolved |
| CR-7 | MINOR | presentation-engineer | `feature/tonic/presentation/ui/SettingsScreen.kt:25-29` | Pending guard clears only on SettingsScreen disposal after the pop transition | Fast settings-icon tap on re-entered Tonic during that window is ignored | low | Reset guard earlier on pop completion/navigation | still open (deferred) |
| CR-8 | MINOR | presentation-engineer | `feature/tonic/presentation/viewmodel/TonicViewModel.kt:130-143` | `GRANTED → denied` sync kept stale `error`/`lastError` when capture already stopped | Permission revoked while backgrounded on Settings after failed auto-start | high | Clear `lastError`/`error` on `GRANTED → denied` transition (applied) | resolved |
| CR-9 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:134-155`; `navigation/AppNavGraph.kt:36-55` | No instrumented test exercised `AppNavGraph` `ON_START`/`ON_STOP` wiring | Removing observer wiring would stop capture silently | high | Add ActivityScenario CREATED↔RESUMED test through real activity (applied) | resolved |
| CR-10 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/feature/tonic/presentation/TonicViewTest.kt:38-61`; `SettingsViewTest.kt:33-65`; `feature/tonic/presentation/ui/TonicView.kt:65`; `SettingsView.kt:51` | Opaque root backgrounds and explicit/predictive `NavHost` transitions are not pixel/behavior asserted | Removing the background or transition override would not fail tests; disclosed in test report limitations | high | Add background pixel assertion and/or transition config check | still open (deferred) |
| CR-11 | MINOR | presentation-engineer | `navigation/AppNavGraph.kt:117-123` | `onNavigateBack` called `popBackStack()` unguarded | Second back during the 300 ms exit transition could pop past start destination | medium | Guard `popBackStack()` behind `currentDestination?.hasRoute<Settings>() == true` (applied) | resolved |
| CR-12 | NIT | presentation-engineer | `.agent-state/Tonic/class-registry.presentation.md:110-114` | Stale build notes in presentation registry | Registry claimed old compileSdk / missing import | high | Corrected to current compileSdk 37.2 / `isActive` import / JDK 17 (applied earlier) | resolved |
| CR-13 | MINOR | presentation-engineer | `navigation/AppNavGraph.kt:87-98` | Predictive pop transitions ignored `swipeEdge` | Right-edge back gesture animated opposite to the finger | high | Closed by explicit user product decision: pop always slides toward `SlideDirection.End` (superseded; edge/RTL helper removed) | closed (user decision) |
| CR-14 | MINOR | orchestrator | `README.md:77`, `:80`, `:141-146` | README stated stale test counts (76 JVM / 23 instrumented) and listed fixed CR-1/CR-3/CR-5 as deferred while omitting deferred CR-10 | Maintainer reads README and sees counts/statuses contradicting fresh report/ledger | high | Update README counts to 78/24 and deferred list to CR-7/CR-10 (applied after review) | resolved |

No open `BLOCKER` or `MAJOR` findings. CR-13 is closed (not regressed): the edge/RTL-aware behavior was intentionally removed per the user's explicit product decision requesting a consistent stack-direction pop animation; regular and predictive pop transitions now both use `SlideDirection.End` with 300 ms `tween`. Architecture finding **ARCH-001** remains resolved (`TonicViewModelTest.kt` 582 lines/23 tests, `TonicViewModelLifecycleTest.kt` 484 lines/17 tests, helpers 58 lines each; all test files < 1000 lines); `AppNavGraph.kt` is 127 lines.

## Previous findings status
| ID | Previous severity/location | Status | Evidence |
|----|----------------------------|--------|----------|
| CR-1 | MINOR — `TuningGauge.kt:85-94` | resolved | Radius subtracts `strokeWidth/2 + tickGap + majorTickStrokeHalf`; top tick cap at `y = 0` (`TuningGauge.kt:89-93`); unchanged this delta |
| CR-2 | MINOR — `TonicScreen.kt:62` | resolved | `AppNavGraph.kt:36-55` observer dispatches `AppActiveChanged(false)` on `ON_STOP`; `TonicViewModel` stop path intact; lifecycle tests intact |
| CR-3 | MINOR — `ObserveTonicAnalysisUseCaseTest.kt` | resolved | 24 UseCase tests present including `:432` triad→silence test; file unchanged this delta |
| CR-4 | MAJOR — settings navigation double-tap/replay | resolved | `TonicViewModel.kt:161-168` guard, `SettingsScreen.kt:25-29` dispose reset, `AppNavGraph.kt:103-111` route guard + `launchSingleTop`; `MainActivitySmokeTest.kt:62-132` exercises reopen; no regression |
| CR-5 | MINOR — `MainActivitySmokeTest.kt` | resolved | `:104-131` 440→441→back→reopen→441 assertion intact |
| CR-6 | NIT — `TonicView.kt` size | resolved | `TonicView.kt` 243 lines; unchanged |
| CR-7 | MINOR — `SettingsScreen.kt:25-29` | still open (deferred) | Unchanged; no fix dispatched |
| CR-8 | MINOR — `TonicViewModel.kt:130-143` | resolved | `lastError = null` and state error/note/chord/level cleared on `GRANTED → denied` even when already stopped (`:134-142`); test at `TonicViewModelLifecycleTest.kt:272` |
| CR-9 | MINOR — `MainActivitySmokeTest.kt` / `AppNavGraph.kt` | resolved | `MainActivitySmokeTest.kt:134-155` ActivityScenario CREATED↔RESUMED test intact; observer wiring intact (`AppNavGraph.kt:36-55`) |
| CR-10 | MINOR — backgrounds/transitions unasserted | still open (deferred) | No pixel/behavior assertion added for opaque backgrounds or predictive-pop direction; still disclosed in `test-report.md` Limitations |
| CR-11 | MINOR — `AppNavGraph.kt` pop guard | resolved | `AppNavGraph.kt:117-123` checks `hasRoute<NavigationConfig.Settings>() == true` before `popBackStack()`; unchanged this delta |
| CR-12 | NIT — registry build notes | resolved | `class-registry.presentation.md:110-114` current compileSdk 37.2 / `isActive` import / JDK 17 |
| CR-13 | MINOR — predictive pop ignored swipeEdge | closed (superseded) | `AppNavGraph.kt:87-98` now always `SlideDirection.End` with `tween(300)`; helper/imports removed (`:3-19`); `test-report.md` and docs updated to the user's product decision; not a regression |
| CR-14 | MINOR — README stale counts/deferred list | resolved | `README.md:77` 78 JVM tests, `:80` 24 instrumented tests, `:141-146` deferred CR-7/CR-10 with fixed/closed items summarized |
| ARCH-001 | architecture ❌ — test file >1000 lines | resolved | Test file split intact; counts unchanged (23+17+24+14 JVM; 3+13+7+1 instrumented) |

## Test report verification
- `.agent-state/Tonic/test-report.md` exists; mode **EXECUTE** with a real result: **78 JVM tests / 24 instrumented tests, 0 failures, 0 errors, 0 skipped**; device `emulator-5554`, AVD `Medium_Phone_API_36.0`, Android 16 (API 36); timestamp `2027-01-02T13:29:02+03:00`; fresh `--rerun-tasks` JVM run and fresh `installDebug` + `connectedDebugAndroidTest` after the `AppNavGraph.kt` change. Not stale, not `STATIC`.
- Counts verified directly from source `@Test` occurrences (matches report exactly): JVM — 24 `ObserveTonicAnalysisUseCaseTest` + 14 `TonicUiMapperTest` + 23 `TonicViewModelTest` + 17 `TonicViewModelLifecycleTest` = **78**; instrumented — 3 `MainActivitySmokeTest` + 13 `TonicViewTest` + 7 `SettingsViewTest` + 1 `TonicModuleTest` = **24**.
- Tree matches the reported change set: `AppNavGraph.kt:87-98` uses `SlideDirection.End` + `tween(300)` for both predictive pop transitions; no `predictiveSlideDirection`, `NavigationEvent`, `LocalLayoutDirection`, `LayoutDirection` or `swipeEdge` in `app/src/main` or `app/src/test`/`app/src/androidTest` (grep confirms only `.agent-state` historical mentions). No test source changes since the prior verified run; `MainActivitySmokeTest.kt` unchanged at 3 tests.
- Prohibited patterns in the changed production file (`AppNavGraph.kt`): none — no `!!`, `runCatching`, `GlobalScope`, blocking calls or `collectAsState()`. Not applicable: cancellation/dispatcher rules (no suspend work in this file). Test tree unchanged; no `Thread.sleep`/`runBlocking`/`GlobalScope` introduced.
- Docs alignment: README counts/known notes corrected (CR-14 resolved); no production file changed after the test run.
- Verification limitation: this review is read-only (no shell), so `git diff`/Gradle could not be independently executed; conclusions are from reading the current source tree, which matches the dispatch description and the fresh EXECUTE report. Predictive-pop direction remains verified by static inspection of `AppNavGraph.kt` and the passing real `NavHost` smoke flow, not by pixel/gesture assertion (disclosed; tracked under deferred CR-10). Token test: N/A (`designSystem: null`).

## Routed fixes
- domain-engineer: 0 blocker, 0 major
- data-engineer: 0 blocker, 0 major
- presentation-engineer: 0 blocker, 0 major (no new findings; deferred non-blocking CR-7 remains open)
- di-engineer: 0 blocker, 0 major
- test-engineer: 0 blocker, 0 major (no new findings; deferred non-blocking CR-10 remains open)
- orchestrator: 0 blocker, 0 major, 1 docs minor (CR-14 README stale test counts/known-notes — corrected after review); record CR-13 closed by user product decision (superseded); keep CR-1/2/3/4/5/6/8/9/11/12 resolved and ARCH-001 resolved; keep CR-7/CR-10 deferred; update ledger basis/rounds and test evidence to the `2027-01-02T13:29:02+03:00` EXECUTE run (78 JVM / 24 instrumented, 0 failures)

## Regression review
Previous findings: 11 resolved/closed / 2 still open (deferred: CR-7, CR-10) / 0 regressed. ARCH-001 resolved. New findings: 1 (CR-14, MINOR, docs-only; resolved).

Regression verdict: PASS_WITH_NOTES — the delta (`AppNavGraph.kt` uniform `SlideDirection.End` predictive pop with removed `predictiveSlideDirection` helper/imports) is correct for both pop directions in LTR, matches `popEnterTransition`/`popExitTransition`, leaves no dead code/imports, and introduces no regression; production/test-report alignment holds (78 JVM + 24 instrumented, EXECUTE, fresh timestamp). No open BLOCKER/MAJOR. Non-blocking items remain: deferred CR-7 and CR-10. `PASS_WITH_NOTES` is terminal.

Blocks completion: no (`PASS_WITH_NOTES`; no open `BLOCKER`/`MAJOR`).
