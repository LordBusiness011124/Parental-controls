# Family App Check (Android prototype)

A one-device Android prototype that helps a parent answer: *"Should my child use this app, what could go wrong, and which precautions would help?"* A child asks for an app, the parent sees an age-specific, source-backed report, and decides: approve, deny, or approve with a daily time limit.

The safety score is an **explainable product heuristic**, not a probability of harm or a security certification. Nothing is ever approved automatically. See [docs/ANDROID_BUILD_PLAN.md](docs/ANDROID_BUILD_PLAN.md) for the full brief this follows.

## Status at a glance

| Area | State |
| --- | --- |
| Setup, PIN, Parent/Child modes | Works. Tested on emulator. |
| Deterministic score engine, report UI | Works. Unit-tested. |
| Request → report → decision → child status | Works. Tested on emulator and with Room instrumentation tests. |
| Blocking + daily limits (accessibility service) | Works on the Android 15 emulator for one test app. **Not tested on a physical device.** Best effort only. |
| Permission inspection and change alerts | Works on emulator against real installed apps. |
| Gemini explanations | Code complete and unit-tested with a fake provider. **Never run against live Gemini** (no Firebase project). |
| Play link sharing | Works on emulator. |
| Real, researched app reports | **Not done.** The catalog contains only three clearly labeled **fictional** demo apps. |

## Build and run

Requirements: JDK 17, Android SDK (platform 35, build-tools 35.0.0), an Android 10+ (API 29+) device or emulator.

```bash
export JAVA_HOME=/path/to/jdk17
echo "sdk.dir=/path/to/android/sdk" > local.properties   # gitignored
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Tests:

```bash
./gradlew testDebugUnitTest            # 63 JVM tests: scoring, PIN, session, usage accounting, AI validation, URL parsing
./gradlew connectedDebugAndroidTest    # 12 tests on a device/emulator: Room transactions, dedup, migrations 1→4, alerts
./gradlew lintDebug
```

## What works offline, what needs Firebase

**Offline (no network, no Firebase):** everything except live AI. Setup, PIN, catalog, scoring, reports, requests, decisions, enforcement, usage, permission audit, alerts, Play-link sharing, and a deterministic offline explanation on every report.

**Needs Firebase (optional, off by default):** the "Generate AI explanation" button. Set these as Gradle properties (for example in `~/.gradle/gradle.properties`; never commit them):

```
firebase.projectId=...
firebase.appId=...
firebase.apiKey=...        # Firebase project identifier, protected by App Check; not a Gemini secret
gemini.model=...           # a currently supported model name; chosen by configuration, not hardcoded
```

You also need an AI Logic-enabled Firebase project, App Check (Play Integrity in release; the debug provider in debug builds), and to verify current quotas and pricing. Without these, `isConfigured` is false and the UI says so. A parent must also switch AI on per install. Only the package name, age band and public curated evidence are sent. Never the child's name, request text, usage or device identifiers.

## Permissions and why

| Access | Why | If missing |
| --- | --- | --- |
| Accessibility service (user enables in Settings) | Learns which app window is in front, to block denied/exhausted apps and count time. Configured with `canRetrieveWindowContent=false`, so it cannot read messages, text fields, screens or browsing. | Status shows "Access not granted"; no blocking. |
| Usage access (user enables in Settings) | Re-checks measured time via UsageStatsManager after a restart. | Falls back to the app's own checkpoints. |
| Notifications | Tells a parent when protection stops or something needs review. Text is deliberately generic because the device is shared. | No local alerts. |
| Package visibility via `<queries>` (launchable apps) | Lists installed apps and their permissions. `QUERY_ALL_PACKAGES` is not used. | Fewer apps visible. |

Status is never shown as active unless the service is actually connected.

## Demo without an Android device

An emulator runs the full app, including blocking. With JDK 17 and the Android SDK installed:

```bash
./scripts/demo-emulator.sh      # creates the AVD if needed, boots it with a window, installs and launches the app
```

In the emulator, enable *Family App Check* under Settings → Accessibility to demo blocking.

## Offline demo script

1. Install, open the app, create a PIN and a child profile (age band 13–15).
2. In Child mode, open **ChatterBox (FICTIONAL DEMO)** and tap *Ask a parent*.
3. Tap *Parent mode* (scroll down), enter the PIN. Open the pending request and read the report: score, flags (unresolved vulnerability), age relevance, sources, scenario toggle.
4. Choose *Approved with daily limit*, save. Return to Child mode: the request shows "Approved with conditions".
5. To demo blocking with a real installed app: **Installed apps and permissions** → pick a harmless app (e.g. Calendar) → set a 1-minute daily limit. In Settings → Accessibility, enable *Family App Check*. Open the app; after a minute the overlay appears and the app is sent home.
6. Back in Parent mode tap **Simulate advisory (DEMO)**: a clearly labeled fictional alert appears. Acknowledge it, then resolve it separately.
7. Turn the accessibility service off in Settings: Protection status changes to "Access not granted" (on the next dashboard view), and a local notification is posted if notifications are allowed.

## Known limitations

- **Not tamper-proof.** Blocking is best effort. It can be defeated by disabling the service, reboot/safe mode, uninstalling, or changing the clock. Time and zone changes are flagged, not prevented. Strong enforcement needs device/profile-owner management, which is a future `ManagedDeviceEnforcer`.
- **No install interception.** Approval is permission inside this app; it does not install anything or make Play enforce it. New packages are noticed after install.
- **Parent mode is a local PIN gate**, not a security boundary against someone who controls the device. There is no PIN reset: clearing app data is the only way (it also deletes the profile and decisions). Lockout timing uses the wall clock so it survives reboot, which means changing the clock can shorten a lockout.
- **Multi-window and picture-in-picture** are not modelled; only the package that last received window focus is counted. A session spanning midnight is credited to its starting day until the next 5-second tick.
- **Evidence is demo data.** Real, sourced reports (developer docs, regulator publications, official advisories) still have to be researched and added; scores for real apps must not be shown until they are. Unknown apps get no score.
- **Mitigation cap (0.6), age-rubric deltas and label bands are unvalidated design choices.**
- Periodic checks (WorkManager, 6 h) are delayed by Android; there are no instant breach notifications. "Simulate advisory" is a labeled demo.
- Single device, single child, no backend, no cross-device sync or remote commands.
- Accessibility with TalkBack and large text was designed for (text status labels, scrolling layouts, heading semantics) but **not tested with TalkBack**.
- Only tested on an arm64 Android 15 emulator. **No physical device has been tested.** Accessibility event behaviour varies by OEM and Android version.

## Architecture note

Single module, Kotlin, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, kotlinx.serialization, hand-rolled `AppContainer`.

- `domain/` is pure Kotlin and unit tested: `scoring` (`ScoreEngine`, versioned `Rubric`), `evidence`, `requests`/`policies`, `enforcement` (`EnforcementRules`, `UsageAccountant`, `ClockWatcher`), `ai` (prompt, validator, orchestration, offline fallback), `alerts`.
- `data/` holds Room (entities, DAOs, repositories, auto-migrations with exported schemas), PIN storage, the bundled catalog loader, and the Firebase Gemini provider.
- `platform/` holds Android-specific code: the accessibility service and overlay, allowlist, UsageStats reader, PackageManager inspector and auditor, notifications, WorkManager worker.
- `ui/` holds setup, child, parent and report screens. Parent content exists in composition only while the in-memory session is in Parent mode, so relocking (background, inactivity after 2 minutes, explicit switch) tears down the parent back stack. A restart always begins in Child mode; there are no deep links.

Key invariants: the score is computed only by `ScoreEngine`; AI output is text that is validated against known evidence IDs and can never change a score or policy; request, policy and audit writes are one transaction; approval never equals installed.
