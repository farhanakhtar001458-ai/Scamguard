/**
 * Strict validation of the guardian alert payload.
 *
 * Contract (docs/PRIVACY_SECURITY.md + GuardianPayload.kt): EXACTLY these six
 * whitelisted fields and nothing else — any audio, transcript or unexpected
 * field is rejected with 400 before the request reaches the store.
 */

export const ALLOWED_KEYS = [
  "eventId",
  "timestampMs",
  "tier",
  "score",
  "stages",
  "consentToken",
] as const;

const TIER_PATTERN = /^(LOW|AMBER|ORANGE|RED)$/;
const STAGE_PATTERN = /^[A-Z][A-Z_]{0,63}$/;
const ID_PATTERN = /^[A-Za-z0-9._:-]{1,128}$/;

export interface ValidatedAlert {
  eventId: string;
  timestampMs: number;
  tier: string;
  score: number;
  stages: string[];
  consentToken: string;
}

export type ValidationResult =
  | { ok: true; value: ValidatedAlert }
  | { ok: false; error: string };

export function validateAlertPayload(body: unknown): ValidationResult {
  if (body === null || typeof body !== "object" || Array.isArray(body)) {
    return { ok: false, error: "payload must be a JSON object" };
  }
  const obj = body as Record<string, unknown>;

  const keys = Object.keys(obj);
  const extra = keys.filter((k) => !(ALLOWED_KEYS as readonly string[]).includes(k));
  if (extra.length > 0) {
    return {
      ok: false,
      error: `unexpected field(s) rejected: ${extra.join(", ")} — audio/transcript material is never accepted`,
    };
  }
  const missing = ALLOWED_KEYS.filter((k) => !(k in obj));
  if (missing.length > 0) {
    return { ok: false, error: `missing field(s): ${missing.join(", ")}` };
  }

  const { eventId, timestampMs, tier, score, stages, consentToken } = obj;

  if (typeof eventId !== "string" || !ID_PATTERN.test(eventId)) {
    return { ok: false, error: "eventId must be a short id string (1-128 [A-Za-z0-9._:-])" };
  }
  if (typeof timestampMs !== "number" || !Number.isInteger(timestampMs) || timestampMs <= 0) {
    return { ok: false, error: "timestampMs must be a positive integer (epoch millis)" };
  }
  if (typeof tier !== "string" || !TIER_PATTERN.test(tier)) {
    return { ok: false, error: "tier must be LOW, AMBER, ORANGE or RED" };
  }
  if (typeof score !== "number" || !Number.isInteger(score) || score < 0 || score > 100) {
    return { ok: false, error: "score must be an integer in 0..100" };
  }
  if (!Array.isArray(stages) || stages.length > 3) {
    return { ok: false, error: "stages must be an array of at most 3 stage names" };
  }
  for (const s of stages) {
    if (typeof s !== "string" || !STAGE_PATTERN.test(s)) {
      return { ok: false, error: "stages entries must be UPPER_SNAKE stage names" };
    }
  }
  if (typeof consentToken !== "string" || consentToken.length < 1 || consentToken.length > 128) {
    return { ok: false, error: "consentToken must be a 1-128 char string" };
  }

  return {
    ok: true,
    value: {
      eventId,
      timestampMs,
      tier,
      score,
      stages: stages as string[],
      consentToken,
    },
  };
}
