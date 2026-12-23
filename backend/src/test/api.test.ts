import { test, before, after } from "node:test";
import assert from "node:assert/strict";
import type { AddressInfo } from "node:net";
import type { Server } from "node:http";
import { createApp } from "../app";
import { EventStore } from "../store";
import type { RelayConfig } from "../config";

const API_KEY = "test-api-key-0123456789abcdef";

let mainServer: Server;
let mainBase: string;
let rateServer: Server;
let rateBase: string;

function listen(app: ReturnType<typeof createApp>): Promise<{ server: Server; base: string }> {
  return new Promise((resolve) => {
    const server = app.listen(0, "127.0.0.1", () => {
      const addr = server.address() as AddressInfo;
      resolve({ server, base: `http://127.0.0.1:${addr.port}` });
    });
  });
}

before(async () => {
  const mainConfig: RelayConfig = {
    apiKey: API_KEY,
    rateLimitPerMin: 1000,
    storeCap: 100,
    retentionMs: 3_600_000,
    port: 0,
  };
  const main = await listen(
    createApp({ config: mainConfig, store: new EventStore(100, 3_600_000) }),
  );
  mainServer = main.server;
  mainBase = main.base;

  const rateConfig: RelayConfig = { ...mainConfig, rateLimitPerMin: 3 };
  const rate = await listen(
    createApp({ config: rateConfig, store: new EventStore(100, 3_600_000) }),
  );
  rateServer = rate.server;
  rateBase = rate.base;
});

after(() => {
  mainServer?.close();
  rateServer?.close();
});

const validBody = {
  eventId: "evt-test-001",
  timestampMs: 1_700_000_000_000,
  tier: "ORANGE",
  score: 64,
  stages: ["AUTHORITY_FEAR", "FINANCIAL_EXTRACTION"],
  consentToken: "ct-test-001",
};

function post(
  base: string,
  body: unknown,
  opts: { auth?: string | null; raw?: string } = {},
): Promise<Response> {
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (opts.auth !== null) headers.Authorization = `Bearer ${opts.auth ?? API_KEY}`;
  return fetch(`${base}/api/guardian/alerts`, {
    method: "POST",
    headers,
    body: opts.raw ?? JSON.stringify(body),
  });
}

test("GET /api/health is reachable without auth", async () => {
  const res = await fetch(`${mainBase}/api/health`);
  assert.equal(res.status, 200);
  const json = (await res.json()) as { status: string };
  assert.equal(json.status, "ok");
});

test("valid minimal alert is accepted (201, honest queued status)", async () => {
  const res = await post(mainBase, validBody);
  assert.equal(res.status, 201);
  const json = (await res.json()) as { status: string; delivery: string };
  assert.equal(json.status, "accepted");
  assert.equal(json.delivery, "queued_for_relay"); // never claims guardian was notified
});

test("missing or wrong API key → 401", async () => {
  const noAuth = await post(mainBase, { ...validBody, eventId: "evt-noauth" }, { auth: null });
  assert.equal(noAuth.status, 401);
  const wrong = await post(mainBase, { ...validBody, eventId: "evt-wrong" }, {
    auth: "wrong-key-0123456789abcdef",
  });
  assert.equal(wrong.status, 401);
  assert.deepEqual(await wrong.json(), { error: "unauthorized" });
});

test("missing field → 400", async () => {
  const { consentToken: _drop, ...incomplete } = validBody;
  const res = await post(mainBase, incomplete);
  assert.equal(res.status, 400);
  const json = (await res.json()) as { error: string; detail: string };
  assert.equal(json.error, "invalid_payload");
  assert.match(json.detail, /consentToken/);
});

test("audio field is rejected → 400 (no audio ever accepted)", async () => {
  const res = await post(mainBase, { ...validBody, eventId: "evt-audio", audio: "base64..." });
  assert.equal(res.status, 400);
  const json = (await res.json()) as { detail: string };
  assert.match(json.detail, /audio/);
});

test("transcript field is rejected → 400", async () => {
  const res = await post(mainBase, {
    ...validBody,
    eventId: "evt-tr",
    transcript: "send money now",
  });
  assert.equal(res.status, 400);
  const json = (await res.json()) as { detail: string };
  assert.match(json.detail, /transcript/);
});

test("out-of-range values are rejected → 400", async () => {
  const badScore = await post(mainBase, { ...validBody, eventId: "evt-s", score: 150 });
  assert.equal(badScore.status, 400);
  const badTier = await post(mainBase, { ...validBody, eventId: "evt-t", tier: "GREEN" });
  assert.equal(badTier.status, 400);
  const badStages = await post(mainBase, { ...validBody, eventId: "evt-st", stages: ["x"] });
  assert.equal(badStages.status, 400);
});

test("malformed JSON body → 400", async () => {
  const res = await post(mainBase, null, { raw: "{not json" });
  assert.equal(res.status, 400);
  const json = (await res.json()) as { error: string };
  assert.equal(json.error, "malformed_json");
});

test("duplicate eventId is suppressed server-side (200 duplicate)", async () => {
  const first = await post(mainBase, { ...validBody, eventId: "evt-dup" });
  assert.equal(first.status, 201);
  const second = await post(mainBase, { ...validBody, eventId: "evt-dup" });
  assert.equal(second.status, 200);
  const json = (await second.json()) as { status: string };
  assert.equal(json.status, "duplicate");
});

test("rate limit: 429 with Retry-After after the configured burst", async () => {
  for (let i = 0; i < 3; i++) {
    const res = await post(rateBase, { ...validBody, eventId: `evt-rl-${i}` });
    assert.equal(res.status, 201, `request ${i} should pass`);
  }
  const limited = await post(rateBase, { ...validBody, eventId: "evt-rl-4" });
  assert.equal(limited.status, 429);
  assert.ok(limited.headers.get("Retry-After"));
  const json = (await limited.json()) as { error: string };
  assert.equal(json.error, "rate_limited");
});
