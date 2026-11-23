# Devpost text: updated sections

The existing Devpost draft was written before the final sprint. Replace or merge these sections. Also decide on one project name: the draft says "AppLens", while the app, icon and repository say **Family App Check**.

## What it does (replace)
A child searches for an app by name, with live Google Play results, or shares a Play link. Tapping *Download on Google Play* tells the parent and opens the app's store page. **Only the parent sees the safety report.** The parent unlocks Parent mode with a PIN, reads an age-specific, source-backed report, and approves, denies, or approves with a daily time limit. Nothing is ever approved automatically.

Each report covers six dimensions: privacy, security and incidents, stranger contact, content, spending, and engagement. Parents can open the source URL and exact quote behind a claim. A deterministic scoring engine applies a versioned age rubric and shows confidence and missing evidence. The score is an explainable heuristic, not a probability of harm or a security certification. The bundled catalog covers 26 real apps and 309 researched claims. For other apps, opt-in AI research reads official pages: the app downloads them itself and keeps a finding only if its quote appears word for word in the page. The result is labelled provisional.

**Security awareness for the parent.** The parent is notified when a new app is installed and sees it under *New apps* with Allow, Block and Safety review. **Strict mode** locks any app the child installs until a parent decides ("Ask a parent first"); system apps and Emergency calling are never blocked. A parent can add several children and choose who is using the phone.

**Making it hard to get around.** Android refuses to uninstall the app once device-administrator protection is on; the Settings pages that switch protection off, uninstall, reset or add users are locked in Child mode; and a background watchdog tells the parent when the accessibility service is switched off or the app went quiet. This is best-effort, not tamper-proof, and the README lists each bypass and what the app does about it.

## Challenges (add)
Parental controls that rely on accessibility are easy to get wrong in both directions: block too much and a child cannot call for help; block too little and the control is theatre. We never block system apps or Emergency calling, we show protection as "Active" only when both the app and Android agree, and we state plainly what a determined child can still do.

## Accomplishments (replace the test count)
148 JVM tests pass with no failures. On an emulator we verified: strict mode blocking a newly installed app, Android refusing to uninstall the app under device-admin protection, the watchdog raising a "Protection was off" alert, switching between two children, and live Google Play search with tap-to-pick. The icon, onboarding, and "How this app uses AI" page are in the app.

## What's next (replace)
Verify Gemini Nano on more phones, test with TalkBack and larger text, and review the age rubric with child-safety experts. The biggest missing piece is **approving from the parent's own phone**, which needs a cloud backend (sign-in, paired devices, synced decisions). Device Owner enforcement would make blocking much harder to bypass.

## Built with (add)
device-admin, accessibility-service, workmanager, mermaid
