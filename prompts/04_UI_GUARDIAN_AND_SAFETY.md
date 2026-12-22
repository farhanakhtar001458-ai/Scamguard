# TASK 004 — SENIOR-FRIENDLY UI, GUARDIAN AND SAFETY WORKFLOW

## UI
Implement accessible Jetpack Compose screens:
- Welcome/onboarding.
- Privacy and permission explanation.
- Home dashboard.
- Monitoring capability status.
- Live risk gauge.
- Matched-stage explanation.
- Reality Check warning.
- Guardian setup and consent.
- Incident history.
- Voluntary cool-off reminder.
- Help and reporting.
- Model/offline status.
- Settings.

Use large Hindi/English typography, high contrast, large touch targets, neutral surfaces and calm language. UI state must come from real application state and detection output.

## Guardian
- Guardian contact explicitly configured and verified.
- Consent recorded and revocable.
- Optional notification only.
- Minimal event metadata only.
- No raw audio or full transcript by default.
- Authentication, rate limiting and duplicate suppression.
- Delivery status and retry/error state.
- Local detection works if backend is offline.

Example alert: “KavachCall detected a potentially coercive conversation. Please contact your family member and help them verify the situation independently.”

## Financial safety
Implement a voluntary 15-minute countdown and checklist. Do not claim to lock UPI, banking apps or accounts. Do not block or initiate transactions. Provide official reporting information and user-controlled actions.

## Acceptance
Test navigation, accessibility, guardian opt-in/out, delivery failures and warning presentation. Demo data must be labelled as simulated.
