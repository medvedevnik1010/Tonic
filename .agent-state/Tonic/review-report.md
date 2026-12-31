# Review report — Tonic (custom task: A4 reference moved to in-app settings — regression round)

## Summary
Checklist: 54 items, 27 ✅, 0 ❌, 27 N/A, 0 ? — no status changes vs. initial-full (base checklist verdicts stand; only changed files, their direct boundaries and previous findings were re-checked). Test evidence: **EXECUTE** — `.agent-state/Tonic/test-report.md` re-run after the CR-4 fix: **69 JVM + 23 instrumented, 0 failures, 0 errors, 0 skipped**, `emulator-5554` AVD `Medium_Phone_API_36.0` API 36, timestamp 2026-12-31T12:14:09+03:00. Counts verified against the tree: `TonicViewModelTest` has 32 `@Test` (23 UseCase + 14 mapper + 32 = 69), `TonicViewTest` 13 + `SettingsViewTest` 7 + `TonicModuleTest` 1 + `MainActivitySmokeTest` 2 = 23. Report states no production file changed after the run.

## CR-4 verification — RESOLVED
MAJOR CR-4 (buffered `OpenSettingsScreen` effect causing duplicate/stale settings navigation) is fixed in current code:
- `TonicViewModel.kt:48` adds private `settingsNavigationPending`; `onSettingsMenuClicked()` (`TonicViewModel.kt:122-132`) returns immediately while pending, sets the flag, stops listening if active, and emits `OpenSettingsScreen` once via `_effects.trySend(...)`; if `trySend` fails the flag is reset (`TonicViewModel.kt:128-131`).
- `TonicUiEvent.SettingsScreenClosed` (`TonicUiEvent.kt:27-28`) clears the guard (`TonicViewModel.kt:59`).
- `SettingsScreen.kt:25-29` dispatches `SettingsScreenClosed` from `DisposableEffect(viewModel) { onDispose { ... } }`, so back (toolbar or system) / config-change disposal resets the guard; no stale flag remains.
- Navigation-level defense: `AppNavGraph.kt:34-42` checks `navController.currentDestination?.hasRoute<NavigationConfig.Settings>() == true` and navigates with `launchSingleTop = true` only when not already on Settings.
- Tests match the fix: `TonicViewModelTest.kt:631-655` (repeated clicks while pending emit only one effect, capture stays stopped) and `TonicViewModelTest.kt:658-678` (guard cleared by `SettingsScreenClosed`, reopen emits again); `MainActivitySmokeTest.kt:62-73` extends the end-to-end smoke to main → settings → back → reopen settings (passes in EXECUTE report).

Architecture check of the fix: no navigation lambda in ViewModel (guard is private state; navigation stays through `UiEffect` — presentation#6 ✅), effects still Channel-based (presentation#5 ✅), `SettingsScreen` remains a thin adapter with `collectAsStateWithLifecycle()` (`SettingsScreen.kt:23`) and a cleanup `DisposableEffect` (allowed, rules-compose §2.3), viewModel parameter now required (`SettingsScreen.kt:19`) — prior NIT resolved. No new `!!`, hardcoded strings, feature/core import, or file-size issue (`TonicViewModel.kt` 231, `AppNavGraph.kt` 52, `SettingsScreen.kt` 37, `TonicUiEvent.kt` 49 lines). Domain/data/DI/resources/views unchanged.

## Previous findings (no re-openings beyond CR-4)
- CR-1 (MINOR, presentation-engineer, `TuningGauge.kt:116`) — deferred, unchanged file; still open, no regression.
- CR-2 (MINOR, presentation-engineer, `TonicScreen.kt:55-76`) — deferred; `TonicScreen.kt` unchanged, still `ON_RESUME`-only sync; background `ON_STOP` stop remains not implemented; the settings navigation stop (`TonicViewModel.kt:125-127`) is not a regression/patch of CR-2. Still open/deferred.
- CR-3 (MINOR, test-engineer, `ObserveTonicAnalysisUseCaseTest.kt`) — deferred; test file unchanged (23 tests); still open, no regression.
- CR-4 (MAJOR, presentation-engineer) — **fixed** (evidence above); resolved.
- CR-5 (MINOR, test-engineer) — deferred; `MainActivitySmokeTest.kt:62-73` now covers reopen but still asserts the default 440 value without changing the reference and checking round-trip preservation; remains non-blocking/deferred.
- CR-6 (NIT, presentation-engineer, `TonicView.kt` 302 lines) — deferred; file unchanged; still open.
- Arch notes: `SettingsScreen` default `viewModel` — addressed (`SettingsScreen.kt:19` now required); README test counts — synced (`README.md:75,78` now 69/23); feature behavior doc updated (`README.md:84`).

## Routed fixes
- presentation-engineer: 0 items
- test-engineer: 0 items
- orchestrator: 0 items
- domain-engineer / data-engineer / di-engineer: 0 items

## Acceptance
Acceptance: PASS — the CR-4 navigation re-entry guard is implemented in ViewModel, `SettingsScreen` disposal and `AppNavGraph`, verified by unit and end-to-end instrumented tests (EXECUTE: 69 JVM + 23 instrumented, 0 failures); the custom task (A4 reference moved off the main screen into the in-app Settings destination, shared activity-scoped ViewModel, back returns, listening stops on settings entry) remains satisfied and no previous finding regressed.
