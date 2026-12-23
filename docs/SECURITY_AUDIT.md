# Formal security audit — KavachCall (Gate F)

Date: 2026-12-22 · Branch: `arena/cfc9f7e5-scamguard` · Reviewer role: Security Engineer (CTO session).
Method: static code review + verification commands run in this session + automated tests.
Three categories: **[C] confirmed** (verified here), **[A] assumption** (code-review inference,
runtime not proven), **[D] device-required** (cannot be verified without a physical device).

---

## 1. Confirmed findings (verified in this session)

| ID | Area | Finding | Evidence |
|---|---|---|---|
| C1 | Network egress | The app has exactly **one** network-capable class: `RelayClient`. `AudioCapture`/`SystemSpeechProvider` contain no network APIs. | `grep -rln "HttpURLConnection\|OkHttp\|Retrofit\|Socket\|URL(" app/src/main/java/` → `RelayClient.kt` only |
| C2 | Transport policy | Relay URLs must be `https://` (or `http://localhost/127.0.0.1` for dev); plaintext remote URLs are rejected before any I/O. | `RelayClientPolicyTest` (2 tests, CI-green) |
| C3 | Payload minimization | Guardian payload contains **exactly** six whitelisted keys; `audio`/`transcript`/`text` material is asserted absent. | `GuardianPayloadTest` (6 tests) |
| C4 | Secrets | No hardcoded high-entropy credentials in app/backend sources. Backend refuses to start without env `RELAY_API_KEY` (≥16 chars). Android relay key is user-entered at runtime — never compiled into the APK. | secrets grep (clean) + `backend/src/config.ts` fail-fast + Guardian screen field |
| C5 | Backup | `allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules` set → DB/prefs not included in cloud/device transfer. | `AndroidManifest.xml` |
| C6 | Exported attack surface | Only `MainActivity` is exported (launcher, required). `MonitoringService` `exported="false"`. | manifest grep |
| C7 | Permissions | Exactly six: `RECORD_AUDIO`, `INTERNET`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, `POST_NOTIFICATIONS`, `VIBRATE` — each maps to a documented feature; mic is consent-gated in UI before use. | manifest grep + `PrivacyConsentScreen` |
| C8 | Logging | The app's only log statement is `Log.d("AudioCapture", "stopped; buffers released")` — no audio, transcript or score content. Backend logs eventId/tier/score/status only — never consentToken or bodies. | log grep + `backend/src/app.ts` |
| C9 | Consent revocation | Guardian revoke clears `enabled` + `consentToken`; all consent toggles (mic/history/transcript/network-ASR) are user-switchable in-app. | `GuardianRepository.revoke()`, `UserPreferences` |
| C10 | Data deletion | Per-incident delete + "Delete all incidents" + settings "Delete local incident history" (`clearAll()`). | `IncidentHistoryScreen`, `SettingsScreen` |
| C11 | Backend auth | Timing-safe Bearer comparison; auth precedes rate limiting and validation; wrong/missing key → uniform 401. | `backend/src/auth.ts`, tests |
| C12 | Backend validation | Strict six-field schema; **any** unexpected field (audio/transcript/…) → 400; malformed JSON → 400; out-of-range → 400. | `validate.ts` + 5 rejection tests |
| C13 | Backend abuse controls | Per-principal fixed-window rate limit (429 + `Retry-After`); server-side idempotency (duplicate eventId → 200 `duplicate`, stored once); bounded in-memory retention (cap/TTL, no disk). | tests + `store.ts`/`rateLimit.ts`; live run showed 290×429 at default limit |
| C14 | Raw audio lifecycle | Frames are zeroed immediately on delivery (`AudioBufferPool.release`), zeroed on reuse, `purge()` on shutdown; platform buffers zeroed in `onBufferReceived`. | `AudioBufferPoolTest` (5 tests) |
| C15 | Silent network fallback | Removed: network-class ASR errors **halt** unless the user opts in (default OFF). | `RecognizerPolicyTest` (11 tests), `docs/ASR_PRIVACY_VERIFICATION.md` |
| C16 | Cleartext | No `usesCleartextTraffic` override; application layer additionally forbids non-HTTPS remote URLs (C2). | manifest grep + C2 test |
| C17 | Transcript retention | Default OFF; opt-in only; local-only. | `UserPreferences` defaults + `ConsentDefaultsAreOffOnDevice` (instrumented, compiles in CI) |

## 2. Assumptions (code-review level — not runtime-proven)

| ID | Assumption | Risk if wrong | Mitigation path |
|---|---|---|---|
| A1 | Dependencies (AndroidX/Compose from google()+mavenCentral, Express from npm) are uncompromised at the pinned versions. | Supply-chain | Enable Gradle dependency verification/lockfile; `npm ci` already locks backend (package-lock committed). |
| A2 | Platform `SpeechRecognizer` behaves as documented when `PREFER_ON_DEVICE` is set (OEM variance). | Unexpected platform behaviour | Strict-offline policy halts on network errors regardless (C15); device test #9 in QA checklist. |
| A3 | Backend in-memory store is acceptable retention (lost on restart, never on disk). | Event loss (not leakage) | Documented design; add persistent queue only if product requires. |
| A4 | Express/Node defaults (no `x-powered-by`, 8 kb body limit) are sufficient hardening behind a TLS reverse proxy. | Deployment-dependent | README mandates HTTPS termination + localhost bind default. |

## 3. Device-level verification REQUIRED (not executed — no device)

| ID | Check | Command / method |
|---|---|---|
| D1 | Logcat contains no transcript/audio/score leakage during monitoring | `adb logcat -c` → run session → `adb logcat -d \| grep -iE "transcript\|audio frame\|risk"` |
| D2 | Traffic capture shows only the configured relay HTTPS endpoint (nothing else) | Proxy the device (mitmproxy) or `adb shell dumpsys netstats`; app should show zero egress while guardian disabled |
| D3 | Microphone privacy indicator visible whenever capture runs | Visual check (QA checklist #1) |
| D4 | `adb backup` yields nothing (backup disabled) | `adb backup -noapk com.kavachcall` |
| D5 | Permission revocation mid-session stops capture | QA checklist #3 |
| D6 | FGS type/notification compliance on API 34/35 devices | QA checklist #6/#7 |
| D7 | Release signing: no keystore/secrets in repo (confirmed absent) — a release keystore must be provisioned at release time, outside git | Release process |

## 4. Verdict

* No confirmed finding shows raw audio or transcripts leaving the device.
* No secret is embedded in source or the APK build.
* Guardian consent is explicit, minimal, revocable and (with the backend) authenticated,
  rate-limited and idempotent — all covered by tests that ran.
* **Residual gate:** device-level checks D1–D6 remain open; until they are executed the
  product must not be labelled production-ready (see `docs/FINAL_RELEASE_REPORT.md`).
