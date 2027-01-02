# Tonic

**Tonic** — офлайн-тюнер и распознаватель аккордов для Android. Приложение слушает микрофон, определяет звучащую ноту с октавой (например, `E4`, `F#3`), показывает её частоту и отклонение в центах от ближайшей ступени равномерно темперированного строя, а также оценивает мажорное или минорное трезвучие (например, `Am`, `C`, `F#m`).

Приложение полностью автономно: не требует сети, аккаунтов и не сохраняет историю или настройки на устройство.

## Возможности

- **Тюнер**
  - Определение высоты тона в диапазоне **E2 (82.41 Гц) — C6 (1046.50 Гц)** с точностью лучше ±10 центов для чистых тонов.
  - Научная нотация с диезами (`C`, `C#`, `D`, … `B`), октава (C4 — средняя до).
  - Частота в герцах, отклонение в центах (−50…+50), полукруглая шкала настройки с иглой и зоной «в строю» (±5 центов), индикатор уровня входного сигнала.
  - Сглаживание: показывается только устойчивая нота; при тишине/шуме устаревшая нота очищается не позже чем через 1 секунду.
- **Экран настроек**
  - Настройка эталона A4 вынесена с главного экрана в отдельный экран настроек (иконка шестерёнки в заголовке главного экрана).
  - По умолчанию 440 Гц; меняется шагом 1 Гц в диапазоне **415…466 Гц** (оркестровый строй 442/443 Гц, барочный 415 Гц и т. п.).
  - При изменении эталона центы и нота пересчитываются; прослушивание продолжается, пока приложение активно, в том числе на экране настроек.
- **Аккорды**
  - 24 мажорных и минорных трезвучия от C до B.
  - Символ аккорда, качество (мажор/минор), уверенность распознавания; отдельное состояние «Аккорд не определён».
  - Одиночная нота с богатыми обертонами не принимается за аккорд.
- **Управление прослушиванием**
  - Постоянное прослушивание: захват микрофона автоматически запускается, когда приложение активно (при полученном разрешении), и останавливается при уходе в фон с освобождением `AudioRecord`; отдельной кнопки Listen/Stop нет.
  - Автоматическая остановка при ошибке и понятные состояния ошибок (нет разрешения, микрофон недоступен, неизвестная ошибка) с действием «Повторить».
- **Разрешение на микрофон**
  - Автоматический запрос `RECORD_AUDIO` при первом запуске (один раз), объяснение при отказе с кнопкой «Повторить», переход в системные настройки при постоянном отказе, синхронизация состояния при возврате в приложение.
- **Интерфейс**
  - Заголовок с логотипом-камертоном и надписью `tonic` в нижнем регистре рукописным шрифтом Caveat SemiBold (без подзаголовка); основной экран не требует прокрутки в обычных состояниях.
  - Переход между главным экраном и настройками — горизонтальная анимация с непрозрачным фоном обоих экранов и согласованным predictive back (при любом направлении свайпа переход идёт слева направо — экран настроек уходит вправо, главный экран возвращается слева — вместо стандартного уменьшения экрана), поэтому при свайпе «назад» содержимое экранов не накладывается друг на друга.
  - Material 3, светлая и тёмная темы, строки на английском и русском языках, поддержка увеличенных шрифтов (проверено 1.3×), content descriptions для шкалы и индикатора уровня, размеры целей ≥ 48 dp.
- **Приватность**
  - Нет сети, интернета и сторонних SDK; аудио обрабатывается локально и не записывается.

## Как пользоваться

1. Откройте приложение и разрешите доступ к микрофону при первом запуске — прослушивание начнётся автоматически и будет активно, пока приложение на переднем плане.
2. Сыграйте ноту или аккорд: на экране появятся нота с октавой, частота, отклонение в центах, стрелка шкалы и (при аккорде) карточка аккорда.
3. При необходимости откройте **Настройки** (иконка шестерёнки в правом верхнем углу) и выставьте эталон **Эталон A4** кнопками −/+ под свой ансамбль, затем вернитесь назад.
4. При уходе приложения в фон прослушивание останавливается автоматически и возобновляется при возвращении.

## Технологический стек

- **Язык:** Kotlin (Kotlin Compose compiler plugin 2.5.0), Java 17 target
- **UI:** Jetpack Compose, Material 3, Navigation Compose (type-safe destinations `NavigationConfig.Tonic` и `NavigationConfig.Settings`)
- **Архитектура:** MVI, Coroutines/Flow, Koin 4.2.2
- **Сборка:** Gradle 9.6.0, AGP 9.5.3, Compose BOM 2026.12.00
- **SDK:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37` + `compileSdkMinor = 2`
- **Тесты:** JUnit 4, kotlinx-coroutines-test, Turbine, MockK, Compose UI Test, AndroidX Test

> `compileSdk 37.2` требуется используемыми версиями Compose 1.13.1 / Navigation 2.10.2 (им нужен минимум 37.1). `targetSdk` при этом остаётся 36. Для сборки должен быть установлен Android SDK Platform 37.2 (`platforms/android-37.2`).

## Сборка и запуск

Требования:
- JDK 17 с компилятором (`javac`), например `/usr/lib/jvm/java-17-openjdk-amd64`
- Android SDK с платформами `android-36`, `android-37.2`, build-tools 36.0.0
- Файл `local.properties` с `sdk.dir=/путь/к/Android/Sdk`

```bash
# Сборка debug APK
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug --console=plain

# APK: app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.tonic.app/.MainActivity
```

Если Gradle видит устаревший toolchain после изменения окружения, остановите демоны и повторите:

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew --stop
```

### Тесты

```bash
# JVM-тесты (домен, ViewModel, маппер): 78 тестов
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest --console=plain

# Инструментальные тесты (Compose UI, Koin, MainActivity smoke): 24 теста
# Нужен запущенный эмулятор/устройство; при нескольких устройствах задайте ANDROID_SERIAL
ANDROID_SERIAL=emulator-5554 JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 \
  ./gradlew :app:connectedDebugAndroidTest --console=plain
```

Покрытие тестами: точность определения нот E2…C6 и центов, смена эталона A4, тишина/шум/транзиенты, все 24 трезвучия и отсутствие ложного аккорда на одиночной ноте с гармониками, маппинг ошибок и отмена, permission-сценарии и always-listening lifecycle (`AppActiveChanged`) в ViewModel, состояния экрана и forwarding событий в Compose, отсутствие кнопки Listen/Stop и заголовок-брендинг, навигация в настройки эталона A4 и обратно, запуск Koin и навигации.

## Структура проекта

```text
app/src/main/java/com/tonic/app/
├── App.kt                         # Application, запуск Koin (dispatcherModule + tonicModule)
├── MainActivity.kt                # enableEdgeToEdge + AppTheme { AppNavGraph() }
├── core/
│   ├── audio/                     # AudioFrameSource, AudioFrame, AndroidAudioFrameSource, AudioCaptureException
│   ├── di/DispatcherModule.kt     # IO/Default диспетчеры с qualifier'ами
│   └── ui/
│       ├── UiText.kt              # Resource/Dynamic текст
│       └── theme/                 # AppTheme, Color, Type (шрифт заголовка), Spacing
├── navigation/                    # NavigationConfig (Tonic, Settings), AppNavGraph с общим TonicViewModel
└── feature/tonic/
    ├── di/TonicModule.kt          # Koin-модуль фичи
    ├── domain/
    │   ├── error/TonicError.kt
    │   ├── model/                 # PitchClass, ChordQuality, DetectedNote, DetectedChord, TonicAnalysis
    │   └── usecase/               # ObserveTonicAnalysisUseCase + DSP-хелперы
    └── presentation/
        ├── mvi/                   # TonicUiState, TonicUiEvent, TonicUiEffect
        ├── model/                 # NoteUi, ChordUi, ChordQualityUi, PermissionStatusUi
        ├── mapper/TonicUiMapper.kt
        ├── viewmodel/TonicViewModel.kt
        └── ui/                    # TonicScreen, TonicView, SettingsScreen, SettingsView, component/* (включая TonicLogo), TonicPreviewSamples
```

Строковые ресурсы: `app/src/main/res/values/strings.xml` (English) и `values-ru/strings.xml` (Русский).
Шрифт заголовка: `app/src/main/res/font/caveat_semibold.ttf` (Caveat SemiBold, SIL Open Font License 1.1, текст лицензии — `docs/licenses/Caveat-OFL.txt`).

## Архитектура

- **Слои:** `presentation → domain` (data-слой отсутствует: приложению не нужны хранилище и сеть). Направление зависимостей одностороннее; `core/` не зависит от `feature/`.
- **Единственный UseCase:** `ObserveTonicAnalysisUseCase` с одной точкой входа
  `suspend operator fun invoke(referenceA4Hz: Float = 440f): Flow<Result<TonicAnalysis>>`.
  Он подписывается на core-порт `AudioFrameSource` и выполняет DSP на внедрённом диспетчере (`DEFAULT_DISPATCHER_QUALIFIER`).
- **Ошибки:** `SecurityException → TonicError.PermissionDenied`, `AudioCaptureException → TonicError.AudioUnavailable`, остальные → `TonicError.UnknownError`. `CancellationException` всегда пробрасывается до маппинга. В domain/presentation нет `throw`, `!!`, `runCatching` вокруг suspend-вызовов.
- **Аудио:** `AndroidAudioFrameSource` (в `core/audio`) захватывает моно PCM 16 бит, 48 кГц, кадрами по 8192 сэмпла (~170 мс), работает на `IO_DISPATCHER_QUALIFIER`, при отмене коллекции освобождает `AudioRecord`.
- **DSP (чистый Kotlin, без Android API):**
  - высота тона — YIN-подобный алгоритм (кумулятивная средняя нормализованная разность, параболическая интерполяция пика), гейтирование по RMS и устойчивости энергии;
  - сглаживание — 2 последовательных кадра на одну ноту, окно 3 кадра, удержание при пропадании тона 500 мс;
  - нотная математика — равномерная темперация относительно выбранного эталона A4, научные октавы, центы −50…+50;
  - аккорды — FFT с окном Ханна, спектральные пики, подавление гармоник (2×…16×) и сопоставление с шаблонами 24 мажорных/минорных трезвучий; аккорд считается устойчивым после 2 кадров и сбрасывается, когда кандидат пропадает;
  - все выходные значения санитизируются: NaN/Infinity не попадают в UI.
- **Presentation:** `TonicViewModel` зависит только от UseCase, владеет `StateFlow<TonicUiState>` и одноразовыми эффектами через `Channel<TonicUiEffect>` (`RequestMicrophonePermission`, `OpenAppSettings`, `OpenSettingsScreen`). Permission-состояние хранится во ViewModel; `TonicScreen` владеет системным launcher'ом, интентом настроек и синхронизацией разрешения при `ON_RESUME`, собирает состояние через `collectAsStateWithLifecycle()`. `AppNavGraph` создаёт один activity-scoped `TonicViewModel`, передаёт его в `TonicScreen` и `SettingsScreen`, задаёт горизонтальные slide-переходы `NavHost` (300 мс; обратный жест и predictive back всегда идут в сторону `SlideDirection.End` — слева направо в LTR — независимо от направления свайпа) и наблюдает lifecycle активности: `ON_START` → `AppActiveChanged(true)` (запуск прослушивания при выданном разрешении либо однократный запрос разрешения), `ON_STOP` → `AppActiveChanged(false)` (остановка захвата и освобождение микрофона). Благодаря этому эталон A4 общий для обоих экранов, а прослушивание автоматически поддерживается, пока приложение активно; шестерёнка в заголовке главного экрана отправляет `SettingsMenuClicked` → `OpenSettingsScreen`. `TonicView` и `SettingsView` — stateless.
- **DI:** `tonicModule`: `AudioFrameSource → AndroidAudioFrameSource`, `ObserveTonicAnalysisUseCase`, `TonicViewModel`; диспетчеры — через именованные qualifier'ы из `core/di/DispatcherModule.kt`.

## Ограничения и известные заметки

- Распознавание аккордов рассчитано на мажорные и минорные трезвучия в тесном расположении; широкие обращения, септаккорды, sus/dim/aug и прочие качества не поддерживаются.
- Полифоническая транскрипция (разложение аккорда по нотам) не выполняется.
- Порог удержания стабильной ноты — 2 кадра (~340 мс), поэтому одиночный короткий щелчок не отображается как нота.
- Не входит в scope: запись/воспроизведение аудио, история и сохранение настроек на устройство, сеть/облако, MIDI, метроном, пресеты инструментов, альтернативные строи, ландшафтные/планшетные раскладки, локали кроме английской и русской.
- Из код-ревью (неблокирующие MINOR, зафиксированы в `.agent-state/Tonic/review-ledger.md` как deferred):
  - `CR-7`: при быстром нажатии шестерёнки на главном экране сразу после возврата из настроек (пока не завершилась анимация pop) нажатие может быть проигнорировано из-за флага защиты от повторной навигации.
  - `CR-10`: непрозрачные фоны экранов и параметры переходов `NavHost` (включая predictive back) не проверяются пиксельными/поведенческими тестами; направление анимации подтверждено статически и smoke-сценарием навигации.
  - `CR-1` (выступ рисок шкалы), `CR-2` (остановка захвата в `ON_STOP`), `CR-3` (тест «трезвучие → тишина»), `CR-5` (round-trip эталона A4), `CR-6` (размер `TonicView.kt`), `CR-8` (очистка устаревшей ошибки при отзыве разрешения), `CR-9` (instrumented-тест lifecycle) и `CR-11` (guard возврата) устранены; `CR-13` закрыт по решению продукта — predictive back всегда идёт слева направо независимо от направления свайпа.

Документация процесса разработки и ревью: `.agent-state/Tonic/` (`contract.md`, `project-facts.md`, `signatures.md`, `class-registry.presentation.md`, `test-report.md`, `review-ledger.md`, `review-report.md`, `code-review-report.md`).
