# KavachCall Product Specification

## Problem
People can be manipulated during scam conversations through authority impersonation, fear, isolation, urgency and financial pressure. Phone-number reputation alone is insufficient when scammers rotate numbers or use internet calling services.

## Product proposition
KavachCall is a privacy-first Android behavioral firewall that analyzes supported, user-authorized conversation input locally and explains when multiple coercive behaviors appear together.

## Target users
- Older adults who may benefit from clear, calm safety reminders.
- Family members who voluntarily configure guardian notifications.
- Hackathon evaluators assessing practical privacy-preserving AI.

## Core behavioral stages
### Stage 1 — Authority and Fear (initial weight 30%)
Examples: impersonation of police, CBI, customs, courts or regulators; threats of arrest; fabricated legal allegations.

### Stage 2 — Isolation and Urgency (initial weight 35%)
Examples: instructions not to contact family, pressure to remain on a call, secrecy demands, artificial deadlines and threats of immediate consequences.

### Stage 3 — Financial Extraction (initial weight 35%)
Examples: requests to transfer funds, approve UPI collect requests, disclose credentials, install remote access tools, share screens or liquidate savings.

Examples are indicators, not a complete dictionary. Context matters. Mentioning a bank, police department or scam in a news report is not itself coercion.

## Risk tiers
- 0–29: Low / no warning.
- 30–59: Amber, quiet indication.
- 60–79: Orange, calm reality-check overlay.
- 80–100: Red, prominent warning and optional guardian alert.

These are configurable prototype heuristics, not calibrated probabilities. A single stage must not produce a high-severity warning. At least two independent stages should co-occur for disruptive alerts; the strongest tier requires stronger multi-stage evidence.

## MVP modes
1. Demo Mode — synthetic transcripts and deterministic test scenarios; clearly labelled as simulated.
2. Assisted Mode — user-started, permission-based microphone input where Android permits it.
3. Integrated Mode — future authorized OEM/system-level integration, not assumed available to a normal app.

## Required features
- Hindi, English and Hinglish normalization.
- Explainable three-stage detection.
- Configurable sliding window, initially 90 seconds.
- Offline speech recognition where supported.
- Local-only audio processing.
- No raw audio upload or default audio storage.
- Accessible Hindi/English warnings.
- Optional guardian notification with explicit consent.
- Voluntary 15-minute financial cool-off reminder.
- Local incident metadata and privacy settings.
- Clear platform capability status.

## Non-goals
- Identifying or proving the identity of a caller.
- Guaranteeing detection of every scam.
- Automatically recording calls.
- Accessing protected call audio through platform bypasses.
- Locking banking apps, UPI or accounts.
- Automatically submitting a cybercrime complaint.
- Sending transcripts or audio to family/cloud by default.

## Example UX copy
Hindi warning: “सावधान! यह बातचीत आपको डराकर या दबाव डालकर पैसे ट्रांसफर करवाने की कोशिश हो सकती है।”
Reality check: “रुकें। किसी भरोसेमंद व्यक्ति से स्वतंत्र रूप से पुष्टि करें। दबाव में पैसे ट्रांसफर न करें।”
English: “Pause. Verify independently. Never transfer money under pressure.”

## Success criteria
A working Android MVP builds successfully, runs deterministic tests, explains its risk score, works offline for local detection inputs, and truthfully reports unsupported monitoring capabilities.
