# Development Status

Last updated: 2026-12-22 (Phase 0 audit complete — implementation in progress)

## Repository audit (verified 2026-12-22)

- Repository: `farhanakhtar001458-ai/Scamguard` (product: KavachCall)
- Default branch: `main` (HEAD `7791c4c`, merge of PR #1 adding the prompt/spec library)
- Working branch for implementation: `arena/cfc9f7e5-scamguard` (branched from `7791c4c`; session branch — serves as the feature branch required by MASTER_PROMPT §5; no other branch will be created or pushed to)
- Tracked files at audit: `MASTER_PROMPT.md`, `PROMPTS_INDEX.md`, `README.md`, `LICENSE`, six files in `docs/`, six files in `prompts/`.
- **No application code exists yet**: no Gradle settings/build files, no `AndroidManifest.xml`, no Kotlin sources, no tests, no CI. The repository is a documentation-only starter; a native Android project must be initialized (per MASTER_PROMPT §5).
- `docs/DEVELOPMENT_STATUS.md` previously stated implementation status "Not implemented" — confirmed accurate at audit time.

### Build environment audit (sandbox)

| Tool | Status |
|---|---|
| Java / JDK | Not preinstalled. **Installed locally:** Temurin JRE 17.0.9 (from PyPI `jdk4py` wheel, extracted under `tools/jdk/`, git-ignored) |
| Gradle | Not preinstalled. Gradle wrapper (`gradlew`, `gradle-wrapper.jar`, pinned to Gradle 8.9 final) fetched from `gradle/gradle` @ `v8.9.0` via GitHub API. Local execution of Gradle is blocked (see network limits); Gradle runs in CI |
| Android SDK | Not present, cannot be installed locally (see network limits) |
| Kotlin | Not preinstalled. **Installed locally:** Kotlin compiler 2.0.21 (npm `kotlin-compiler@2.0.21`, git-ignored under `tools/kotlinc/`), verified compiling and running a test program with JDK 17 |
| Node.js | v22.22.3 present — used for the optional guardian relay backend and its tests |
| Python | 3.11.2 present — used for corpus metrics and APK verification scripts |
| `gh` CLI | Authenticated as repo owner — used to orchestrate GitHub Actions and fetch artifacts |

### Network audit (critical constraint)

Outbound access is restricted to `github.com`, `codeload.github.com`, `api.github.com`, `registry.npmjs.org`, `pypi.org`, `files.pythonhosted.org`.
Verified **unreachable**: `dl.google.com` (Android SDK), `services.gradle.org` (Gradle distributions), `repo1.maven.org` / `maven.google.com` (all Maven dependencies), `release-assets.githubusercontent.com` (GitHub release binaries such as JDK/kotlinc zips).

**Consequence (honest statement):** a full Android Gradle build cannot run *inside this sandbox* because the Android SDK and every Maven dependency (AGP, Kotlin plugin, Compose, Room, …) live on hosts that are blocked. The MASTER_PROMPT sanctions the alternative: *"use a reproducible cloud build workflow if local Android SDK is unavailable"*. Therefore:

1. The Android build/tests run on **GitHub Actions** (push-triggered workflow committed in this repo; GitHub's runners have unrestricted network).
2. The detection engine (pure Kotlin/JVM) is additionally compiled and **tested locally** with the locally installed `kotlinc` + JDK, so engine test evidence does not depend on CI.
3. The guardian backend and its tests run locally on Node.
4. No build success, APK, benchmark or test result will ever be reported unless it was actually produced by a real run.

## Architecture and dependency plan (Phase 0 output)

- Gradle multi-module project: `:app` (Android, Kotlin + Compose + Material 3, MVVM) and `:detection` (pure Kotlin/JVM, zero Android dependencies — independently testable).
- Package root `com.kavachcall`; layout follows `docs/ARCHITECTURE.md` (`core/`, `domain/`, `data/`, `feature/`, `service/`, `ui/`).
- Build versions: Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, KSP 2.0.21-1.0.27, compileSdk/targetSdk 35, minSdk 26, Compose BOM 2024.10.01, Room 2.6.1, Navigation 2.8.4, Lifecycle 2.8.7, Coroutines 1.8.1, JUnit 4.13.2.
- Async: coroutines/Flow. Persistence: Room (event metadata only, opt-in consent). DI: manual service locator in `KavachCallApplication` (Hilt not justified for MVP size).
- Speech: provider abstraction (`SpeechProvider`); providers implemented: demo transcript provider (labelled simulated), Android system `SpeechRecognizer` provider (with `EXTRA_PREFER_ON_DEVICE` preference on API 33+, capability reported honestly), raw-chunk pipeline reserved for Vosk/whisper.cpp. **Exact blocker for bundled Vosk/whisper models:** model binaries and the Vosk AAR are hosted on domains blocked in this sandbox (`alphacephei.com`, Maven/JitPack) — cannot be fetched, compiled or verified here; wiring steps documented in `docs/ANDROID_CAPABILITIES.md` and status below.
- Audio: `AudioRecord` (16 kHz mono PCM, in-memory buffers, prompt release) inside a microphone-typed foreground service with visible stop control. No third-party call downlink capture will be claimed.

## Android capability risks (Phase 0)

1. **No third-party call audio**: cellular/WhatsApp/etc. downlink is not accessible to a normal app — UI must never show "live call monitoring"; assisted mic mode + demo mode only.
2. **FGS type microphone** requires `FOREGROUND_SERVICE_MICROPHONE` on targetSdk 34+; background start restrictions apply; system mic indicator cannot be suppressed (and must not be).
3. **System ASR availability varies by OEM**; on-device recognition is only guaranteed where the OEM ships a model — surfaced via runtime capability checks, never assumed.
4. **Physical-device performance/latency/battery numbers cannot be measured in this sandbox** — no device attached; these remain unmeasured and will be reported as such.

## Module contracts (Phase 0)

- `:detection` public API: `CoercionEngine.ingest(text, timestampMs, sourceMode): RiskResult`, `evaluate(atMs)`, `reset()`; types `RiskResult(score, tier, matchedStages, reasons, stageScores, evaluatedAtMs, gated, gateReason)`, `CoercionStage`, `RiskTier`, `DetectionConfig`.
- Exact scoring rule (documented here per MASTER_PROMPT §6 Phase 1): per-stage evidence = sum of unique matched phrase weights in the 90 s window, capped at 100; total = `round(0.30·s1 + 0.35·s2 + 0.35·s3)`; tiers by score (30/60/80) with **hard gates** — 1 matched stage → max AMBER; 2 stages → max ORANGE; RED requires all 3 stages and score ≥ 80. A lone keyword can never produce RED. Benign-context utterances (news/education/entertainment markers) are suppressed. Duplicate (stage, pattern) hits within 10 s only refresh timestamps.
- `app` consumes `:detection` only through ViewModels; UI never computes risk. Guardian relay payload = minimal event metadata only (no audio, no transcripts).

## Task checklist (Phase 0 — owners are roles; executed sequentially by one agent because this environment provides no subagent execution, per prompts/06)

| # | Task | Owner role | Depends on | Status |
|---|---|---|---|---|
| 1 | Repository audit, branch, status doc | CTO | — | DONE (this milestone) |
| 2 | Gradle shell, theme, navigation, onboarding/privacy/dashboard/settings screens, debug build | Android Engineer | 1 | TODO |
| 3 | Detection engine + normalizer + FSM/window/scorer + ≥100-scenario corpus + unit tests | Detection Engineer | 1 (independent) | TODO |
| 4 | Engine local verification run (kotlinc + JDK) | Detection/QA | 3 | TODO |
| 5 | ASR provider abstraction + system/demo providers + capability checker | Edge AI | 2 | TODO |
| 6 | Audio capture + microphone foreground service + permissions UX | Android Engineer | 2, 5 | TODO |
| 7 | Full UI: gauge, explanation, reality-check, incidents, model status, emergency | UI/UX | 2, 3 | TODO |
| 8 | Guardian consent + relay client + backend (Node) + backend tests | Backend | 3 | TODO |
| 9 | Voluntary 15-min cool-off workflow + 1930/cybercrime.gov.in info | UI/UX | 7 | TODO |
| 10 | QA: full unit suite, privacy audit, lint, CI workflow, cloud build → APK | QA/Security | 2–9 | TODO |
| 11 | Integration fixes, release report, final status update | CTO | 10 | TODO |

## Milestone gates (prompts/06)

- Gate 1: buildable Android shell → CI `assembleDebug` green.
- Gate 2: detection engine tests pass → local run + CI run.
- Gate 3: offline ASR integration verified or exact blocker documented.
- Gate 4: supported audio input verified on device → **blocked: no physical device in sandbox; documented honestly.**
- Gate 5: UI, guardian and safety flows integrated.
- Gate 6: privacy/security and release tests pass.

## Implementation status

- Native Android application: Not implemented (this milestone = Phase 0 only).
- Kotlin / Jetpack Compose screens: Not implemented.
- Detection engine: Not implemented.
- Offline ASR: Not implemented.
- Android audio integration: Not implemented.
- Guardian backend: Not implemented.
- APK: Not built.
- Automated tests: Not run (toolchain smoke test only: `kotlinc` compiled and ran a hello program under JDK 17 — recorded above).

## Next action

Phase 1: initialize the Gradle project (task 2), then proceed through tasks 3–11 in dependency order, updating this file at every gate with verified command results.

## Important

This document records verified repository changes only. Prompt files and product specifications are not evidence that the corresponding product features have been implemented.
