import { timingSafeEqual } from "node:crypto";
import type { Request, Response, NextFunction } from "express";

function safeEqual(a: string, b: string): boolean {
  const ab = Buffer.from(a);
  const bb = Buffer.from(b);
  if (ab.length !== bb.length) return false;
  return timingSafeEqual(ab, bb);
}

/** Every guardian alert request must present `Authorization: Bearer <RELAY_API_KEY>`. */
export function requireApiKey(apiKey: string) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const header = req.headers.authorization ?? "";
    const match = /^Bearer\s+(.+)$/.exec(header);
    if (!match || !safeEqual(match[1], apiKey)) {
      res.status(401).json({ error: "unauthorized" });
      return;
    }
    next();
  };
}
