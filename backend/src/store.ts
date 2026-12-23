/**
 * Minimal in-memory event store with server-side duplicate suppression
 * (idempotency on eventId) and bounded retention. Nothing is written to disk;
 * consent tokens are never returned or logged by the store API.
 */
import type { ValidatedAlert } from "./validate";

export type DeliveryStatus = "accepted" | "duplicate";

export interface StoredEvent {
  eventId: string;
  timestampMs: number;
  tier: string;
  score: number;
  stages: string[];
  receivedAtMs: number;
  status: DeliveryStatus;
}

export class EventStore {
  private readonly events = new Map<string, StoredEvent>();

  constructor(
    private readonly cap: number,
    private readonly retentionMs: number,
    private readonly now: () => number = Date.now,
  ) {}

  /** Returns the stored event; marks it duplicate if the eventId already exists. */
  record(alert: ValidatedAlert): StoredEvent {
    this.prune();
    const existing = this.events.get(alert.eventId);
    if (existing) {
      return { ...existing, status: "duplicate" };
    }
    const stored: StoredEvent = {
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
      if (!oldest.done) this.events.delete(oldest.value);
    }
    this.events.set(alert.eventId, stored);
    return stored;
  }

  get(eventId: string): StoredEvent | undefined {
    this.prune();
    return this.events.get(eventId);
  }

  size(): number {
    this.prune();
    return this.events.size;
  }

  clear(): void {
    this.events.clear();
  }

  private prune(): void {
    const cutoff = this.now() - this.retentionMs;
    for (const [k, v] of this.events) {
      if (v.receivedAtMs < cutoff) this.events.delete(k);
    }
  }
}
