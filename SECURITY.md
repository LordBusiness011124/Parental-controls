# Security and safety notes

This is a prototype for a one-device family setup. This page says what is protected, what is not, and what was checked.

## What it protects
- **Parent access.** The parent PIN is hashed with PBKDF2-HMAC-SHA256 (210,000 iterations, random 16-byte salt) and compared in constant time. Attempts are throttled (4 free, then 30 s doubling to 1 h). The lockout runs on monotonic time plus the boot counter, so changing the date or time does not shorten it. Verification is serialized so parallel guesses cannot slip past the counter. There is no PIN reset path: setup never replaces an existing PIN, and forgetting it means clearing app data.
- **Parent screens.** Parent mode lives only in memory, so a restart, backgrounding, or 2 minutes of inactivity returns to Child mode. There are no deep links and no way to reach parent screens from the child's navigation. In release builds parent screens also set `FLAG_SECURE` (no screenshots or recents thumbnails).
- **What leaves the device.** Nothing is sent anywhere unless a parent turns AI on. Then only: an app's package ID, public evidence, age band, an app name a child typed into search (restricted to letters, numbers and basic punctuation, up to 40 characters), and text from public web pages. Never the child's nickname, request reasons, usage history, or device identifiers. Checks a child starts use a separate small daily budget and cannot overwrite a parent's saved result.
- **AI cannot act.** Model output is text that is validated, then shown. It cannot approve a request, change a policy, enforce anything, or produce a number: scores come only from the deterministic `ScoreEngine`. Provisional ratings (AI-proposed severity inputs) are validated, capped, labeled, and forced to low confidence.
- **Fetching untrusted pages.** URLs named by the AI are untrusted. Only `https` on port 443 to public hosts is allowed; the DNS step itself rejects private, loopback, link-local, CGNAT, documentation, reserved, NAT64/6to4 and mixed answers, so the checked addresses are the ones connected to. Redirects are re-validated each hop; there is a whole-call deadline and a size cap; HTML is parsed in linear time. The fetcher identifies itself honestly and never tries to get around a site that blocks automated access.
- **Evidence integrity.** Every catalog claim carries an exact quote that was machine-checked against the live source page, and a second audit flags numbers in claims that do not appear on the cited page.
- **App surface.** One launcher activity and one share receiver are exported; the accessibility service is protected by the system's bind permission and declares `canRetrieveWindowContent=false` (it sees which app is in front, never screen content). Backup is off and data-extraction rules exclude all data. No `QUERY_ALL_PACKAGES`. No secrets in the repository or its history.

## What it does NOT protect (read this)
- **Not tamper-proof.** A determined child can still disable the accessibility service, reboot into safe mode, uninstall the app, or clear its data. A best-effort barrier locks the Settings pages that can do this (accessibility, app info, date/time, device admin) in Child mode, and they open for 5 minutes after a parent enters the PIN. This matches by window class name, which varies by manufacturer, so it raises the bar but is not a guarantee. A durable fix needs Device Owner provisioning (future work).
- **Parent mode is a local PIN gate**, not a boundary against someone who fully controls the device. The database is app-private but not encrypted.
- **Provisional ratings and curator scores are judgments**, not measurements or certifications.
- **Hostile pages can still say misleading things.** A page can contain a true-looking quote; unreviewed sources are labeled as such and weighted low, and a person should read the cited pages.
- **Release signing and Play Integrity** have not been exercised: no release keystore or Play listing exists yet.

## What was checked
- 127 unit tests (PIN tamper/reboot/concurrency, address ranges, hostile HTML, AI-output validation, provenance rules); lint clean on all variants; both debug and release variants build.
- An independent code review covering the manifest, PIN/relock, SSRF and prompt-injection exposure, data flows, accessibility service, storage, dependencies and CI. It found no critical issues and no secrets. Its findings (clock-based lockout bypass, unserialized PIN checks, DNS-rebinding gap, incomplete private ranges, no fetch deadline, quadratic HTML regexes, child-typed text reaching the AI, an unauthenticated extra on the exported activity, PIN overwrite on setup, curation script hardening) are fixed and tested.
- Live on an Android 15 emulator: PIN gate, role switching, request → decision → child status, blocking and daily limits, the Settings guard (locked in Child mode, open after PIN), and live AI calls through Firebase AI Logic with App Check.
- **Not done:** testing on a physical device, TalkBack, and a penetration test.

## Reporting
This is a private prototype. If you find an issue, open an issue or contact the repository owner directly.
