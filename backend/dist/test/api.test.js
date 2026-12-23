"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const node_test_1 = require("node:test");
const strict_1 = __importDefault(require("node:assert/strict"));
const app_1 = require("../app");
const store_1 = require("../store");
const API_KEY = "test-api-key-0123456789abcdef";
let mainServer;
let mainBase;
let rateServer;
let rateBase;
function listen(app) {
    return new Promise((resolve) => {
        const server = app.listen(0, "127.0.0.1", () => {
            const addr = server.address();
            resolve({ server, base: `http://127.0.0.1:${addr.port}` });
        });
    });
}
(0, node_test_1.before)(async () => {
    const mainConfig = {
        apiKey: API_KEY,
        rateLimitPerMin: 1000,
        storeCap: 100,
        retentionMs: 3_600_000,
        port: 0,
    };
    const main = await listen((0, app_1.createApp)({ config: mainConfig, store: new store_1.EventStore(100, 3_600_000) }));
    mainServer = main.server;
    mainBase = main.base;
    const rateConfig = { ...mainConfig, rateLimitPerMin: 3 };
    const rate = await listen((0, app_1.createApp)({ config: rateConfig, store: new store_1.EventStore(100, 3_600_000) }));
    rateServer = rate.server;
    rateBase = rate.base;
});
(0, node_test_1.after)(() => {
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
function post(base, body, opts = {}) {
    const headers = { "Content-Type": "application/json" };
    if (opts.auth !== null)
        headers.Authorization = `Bearer ${opts.auth ?? API_KEY}`;
    return fetch(`${base}/api/guardian/alerts`, {
        method: "POST",
        headers,
        body: opts.raw ?? JSON.stringify(body),
    });
}
(0, node_test_1.test)("GET /api/health is reachable without auth", async () => {
    const res = await fetch(`${mainBase}/api/health`);
    strict_1.default.equal(res.status, 200);
    const json = (await res.json());
    strict_1.default.equal(json.status, "ok");
});
(0, node_test_1.test)("valid minimal alert is accepted (201, honest queued status)", async () => {
    const res = await post(mainBase, validBody);
    strict_1.default.equal(res.status, 201);
    const json = (await res.json());
    strict_1.default.equal(json.status, "accepted");
    strict_1.default.equal(json.delivery, "queued_for_relay"); // never claims guardian was notified
});
(0, node_test_1.test)("missing or wrong API key → 401", async () => {
    const noAuth = await post(mainBase, { ...validBody, eventId: "evt-noauth" }, { auth: null });
    strict_1.default.equal(noAuth.status, 401);
    const wrong = await post(mainBase, { ...validBody, eventId: "evt-wrong" }, {
        auth: "wrong-key-0123456789abcdef",
    });
    strict_1.default.equal(wrong.status, 401);
    strict_1.default.deepEqual(await wrong.json(), { error: "unauthorized" });
});
(0, node_test_1.test)("missing field → 400", async () => {
    const { consentToken: _drop, ...incomplete } = validBody;
    const res = await post(mainBase, incomplete);
    strict_1.default.equal(res.status, 400);
    const json = (await res.json());
    strict_1.default.equal(json.error, "invalid_payload");
    strict_1.default.match(json.detail, /consentToken/);
});
(0, node_test_1.test)("audio field is rejected → 400 (no audio ever accepted)", async () => {
    const res = await post(mainBase, { ...validBody, eventId: "evt-audio", audio: "base64..." });
    strict_1.default.equal(res.status, 400);
    const json = (await res.json());
    strict_1.default.match(json.detail, /audio/);
});
(0, node_test_1.test)("transcript field is rejected → 400", async () => {
    const res = await post(mainBase, {
        ...validBody,
        eventId: "evt-tr",
        transcript: "send money now",
    });
    strict_1.default.equal(res.status, 400);
    const json = (await res.json());
    strict_1.default.match(json.detail, /transcript/);
});
(0, node_test_1.test)("out-of-range values are rejected → 400", async () => {
    const badScore = await post(mainBase, { ...validBody, eventId: "evt-s", score: 150 });
    strict_1.default.equal(badScore.status, 400);
    const badTier = await post(mainBase, { ...validBody, eventId: "evt-t", tier: "GREEN" });
    strict_1.default.equal(badTier.status, 400);
    const badStages = await post(mainBase, { ...validBody, eventId: "evt-st", stages: ["x"] });
    strict_1.default.equal(badStages.status, 400);
});
(0, node_test_1.test)("malformed JSON body → 400", async () => {
    const res = await post(mainBase, null, { raw: "{not json" });
    strict_1.default.equal(res.status, 400);
    const json = (await res.json());
    strict_1.default.equal(json.error, "malformed_json");
});
(0, node_test_1.test)("duplicate eventId is suppressed server-side (200 duplicate)", async () => {
    const first = await post(mainBase, { ...validBody, eventId: "evt-dup" });
    strict_1.default.equal(first.status, 201);
    const second = await post(mainBase, { ...validBody, eventId: "evt-dup" });
    strict_1.default.equal(second.status, 200);
    const json = (await second.json());
    strict_1.default.equal(json.status, "duplicate");
});
(0, node_test_1.test)("rate limit: 429 with Retry-After after the configured burst", async () => {
    for (let i = 0; i < 3; i++) {
        const res = await post(rateBase, { ...validBody, eventId: `evt-rl-${i}` });
        strict_1.default.equal(res.status, 201, `request ${i} should pass`);
    }
    const limited = await post(rateBase, { ...validBody, eventId: "evt-rl-4" });
    strict_1.default.equal(limited.status, 429);
    strict_1.default.ok(limited.headers.get("Retry-After"));
    const json = (await limited.json());
    strict_1.default.equal(json.error, "rate_limited");
});
