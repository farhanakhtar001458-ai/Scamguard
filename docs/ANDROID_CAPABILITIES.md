# Android Capabilities and Limitations

## Critical rule
Never claim that a normal third-party Android app can universally capture the audio of another app's cellular, WhatsApp, Skype, Meet or other VoIP call. Access depends on OS version, audio source, device/OEM implementation, app behavior, permissions and policy.

## Supported MVP approach
- Demo Mode: process synthetic transcripts and sample audio assets.
- Assisted Mode: user explicitly starts microphone capture in a supported foreground context; show a persistent/clear monitoring indicator and stop control.
- Integrated Mode: future system/OEM partnership or authorized privileged integration.

## Permissions and services
- Explain microphone use before requesting permission.
- Request only permissions necessary for the selected feature.
- Respect runtime permission denial and revocation.
- Check foreground-service type and microphone service requirements for the target Android SDK.
- Respect background-start restrictions and microphone privacy toggles.
- Do not use Accessibility Service to bypass call-audio restrictions.
- Do not disguise microphone use or suppress system indicators.
- Do not keep microphone capture active after the user stops monitoring.

## Capability checker
At runtime, expose states such as:
- microphone permission granted/denied;
- microphone privacy toggle available/enabled;
- supported audio source available/unavailable;
- foreground monitoring permitted/not permitted;
- model installed/ready/unavailable;
- actual monitoring active/inactive.

The UI must distinguish “monitoring enabled” from “audio source actually available”.

## Battery and latency
Measure on physical devices:
- ASR first-result latency;
- end-to-end detection latency;
- memory footprint;
- CPU utilization;
- battery drain over a defined test interval.

Do not copy estimated latency values into marketing claims.

## Financial controls
A normal app must not claim to lock UPI or banking applications or prevent a transaction. Implement a voluntary cool-off timer and safety checklist only.

## Release checklist
- Test on at least one physical Android device.
- Test app foreground/background transitions.
- Test permission revocation.
- Test Android 12+ behavior and target SDK service requirements.
- Record device model, OS version and exact limitations.
