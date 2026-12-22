# KavachCall (Scamguard)

KavachCall is an Android-first, privacy-first behavioral scam-detection project. It aims to identify combinations of social-engineering behaviors—authority/fear, isolation/urgency and financial extraction—using supported, user-authorized input sources and on-device processing.

## Start here

**Give [MASTER_PROMPT.md](MASTER_PROMPT.md) to your coding agent.** It instructs the agent to audit this repository, read the specifications and prompt library, then implement and test the Android application in phases.

- [Master autonomous development prompt](MASTER_PROMPT.md)
- [Prompt library index](PROMPTS_INDEX.md)
- [Product specification](docs/PRODUCT_SPEC.md)
- [Technical architecture](docs/ARCHITECTURE.md)
- [Android capabilities and limitations](docs/ANDROID_CAPABILITIES.md)
- [Privacy and security requirements](docs/PRIVACY_SECURITY.md)
- [Testing and hackathon demo plan](docs/TESTING_AND_DEMO.md)

## Execution prompts

See [prompts/](prompts/) for repository initialization, detection engine, offline ASR/audio integration, UI/guardian protection, QA/release and multi-agent workflow prompts.

## Important limitations

KavachCall must not claim that an ordinary Android app can always access cellular or third-party VoIP call audio. Actual access must be verified on target devices and remain within Android permissions and policies. Demo transcripts must be labelled simulated. The app does not lock UPI/banking applications; its cool-off experience is voluntary. Raw audio must never be uploaded.

## Current development state

See `docs/DEVELOPMENT_STATUS.md` for the latest implementation and test status. Do not infer that a feature is implemented merely because it appears in the product specification.
