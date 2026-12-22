# KavachCall Privacy and Security Requirements

## Privacy promises
- Raw audio is processed locally.
- Raw audio is never uploaded.
- Raw audio is not stored persistently.
- Temporary audio buffers are released promptly after processing.
- Transcript persistence is disabled by default.
- Guardian relay receives only minimal event metadata.
- User can stop monitoring and revoke permissions.
- App explains what is collected, why and where it is processed.

## Consent
Obtain explicit consent for:
- microphone monitoring;
- guardian contact configuration;
- sending guardian alert metadata;
- optional local incident history;
- any optional transcript retention.

Consent must be revocable. Guardian notification must not be enabled silently.

## Local storage
Prefer storing:
- event ID;
- timestamp;
- risk tier and score;
- matched stages;
- short machine-generated explanation;
- source mode;
- notification delivery status.

Avoid storing:
- raw audio;
- full transcript by default;
- OTPs, PINs, account numbers or payment credentials;
- unrelated personal conversation content.

## Network boundary
The local ASR and detection pipeline must not need network access. If guardian alerts are enabled, send only the minimum payload needed to identify the risk event and reach the configured guardian.

Never include audio or transcript in logs or notification payloads by default.

## Backend security
- Authentication and authorization.
- Strict input validation.
- Rate limiting.
- Server-side provider credentials.
- TLS.
- Secret rotation.
- Minimal retention.
- Access logging without sensitive content.
- Duplicate event suppression.
- Guardian ownership/verification.

## Threat model
Consider:
- malicious or compromised app;
- stolen guardian token;
- notification spam;
- transcript leakage through logs;
- local database exposure;
- fake alerts and replay;
- network outage;
- ASR hallucination or error;
- false positives and false negatives.

## User safety
Use cautious language: “potentially coercive conversation”, not “confirmed criminal”. Encourage independent verification. Never direct users to transfer money or share credentials.
