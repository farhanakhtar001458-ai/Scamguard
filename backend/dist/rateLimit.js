"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.rateLimit = rateLimit;
/**
 * In-memory fixed-window rate limiter, keyed per authenticated principal
 * (Bearer key) plus client address. Deliberately dependency-free.
 */
function rateLimit(perMinute, now = Date.now) {
    const windows = new Map();
    const WINDOW_MS = 60_000;
    return (req, res, next) => {
        const auth = req.headers.authorization ?? "anonymous";
        const key = `${auth}@${req.ip ?? "unknown"}`;
        const t = now();
        let entry = windows.get(key);
        if (!entry || t - entry.windowStart >= WINDOW_MS) {
            entry = { count: 0, windowStart: t };
            windows.set(key, entry);
        }
        entry.count += 1;
        if (entry.count > perMinute) {
            const retryAfterSec = Math.max(1, Math.ceil((entry.windowStart + WINDOW_MS - t) / 1000));
            res.setHeader("Retry-After", String(retryAfterSec));
            res.status(429).json({ error: "rate_limited" });
            return;
        }
        // opportunistic cleanup so the map cannot grow without bound
        if (windows.size > 10_000) {
            for (const [k, v] of windows) {
                if (t - v.windowStart >= WINDOW_MS)
                    windows.delete(k);
            }
        }
        next();
    };
}
