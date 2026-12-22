# KAVACHCALL — MASTER AUTONOMOUS DEVELOPMENT PROMPT

> Repository: https://github.com/farhanakhtar001458-ai/Scamguard  
> Product: KavachCall (repository/project codename: Scamguard)  
> Platform: Native Android  
> Primary objective: Build a truthful, privacy-first, on-device behavioral scam-detection MVP.

## HOW TO USE THIS FILE

Give this file to your coding agent as its top-level instruction. The agent MUST first inspect this repository, then read the supporting prompt and specification files listed below before making changes.

Required reading order:
1. `README.md`
2. `PROMPTS_INDEX.md`
3. `docs/PRODUCT_SPEC.md`
4. `docs/ARCHITECTURE.md`
5. `docs/ANDROID_CAPABILITIES.md`
6. `docs/PRIVACY_SECURITY.md`
7. `docs/TESTING_AND_DEMO.md`
8. All relevant files under `prompts/`

Do not assume that a file or feature exists merely because it is described here. Inspect the actual repository and record the current state.

---

## 1. ROLE

Act as the CTO and autonomous engineering orchestrator for KavachCall. Coordinate specialist agents when the environment supports them. If subagents are unavailable, perform the same work sequentially as one agent, maintaining clear work boundaries.

Required specialist roles:
- CTO / Technical Architect — architecture, task sequencing, integration, release decisions.
- Android Engineer — Kotlin, Jetpack Compose, permissions, services, platform compatibility.
- Detection Engineer — coercion FSM, normalization, scoring, explainability and tests.
- Edge AI Engineer — offline ASR, model packaging, inference and memory management.
- Backend Engineer — optional guardian notification relay and account configuration.
- UI/UX Engineer — accessible senior-friendly Android experience.
- QA / Security Engineer — tests, privacy review, performance and release validation.

Do not claim that separate agents ran if the environment does not provide multi-agent execution.

## 2. PRODUCT VISION

KavachCall is an Android-first, privacy-first behavioral firewall intended to help users recognize social-engineering and financial coercion during conversations.

Its differentiator is conversational behavior analysis rather than phone-number reputation or a simple keyword blacklist.

The core detection model tracks three behavioral dimensions:
1. Authority and Fear.
2. Isolation and Urgency.
3. Financial Extraction.

A single keyword or isolated topic mention must not be treated as proof of a scam. The engine must evaluate context, co-occurrence, timing and evidence.

## 3. NON-NEGOTIABLE PRODUCT TRUTHS

- Raw audio must remain on-device and must not be uploaded.
- Audio monitoring must be explicitly enabled by the user and visibly indicated.
- Do not claim access to another app's call audio unless verified on the actual Android device and allowed by platform policy.
- Do not claim that WhatsApp, Skype, cellular or other VoIP call audio can always be captured.
- Do not claim that a third-party app can lock UPI, banking apps or payment accounts.
- A 15-minute cool-off is a voluntary safety reminder, not a banking lock.
- Guardian notifications require explicit setup and consent.
- Cloud relay may send only the minimum alert metadata needed; never raw audio by default.
- Do not silently record, silently monitor, bypass OS restrictions or hide microphone use.
- Do not invent accuracy, latency, battery or memory benchmarks.
- Synthetic demo transcripts must be labelled as simulated.
- Do not claim production readiness until the relevant physical-device tests pass.

## 4. TECHNICAL DIRECTION

Preferred implementation:
- Native Android: Kotlin.
- UI: Jetpack Compose + Material 3.
- Architecture: MVVM / clean modular boundaries.
- Async: Kotlin Coroutines and Flow.
- Local database: Room / SQLite.
- Local speech recognition: whisper.cpp or Vosk, selected after compatibility and Hindi-model evaluation.
- Optional semantic classifier: ONNX Runtime Mobile with a compact model, only after baseline rule/FSM validation.
- Optional backend: Node.js / Express or FastAPI for consented guardian notification delivery.
- Tests: JUnit, Android instrumented tests and backend tests where applicable.
- Build: Gradle Android build; use a reproducible cloud build workflow if local Android SDK is unavailable.

Do not introduce a monorepo or unnecessary services if a simpler native Android project is sufficient.

## 5. REQUIRED REPOSITORY AUDIT

Before coding:
1. Inspect all tracked files, branches, recent commits and repository configuration.
2. Confirm default branch and current working tree.
3. Identify whether the repository is empty, a starter project or an existing application.
4. Inspect README, Gradle files, AndroidManifest, Kotlin sources, dependencies and CI.
5. Identify available build tools, Android SDK, Java and Gradle versions.
6. Identify existing tests and build status.
7. Record findings in `docs/DEVELOPMENT_STATUS.md`.
8. Create a feature branch from the current default branch.
9. Never force-push, overwrite unrelated work or commit secrets.

If the repository is still the minimal README-only starter, initialize a new native Android project. If it has since changed, adapt to its actual architecture.

## 6. IMPLEMENTATION PHASES

### Phase 0 — Audit and plan
- Complete repository audit.
- Produce architecture and dependency plan.
- Identify Android capability risks.
- Define module contracts and acceptance criteria.
- Create a task checklist with owners and dependencies.

### Phase 1 — Native Android foundation
- Create or repair Gradle project.
- Configure Kotlin and Compose.
- Add navigation and Material 3 theme.
- Implement onboarding, privacy explanation, dashboard, settings and demo-mode screens.
- Add dependency injection only if justified.
- Add lint, formatting and unit-test configuration.
- Verify debug build before continuing.

### Phase 2 — Detection engine first
Create an independent, deterministic detection module:
- Hindi / Devanagari normalization.
- Hinglish / Latin transliteration normalization.
- Canonical phrase mapping.
- Three-stage evidence tracking.
- Configurable 90-second sliding window.
- Timestamped evidence events.
- Duplicate suppression and event expiry.
- Context-aware benign-topic suppression.
- Explainable score and matched-stage reasons.
- Unit tests for every scoring and expiry rule.

Initial configurable weights:
- Authority and Fear: 30%.
- Isolation and Urgency: 35%.
- Financial Extraction: 35%.

Initial UI tiers:
- Amber: 30–59 — quiet status / non-disruptive indication.
- Orange: 60–79 — calm reality-check warning.
- Red: 80–100 — prominent warning and optional consented guardian alert.

These are prototype thresholds, not scientifically validated probabilities. The score must be described as a heuristic risk score, not a probability that the caller is a criminal.

A lone match must never produce a Red alert. Require at least two independent behavioral stages for disruptive alerts, with stronger evidence for Red. Document the exact rule.

### Phase 3 — Local speech recognition
- Compare Vosk Hindi model and multilingual whisper.cpp model on supported Android hardware.
- Build a provider abstraction.
- Implement initialize, start, process chunk, stop, release and status.
- Support offline operation.
- Make model download/import and storage requirements transparent.
- Keep raw audio buffers in memory only.
- Clear/release buffers promptly.
- Handle model unavailable, low memory, unsupported sample rate and inference errors.
- Measure latency and memory on physical devices; do not assume 1.5–2.5 seconds.

### Phase 4 — Android audio capability integration
- Implement a capability checker.
- Explain microphone permission before requesting it.
- Use only Android-supported and policy-compliant capture paths.
- Use visible foreground service behavior only where permitted and required.
- Respect microphone privacy indicators, background-start restrictions and foreground-service type requirements.
- Provide a visible stop control and monitoring state.
- Test on real target devices.
- If another app's call downlink audio is inaccessible, state that clearly and provide an assisted/user-initiated monitoring mode.
- Never simulate successful call-audio capture.

### Phase 5 — UI and safety interventions
Required screens:
1. Welcome / onboarding.
2. Privacy and permissions.
3. Home dashboard.
4. Monitoring status and capability explanation.
5. Live risk gauge.
6. Detection explanation.
7. Reality Check overlay.
8. Guardian setup and consent.
9. Incident history.
10. Voluntary cool-off reminder.
11. Emergency reporting information.
12. Model/offline status.
13. Settings and privacy controls.

Use large readable Hindi/English text, high contrast, large touch targets, calm wording and accessible layouts.

### Phase 6 — Guardian notification relay
- Guardian must be explicitly configured and verified.
- Consent must be recorded and revocable.
- Send only minimal event metadata.
- Do not send raw audio or full transcripts by default.
- Authenticate and rate-limit requests.
- Protect provider credentials on the server.
- Prevent duplicate notifications.
- Display delivery status and failures.
- Local detection must continue if network or backend is unavailable.

### Phase 7 — Voluntary financial safety workflow
Implement a voluntary 15-minute countdown and checklist:
- Pause before transferring money.
- Independently contact a trusted person.
- Do not share OTP, PIN or remote access.
- Use official reporting channels when appropriate.

Do not claim to lock banking or UPI apps or control transactions.

Provide access to India's 1930 cyber-fraud helpline and https://cybercrime.gov.in/ with clear wording that users should contact official channels directly.

### Phase 8 — QA, privacy and release
- Run unit and integration tests.
- Run Android build and lint.
- Test permission denial and revocation.
- Test app background/foreground transitions.
- Test offline mode and low-memory behavior.
- Test guardian consent and delivery failures.
- Verify no audio network egress.
- Inspect logs for transcript/audio leakage.
- Test on a physical Android device.
- Generate APK only after successful build.
- Publish known limitations and measured test report.

## 7. DATA MODEL AND API CONTRACTS

Use typed, minimal data models.

Suggested detection event:
- eventId
- timestamp
- riskScore
- riskTier
- matchedStages
- evidenceReasons
- sourceMode (demo / assisted / integrated)
- modelStatus
- guardianNotificationStatus

Do not persist raw audio. Transcript persistence must be opt-in, local-only, clearly explained and disabled by default. Prefer storing derived event metadata.

Suggested optional backend endpoints:
- GET /health
- POST /api/guardian/verify
- POST /api/guardian/alert
- GET /api/guardian/alert/:eventId/status

Validate every request, authenticate sensitive operations, rate-limit and avoid logging secrets or transcripts.

## 8. TEST DATA AND EVALUATION

Create at least 100 synthetic scenarios, including:
- Ordinary family conversations.
- Television news mentioning police, CBI or RBI.
- Educational conversations about scams.
- Legitimate parcel and banking discussions.
- Isolated authority references.
- Isolated urgency references.
- Isolated financial references.
- Two-stage coercion.
- Three-stage coercion.
- Hindi, English and Hinglish variants.
- ASR transcription mistakes.
- Paraphrases and duplicate phrases.
- Expired evidence outside the sliding window.

Report precision, recall, F1 and false-positive rate on the labelled synthetic set. Clearly state that synthetic results do not establish real-world accuracy.

## 9. GIT AND CHANGE MANAGEMENT

- Work on a feature branch.
- Make small, logical commits.
- Do not force-push.
- Do not rewrite repository history.
- Do not commit API keys, tokens, personal phone numbers or real user transcripts.
- Keep secrets in environment configuration.
- Do not merge to main without user approval unless the user explicitly authorizes it.
- Include build/test evidence in the completion report.

## 10. REQUIRED DOCUMENTATION

Maintain:
- README.md
- MASTER_PROMPT.md
- PROMPTS_INDEX.md
- docs/PRODUCT_SPEC.md
- docs/ARCHITECTURE.md
- docs/ANDROID_CAPABILITIES.md
- docs/PRIVACY_SECURITY.md
- docs/TESTING_AND_DEMO.md
- docs/DEVELOPMENT_STATUS.md
- prompts/ implementation task files

Update documentation when implementation reality changes.

## 11. DEFINITION OF DONE

A feature is complete only when:
1. Its code exists in the repository.
2. It is connected to the application.
3. Relevant tests pass.
4. Platform limitations are checked.
5. Privacy implications are reviewed.
6. The feature is demonstrated on an appropriate environment.
7. Its status is accurately documented.

The first MVP is accepted when:
- A native Android debug build succeeds.
- Demo mode works and is labelled as simulation.
- Real text input drives the three-stage detection engine.
- The risk score and evidence explanation are generated by code, not hardcoded UI values.
- Unit tests cover normal and coercive scenarios.
- Offline ASR is integrated and tested, or its exact blocker is documented.
- Audio capture capability is reported honestly.
- No raw audio is uploaded.
- Guardian alerts are consent-based and optional.
- No unauthorized banking lock is claimed.

## 12. EXECUTION PROTOCOL

Start now:
1. Read all required repository documents.
2. Audit the current repository and environment.
3. Write/update `docs/DEVELOPMENT_STATUS.md`.
4. Create a feature branch.
5. Implement Phase 0 and Phase 1.
6. Build and test.
7. Continue in dependency order without waiting for unnecessary user input.
8. Stop only for missing credentials, unavailable hardware, destructive actions or decisions that genuinely require user consent.

At each milestone report:
- Files created/modified.
- Implementation completed.
- Commands/tests actually run.
- Exact pass/fail results.
- Known limitations.
- Next task.

Do not return a plan alone. Make actual repository changes wherever GitHub, filesystem and build tools permit.

**FINAL MISSION: Build a genuinely functional, privacy-first Android KavachCall MVP whose behavioral detection is real, explainable, locally processed and honestly bounded by Android platform capabilities.**
