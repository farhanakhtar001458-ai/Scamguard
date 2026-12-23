# Performance benchmarks — KavachCall (Gate E)

**Rule applied: real measurements only. Every number below was produced by a command
run in this environment; raw output is committed under `docs/evidence/`.**
Items that require a physical Android device are listed as **NOT MEASURED** with the
exact commands to run — no estimates are substituted.

---

## 1. Detection-engine processing latency — MEASURED (JVM)

| Field | Value |
|---|---|
| Device/model | Sandbox build host: Linux x86_64 (cloud runner-class VM), no Android device |
| Android version | n/a — this is the shared `:detection` JVM module, not the APK |
| Build variant | Kotlin 2.0.21, Temurin JRE **17.0.9**, `kotlinc` output, `-Xmx512m` |
| Test duration | 1 run: 2 000 warmup + 20 000 measured iterations (~5 s of steady-state work) |
| Sample count | 20 000 |
| Measurement method | `System.nanoTime()` around `engine.ingest(text, ts, "demo")` + `engine.evaluate(ts+5 s)` on a fresh engine per sample, five rotating real Hindi/English/Hinglish scenarios; `tools/perf/EngineBenchmark.kt` |
| Results | **mean 0.243 ms · p50 0.212 ms · p95 0.415 ms · p99 0.537 ms · max 4.41 ms** |
| Evidence | `docs/evidence/perf_engine_latency.txt` (`sink=740000` proves real work) |

**Limitations:** JVM/HotSpot numbers ≠ Android ART on ARM. This bounds the *algorithmic*
cost of scoring; it is not an on-device latency claim.

## 2. Guardian relay response time — MEASURED (local Node)

| Field | Value |
|---|---|
| Device/model | Same sandbox host, loopback (`127.0.0.1`) |
| Software | Node.js v22.22.3, `backend` build (`tsc` → Express) |
| Build variant | `npm run build`, `RATE_LIMIT_PER_MIN=100000` (limiter bypassed to measure the accepted path) |
| Test duration | 300 sequential POSTs (~1.5 s) |
| Sample count | 300 accepted (0 errors) |
| Measurement method | `performance.now()` around `fetch(POST /api/guardian/alerts)` incl. JSON response read |
| Results | **mean 1.509 ms · p50 1.112 ms · p95 2.507 ms · p99 5.179 ms · max 58.395 ms** |
| Evidence | `docs/evidence/perf_relay_latency.txt` |

Side observation (real run): with the **default** limit (10/min) the same bench got
290× HTTP 429 — confirming the rate limiter engages under load.

**Limitations:** loopback only — real WAN RTT/TLS handshake to a deployed relay is
additional and unmeasured here.

## 3. Android device performance — NOT MEASURED (blocker)

Required by the prompt: speech-recognition first-result latency, end-to-end detection
latency on device, peak/average RAM, CPU, battery over a defined session, app startup
time. **No physical device or emulator is available in this build environment, so no
numbers exist for these — and none are invented.**

Exact commands to run on a device (see also `docs/DEVICE_QA_CHECKLIST.md`):

```bash
# app startup (TotalTime column)
adb shell am start -W -n com.kavachcall/.MainActivity
# memory during a 10-minute monitoring session (PSS)
adb shell dumpsys meminfo com.kavachcall
# battery over a defined session (reset → run → read)
adb shell dumpsys battery reset
# ... run the defined 30-minute assisted session ...
adb shell dumpsys batterystats --checkin | grep com.kavachcall
# ASR first-result latency: logcat timestamps around SpeechRecognizer callbacks
adb logcat -s SpeechRecognizer:V
```

### Results table to fill on-device

| Metric | Device | Android | Samples | Result |
|---|---|---|---|---|
| App startup (`am start -W`) | — | — | — | not measured |
| ASR first-result latency | — | — | — | not measured |
| End-to-end detection latency | — | — | — | not measured |
| Peak / avg PSS | — | — | — | not measured |
| CPU during session | — | — | — | not measured |
| Battery over 30-min session | — | — | — | not measured |
| Relay RTT over WAN/TLS | — | — | — | not measured (loopback measured above) |

---

Reproduce:

```bash
# engine
export JAVA_HOME="$PWD/tools/jdk/jdk4py/java-runtime"
tools/kotlinc/node_modules/kotlin-compiler/bin/kotlinc \
  $(find detection/src/main/kotlin -name "*.kt") tools/perf/EngineBenchmark.kt -d /tmp/perf/out
$JAVA_HOME/bin/java -cp "/tmp/perf/out:tools/kotlinc/node_modules/kotlin-compiler/lib/kotlin-stdlib.jar" EngineBenchmarkKt 20000
# relay
cd backend && RELAY_API_KEY=bench-api-key-0123456789abcdef RATE_LIMIT_PER_MIN=100000 PORT=8792 node dist/index.js &
node <bench-script> http://127.0.0.1:8792 bench-api-key-0123456789abcdef 300
```
