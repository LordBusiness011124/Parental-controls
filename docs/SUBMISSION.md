# Family App Check: a source-backed safety check before a child gets an app

**One line:** a child asks for an app, and the parent gets an age-specific report that shows exactly what the rating is based on, with the source and exact quote behind every claim, instead of a star count or an AI's opinion.

## The problem
Parental controls usually answer "how long?" and "which apps?", not "is this app a good idea for a 12-year-old?" App-store ratings are self-reported and vague; reviews are anecdotes; and asking an AI chatbot gives a confident answer with no way to check it. Parents end up guessing.

## What it does
- **Child asks, parent decides.** A child searches for an app by name or shares a Play Store link and sees its safety rating and details. The parent approves, denies, or approves with a daily time limit. Nothing is ever approved automatically.
- **A transparent, age-specific score.** A deterministic engine scores six dimensions (privacy, security and incidents, stranger contact, content, spending, engagement) against a versioned age rubric. The report shows how the number was reached, what is unknown, a confidence level, and warnings such as "this app's minimum age is 13; this profile is below it". Missing evidence is shown as unknown, never as safe.
- **Evidence you can check.** 26 real apps, 309 claims. Every claim has a primary source (developer policies, regulators, official advisories) and an **exact quote that was machine-checked against the live page**. A second audit catches claims that say more than their quote.
- **Any app, honestly labeled.** For an app outside the catalog, a parent can switch on AI research. The AI proposes official pages; **the app downloads them itself** and keeps a claim only if its quote appears word-for-word in the page it fetched. The result is a *provisional* rating, labeled as such, capped at low confidence, and with no number unless all six dimensions have evidence.
- **Best-effort enforcement.** An accessibility service (which cannot read screen content) blocks denied apps and enforces daily limits, always leaving Emergency calling reachable, and locks the Settings pages that could switch it off while a child is in control.

## Why the design is trustworthy
1. **AI explains; it never decides.** Scores come from a pure, tested engine. The AI summarizes evidence and, for unknown apps, proposes severity inputs that are validated and capped. It cannot approve, change a policy, or produce the number.
2. **No unverifiable claims.** A claim without a verified source quote does not ship, and re-verifying all sources on 2026-11-17 caught and removed a claim whose page had changed.
3. **Honest limits.** The score is labeled a heuristic. Blocking is labeled best-effort. Provisional ratings say a person has not reviewed them.
4. **Privacy-minimal and free.** Offline by default. AI is opt-in and sends only a package ID, public evidence, an age band, a restricted app-name search and public page text, never a child's name or usage. It runs on free tiers (Firebase Spark) with daily caps and a quota-aware fallback.

## Firebase AI Logic: how the hybrid inference is used
Every model call goes through Firebase AI Logic with App Check (no other model API is called). The app uses **`InferenceMode.PREFER_ON_DEVICE`**: Gemini Nano on a supported phone, the cloud Gemini model otherwise, chosen per feature by how sensitive the input is:
- **On-device first:** the child's typed app-name search and the plain-language explanation of a report. A child's own words stay on the phone when Nano is available, and the child is told so on screen. If the small on-device answer is unusable (not valid JSON, invalid package ID, fails validation) the app retries with the cloud model; nothing unvalidated is ever used.
- **Cloud:** reading official web pages and extracting verbatim-checked quotes (large model, long pages).
- **No AI:** the safety score.
- A "Private on-device AI" card shows model status and starts the download; each explanation is labeled "on-device Gemini Nano" or "cloud".
- App Check: Play Integrity in release builds, the debug provider in debug builds (the token is never committed).

## Built during the submission period
The whole project was built after Nov 11, 2026 (first commit Nov 14; see the git history). Nothing predates the hackathon. Added in the final sprint: the hybrid on-device/cloud inference path, the on-device status UI, and the toolchain upgrade it needs (Kotlin 2.4, AGP 8.13, Room 2.8).

## Screenshots
| | |
|---|---|
| ![Child sees the rating for a reviewed app](screenshots/01-child-rating-reviewed-app.png) | ![Provisional report for an unreviewed app](screenshots/02-provisional-report-unreviewed-app.png) |
| ![Source quotes behind every claim](screenshots/03-evidence-with-source-quote.png) | ![Settings locked in Child mode](screenshots/04-settings-locked-in-child-mode.png) |

## Three-minute demo
1. **Setup (20 s).** Create a PIN and a child profile (age band, no birth date).
2. **Child searches (40 s).** Search "Spotify": the child sees a 70/100 rating, medium confidence, and the minimum-age warning. Open the details and show a source quote.
3. **An app that isn't in the catalog (60 s).** Search "Brawl Stars". The AI finds the package, the child taps *Check this app*, and the app reads the publisher's pages. Show the provisional banner, the verified quotes, and the line "Insufficient evidence — no score" for the dimension it could not verify.
4. **Parent decides (30 s).** Switch to Parent mode with the PIN, review the request, approve with a 30-minute limit. The child sees the decision.
5. **Protection (30 s).** With the service on, open an app past its limit (it is blocked, with Emergency call offered), then open Accessibility settings as the child ("Settings are locked") and as the parent after the PIN (allowed).

## How it is built
Kotlin, Jetpack Compose, Room, DataStore, WorkManager, kotlinx.serialization; Firebase AI Logic (Gemini Nano on-device + cloud Gemini, hybrid) with App Check; OkHttp. Pure `domain/` logic (scoring, enforcement rules, research validation) is unit tested; platform code (accessibility service, inspection, fetching) sits behind interfaces.

```
child / parent UI (Compose)
        │
  domain: ScoreEngine · age rubric · policies · usage accounting · research validators
        │
  data: Room · evidence catalog (JSON, built by a verified pipeline) · Firebase AI Logic
        │
  platform: accessibility guard + overlay · package inspector · page fetcher
```

**Evidence pipeline** (`curation/`): research → `verify_quotes.py` re-fetches each source and checks the quote → `build_catalog.py` refuses unverified items → `check_claims.py` audits figures in claims → tests enforce provenance rules.

## Testing and verification
- 132 unit tests, 0 failures (4 live-AI tests skip without a key); lint clean on all variants; debug and release builds.
- An independent security review with every finding fixed and tested (see [SECURITY.md](../SECURITY.md)).
- Live runs on an Android 15 emulator: the full request-to-decision flow, enforcement, the Settings guard, AI lookup and research through Firebase AI Logic (including a complete provisional rating for an unreviewed app: 7 verified claims, all six dimensions, 64/100, low confidence), and the quota-exhausted fallback.
- Independent re-fetch of all source quotes: 302 of 312 matched at the final check; one stale item (Pinterest) was removed, and 9 Duolingo quotes from JavaScript-only pages are flagged for a human spot-check.

## Honest limitations
- **Prototype scope:** one device, one child, no backend or remote parent app.
- **Not tamper-proof:** a determined child can still bypass it; true enforcement needs Device Owner provisioning.
- **Thin evidence:** each dimension rests on a few sources; severity numbers are curator judgments, and provisional ratings are AI-assisted and unreviewed.
- **On-device Gemini Nano is not yet verified on a physical supported phone** (the emulator has none, so it falls back to cloud; the fallback is tested). The hybrid SDK is experimental.
- **Not yet tested** on a physical phone or with TalkBack; JavaScript-only sites (e.g. Twitch's legal pages) cannot be read, and the app says so and links them.
- **Free-tier AI** has daily limits; the app caps usage and falls back gracefully.

## Run it
- **Offline demo APK** (no keys inside; everything except live AI works): `./gradlew assembleDebug -Pfirebase.projectId= -Pfirebase.appId= -Pfirebase.apiKey= -Pgemini.model=`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- **From source:** see the [README](../README.md) (`./scripts/demo-emulator.sh` boots an emulator and installs the app). To enable live AI, supply your own free Firebase project settings as Gradle properties.

## What's next
Device Owner enforcement, a separate parent device with secure pairing, more apps through the verified pipeline (a scheduled, reviewed refresh), and a validated rubric with child-safety experts.
