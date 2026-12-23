# KavachCall — physical-device QA checklist (Gate D)

**Status: NOT EXECUTED in this environment** (no physical device/emulator available
to the sandbox). The commands below are exactly what a developer must run.
Record device model, Android version, date and results in the table at the bottom.

## Setup

```bash
# build + install debug APK (from CI artifact or a local Android SDK machine)
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant com.kavachcall android.permission.RECORD_AUDIO   # for capture tests
```

Run instrumented tests (4 tests: launch, consent defaults, capture-denied, capture-lifecycle):

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Manual test matrix

| # | Scenario | Steps | Expected (honest) result | Pass? |
|---|---|---|---|---|
| 1 | Microphone permission granted | Onboarding → accept mic consent → Start monitoring | Permission dialog appears only after explanation; monitoring starts; **system mic indicator visible** | ☐ |
| 2 | Permission denied | Deny at the dialog | Status shows PERMISSION_DENIED; monitoring does not start; no silent capture | ☐ |
| 3 | Permission revoked during monitoring | Start monitoring → Settings → revoke mic | Capture stops; status PERMISSION_DENIED; service exits | ☐ |
| 4 | App backgrounded | Home button while monitoring | FGS notification stays; capture continues only as platform allows; no crash | ☐ |
| 5 | App returned to foreground | Re-open app | Dashboard reflects live state (no stale "ACTIVE" when stopped) | ☐ |
| 6 | FGS notification visible | Start monitoring | Persistent notification "KavachCall monitoring is on" with **Stop** action | ☐ |
| 7 | Stop action works | Tap Stop in notification | Monitoring stops; indicator off; state INACTIVE in app | ☐ |
| 8 | Audio source unavailable | Emulator without mic / revoke mid-run | Error surfaced honestly, no fake "listening" state | ☐ |
| 9 | Recognition provider fails | Airplane mode ON + strict-offline (network toggle OFF) + speak | Status **NETWORK_REQUIRED** and listening HALTS — never silent network fallback | ☐ |
| 10 | Low-memory condition | Developer options → "Don't keep activities" + memory monitor | No crash; service/prefs survive; incident data intact | ☐ |
| 11 | App process recreation | `adb shell am kill com.kavachcall` (while backgrounded) | Relaunch restores prefs/consents; no data corruption | ☐ |
| 12 | Monitoring service shutdown | Stop via notification + via in-app button | Both paths stop service; no orphan process (`adb shell dumpsys activity services \| grep KavachCall`) | ☐ |
| 13 | Guardian backend offline | Set relay URL to unreachable host, trigger test alert | Delivery status **FAILED** with reason; **local detection keeps working** | ☐ |
| 14 | Guardian backend online | Run `backend` locally (`npm start`), relay URL `http://10.0.2.2:8787` (emulator) or LAN IP, API key set | 201 `accepted` shown as delivered-to-relay (not "guardian notified") | ☐ |
| 15 | Strict-offline recognition | Toggle network recognition OFF (default), Wi-Fi off, assisted listening | Either on-device results, or NETWORK_REQUIRED halt | ☐ |

## Optional measurements for Gate E (record real numbers only)

```bash
adb shell am start -W -n com.kavachcall/.MainActivity        # TotalTime = startup
adb shell dumpsys meminfo com.kavachcall | head -20          # PSS during monitoring
adb shell dumpsys battery reset && <30 min session> && adb shell dumpsys batterystats --checkin | grep com.kavachcall
```

## Results record (fill on a real device)

| Device | Android | Date | Tester | Result summary |
|---|---|---|---|---|
| — | — | — | — | **Not yet run — device unavailable in build environment** |
