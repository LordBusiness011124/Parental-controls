# Handoff: expand and maintain the app-safety evidence database

You are taking over one specific job on an existing, working Android project: **add more real apps to the evidence database and keep the existing ones correct and current.** A reviewer will audit your work afterwards. Accuracy matters far more than quantity. Ten fully verified apps beat thirty padded ones.

## 1. What this project is (60 seconds)

Family App Check is a one-device Android prototype (Kotlin, Compose, Room). A child asks for an app; the parent sees an age-specific safety report built from **dated, sourced, machine-verified evidence**, and decides. Read `README.md` and `docs/ANDROID_BUILD_PLAN.md` once.

- The safety score comes only from `ScoreEngine` (pure Kotlin) using evidence plus curator judgments. **No AI ever produces a score.**
- The database is `app/src/main/assets/catalog/real_catalog.json`, **generated** by `curation/build_catalog.py` from `curation/research/*.verified.json`. Never hand-edit the JSON.
- `docs/HANDOFF_LOG.md` is where you report back (create it; see section 8).

## 2. Non-negotiable rules

1. **Never invent evidence.** Every claim needs a source you actually fetched, an **exact quote** copied from that page, and a URL. If you cannot verify it, leave it out.
2. **A claim must say no more than its quote.** Do not add figures, ages, amounts, group sizes or scope that the quote does not contain. After building, run `python3 curation/check_claims.py`; it flags numbers in claims that are missing from the cited page and must exit clean.
3. **Only use claims whose quote passed `curation/verify_quotes.py` (`VERIFIED`).** `QUOTE_NOT_FOUND` / `UNREACHABLE` items are not used. No exceptions, no "it's probably right".
4. **Honest fetching only.** Do not spoof a browser user agent, rotate agents, use proxies, or drive a headless browser to get past a site that refuses automated access (Meta/WhatsApp/Instagram help centers, many `help.*` sites). A refusing site gives no evidence. Record it in the log and move on; a human can verify manually later.
5. **Primary sources only:** developer help/safety/privacy/terms pages, official advisories, regulator publications (FTC, EU DPAs, Irish DPC, ICO, state AGs' official releases, CISA/NIST), court/government releases. News is tier `NEWS_REPORT` and only for incidents with no primary source. **Never** use forums, blogs, review sites, social posts, or AI summaries as evidence.
6. **Incident status:** use `UNKNOWN` unless the source itself states the outcome. `RESOLVED` requires a source statement of remediation, copied into `response`. Never infer "fixed". Separate `ALLEGATION` (complaint filed) from findings/settlements. A historic incident must not read as a current vulnerability.
7. **Dates:** `publishedAt` is the page's stated date or `"undated"`. Never guess. `eventDate` only for incidents and only if stated. Month-only dates are handled by the build script.
8. **No score without all six dimensions.** An app is scored only if privacy, security, stranger contact, content, spending and engagement each have verified evidence. Otherwise leave that dimension out; the app will correctly show "Insufficient evidence". Do not pad weak evidence to reach six.
9. **Severity, traits and mitigations are curator judgments**, made conservatively and only from verified claims (guide in section 5). Missing evidence is unknown, never "safe".
10. **Do not modify the scoring engine, rubric, validators, AI guard, auth, enforcement or manifest.** If you think code needs to change, write it up in the log instead. Allowed code/test edits: only the catalog test expectations described in section 6.
11. **Secrets:** never print, log, copy or commit API keys or tokens. Never edit `~/.gradle/gradle.properties`. This job needs no keys.
12. **Git:** work on a branch (`catalog-expansion`), small commits per app, open a PR to `main` with `gh pr create`, **do not merge**. Commits use the already-configured author. **No `Co-Authored-By` trailers and no mention of any AI tool or assistant in commit messages, PR text, or files.** Do not change repo visibility (it must stay private) or collaborators.
13. **Do not run `./gradlew connectedDebugAndroidTest`**: it uninstalls the app and wipes the owner's emulator data. Catalog work never needs a device.

## 3. Environment

```bash
cd /Users/noah/IdeaProjects/HACKATHON/Parental-controls
export JAVA_HOME=/opt/homebrew/opt/openjdk@17 PATH=/opt/homebrew/opt/openjdk@17/bin:$PATH
./gradlew testDebugUnitTest lintDebug      # must be green before every commit
python3 curation/build_catalog.py          # regenerates real_catalog.json
```

The Android SDK is at `/opt/homebrew/share/android-commandlinetools` (already configured via `local.properties`). Live-Gemini tests skip when no key is set; that is expected.

## 4. Workflow for one app (repeat per app)

1. **Pick the app and confirm the package ID** (the Play URL `...details?id=<package>`). Use the exact package; it is the database key.
2. **Research** (see section 7 for what to look for). Collect roughly 8-16 candidate claims across the six dimensions plus minimum age. For each, fetch the page and copy the quote.
3. **Write `curation/research/<app>.json`**:

```json
{
  "app": "ExampleApp",
  "package": "com.example.app",
  "uncoveredDimensions": ["ENGAGEMENT"],
  "notes": "anything the reviewer should know (blocked sites, JS-only pages, conflicts between sources)",
  "evidence": [
    {
      "dimension": "STRANGER_CONTACT",
      "claimType": "SAFETY_FEATURE",
      "claim": "ONE sentence stating only what the quote supports.",
      "quote": "Exact contiguous text, 10-45 words, copied character-for-character from the fetched page.",
      "sourceUrl": "https://example.com/safety/teens",
      "sourceTitle": "page <title>",
      "publisher": "Example Inc.",
      "sourceTier": "DEVELOPER_DOC",
      "publishedAt": "2025-03-04",
      "eventDate": null,
      "affectedVersions": null,
      "response": null,
      "status": "NOT_APPLICABLE",
      "checkedAt": "<today YYYY-MM-DD>"
    }
  ]
}
```

   Allowed values. `dimension`: PRIVACY, SECURITY, STRANGER_CONTACT, CONTENT, SPENDING, ENGAGEMENT, MINIMUM_AGE. `claimType`: BREACH, VULNERABILITY, REGULATORY_ACTION, ALLEGATION, PRIVACY_PRACTICE, SAFETY_FEATURE, CONTENT_POLICY, MONETIZATION, ENGAGEMENT_DESIGN, MINIMUM_AGE. `sourceTier`: REGULATOR, OFFICIAL_ADVISORY, DEVELOPER_DOC, ATTRIBUTED_DISCLOSURE, NEWS_REPORT. `status`: NOT_APPLICABLE for non-incidents; RESOLVED / UNRESOLVED / DISPUTED / UNKNOWN for incidents.

4. **Verify:** `python3 curation/verify_quotes.py curation/research/<app>.json`. Read every non-`VERIFIED` line. Fix quote typos once if the page is reachable; otherwise drop the item. Never edit the `.verified.json` by hand.
5. **Author the app in `curation/build_catalog.py`**: add a function like the existing `tiktok`/`roblox`/`discord` ones (copy one as a template) and an `apps.append(build(...))` call. `picks` lists evidence indexes (positions in the research file's `evidence` array, base file first, then any `<app>_*.verified.json` supplements). Use only `VERIFIED` indexes; the script asserts this. Each `dim(...)` needs concern, remaining risk, parent action, evidence IDs, optional mitigations/traits. Write the `concern`/`remainingRisk` text so every sentence is traceable to a picked claim.
6. **Build and test:** `python3 curation/build_catalog.py && ./gradlew testDebugUnitTest lintDebug`. `RealCatalogTest` enforces provenance (quotes present, https, ids resolve, incomplete apps unscored, confidence caps). If an app gains all six dimensions, update the expected scored set in `onlyFullyEvidencedAppsAreScored` and note why in the log.
7. **Commit** (one app per commit) with a plain message such as `Add <App> evidence (N verified claims)`. Push the branch.

## 5. Curator judgment guide (keep it conservative and consistent)

Severity (`baseSeverity`, 0-5) is the *inherent* concern before the app's protections, supported by the evidence you picked:

| Value | Meaning | Calibration in this repo |
| --- | --- | --- |
| 0-1 | No/minimal concern evidenced | rarely used |
| 2 | Limited exposure | TikTok spending (coins 18+ only), Discord spending |
| 3 | Typical moderate concern | most privacy/content/engagement entries |
| 3.5-4 | Open contact with strangers, randomized paid items, large documented data exposure | Roblox stranger contact (4.0), TikTok privacy (3.5) |
| 4.5-5 | Severe documented harm that remains unresolved | none so far; use only with strong primary evidence |

- **Traits** (`OPEN_STRANGER_MESSAGING`, `PUBLIC_PROFILE_DEFAULT`, `LOCATION_SHARING`, `UNMODERATED_USER_CONTENT`, `PERSONALIZED_ADS_TO_MINORS`, `RANDOMIZED_PAID_REWARDS`, `AUTOPLAY_INFINITE_FEED`): set only when a verified claim directly supports it; they trigger named age rules in the rubric.
- **Mitigations:** `effectiveness` 0.05-0.35 each (total per dimension is capped at 0.6 by the engine). Use `APP_DEFAULT_ON` only when the source says the protection is on by default for the relevant ages; anything a parent must enable is `RECOMMENDED_NOT_VERIFIED` (counted only in the "what if" scenario). If a control applies to specific ages, set `ageBands` (`UNDER_13`, `AGE_13_15`, `AGE_16_17`) so it is not credited elsewhere. Every mitigation needs evidence IDs and an explanation. A privacy setting cannot offset a security incident.
- **`minimumAge`:** only if a source states it; otherwise `None`. Never recommend bypassing a minimum age.
- **Wording:** neutral, factual, no marketing or alarm. "Does not prove" language for absence of incidents. Distinguish what the app offers from what the family has actually enabled.

## 6. Backlog

**A. Add these apps** (confirm each package ID before starting; skip any whose primary sources cannot be fetched and verified):

| App | Package (confirm) | Notes |
| --- | --- | --- |
| YouTube | com.google.android.youtube | Google/YouTube help is largely fetchable |
| YouTube Kids | com.google.android.apps.youtube.kids | |
| Snapchat | com.snapchat.android | FTC/regulator items, Family Center |
| Spotify | com.spotify.music | static policy pages (already fetched once in the app) |
| Netflix | com.netflix.mediaclient | |
| Minecraft | com.mojang.minecraftpe | Mojang/Xbox safety pages |
| Telegram | org.telegram.messenger | |
| Reddit | com.reddit.frontpage | |
| Pinterest | com.pinterest | |
| Twitch | tv.twitch.android.app | |
| X (Twitter) | com.twitter.android | |
| Clash Royale | com.supercell.clashroyale | Supercell parent guides, loot-style spending |
| Candy Crush Saga | com.king.candycrushsaga | |
| Khan Academy | org.khanacademy.android | education |
| Google Classroom | com.google.android.apps.classroom | education |
| Signal | org.thoughtcrime.securesms | messaging |

Target a first batch of **8-12 apps**, quality first. Prefer a spread of categories.

**B. Repair existing apps** (also valuable):
- Re-verify every existing `curation/research/*.verified.json` source (links rot): rerun `verify_quotes.py` on the base `.json`... if only `.verified.json` exists, copy it to a temp path and run the script on the copy. Drop items that no longer verify and rebuild.
- WhatsApp: 15 of 16 items were unverifiable (Meta blocks automated fetching). Do **not** work around it. Look only for fetchable primary sources (regulators, official advisories); otherwise leave as is and list in the log for a human to verify by hand.
- TikTok: the FTC/DOJ children's-privacy complaint item returned HTTP 404 (wrong URL); find the correct official URL and verify it. Treat as `ALLEGATION` unless the page states an outcome.
- Roblox: minimum age and the privacy policy were not covered (help center blocked); find fetchable official alternatives.
- Instagram: minimum age unverified; Discord/Duolingo engagement evidence is thin.
- Duolingo: its pages are JavaScript-rendered. Those verifications were done earlier with a browser render before this rule existed. Flag them in the log for a human spot-check; do not re-verify that way.

When the apps change materially, `checkedAt` should be the date you re-verified.

## 7. What to look for, per dimension

- **PRIVACY:** what data is collected; handling of minors' data (COPPA/age-appropriate design); regulator actions about children's data; teen privacy defaults.
- **SECURITY:** official advisories/CVEs for the Android app, breach disclosures, regulator security findings, account-security features (2FA). Keep separate from privacy fines.
- **STRANGER_CONTACT:** who can message/follow/tag/comment; teen defaults; parental/family controls; blocking and reporting.
- **CONTENT:** content policy, age-restricted content, sensitive-content controls, moderation approach.
- **SPENDING:** in-app purchases, subscriptions, virtual currency, randomized paid items, rules for minors.
- **ENGAGEMENT:** streaks, notification defaults/quiet hours, time-limit tools, autoplay/endless feeds.
- **MINIMUM_AGE:** the developer's stated minimum age (and regional differences if stated).

## 8. Handback protocol

Create/update `docs/HANDOFF_LOG.md` as you go. One section per app:

```
### <App> (<package>) - added | repaired
- Verified claims: N   Dropped: M (why: not found / blocked / unreachable)
- Dimensions assessed: ...   Dimensions left out: ... (reason)
- Scored? yes/no (why)
- Judgment calls (severity, traits, mitigations) and the claim IDs they rest on
- Conflicts between sources, anything surprising, anything a human must check by hand
```

Also keep a running list of **blocked sites** and **things you chose not to do**. When finished (or if you stop early), open the PR, make sure CI/tests are green, and tell the owner: "Ready for review." Do not merge.

**What the reviewer will check:**
- every item in each `.verified.json` used by the build is `VERIFIED`, and a random sample of quotes is re-fetched and re-checked;
- no spoofed user agents or browser automation were used; no secrets in the diff; `git log` has no AI/co-author trailers;
- incident statuses and dates are exactly what the sources state; no padded dimensions; scored apps really have six verified dimensions;
- severity/mitigation numbers are consistent with section 5 and traceable to claims; age-limited controls use `ageBands`;
- `./gradlew testDebugUnitTest lintDebug` is green and `real_catalog.json` matches a fresh `build_catalog.py` run;
- repo is still private with unchanged collaborators.

## 9. Pitfalls we already hit

- Summarizing fetchers paraphrase: **always copy the quote from the raw page text** and let the verifier prove it. Watch curly vs straight apostrophes (the verifier normalizes them) and long dashes.
- `help.*` and Meta/WhatsApp pages often return 400/403/empty to automated clients; JS-only pages return empty text. Both mean "unverifiable", not "try harder".
- A news article that quotes a company statement is not the company's statement; use `NEWS_REPORT` tier and keep status `UNKNOWN` unless it states an outcome.
- Per-region terms differ (ROW vs EEA vs US); say which version you read.
- Many sources are undated; use `"undated"`, never a guessed date.
- Do not copy mitigation credit from one app to another; each needs its own source.
