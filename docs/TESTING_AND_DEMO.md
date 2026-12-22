# KavachCall Testing and Hackathon Demo

## Synthetic test corpus
Create at least 100 labelled synthetic scenarios. Keep them in version control only if they contain no real personal data.

Categories:
1. Normal family conversation.
2. News report mentioning police/CBI/RBI.
3. Educational discussion of cyber fraud.
4. Legitimate parcel delivery.
5. Legitimate banking support discussion.
6. Isolated authority/fear indicators.
7. Isolated isolation/urgency indicators.
8. Isolated financial-extraction indicators.
9. Two-stage co-occurrence.
10. Three-stage coercion sequence.
11. Hindi and Devanagari variations.
12. Hinglish and transliteration variations.
13. ASR misspellings and partial phrases.
14. Duplicate evidence.
15. Events expiring outside the 90-second window.

## Unit tests
- Normalizer canonicalization.
- Stage classification.
- Context suppression.
- Sliding-window expiry.
- Duplicate suppression.
- Score bounds 0–100.
- Tier mapping.
- Minimum independent-stage requirement.
- No single keyword creates Red.
- Stable behavior with out-of-order timestamps.
- Empty/garbled ASR output.
- Model unavailable fallback.

## Metrics
Report:
- precision;
- recall;
- F1;
- false-positive rate;
- false-negative rate;
- ASR latency;
- detection latency;
- memory use;
- battery impact.

State test-set composition and limitations. Synthetic corpus results are not real-world accuracy.

## Hackathon demonstration
### Scenario A — Benign news
A synthetic news transcript mentions CBI and cybercrime. Expected: no disruptive alert.

### Scenario B — Two-stage concern
Synthetic transcript combines authority pressure and secrecy/urgency. Expected: Orange reality-check warning with evidence explanation.

### Scenario C — High-risk pattern
Synthetic transcript includes all three behavioral dimensions. Expected: Red warning, clear reasons, optional guardian event (only if consent is configured) and voluntary cool-off reminder.

Use Demo Mode when actual call audio cannot be captured. Label it “SIMULATED DEMO — NOT LIVE CALL MONITORING”.

## Acceptance
A demo is valid only if the UI is driven by the real detection engine. Do not hardcode a red screen for a sample scenario; feed the sample text through the same engine used by the app.
