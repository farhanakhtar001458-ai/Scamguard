/** Entry point — fails fast if secrets are missing; binds localhost/private use. */
import { createApp } from "./app";
import { loadConfigFromEnv } from "./config";
import { EventStore } from "./store";

function main(): void {
  const config = loadConfigFromEnv();
  const store = new EventStore(config.storeCap, config.retentionMs);
  const app = createApp({ config, store });

  // Loopback-only by default: TLS is expected to be terminated by a reverse
  // proxy in front (deployment concern documented in README).
  const host = process.env.BIND_HOST ?? "127.0.0.1";
  app.listen(config.port, host, () => {
    console.log(
      `guardian-relay listening on http://${host}:${config.port} (rate=${config.rateLimitPerMin}/min, retention=${config.retentionMs}ms)`,
    );
  });
}

main();
