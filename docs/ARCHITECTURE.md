# KavachCall Technical Architecture

## Preferred stack
- Native Android: Kotlin.
- UI: Jetpack Compose / Material 3.
- App architecture: MVVM with clear domain/data boundaries.
- Async: Coroutines and Flow.
- Local persistence: Room / SQLite.
- Speech: Vosk or whisper.cpp behind a provider interface.
- Optional semantic model: ONNX Runtime Mobile after baseline evaluation.
- Optional backend: Node.js/Express or FastAPI for guardian alert relay.
- Tests: JUnit and Android instrumented tests.

## Suggested Android project layout
```
app/src/main/java/com/kavachcall/
  MainActivity.kt
  KavachCallApplication.kt
  core/
    common/
    database/
    permissions/
  domain/
    model/
    repository/
    usecase/
  data/
    local/
    repository/
  feature/
    onboarding/
    dashboard/
    monitoring/
    detection/
    guardian/
    incidents/
    settings/
  service/
    audio/
    monitoring/
  ui/
    theme/
    components/
```

## Data flow
1. User explicitly starts a supported monitoring mode.
2. Android capability layer confirms whether the selected audio source is available.
3. Audio frames are processed in memory on-device.
4. Local ASR emits partial/final text.
5. Normalizer converts Devanagari, English and Hinglish variants to canonical forms.
6. Detection engine tracks timestamped evidence in a 90-second sliding window.
7. Risk scorer emits a typed result with score, tier, matched stages and explanation.
8. UI displays a calm warning appropriate to the tier.
9. If Red and guardian consent is active, the app may send minimum event metadata through the optional relay.
10. Raw audio buffers are released promptly; no raw audio is persisted or uploaded.

## Detection API (illustrative contract)
```kotlin
data class DetectionEvent(
  val id: String,
  val timestampMs: Long,
  val stage: CoercionStage,
  val confidence: Float,
  val evidenceReason: String,
  val source: InputSource
)

data class RiskResult(
  val score: Int,
  val tier: RiskTier,
  val matchedStages: Set<CoercionStage>,
  val reasons: List<String>,
  val evaluatedAtMs: Long
)
```

## Module boundaries
- Speech provider knows audio/model details but not UI.
- Detection engine accepts text/evidence and returns explainable results.
- UI observes ViewModels and never calculates risk itself.
- Database stores minimal derived metadata only.
- Guardian service sends minimal events and never receives raw audio.
- Android capability layer owns platform-specific permission and source checks.

## Backend
The backend is optional and is not required for local detection. It may store guardian configuration and deliver consented alert metadata. Secrets must remain server-side.

## Resilience
- Detection works without internet.
- ASR/model failure must show a clear status.
- Notification failure must not interrupt local warnings.
- Permission revocation must stop capture.
- Low-memory conditions must release model/audio resources safely.
