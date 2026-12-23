"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
exports.EventStore = void 0;
class EventStore {
    cap;
    retentionMs;
    now;
    events = new Map();
    constructor(cap, retentionMs, now = Date.now) {
        this.cap = cap;
        this.retentionMs = retentionMs;
        this.now = now;
    }
    /** Returns the stored event; marks it duplicate if the eventId already exists. */
    record(alert) {
        this.prune();
        const existing = this.events.get(alert.eventId);
        if (existing) {
            return { ...existing, status: "duplicate" };
        }
        const stored = {
            eventId: alert.eventId,
            timestampMs: alert.timestampMs,
            tier: alert.tier,
            score: alert.score,
            stages: [...alert.stages],
            receivedAtMs: this.now(),
            status: "accepted",
        };
        if (this.events.size >= this.cap) {
            // drop oldest to stay within the retention cap
            const oldest = this.events.keys().next();
            if (!oldest.done)
                this.events.delete(oldest.value);
        }
        this.events.set(alert.eventId, stored);
        return stored;
    }
    get(eventId) {
        this.prune();
        return this.events.get(eventId);
    }
    size() {
        this.prune();
        return this.events.size;
    }
    clear() {
        this.events.clear();
    }
    prune() {
        const cutoff = this.now() - this.retentionMs;
        for (const [k, v] of this.events) {
            if (v.receivedAtMs < cutoff)
                this.events.delete(k);
        }
    }
}
exports.EventStore = EventStore;
