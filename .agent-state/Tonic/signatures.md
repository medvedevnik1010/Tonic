# Tonic domain signatures

Package root: `com.tonic.app.feature.tonic.domain`.
There is no `domain/repository` and no Repository interface (`dataSource: none`).

## Error (`com.tonic.app.feature.tonic.domain.error`)

```kotlin
sealed class TonicError : Exception() {
    data object PermissionDenied : TonicError()
    data object AudioUnavailable : TonicError()
    data class UnknownError(val throwable: Throwable) : TonicError()
}
```

- `SecurityException` -> `TonicError.PermissionDenied`
- `com.tonic.app.core.audio.AudioCaptureException` -> `TonicError.AudioUnavailable`
- any other failure -> `TonicError.UnknownError(throwable)`
- `CancellationException` is rethrown and never mapped.

## Models (`com.tonic.app.feature.tonic.domain.model`)

```kotlin
enum class PitchClass(val semitone: Int) {
    C(0),
    C_SHARP(1),
    D(2),
    D_SHARP(3),
    E(4),
    F(5),
    F_SHARP(6),
    G(7),
    G_SHARP(8),
    A(9),
    A_SHARP(10),
    B(11),
}

enum class ChordQuality {
    MAJOR,
    MINOR,
}

data class DetectedNote(
    val pitchClass: PitchClass,
    val octave: Int,
    val frequencyHz: Float,
    val cents: Float,
    val confidence: Float,
)

data class DetectedChord(
    val root: PitchClass,
    val quality: ChordQuality,
    val confidence: Float,
)

data class TonicAnalysis(
    val note: DetectedNote?,
    val chord: DetectedChord?,
    val inputLevel: Float,
)
```

Model semantics:

- Scientific pitch notation: C4 = middle C (MIDI 60), A4 = MIDI 69. `octave` is the scientific octave of the nearest note.
- `DetectedNote.cents`: deviation of `frequencyHz` from the nearest note under the active A4 reference, in `[-50, 50]` (`0` when exact). `confidence` and `inputLevel` are in `0f..1f`.
- `DetectedNote`, `DetectedChord` and `inputLevel` never contain NaN or Infinity.
- `TonicAnalysis.note` is `null` when no stable pitch is held; `TonicAnalysis.chord` is `null` when no triad is certain (it may be `null` while `note` is non-null).

## UseCases (`com.tonic.app.feature.tonic.domain.usecase`)

```kotlin
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.model.TonicAnalysis
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow

class ObserveTonicAnalysisUseCase(
    private val audioFrameSource: AudioFrameSource,
    private val analysisDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(
        referenceA4Hz: Float = 440f,
    ): Flow<Result<TonicAnalysis>>
}
```

- Constructor is public: pass `AudioFrameSource` and the dispatcher (DI: `get(named(DEFAULT_DISPATCHER_QUALIFIER))`).
- `invoke` is the only public member of the use case.
- Emits one `Result<TonicAnalysis>` per `AudioFrame` of `audioFrameSource.frames()`.
- A new analyzer/smoothing state is created for every collection, so restarts and A4 reference changes never leak stale note/chord state.
- Failures are emitted as `Result.failure(TonicError)` via `Flow.catch`; `CancellationException` is rethrown before mapping. The flow never throws for domain/audio failures.
- Non-finite or non-positive `referenceA4Hz` falls back to `440f`.
- Note stability: a note needs 2 consecutive frames on the same nearest note; frequency is averaged over up to 3 frames; a stable note is held for up to 500 ms of missing pitch (audio-frame time) before clearing.
- Chord stability: a triad needs 2 consecutive consistent frames; absence of a candidate clears the chord immediately.
- Chord detection covers the 24 major/minor triads (roots C..B) and suppresses harmonics of lower fundamentals so a single harmonic-rich note yields no chord.

## Internal helpers (not public API, not for DI/presentation)

All in `com.tonic.app.feature.tonic.domain.usecase`, all `internal`:

- `NoteMath` (equal-tempered note/cents math)
- `PitchEstimate`, `PitchDetector` (YIN-style fundamental estimator)
- `PitchSmoother` (stability/smoothing/hold timeout)
- `Fft`, `SpectralPeak`, `ChordDetector` (spectral triad detector)
- `TonicAudioAnalyzer` (per-stream coordinator used by the use case)

Only `ObserveTonicAnalysisUseCase` and the `domain/model` / `domain/error` types above are public.
