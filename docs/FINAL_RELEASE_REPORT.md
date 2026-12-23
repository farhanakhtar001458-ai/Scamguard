# KavachCall — Final release report (Phase 2)

Date: 2026-12-22 · Branch: `arena/cfc9f7e5-scamguard` · Report head: `a57bcb5` (+ this commit)

## Release classification: **INTERNAL TEST BUILD**

Not a RELEASE CANDIDATE and not PRODUCTION READY: physical-device testing
(`docs/DEVICE_QA_CHECKLIST.md`) and device-level security checks (D1–D6 in
`docs/SECURITY_AUDIT.md`) remain unexecuted, and no notification-provider
credentials exist for real guardian delivery.

---

## 1. Implemented features (verified against code this session)

- Three-stage coercion detection engine (30/35/35, 90 s window, multi-stage gates,
  benign suppression, explainable reasons, Hindi/English/Hinglish normalization) —
  independent `:detection` module.
- 12-screen Compose app (onboarding/privacy, dashboard, monitoring + capability
  truth, risk gauge + explanation, Reality Check overlay, guardian consent,
  incidents, 15-min cool-off, emergency, model status, settings, labelled demo).
- Assisted monitoring: consent-gated mic FGS (microphone type, visible stop),
  `AudioCapture` + zeroing `AudioBufferPool`, platform `SpeechRecognizer` provider
  behind `RecognizerPolicy` — **no silent network fallback** (opt-in toggle, default OFF).
- Guardian: revocable consent, six-field `GuardianPayload`, user-entered relay API key,
  https-only `RelayClient`, delivery status incl. failure reasons.
- Guardian relay backend (`backend/`): HTTPS-deployment-ready Express service with
  Bearer auth, strict validation, rate limiting, server-side idempotency, bounded
  in-memory retention, honest `accepted/queued_for_relay` status.
- Voluntary cool-off (explicitly not a banking lock), 1930 + cybercrime.gov.in paths,
  bilingual en/hi resources (162 keys each), senior-friendly typography.
- CI: Android job (tests + lint + APK + instrumented-test compile + structure check)
  and guardian-relay job.

## 2. Verified test results (exact)

| Suite | Command / run | Result |
|---|---|---|
| Detection engine (local) | `tools/local_test/run_detection_tests.sh` | **51 passed, 0 failed** (exit 0; corpus 113 rows, F1 0.982, FPR 0.000, RED fp=0/fn=0) |
| ASR privacy + buffer (local) | kotlinc harness on `RecognizerPolicyTest` + `AudioBufferPoolTest` | **16 passed, 0 failed** |
| App unit tests (CI) | `:app:testDebugUnitTest` (run 9) | green (5 classes: policy/buffer/payload/cooldown/relay-policy; per-method counts not API-retrievable — see limits) |
| Instrumented tests (CI compile only) | `:app:assembleDebugAndroidTest` (run 9) | compiles; **not executed** (no device) |
| Lint (CI) | `:app:lintDebug` (`abortOnError=false`) | green; warnings archived in `reports` artifact |
| Guardian relay (local + CI) | `cd backend && npm test` | **10 passed, 0 failed** both places |
| Full CI | run **51244463457** (`a57bcb5`), jobs: Gradle + Guardian relay | **both success** |

Raw evidence: `docs/evidence/local_detection_test_run.log`, `docs/evidence/perf_*.txt`.

## 3. Build and APK information

- Workflow run 9 (51244463457): artifact `kavachcall-debug-apk` = **16,601,903 bytes**;
  `apk-sha256` artifact (235 B); `reports` artifact (56,276 B). Structure step verified
  `classes.dex`, `resources.arsc`, `AndroidManifest.xml` inside the APK and recorded sha256.
- Toolchain: AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, Compose BOM 2024.10.01, JDK 17 (Temurin).
- SDK range: minSdk 26 / target+compile 35. No release signing configured (by design — no secrets in repo).
- APK bytes are on GitHub Actions artifact storage (download from the Actions page);
  they cannot be pulled into this sandbox (blob host blocked).

## 4. Security audit findings

See `docs/SECURITY_AUDIT.md`: **17 confirmed** (no audio/transcript egress path,
https-only relay, six-field payload, no embedded secrets, backup disabled, minimal
exported surface and permissions, content-free logs, revocable consent, deletion
paths, backend auth/rate-limit/idempotency, zeroed audio buffers, no silent network
fallback), **4 assumptions** (supply chain, OEM recognizer variance, in-memory store,
deployment TLS), **7 open device checks** (D1–D7).

## 5. Privacy verification findings

See `docs/ASR_PRIVACY_VERIFICATION.md`: verified-on-device-processing (code+tests),
platform-supported-but-unverified (PREFER_ON_DEVICE honouring — needs device),
unsupported (other-app call audio; bundled offline model — exact blocker documented).
Transcript retention and local history default OFF; mic consent default OFF.

## 6. Performance results

See `docs/PERFORMANCE_BENCHMARKS.md` — real numbers only:
- Detection engine (JVM, 20 000 samples): p50 **0.212 ms**, p95 **0.415 ms**, p99 **0.537 ms**.
- Relay (loopback, 300 accepted): p50 **1.112 ms**, p95 **2.507 ms**, p99 **5.179 ms**.
- Device metrics (ASR latency, startup, RAM, CPU, battery): **NOT MEASURED — no device;
  commands provided, no numbers invented.**

## 7. Android compatibility

- Declared: minSdk 26, targetSdk 35, portrait, microphone FGS type declared with
  `FOREGROUND_SERVICE_MICROPHONE` (API 34+ requirement), POST_NOTIFICATIONS handled.
- Verified: compiles and packages against SDK 35 in CI; instrumented tests compile.
- Unverified: behaviour on actual API 26–35 devices/OEM skins (no device run).

## 8. Known defects / limitations

1. Bundled offline ASR model absent (blocker documented; platform recognizer used).
2. Guardian delivery ends at `queued_for_relay` — no provider credentials → no real
   notification (documented, not faked).
3. Lint warnings exist (non-blocking per config); triage backlog.
4. Instrumented tests exist but have never executed.
5. Compose UI has no automated screenshot/semantic test suite beyond launch test.

## 9. Physical-device test status

**NOT RUN — no physical device or emulator in this environment.** Checklist + exact
commands: `docs/DEVICE_QA_CHECKLIST.md` (15 scenarios + measurement commands);
results table honestly records “Not yet run”.

## 10. Remaining blockers

| Blocker | Impact |
|---|---|
| No physical device/emulator | Gates D1–D6, performance table, Gate 4/6 product gates |
| No notification-provider credentials | Real guardian delivery |
| Offline model artifacts unreachable | True offline ASR (integration point ready) |
| Release keystore (correctly not in repo) | Any signed release build |

## 11. Release recommendation

**INTERNAL TEST BUILD.** Ship to internal testers with this report; run the device
QA checklist and close security checks D1–D6; then re-evaluate for RELEASE CANDIDATE.
Do not label production-ready until device, security and privacy gates are verified.
No merge to `main` without explicit user approval.
