/**
 * Environment-based configuration. Secrets live only here — never in source,
 * never in the Android APK (the app's relay key is user-entered at runtime).
 */
export interface RelayConfig {
  apiKey: string;
  rateLimitPerMin: number;
  storeCap: number;
  retentionMs: number;
  port: number;
}

export function loadConfigFromEnv(env: NodeJS.ProcessEnv = process.env): RelayConfig {
  const apiKey = (env.RELAY_API_KEY ?? "").trim();
  if (apiKey.length < 16) {
    throw new Error(
      "RELAY_API_KEY must be set to a random secret of at least 16 characters " +
        "(generate: node -e \"console.log(require('crypto').randomBytes(32).toString('hex'))\")",
    );
  }
  const rateLimitPerMin = Number(env.RATE_LIMIT_PER_MIN ?? "10");
  if (!Number.isFinite(rateLimitPerMin) || rateLimitPerMin <= 0) {
    throw new Error("RATE_LIMIT_PER_MIN must be a positive number");
  }
  return {
    apiKey,
    rateLimitPerMin,
    storeCap: Number(env.EVENT_STORE_CAP ?? "1000"),
    retentionMs: Number(env.EVENT_RETENTION_HOURS ?? "24") * 3_600_000,
    port: Number(env.PORT ?? "8787"),
  };
}
