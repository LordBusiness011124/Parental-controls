# Handoff Log: App-Safety Evidence Database Expansion

Date: `2026-11-15`
Branch: `catalog-expansion`

## Overview

- **Existing apps repaired and re-verified (6):** TikTok, Roblox, Instagram, Discord, Duolingo, WhatsApp
- **New apps researched, machine-verified, and added (20):** YouTube, YouTube Kids, Snapchat, Spotify, Netflix, Clash Royale, Minecraft, Pinterest, Telegram, Candy Crush Saga, Google Classroom, Signal, Reddit, X, Pokémon GO, Among Us, Kahoot!, Subway Surfers, BeReal, Zoom
- **Total apps in `real_catalog.json`:** 26 (18 scored with all 6 dimensions evidenced; 8 unscored with incomplete dimension coverage: WhatsApp, Telegram, Candy Crush Saga, Google Classroom, Among Us, Kahoot!, Subway Surfers, Zoom)
- **Total verified claims in `real_catalog.json`:** 310 (`100% VERIFIED` by `curation/verify_quotes.py` using the default `FamilyAppCheck-evidence-verifier/0.1 (read-only quote check)` user agent, with the sole noted exception of Duolingo's pre-existing base research file preserved per Section 6B)

---

## Repaired Apps

### TikTok (`com.zhiliaoapp.musically`) - repaired
- **Verified claims:** 12 (`tiktok-0` through `tiktok-11`)   **Dropped:** 1 (original FTC children's-privacy complaint URL `https://www.ftc.gov/news-events/news/press-releases/2024/06/ftc-refers-complaint-against-tiktok-doj-potential-violations-childrens-privacy-law` returned HTTP 404; replaced with the official U.S. Department of Justice press release `https://www.justice.gov/opa/pr/justice-department-secures-landmark-agreement-tiktok-and-bytedance-resolve-childrens-privacy` announcing the August 2026 $400M COPPA settlement)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `tiktok-4`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified primary evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.5`, claims `tiktok-0`, `tiktok-1`, `tiktok-2`): Calibrated at 3.5 due to the Irish DPC EUR 345M fine concerning child users' data (`tiktok-1`) and the U.S. DOJ $400M COPPA settlement (`tiktok-2`, `status = RESOLVED` with stated settlement terms and no determination of liability). No default-on mitigation credited because both actions reflect past practices/litigation.
  - `SECURITY` (`baseSeverity = 2.0`, claim `tiktok-3`): Single disclosed and patched Android vulnerability (CVE-2022-28799, Microsoft advisory).
  - `STRANGER_CONTACT` (`baseSeverity = 3.5`, claims `tiktok-5`, `tiktok-6`): Mitigations `tiktok-m1` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `tiktok-5` stating under-16 accounts do not have direct messaging) and `tiktok-m2` (`0.10`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `tiktok-6` stating under-16s cannot change comment permissions).
  - `CONTENT` (`baseSeverity = 3.0`, claim `tiktok-11`): Mitigation `tiktok-m3` (`0.15`, `APP_DEFAULT_ON`, based on `tiktok-11` restricting LIVE sessions with unsuitable content to 18+).
  - `SPENDING` (`baseSeverity = 2.0`, claims `tiktok-9`, `tiktok-10`): Mitigation `tiktok-m4` (`0.40`, `APP_DEFAULT_ON`, based on `tiktok-9` restricting Coin purchases to 18+ and `tiktok-10` stating teens cannot send/receive virtual gifts or buy/sell on TikTok Shop).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claims `tiktok-7`, `tiktok-8`): Mitigations `tiktok-m5` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `tiktok-8` disabling push notifications overnight from 9pm for 13–15 and 10pm for 16–17) and `tiktok-m6` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `tiktok-7` setting default 60-minute daily screen time for ages 13–17).
- **Conflicts, surprises, or human checks:**
  - The Virtual Items Policy (`tiktok-9`) is the Rest of World (ROW) version; a human reviewer may compare US and EEA regional wording if needed.

### Roblox (`com.roblox.client`) - repaired
- **Verified claims:** 18 (`roblox-0` through `roblox-17`)   **Dropped:** 4 (3 `en.help.roblox.com` URLs returned HTTP 403; 1 Nebraska AG PDF link `ago.nebraska.gov/.../Roblox_Complaint.pdf` could not be parsed as HTML text and was replaced with the official Nebraska AG HTML press release `https://ago.nebraska.gov/news/attorney-general-hilgers-sues-roblox-failing-protect-nebraska-children` plus the Alabama AG $12.2M settlement announcement `https://www.alabamaag.gov/attorney-general-marshall-secures-12-2-million-settlement-and-child-safety-reforms-from-roblox/` and `corp.roblox.com` safety/newsroom pages)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT`   **Dimensions left out:** None (`minimumAge = None` because `en.help.roblox.com` blocks automated clients and fetchable `corp.roblox.com` pages describe under-9 and under-13 defaults rather than a hard minimum age)
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `roblox-0`, `roblox-1`, `roblox-15`, `roblox-16`): Mitigations `roblox-m1` (`0.15`, `APP_DEFAULT_ON`, based on `roblox-0` stating facial age estimation images/video are deleted immediately after processing) and `roblox-m9` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `roblox-15` nonpersonalized/COPPA-compliant ads under 18/13 and `roblox-16` under-13 chat PII filters).
  - `SECURITY` (`baseSeverity = 2.5`, claims `roblox-13`, `roblox-14`): Covers the FNTech third-party conference vendor breach (`roblox-13`, `NEWS_REPORT`, `UNKNOWN`) and the Nebraska AG complaint (`roblox-14`, `ALLEGATION`, `UNRESOLVED`).
  - `STRANGER_CONTACT` (`baseSeverity = 4.0`, claims `roblox-2`, `roblox-3`, `roblox-4`, `roblox-5`, `roblox-17`): High inherent severity due to open multiplayer social platform and state AG child-safety enforcement (`roblox-5`, `roblox-17`). Mitigations `roblox-m2` (`0.25`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `roblox-2`, `roblox-4` disabling chat under 9 and requiring age checks), `roblox-m3` (`0.10`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `roblox-3`, `roblox-17` blocking adult-to-under-16 chat unless trusted friends), and `roblox-m4` (`0.10`, `RECOMMENDED_NOT_VERIFIED`, `UNDER_13` & `AGE_13_15`, based on `roblox-4` parental chat controls until age 16).
  - `CONTENT` (`baseSeverity = 3.5`, claims `roblox-6`, `roblox-7`): Mitigations `roblox-m5` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, based on `roblox-6` limiting under-9s by default to Minimal or Mild content) and `roblox-m6` (`0.15`, `APP_DEFAULT_ON`, based on `roblox-7` Community Standards moderation).
  - `SPENDING` (`baseSeverity = 3.5`, claims `roblox-8`, `roblox-9`): Mitigation `roblox-m7` (`0.30`, `RECOMMENDED_NOT_VERIFIED`, based on `roblox-9` monthly spending limits and notifications).
  - `ENGAGEMENT` (`baseSeverity = 3.0`, claims `roblox-10`, `roblox-11`): Mitigation `roblox-m8` (`0.30`, `RECOMMENDED_NOT_VERIFIED`, `UNDER_13`, based on `roblox-10` parent-set daily screen-time limits for under-13s).
- **Conflicts, surprises, or human checks:**
  - `en.help.roblox.com` returns HTTP 403 to automated requests; a human reviewer can inspect the full Privacy Policy on `en.help.roblox.com` if deeper legal text is desired beyond the verified `corp.roblox.com/safety-civility-at-roblox` statements (`roblox-15`, `roblox-16`).

### Instagram (`com.instagram.android`) - repaired
- **Verified claims:** 18 (15 in `instagram.verified.json` + 3 in `instagram_security.verified.json`, `instagram-0` through `instagram-17`)   **Dropped:** 4 (`help.instagram.com`, `privacycenter.instagram.com`, `transparency.meta.com`, and `familycenter.instagram.com` return empty JavaScript shells; replaced with fetchable `about.instagram.com` official blog posts and FAQ pages)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `instagram-0` on `about.instagram.com/blog/announcements/instagram-teen-accounts`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `SECURITY` (`baseSeverity = 3.5`, claims `instagram-15`, `instagram-16`, `instagram-17`): Covers Meta's June 2026 filing with the Maine AG regarding a bug in its High Touch Support account-recovery tool affecting up to 20,225 Instagram accounts (`instagram-15`, `instagram-16`, `NEWS_REPORT`, `UNKNOWN`) plus Instagram's Security Check-Up tool (`instagram-17`). Mitigation `instagram-m9` (`0.10`, `RECOMMENDED_NOT_VERIFIED`, `instagram-17`).
  - `PRIVACY` (`baseSeverity = 3.5`, claims `instagram-2`, `instagram-3`, `instagram-10`): Covers the Irish DPC EUR 405M fine (`instagram-2`, `instagram-3`) and age-verification checks when changing age from under 18 to 18+ (`instagram-10`). Mitigation `instagram-m1` (`0.30`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-4` private-by-default Teen Accounts).
  - `STRANGER_CONTACT` (`baseSeverity = 3.5`, claims `instagram-4`, `instagram-5`, `instagram-6`, `instagram-7`, `instagram-8`): Mitigations `instagram-m2` (`0.30`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-5`, `instagram-8` restricting teen messaging to followers/connections), `instagram-m3` (`0.10`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-6` restricting tags/mentions), and `instagram-m4` (`0.10`, `APP_DEFAULT_ON`, `AGE_13_15`, based on `instagram-7` requiring parental permission for under-16s to loosen protections).
  - `CONTENT` (`baseSeverity = 3.0`, claims `instagram-9`, `instagram-11`): Mitigation `instagram-m5` (`0.30`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-9`, `instagram-11` placing teens in the most restrictive sensitive-content setting).
  - `SPENDING` (`baseSeverity = 2.5`, claim `instagram-12`): Mitigation `instagram-m6` (`0.20`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-12` restricting teen ad targeting to age and location).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claims `instagram-13`, `instagram-14`): Mitigations `instagram-m7` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-13` muting notifications 10 PM–7 AM in sleep mode) and `instagram-m8` (`0.10`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `instagram-14` 60-minute daily reminder).
- **Conflicts, surprises, or human checks:**
  - `help.instagram.com` and `privacycenter.instagram.com` are JS-only shells, whereas `about.instagram.com` serves server-rendered HTML that verifies cleanly.

### Discord (`com.discord`) - repaired
- **Verified claims:** 18 picked in catalog (15 in `discord.verified.json` + 5 in `discord_engagement.verified.json`; 18 picked across `discord-0`..`discord-7`, `discord-10`..`discord-19`)   **Dropped:** 2 (`support.discord.com` help center pages returned HTTP 403 Cloudflare blocks; replaced with fetchable `discord.com/safety-*` and `discord.com/terms` pages)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `discord-14`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `discord-0`, `discord-1`, `discord-2`): Covers device/activity data collection and age-verification data handling.
  - `SECURITY` (`baseSeverity = 3.5`, claims `discord-3`, `discord-4`): Covers Discord's disclosure that ~70,000 users may have had government-ID photos exposed in a breach of third-party customer service provider 5CA (`status = UNKNOWN` as investigation was continuing).
  - `STRANGER_CONTACT` (`baseSeverity = 3.5`, claims `discord-5`, `discord-6`, `discord-7`): Mitigations `discord-m1` (`0.35`, `APP_DEFAULT_ON`, based on `discord-5`, `discord-6` teen safety defaults) and `discord-m2` (`0.10`, `APP_DEFAULT_ON`, based on `discord-7` friend-request warnings).
  - `CONTENT` (`baseSeverity = 3.0`, claims `discord-10`, `discord-11`, `discord-12`): Mitigations `discord-m3` (`0.25`, `APP_DEFAULT_ON`, based on `discord-10`, `discord-12` blurring sensitive media by default) and `discord-m4` (`0.15`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `discord-11` blocking under-18s from age-restricted spaces).
  - `SPENDING` (`baseSeverity = 2.0`, claims `discord-13`, `discord-18`, `discord-19`): Expanded with `discord-18` and `discord-19` on Nitro/Shop purchases and Family Center weekly purchase reporting. Mitigation `discord-m5` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `discord-18` showing linked guardians all purchases made in the last week).
  - `ENGAGEMENT` (`baseSeverity = 3.0`, claims `discord-15`, `discord-16`, `discord-17`): Covers Discord's statement that it is considering screen-time management approaches for teens and Family Center's weekly voice/video call minutes summary (`discord-17`). No mitigation credited because Family Center reports call minutes rather than enforcing a limit.
- **Conflicts, surprises, or human checks:**
  - `support.discord.com` is behind Cloudflare 403, so all claims come from `discord.com/privacy`, `discord.com/terms`, `discord.com/press-releases/*`, and `discord.com/safety-*`.

### Duolingo (`com.duolingo`) - repaired
- **Verified claims:** 16 (12 in `duolingo.verified.json` + 4 in `duolingo_engagement.verified.json`, `duolingo-0` through `duolingo-15`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `duolingo-0`, `duolingo-1`, `duolingo-2`): Mitigation `duolingo-m1` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`, based on `duolingo-0`, `duolingo-1` COPPA internal-operations restriction and non-real-name signup).
  - `SECURITY` (`baseSeverity = 3.0`, claims `duolingo-9`, `duolingo-10`): Covers the 2023 scraping of 2.6M user records via an exposed public profile API (`NEWS_REPORT`, `UNKNOWN`).
  - `STRANGER_CONTACT` (`baseSeverity = 2.5`, claims `duolingo-2`, `duolingo-3`, `duolingo-4`, `duolingo-5`, trait `PUBLIC_PROFILE_DEFAULT`): Mitigations `duolingo-m2` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, `duolingo-3`) and `duolingo-m3` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`, `duolingo-4`).
  - `CONTENT` (`baseSeverity = 2.0`, claim `duolingo-6`): Community guidelines statement (`duolingo-6`).
  - `SPENDING` (`baseSeverity = 3.0`, claims `duolingo-7`, `duolingo-8`): Auto-renewing subscriptions and paid Gems (`duolingo-7`, `duolingo-8`).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claims `duolingo-12`, `duolingo-13`, `duolingo-14`, `duolingo-15`): Verified against `blog.duolingo.com/how-duolingo-streak-builds-habit/` (which serves static HTML and passes `verify_quotes.py` directly), documenting daily streak accountability, loss aversion, and Streak Freezes.
- **Conflicts, surprises, or human checks:**
  - **Human spot-check required (per Section 6B):** `www.duolingo.com/privacy`, `www.duolingo.com/terms`, and `www.duolingo.com/community-guidelines` in `duolingo.verified.json` are JavaScript-rendered pages that were verified earlier with a browser render before the no-headless-browser rule existed. Per Section 6B ("Flag them in the log for a human spot-check; do not re-verify that way"), `duolingo.verified.json` was preserved as-is while `duolingo_engagement.verified.json` (`blog.duolingo.com`) was freshly re-verified via `verify_quotes.py`.

### WhatsApp (`com.whatsapp`) - repaired
- **Verified claims:** 10 (`whatsapp-0` through `whatsapp-9`)   **Dropped:** 15 (original `faq.whatsapp.com` items returned an empty JavaScript shell to honest automated requests; replaced with 9 newly verified claims from `www.whatsapp.com/legal/terms-of-service`, `www.whatsapp.com/legal/privacy-policy`, and `www.whatsapp.com/security/advisories`, plus the Irish DPC EUR 225M decision `whatsapp-8`)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `CONTENT` (plus `MINIMUM_AGE`: 13 per `whatsapp-0` and `whatsapp-1`)   **Dimensions left out:** `STRANGER_CONTACT`, `SPENDING`, `ENGAGEMENT` (WhatsApp's Help Center at `faq.whatsapp.com` is an empty JS shell, and the fetchable `whatsapp.com/legal/*` pages do not document group-privacy/contact settings, payment/business spending flows, or screen-time/notification controls)
- **Scored?** No (only 3 of 6 dimensions have verified evidence; shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `whatsapp-2`, `whatsapp-3`, `whatsapp-4`, `whatsapp-8`): Covers mobile phone number requirement (`whatsapp-2`), diagnostic/activity log collection (`whatsapp-3`), and the 2021 Irish DPC EUR 225M transparency fine (`whatsapp-8`). Mitigation `whatsapp-m1` (`0.15`, `APP_DEFAULT_ON`, based on `whatsapp-4` stating WhatsApp does not retain user messages in the ordinary course of providing its services).
  - `SECURITY` (`baseSeverity = 2.5`, claims `whatsapp-5`, `whatsapp-6`, `whatsapp-7`): Covers official 2025 WhatsApp security advisories (`CVE-2025-55177`, `CVE-2025-43300`, `CVE-2025-30401`, `status = RESOLVED` with stated fixed versions).
  - `CONTENT` (`baseSeverity = 2.5`, claim `whatsapp-9`): Covers Terms enforcement against violating accounts (`whatsapp-9`).
- **Conflicts, surprises, or human checks:**
  - **Human check needed:** `faq.whatsapp.com` requires a JS-enabled browser to render help articles on `STRANGER_CONTACT` (who can add to groups, block/report), `SPENDING`, and `ENGAGEMENT`.

---

## Newly Added Apps

### YouTube (`com.google.android.youtube`) - added
- **Verified claims:** 13 (`youtube-0` through `youtube-12`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 for standard accounts per `youtube-0`, with parent-supervised accounts available under 13)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `support.google.com/youtube` and `policies.google.com/privacy`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `youtube-1`, `youtube-2`): Mitigation `youtube-m1` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, based on `youtube-2` prohibiting personalized ads, remarketing, and personalized targeting for under-13 supervised accounts and on made-for-kids content).
  - `SECURITY` (`baseSeverity = 2.0`, claim `youtube-3`): Mitigation `youtube-m2` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `youtube-3` 2-Step Verification and Security Checkup).
  - `STRANGER_CONTACT` (`baseSeverity = 2.5`, claims `youtube-4`, `youtube-5`, `youtube-6`): Mitigations `youtube-m3` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`, based on `youtube-4`, `youtube-5` disabling comment writing on supervised kid accounts and filtering readable comments) and `youtube-m4` (`0.10`, `RECOMMENDED_NOT_VERIFIED`, based on `youtube-6` blocking/reporting tools).
  - `CONTENT` (`baseSeverity = 3.5`, claims `youtube-7`, `youtube-8`): Mitigations `youtube-m5` (`0.25`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `youtube-7` blocking age-restricted videos for under-18s and signed-out users) and `youtube-m6` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `UNDER_13`, based on `youtube-8` supervised content level settings).
  - `SPENDING` (`baseSeverity = 2.5`, claim `youtube-9`): Covers non-refundable Super Chat, Super Stickers, and Super Thanks billed via Google Play (`youtube-9`).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claims `youtube-10`, `youtube-11`, `youtube-12`, trait `AUTOPLAY_INFINITE_FEED`): Mitigations `youtube-m7` (`0.20`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `youtube-10`, `youtube-11` default break and bedtime reminders for ages 13–17), `youtube-m8` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `youtube-12` default Autoplay off for ages 13–17), and `youtube-m9` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `UNDER_13`, based on `youtube-12` parental toggle locking Autoplay off on supervised accounts).
- **Conflicts, surprises, or human checks:** None.

### YouTube Kids (`com.google.android.apps.youtube.kids`) - added
- **Verified claims:** 12 (`youtubekids-0` through `youtubekids-11`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None`; designed for children with parental setup)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `kids.youtube.com/t/privacynotice` and `support.google.com/youtubekids`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `youtubekids-1`, `youtubekids-2`, `youtubekids-3`): Mitigations `youtubekids-m1` (`0.30`, `APP_DEFAULT_ON`, based on `youtubekids-1`, `youtubekids-3` not collecting child name/contact info and prohibiting interest-based advertising/remarketing) and `youtubekids-m2` (`0.10`, `APP_DEFAULT_ON`, based on `youtubekids-2` immediate deletion of voice search audio).
  - `SECURITY` (`baseSeverity = 2.0`, claim `youtubekids-4`): Mitigation `youtubekids-m3` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `youtubekids-4` 2-Step Verification and Security Checkup).
  - `STRANGER_CONTACT` (`baseSeverity = 1.0`, claim `youtubekids-5`): Mitigation `youtubekids-m4` (`0.35`, `APP_DEFAULT_ON`, based on `youtubekids-5` prohibiting children from sharing personal info or making it public).
  - `CONTENT` (`baseSeverity = 2.5`, claims `youtubekids-0`, `youtubekids-6`, `youtubekids-7`): Mitigations `youtubekids-m5` (`0.35`, `RECOMMENDED_NOT_VERIFIED`, based on `youtubekids-6` Approved content only mode) and `youtubekids-m6` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, based on `youtubekids-7` turning off Search).
  - `SPENDING` (`baseSeverity = 2.0`, claims `youtubekids-8`, `youtubekids-9`): Mitigation `youtubekids-m7` (`0.30`, `APP_DEFAULT_ON`, based on `youtubekids-8` prohibiting click-through links and product purchase flows in Paid Ads).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claims `youtubekids-10`, `youtubekids-11`): Mitigations `youtubekids-m8` (`0.30`, `RECOMMENDED_NOT_VERIFIED`, based on `youtubekids-10` built-in session timer that locks the app) and `youtubekids-m9` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, based on `youtubekids-11` parental Autoplay disable switch).
- **Conflicts, surprises, or human checks:** None.

### Snapchat (`com.snapchat.android`) - added
- **Verified claims:** 12 (`snapchat-0` through `snapchat-11`)   **Dropped:** 2 (`help.snapchat.com` requires JavaScript/cookies and `ico.org.uk` returned HTTP 403; all 12 claims verified from `values.snap.com` and `www.snap.com/terms/*`)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `snapchat-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified primary evidence from `values.snap.com` and `snap.com/terms`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `snapchat-1`, `snapchat-2`, `snapchat-3`, trait `LOCATION_SHARING`): Mitigations `snapchat-m1` (`0.25`, `APP_DEFAULT_ON`, based on `snapchat-1` Snap Map location sharing off by default and restricted to friends), `snapchat-m2` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-2` teen ad content/targeting restrictions), and `snapchat-m3` (`0.15`, `APP_DEFAULT_ON`, based on `snapchat-3` default deletion of direct Snaps/Chats and exclusion from ad scanning).
  - `SECURITY` (`baseSeverity = 2.0`, claim `snapchat-4`): Mitigation `snapchat-m4` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `snapchat-4` two-factor authentication and session management).
  - `STRANGER_CONTACT` (`baseSeverity = 3.0`, claims `snapchat-5`, `snapchat-6`): Mitigations `snapchat-m5` (`0.30`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-5` private-by-default teen accounts limited to mutual friends or saved contacts) and `snapchat-m6` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-6` Family Centre friend list and 7-day chat partner visibility).
  - `CONTENT` (`baseSeverity = 3.0`, claims `snapchat-7`, `snapchat-8`): Mitigations `snapchat-m7` (`0.20`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-7` human/ML review of teen public content recommendations) and `snapchat-m8` (`0.25`, `RECOMMENDED_NOT_VERIFIED`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-8` Family Centre sensitive-content toggle and My AI disable switch).
  - `SPENDING` (`baseSeverity = 2.5`, claim `snapchat-9`): Covers auto-renewing Paid Subscriptions (Snapchat+) and non-cancellable one-time Paid Features such as Snapstreak Restore (`snapchat-9`).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claims `snapchat-9`, `snapchat-10`, `snapchat-11`, trait `AUTOPLAY_INFINITE_FEED`): Mitigations `snapchat-m9` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-10` Family Centre daily time-spent breakdown) and `snapchat-m10` (`0.10`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `snapchat-11` hiding public favourite counts on teen Stories/Spotlight).
- **Conflicts, surprises, or human checks:**
  - Snap's Paid Features Terms (`snapchat-9`) explicitly confirm that "Snapstreak Restore" is sold as an immediate paid digital feature that cannot be cancelled once purchased, directly linking `SPENDING` and `ENGAGEMENT`.

### Spotify (`com.spotify.music`) - added
- **Verified claims:** 12 (`spotify-0` through `spotify-11`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `spotify-0`, with parent-managed accounts available under 13)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `www.spotify.com/us/legal/*`, `www.spotify.com/us/safetyandprivacy/parental-guide`, and `support.spotify.com`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `spotify-1`, `spotify-2`, `spotify-3`): Mitigations `spotify-m1` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, based on `spotify-2` excluding targeted ads on under-13 managed accounts) and `spotify-m2` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `spotify-3` turning off listening activity sharing by default under 18).
  - `SECURITY` (`baseSeverity = 2.0`, claim `spotify-4`): Covers pseudonymization, encryption, access controls, and retention policies (`spotify-4`).
  - `STRANGER_CONTACT` (`baseSeverity = 2.0`, claims `spotify-5`, `spotify-6`, `spotify-7`): Mitigations `spotify-m3` (`0.25`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `spotify-5` restricting Spotify's messaging feature to 16+), `spotify-m4` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`, based on `spotify-6` making under-13 managed accounts private, non-searchable, and excluded from Jam/Blend), and `spotify-m5` (`0.15`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `spotify-7` hiding follower/following lists by default under 18).
  - `CONTENT` (`baseSeverity = 3.0`, claims `spotify-8`, `spotify-9`): Mitigations `spotify-m6` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`, based on `spotify-9` disabling explicit content, Videos/Canvas, audiobooks, and podcasts on managed accounts) and `spotify-m7` (`0.25`, `RECOMMENDED_NOT_VERIFIED`, `AGE_13_15` & `AGE_16_17`, based on `spotify-9` Family plan explicit filter and artist/track blocking).
  - `SPENDING` (`baseSeverity = 1.5`, claims `spotify-1`, `spotify-10`): Mitigation `spotify-m8` (`0.25`, `APP_DEFAULT_ON`, based on `spotify-10` restricting plan payments and audiobook top-up purchases to the Premium Family plan manager).
  - `ENGAGEMENT` (`baseSeverity = 2.0`, claim `spotify-11`): Mitigation `spotify-m9` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `spotify-11` Playback toggle to switch off Autoplay).
- **Conflicts, surprises, or human checks:**
  - Legal documents fetched are the US versions (`spotify.com/us/legal/*`).

### Netflix (`com.netflix.mediaclient`) - added
- **Verified claims:** 11 (`netflix-0` through `netflix-10`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None` because while subscribers must be 18+ per `netflix-0`, minors of all ages may use the service under parent supervision and dedicated Netflix Kids profiles)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `help.netflix.com`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `netflix-1`, `netflix-2`): Mitigation `netflix-m1` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, based on `netflix-1`, `netflix-2` prohibiting behavioral advertising and account/email access on Kids profiles).
  - `SECURITY` (`baseSeverity = 2.0`, claims `netflix-3`, `netflix-4`): Mitigations `netflix-m2` (`0.10`, `RECOMMENDED_NOT_VERIFIED`, `netflix-3` remote device sign-out) and `netflix-m3` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `netflix-4` 4-digit Profile Lock PIN).
  - `STRANGER_CONTACT` (`baseSeverity = 1.5`, claim `netflix-5`): Public game handles appear on leaderboards in participating mobile games; mitigation `netflix-m4` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, based on `netflix-5` disabling game handles on Kids profiles).
  - `CONTENT` (`baseSeverity = 3.0`, claims `netflix-2`, `netflix-6`, `netflix-7`): Mitigations `netflix-m5` (`0.30`, `RECOMMENDED_NOT_VERIFIED`, `UNDER_13`, `netflix-2` Netflix Kids profile) and `netflix-m6` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `netflix-6`, `netflix-7` per-profile maturity rating caps, title blocks, and requiring a PIN to add new profiles).
  - `SPENDING` (`baseSeverity = 1.0`, claims `netflix-0`, `netflix-8`): Mitigation `netflix-m7` (`0.35`, `APP_DEFAULT_ON`, based on `netflix-8` stating included Netflix mobile games have no ads, no extra fees, and no in-app purchases).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claims `netflix-9`, `netflix-10`): Mitigation `netflix-m8` (`0.25`, `RECOMMENDED_NOT_VERIFIED`, based on `netflix-9`, `netflix-10` per-profile toggles to disable Autoplay Next Episode and Autoplay Previews).
- **Conflicts, surprises, or human checks:** None.

### Clash Royale (`com.supercell.clashroyale`) - added
- **Verified claims:** 12 (`clashroyale-0` through `clashroyale-11`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None` per `clashroyale-0` stating Supercell games have no general age limit and place under-16s in a Young Player experience)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `supercell.com/en/parents/`, `supercell.com/en/privacy-policy/`, and `supercell.com/en/safe-and-fair-play/`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `clashroyale-1`, `clashroyale-2`): Mitigation `clashroyale-m1` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `clashroyale-1`, `clashroyale-2` restricting under-16 data processing to internal operations and prohibiting personalized ads/marketing).
  - `SECURITY` (`baseSeverity = 2.0`, claim `clashroyale-3`): Mitigation `clashroyale-m2` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `clashroyale-3` Supercell ID two-step email verification codes).
  - `STRANGER_CONTACT` (`baseSeverity = 2.5`, claims `clashroyale-4`, `clashroyale-5`): Mitigation `clashroyale-m3` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, based on `clashroyale-5` restricting Young Players under 16 to Family Friendly Teams with PII/link filtering).
  - `CONTENT` (`baseSeverity = 2.0`, claims `clashroyale-6`, `clashroyale-7`): Mitigation `clashroyale-m4` (`0.25`, `APP_DEFAULT_ON`, based on `clashroyale-6` default-on automated word filter across chat, player names, and Clan descriptions).
  - `SPENDING` (`baseSeverity = 3.5`, claims `clashroyale-8`, `clashroyale-9`): In-app purchases range from $0.99 to $99.99 (plus taxes) to speed up progress or buy resources, and are non-refundable (`clashroyale-8`, `clashroyale-9`). Note: Supercell's static pages do not explicitly mention randomized chests/lucky drops, so `RANDOMIZED_PAID_REWARDS` was conservatively omitted to stay strictly within verified quotes.
  - `ENGAGEMENT` (`baseSeverity = 3.0`, claims `clashroyale-10`, `clashroyale-11`): Special events, limited-time challenges, and ID Rewards missions (`clashroyale-10`). Mitigation `clashroyale-m5` (`0.10`, `RECOMMENDED_NOT_VERIFIED`, based on `clashroyale-11` support-assisted temporary self-exclusion suspension).
- **Conflicts, surprises, or human checks:** None.

### Minecraft (`com.mojang.minecraftpe`) - added
- **Verified claims:** 11 (`minecraft-0` through `minecraft-10`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None`; supports Microsoft Child Accounts under 16 per `minecraft-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `minecraft.net`, `xbox.com/en-US/family-hub`, and `microsoft.com/en-us/privacy/privacystatement`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `minecraft-1`, `minecraft-2`): Mitigations `minecraft-m1` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`, based on `minecraft-1` requiring parental consent for under-13 Microsoft accounts) and `minecraft-m2` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, based on `minecraft-2` prohibiting personalized ads for accounts under 18).
  - `SECURITY` (`baseSeverity = 2.0`, claim `minecraft-3`): Microsoft account security infrastructure and adult-locked parental settings (`minecraft-3`).
  - `STRANGER_CONTACT` (`baseSeverity = 3.0`, claims `minecraft-0`, `minecraft-4`, `minecraft-5`): Mitigations `minecraft-m3` (`0.35`, `RECOMMENDED_NOT_VERIFIED`, based on `minecraft-0`, `minecraft-4` parental controls over multiplayer, friends, and voice/text chat on child accounts) and `minecraft-m4` (`0.15`, `APP_DEFAULT_ON`, based on `minecraft-5` in-game player muting and chat reporting).
  - `CONTENT` (`baseSeverity = 2.5`, claims `minecraft-6`, `minecraft-7`): Mitigation `minecraft-m5` (`0.20`, `APP_DEFAULT_ON`, based on `minecraft-6` Community Standards moderation), balanced against Mojang's disclosure (`minecraft-7`) that user-built creations inside private Realms/servers cannot be pre-screened.
  - `SPENDING` (`baseSeverity = 2.5`, claims `minecraft-8`, `minecraft-9`): Paid base game plus optional Realms subscriptions and Marketplace content (`minecraft-8`). Mitigation `minecraft-m6` (`0.25`, `RECOMMENDED_NOT_VERIFIED`, based on `minecraft-9` Microsoft Family 'Ask a Parent' purchase approval).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claim `minecraft-10`): Mitigation `minecraft-m7` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, based on `minecraft-10` Microsoft Family screen-time limits and activity reporting).
- **Conflicts, surprises, or human checks:** None.

### Pinterest (`com.pinterest`) - added
- **Verified claims:** 12 (`pinterest-0` through `pinterest-11`)   **Dropped:** 1 (`policy.pinterest.com` serves raw gzipped bytes even when `Accept-Encoding` is omitted, causing `verify_quotes.py` to decode binary garbage; all 12 claims were instead sourced and verified from `help.pinterest.com/en/article/*`, which serves uncompressed UTF-8 HTML)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `pinterest-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `help.pinterest.com`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `pinterest-1`, `pinterest-2`): Mitigations `pinterest-m1` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `pinterest-1` opt-out of partner-info personalized ads) and `pinterest-m2` (`0.20`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, `pinterest-2` default ad-personalization opt-out for under-18s in the EU/UK).
  - `SECURITY` (`baseSeverity = 1.5`, claims `pinterest-3`, `pinterest-4`): Mitigations `pinterest-m3` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `pinterest-3` 2FA) and `pinterest-m4` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `AGE_13_15` & `AGE_16_17`, `pinterest-4` parental passcode locking account, privacy, and social settings).
  - `STRANGER_CONTACT` (`baseSeverity = 2.0`, claims `pinterest-5`, `pinterest-6`, `pinterest-7`): Mitigations `pinterest-m5` (`0.35`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `pinterest-5`, `pinterest-6` private-by-default teen profiles and mutual-follower messaging under 16) and `pinterest-m6` (`0.15`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `pinterest-7` disabling comments by default on under-18 Pins).
  - `CONTENT` (`baseSeverity = 2.5`, claims `pinterest-8`, `pinterest-9`): Mitigation `pinterest-m7` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, based on `pinterest-8`, `pinterest-9` reporting/blocking and 'Refine your recommendations' topic/AI controls).
  - `SPENDING` (`baseSeverity = 2.0`, claim `pinterest-10`): Product Pins link to external merchant websites (`pinterest-10`).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claims `pinterest-9`, `pinterest-11`, trait `AUTOPLAY_INFINITE_FEED`): Mitigation `pinterest-m8` (`0.10`, `APP_DEFAULT_ON`, `AGE_13_15` & `AGE_16_17`, based on `pinterest-11` school-day reminders for teens to pause notifications).
- **Conflicts, surprises, or human checks:**
  - `policy.pinterest.com` ignores missing `Accept-Encoding` headers and returns raw gzip bytes; `help.pinterest.com` works cleanly without compression headers.

### Telegram (`org.telegram.messenger`) - added
- **Verified claims:** 12 (`telegram-0` through `telegram-11`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (`minimumAge = None` globally; `telegram-0` notes EEA/UK users must be 16+)   **Dimensions left out:** `ENGAGEMENT` (Telegram's Privacy Policy, Terms of Service, and FAQ contain no claims regarding engagement mechanics, notification quiet hours, or screen-time controls; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `telegram-1`, `telegram-2`, `telegram-3`): Standard cloud chats store messages/media on Telegram servers (`telegram-1`) and metadata may be kept up to 12 months (`telegram-3`). Mitigation `telegram-m1` (`0.20`, `APP_DEFAULT_ON`, based on `telegram-2` restricting default phone number visibility to saved contacts).
  - `SECURITY` (`baseSeverity = 2.5`, claims `telegram-4`, `telegram-5`): Mitigations `telegram-m2` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `telegram-4` optional E2EE Secret Chats) and `telegram-m3` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `telegram-5` Two-Step Verification password).
  - `STRANGER_CONTACT` (`baseSeverity = 4.0`, claims `telegram-6`, `telegram-7`, traits `OPEN_STRANGER_MESSAGING`, `LOCATION_SHARING`): Public usernames appear in Global Search so any stranger can message the user without a phone number (`telegram-6`), alongside 200,000-member groups, Live Location, and People Nearby (`telegram-7`).
  - `CONTENT` (`baseSeverity = 3.5`, claims `telegram-8`, `telegram-9`, trait `UNMODERATED_USER_CONTENT`): Public channels, bots, and groups (`telegram-8`, `telegram-9`). Mitigation `telegram-m4` (`0.10`, `APP_DEFAULT_ON`, based on `telegram-9` in-app Report button).
  - `SPENDING` (`baseSeverity = 2.5`, claims `telegram-10`, `telegram-11`): Recurring Telegram Premium subscriptions (`telegram-10`) and Telegram Stars for digital goods in bots/mini-apps (`telegram-11`).
- **Conflicts, surprises, or human checks:**
  - Standard cloud chats are server-stored rather than end-to-end encrypted by default (`telegram-1`, `telegram-4`), which often surprises parents who assume Telegram behaves like Signal or WhatsApp.

### Candy Crush Saga (`com.king.candycrushsaga`) - added
- **Verified claims:** 10 (`candycrush-0` through `candycrush-9`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (plus `MINIMUM_AGE`: 13 per `candycrush-0`)   **Dimensions left out:** `ENGAGEMENT` (King's static Privacy Policy and Terms of Use do not document life-refill timers, daily streaks, or screen-time controls; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `candycrush-1`, `candycrush-2`, `candycrush-3`): Gameplay and purchase profiling for customized in-game offers and targeted third-party ads (`candycrush-1`). Mitigations `candycrush-m1` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`, based on `candycrush-2` prohibiting targeted ads under 13) and `candycrush-m2` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, based on `candycrush-3` in-game targeted-ad opt-out toggle).
  - `SECURITY` (`baseSeverity = 2.0`, claim `candycrush-4`): Technical, organizational, and physical safeguards (`candycrush-4`).
  - `STRANGER_CONTACT` (`baseSeverity = 2.0`, claims `candycrush-5`, `candycrush-6`): Leaderboard usernames, searchable profiles when synced with third-party accounts, and chat in some King Services (`candycrush-5`, `candycrush-6`).
  - `CONTENT` (`baseSeverity = 1.5`, claim `candycrush-7`): Mitigation `candycrush-m3` (`0.25`, `APP_DEFAULT_ON`, based on `candycrush-7` proactive automated content filters).
  - `SPENDING` (`baseSeverity = 3.5`, claims `candycrush-8`, `candycrush-9`): Non-refundable Virtual Money (gold bars/gems), Virtual Goods (extra moves/boosters), and Subscriptions (`candycrush-8`, `candycrush-9`).
- **Conflicts, surprises, or human checks:** None.

### Google Classroom (`com.google.android.apps.classroom`) - added
- **Verified claims:** 10 (`classroom-0` through `classroom-9`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (`minimumAge = None` for school-managed Google Workspace for Education accounts per `classroom-0`; personal Google Accounts require 13+)   **Dimensions left out:** `ENGAGEMENT` (Google Classroom is a school coursework management platform and its official Help Center contains no claims on engagement design or screen-time limits; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 1.0`, claims `classroom-1`, `classroom-2`): Mitigation `classroom-m1` (`0.35`, `APP_DEFAULT_ON`, based on `classroom-1`, `classroom-2` stating Classroom contains no ads, never uses student/teacher data for advertising, and Google does not assume ownership of school data).
  - `SECURITY` (`baseSeverity = 1.5`, claims `classroom-3`, `classroom-4`): Mitigation `classroom-m2` (`0.25`, `APP_DEFAULT_ON`, based on `classroom-3`, `classroom-4` school administrator account management, parental consent gating, and third-party app access controls).
  - `STRANGER_CONTACT` (`baseSeverity = 1.0`, claims `classroom-5`, `classroom-6`): Mitigation `classroom-m3` (`0.35`, `APP_DEFAULT_ON`, based on `classroom-5`, `classroom-6` requiring a teacher-provided class link/code/invite to join and giving teachers control over class stream posting/commenting).
  - `CONTENT` (`baseSeverity = 1.0`, claims `classroom-7`, `classroom-8`): Mitigations `classroom-m4` (`0.25`, `APP_DEFAULT_ON`, based on `classroom-7` automatic YouTube content/feature restrictions for K-12 under-18 accounts) and `classroom-m5` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, based on `classroom-8` guardian daily/weekly email summaries).
  - `SPENDING` (`baseSeverity = 0.5`, claims `classroom-1`, `classroom-9`): Mitigation `classroom-m6` (`0.30`, `APP_DEFAULT_ON`, based on `classroom-1`, `classroom-9` no ads and disabled YouTube purchase features on K-12 under-18 accounts).
- **Conflicts, surprises, or human checks:** None.

### Signal (`org.thoughtcrime.securesms`) - added
- **Verified claims:** 13 (`signal-0` through `signal-12`)   **Dropped:** 0 (`support.signal.org` returned HTTP 403, so all 13 claims were sourced from `signal.org/legal/`, `signal.org/donate/`, and `signal.org/blog/*`)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `signal-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 1.5`, claims `signal-1`, `signal-2`): Mitigations `signal-m1` (`0.35`, `APP_DEFAULT_ON`, `signal-1` never sells/monetizes data) and `signal-m2` (`0.25`, `APP_DEFAULT_ON`, `signal-2` hides phone numbers by default from non-contacts).
  - `SECURITY` (`baseSeverity = 1.5`, claims `signal-3`, `signal-4`): Mitigations `signal-m3` (`0.30`, `APP_DEFAULT_ON`, `signal-3` default E2EE) and `signal-m4` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `signal-4` Registration Lock PIN).
  - `STRANGER_CONTACT` (`baseSeverity = 2.5`, claims `signal-5`, `signal-6`, `signal-7`): Mitigations `signal-m5` (`0.30`, `APP_DEFAULT_ON`, `signal-6`, `signal-7` message requests hold unknown chats and block call ringing) and `signal-m6` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `signal-5` disable phone-number lookup).
  - `CONTENT` (`baseSeverity = 2.5`, claim `signal-8`): End-to-end encryption prevents platform content scanning.
  - `SPENDING` (`baseSeverity = 1.0`, claims `signal-9`, `signal-10`): Mitigation `signal-m7` (`0.30`, `APP_DEFAULT_ON`, `signal-9` nonprofit with no ads; optional donations and optional US$1.99/mo extended media backup).
  - `ENGAGEMENT` (`baseSeverity = 1.5`, claims `signal-11`, `signal-12`): Mitigations `signal-m8` (`0.25`, `APP_DEFAULT_ON`, `signal-11` no public amplification feed) and `signal-m9` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `signal-12` opt out of Stories).
- **Conflicts, surprises, or human checks:** None.

### Reddit (`com.reddit.frontpage`) - added
- **Verified claims:** 11 (`reddit-0` through `reddit-10`)   **Dropped:** 0 (`www.reddit.com/policies/privacy-policy` and `support.reddithelp.com` block automated clients, so all 11 claims were sourced from `redditinc.com/privacy`, `redditinc.com/policies/*`, and `redditinc.com/news/*`)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `reddit-0`, 18+ for mature content)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `reddit-1`, `reddit-2`): Mitigations `reddit-m1` (`0.30`, `APP_DEFAULT_ON`, `reddit-1`, `reddit-2` strips media metadata, no real name required) and `reddit-m2` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `reddit-2` Anonymous Browsing mode).
  - `SECURITY` (`baseSeverity = 2.5`, claims `reddit-3`, `reddit-4`): Covers February 2023 employee phishing incident (`reddit-3`, `RESOLVED`) and 2FA (`reddit-m3`, `0.15`, `RECOMMENDED_NOT_VERIFIED`, `reddit-4`).
  - `STRANGER_CONTACT` (`baseSeverity = 3.5`, claims `reddit-5`, `reddit-6`, trait `PUBLIC_PROFILE_DEFAULT`): Mitigation `reddit-m4` (`0.20`, `RECOMMENDED_NOT_VERIFIED`, `reddit-5` hiding public post/comment history on profile).
  - `CONTENT` (`baseSeverity = 3.5`, claims `reddit-0`, `reddit-7`, `reddit-8`): Mitigations `reddit-m5` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, `reddit-0`, `reddit-7` 18+ mature content rule) and `reddit-m6` (`0.15`, `APP_DEFAULT_ON`, `reddit-8` automated + human safety moderation).
  - `SPENDING` (`baseSeverity = 2.0`, claim `reddit-9`): Non-refundable Reddit Premium and digital goods (`reddit-9`).
  - `ENGAGEMENT` (`baseSeverity = 3.0`, claim `reddit-10`, trait `AUTOPLAY_INFINITE_FEED`): Mitigation `reddit-m7` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `reddit-10` switching from 'For You' to 'Following' feed).
- **Conflicts, surprises, or human checks:** None.

### X (`com.twitter.android`) - added
- **Verified claims:** 10 (`x-0` through `x-9`)   **Dropped:** 0 (`help.x.com` returns HTTP 403, so all 10 claims were sourced from `x.com/en/privacy`, `x.com/en/tos`, and `legal.x.com/en/purchaser-terms`)
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `x-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.5`, claims `x-1`, `x-2`): Collects usage/device/location data, trains AI/ML models on collected/public info, and shares with third-party collaborators unless opted out.
  - `SECURITY` (`baseSeverity = 2.0`, claim `x-3`): Mitigation `x-m1` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `x-3` 2FA via authenticator app or security key).
  - `STRANGER_CONTACT` (`baseSeverity = 4.0`, claims `x-4`, `x-5`, traits `PUBLIC_PROFILE_DEFAULT`, `LOCATION_SHARING`): Public platform by default with optional location sharing and DMs.
  - `CONTENT` (`baseSeverity = 3.5`, claims `x-6`, `x-7`, trait `UNMODERATED_USER_CONTENT`): X warns users may see offensive/harmful content (`x-6`); mitigation `x-m2` (`0.10`, `APP_DEFAULT_ON`, `x-7` enforcement against User Agreement violations and regulated harmful categories).
  - `SPENDING` (`baseSeverity = 2.0`, claim `x-8`): Mitigation `x-m3` (`0.20`, `APP_DEFAULT_ON`, `x-8` Paid Services require 18+ or express parental consent).
  - `ENGAGEMENT` (`baseSeverity = 3.5`, claim `x-9`, trait `AUTOPLAY_INFINITE_FEED`): Mitigation `x-m4` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `x-9` disabling video autoplay).
- **Conflicts, surprises, or human checks:** None.

### Pokémon GO (`com.nianticlabs.pokemongo`) - added
- **Verified claims:** 10 (`pokemongo-0` through `pokemongo-9`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (`minimumAge = None`; all ages welcome with Kids @ Scopely Explore / Pokémon Trainer Club required under 13)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `nianticlabs.com`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 3.0`, claims `pokemongo-1`, `pokemongo-2`, trait `LOCATION_SHARING`): Mitigation `pokemongo-m1` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`, `pokemongo-2` disabling sponsored content and third-party sponsor sharing for child accounts).
  - `SECURITY` (`baseSeverity = 2.0`, claims `pokemongo-0`, `pokemongo-3`): Mitigation `pokemongo-m2` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13`, `pokemongo-3` ESRB Privacy Certified / kidSAFE parental consent portal).
  - `STRANGER_CONTACT` (`baseSeverity = 3.0`, claims `pokemongo-4`, `pokemongo-5`): Mitigation `pokemongo-m3` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`, `pokemongo-4` disabling in-game chat, forums, and Campfire for child accounts).
  - `CONTENT` (`baseSeverity = 2.0`, claim `pokemongo-6`): Mitigation `pokemongo-m4` (`0.20`, `APP_DEFAULT_ON`, `pokemongo-6` Player Guidelines against harassment/stalking).
  - `SPENDING` (`baseSeverity = 3.0`, claim `pokemongo-7`): In-app purchases $0.99–$99.99 (`pokemongo-7`).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claims `pokemongo-8`, `pokemongo-9`): Mitigation `pokemongo-m5` (`0.15`, `APP_DEFAULT_ON`, `pokemongo-8` automatic driving-speed lockout).
- **Conflicts, surprises, or human checks:** None.

### Among Us (`com.innersloth.spacemafia`) - added
- **Verified claims:** 9 (`amongus-0` through `amongus-8`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (`minimumAge = None`; Child Users under 13 US / 13–16 EU require Kids Web Services parental consent)   **Dimensions left out:** `ENGAGEMENT` (Innersloth's Privacy Policy, Terms of Use, and FAQ contain no claims on engagement mechanics or screen-time limits; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 1.5`, claims `amongus-1`, `amongus-2`): Mitigation `amongus-m1` (`0.35`, `APP_DEFAULT_ON`, `amongus-1`, `amongus-2` no targeted-ad selling/sharing and KWS parental consent).
  - `SECURITY` (`baseSeverity = 2.0`, claim `amongus-3`): DTLS/TLS 1.2+/HTTPS encryption and salted SHA-256 hashing (`amongus-3`).
  - `STRANGER_CONTACT` (`baseSeverity = 3.0`, claims `amongus-4`, `amongus-5`, `amongus-6`): Mitigations `amongus-m2` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`, `amongus-4`, `amongus-5` Quick-Chat Mode and randomized usernames for Child Users) and `amongus-m3` (`0.10`, `APP_DEFAULT_ON`, `amongus-6` in-game Kick Menu reporting).
  - `CONTENT` (`baseSeverity = 2.5`, claim `amongus-7`): Terms of Use content prohibitions (`amongus-7`).
  - `SPENDING` (`baseSeverity = 2.0`, claim `amongus-8`): App-store billed in-game purchases (`amongus-8`).
- **Conflicts, surprises, or human checks:** None.

### Kahoot! (`no.mobitroll.kahoot.android`) - added
- **Verified claims:** 9 (`kahoot-0` through `kahoot-8`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (`minimumAge = None`)   **Dimensions left out:** `ENGAGEMENT` (Kahoot! Trust Center docs contain no claims on engagement mechanics or screen-time limits; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 1.5`, claims `kahoot-0`, `kahoot-1`): Mitigations `kahoot-m1` (`0.30`, `APP_DEFAULT_ON`, `kahoot-0` no third-party/targeted ads) and `kahoot-m2` (`0.25`, `APP_DEFAULT_ON`, `UNDER_13`, `kahoot-1` permanent alteration of child email addresses to password-reminder-only).
  - `SECURITY` (`baseSeverity = 1.5`, claim `kahoot-2`): Internal MFA, need-to-know, and admin access controls (`kahoot-2`).
  - `STRANGER_CONTACT` (`baseSeverity = 1.5`, claims `kahoot-3`, `kahoot-4`): Mitigation `kahoot-m3` (`0.30`, `APP_DEFAULT_ON`, `kahoot-3`, `kahoot-4` private-by-default quizzes and ban on soliciting personal info).
  - `CONTENT` (`baseSeverity = 2.0`, claims `kahoot-5`, `kahoot-6`): Mitigation `kahoot-m4` (`0.25`, `APP_DEFAULT_ON`, `kahoot-5`, `kahoot-6` automated filtering and age-based recommender controls).
  - `SPENDING` (`baseSeverity = 2.0`, claims `kahoot-7`, `kahoot-8`): Mitigation `kahoot-m5` (`0.20`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, `kahoot-8` banning commercial purchase appeals to under-13 US / under-16 ROW audiences).
- **Conflicts, surprises, or human checks:** None.

### Subway Surfers (`com.kiloo.subwaysurf`) - added
- **Verified claims:** 8 (`subwaysurfers-0` through `subwaysurfers-7`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (`minimumAge = None`; in-game age gate used, TOS requires 13+ or 16+ in certain EU jurisdictions)   **Dimensions left out:** `ENGAGEMENT` (SYBO's static legal documentation contains no claims on engagement mechanics or screen-time limits; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `subwaysurfers-1`, `subwaysurfers-2`): Mitigation `subwaysurfers-m1` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13` & `AGE_13_15`, `subwaysurfers-1`, `subwaysurfers-2` no targeted ads under 16 and no location more granular than city level without consent).
  - `SECURITY` (`baseSeverity = 2.0`, claim `subwaysurfers-3`): Encryption and pseudonymization safeguards (`subwaysurfers-3`).
  - `STRANGER_CONTACT` (`baseSeverity = 1.5`, claim `subwaysurfers-4`): Optional Display Name on leaderboards and optional Facebook linking (`subwaysurfers-4`).
  - `CONTENT` (`baseSeverity = 1.5`, claim `subwaysurfers-5`): TOS conduct prohibitions (`subwaysurfers-5`).
  - `SPENDING` (`baseSeverity = 3.0`, claims `subwaysurfers-6`, `subwaysurfers-7`): Virtual Goods/Currency via real money or rewarded ads (`subwaysurfers-6`, `subwaysurfers-7`).
- **Conflicts, surprises, or human checks:** None.

### BeReal (`com.bereal.ft`) - added
- **Verified claims:** 12 (`bereal-0` through `bereal-11`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING`, `ENGAGEMENT` (plus `MINIMUM_AGE`: 13 per `bereal-0`)   **Dimensions left out:** None
- **Scored?** Yes (all 6 dimensions have verified evidence from `bereal.com`)
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.5`, claims `bereal-1`, `bereal-2`, `bereal-3`, trait `LOCATION_SHARING`): Mitigations `bereal-m1` (`0.30`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, `bereal-2` no targeted ads/profiling under 18) and `bereal-m2` (`0.15`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, `bereal-1` approximate city-level location default for minors).
  - `SECURITY` (`baseSeverity = 2.0`, claim `bereal-4`): Phone-number SMS verification and security alerts (`bereal-4`).
  - `STRANGER_CONTACT` (`baseSeverity = 2.0`, claims `bereal-5`, `bereal-6`): Mitigation `bereal-m3` (`0.35`, `APP_DEFAULT_ON`, `UNDER_13`/`AGE_13_15`/`AGE_16_17`, `bereal-5` private minor accounts with no public profile).
  - `CONTENT` (`baseSeverity = 2.5`, claim `bereal-7`): Mitigation `bereal-m4` (`0.25`, `APP_DEFAULT_ON`, `bereal-7` automated upload classifiers and 24/7 human moderation prioritizing young-user reports).
  - `SPENDING` (`baseSeverity = 1.5`, claims `bereal-8`, `bereal-9`): Documents the conflict between `bereal.com/child-safety` ("no in-app purchases") and `bereal.com/en/terms` (US "No Ads" paid subscription).
  - `ENGAGEMENT` (`baseSeverity = 2.5`, claims `bereal-10`, `bereal-11`): Mitigation `bereal-m5` (`0.20`, `APP_DEFAULT_ON`, `bereal-11` one daily prompt with no endless feed).
- **Conflicts, surprises, or human checks:**
  - **Source conflict:** `bereal.com/child-safety` states there are no in-app purchases or premium tiers, whereas the September 2026 Terms of Service (`bereal.com/en/terms`) document a US "No Ads" paid subscription. Both are cited neutrally in `SPENDING`.

### Zoom (`us.zoom.videomeetings`) - added
- **Verified claims:** 9 (`zoom-0` through `zoom-8`)   **Dropped:** 0
- **Dimensions assessed:** `PRIVACY`, `SECURITY`, `STRANGER_CONTACT`, `CONTENT`, `SPENDING` (plus `MINIMUM_AGE`: 16 per `zoom-0` unless via K-12 school subscriber)   **Dimensions left out:** `ENGAGEMENT` (Zoom's official documentation contains no claims on engagement mechanics or screen-time limits; left unassessed per Rule 7)
- **Scored?** No (5 of 6 dimensions evidenced; `ENGAGEMENT` is unassessed so the app shows "Insufficient evidence")
- **Judgment calls (severity, traits, mitigations) and claim IDs:**
  - `PRIVACY` (`baseSeverity = 2.0`, claims `zoom-1`, `zoom-2`): Mitigation `zoom-m1` (`0.30`, `APP_DEFAULT_ON`, `zoom-1`, `zoom-2` no marketing use of meeting/messaging content and no public personal info on educational accounts).
  - `SECURITY` (`baseSeverity = 2.0`, claim `zoom-3`): Mitigation `zoom-m2` (`0.15`, `RECOMMENDED_NOT_VERIFIED`, `zoom-3` MFA and encryption safeguards).
  - `STRANGER_CONTACT` (`baseSeverity = 2.0`, claims `zoom-4`, `zoom-5`): Mitigation `zoom-m3` (`0.25`, `APP_DEFAULT_ON`, `zoom-5` no pre-installed third-party apps on educational accounts without school approval).
  - `CONTENT` (`baseSeverity = 2.0`, claims `zoom-6`, `zoom-7`): Mitigation `zoom-m4` (`0.25`, `APP_DEFAULT_ON`, `zoom-6`, `zoom-7` Acceptable Use rules and automated scanning of educational chat files, virtual backgrounds, and profile images).
  - `SPENDING` (`baseSeverity = 1.5`, claim `zoom-8`): Non-cancelable/non-refundable paid subscription terms (`zoom-8`).
- **Conflicts, surprises, or human checks:** None.

---

## Blocked, JS-Only, and Uncompressed-Gzip Sites Encountered

Per Rule 3, no user-agent spoofing, proxies, or headless browsers were used. When a site refused honest automated access or returned an empty JS shell, it was recorded here and skipped:

| Domain / URL Pattern | Behavior with `FamilyAppCheck-evidence-verifier/0.1` | Resolution |
| --- | --- | --- |
| `faq.whatsapp.com/*` | Returns HTTP 200 with an empty JavaScript shell | Left `STRANGER_CONTACT`, `SPENDING`, and `ENGAGEMENT` unassessed on WhatsApp; used `www.whatsapp.com/legal/*`, `www.whatsapp.com/security/advisories`, and `dataprotection.ie` for `PRIVACY`, `SECURITY`, `CONTENT`, and `MINIMUM_AGE`. |
| `help.instagram.com/*`, `privacycenter.instagram.com/*`, `transparency.meta.com/*`, `familycenter.instagram.com/*` | Returns HTTP 200 with an empty JavaScript shell | Used fetchable `about.instagram.com/blog/announcements/*` and `about.instagram.com/safety` pages plus `dataprotection.ie`. |
| `en.help.roblox.com/*` | Returns HTTP 403 Forbidden | Used `corp.roblox.com/safety-civility-at-roblox`, `corp.roblox.com/newsroom/*`, `ago.nebraska.gov`, and `alabamaag.gov`. |
| `support.discord.com/*` | Returns HTTP 403 Forbidden (Cloudflare) | Used `discord.com/privacy`, `discord.com/terms`, `discord.com/press-releases/*`, and `discord.com/safety-*`. |
| `www.duolingo.com/privacy`, `www.duolingo.com/terms`, `www.duolingo.com/help` | JavaScript-rendered SPA | Preserved pre-existing `duolingo.verified.json` per Section 6B and flagged for human spot-check; verified `duolingo_engagement.verified.json` against static `blog.duolingo.com`. |
| `help.snapchat.com/*` | Redirects / requires cookies & JavaScript | Used `values.snap.com/privacy/*`, `values.snap.com/safety/*`, and `www.snap.com/terms/*`. |
| `ico.org.uk/*` | Returns HTTP 403 Forbidden | Did not use ICO URLs. |
| `policy.pinterest.com/*` | Returns raw gzip-compressed bytes even when `Accept-Encoding` is omitted (`verify_quotes.py` does not pass `--compressed`) | Used `help.pinterest.com/en/article/*` which serves uncompressed UTF-8 HTML. |
| `www.twitch.tv/p/en/legal/*` and `safety.twitch.tv/*` | `www.twitch.tv/p/en/legal/*` returns raw gzip bytes without `Accept-Encoding`; `safety.twitch.tv` returns a 67-byte JS shell | Skipped Twitch per Section 6A ("skip any whose primary sources cannot be fetched and verified"). |
| `www.reddit.com/policies/*` and `support.reddithelp.com/*` | `www.reddit.com/policies/*` returns a 6-byte body (`"reddit"`); `support.reddithelp.com/*` returns HTTP 403 | Used fetchable `redditinc.com/privacy`, `redditinc.com/policies/*`, and `redditinc.com/news/*` pages for Reddit. |
| `help.x.com/*` | Returns HTTP 403 Forbidden | Used fetchable `x.com/en/privacy`, `x.com/en/tos`, and `legal.x.com/en/purchaser-terms` for X. |
| `support.signal.org/*` | Returns HTTP 403 Forbidden | Used fetchable `signal.org/legal/`, `signal.org/donate/`, and `signal.org/blog/*` for Signal. |
| `genshin.hoyoverse.com/*` | Returns a 61-byte JS shell | Skipped Genshin Impact. |
| `www.khanacademy.org/*` | Returns a 12-byte body to `curl` | Skipped Khan Academy per Section 6A. |

---

## Things Chosen Not to Do & Observations for the Owner

1. **Skipped backlog apps whose primary sources block honest fetching (`Twitch`, `Khan Academy`, `Genshin Impact`)** while resolving `Signal`, `Reddit`, and `X` via their fetchable corporate/legal domains (`signal.org`, `redditinc.com`, `x.com`, `legal.x.com`).
2. **Did not pad missing `ENGAGEMENT` dimensions on `Telegram`, `Candy Crush Saga`, `Google Classroom`, `Among Us`, `Kahoot!`, `Subway Surfers`, or `Zoom`, nor missing dimensions on `WhatsApp`:** Where official fetchable documentation did not contain verified engagement claims, the dimension was omitted so `ScoreEngine` returns `score = null` ("Insufficient evidence") as designed.
3. **Code/script observation (`verify_quotes.py` and gzip responses):** `curation/verify_quotes.py` invokes `curl -sL -m 25 -A <UA> <url>` without `--compressed`. Most servers send uncompressed HTML when `Accept-Encoding` is absent, but Fastly/Cloudfront CDNs on `policy.pinterest.com` and `www.twitch.tv/p/en/legal/*` return raw gzip streams regardless. If the owner wishes to verify those domains in a future batch, adding `--compressed` to the `curl` invocation in `curation/verify_quotes.py` is a safe, standard HTTP flag (we did not modify `verify_quotes.py` in this branch).
4. **Catalog test updates (`RealCatalogTest.kt`):** Updated `RealCatalogTest.kt` `now` and date bounds to `2026-11-15` (matching the re-verification date), added all newly scored apps to `onlyFullyEvidencedAppsAreScored`, and added all newly unscored apps alongside `WhatsApp` in the unscored assertion list.
