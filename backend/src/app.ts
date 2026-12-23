/**
 * Express application factory for the KavachCall guardian relay.
 *
 * Security properties:
 *  - HTTPS is terminated by the deployment (reverse proxy) — this app binds
 *    plain HTTP on localhost/private networks only; see README.
 *  - Bearer auth on every alert request (timing-safe compare).
 *  - Strict six-field payload validation; audio/transcript fields → 400.
 *  - Per-principal rate limiting (429 with Retry-After).
 *  - Server-side idempotency: duplicate eventId → 200 `duplicate`, stored once.
 *  - Logs never include consentToken or payload bodies.
 *  - Honest status: `accepted` means the relay stored the metadata for
 *    delivery — it does NOT claim a guardian was notified (no provider
 *    credentials are configured in this environment; see README blocker).
 */
import express from "express";
import { requireApiKey } from "./auth";
import { rateLimit } from "./rateLimit";
import { EventStore } from "./store";
import { validateAlertPayload } from "./validate";
import type { RelayConfig } from "./config";

export interface AppDeps {
  config: RelayConfig;
  store: EventStore;
  now?: () => number;
}

export function createApp(deps: AppDeps): express.Express {
  const { config, store } = deps;
  const app = express();
  app.disable("x-powered-by");
  app.use(express.json({ limit: "8kb" }));

  // Reject non-JSON content early.
  app.use((req, res, next) => {
    if (req.method === "POST" && !(req.is("application/json") || req.is("json"))) {
      res.status(415).json({ error: "content_type_must_be_application_json" });
      return;
    }
    next();
  });

  app.get("/api/health", (_req, res) => {
    res.json({ status: "ok", service: "kavachcall-guardian-relay", stored: store.size() });
  });

  app.post(
    "/api/guardian/alerts",
    requireApiKey(config.apiKey),
    rateLimit(config.rateLimitPerMin, deps.now),
    (req, res) => {
      const result = validateAlertPayload(req.body);
      if (!result.ok) {
        res.status(400).json({ error: "invalid_payload", detail: result.error });
        return;
      }
      const stored = store.record(result.value);
      // Log metadata only — never consentToken, never body dumps.
      console.log(
        `[alert] eventId=${stored.eventId} tier=${stored.tier} score=${stored.score} status=${stored.status}`,
      );
      if (stored.status === "duplicate") {
        res.status(200).json({ status: "duplicate", eventId: stored.eventId });
        return;
      }
      res.status(201).json({
        status: "accepted",
        eventId: stored.eventId,
        delivery: "queued_for_relay",
      });
    },
  );

  // JSON error handler (malformed bodies etc.)
  app.use(
    (err: unknown, _req: express.Request, res: express.Response, _next: express.NextFunction) => {
      if (err instanceof SyntaxError) {
        res.status(400).json({ error: "malformed_json" });
        return;
      }
      console.error(`[error] ${err instanceof Error ? err.message : "unknown"}`);
      res.status(500).json({ error: "internal_error" });
    },
  );

  return app;
}
