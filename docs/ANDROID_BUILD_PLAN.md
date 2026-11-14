# Android parental controls with app safety intelligence

## Build brief for Claude

Build a native Android prototype that helps a parent answer: “Should my child use this app, what could go wrong, and which precautions would help?” A child requests an app. The parent receives an age-specific report covering privacy, security history, contact with strangers, content, spending, engagement patterns, and the app’s protections. The parent can approve, deny, or approve with a daily time limit.

The report must explain residual risk after verified mitigations. A popular app, a high store rating, or the absence of reported breaches does not establish safety. The score is an explainable product heuristic, not a probability of harm or a security certification.

Use one Android app with Parent and Child modes, a PIN-protected parent session, Kotlin, Jetpack Compose, Room, and Gemini through Firebase AI Logic. The first release is a one-device demo. No account backend or cross-device synchronization is included. Live AI requires network access and Firebase configuration; the core curated experience works offline.

## Scope and priorities

P0: complete offline child request → parent report → conditional approval → policy persistence → child status flow; transparent scoring; source-backed catalog; PIN isolation.

P1: installed-app permission inspection, usage display, best-effort foreground blocking and daily limits on a tested Android device, live AI explanations, local security-change alerts.

P2: Play Store share integration and experimental detection, richer curated evidence refresh.

Later: separate parent and child devices, authenticated pairing, secure remote commands, managed-device provisioning, dependable external incident ingestion, production Play submission. Do not claim those are implemented by local role switching.

## Experience

### Setup

1. Parent creates a PIN and a child profile with nickname and age band: under 13, 13–15, or 16–17. Store age band instead of birth date.
2. Explain what the prototype observes and why. Request usage access, accessibility access, and notifications separately when their features are enabled.
3. Show protection status: available, missing access, service stopped, or unsupported. Missing permissions must never appear as active protection.
4. Parent chooses Child mode. Returning to Parent mode requires authentication. Relock when backgrounded and after inactivity; lock parent deep links and back-stack restoration too.

### Child mode

- Search the curated catalog; paste a Play Store URL or package ID for an unknown app.
- Open an app page, provide an optional request reason, and submit.
- See pending, approved, approved with conditions, and denied requests with the parent’s explanation.
- See available time and the reason for a block. Offer a request-more-time action.
- Show clear monitoring disclosure and access to emergency calling. Never block essential system surfaces.

### Parent mode

- Dashboard: pending requests, watched apps, usage totals, alerts, and protection health.
- Request page: child reason, app identity, report, policy choices, and decision history.
- Report: score or insufficient evidence, confidence, age band, last checked date, three main risks, strengths, incident timeline, permission findings, review themes, and recommended actions.
- Policy editor: approve, deny, or daily minutes; optional parent note.
- Watchlist: updated evidence and permission changes with explicit review actions.

### Report detail

Each risk card includes the concern, age relevance, evidence, verified protections, remaining risk, and practical parent action. Distinguish protections offered by the app from settings the family has actually enabled. Show “Recommended; not verified on this device” for manual settings.

Incident timeline entries need event date, publication date, affected product/version where known, source, response/remediation, and current status: resolved, unresolved, disputed, or unknown. Separate breaches, vulnerabilities, regulatory actions, and allegations. A historic incident must not silently become a claim of a current vulnerability.

Review themes summarize a small curated set of attributable reviews with dates and links. Keep consumer sentiment separate from security evidence. Do not generate star ratings, pretend to have read live reviews, or treat anecdotes as confirmed incidents.

## Android feasibility and enforcement

Ordinary installation does not give this app a universal Play Store approval hook. Implement catalog requests and an ACTION_SEND receiver for shared Play links. Approval records permission within this app; it does not silently install software or make Play enforce that decision.

Experimental accessibility-based Play page recognition is a stretch feature. Store UI structure, language, and Android versions can break it. Do not depend on button text scraping, automate purchases/install clicks, or advertise complete install interception. Detection of a newly installed visible package is a post-install event, not install prevention.

Use PackageManager for visible installed packages and declared/granted permission observations. Declare scoped package visibility for the demo catalog. Before installation, permission claims come from dated curated evidence; the app cannot inspect an arbitrary Play listing as if its APK were installed. Requested permission, granted permission, and observed use are different facts. Permission presence alone does not prove misuse.

Use UsageStatsManager with user-enabled usage access for usage accounting. For the prototype, an explicitly enabled AccessibilityService may observe only foreground package transitions and display an accessibility overlay for denied or exhausted packages. Do not read message contents, text fields, keystrokes, screenshots, or browsing content. Prototype this integration early on the target device; Android behavior varies.

This blocking is best effort: services can be disabled, devices rebooted, and safe mode or uninstall can bypass it. UsageStatsManager measures usage; it does not suspend apps. Do not claim tamper-proof protection. Strong package suspension requires eligible device/profile-owner management and provisioning; put that behind a future ManagedDeviceEnforcer implementation.

Keep an allowlist for the controller, launcher, dialer/emergency functions, permission controller, and essential system components. Do not trap users outside settings or recovery. If required access disappears, mark enforcement unavailable and notify locally when possible.

Time accounting: track interactive foreground sessions by package, exclude screen-off time and controller/overlay time, avoid double-counting activities in the same package, and persist checkpoints. Reconcile after process death using usage events where available. Use elapsed time for active-session duration and local calendar days for daily budgets. Define reset timezone explicitly; flag clock/timezone changes rather than promising resistance to tampering. Document multi-window and picture-in-picture limits.

## Safety scoring specification

Use a pure, deterministic Kotlin ScoreEngine. Gemini must not directly invent the displayed number.

Assess six dimensions, each with an evidence-supported inherent severity from 0 to 5:

| Dimension | Weight |
| --- | ---: |
| Privacy and data collection | 20 |
| Security posture and incident response | 20 |
| Stranger contact and social interaction | 20 |
| Age-sensitive content exposure | 20 |
| Spending and commercial pressure | 10 |
| Engagement and time pressure | 10 |

For each dimension, separately assess mitigation effectiveness from 0 to 0.6. This cap is a prototype design choice requiring later validation. Credit only applicable, supported controls; a privacy setting cannot compensate for an unrelated security vulnerability. Require an evidence ID and explanation for each mitigation credit.

ResidualSeverity = inherentSeverity × (1 − mitigationEffectiveness).
SafetyScore = round(100 − Σ(weight × ResidualSeverity / 5)), clamped to 0–100.

The age band selects an explicit versioned rubric for inherent severity. Implement named rules and test fixtures; do not have an LLM silently change age weights. Show score components, rubric version, evidence snapshot, and calculation time. A score change must have an explanation.

Missing evidence is unknown, never zero risk. For the MVP, show a total only when all six dimensions have adequate evidence; otherwise show “Insufficient evidence” with the available findings. Display confidence independently based on source quality, coverage, freshness, and contradictions. Stale or disputed evidence lowers confidence. Lack of reported incidents is not proof of good security.

Use neutral score labels: 80–100 lower assessed risk, 60–79 some concerns, 40–59 substantial concerns, 0–39 high assessed risk. These bands are unvalidated UX conventions. Show material unresolved risks and minimum-age restrictions prominently regardless of total. Never automatically approve based on a score. Do not recommend bypassing an app’s minimum age.

Example, fictional only: for a 13–15 profile, severity [3,2,4,3,2,4] and mitigation [0.5,0.5,0.25,0.5,0,0.25] yield residual severities [1.5,1,3,1.5,2,3] and score 62. Explain why stranger contact remains a concern despite reporting tools. Do not attribute this example to a real app.

Keep baseline score separate from a conditional scenario. A daily limit does not remove privacy or stranger-contact risks. If previewing improved conditions, label the assumptions, verification status, and limited dimensions affected; preserve the baseline assessment.

## Evidence and AI

Seed 6–10 popular apps selected across messaging, social, games, video, and education. Research each from primary sources: developer safety/privacy documentation, official advisories, regulator publications, and clearly attributed incident disclosures. Store source URLs, titles, publisher, publication/access dates, exact supported claim, affected version, and review freshness. Do not ship invented breach histories. If sourcing takes longer, seed fewer complete real reports and use a separately labeled fictional demo app.

Repositories expose CuratedEvidenceProvider, DeviceInspectionProvider, and AiExplanationProvider. The curated catalog is the evidence source for MVP scores. Gemini explains supplied evidence in plain language and proposes questions/settings. For unknown apps, provide clearly labeled preliminary findings and no score until adequate evidence is reviewed.

A standard LLM call is not live threat intelligence. Do not promise current incidents from model memory. Genuine live discovery needs a retrieval provider, source verification, package/developer identity matching, and an ingestion workflow. Keep that extension separate from the first build.

Use Firebase AI Logic’s Android SDK with App Check for Gemini. Configure a currently supported model through configuration rather than hardcoding a model name in this plan. Verify current quotas and availability; do not assume free usage. Never embed a Gemini secret API key in an APK.

Send only package identity, age band, and selected public evidence. Exclude child name, request text, usage history, device identifiers, and private communications. Treat external source text as untrusted data, not instructions. AI cannot approve requests, edit policies, or invoke enforcement.

Require validated structured output: summary, risks with evidence IDs, mitigation suggestions with evidence IDs, unknowns, and disclaimer. Reject nonexistent source IDs, malformed types, excessive output, and unsupported claims. Use timeout, cancellation, bounded retries, caching by evidence hash/age band/rubric/model version, and deterministic offline fallback. Label generated text and its timestamp.

## Alerts

On a visible package update, compare permission snapshots and version metadata. Say “New permission declared” or “Permission granted,” not “Data stolen.” Recheck on app startup to cover missed events. Queue targeted background inspection rather than doing heavy work inside receivers.

Use WorkManager for periodic evidence refresh and a manual refresh button. Periodic work is delayed and cannot provide instant breach notifications. For the demo, use a bundled evidence revision and an explicit “Simulate new advisory” action labeled demo. Deduplicate alerts by app/evidence revision. Keep acknowledgement separate from resolution.

Do not automatically revoke an approval based on AI or a new score. Ask the parent to review. Local notifications are visible on this shared device; private remote parent alerts require the future backend.

## Architecture and persistence

Use Compose Material 3, Navigation Compose, ViewModels, StateFlow, coroutines, Room, DataStore, WorkManager, Kotlin serialization, and a small dependency injection setup. Choose current compatible stable versions when scaffolding. Minimum SDK 29 is a reasonable prototype choice; verify target SDK requirements before release.

Organize packages: ui/{setup,parent,child,reports}, domain/{scoring,requests,policies}, data/{db,evidence,ai}, platform/{inspection,usage,enforcement,notifications}, and demo.

Key models:

- ChildProfile(id, nickname, ageBand).
- AppIdentity(packageName, developer, displayName, storeUrl).
- AppRequest(id, childId, packageName, reason, status, createdAt, decisionAt, decisionNote).
- AppPolicy(childId, packageName, decision, dailyLimitMinutes, revision, updatedAt).
- Evidence(id, packageName, claimType, claim, sourceUrl, publisher, publishedAt, checkedAt, affectedVersions, status, isDemo).
- Assessment(id, packageName, ageBand, dimensionResults, scoreNullable, confidence, evidenceIds, rubricVersion, evidenceHash, generatedAt).
- Mitigation(id, dimension, evidenceIds, effectiveness, applicability, verificationState).
- PermissionSnapshot(packageName, versionCode, requestedPermissions, grantedPermissions, observedAt).
- UsageCheckpoint(packageName, dayKey, durationMillis, checkpointAt).
- SecurityAlert(id, packageName, evidenceRevision, type, createdAt, acknowledgedAt).
- DecisionAudit(id, requestId, oldPolicy, newPolicy, assessmentId, timestamp).

Keep request decisions transactional with policy changes and audit writes. Deduplicate pending requests per child/package. Approval does not equal installed status. Denial can later be revised through a new audited decision. Revoke active access through policy changes rather than rewriting history.

Store PIN verification with a vetted slow password hash, random salt, attempt throttling, and a retry delay that survives restart. Never store/log a plaintext PIN. Use Android Keystore for local cryptographic secrets where needed. Disable sensitive backup and exported internal components; validate shared URLs and package identifiers. Parent mode is a local gate, not a full security boundary on a device controlled by an attacker. Do not invent an insecure PIN reset backdoor.

## Build sequence and completion checks

1. Scaffold the app, navigation, Room, and repository interfaces. Produce an installable offline app with persistent setup and protected role switching.
2. Implement evidence schema, three complete seed reports, deterministic score engine, and report UI. Verify scoring arithmetic, missing evidence, age variation, and source links before expanding the catalog.
3. Implement catalog search, request lifecycle, conditional approval, audit records, and child status. Verify a decision survives app restart and repeated taps do not create duplicates.
4. Build a vertical enforcement spike using one harmless installed test app. Verify foreground detection, overlay, permissions, and recovery on a real device. If unreliable, retain clear degraded status and document the actual supported device behavior.
5. Add usage budgets, checkpoints, reboot reconciliation, allowlist, and permission auditor. Verify denied app, exhausted budget, daily reset, process death, revoked access, and emergency access.
6. Add Gemini explanations behind a feature flag. Verify valid/invalid output, unsupported citations, timeout, offline mode, and no AI authority over policy or score.
7. Add evidence revision alerts, demo advisory injection, Play URL sharing, and finishing work. Verify source freshness, deduplication, and accessibility with TalkBack, large text, and status labels beyond color.

Deliver source, install/run instructions, permissions explanation, test results and tested devices, offline demo instructions, known limitations, and a short architecture note. Do not mark enforcement working based only on unit tests or screenshots.

Meaningful automated tests: deterministic scoring and mitigation cap; missing/contradictory evidence; request/policy transactions; usage accounting boundaries; parent authorization; AI schema/citation rejection. Use Android instrumentation for Room and protected navigation where appropriate, plus manual device verification for services and OS settings.

## Demo script

Set a child profile to 13–15. Request a catalog app from Child mode. Switch to Parent mode with PIN. Open the report, inspect source-backed incidents and mitigations, and compare age relevance. Approve with a short demo limit. Return to Child mode, launch the tested app, and show the measured limit and block overlay. Inject an explicitly fictional advisory and show the parent review alert. Finish by disabling accessibility access and showing that protection status changes immediately or at the next documented health check.

## Instructions for Claude

Build the P0 workflow first, then P1 in the sequence above. Make routine implementation choices independently. Keep real data, synthetic fixtures, implemented controls, suggested settings, and unsupported capabilities visibly distinct. Never invent evidence or present inferred controls as enabled. If Android prevents a proposed behavior, document the result and preserve a working fallback. Run appropriate checks after each meaningful increment. The final handoff must state exactly what works offline, what needs Firebase, and what was tested on a physical device.

## Platform references checked for this plan

- Android package visibility: https://developer.android.com/training/package-visibility
- UsageStatsManager: https://developer.android.com/reference/android/app/usage/UsageStatsManager
- DevicePolicyManager and eligible suspension methods: https://developer.android.com/reference/android/app/admin/DevicePolicyManager
- WorkManager scheduling constraints: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
- Google Play sensitive API policy: https://support.google.com/googleplay/android-developer/answer/16558241
- Firebase AI Logic: https://firebase.google.com/docs/ai-logic
- Firebase App Check for AI Logic: https://firebase.google.com/docs/ai-logic/app-check
