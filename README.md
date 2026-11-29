# Family App Check (Android prototype)

> **Submission overview:** [docs/SUBMISSION.md](docs/SUBMISSION.md) · **Security notes:** [SECURITY.md](SECURITY.md)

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
| Gemini explanations | **Verified live on the emulator** through Firebase AI Logic with App Check (debug token) on the free Spark plan: real `gemini-3.5-flash` output passed validation and was used. Also checked against the Gemini API directly, including prompt-injection resistance. Not yet tried from the on-screen toggle/button, a release build (Play Integrity), or a physical device. |
| Play link sharing | Works on emulator. |
| Real, researched app reports | **26 real apps, 309 claims** researched from primary sources and independently re-verified (every quote re-fetched; `curation/check_claims.py` also audits numbers in claims). **18 are scored** (all six dimensions covered); 8 show *Insufficient evidence* (WhatsApp, Telegram, Candy Crush, Google Classroom, Among Us, Kahoot!, Subway Surfers, Zoom). 9 Duolingo quotes come from JavaScript-only pages and still need a human spot-check. Three clearly labeled **fictional** demo apps remain for the offline demo. Severity numbers are curator judgments; each dimension rests on a few sources. |
| Live app search (child and parent) | **Verified end to end on the emulator** (PIN-gated parent, child search with live Google Play results, AI name lookup, Play-link share, request, the parent's research and decision, child sees the decision). Free-tier AI quota limits how many checks can run per day; a full provisional rating was captured live (Brawl Stars: 7 verified claims, all six dimensions, 64/100, low confidence). Gemini itself is intermittently slow or unavailable; the app times out, retries and says so. |
| Research an app not in the catalog | **Works live on the emulator** (Discord: 11 claims read from discord.com pages, 0 fabricated; a fake package returns nothing). Free tier, 2 AI calls per research. Preliminary findings only: no score. |
| Evidence freshness check | Age-based check always works. The AI "check with web search" button reaches Gemini but **Google Search grounding hit the free-tier quota**, so the app shows "The free AI quota was reached" and keeps the age-based check; it likely needs a billed plan to run. |

## Screenshots

Taken on an Android emulator running the current build.

| Child: search for an app | Parent: what needs a decision | Strict mode: new app is locked |
| --- | --- | --- |
| ![Child home](docs/screenshots/05-child-home.png) | ![Parent home](docs/screenshots/06-parent-home.png) | ![Strict mode block screen](docs/screenshots/07-strict-mode-block.png) |

The child never sees a safety rating. The parent does, with sources:

| Provisional report for an app outside the reviewed list | The source quote behind a finding | Settings locked in Child mode |
| --- | --- | --- |
| ![Provisional report](docs/screenshots/02-provisional-report-unreviewed-app.png) | ![Evidence with source quote](docs/screenshots/03-evidence-with-source-quote.png) | ![Settings locked](docs/screenshots/04-settings-locked-in-child-mode.png) |

## Hybrid AI: on-device Gemini Nano + cloud Gemini (Firebase AI Logic)

All AI inference goes through **Firebase AI Logic** (`FirebaseGeminiProvider`), with App Check. It uses the hybrid mode `InferenceMode.PREFER_ON_DEVICE`: Gemini Nano on the phone (via AICore / ML Kit Prompt API) when the device supports it, the cloud Gemini model otherwise. Each feature picks the mode that fits its privacy needs:

| Feature | Runs | Why |
| --- | --- | --- |
| Child types an app name in search ("Find … with AI") | **On-device first**, cloud fallback | The child's own words stay on the phone when Nano is available. The UI tells the child when that happened. |
| Plain-language explanation of a report | **On-device first** (first attempt), cloud retries | Short, public evidence only; saves free-tier quota. Output is validated either way. |
| Reading official web pages, extracting quotes, provisional rating | **Cloud only** | Needs a large model and long pages; on-device requests are capped at 4000 tokens. |
| The safety score | **No AI** | Deterministic engine. |

```mermaid
flowchart LR
    C[Child types an app name] --> A{Phone supports<br/>Gemini Nano?}
    A -- yes --> N["On-device Gemini Nano<br/>(the words stay on the phone)"]
    A -- "no, busy, or unusable answer" --> G["Cloud Gemini<br/>Firebase AI Logic + App Check"]
    N -- "answer fails validation" --> G
    N --> V[Validate the output]
    G --> V
    V --> R[Report for the parent]
    E["Fixed scoring engine<br/>(no AI)"] --> R
    R --> P{Parent decides}
    P --> D[Approve, limit, or deny]
```

Parents see the on-device status (unsupported / downloadable / downloading / ready) in a "Private on-device AI" card and can start the model download; the app also requests it at startup. Where a report was generated is shown on it ("on-device Gemini Nano" or "cloud: model").

Verified: the hybrid call and cloud fallback run live on the emulator (which has no Nano: status `UNSUPPORTED`, request served by the cloud model). **On-device Nano itself has not been verified on a physical supported phone yet** (needs a Pixel 10/11 or Galaxy S26 class device). The hybrid SDK is experimental (`firebase-ai-ondevice` 16.0.0-beta08, not in the Firebase BoM); requires Kotlin 2.4 and AGP 8.13.

## Build and run

For a build with **no Firebase keys baked in** (safe to hand to someone else; live AI is simply off), pass empty properties: `./gradlew assembleDebug -Pfirebase.projectId= -Pfirebase.appId= -Pfirebase.apiKey= -Pgemini.model=`.

Requirements: JDK 17 to 21 (Gradle 8.14 cannot parse JDK 25), Android SDK (platform 35, build-tools 35.0.0), an Android 10+ (API 29+) device or emulator.

**Device labs that refuse device-administrator apps** (for example Samsung Remote Test Lab says "This admin app installation is not allowed"): build the `lab` variant, `./gradlew :app:assembleLab`. It is the debug build with the device-admin receiver removed (the uninstall-protection card is then hidden); output: `app/build/outputs/apk/lab/app-lab.apk`. Add the same `-P...=` empty properties for a keyless version.

```bash
export JAVA_HOME=/path/to/jdk17
echo "sdk.dir=/path/to/android/sdk" > local.properties   # gitignored
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Tests:

```bash
./gradlew testDebugUnitTest            # 150 JVM tests: scoring, provisional ratings, PIN, session, usage accounting, AI/research validation, URL safety, catalog provenance
./gradlew connectedDebugAndroidTest    # on-device tests: Room transactions, dedup, migrations, alerts (uninstalls the app afterwards, erasing its data)
./gradlew lintDebug
```

## What works offline, what needs Firebase

**Offline (no network, no Firebase):** everything except live AI. Setup, PIN, catalog, scoring, reports, requests, decisions, enforcement, usage, permission audit, alerts, Play-link sharing, and a deterministic offline explanation on every report.

**Needs Firebase (optional, off by default):** the "Generate AI explanation" button. Set these as Gradle properties (for example in `~/.gradle/gradle.properties`; never commit them):

```
firebase.projectId=...
firebase.appId=...
firebase.apiKey=...        # Firebase project identifier, protected by App Check; not a Gemini secret
gemini.model=...           # a currently supported model; configuration, not hardcoded. `gemini-3.5-flash-lite` answers in ~7-10 s; the larger `gemini-3.5-flash` took 40-80 s per call under load on 2026-11-17 and made the 3-call research flow too slow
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

## Evidence database and curation

Real apps live in `app/src/main/assets/catalog/real_catalog.json`, generated by `curation/build_catalog.py` from `curation/research/*.verified.json`. Pipeline:

1. Researchers collect claims with an **exact quote**, source URL, tier and dates from primary sources only (developer docs, regulators, official advisories).
2. `curation/verify_quotes.py` fetches each URL with an honest user agent and checks the quote appears on the page. Anything unreachable or not found is marked and **cannot be used**.
3. `build_catalog.py` asserts every cited item is `VERIFIED`, then adds curator judgments (severity, traits, age-specific mitigations). A dimension with no verified evidence is left out, so the app shows *Insufficient evidence*.

Keeping it current: each source has a `checkedAt` date and the report flags sources older than 180 days. Optionally, a parent can ask Gemini (with Google Search grounding) whether evidence looks outdated. Its answers are validated and shown as **unverified suggestions** plus a review alert. They never change evidence, scores or decisions; a person re-researches and re-runs the pipeline.

### Researching an app that is not in the catalog (free)

On a request for an unknown app, a parent can turn on AI and press **Research this app**. Without paid web search, it works in two steps:
1. Gemini names candidate official pages from its own knowledge (no search quota used).
2. **The app fetches those pages itself** (https only, public hosts only, honest user agent, size and redirect limits, private-network addresses blocked) and asks Gemini to extract claims from the real page text. A claim is kept **only if its quote appears word-for-word** in a page the app fetched, so invented URLs and invented quotes are discarded.

Results are saved as findings, grouped by dimension, with links and quotes. Source types are marked unreviewed (except known regulator domains) and incident status is never claimed resolved.

**Provisional rating.** A third AI call proposes severity inputs per dimension *from those verified quotes only*; the same `ScoreEngine` then does the arithmetic. Safeguards (all deterministic, tested): evidence cited for a dimension must be filed under that same dimension; severity is rounded to half-steps and capped at 4.0 unless a cited claim is an incident; mitigations are capped at 0.25 each and count as "on by default" only if a cited quote contains the word "default"; invalid pieces are dropped, not repaired; **a number appears only if all six dimensions have evidence**, otherwise "Insufficient evidence". Every provisional report carries a prominent "Provisional, not reviewed" banner and flag, and confidence is forced to LOW. It never approves anything.

**Child view.** A child types an app name and sees live Google Play results (name and developer; tap one), or pastes a Play link/ID. The child sees **no safety rating, score or report**, only the app's name and an "Ask a parent" button; the rating and the AI research are for the parent. After a parent approves, an "Install from Google Play" button opens that app's Play page (the child taps Install there; this app never installs anything itself). The search words are sent to Google Play; the Play search is unofficial, so if it fails the paste-a-link box still works. **Reading pages.** Long legal pages are not simply truncated: the app shows the AI the most relevant passages (chosen by child-safety keywords) while still verifying every quote against the full text. Each report lists the pages actually read. Sites that load their text with JavaScript (Twitch's legal pages, many `help.*` sites) give the app only a few hundred readable characters, so it says so and links the official pages for a person to read; it never invents findings. Verified live on the emulator: Brawl Stars 12 claims, YouTube Music 8, Twitch none (JavaScript-only).

Limits: the provisional severity inputs are AI judgments and the rating can be wrong; the AI guesses the app's identity from the package ID alone; sites that block automated access, require JavaScript, or serve PDFs produce nothing; popular apps work best; a missing finding is not evidence of safety. To turn findings into a scored catalog entry, add the sources to `curation/` and re-run the build.

## Try it on your own Android phone (no Firebase needed)

Download `FamilyAppCheck-1.2.0-offline-debug.apk` from the latest GitHub Release and install it (Android will ask you to allow installs from your browser or file manager). It contains no Firebase key, so **live AI and App Check are off**; everything else works: setup and PIN, the 26 reported apps, requests and decisions, strict mode, blocking, several children, and the protection alerts. AI features show their offline fallbacks. Turn on the Accessibility service when asked, then install any other app to see strict mode lock it. To build the same keyless APK yourself, pass empty values: `./gradlew :app:assembleDebug -Pfirebase.projectId= -Pfirebase.appId= -Pfirebase.apiKey=`.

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

## Cost: everything here is free

| Item | Cost |
| --- | --- |
| Android SDK, emulator, Gradle, JDK | Free |
| GitHub private repo and CI (`.github/workflows/ci.yml`, 2,000 included minutes/month) | Free |
| App, Room, WorkManager, offline catalog and scoring | Free |
| Firebase AI Logic with the **Gemini Developer API** backend (Spark plan, no card) | Free tier, rate limited |
| App Check debug provider | Free |

Not used because they cost money: Vertex AI backend, billed Gemini tiers, and a Google Play developer account ($25 one-time, only needed to publish; sideloading an APK is free). The app protects the free tier: AI is off by default, runs only when a parent presses a button, is capped at 20 real calls per day (cache hits are free), stops retrying and pauses for 15 minutes when the backend reports quota exhaustion, and nothing calls AI in the background. Google Search grounding for the freshness check may need a billed plan; if it returns a quota error the app just says so and keeps the age-based check.

## Firebase setup notes (learned the hard way)

- Use a **dedicated API key** restricted to **both** *Firebase AI Logic API* and *Firebase App Check API* (an AI Studio Gemini key cannot be combined with them). Optionally restrict it to the Android app (package + SHA-1).
- Register the app in App Check (Play Integrity) and add the debug build's debug token under *Manage debug tokens*. Debug tokens are secrets; delete them when done.
- Gemini 3.x thinking models count reasoning tokens toward `maxOutputTokens`; the provider uses 6000 to avoid `MAX_TOKENS` stops.
- On-device live test: `adb shell am instrument -w -e class com.hackathon.parentalcontrols.FirebaseGeminiLiveTest com.hackathon.parentalcontrols.test/androidx.test.runner.AndroidJUnitRunner` (skips if Firebase is not configured). Running `connectedDebugAndroidTest` uninstalls the app and erases its data.

## What is left to finish (needs a person)

1. **Firebase:** done and verified on the emulator (see notes above). Remaining: confirm the in-app toggle and button, and test a release build with real Play Integrity.
2. **Test on a real Android phone.** Accessibility event behaviour differs by manufacturer and Android version; blocking, time counting, the overlay and recovery must be checked on the target device before claiming they work there.
3. **Test with TalkBack and large text** (designed for, never tested).
4. **Review the real reports** for accuracy and tone before showing them to anyone: severity numbers are curator judgments, and each dimension rests on only a few sources.
5. **WhatsApp:** its help center blocks automated verification. Open the cited pages in a browser, confirm the quotes yourself, and re-run `curation/build_catalog.py`; otherwise it stays "Insufficient evidence".
6. **Optional:** add more apps with the curation pipeline; separate parent and child devices and managed-device enforcement are future work. Publishing on Google Play would also need a Play policy declaration for the Accessibility API and the $25 developer account.

## Known limitations

- **Not tamper-proof.** Blocking is best effort. It can be defeated by disabling the service, reboot/safe mode, uninstalling, or changing the clock. Time and zone changes are flagged, not prevented. Strong enforcement needs device/profile-owner management, which is a future `ManagedDeviceEnforcer`.
- **No install interception.** Approval is permission inside this app; it does not install anything or make Play enforce it. New packages are noticed after install.
- **Parent mode is a local PIN gate**, not a security boundary against someone who controls the device. There is no PIN reset: clearing app data is the only way (it also deletes the profile and decisions). Lockout timing uses the wall clock so it survives reboot, which means changing the clock can shorten a lockout.
- **Multi-window and picture-in-picture** are not modelled; only the package that last received window focus is counted. A session spanning midnight is credited to its starting day until the next 5-second tick.
- **Real evidence is thin and curator-judged.** Each real dimension rests on 1-4 sources, mostly developer documentation (self-reported). Severity, trait and mitigation numbers are the curator's judgments from those claims, not measurements. Confidence is capped at MEDIUM and never HIGH with an unassessed dimension. Several sources are undated; some pages could not be machine-verified (Meta, Roblox help center) and were excluded. Duolingo's pages are JavaScript-rendered and were verified through a headless-browser render. Scores for real apps should be reviewed by a person before being relied on. Unknown apps get no score.
- **Mitigation cap (0.6), age-rubric deltas and label bands are unvalidated design choices.**
- Periodic checks (WorkManager, 6 h) are delayed by Android; there are no instant breach notifications. "Simulate advisory" is a labeled demo.
- Single device (several children can share it, one active at a time), no backend, no cross-device sync or remote commands. Approving from a parent's own phone is not built.
- Accessibility with TalkBack and large text was designed for (text status labels, scrolling layouts, heading semantics) but **not tested with TalkBack**.
- Only tested on an arm64 Android 15 emulator. **No physical device has been tested.** Accessibility event behaviour varies by OEM and Android version.

## Architecture note

Single module, Kotlin, Compose Material 3, Navigation Compose, Room, DataStore, WorkManager, kotlinx.serialization, hand-rolled `AppContainer`.

- `domain/` is pure Kotlin and unit tested: `scoring` (`ScoreEngine`, versioned `Rubric`), `evidence`, `requests`/`policies`, `enforcement` (`EnforcementRules`, `UsageAccountant`, `ClockWatcher`), `ai` (prompt, validator, orchestration, offline fallback), `alerts`.
- `data/` holds Room (entities, DAOs, repositories, auto-migrations with exported schemas), PIN storage, the bundled catalog loader, and the Firebase Gemini provider.
- `platform/` holds Android-specific code: the accessibility service and overlay, allowlist, UsageStats reader, PackageManager inspector and auditor, notifications, WorkManager worker.
- `ui/` holds setup, child, parent and report screens. Parent content exists in composition only while the in-memory session is in Parent mode, so relocking (background, inactivity after 2 minutes, explicit switch) tears down the parent back stack. A restart always begins in Child mode; there are no deep links.

Key invariants: the score is computed only by `ScoreEngine`; AI output is text that is validated against known evidence IDs and can never change a score or policy; request, policy and audit writes are one transaction; approval never equals installed.

## Strict mode, new apps and several children

- **Strict mode** (Parent → Family): apps the child installed are blocked until a parent allows or blocks them. System apps (Phone, Settings, launcher, keyboard) are never blocked, and a parent's decision always wins. Verified live on the emulator with a test app; not yet verified on a physical phone.
- **New apps** (Parent → Home): apps installed on the phone with no decision yet, with Allow, Block and Safety review. A notification is posted when an app is installed. The app cannot stop an install.
- **Download from search:** a child's search result has *Download on Google Play*, which tells the parent and opens that app's Play page; the child taps Install there. This app never installs anything itself.
- **Uninstall and reset lock:** in Child mode the system uninstall confirmation and the Reset pages are locked unless a parent entered the PIN recently. This matches screen class names, which vary by manufacturer, so it is best-effort and not verified on a real phone. A factory reset from the hardware keys cannot be blocked by an app; Factory Reset Protection (the parent's Google account) is the real defence.
- **Several children:** add children under Parent → Family and choose who is using the phone. One child is active at a time; usage time is counted per app for the whole phone.

### Tamper resistance: what a determined child can still do

The app cannot be tamper-proof (that needs Family Link or a device-owner setup), so it layers several defences and tells the parent when one fails.

| A child tries to… | What the app does | What it cannot do |
| --- | --- | --- |
| Turn off the Accessibility service | The Settings pages that do it are locked in Child mode. A background watchdog (about every 15 min, and whenever apps change) raises a "Protection was off" alert and a notification. Verified on the emulator. | The alert is not instant; Android may delay background work. A parent can still switch it off. |
| Uninstall the app | Device-administrator status makes Android refuse the uninstall (verified: `DELETE_FAILED_DEVICE_POLICY_MANAGER`). The uninstall screen is also locked in Child mode, and turning the admin off notifies the parent. | Not verified on a physical phone. A parent can turn it off. |
| Clear data or force-stop the app | App-info and special-access pages are locked in Child mode. | Locking matches screen class names, which vary by manufacturer. |
| Change the clock to reset limits | A clock watcher flags a jump, and the watchdog alerts the parent if automatic date and time is turned off. | It warns; it does not undo the change. |
| Plug into a computer (USB debugging) to bypass blocking | The watchdog alerts the parent when USB debugging is on. | It cannot turn USB debugging off; a parent has to. |
| Turn off uninstall protection | The Settings page is locked in Child mode, and the parent gets a notification and an alert. | A parent (or someone with the phone unlocked) can still switch it off. |
| Reboot or use safe mode | The service restarts after a normal reboot. The watchdog reports a long silence afterwards. | Safe mode switches third-party apps off while it lasts. |
| Open Developer options or add a user | Those Settings pages are locked in Child mode. | Same class-name limitation. |
| Factory-reset the phone | The Reset pages are locked in Child mode. | The hardware-key reset cannot be blocked by an app. Factory Reset Protection (the parent's Google account) is the defence. |
| Switch to a sibling's looser profile | Only a parent can change the active child (PIN). | – |
| Install a new app | Strict mode blocks it until a parent decides; the parent is notified. | It cannot stop an install. |
| Browse to something unsuitable | Out of scope: there is no web filtering. | Use a DNS or browser filter alongside this app. |

## License

Apache License 2.0, see [LICENSE](LICENSE).
