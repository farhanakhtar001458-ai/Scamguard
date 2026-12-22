# TASK 006 — MULTI-AGENT ORCHESTRATION WORKFLOW

The CTO/orchestrator owns integration and assigns independent tasks.

## Agent roles
1. CTO / Architect — audit, architecture, contracts, integration, release.
2. Android Engineer — Kotlin, Compose, permissions, services and native integration.
3. Detection Engineer — FSM, normalizer, scoring, test corpus.
4. Edge AI Engineer — ASR provider, model packaging, inference and memory.
5. UI/UX Engineer — accessible screens and state integration.
6. Backend Engineer — optional guardian relay, authentication and notifications.
7. QA/Security Engineer — test, privacy, performance and release audit.

If the coding environment does not support subagents, execute sequentially and maintain the same ownership boundaries.

## Dependency graph
- CTO audit precedes all work.
- Detection engine contract and tests can be built independently.
- UI shell can proceed using typed interfaces and Demo Mode.
- ASR depends on Android project foundation.
- Android capture depends on permissions/capability design.
- Guardian backend can proceed independently but must match typed event contract.
- Integration follows module completion.
- QA runs after each merge and before release.

## Coordination rules
- Assign non-overlapping file ownership.
- Define input/output contracts before parallel work.
- Use separate feature branches where possible.
- Do not let agents overwrite each other's changes.
- Require tests and a concise handoff report from each agent.
- CTO reviews and integrates changes.
- Never claim parallel execution if unavailable.

## Milestone gates
Gate 1: Buildable Android shell.
Gate 2: Detection engine tests pass.
Gate 3: Offline ASR integration verified.
Gate 4: Supported audio input verified on device.
Gate 5: UI, guardian and safety flows integrated.
Gate 6: Privacy/security and release tests pass.

At each gate update docs/DEVELOPMENT_STATUS.md and report actual evidence.
