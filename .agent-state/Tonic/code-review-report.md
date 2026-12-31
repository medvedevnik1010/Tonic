# Code review report — Tonic (regression after CR-4 fix)

Mode: custom-task
Review mode: regression
Verdict: PASS_WITH_NOTES

## Summary
0 blocker, 0 major, 2 minor, 1 nit (2 minors and 1 nit are prior deferred findings; 1 new minor).

CR-4 is resolved by reading the code:
- `TonicViewModel.onSettingsMenuClicked()` (`TonicViewModel.kt:122-132`) short-circuits while `settingsNavigationPending` is true, so repeated/double-tapped `SettingsMenuClicked` produces a single `OpenSettingsScreen` effect; pending is cleared on `trySend` failure and on `TonicUiEvent.SettingsScreenClosed` (`TonicViewModel.kt:59`).
- `SettingsScreen` (`SettingsScreen.kt:25-29`) emits `SettingsScreenClosed` on dispose, so the guard resets after leaving Settings via toolbar back or system back, including configuration-change teardown/recreation.
- `AppNavGraph` (`AppNavGraph.kt:34-42`) additionally guards with `currentDestination?.hasRoute<NavigationConfig.Settings>()` and `navigate(...) { launchSingleTop = true }`, preventing a duplicate Settings entry.
- Because only one `OpenSettingsScreen` is ever enqueued, no stale effect remains in the `Channel.BUFFERED` after `TonicScreen` is disposed; the channel is empty on return, and `SettingsScreen` now requires the shared `tonicViewModel` (`AppNavGraph.kt:47`).

One new narrow regression from the fix: the pending guard is cleared only on `SettingsScreen` disposal (`SettingsScreenClosed`), which happens after the pop transition completes; a settings-icon tap on the re-entered Tonic screen during that window is swallowed (CR-7, MINOR).

Test report verification: `test-report.md` is mode `EXECUTE` — 69 JVM / 23 instrumented, 0 failures, 0 errors, 0 skipped, emulator-5554 AVD `Medium_Phone_API_36.0` API 36, timestamp 2026-12-31T12:14:09+03:00, branch `master` @ `7a5a620` working tree with the change applied; report states no production edit after the run. Counts match source: 32 `@Test` in `TonicViewModelTest` (+ 23 UseCase + 14 mapper = 69), 13 `TonicViewTest` + 7 `SettingsViewTest` + 1 `TonicModuleTest` + 2 `MainActivitySmokeTest` = 23. New tests `repeated SettingsMenuClicked while navigation pending emits only one OpenSettingsScreen` and `SettingsScreenClosed clears pending guard so SettingsMenuClicked emits OpenSettingsScreen again` fail if the guard is removed or the reset is broken; `MainActivitySmokeTest` now exercises main → settings → back → reopen.

## Findings
| ID | Severity | Owner | File:line | Problem | Scenario | Confidence | Fix direction |
|----|----------|-------|-----------|---------|----------|------------|---------------|
| CR-5 | MINOR | test-engineer | `app/src/androidTest/java/com/tonic/app/MainActivitySmokeTest.kt:33-74` | Still open: smoke test opens Settings and reopens at the default 440 Hz, but never changes the A4 reference, so sharing of the activity-scoped ViewModel across destinations remains asserted only by code inspection, not by a failing-on-regression test. | Remove `viewModel = tonicViewModel` from `SettingsScreen` in `AppNavGraph.kt:47` (or give `SettingsScreen` its own `koinViewModel()`); all 69 JVM + 23 instrumented tests still pass, while a user who sets A4 to 442 and returns to the tuner is silently back at 440. | high | In the smoke test, tap increase on Settings, assert 441 Hz, tap Back, reopen Settings and assert 441 Hz; optionally verify the tuner uses the changed reference. |
| CR-6 | NIT | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/TonicView.kt:1` | Still open: 302 lines, over the 300-line composable split signal (`rules-compose.md:58`); no behavioral impact. | n/a (style/readability only). | high | Move `TonicHeader`/`PrimaryActionArea` or some previews to a separate file. |
| CR-7 | MINOR | presentation-engineer | `app/src/main/java/com/tonic/app/feature/tonic/presentation/ui/SettingsScreen.kt:25-29` | New: the navigation-pending guard is cleared only when `SettingsScreen` leaves composition, which is deferred until the pop transition finishes, so a settings-icon tap on the re-entered Tonic screen during that transition is silently ignored. | User taps Back on Settings, then quickly taps the settings icon on the Tonic screen before the exit transition completes (default NavHost fade transition, or even the frames before disposal). `SettingsScreen`'s `DisposableEffect.onDispose` has not yet fired, `settingsNavigationPending` is still true, `onSettingsMenuClicked()` returns early, and the Settings screen is not reopened; the tap is lost and the user must tap again. | medium | Clear the pending guard when the Settings destination is popped (e.g., in `onNavigateBack` alongside `popBackStack()` or when Tonic regains composition/resumes) rather than relying solely on `SettingsScreen` disposal, or key the guard to current nav destination. |

## Routed fixes
- domain-engineer: 0 blocker, 0 major
- data-engineer: 0 blocker, 0 major
- presentation-engineer: 0 blocker, 0 major, 1 minor (CR-7), 1 nit (CR-6)
- di-engineer: 0 blocker, 0 major
- test-engineer: 0 blocker, 0 major, 1 minor (CR-5)
- orchestrator: 0 blocker, 0 major

## Regression review
Previous findings: 1 resolved / 3 still open / 0 regressed (plus CR-5, CR-6 still open from the initial round).

| ID | Severity | Status | Ledger decision |
|---|---|---|---|
| CR-1 | MINOR | still open | Remains deferred (non-blocking backlog); `TuningGauge.kt` untouched by the fix, no new scenario. |
| CR-2 | MINOR | still open | Remains deferred; no production behavior change in `TonicScreen.kt` permission/capture handling. |
| CR-3 | MINOR | still open | Remains deferred; `ObserveTonicAnalysisUseCaseTest` untouched by the fix, no new scenario. |
| CR-4 | MAJOR | resolved | Fixed by `settingsNavigationPending` guard + `SettingsScreenClosed` reset + route guard/`launchSingleTop`; verified in code and by the two new ViewModel tests and extended smoke test. No blocking finding remains. |
| CR-5 | MINOR | still open | Deferred; non-blocking test gap (reopen is covered, changed-reference roundtrip is not). |
| CR-6 | NIT | still open | Deferred; non-blocking style signal. |
| CR-7 | MINOR | open (new) | Deferred; non-blocking edge case introduced by the CR-4 guard, does not block completion. |

New findings: 1 (CR-7 MINOR).
Blocks completion: no (`PASS_WITH_NOTES`, terminal; CR-5/CR-6/CR-7 are MINOR/NIT and go to the ledger as accepted/deferred).
