"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.requireApiKey = requireApiKey;
const node_crypto_1 = require("node:crypto");
function safeEqual(a, b) {
    const ab = Buffer.from(a);
    const bb = Buffer.from(b);
    if (ab.length !== bb.length)
        return false;
    return (0, node_crypto_1.timingSafeEqual)(ab, bb);
}
/** Every guardian alert request must present `Authorization: Bearer <RELAY_API_KEY>`. */
function requireApiKey(apiKey) {
    return (req, res, next) => {
        const header = req.headers.authorization ?? "";
        const match = /^Bearer\s+(.+)$/.exec(header);
        if (!match || !safeEqual(match[1], apiKey)) {
            res.status(401).json({ error: "unauthorized" });
            return;
        }
        next();
    };
}
