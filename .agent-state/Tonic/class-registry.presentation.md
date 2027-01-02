# Class registry — presentation (Tonic)

All packages are rooted at `com.tonic.app`; source root `app/src/main/java/com/tonic/app`.
Public API below is exact and stable for DI and tests.

## Core UI (`core/ui`)

| Type | Layer | File | Signature / parameters | Dependencies |
|---|---|---|---|---|
| `UiText` (sealed interface) | presentation (core) | `core/ui/UiText.kt` | `data class Resource(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText`; `data class Dynamic(val value: String) : UiText` | `androidx.annotation.StringRes`, Compose `stringResource` |
| `UiText.asString()` | presentation (core) | `core/ui/UiText.kt` | `@Composable fun UiText.asString(): String` | `stringResource` |
| `UiText.asString(context)` | presentation (core) | `core/ui/UiText.kt` | `fun UiText.asString(context: Context): String` | `Context.getString` (non-composable contexts only) |
| `AppTheme` | presentation (core) | `core/ui/theme/AppTheme.kt` | `@Composable fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)` | `MaterialTheme`, internal `TonicLightColorScheme`/`TonicDarkColorScheme`, internal `TonicTypography`, `Surface` (app background) |
| `TonicWordmarkFontFamily` (internal `FontFamily`) | presentation (core) | `core/ui/theme/Type.kt` | Caveat SemiBold (`res/font/caveat_semibold.ttf`) used by the lowercase header wordmark | Compose `Font`, `FontFamily`, `R.font.caveat_semibold` |
| `Spacing` (object) | presentation (core) | `core/ui/theme/Spacing.kt` | `xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 24.dp`, `xxl = 32.dp` | `androidx.compose.ui.unit.dp` |

Internal (not public API): `TonicLightColorScheme`, `TonicDarkColorScheme` (`core/ui/theme/Color.kt`), `TonicTypography` (`core/ui/theme/Type.kt`).

## Navigation (`navigation`)

| Type | Layer | File | Signature / parameters | Dependencies |
|---|---|---|---|---|
| `NavigationConfig` (sealed interface) | navigation | `navigation/NavigationConfig.kt` | `@Serializable data object Tonic : NavigationConfig`; `@Serializable data object Settings : NavigationConfig` | `kotlinx.serialization.Serializable` |
| `AppNavGraph` | navigation | `navigation/AppNavGraph.kt` | `@Composable fun AppNavGraph(modifier: Modifier = Modifier)` — creates `rememberNavController()` and one activity-scoped `TonicViewModel` via `koinViewModel()`; observes the activity lifecycle with `DisposableEffect` + `LifecycleEventObserver` dispatching `TonicUiEvent.AppActiveChanged(true)` on `ON_START` (and immediately when already `STARTED`) and `AppActiveChanged(false)` on `ON_STOP`; `NavHost(startDestination = NavigationConfig.Tonic, enterTransition/exitTransition = slideIntoContainer/slideOutOfContainer(SlideDirection.Start, tween(300)), popEnterTransition/popExitTransition = slideIntoContainer/slideOutOfContainer(SlideDirection.End, tween(300)), predictivePopEnterTransition/predictivePopExitTransition = slideIntoContainer/slideOutOfContainer(SlideDirection.End, tween(300)))` so predictive pop always slides from Start to End (previous stack destination enters from the left) regardless of the gesture edge/direction with `composable<NavigationConfig.Tonic> { TonicScreen(viewModel = tonicViewModel, onOpenSettings = { ... }) }` where the callback checks `navController.currentDestination?.hasRoute<NavigationConfig.Settings>()` and navigates with `launchSingleTop = true` only when not already on Settings, and `composable<NavigationConfig.Settings> { SettingsScreen(viewModel = tonicViewModel, onNavigateBack = { ... }) }` whose back callback checks `navController.currentDestination?.hasRoute<NavigationConfig.Settings>() == true` before `popBackStack()`. Owns the `NavHostController`. | `navigation-compose`, `koinViewModel`, `LifecycleEventObserver`, `TonicScreen`, `SettingsScreen` |

## Presentation models (`feature/tonic/presentation/model`)

| Type | File | Definition |
|---|---|---|
| `PermissionStatusUi` (enum) | `model/PermissionStatusUi.kt` | `UNKNOWN`, `GRANTED`, `DENIED_CAN_ASK_AGAIN`, `DENIED_PERMANENTLY` |
| `ChordQualityUi` (enum) | `model/ChordQualityUi.kt` | `MAJOR`, `MINOR` |
| `NoteUi` (`@Immutable data class`) | `model/NoteUi.kt` | `NoteUi(noteName: String, octave: Int, frequencyText: String, cents: Int, centsText: String, isInTune: Boolean, confidencePercent: Int)` — `noteName` sharp Latin (`C`, `C#`, … `B`), `frequencyText` e.g. `"440.0"`, `cents` `-50..50`, `centsText` signed (`"+12"`, `"0"`, `"-7"`), `isInTune` = `|cents| <= 5` |
| `IN_TUNE_TOLERANCE_CENTS` | `model/NoteUi.kt` | top-level `const val IN_TUNE_TOLERANCE_CENTS: Int = 5` |
| `ChordUi` (`@Immutable data class`) | `model/ChordUi.kt` | `ChordUi(symbol: String, quality: ChordQualityUi, confidencePercent: Int)` — `symbol` e.g. `"Am"`, `"C"`, `"F#m"`; `confidencePercent` `0..100` |

## MVI (`feature/tonic/presentation/mvi`)

| Type | File | Definition |
|---|---|---|
| `TonicUiState` (`@Immutable data class`) | `mvi/TonicUiState.kt` | `TonicUiState(isListening: Boolean = false, note: NoteUi? = null, chord: ChordUi? = null, inputLevel: Float = 0f, referenceA4Hz: Int = 440, permission: PermissionStatusUi = PermissionStatusUi.UNKNOWN, error: UiText? = null)`. Derived (computed, read-only): `isDetecting`, `isWaiting`, `canIncreaseReference`, `canDecreaseReference`, `inputLevelPercent: Int`. No mutable collections. |
| Reference constants | `mvi/TonicUiState.kt` | top-level: `TONIC_MIN_REFERENCE_A4_HZ = 415`, `TONIC_MAX_REFERENCE_A4_HZ = 466`, `TONIC_DEFAULT_REFERENCE_A4_HZ = 440`, `TONIC_REFERENCE_STEP_HZ = 1` |
| `TonicUiEvent` (sealed interface) | `mvi/TonicUiEvent.kt` | `data class AppActiveChanged(val isActive: Boolean)`; `data object RetryClicked`; `data object IncreaseReferenceClicked`; `data object DecreaseReferenceClicked`; `data object OpenSettingsClicked`; `data object SettingsMenuClicked`; `data object SettingsScreenClosed`; `data class PermissionResult(val granted: Boolean, val canAskAgain: Boolean)`; `data class PermissionStateChecked(val granted: Boolean)` |
| `TonicUiEffect` (sealed interface) | `mvi/TonicUiEffect.kt` | `data object RequestMicrophonePermission`; `data object OpenAppSettings`; `data object OpenSettingsScreen` |

State mapping for UX states: idle = `!isListening && note == null && error == null`; listening/waiting = `isListening && note == null`; detecting = `isListening && note != null`; permissionRequired = `permission == UNKNOWN`; permissionDenied = `permission == DENIED_CAN_ASK_AGAIN`; permissionPermanentlyDenied = `permission == DENIED_PERMANENTLY`; error+retry = `error != null`; disabled = `canDecreaseReference`/`canIncreaseReference` false at 415/466 Hz.

## Mapper (`feature/tonic/presentation/mapper/TonicUiMapper.kt`)

Top-level functions (no class):

- `fun TonicError.toUiText(): UiText` — `PermissionDenied` → `R.string.tonic_error_permission_denied`, `AudioUnavailable` → `R.string.tonic_error_audio_unavailable`, `UnknownError` → `R.string.tonic_error_unknown`.
- `fun DetectedNote.toNoteUi(): NoteUi` — formats frequency (`Locale.US`, 1 decimal), signed cents, sanitizes non-finite values, `isInTune` within ±5 ct.
- `fun DetectedChord.toChordUi(): ChordUi`
- `fun PitchClass.toSymbol(): String` — `C`, `C#`, `D`, `D#`, `E`, `F`, `F#`, `G`, `G#`, `A`, `A#`, `B`.
- `fun ChordQuality.toUiQuality(): ChordQualityUi`
- `fun buildChordSymbol(root: PitchClass, quality: ChordQuality): String` — sharp root + `""` major / `"m"` minor.
- `fun sanitizeInputLevel(level: Float): Float` — non-finite → `0f`, else `coerceIn(0f, 1f)`.

## ViewModel (`feature/tonic/presentation/viewmodel`)

| Type | File | Signature | Dependencies |
|---|---|---|---|
| `TonicViewModel` | `viewmodel/TonicViewModel.kt` | `class TonicViewModel(private val observeTonicAnalysisUseCase: ObserveTonicAnalysisUseCase) : ViewModel()` — public members: `val state: StateFlow<TonicUiState>`, `val effects: Flow<TonicUiEffect>`, `fun onEvent(event: TonicUiEvent): Unit`. Private: `captureJob: Job?`, `captureGeneration`, `lastError`, `settingsNavigationPending: Boolean`, `isAppActive: Boolean`, `initialPermissionRequestSent: Boolean`; collects in `viewModelScope`; `Channel<TonicUiEffect>(Channel.BUFFERED).receiveAsFlow()` | `ObserveTonicAnalysisUseCase` only; `androidx.lifecycle.ViewModel`, `viewModelScope`; kotlinx.coroutines; presentation mvi/mapper/model |

Behaviour summary:
- Always-listening lifecycle: `AppActiveChanged(true)` sets `isAppActive`, starts capture when permission is `GRANTED` and not yet listening, or emits a one-time `RequestMicrophonePermission` when permission is `UNKNOWN` and no initial request was sent yet; `DENIED_*` states do not auto-request. `AppActiveChanged(false)` calls `stopListening()` when active, releasing capture and clearing note/chord/level/error. There is no manual Start/Stop action.
- `PermissionResult(granted=true, ...)`: permission `GRANTED`, clears error, starts listening if app is active and not already listening. Denied: `DENIED_CAN_ASK_AGAIN` if `canAskAgain` else `DENIED_PERMANENTLY`, clears error.
- `PermissionStateChecked(granted=true)`: permission `GRANTED` (clears a `PermissionDenied` error); if app is active and not listening, auto-starts capture.
- `PermissionStateChecked(granted=false)`: if currently `GRANTED`, stops capture, clears `lastError`/`error`/note/chord/level and sets `DENIED_CAN_ASK_AGAIN`; if currently `UNKNOWN` while active, auto-requests permission once; `DENIED_*` states unchanged.
- `Increase/DecreaseReferenceClicked`: ±1 Hz clamped 415..466, no-op at bounds; while listening cancels capture, clears note/chord/level and restarts collection with the new float reference, staying listening (including while Settings is open).
- `RetryClicked`: `DENIED_PERMANENTLY` → `OpenAppSettings`; `GRANTED` and last error not `PermissionDenied` → restart listening; otherwise → `RequestMicrophonePermission`.
- Failure: stops listening, clears note/chord/level, sets `error = error.toUiText()`, keeps `lastError` for Retry. App going inactive clears and stops; coming active again auto-starts when permission is granted.
- `OpenSettingsClicked` → `OpenAppSettings`.
- `SettingsMenuClicked`: guarded by private `settingsNavigationPending` — ignored while a navigation is pending (deduplicates double taps / at most one `OpenSettingsScreen`); sets the flag and emits `OpenSettingsScreen` through the effects channel (clears the flag if `trySend` fails). It no longer stops active listening, so capture continues while Settings is open (app active) and is stopped only when the app goes to background.
- `SettingsScreenClosed`: clears `settingsNavigationPending` (dispatched by `SettingsScreen` `DisposableEffect.onDispose`), so reopening Settings after toolbar back, system back or config change works repeatedly.

## UI (`feature/tonic/presentation/ui`)

| Composable | File | Signature | Notes / dependencies |
|---|---|---|---|
| `TonicScreen` | `ui/TonicScreen.kt` | `@Composable fun TonicScreen(viewModel: TonicViewModel = koinViewModel(), onOpenSettings: () -> Unit = {})` | Checks `LocalContext`, `LocalActivity`, `LocalLifecycleOwner`; `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` dispatches `PermissionResult(granted, canAskAgain = activity?.shouldShowRequestPermissionRationale(RECORD_AUDIO) == true)`; lifecycle ON_RESUME (plus initial RESUMED check) dispatches `PermissionStateChecked(ContextCompat.checkSelfPermission == GRANTED)`; `LaunchedEffect(viewModel, context)` collects `effects`: `RequestMicrophonePermission` → `launcher.launch(RECORD_AUDIO)`, `OpenAppSettings` → `Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))`, `OpenSettingsScreen` → `currentOnOpenSettings()` via `rememberUpdatedState`; collects state via `collectAsStateWithLifecycle()`; renders `TonicView`. Imports `org.koin.compose.viewmodel.koinViewModel`. |
| `TonicView` | `ui/TonicView.kt` | `@Composable fun TonicView(state: TonicUiState, onEvent: (TonicUiEvent) -> Unit, modifier: Modifier = Modifier)` | Stateless; opaque `MaterialTheme.colorScheme.background` fill (prevents overlapping content during navigation transitions), `WindowInsets.safeDrawing` + fallback vertical scroll; header with `TonicLogo`, lowercase Caveat wordmark (`tonic_wordmark`, 40sp) and settings `IconButton` (`SettingsMenuClicked`); no subtitle; conditional error/permission banners (error and denied-ask-again both have Retry action; permanent denial has Open settings); `NoteHeroPanel`, `ChordCard`; no Listen/Stop button. Light + dark previews (detecting, waiting, error, permission blocked, large font 1.3x). |
| `SettingsScreen` | `ui/SettingsScreen.kt` | `@Composable fun SettingsScreen(viewModel: TonicViewModel, onNavigateBack: () -> Unit, modifier: Modifier = Modifier)` | Thin adapter; `viewModel` is required (no `koinViewModel()` default) and passed by `AppNavGraph` as the activity-scoped instance; `DisposableEffect(viewModel)` dispatches `TonicUiEvent.SettingsScreenClosed` on dispose; collects state via `collectAsStateWithLifecycle()`; renders `SettingsView(state, viewModel::onEvent, onBack = onNavigateBack)`. |
| `SettingsView` | `ui/SettingsView.kt` | `@Composable fun SettingsView(state: TonicUiState, onEvent: (TonicUiEvent) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier)` | Stateless settings screen with opaque `MaterialTheme.colorScheme.background` fill (prevents main-screen bleed-through during back/swipe-back transitions): header with back `IconButton` (`tonic_settings_back_description`), title/subtitle, `ReferenceStepperCard` wired to `Increase/DecreaseReferenceClicked`, reference description text. Light + dark previews. |
| `TonicLogo` | `ui/component/TonicLogo.kt` | `@Composable fun TonicLogo(modifier: Modifier = Modifier)` | Decorative 40dp Canvas brand mark: tuning fork inside a `primaryContainer` circle with `secondary` accent; no semantics (adjacent wordmark announces the app name). |
| `TonicStatusChip` | `ui/component/TonicStatusChip.kt` | `@Composable fun TonicStatusChip(text: String, modifier: Modifier = Modifier, containerColor: Color = MaterialTheme.colorScheme.surfaceVariant, contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant, icon: ImageVector? = null)` | Pill chip; icon decorative (`contentDescription = null`). |
| `TuningGauge` | `ui/component/TuningGauge.kt` | `@Composable fun TuningGauge(cents: Int, centsText: String, isInTune: Boolean, active: Boolean, modifier: Modifier = Modifier)` | Canvas semicircle -50..+50 with ticks, ±5 ct zone, needle snapped to centre when `isInTune`; radius reserves top tick overhang (`tickGap + majorTickStrokeHalf`) so outer ticks are not clipped; localized `contentDescription` via `tonic_gauge_description` / `tonic_gauge_description_empty`; scale labels from resources. |
| `InputLevelMeter` | `ui/component/InputLevelMeter.kt` | `@Composable fun InputLevelMeter(level: Float, levelPercent: Int, modifier: Modifier = Modifier)` | Label + percent + Canvas bar; localized `contentDescription` (`tonic_input_level_description`). |
| `NoteHeroPanel` | `ui/component/NoteHeroPanel.kt` | `@Composable fun NoteHeroPanel(state: TonicUiState, modifier: Modifier = Modifier)` | Hero card: status chip, big note + octave, frequency, signed cents pill, `TuningGauge`, `InputLevelMeter`; waiting/idle placeholder with hint. |
| `ChordCard` | `ui/component/ChordCard.kt` | `@Composable fun ChordCard(chord: ChordUi?, modifier: Modifier = Modifier)` | Symbol, localized major/minor chip, confidence text/bar; null → `tonic_chord_none`. |
| `ReferenceStepperCard` | `ui/component/ReferenceStepperCard.kt` | `@Composable fun ReferenceStepperCard(referenceA4Hz: Int, canDecrease: Boolean, canIncrease: Boolean, onDecrease: () -> Unit, onIncrease: () -> Unit, modifier: Modifier = Modifier)` | Card with title, range caption, 48dp IconButtons (disabled at bounds) and `"<n> Hz"` value. |
| `TonicNoticeCard` | `ui/component/TonicNoticeCard.kt` | `@Composable fun TonicNoticeCard(title: String, message: String, modifier: Modifier = Modifier, containerColor: Color = MaterialTheme.colorScheme.errorContainer, contentColor: Color = MaterialTheme.colorScheme.onErrorContainer, icon: ImageVector? = null, actionLabel: String? = null, onAction: (() -> Unit)? = null)` | Banner for error (Retry action) and permission notices (permanent denial → Open settings action); action Button min 48dp. |

Internal preview-only sample helpers (not public API): `internal fun sampleNoteUi(...)`, `internal fun sampleChordUi(...)`, `internal fun sampleTonicUiState(...)` in `ui/TonicPreviewSamples.kt` (literals live only here and in `@Preview` functions).

## Resources (`app/src/main/res`)

- `values/strings.xml` (English base; keeps `app_name`) and `values-ru/strings.xml` (Russian) — identical 46-key sets:
  `app_name`, `tonic_wordmark`, `tonic_status_idle`, `tonic_status_waiting`, `tonic_status_in_tune`, `tonic_status_out_of_tune`, `tonic_retry_action`, `tonic_open_settings_action`, `tonic_note_placeholder`, `tonic_waiting_hint`, `tonic_idle_hint`, `tonic_frequency_format` (`%1$s Hz`), `tonic_cents_format` (`%1$s ct`), `tonic_gauge_description`, `tonic_gauge_description_empty`, `tonic_gauge_label_minus_50`, `tonic_gauge_label_minus_25`, `tonic_gauge_label_zero`, `tonic_gauge_label_plus_25`, `tonic_gauge_label_plus_50`, `tonic_input_level_label`, `tonic_input_level_description`, `tonic_percent_format`, `tonic_chord_title`, `tonic_chord_none`, `tonic_chord_quality_major`, `tonic_chord_quality_minor`, `tonic_confidence_format`, `tonic_reference_title`, `tonic_reference_value_format`, `tonic_reference_range`, `tonic_reference_decrease_description`, `tonic_reference_increase_description`, `tonic_settings_title`, `tonic_settings_subtitle`, `tonic_settings_back_description`, `tonic_settings_open_description`, `tonic_settings_reference_description`, `tonic_error_title`, `tonic_error_permission_denied`, `tonic_error_audio_unavailable`, `tonic_error_unknown`, `tonic_permission_denied_title`, `tonic_permission_denied_message`, `tonic_permission_permanently_denied_title`, `tonic_permission_permanently_denied_message`.
- Font asset: `res/font/caveat_semibold.ttf` (Caveat SemiBold, SIL Open Font License; license text in `docs/licenses/Caveat-OFL.txt`).

(Exact source of truth: `app/src/main/res/values/strings.xml`; the key set is validated to match `values-ru/strings.xml` 1:1.)

## DI wiring note (for di-engineer)

- `TonicViewModel` needs only `ObserveTonicAnalysisUseCase`: `viewModel { TonicViewModel(get()) }` in `tonicModule`.
- No new Koin bindings are required by Screen/View/theme/navigation.
- `AppNavGraph` resolves one activity-scoped `TonicViewModel` via `koinViewModel()` and passes it to both the `NavigationConfig.Tonic` (`TonicScreen`) and `NavigationConfig.Settings` (`SettingsScreen`) destinations so the A4 reference is shared.

## Build notes / environment (verified)

- Current build configuration compiles successfully with `compileSdk = 37`, `compileSdkMinor = 2`, `targetSdk = 36`, `minSdk = 26`.
- `AndroidAudioFrameSource.kt` includes the required `kotlinx.coroutines.isActive` import.
- JDK 17 at `/usr/lib/jvm/java-17-openjdk-amd64` is used for Gradle builds (`JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew …`).
