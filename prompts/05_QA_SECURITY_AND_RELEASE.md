# TASK 005 — QA, PRIVACY AUDIT AND ANDROID RELEASE

Act as an independent QA and security engineer.

## Functional tests
- Normalizer and FSM unit tests.
- Sliding-window behavior.
- Tier thresholds and multi-stage rules.
- UI state driven by engine.
- ASR failure and model unavailable.
- Permission denial/revocation.
- Monitoring start/stop.
- Guardian consent and notification delivery.
- Offline behavior.
- Local history retention/deletion.

## Privacy audit
- Confirm raw audio is not uploaded.
- Confirm raw audio is not stored persistently.
- Inspect network requests.
- Inspect logs for audio/transcript leakage.
- Check app permissions.
- Verify guardian metadata minimization.
- Verify no secrets in source or APK configuration.
- Verify transcript retention is off by default.

## Performance
Measure on a physical Android device:
- ASR latency.
- Detection latency.
- RAM use.
- CPU use.
- Battery impact.
Record device model and OS version.

## Build and release
Run available commands, such as:
- ./gradlew test
- ./gradlew lint
- ./gradlew assembleDebug

Only report commands actually executed. If SDK/build tools are unavailable, document the blocker and provide reproducible cloud build instructions. Do not fabricate an APK link or build success.

## Release report
Include:
- Build status.
- Test counts and results.
- Known defects.
- Security/privacy findings.
- Device compatibility.
- Unsupported call-audio cases.
- APK artifact location if actually generated.
- Remaining release blockers.
