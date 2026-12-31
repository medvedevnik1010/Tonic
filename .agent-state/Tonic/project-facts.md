# project-facts.md

## 1. Package

- Base package: `com.tonic.app`
- Source root: `app/src/main/java/com/tonic/app`
- Application ID / namespace: `com.tonic.app`
- Modules: single Gradle module `:app` (`settings.gradle.kts`)

## 2. Features

- `feature/`: `absent`
- Existing feature directories: none

## 3. Core modules

### `core/audio`
Path: `app/src/main/java/com/tonic/app/core/audio`

- `AudioFrameSource.kt` — `AudioFrameSource` interface exposing `frames(): Flow<AudioFrame>`.
- `AndroidAudioFrameSource.kt` — Android microphone implementation of `AudioFrameSource`. Constructor takes `Context` and `CoroutineDispatcher`. Captures mono 16-bit PCM at 48 kHz in 8192-sample frames (~170 ms), runs on the supplied dispatcher, requires `RECORD_AUDIO`, throws `SecurityException` when permission is absent and `AudioCaptureException` on capture/configuration failure.
- `AudioFrame.kt` — `AudioFrame(samples: ShortArray, sampleRate: Int)`.
- `AudioCaptureException.kt` — `AudioCaptureException(message: String, cause: Throwable? = null) : Exception`.

### `core/di`
Path: `app/src/main/java/com/tonic/app/core/di`

- `DispatcherModule.kt` — qualifier constants and `dispatcherModule` Koin module:
  - `IO_DISPATCHER_QUALIFIER = "ioDispatcher"`
  - `DEFAULT_DISPATCHER_QUALIFIER = "defaultDispatcher"`
  - `single<CoroutineDispatcher>(named(IO_DISPATCHER_QUALIFIER)) { Dispatchers.IO }`
  - `single<CoroutineDispatcher>(named(DEFAULT_DISPATCHER_QUALIFIER)) { Dispatchers.Default }`

### Other core modules
- `core/ui`: `absent` (`AppTheme` is imported by `MainActivity` from `com.tonic.app.core.ui.theme.AppTheme`, but no source file exists)
- `navigation`: `absent` (`AppNavGraph` is imported by `MainActivity` from `com.tonic.app.navigation.AppNavGraph`, but no source file exists)

## 4. DI

- Koin module names:
  - `dispatcherModule` — `app/src/main/java/com/tonic/app/core/di/DispatcherModule.kt`
- Koin module files for features: `absent`
- Koin startup location: `absent`
- `App.kt`: `absent`
- `AndroidManifest.xml` declares `android:name=".App"` on `<application>`, referencing `com.tonic.app.App`; that class is `absent`.
- Dependencies present: `koin-android` and `koin-androidx-compose` version `4.2.2`.

## 5. Dependencies

From `gradle/libs.versions.toml` and `app/build.gradle.kts`:

### Versions
- AGP: `9.5.3`
- Kotlin: `2.5.0`
- Compose BOM: `2026.12.00`
- Core KTX: `1.20.0`
- Activity Compose: `1.13.1`
- Lifecycle: `2.11.1`
- Navigation Compose: `2.10.2`
- Koin: `4.2.2`
- Coroutines: `1.11.0`
- Immutable Collections: `0.5.2`
- Serialization JSON: `1.13.0`
- JUnit: `4.13.2`
- AndroidX JUnit: `1.3.0`
- AndroidX Test Runner: `1.7.0`
- Turbine: `1.2.1`
- MockK: `1.14.13`

### Relevant libraries
- Compose:
  - `androidx-compose-bom`
  - `androidx-compose-ui`
  - `androidx-compose-ui-graphics`
  - `androidx-compose-ui-tooling-preview`
  - `androidx-compose-material3`
  - `androidx-compose-material-icons-extended`
  - `androidx-compose-ui-tooling` (`debugImplementation`)
  - `androidx-compose-ui-test-junit4` (`androidTestImplementation`)
  - `androidx-compose-ui-test-manifest` (`debugImplementation`)
- Lifecycle / Activity / Navigation:
  - `androidx-activity-compose`
  - `androidx-lifecycle-runtime-compose`
  - `androidx-lifecycle-viewmodel-compose`
  - `androidx-navigation-compose`
- DI:
  - `koin-android`
  - `koin-androidx-compose`
- Coroutines / collections / serialization:
  - `kotlinx-coroutines-android`
  - `kotlinx-coroutines-test` (`testImplementation`)
  - `kotlinx-collections-immutable`
  - `kotlinx-serialization-json`
- Testing:
  - `junit` (`testImplementation`)
  - `turbine` (`testImplementation`)
  - `mockk` (`testImplementation`)
  - `androidx-junit` (`androidTestImplementation`)
  - `androidx-test-runner` (`androidTestImplementation`)
- Build plugins:
  - `android-application`
  - `kotlin-compose`
  - `kotlin-serialization`

### Absent dependencies
- Room: `absent`
- Retrofit: `absent`
- Paging: `absent`

### Build configuration
- `compileSdk = 37` with `compileSdkMinor = 2` (updated from 36 after generation: Compose 1.13.1 / navigation 2.10.2 require compileSdk >= 37.1; Android SDK Platform 37.2 installed in `/home/nikita/Android/Sdk/platforms/android-37.2`)
- `minSdk = 26`
- `targetSdk = 36`
- Java source/target compatibility: `17`
- `buildFeatures.compose = true`
- Kotlin serialization plugin applied in `app/build.gradle.kts`

## 6. Database

- Room database class: `absent`
- Current schema version: `absent`
- Migrations directory: `absent`
- Room dependencies: `absent`

## 7. Navigation

- `AppNavGraph` location: `absent` as a source file. `app/src/main/java/com/tonic/app/MainActivity.kt` imports `com.tonic.app.navigation.AppNavGraph` and calls:
  ```kotlin
  AppNavGraph(modifier = Modifier.fillMaxSize())
  ```
- Destination registration: `absent` (no navigation source files exist)
- Navigation dependency present: `androidx-navigation-compose` version `2.10.2`

## 8. Existing layer signatures

Task type is `full-feature`; no feature layers exist and no layer is being preserved as a layer-only input.

Existing core contracts available to the feature:

```kotlin
package com.tonic.app.core.audio

interface AudioFrameSource {
    fun frames(): Flow<AudioFrame>
}

class AudioFrame(
    val samples: ShortArray,
    val sampleRate: Int,
)

class AudioCaptureException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class AndroidAudioFrameSource(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : AudioFrameSource
```

```kotlin
package com.tonic.app.core.di

const val IO_DISPATCHER_QUALIFIER = "ioDispatcher"
const val DEFAULT_DISPATCHER_QUALIFIER = "defaultDispatcher"

val dispatcherModule: Module
```

Existing presentation / domain / feature UI / feature DI signatures: `absent`.

## 9. Conventions

- Package root is `com.tonic.app`; source files live under `app/src/main/java/com/tonic/app`.
- Core code is organized as `com.tonic.app.core.<module>` (`core/audio`, `core/di`).
- No feature package convention exists yet because `feature/` is absent.
- Koin modules use top-level `val <name>Module = module { ... }` declarations in `core/di`; dispatchers are registered as `single` with `named(...)` qualifiers defined as top-level `const val`.
- Android audio capture is abstracted behind `core/audio/AudioFrameSource`; platform implementation is `AndroidAudioFrameSource` using constructor injection of `Context` and `CoroutineDispatcher`.
- `MainActivity` is the launcher activity and Compose entry point, using `enableEdgeToEdge()` and:
  ```kotlin
  setContent {
      AppTheme {
          AppNavGraph(modifier = Modifier.fillMaxSize())
      }
  }
  ```
- Entry-point package references used by `MainActivity`:
  - `com.tonic.app.core.ui.theme.AppTheme` — file `absent`
  - `com.tonic.app.navigation.AppNavGraph` — file `absent`
- Manifest declares:
  - `android:name=".App"` — class `absent`
  - `android:name=".MainActivity"` — `app/src/main/java/com/tonic/app/MainActivity.kt`
  - Permission `android.permission.RECORD_AUDIO`
  - Required feature `android.hardware.microphone`
- XML theme `Theme.Tonic` exists for light and night modes; light launch background is `#F7F3EA`; app name is `Tonic`.
- Build uses a single `:app` module, version catalog aliases from `gradle/libs.versions.toml`, Kotlin official code style, and JVM 17.
- Test source directories: `absent` (`app/src/test` and `app/src/androidTest` do not exist).
