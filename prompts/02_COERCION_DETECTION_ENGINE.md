# TASK 002 — THREE-STAGE COERCION DETECTION ENGINE

Build an independent, deterministic detection engine before connecting audio.

## Stages and initial weights
- Authority and Fear: 30%.
- Isolation and Urgency: 35%.
- Financial Extraction: 35%.

## Required capabilities
- Hindi/Devanagari normalization.
- Hinglish transliteration normalization.
- Canonical phrase mapping.
- Context-aware stage evidence.
- 90-second configurable sliding window.
- Timestamped events.
- Event expiry and duplicate suppression.
- Explainable reasons.
- Configurable risk thresholds.
- At least two independent stages for disruptive alerts.
- No single keyword may produce Red.
- Discussing scams/news must be distinguished from coercing someone.

## Suggested modules
- HinglishNormalizer
- CoercionFSM
- SlidingWindow
- RiskScorer
- CoercionEngine
- DetectionTypes
- DetectionConfig

## Output
Return score, tier, matched stages, evidence reasons, timestamps and confidence/strength indicators. Do not describe the score as a probability.

## Initial UI tiers
- 0–29 Low.
- 30–59 Amber.
- 60–79 Orange.
- 80–100 Red.

Thresholds are prototypes and must be tuned against labelled data.

## Tests
Create tests for benign mentions, isolated stages, two-stage and three-stage patterns, paraphrases, spelling errors, duplicates, stale evidence and sliding-window expiry. Create at least 100 synthetic labelled scenarios.

Do not connect microphone, ASR or backend in this task. Make the engine independently testable and integrate it with the demo UI only after tests pass.
