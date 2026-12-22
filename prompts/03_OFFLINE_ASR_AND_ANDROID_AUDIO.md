# TASK 003 — OFFLINE ASR AND ANDROID AUDIO CAPABILITY

Integrate on-device speech recognition and supported Android audio input.

## ASR provider abstraction
Implement:
- initialize()
- start()
- processAudioChunk()
- stop()
- release()
- getStatus()

Evaluate Vosk Hindi and whisper.cpp multilingual models for model size, license, Android integration, Hindi/English quality, memory and latency. Do not select a model solely from assumed benchmarks.

## Audio lifecycle
- Explicit user start and stop.
- Permission explanation.
- Supported Android capture source only.
- Short in-memory audio frames.
- Prompt buffer disposal.
- No persistent raw audio.
- No network upload.
- Visible monitoring indicator.
- Handle permission revocation, model failure and low memory.

## Android constraints
Do not assume that a third-party app can capture cellular or another app's VoIP downlink audio. Test the actual device/OS and document the result. Do not use Accessibility to bypass restrictions or conceal recording.

Support honest modes:
1. Demo Mode — synthetic transcript.
2. Assisted Mode — user-initiated microphone input where supported.
3. Integrated Mode — future authorized OEM/system integration.

The UI must report the real capability state. Never show “live monitoring” when the input source is unavailable.

## Performance
Measure ASR first-result latency, end-to-end detection latency, memory and battery on a physical device. Do not claim estimated performance as measured.

## Acceptance
Offline transcription feeds the real detection engine, raw audio remains local, capture can be stopped, and all unsupported states are visible.
