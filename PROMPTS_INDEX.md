# KavachCall Prompt Library

This repository contains the complete development instructions consolidated from the KavachCall planning conversation.

## Start here
- [MASTER_PROMPT.md](../MASTER_PROMPT.md) — give this to the coding agent first. It instructs the agent to read the repository specifications and execute the project in phases.

## Supporting specifications
- [Product specification](docs/PRODUCT_SPEC.md)
- [Architecture](docs/ARCHITECTURE.md)
- [Android capabilities and limitations](docs/ANDROID_CAPABILITIES.md)
- [Privacy and security](docs/PRIVACY_SECURITY.md)
- [Testing and hackathon demo](docs/TESTING_AND_DEMO.md)

## Execution prompts
1. [Repository audit and Android initialization](prompts/01_REPOSITORY_AUDIT_AND_ANDROID_INIT.md)
2. [Three-stage coercion detection engine](prompts/02_COERCION_DETECTION_ENGINE.md)
3. [Offline ASR and Android audio integration](prompts/03_OFFLINE_ASR_AND_ANDROID_AUDIO.md)
4. [Senior-friendly UI and guardian protection](prompts/04_UI_GUARDIAN_AND_SAFETY.md)
5. [QA, privacy audit and APK release](prompts/05_QA_SECURITY_AND_RELEASE.md)
6. [Multi-agent orchestration workflow](prompts/06_MULTI_AGENT_WORKFLOW.md)

## How the coding agent should use this library
1. Clone/open this repository.
2. Read MASTER_PROMPT.md and every linked specification.
3. Audit the actual code before making assumptions.
4. Follow phases in dependency order.
5. Use the individual task prompts as execution checklists, not as permission to skip tests.
6. Update docs/DEVELOPMENT_STATUS.md after each milestone.
7. Never represent demo functionality as real call monitoring.

## Important product boundaries
KavachCall is not a phone-number blacklist, a banking lock, or a covert call recorder. The product detects conversational coercion from supported, user-authorized input sources. Android restrictions may prevent access to audio from other applications' calls. See docs/ANDROID_CAPABILITIES.md.
