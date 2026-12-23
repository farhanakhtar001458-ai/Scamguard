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
| 1 | Repository audit, branch, status doc | CTO | — | DONE |
| 2 | Gradle shell, theme, navigation, onboarding/privacy/dashboard/settings screens, debug build | Android Engineer | 1 | DONE — CI `assembleDebug` green (run 4, commit 02d2ae8) |
| 3 | Detection engine + normalizer + FSM/window/scorer + ≥100-scenario corpus + unit tests | Detection Engineer | 1 (independent) | DONE |
| 4 | Engine local verification run (kotlinc + JDK) | Detection/QA | 3 | DONE — 51/51 green (docs/evidence/local_detection_test_run.log) |
| 5 | ASR provider abstraction + system/demo providers + capability checker | Edge AI | 2 | DONE — system provider compiled green in CI; honest unavailable states coded |
| 6 | Audio capture + microphone foreground service + permissions UX | Android Engineer | 2, 5 | DONE in CI — FGS + AudioCapture compile/test green; on-device run still requires a physical device (blocked, documented) |
| 7 | Full UI: gauge, explanation, reality-check, incidents, model status, emergency | UI/UX | 2, 3 | DONE — 12 screens compile green in CI, en/hi 160 keys each |
| 8 | Guardian consent + relay client + backend (Node) + backend tests | Backend | 3 | PARTIAL — consent flow, minimal payload (unit-tested) and relay client done; Node relay service not started |
| 9 | Voluntary 15-min cool-off workflow + 1930/cybercrime.gov.in info | UI/UX | 7 | DONE |
| 10 | QA: full unit suite, privacy audit, lint, CI workflow, cloud build → APK | QA/Security | 2–9 | DONE (CI) — workflow green: detection tests + app unit tests + lintDebug + assembleDebug + APK structure check + sha256 |
| 11 | Integration fixes, release report, final status update | CTO | 10 | TODO |

## Milestone gates (prompts/06)

- Gate 1: buildable Android shell → CI `assembleDebug` green.
- Gate 2: detection engine tests pass → local run + CI run.
- Gate 3: offline ASR integration verified or exact blocker documented.
- Gate 4: supported audio input verified on device → **blocked: no physical device in sandbox; documented honestly.**
- Gate 5: UI, guardian and safety flows integrated.
- Gate 6: privacy/security and release tests pass.

## Implementation status (updated 2026-12-22, after detection gate + app source drop)

- Native Android application: Gradle scaffold + full app source tree written (41 Kotlin files across app + detection modules; AndroidManifest with microphone FGS type; en/hi resources, 160 keys each).
- Kotlin / Jetpack Compose screens: 12 destinations written (welcome, privacy consent, dashboard, monitoring+capabilities, risk gauge, guardian, incidents, cool-off, emergency, model status, settings, demo) plus global Reality Check overlay.
- Detection engine: **DONE and verified locally** — `tools/local_test/run_detection_tests.sh` → 51 passed, 0 failed; corpus gates met (rows=113, F1=0.982, FPR=0.000, RED fp=0/fn=0). Evidence: docs/evidence/local_detection_test_run.log.
- Offline ASR: system `SpeechRecognizer` provider implemented with honest states (on-device preference on API 33+, NETWORK_REQUIRED/UNAVAILABLE fallbacks). Bundled offline model: **NOT in this build — exact blocker recorded in ModelStatus screen and docs/ANDROID_CAPABILITIES.md** (model artifacts unreachable from the build environment; SpeechProvider abstraction is the integration point).
- Android audio integration: `AudioCapture` (AudioRecord 16 kHz mono PCM, memory-only buffers, explicit release) + microphone foreground service with visible stop action, permission-revocation handling, and a 2-second on-device mic self-test in the UI. Real-call capture of other apps remains impossible on Android — stated in UI copy.
- Guardian: consent flow + revocable consent with timestamp; `GuardianPayload` minimal JSON (6 allowed keys, no audio/transcripts — unit-tested); `RelayClient` https-only policy (unit-tested). Node relay backend: not started.
- Demo mode: scripted + free-text scenarios run through the real engine with a SIMULATED banner (TESTING_AND_DEMO.md acceptance).
- Automated tests: detection 51/51 local (verified command above); app unit tests written (GuardianPayloadTest, CoolOffFormatTest, RelayClientPolicyTest) — awaiting CI execution; Compose/lint/assembleDebug await CI (no local Android SDK).
- APK: not built yet — .github/workflows/android.yml runs `gradlew :detection:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`, verifies classes.dex/resources.arsc/AndroidManifest.xml in the APK, and archives sha256.

## Verified CI result (2026-12-22 — Gate 1 + Gate 2 on CI)

- Workflow `android-ci`, run number 4, run id 51182074572, head commit 02d2ae8 on arena/cfc9f7e5-scamguard: **conclusion = success** (every step green, fetched via `gh api .../actions/runs/51182074572`).
- Green steps include: `Run detection tests (JVM), app unit tests, lint, assemble debug APK`, `Upload debug APK`, `Verify APK structure` (requires classes.dex, resources.arsc, AndroidManifest.xml inside the APK), `Archive APK checksum`.
- Artifacts (via API): `kavachcall-debug-apk` = 16,592,253 bytes; `apk-sha256` = 234 bytes; `reports` = 53,543 bytes; none expired.
- The APK bytes live on GitHub Actions storage (blob.core.windows.net) which the sandbox network blocks — download from the repository's Actions page in a browser. Structure and sha256 were verified inside CI before upload.
- Two CI iterations were required and fixed: (1) invalid `RecognitionListener` overrides (`onVolumeChanged`, `onOnDeviceRecognitionResults` do not exist on API 26–35) removed; (2) workflow hardened to emit compile/test failure lines as GitHub annotations (readable via api.github.com).
- Honest limits: exact app unit-test counts are not retrievable through the API (log/artifact blobs are network-blocked); the test tasks' success is what CI reported. Local detection suite remains 51/51 (docs/evidence/local_detection_test_run.log).

## Phase 2 execution (2026-12-22) — Gates A & B

### Gate A — repository audit and baseline
- Local branch had been reset to the branch base between sessions; restored to the already-published tip `4830ca5` via `git reset --hard origin/arena/cfc9f7e5-scamguard` (no force-push, no history rewrite — the published history is unchanged).
- Wiped git-ignored toolchain rebuilt: `kotlin-compiler@2.0.21` (npm) + `jdk4py-17.0.9.2` manylinux wheel (PyPI), exec bits restored.
- Baseline: `tools/local_test/run_detection_tests.sh` → **51 passed, 0 failed** (before and after Gate B changes).
- Audit findings carried into Gate B+: silent network fallback in `SystemSpeechProvider`, no ASR privacy doc, no guardian backend, no instrumentation tests, no performance/security/release docs.

### Gate B — ASR privacy verification (done)
- New `RecognizerPolicy` (pure Kotlin): network-class errors **halt** with `NETWORK_REQUIRED` unless the user opts in (`allowNetworkRecognition`, default OFF) — no silent network fallback; permission revocation and shutdown make all later callbacks `Ignore`; bounded transient retries; `EXTRA_PREFER_ON_DEVICE` only in strict-offline mode.
- `SystemSpeechProvider` rewritten around the policy (delayed restarts re-check `running`; `onBufferReceived` zeroes platform buffers).
- New `AudioBufferPool` integrated into `AudioCapture`: zero-on-release, zero-on-reuse, `purge()` on shutdown.
- New user consent: Monitoring screen toggle "Network recognition (offline mode)" (bilingual, default OFF).
- New tests: `RecognizerPolicyTest` (11) + `AudioBufferPoolTest` (5) → **16 passed, 0 failed** local run; detection suite unaffected (**51/51**).
- Test defects found and fixed during the gate: `onInitFailure` after shutdown now `Ignore`s; purge-test held frames correctly.
- Deliverable: `docs/ASR_PRIVACY_VERIFICATION.md` (verified / unverified-on-device / unsupported).

### Gate C — guardian relay backend (done)
- New `backend/` (Node 22 + TypeScript + Express): `POST /api/guardian/alerts` + `GET /api/health`.
- Security: Bearer auth (timing-safe, env-only `RELAY_API_KEY`, fail-fast without it), strict **six-field** validation (any `audio`/`transcript`/extra field → 400), per-principal rate limit (429 + Retry-After), server-side idempotency on eventId (duplicate → 200 `duplicate`), bounded in-memory retention (cap 1000 / TTL 24 h, no disk), logs without consentToken or bodies.
- Honest delivery status: `accepted` + `delivery: queued_for_relay` — never claims a guardian was notified; **configuration blocker documented** (no notification-provider credentials exist here) in `backend/README.md`.
- Tests: `backend` `node:test` suite → **10 passed, 0 failed** locally (valid, unauthorized, missing field, audio field, transcript field, range checks, malformed JSON, duplicate suppression, rate limit, health).
- Android wiring: Guardian screen gained a user-entered **Relay API key** field (never embedded in the APK); `RelayClient` now authenticates with it; `GuardianRepository` reports `NOT_CONFIGURED` when key/url/token missing.
- CI: added `guardian-relay` job (`npm ci && npm test`) alongside the Android job.

### Gate D — instrumentation tests + device QA checklist (done, execution blocked honestly)
- New `app/src/androidTest/.../AppAndAudioInstrumentedTest.kt` (4 tests): app launch shows real string resources; consent defaults OFF on device (SharedPreferences read-back); audio capture without permission reports error and does not run; capture start/stop releases the microphone (requires `adb shell pm grant`).
- `app/build.gradle.kts`: added `ui-test-junit4` + `ui-test-manifest` (BOM-managed).
- CI now also compiles instrumented tests (`:app:assembleDebugAndroidTest`) so they cannot rot.
- `docs/DEVICE_QA_CHECKLIST.md`: 15-step manual matrix with exact `adb` commands; results row honestly records **"Not yet run — device unavailable in build environment"**. Physical-device tests are NOT claimed as passed.

### Gate E — performance benchmarks (done; device part blocked honestly)
- `tools/perf/EngineBenchmark.kt` — real JVM measurement, 20 000 samples: **mean 0.243 ms, p50 0.212 ms, p95 0.415 ms, p99 0.537 ms** (`docs/evidence/perf_engine_latency.txt`).
- Relay latency against a live local server — 300 accepted samples: **mean 1.509 ms, p50 1.112 ms, p95 2.507 ms, p99 5.179 ms**; a default-config run also showed 290× HTTP 429, proving the rate limiter (`docs/evidence/perf_relay_latency.txt`).
- `docs/PERFORMANCE_BENCHMARKS.md`: device metrics (ASR latency, startup, RAM, CPU, battery) explicitly **NOT MEASURED** — no device — with exact `adb` commands and an empty results table. No invented numbers.

### Gate F — formal security audit + release report (done)
- `docs/SECURITY_AUDIT.md`: 17 confirmed findings (single network client, https-only relay, six-field payload, no hardcoded secrets, backup off, exported surface minimal, minimal permissions, content-free logs, revocable consent, deletion paths, backend auth/rate-limit/idempotency, zeroed audio buffers, no silent network fallback, transcript retention OFF), 4 labelled assumptions, 7 open device-level checks (D1–D7).
- `docs/FINAL_RELEASE_REPORT.md` written with classification **INTERNAL TEST BUILD** (device + D1–D6 gates open → not production-ready).
- CI at this gate: run **51244463457** (commit `a57bcb5`) → **success** — detection tests, app unit tests (incl. 16 ASR-privacy tests), lint, `assembleDebug`, `assembleDebugAndroidTest` (instrumented tests compile), APK structure+sha256, guardian-relay 10-test job.

## Next action

Phase 2 gates A–F are complete. Outstanding product work: execute `docs/DEVICE_QA_CHECKLIST.md` on a physical device (gates D1–D6), provision notification-provider credentials for real guardian delivery, then re-classify the release. No merge to main without user approval.

## Important

This document records verified repository changes only. Prompt files and product specifications are not evidence that the corresponding product features have been implemented.
