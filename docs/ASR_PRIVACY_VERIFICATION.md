# ASR Privacy Verification — KavachCall

Date: 2026-12-22 · Branch: `arena/cfc9f7e5-scamguard` · Gate B of the Phase 2 execution prompt.
Method: source-level verification + unit tests. **No physical device was available — device-level
items are listed as unverified with exact commands to run.**

---

## 1. Verified on-device processing (code-verified in this repository)

These claims are backed by code that exists in this repo and tests that actually ran:

| Claim | Evidence |
|---|---|
| Raw audio is never uploaded by KavachCall code | The only network client in the app is `RelayClient` (guardian metadata JSON). `AudioCapture` and `SystemSpeechProvider` contain no network APIs. `GuardianPayloadTest` asserts the payload never contains audio/transcript material. |
| Raw audio is never persisted | `AudioCapture` delivers a copy and the new `AudioBufferPool.release()` zeroes the frame immediately; `purge()` runs in the capture `finally` block. `AudioBufferPoolTest` (5 tests) proves zero-on-release / zero-on-reuse / purge. |
| Recognised text buffers are discarded | `SystemSpeechProvider.onBufferReceived` zeroes the platform buffer immediately; results are delivered as `String` only. |
| No silent network fallback | All recognizer lifecycle decisions now flow through `RecognizerPolicy` (pure Kotlin): network-class errors (`ERROR_NETWORK`, `ERROR_NETWORK_TIMEOUT`, `ERROR_SERVER`) **halt** with `NETWORK_REQUIRED` unless `allowNetworkRecognition` (default **OFF**) is enabled. `RecognizerPolicyTest.networkErrorWithoutConsentHaltsInsteadOfFallingBack` proves it. |
| Permission revocation stops capture | `ERROR_INSUFFICIENT_PERMISSIONS` → `Halt(PERMISSION_DENIED)`; every later callback returns `Ignore`. Tested. |
| No callbacks after shutdown | `policy.shutdown()` makes `onError/onResult/onReadyForSpeech/onInitFailure` return `Ignore`; the provider re-checks `policy.running` before every delayed restart. Tested (`allCallbacksIgnoredAfterShutdown`, `delayedRestartWindowIsClosedByShutdownFlag`). |
| No transcript/audio logging | Only log call in the app: `Log.d("AudioCapture", "stopped; buffers released")` — no content. |
| Transcript retention default OFF | `UserPreferences.transcriptRetention` default `false`; local history default `false`. |

Local test run (this gate): **RecognizerPolicyTest + AudioBufferPoolTest → 16 passed, 0 failed**
(`kotlinc` + Temurin JRE 17.0.9 harness, identical JUnit assertions compiled against real JUnit in CI).

## 2. Platform-supported but unverified behaviour (requires a physical device)

| Item | Why unverified | How to verify |
|---|---|---|
| Whether `android.speech.extra.PREFER_ON_DEVICE` is honoured | OEM/API dependent; docs do not guarantee it | On a device with network off: start monitoring, speak — recognition must keep working (on-device) or halt with `NETWORK_REQUIRED` (policy) — never silently use network. Watch `adb logcat -s SpeechRecognizer`. |
| Whether the platform recognizer uses network when consent is ON | Platform-internal behaviour | Enable the "Allow network-based speech recognition" toggle, airplane mode + Wi-Fi off → expect `NETWORK_REQUIRED` halt; with network on → status shows the network-consent message. |
| Assistant-mode capture while app is foregrounded | Device QA (Gate D checklist) | `docs/DEVICE_QA_CHECKLIST.md` steps 1–6. |
| `AudioRecord` behaves as expected on target OEMs | Device QA | Mic self-test button on the Monitoring screen must report "OK — captured N bytes". |

## 3. Unsupported functionality (stated honestly, not implemented)

| Item | Status |
|---|---|
| Capturing another app's / cellular call downlink audio | **Not supported by Android for third-party apps.** UI copy states this (Monitoring screen truth banner). Never simulated. |
| Bundled Vosk / whisper.cpp offline model | **Not in this build** — model artifacts unreachable from the build environment. Exact blocker recorded in `ModelStatusScreen` strings and `docs/DEVELOPMENT_STATUS.md`. The `SpeechProvider` interface (`initialize/start/processAudioChunk/stop/release/getStatus`) is the integration point. |
| Guaranteed offline recognition | Not guaranteed — hence the strict-offline default with explicit `NETWORK_REQUIRED` halt (section 1). |
| OEM/system "Integrated Mode" capture | Future/unsupported; `SourceMode.INTEGRATED` exists as an enum only. |

---

## Network-fallback policy (exact rule)

```
on ERROR_NETWORK / ERROR_NETWORK_TIMEOUT / ERROR_SERVER:
    if allowNetworkRecognition == false:   # default
        status = NETWORK_REQUIRED; stop listening; no restart   # never silent
    else:
        status = NETWORK_REQUIRED ("you enabled it" message); restart after 1.5 s
preferOnDevice (EXTRA_PREFER_ON_DEVICE) is sent only in strict-offline mode
on ERROR_INSUFFICIENT_PERMISSIONS: status = PERMISSION_DENIED; stop; all later callbacks ignored
on shutdown: every callback → Ignore (no zombie restarts)
transient errors: bounded retries (≤3) then Halt(ERROR)
```

Toggle location: **Monitoring screen → "Network recognition (offline mode)"** (bilingual, default OFF,
stored in `UserPreferences.allowNetworkRecognition`).

## Device verification commands (for the developer)

```bash
# recognition availability
adb shell cmd speech_service help            # or check Settings > Google > Offline speech
# strict-offline behaviour: enable Airplane mode, start monitoring, speak:
adb logcat -s SpeechRecognizer:V SystemSpeechProvider:V
# expect either on-device results, or app status "NETWORK_REQUIRED" — never silent network use
# microphone capture frames (bytes) via the in-app "Test my microphone" button
```
