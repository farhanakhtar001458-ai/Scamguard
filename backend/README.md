# KavachCall guardian relay (optional backend)

Minimal, secure relay for **consented guardian alert metadata**. Local detection
never depends on this service. Implemented per Phase 2 execution prompt, Gate C.

## Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| GET | `/api/health` | none | Liveness + stored-event count |
| POST | `/api/guardian/alerts` | `Authorization: Bearer $RELAY_API_KEY` | Accept one alert payload |

## Payload contract (exactly six fields — nothing else)

```json
{
  "eventId": "evt-…",
  "timestampMs": 1700000000000,
  "tier": "ORANGE",
  "score": 64,
  "stages": ["AUTHORITY_FEAR"],
  "consentToken": "ct-…"
}
```

* Any unexpected field (including `audio`, `transcript`, `text`, `recording`) → **400**.
* Missing field, wrong type or out-of-range value → **400** `invalid_payload`.
* Duplicate `eventId` → **200** `{"status":"duplicate"}` (server-side idempotency).
* New event → **201** `{"status":"accepted","delivery":"queued_for_relay"}`.
  `accepted` means *stored by the relay* — it never claims a guardian was
  notified (no notification-provider credentials exist in this environment).
* Rate limit (default 10/min per key, `RATE_LIMIT_PER_MIN`) → **429** + `Retry-After`.

## Security

* Secrets come **only** from the environment (`RELAY_API_KEY`, ≥16 chars) — the
  server refuses to start without it. Nothing is committed here.
* Timing-safe API-key comparison; auth runs before rate limiting and validation.
* Logs contain eventId/tier/score/status only — **never** consentToken or bodies.
* In-memory store: bounded (`EVENT_STORE_CAP`, default 1000), TTL
  (`EVENT_RETENTION_HOURS`, default 24 h), no disk persistence.
* Bind address defaults to `127.0.0.1` (`BIND_HOST` to change). **TLS is a
  deployment concern**: expose this behind an HTTPS reverse proxy (the Android
  client only sends to `https://` URLs, or `http://localhost` in development).

## Run

```bash
cd backend
npm install
export RELAY_API_KEY="$(node -e "console.log(require('crypto').randomBytes(32).toString('hex'))")"
npm test          # build + node:test suite (10 tests)
npm start         # http://127.0.0.1:8787
```

## Configuration blocker (honest status)

No notification-provider credentials (SMS/push/email) exist in this environment,
so the relay **accepts and stores** alert metadata and returns
`delivery: "queued_for_relay"`. Actual guardian delivery requires configuring a
provider and a delivery worker — deliberately not faked.

## Android wiring

* Guardian screen → relay URL + **relay API key** (user-entered at runtime;
  never embedded in the APK) + consent token.
* `RelayClient` sends `Authorization: Bearer <relayApiKey>` and the six-field
  JSON body built by `GuardianPayload` (unit-tested).
