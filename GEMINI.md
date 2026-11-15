# Project instructions

Before doing anything, read `docs/HANDOFF.md`. It defines your task (expanding and maintaining the app-safety evidence database in `curation/` and `app/src/main/assets/catalog/`), the non-negotiable rules, the step-by-step workflow, and how to report back in `docs/HANDOFF_LOG.md`.

Hard rules in one place:
- Never invent evidence; use only quotes that `python3 curation/verify_quotes.py` marks VERIFIED.
- No user-agent spoofing, proxies, or headless browsers to get around sites that block automated access.
- Do not change the scoring engine, auth, enforcement, AI guard, or manifest. Do not hand-edit `real_catalog.json`.
- Never print or commit secrets; never touch `~/.gradle/gradle.properties`.
- Work on a branch, open a PR, do not merge. No co-author trailers or AI mentions in commits or PRs. Keep the repo private.
- Do not run `./gradlew connectedDebugAndroidTest` (it wipes the owner's emulator data).
