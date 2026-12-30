# Feature Contract — Tonic

```yaml
featureName: Tonic
layers: [domain, presentation, ui, di]
dataSource: none
apiSpec:
  source: null
pagination: false
repositoryContract: []
useCases: [ObserveTonicAnalysis]
acceptanceCriteria:
  - "Single-screen Jetpack Compose app on destination `tonic`, fully offline. No local/remote storage, no network, no repository and no data layer. Microphone capture comes from the existing core/audio AudioFrameSource output port; pure-Kotlin DSP/analysis helpers live in the domain layer."
  - "Microphone permission flow: tapping Listen without RECORD_AUDIO emits a one-time effect that launches the system permission request; granting it starts listening immediately. A normal denial shows a clear explanation and keeps the screen usable; permanent denial offers Open settings. Returning from settings with permission granted, or recreating the screen, allows listening without restarting the app. System permission state is synced from the Screen; the ViewModel owns the permission UI state."
  - "While listening, clean equal-tempered tones from E2 (82.41 Hz) to C6 (1046.50 Hz) with default A4 = 440 Hz are identified as the correct note and octave (scientific pitch notation, C4 = middle C) with frequency and cents deviation from the nearest note (-50..+49, 0 when exact) within +/-10 cents. Examples: 440 Hz -> A4, 0 ct; 329.63 Hz -> E4; 82.41 Hz -> E2."
  - "The note display shows a large note name and octave (e.g. E, 4), frequency in Hz, cents deviation, a tuning gauge covering -50..+50 cents whose needle is centered within +/-5 cents, and an input-level indicator. Only a stable note is shown; raw frame-to-frame jitter must be suppressed."
  - "The ViewModel holds the A4 reference pitch (default 440 Hz). UiEvents increase/decrease it by 1 Hz within 415..466 Hz; cents and note spelling are recalculated against the new reference and an active listening stream is restarted seamlessly while staying in the listening state. Controls are disabled at the bounds."
  - "Silence, noise or transient input must not leave a stale note on screen for more than 1.0 s (hold timeout <= 1000 ms). With no stable pitch the UI shows a listening/waiting state instead of a stale note, clears the chord, and no NaN/Infinity value ever reaches UiState."
  - "Chord estimation supports 24 major/minor triads (roots C..B). Clean synthetic triads such as A3+C4+E4 -> Am, C4+E4+G4 -> C, E3+G3+B3 -> Em are detected within 2 s of audio frames. A single harmonic-rich note (fundamental plus harmonics 2..6) must NOT be reported as a chord. The chord card shows the symbol (e.g. Am), a major/minor label and confidence; uncertain or single-note input shows an explicit 'no chord' state. Chord may be absent while a note is shown."
  - "Start/Stop: Stop cancels collection, releases the microphone, clears note/chord/level and returns to idle. Leaving the screen or clearing the ViewModel also stops capture. Starting again works repeatedly."
  - "Failure handling: SecurityException maps to a permission error; AudioCaptureException and unexpected failures map to a friendly audio-unavailable error; listening stops and a Retry action restarts it. CancellationException is always rethrown before mapping and is never shown as an error."
  - "UI quality: Material 3 light and dark themes created for Tonic, spacing from core/ui/theme/Spacing.kt, no hardcoded user-visible strings, English values/strings.xml and Russian values-ru/strings.xml, content descriptions for icons/gauge, touch targets >= 48dp, layout usable at font scale 1.3x without clipping, and light+dark @Preview variants of TonicView with sample state."
  - "Architecture: use case ObserveTonicAnalysis has exactly one public suspend operator fun invoke(referenceA4Hz: Float): Flow<Result<TonicAnalysis>>, maps every failure to TonicError, never throws, and rethrows CancellationException. Domain/DSP code is pure Kotlin (no android.* imports). ViewModel depends only on use case(s); UiState is @Immutable with immutable collections; one-time effects use Channel; ViewModel/Screen collect with collectAsStateWithLifecycle()."
  - "Tests: UseCase scenario tests (note detection, cents/reference change, chord, single-note no-chord, silence timeout, permission failure, audio failure, cancellation); ViewModel tests with MainDispatcherRule and Turbine covering permission flow, start/stop, reference change, errors and retry; Compose smoke test for TonicView states."
outOfScope:
  - "Local persistence, history, saved settings, Room/DataStore"
  - "Network/API/cloud recognition, accounts, analytics, crash reporting"
  - "Audio recording, playback, audio-file import or export"
  - "Chord qualities other than major/minor triads (7th, sus, dim, aug, slash/inverted chords) and chord progressions"
  - "Polyphonic transcription or per-string/per-note chord breakdown"
  - "MIDI export, metronome, instrument presets, alternate temperaments"
  - "Landscape/tablet/foldable-specific layouts, widgets, Wear OS"
  - "Localization beyond English and Russian"
waivers: []
uxStates: [idle, listening, detecting, permissionRequired, permissionDenied, permissionPermanentlyDenied, error, retry, disabled]
designSystem: null
reviewMode: initial-full
findingsLedger: .agent-state/Tonic/review-ledger.md
navigation:
  destination: tonic
  needs: true
di:
  koinModule: tonicModule
  wiringPoint: App.kt
projectFacts: |
  Base package: com.tonic.app. Source root: app/src/main/java/com/tonic/app. Single module :app.
  Feature packages absent before generation; greenfield base scaffold exists (Gradle 9.6.0 wrapper, AGP 9.5.3,
  built-in Kotlin aligned via compose/serialization plugins at Kotlin 2.5.0, Compose BOM 2026.12.00,
  compileSdk/targetSdk 36, minSdk 26, JVM 17). Build commands need:
  JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew ...
  Version catalog: gradle/libs.versions.toml. Manifest declares RECORD_AUDIO, required microphone feature,
  android:name=".App" (App.kt to be created by di-engineer), Theme.Tonic, MainActivity.
  MainActivity calls AppTheme { AppNavGraph(modifier = Modifier.fillMaxSize()) } inside enableEdgeToEdge();
  AppTheme (core/ui/theme) and AppNavGraph (navigation) are to be created by presentation-engineer.
  AppTheme must accept `darkTheme: Boolean = isSystemInDarkTheme()` and `content: @Composable () -> Unit`.
  core/audio (owned by scaffold; do not modify):
    interface AudioFrameSource { fun frames(): Flow<AudioFrame> }
    class AudioFrame(val samples: ShortArray, val sampleRate: Int)
    class AudioCaptureException(message: String, cause: Throwable? = null) : Exception
    class AndroidAudioFrameSource(context: Context, ioDispatcher: CoroutineDispatcher) : AudioFrameSource
    -> cold flow; collecting starts AudioRecord (mono 16-bit PCM, 48 kHz, 8192-sample frames ~170 ms);
       cancelling stops and releases it. Throws SecurityException if RECORD_AUDIO is missing,
       AudioCaptureException on capture/configuration/read failure.
  core/di/DispatcherModule.kt (owned by scaffold): dispatcherModule with
    IO_DISPATCHER_QUALIFIER = "ioDispatcher" -> Dispatchers.IO,
    DEFAULT_DISPATCHER_QUALIFIER = "defaultDispatcher" -> Dispatchers.Default.
  There is NO repository and NO data layer (dataSource: none). ObserveTonicAnalysisUseCase injects
  core.audio.AudioFrameSource directly as its audio output port plus an injected CoroutineDispatcher for
  CPU-bound DSP; it must not import data/presentation or Android APIs.
  Dependencies available: compose BOM, activity-compose, lifecycle runtime/viewmodel compose,
  navigation-compose, material3, material-icons-extended, koin-android + koin-androidx-compose,
  coroutines-android, kotlinx-collections-immutable, kotlinx-serialization-json; tests: junit,
  coroutines-test, turbine, mockk, androidx junit/runner, compose ui-test-junit4/manifest.
  No Room, Retrofit or Paging dependencies. No design system exists (designSystem: null).
  Test-runner/device note: local.properties points to /home/nikita/Android/Sdk; AVD Medium_Phone API 36 exists.
  There is no git repository in /home/nikita/projects/tonic.
```

## Layer notes (non-normative, for dispatch)

- **Domain**: models, `TonicError`, pure-Kotlin DSP/analysis helpers and `ObserveTonicAnalysisUseCase`. No `domain/repository/` and no Repository interface because `dataSource: none`. DSP helpers may live in `domain/usecase/` (one class per file, under 1000 lines) or be private to the use case; do not add Android imports. Detail design is delegated to `domain-engineer`, subject to the frozen acceptance criteria.
- **Presentation/UI**: MVI artifacts, presentation models/mapper, ViewModel, Compose UI, strings (en + ru), theme (`core/ui/theme`), `core/ui/UiText.kt`, navigation config + `AppNavGraph`. Permission launcher/settings intent/system-state sync live in `TonicScreen`; one-time permission effects come from the ViewModel via Channel.
- **DI**: `feature/tonic/di/TonicModule.kt` (`tonicModule`) binds `AudioFrameSource` -> `AndroidAudioFrameSource(androidContext(), get(named(IO_DISPATCHER_QUALIFIER)))`, use case/analyzer, ViewModel; `App.kt` starts Koin with `dispatcherModule` + `tonicModule`. Build files change only if a required dependency is missing.
- **Test**: test-engineer owns all tests and `test-report.md`; run JVM tests via `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew test`; attempt `connectedDebugAndroidTest` if an emulator/device is available.
