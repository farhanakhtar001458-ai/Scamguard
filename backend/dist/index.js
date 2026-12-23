"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
/** Entry point — fails fast if secrets are missing; binds localhost/private use. */
const app_1 = require("./app");
const config_1 = require("./config");
const store_1 = require("./store");
function main() {
    const config = (0, config_1.loadConfigFromEnv)();
    const store = new store_1.EventStore(config.storeCap, config.retentionMs);
    const app = (0, app_1.createApp)({ config, store });
    // Loopback-only by default: TLS is expected to be terminated by a reverse
    // proxy in front (deployment concern documented in README).
    const host = process.env.BIND_HOST ?? "127.0.0.1";
    app.listen(config.port, host, () => {
        console.log(`guardian-relay listening on http://${host}:${config.port} (rate=${config.rateLimitPerMin}/min, retention=${config.retentionMs}ms)`);
    });
}
main();
