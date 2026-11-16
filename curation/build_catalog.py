#!/usr/bin/env python3
"""Builds app/src/main/assets/catalog/real_catalog.json from machine-verified research.

Only evidence whose quote was verified (verification == "VERIFIED") can be used. Severity numbers,
traits and mitigation effectiveness below are CURATOR JUDGMENTS made from those verified claims; they
are not measurements and are unvalidated. A dimension is only assessed when verified evidence covers it;
otherwise it is omitted and the report shows "Insufficient evidence" instead of a guess.
Run: python3 curation/build_catalog.py
"""
import json, os, datetime
ROOT = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(ROOT, "..", "app/src/main/assets/catalog/real_catalog.json")
NOTE = ("Real app, researched from the cited sources on 2026-11-14 (each quote machine-checked against the page where the site allowed it). "
        "Severity, trait and mitigation numbers are prototype curator judgments, not measurements, and are unvalidated. "
        "Dimensions without verified evidence are left unassessed rather than guessed.")

def load(app):
    """Base research file plus any supplementary '<app>_*.verified.json' files, appended in name order
    (their evidence indexes continue after the base file's)."""
    d = json.load(open(os.path.join(ROOT, "research", f"{app}.verified.json")))
    for f in sorted(os.listdir(os.path.join(ROOT, "research"))):
        if f.startswith(app + "_") and f.endswith(".verified.json"):
            d["evidence"] += json.load(open(os.path.join(ROOT, "research", f)))["evidence"]
    return d

def ev_obj(pkg, prefix, i, e):
    pub = e["publishedAt"] if e["publishedAt"] not in ("undated", None, "") else None
    if pub and len(pub) == 7: pub = pub + "-01"   # month-level dates: first of month, never later than the real date
    o = {"id": f"{prefix}-{i}", "packageName": pkg, "claimType": e["claimType"], "claim": e["claim"], "sourceUrl": e["sourceUrl"],
         "sourceTitle": e["sourceTitle"], "publisher": e["publisher"], "sourceTier": e["sourceTier"], "checkedAt": e["checkedAt"],
         "status": e["status"], "isDemo": False, "quote": e["quote"]}
    # Incident-type claims always carry an incident status; a research file must not leave them NOT_APPLICABLE.
    if e["claimType"] in ("BREACH", "VULNERABILITY", "REGULATORY_ACTION", "ALLEGATION") and o["status"] == "NOT_APPLICABLE":
        o["status"] = "UNKNOWN"
    if pub: o["publishedAt"] = pub
    ev = e.get("eventDate")
    if ev and len(ev) == 7: ev = ev + "-01"
    if ev: o["eventDate"] = ev
    if e.get("affectedVersions"): o["affectedVersions"] = e["affectedVersions"]
    if e.get("response"): o["response"] = e["response"]
    return o

U13, T, O = "UNDER_13", "AGE_13_15", "AGE_16_17"
def dim(d, sev, ids, concern, remaining, action, mits=(), traits=()):
    return {"dimension": d, "baseSeverity": sev, "traits": list(traits), "evidenceIds": ids, "concern": concern,
            "remainingRisk": remaining, "parentAction": action, "mitigations": list(mits)}
def mit(prefix, n, d, ids, eff, state, text, ages=None):
    m = {"id": f"{prefix}-m{n}", "dimension": d, "evidenceIds": ids, "effectiveness": eff, "verificationState": state, "explanation": text}
    if ages: m["ageBands"] = ages
    return m
ON, REC = "APP_DEFAULT_ON", "RECOMMENDED_NOT_VERIFIED"

def build(app, pkg, prefix, display, developer, store, category, min_age, picks, dims_fn, themes=()):
    d = load(app)
    chosen, idmap = [], {}
    for i in picks:
        e = d["evidence"][i]
        assert e["verification"] == "VERIFIED", (app, i, e["verification"])
        idmap[i] = f"{prefix}-{i}"; chosen.append(ev_obj(pkg, prefix, i, e))
    ids = lambda *ix: [idmap[i] for i in ix]
    return {"identity": {"packageName": pkg, "developer": developer, "displayName": display, "storeUrl": store},
            "category": category, "minimumAge": min_age, "isDemo": False, "evidence": chosen,
            "dimensions": dims_fn(ids), "reviewThemes": [], "assessmentNote": NOTE}

apps = []

# ---- TikTok: all six dimensions covered. Minimum age 13 per Terms (evidence 4).
def tiktok(ids):
    p = "tiktok"
    return [
     dim("PRIVACY", 3.5, ids(0, 1, 2), "The Irish DPC found GDPR infringements concerning child users' data (2023) and fined TikTok EUR 345M; the U.S. DOJ announced a $400M settlement with TikTok and ByteDance in 2026 resolving COPPA litigation (with no determination of liability); the privacy policy says the service is not directed at under-13s.",
         "The DPC decision and DOJ settlement concern past practices and resolved litigation; current default settings on this device are not verified.", "Review the account's privacy settings together.", []),
     dim("SECURITY", 2.0, ids(3), "Microsoft reported one TikTok Android vulnerability (CVE-2022-28799) that the report says is fixed.",
         "This is a single source about one issue. No other advisories were collected; the absence of other reports is not proof of good security.", "Keep the app updated.", []),
     dim("STRANGER_CONTACT", 3.5, ids(5, 6), "Strangers can reach users through comments, duets and (for older teens) messages.",
         "Direct messaging and comment limits apply only to accounts under 16; older teens' defaults were not verified.", "Check who can comment and message on the account.",
         [mit(p, 1, "STRANGER_CONTACT", ids(5), 0.35, ON, "TikTok says accounts for teens under 16 do not have direct messaging.", [U13, T]),
          mit(p, 2, "STRANGER_CONTACT", ids(6), 0.1, ON, "TikTok says teens under 16 cannot change their comment permissions.", [U13, T])]),
     dim("CONTENT", 3.0, ids(11), "User-generated video and LIVE content.", "Only one content-policy source (LIVE restricted to 18+ when content is unsuitable for young people) was collected.", "Use the app's content controls and watch together at first.",
         [mit(p, 3, "CONTENT", ids(11), 0.15, ON, "Community Guidelines restrict LIVE sessions with unsuitable content to users 18 and older.")]),
     dim("SPENDING", 2.0, ids(9, 10), "Virtual Coins, virtual gifts and TikTok Shop purchases exist on the platform.", "The Virtual Items Policy is the ROW version; US and EEA wording was not checked.", "Keep payment methods off the device.",
         [mit(p, 4, "SPENDING", ids(9, 10), 0.4, ON, "TikTok's Virtual Items Policy restricts Coin purchases to 18+, and its youth safety page states teens cannot send or receive virtual gifts or buy or sell on TikTok Shop.")]),
     dim("ENGAGEMENT", 3.5, ids(7, 8), "Short-video feeds are designed for continued viewing.", "Default screen-time prompts can be bypassed unless managed through Family Pairing.", "Agree on a daily limit.",
         [mit(p, 5, "ENGAGEMENT", ids(8), 0.15, ON, "Push notifications are disabled overnight for teens (from 9pm for 13-15, 10pm for 16-17).", [T, O]),
          mit(p, 6, "ENGAGEMENT", ids(7), 0.15, ON, "Daily screen time is set by default to 60 minutes for teen accounts (ages 13-17).", [T, O])]),
    ]
apps.append(build("tiktok", "com.zhiliaoapp.musically", "tiktok", "TikTok", "TikTok Ltd.", "https://play.google.com/store/apps/details?id=com.zhiliaoapp.musically", "Video", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], tiktok))

# ---- Roblox: all six dimensions covered. No hard minimum age verified.
def roblox(ids):
    p = "roblox"
    return [
     dim("PRIVACY", 2.5, ids(0, 1, 15, 16), "Age checks can involve facial age estimation, and children interact on a large platform.", "Roblox's full privacy policy on en.help.roblox.com could not be fetched; only safety-center and newsroom privacy statements were verified.", "Read Roblox's privacy notice before an age check.",
         [mit(p, 1, "PRIVACY", ids(0), 0.15, ON, "Roblox says images and video used for facial age estimation are deleted immediately after processing."),
          mit(p, 9, "PRIVACY", ids(15, 16), 0.2, ON, "Roblox states ads to under-18s are nonpersonalized and COPPA-compliant for under-13s, and under-13 chat filters block personal information.", [U13, T, O])]),
     dim("SECURITY", 2.5, ids(13, 14), "A news report says a Roblox vendor (FNTech) was breached, exposing conference attendees' names, emails and IP addresses; the Nebraska Attorney General filed a lawsuit alleging deceptive safety practices.",
         "The breach concerned a vendor's systems, and the Nebraska AG action is an allegation in a complaint. No Roblox technical security advisory was found; absence of advisories is not proof of good security.", "Use a unique password and enable 2-step verification.", []),
     dim("STRANGER_CONTACT", 4.0, ids(2, 3, 4, 5, 17), "An open social platform where players can chat with others; state regulators (including the Nebraska and Alabama Attorneys General) raised child-safety concerns, resulting in a 2026 Alabama settlement requiring age verification and chat restrictions.", "Protections are age-based; settings for older teens and how well age checks hold up in practice were not independently verified.", "Review chat settings and who your child can talk to.",
         [mit(p, 2, "STRANGER_CONTACT", ids(2, 4), 0.25, ON, "Roblox says chat is disabled for users under 9 and age checks are required to chat.", [U13, T]),
          mit(p, 3, "STRANGER_CONTACT", ids(3, 17), 0.1, ON, "Roblox and the Alabama AG settlement state that adult users and users under 16 cannot chat unless identified as a trusted friend.", [U13, T]),
          mit(p, 4, "STRANGER_CONTACT", ids(4), 0.1, REC, "Parents can adjust chat settings for children until they turn 16.", [U13, T])]),
     dim("CONTENT", 3.5, ids(6, 7), "Most experiences are created by other users.", "Maturity labels and moderation reduce but do not remove exposure; moderation effectiveness was not evaluated.", "Choose experiences together and check maturity labels.",
         [mit(p, 5, "CONTENT", ids(6), 0.3, ON, "Under-9 users can by default only access Minimal or Mild content.", [U13]),
          mit(p, 6, "CONTENT", ids(7), 0.15, ON, "All games must follow Roblox's Community Standards and are moderated.")]),
     dim("SPENDING", 3.5, ids(8, 9), "Robux can be bought on Roblox and through retailers.", "Whether paid randomized items exist was not verified.", "Turn on monthly spend limits and notifications.",
         [mit(p, 7, "SPENDING", ids(9), 0.3, REC, "Roblox publishes a guide for setting spending notifications and monthly limits.")]),
     dim("ENGAGEMENT", 3.0, ids(10, 11), "Game sessions can be long and social.", "Screen-time limits are parent-set and only apply until the child turns 13.", "Set a daily screen-time limit in parental controls.",
         [mit(p, 8, "ENGAGEMENT", ids(10), 0.3, REC, "Parents can set daily screen-time limits after which the child cannot access Roblox until the next day.", [U13])]),
    ]
apps.append(build("roblox", "com.roblox.client", "roblox", "Roblox", "Roblox Corporation", "https://play.google.com/store/apps/details?id=com.roblox.client", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17], roblox))

# ---- Instagram: SECURITY from the 2026 account-takeover disclosure (news report of Meta's filing) + Security Check-Up. Minimum age 13 per official FAQ (evidence 0).
def instagram(ids):
    p = "instagram"
    return [
     dim("SECURITY", 3.5, ids(15, 16, 17), "Meta told the Maine Attorney General that a bug in its High Touch Support account-recovery tool let attackers take over Instagram accounts; 20,225 people were potentially affected (reported June 2026).",
         "The incident sources are news reports relaying Meta's disclosure; the final resolution was not verified. The absence of other incidents is not proof of good security.", "Turn on two-factor authentication and complete Instagram's Security Check-Up.",
         [mit(p, 9, "SECURITY", ids(17), 0.1, REC, "Instagram offers a Security Check-Up tool for reviewing and increasing account security.")]),
     dim("PRIVACY", 3.5, ids(2, 3, 10), "The Irish DPC fined Meta EUR 405M over public disclosure of children's contact details on business accounts and public-by-default children's accounts (decision 2022); age-change attempts from under 18 to 18+ require verification via ID, video selfie, or mutual friends.",
         "The fine concerns past practice; the appeal status was not verified.", "Check the account is set to private.",
         [mit(p, 1, "PRIVACY", ids(4), 0.3, ON, "Teen Accounts are private by default and require teens to accept new followers.", [T, O])]),
     dim("STRANGER_CONTACT", 3.5, ids(4, 5, 6, 7, 8), "Strangers can try to follow, message and tag users.", "Defaults apply to Teen Accounts; whether a given account has been set up as one was not verified on this device.", "Confirm the account is a Teen Account and supervision is on.",
         [mit(p, 2, "STRANGER_CONTACT", ids(5, 8), 0.3, ON, "Teens can only be messaged by people they follow or are connected to, and adults cannot start private chats with unconnected teens.", [T, O]),
          mit(p, 3, "STRANGER_CONTACT", ids(6), 0.1, ON, "Teens can only be tagged or mentioned by people they follow.", [T, O]),
          mit(p, 4, "STRANGER_CONTACT", ids(7), 0.1, ON, "Under-16 teens need a parent's permission to loosen built-in protections.", [T])]),
     dim("CONTENT", 3.0, ids(9, 11), "Feeds can surface sensitive content.", "Filtering is automated and imperfect.", "Review sensitive-content settings together.",
         [mit(p, 5, "CONTENT", ids(9, 11), 0.3, ON, "Teens are placed in the most restrictive sensitive-content setting and cannot opt out without parental permission.", [T, O])]),
     dim("SPENDING", 2.5, ids(12), "Advertising reaches teens.", "Only the ad-targeting restriction was verified.", "Review ad settings.",
         [mit(p, 6, "SPENDING", ids(12), 0.2, ON, "From February 2023 advertisers could only use age and location to reach teens.", [T, O])]),
     dim("ENGAGEMENT", 3.5, ids(13, 14), "Feeds are designed for repeated use.", "Teens can dismiss the reminders.", "Agree on a daily time limit.",
         [mit(p, 7, "ENGAGEMENT", ids(13), 0.15, ON, "Sleep mode mutes teen notifications from 10 PM to 7 AM.", [T, O]),
          mit(p, 8, "ENGAGEMENT", ids(14), 0.1, ON, "Teens get a notification to leave the app after 60 minutes each day.", [T, O])]),
    ]
apps.append(build("instagram", "com.instagram.android", "instagram", "Instagram", "Meta Platforms, Inc.", "https://play.google.com/store/apps/details?id=com.instagram.android", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17], instagram))

# ---- Discord: ENGAGEMENT rests on statements of intent plus a reporting feature; no control was verified.
def discord(ids):
    p = "discord"
    return [
     dim("PRIVACY", 3.0, ids(0, 1, 2), "Collects device information and may require extra information to verify age.", "Retention and sharing practices were not assessed.", "Review what age verification requires before starting it.", []),
     dim("SECURITY", 3.5, ids(3, 4), "Discord says about 70,000 users may have had government-ID photos exposed after a breach at a customer-service vendor (5CA).",
         "Discord's page states the investigation was continuing; the final outcome was not verified.", "If the child submitted an ID, watch for misuse.", []),
     dim("STRANGER_CONTACT", 3.5, ids(5, 6, 7), "Direct messages and servers connect users with people they may not know.", "Teen defaults depend on the account's age being confirmed as under 18.", "Review who can message the child and join the same servers.",
         [mit(p, 1, "STRANGER_CONTACT", ids(5, 6), 0.35, ON, "Safety features start on, and users not confirmed as adults cannot change them."),
          mit(p, 2, "STRANGER_CONTACT", ids(7), 0.1, ON, "Friend-request warnings appear for requests from people users may not know.")]),
     dim("CONTENT", 3.0, ids(10, 11, 12), "Servers can host sensitive content.", "Filters are automated and imperfect.", "Keep sensitive-content filters on.",
         [mit(p, 3, "CONTENT", ids(10, 12), 0.25, ON, "Sensitive content is blurred by default; adults must confirm age to unblur."),
          mit(p, 4, "CONTENT", ids(11), 0.15, ON, "Under-18 users are prevented from accessing age-restricted spaces.", [T, O, U13])]),
     dim("SPENDING", 2.0, ids(13, 18, 19), "Basic functionality is free, while paid Nitro memberships and Shop items are offered.", "Family Center reports purchases after the fact rather than blocking them in advance.", "Do not store a payment method on the child's account and check Family Center purchase totals.",
         [mit(p, 5, "SPENDING", ids(18), 0.15, REC, "Family Center shows linked guardians all purchases made in the last week, including Shop and Nitro subscriptions.")]),
     dim("ENGAGEMENT", 3.0, ids(15, 16, 17), "Always-on chat and voice. Discord says it is still considering time-management and screen-time approaches for teens, and Family Center shows guardians a teen's total call minutes.",
         "No verified time-limit or quiet-hours feature was found; Family Center reports call minutes but does not limit them.", "Agree family rules about time; use Family Center to see call minutes.", []),
    ]
apps.append(build("discord", "com.discord", "discord", "Discord", "Discord Inc.", "https://play.google.com/store/apps/details?id=com.discord", "Messaging", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19], discord))

# ---- Duolingo: no hard minimum age stated by Duolingo itself. ENGAGEMENT rests on one blog post about streaks.
def duolingo(ids):
    p = "duolingo"
    return [
     dim("PRIVACY", 2.5, ids(0, 1, 2), "Profiles are public by default; children's data is collected under COPPA for internal operations only.", "Only the privacy policy was collected; practices for older teens were not assessed.", "Make the profile private.",
         [mit(p, 1, "PRIVACY", ids(0, 1), 0.2, ON, "Child users may sign up with a username not tied to their real name; data from under-13s is collected solely for internal operations.", [U13])]),
     dim("SECURITY", 3.0, ids(9, 10), "A news report says about 2.6 million user records were scraped from public profiles through an exposed API (2023).",
         "The report says the API was still open at publication; whether it was later closed was not verified. Sources are news reports, not Duolingo or a regulator.", "Use a unique password.", []),
     dim("STRANGER_CONTACT", 2.5, ids(2, 3, 4, 5), "Public profiles, leaderboards and follows make users visible to others.", "Protections described are for child users; their precise age scope was not reconciled with the help center.", "Keep the profile private and review who follows the child.",
         [mit(p, 2, "STRANGER_CONTACT", ids(3), 0.3, ON, "Child users can be found only by exact username or referral link.", [U13]),
          mit(p, 3, "STRANGER_CONTACT", ids(4), 0.2, ON, "Child users are shown under a random fake name on leaderboards.", [U13])],
         traits=["PUBLIC_PROFILE_DEFAULT"]),
     dim("CONTENT", 2.0, ids(6), "Limited user-generated content.", "Only a community-guidelines statement was collected.", "Review community features together.", []),
     dim("SPENDING", 3.0, ids(7, 8), "Subscriptions auto-renew and gems can be bought with real money.", "Practices for purchases by minors were not found.", "Do not store a card; check subscriptions regularly.", []),
     dim("ENGAGEMENT", 3.5, ids(12, 13, 14, 15), "Duolingo describes streaks as a number meant to hold learners accountable to practicing every day, taps into loss aversion as streaks grow, and offers Streak Freezes to protect a streak.",
         "No verified source on turning reminders off or on parental time limits was found.", "Talk about streak pressure and agree a daily time budget.", []),
    ]
apps.append(build("duolingo", "com.duolingo", "duolingo", "Duolingo", "Duolingo, Inc.", "https://play.google.com/store/apps/details?id=com.duolingo", "Education", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15], duolingo))

# ---- WhatsApp: 10 claims verified from whatsapp.com/legal, whatsapp.com/security/advisories, and DPC. Help center (faq.whatsapp.com) is JS-only, so STRANGER_CONTACT, SPENDING and ENGAGEMENT remain unassessed (unscored).
def whatsapp(ids):
    return [
     dim("PRIVACY", 3.0, ids(2, 3, 4, 8), "Requires a mobile phone number to create an account, collects service and diagnostic activity information, and was fined EUR 225M by the Irish DPC (2021) concerning transparency.",
         "Messages are not retained in the ordinary course of providing the service, but metadata and activity collection apply.", "Review privacy settings together.",
         [mit("whatsapp", 1, "PRIVACY", ids(4), 0.15, ON, "WhatsApp states it does not retain user messages in the ordinary course of providing its services.")]),
     dim("SECURITY", 2.5, ids(5, 6, 7), "WhatsApp publishes official security advisories (such as 2025 advisories for iOS, Mac and Windows clients) with fixed-version thresholds.",
         "Advisories show vulnerabilities are discovered and patched, not that no vulnerabilities exist.", "Keep WhatsApp updated to the latest version.", []),
     dim("CONTENT", 2.5, ids(9), "WhatsApp states it may take action against accounts that violate its Terms or policies.",
         "Only the terms-enforcement clause was verified; help-center moderation details could not be fetched.", "Discuss what to do if someone sends unwanted content.", []),
    ]
apps.append(build("whatsapp", "com.whatsapp", "whatsapp", "WhatsApp", "WhatsApp LLC", "https://play.google.com/store/apps/details?id=com.whatsapp", "Messaging", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9], whatsapp))

# ---- YouTube: all six dimensions covered from official Google/YouTube documentation. Minimum age 13 for standard use (supervised accounts available under 13).
def youtube(ids):
    p = "youtube"
    return [
     dim("PRIVACY", 3.0, ids(1, 2), "Google collects activity information and may show personalized ads on YouTube depending on settings; personalized ads are prohibited for under-13 supervised accounts and on content set as made for kids.",
         "Teens on standard accounts may still see personalized ads unless turned off in Google ad settings.", "Review ad personalization and activity controls in the linked Google Account.",
         [mit(p, 1, "PRIVACY", ids(2), 0.3, ON, "YouTube prohibits personalized ads, remarketing, and personalized targeting for under-13 supervised accounts and on content set as made for kids.", [U13])]),
     dim("SECURITY", 2.0, ids(3), "Google states it uses encryption in transit and provides Safe Browsing, Security Checkup, and 2-Step Verification to protect accounts.",
         "No YouTube Android client vulnerability advisories were collected; absence of reported incidents does not prove absence of vulnerabilities.", "Turn on 2-Step Verification on the Google Account.",
         [mit(p, 2, "SECURITY", ids(3), 0.15, REC, "Google offers 2-Step Verification and Security Checkup to protect accounts.")]),
     dim("STRANGER_CONTACT", 2.5, ids(4, 5, 6), "Public comments and live chat exist on videos; supervised kid accounts cannot write comments, and comments are turned off on made-for-kids content.",
         "Standard teen accounts can read and post comments and interact on channels.", "Use a supervised account for under-13s and review comment moderation and blocking tools with teens.",
         [mit(p, 3, "STRANGER_CONTACT", ids(4, 5), 0.35, ON, "Kids on supervised accounts cannot write comments, and readable comments use stricter filters and have third-party links removed.", [U13]),
          mit(p, 4, "STRANGER_CONTACT", ids(6), 0.1, REC, "Users can block accounts, report harassment, and moderate channel comments.")]),
     dim("CONTENT", 3.5, ids(7, 8), "User-uploaded video library includes mature material alongside general content.",
         "Automated filters and Restricted Mode do not catch every unsuitable video.", "Use a supervised account with an age-appropriate content setting or enable Restricted Mode.",
         [mit(p, 5, "CONTENT", ids(7), 0.25, ON, "Age-restricted videos are not viewable to users under 18 or signed out.", [U13, T, O]),
          mit(p, 6, "CONTENT", ids(8), 0.2, REC, "Parents can set up a supervised kid account with a chosen content level setting that limits accessible videos.", [U13])]),
     dim("SPENDING", 2.5, ids(9), "Viewers can buy non-refundable Super Chat, Super Stickers, and Super Thanks, billed through Google Play on Android.",
         "Purchase availability depends on account age and Google Play payment authentication.", "Require authentication for all Google Play purchases and do not save payment methods on a child's account.", []),
     dim("ENGAGEMENT", 3.5, ids(10, 11, 12), "Video recommendations, Shorts, and Autoplay encourage extended viewing sessions.",
         "Teens on standard accounts can dismiss break or bedtime reminders and re-enable Autoplay.", "Keep Autoplay off and use Family Center or device limits to cap daily watch time.",
         [mit(p, 7, "ENGAGEMENT", ids(10, 11), 0.2, ON, "Take a break and bedtime reminders are turned on by default for users aged 13-17.", [T, O]),
          mit(p, 8, "ENGAGEMENT", ids(12), 0.15, ON, "Autoplay is turned off by default for users aged 13-17.", [T, O]),
          mit(p, 9, "ENGAGEMENT", ids(12), 0.2, REC, "Parents can disable Autoplay on supervised accounts so the child cannot turn it on.", [U13])],
         traits=["AUTOPLAY_INFINITE_FEED"]),
    ]
apps.append(build("youtube", "com.google.android.youtube", "youtube", "YouTube", "Google LLC", "https://play.google.com/store/apps/details?id=com.google.android.youtube", "Video", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], youtube))

# ---- YouTube Kids: all six dimensions covered from official YouTube Kids Privacy Notice and Help Center. Designed for children; no hard minimum age.
def youtube_kids(ids):
    p = "youtubekids"
    return [
     dim("PRIVACY", 2.0, ids(1, 2, 3), "Collects device info, IP address, unique identifiers, and watch/search activity to recommend videos and cap contextual ads; does not collect name, address, or contact details from the child.",
         "Watch and search history are used for in-app recommendations unless paused or cleared by a parent.", "Pause or clear watch and search history in parental settings if you prefer non-recommended browsing.",
         [mit(p, 1, "PRIVACY", ids(1, 3), 0.3, ON, "YouTube Kids does not collect name or contact info from the child and prohibits interest-based advertising and remarketing."),
          mit(p, 2, "PRIVACY", ids(2), 0.1, ON, "Voice search audio is processed briefly to run the search and immediately deleted.")]),
     dim("SECURITY", 2.0, ids(4), "Google states it uses encryption in transit and provides 2-Step Verification and Security Checkup to protect parent Google Accounts.",
         "No YouTube Kids Android vulnerability advisories were collected; absence of reported incidents does not prove absence of vulnerabilities.", "Set a custom parental passcode in the app and protect the parent Google Account with 2-Step Verification.",
         [mit(p, 3, "SECURITY", ids(4), 0.15, REC, "Google offers 2-Step Verification and Security Checkup for linked parent accounts.")]),
     dim("STRANGER_CONTACT", 1.0, ids(5), "The app does not allow children to share personal information with third parties or make it publicly available.",
         "Only the Privacy Notice statement was verified.", "Keep children in YouTube Kids rather than an unsupervised account if you want to avoid public social features.",
         [mit(p, 4, "STRANGER_CONTACT", ids(5), 0.35, ON, "YouTube Kids does not allow children to share personal information with third parties or make it publicly available.")]),
     dim("CONTENT", 2.5, ids(0, 6, 7), "Curated and filtered video library for children; automated filters can still miss unsuitable videos when search is open.",
         "Broad content modes rely on automated filtering unless the parent turns off Search or uses Approved content only.", "Choose the age-appropriate content mode, turn off Search, or enable Approved content only.",
         [mit(p, 5, "CONTENT", ids(6), 0.35, REC, "In Approved content only mode, a child can only watch videos, channels, and collections handpicked by the parent and cannot search."),
          mit(p, 6, "CONTENT", ids(7), 0.2, REC, "Turning off Search restricts the child to videos and channels verified by YouTube Kids.")]),
     dim("SPENDING", 2.0, ids(8, 9), "Shows limited Paid Ads marked as Ad or Sponsored, and user-uploaded videos may feature commercial products or brands that are not marked as Paid Ads.",
         "Children can still see commercial themes in user-uploaded videos even though Paid Ads have no click-through links or purchase flows.", "Talk with your child about videos that showcase toys or products.",
         [mit(p, 7, "SPENDING", ids(8), 0.3, ON, "Paid Ads are reviewed for family-friendly compliance and do not include click-throughs to websites or product purchase flows.")]),
     dim("ENGAGEMENT", 2.5, ids(10, 11), "Recommended videos and autoplay can extend viewing sessions for young children.",
         "The built-in timer and autoplay disable switch must be turned on by a parent.", "Use the built-in session timer and turn off Autoplay in parental settings.",
         [mit(p, 8, "ENGAGEMENT", ids(10), 0.3, REC, "The built-in timer lets parents set a session limit and locks the app when time is up."),
          mit(p, 9, "ENGAGEMENT", ids(11), 0.2, REC, "Parents can disable Autoplay so the child cannot turn it back on.")]),
    ]
apps.append(build("youtube_kids", "com.google.android.apps.youtube.kids", "youtubekids", "YouTube Kids", "Google LLC", "https://play.google.com/store/apps/details?id=com.google.android.apps.youtube.kids", "Video", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], youtube_kids))

# ---- Snapchat: all six dimensions covered from official Snap Inc. privacy, safety, and paid features policies. Minimum age 13.
def snapchat(ids):
    p = "snapchat"
    return [
     dim("PRIVACY", 3.0, ids(1, 2, 3), "Snap serves personalized ads (with category and targeting restrictions for teens); direct Snaps and Chats delete by default, and Snap Map location sharing is off by default.",
         "Users who opt into Snap Map share precise location with selected friends, and recipients can always screenshot or save Snaps.", "Check Snap Map location-sharing settings together and keep Ghost Mode on unless sharing with trusted family.",
         [mit(p, 1, "PRIVACY", ids(1), 0.25, ON, "Location sharing on the Snap Map is off by default for all users and cannot be shared with non-friends."),
          mit(p, 2, "PRIVACY", ids(2), 0.15, ON, "Additional content and targeting restrictions apply to ads shown to teens.", [T, O]),
          mit(p, 3, "PRIVACY", ids(3), 0.15, ON, "Direct Snaps and Chats delete by default and are not scanned to personalize recommendations or show ads.")],
         traits=["LOCATION_SHARING"]),
     dim("SECURITY", 2.0, ids(4), "Snapchat offers two-factor authentication (via authenticator app or SMS) and device session management to protect accounts.",
         "Only developer security guidance was collected; no independent security advisories or vulnerability disclosures were verified.", "Turn on two-factor authentication using an authenticator app and review linked devices.",
         [mit(p, 4, "SECURITY", ids(4), 0.15, REC, "Users can enable two-factor authentication and manage active device sessions.")]),
     dim("STRANGER_CONTACT", 3.0, ids(5, 6), "Ephemeral photo, video, and chat platform; teen accounts are private by default and can only message mutually accepted friends or saved phone contacts.",
         "Family Centre shows who a teen has chatted with in the past 7 days and their friend list, but intentionally does not show message contents.", "Enroll in Family Centre to review new friends and recent chat partners with your teen.",
         [mit(p, 5, "STRANGER_CONTACT", ids(5), 0.3, ON, "Teen accounts are private by default and restrict communication to mutually accepted friends or saved device contacts.", [T, O]),
          mit(p, 6, "STRANGER_CONTACT", ids(6), 0.2, REC, "Family Centre lets parents view their teen's complete friend list and who they have chatted with over the past 7 days.", [T, O])]),
     dim("CONTENT", 3.0, ids(7, 8), "Includes public Stories, Spotlight short-form videos, and the My AI chatbot.",
         "Automated and human review filters public content for teens, but parents must enroll in Family Centre to enforce the strictest sensitive-content setting or disable My AI.", "Use Family Centre to restrict sensitive content in Stories and Spotlight and disable My AI if desired.",
         [mit(p, 7, "CONTENT", ids(7), 0.2, ON, "Snapchat uses human review and machine learning to keep age-inappropriate public content out of teen recommendations.", [T, O]),
          mit(p, 8, "CONTENT", ids(8), 0.25, REC, "Family Centre allows parents to limit sensitive content in Stories and Spotlight to the strictest setting and disable My AI.", [T, O])]),
     dim("SPENDING", 2.5, ids(9), "Offers auto-renewing Paid Subscriptions (Snapchat+) and immediate one-time paid features such as Snapstreak Restore, which cannot be cancelled once purchased.",
         "Snapstreak Restore monetizes the loss of a daily messaging streak and is non-cancellable upon purchase.", "Require parental approval for app-store purchases and avoid linking a payment card to a teen's Snapchat account.", []),
     dim("ENGAGEMENT", 3.5, ids(9, 10, 11), "Snapstreaks (including paid Snapstreak Restores) and Spotlight short-form video feeds encourage daily habitual return.",
         "Family Centre reports average daily time spent across features over the past week rather than enforcing a hard daily lock.", "Review weekly screen-time breakdowns in Family Centre and talk about healthy boundaries around Snapstreaks.",
         [mit(p, 9, "ENGAGEMENT", ids(10), 0.15, REC, "Family Centre shows parents their teen's average daily time spent on Snapchat with a breakdown by feature.", [T, O]),
          mit(p, 10, "ENGAGEMENT", ids(11), 0.1, ON, "Teen accounts do not see public favourite counts on their Stories or Spotlight posts.", [T, O])],
         traits=["AUTOPLAY_INFINITE_FEED"]),
    ]
apps.append(build("snapchat", "com.snapchat.android", "snapchat", "Snapchat", "Snap Inc", "https://play.google.com/store/apps/details?id=com.snapchat.android", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], snapchat))

# ---- Spotify: all six dimensions covered from official Spotify US legal, parental guide, and support docs. Minimum age 13 (with managed accounts available for under-13s).
def spotify(ids):
    p = "spotify"
    return [
     dim("PRIVACY", 2.5, ids(1, 2, 3), "Processes personal data for tailored advertising on standard accounts unless opted out; under-18 accounts hide listening activity by default, and under-13 managed accounts exclude targeted ads.",
         "Standard teen accounts can still receive tailored ads unless Tailored Ads is switched off in privacy settings.", "Turn off Tailored Ads in account privacy settings and use a Managed Account for under-13 listeners.",
         [mit(p, 1, "PRIVACY", ids(2), 0.3, ON, "Managed accounts for under-13s are ad-free on Premium Family or limited to informational Spotify feature ads with no purchase links on Free.", [U13]),
          mit(p, 2, "PRIVACY", ids(3), 0.2, ON, "Sharing listening activity and recently played artists on public profiles is off by default for users under 18.", [U13, T, O])]),
     dim("SECURITY", 2.0, ids(4), "Spotify states it uses pseudonymization, encryption, access controls, and retention policies to protect personal data.",
         "Only developer policy statements were verified; no independent vulnerability advisories were collected.", "Use a unique password and use Sign out everywhere if a shared device was used.", []),
     dim("STRANGER_CONTACT", 2.0, ids(5, 6, 7), "Primarily an audio streaming app; Spotify's messaging feature is restricted to users 16+, follower lists are off by default under 18, and under-13 managed accounts are private and non-searchable.",
         "Older teens (16-17) can access Spotify's messaging feature and public playlists.", "Use a Managed Account for under-13s and review Privacy and Social toggles with teens.",
         [mit(p, 3, "STRANGER_CONTACT", ids(5), 0.25, ON, "Spotify's messaging feature is only available to users aged 16 and over.", [U13, T]),
          mit(p, 4, "STRANGER_CONTACT", ids(6), 0.35, ON, "Managed accounts for under-13 listeners have private, non-searchable profiles and cannot discover other users or join Jam and Blend.", [U13]),
          mit(p, 5, "STRANGER_CONTACT", ids(7), 0.15, ON, "Follower and following lists on profiles are off by default for users younger than 18.", [U13, T, O])]),
     dim("CONTENT", 3.0, ids(8, 9), "Catalog includes music with explicit lyrics, unrated podcasts, audiobooks, and 18+ music videos alongside family-friendly music.",
         "Explicit tags depend on information provided by rights-holders; podcasts and audiobooks are excluded on under-13 managed accounts.", "Use a Managed Account for under-13s or disable Explicit Content in Family plan / parental settings.",
         [mit(p, 6, "CONTENT", ids(9), 0.35, ON, "Managed accounts automatically disable explicit content, Videos/Canvas, audiobooks, and podcasts by default.", [U13]),
          mit(p, 7, "CONTENT", ids(9), 0.25, REC, "Parents and Family plan managers can switch off explicit content and block specific artists or tracks.", [T, O])]),
     dim("SPENDING", 1.5, ids(1, 10), "Subscription streaming service with optional audiobook hour top-ups; on Premium Family, only the plan manager pays for the plan or buys extra audiobook hours.",
         "Free-tier managed accounts only hear informational ads about Spotify features with no direct purchase links.", "Keep children on member or managed accounts rather than the plan manager account.",
         [mit(p, 8, "SPENDING", ids(10), 0.25, ON, "Only the Premium Family plan manager can sign up, pay for the plan, or purchase extra audiobook listening hours.")]),
     dim("ENGAGEMENT", 2.0, ids(11), "Autoplay continuously plays similar songs after an album or playlist ends unless turned off in Playback settings.",
         "Audio background listening carries lower screen-capture pressure than short-form video feeds, and Autoplay can be toggled off.", "Switch off Autoplay in Playback settings if continuous playback keeps your child up at night.",
         [mit(p, 9, "ENGAGEMENT", ids(11), 0.15, REC, "Users can switch Autoplay off in Playback settings.")]),
    ]
apps.append(build("spotify", "com.spotify.music", "spotify", "Spotify", "Spotify AB", "https://play.google.com/store/apps/details?id=com.spotify.music", "Music & Audio", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], spotify))

# ---- Netflix: all six dimensions covered from official Netflix Privacy Statement and Help Center. Subscribers must be 18+, but minors of all ages can use parent-managed profiles (including Netflix Kids).
def netflix(ids):
    p = "netflix"
    return [
     dim("PRIVACY", 2.0, ids(1, 2), "Collects profile and viewing history data; Netflix does not engage in behavioral advertising on Kids profiles, and Kids profiles cannot have an email address added or access account settings.",
         "Non-Kids profiles on ad-supported plans may still be subject to behavioral advertising unless opted out.", "Use a Netflix Kids profile for younger children and review Advertising Choices on standard profiles.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.3, ON, "Netflix does not engage in behavioral advertising on Kids profiles and blocks Kids profiles from adding an email address or opening account settings.", [U13])]),
     dim("SECURITY", 2.0, ids(3, 4), "Provides device session management (Sign out of all or specific devices), 4-digit Profile Lock PINs, and a responsible disclosure / bug bounty program.",
         "Profile Lock PINs are optional and must be configured by the account owner.", "Set a 4-digit Profile Lock PIN on adult profiles and review active devices on the Manage Access & Devices page.",
         [mit(p, 2, "SECURITY", ids(3), 0.1, REC, "Account owners can remotely sign out of all or specific unrecognized devices."),
          mit(p, 3, "SECURITY", ids(4), 0.2, REC, "Account owners can lock individual profiles with a 4-digit Profile Lock PIN.")]),
     dim("STRANGER_CONTACT", 1.5, ids(5), "Video streaming and mobile games platform without open user messaging; public game handles appear on leaderboards in participating Netflix games, and game handles are disabled on Kids profiles.",
         "Standard profiles used by teens can still create a public game handle visible on game leaderboards.", "Use a Kids profile for under-13s and choose a non-identifying game handle on teen profiles.",
         [mit(p, 4, "STRANGER_CONTACT", ids(5), 0.3, ON, "Netflix game handles are not available in Kids profiles.", [U13])]),
     dim("CONTENT", 3.0, ids(2, 6, 7), "Catalog spans kids programming through TV-MA / R-rated mature series, movies, and M-rated mobile games.",
         "Children can switch to an unrestricted adult profile unless Profile Lock PINs and 'Require PIN to add new profiles' are enabled.", "Create a Kids or maturity-restricted profile for your child, lock adult profiles with a PIN, and check 'Require PIN to add new profiles'.",
         [mit(p, 5, "CONTENT", ids(2), 0.3, REC, "The Netflix Kids experience plays only shows, movies, and games selected for kids.", [U13]),
          mit(p, 6, "CONTENT", ids(6, 7), 0.2, REC, "Parents can set per-profile maturity rating caps, block specific titles, and require a PIN to add new profiles.")]),
     dim("SPENDING", 1.0, ids(0, 8), "Paid subscription service (18+ to subscribe); included Netflix mobile games have no ads, no extra fees, and no in-app purchases.",
         "Only the Netflix Help Center statement on mobile games and subscription age was verified.", "Keep account credentials private so children cannot alter the subscription plan.",
         [mit(p, 7, "SPENDING", ids(8), 0.35, ON, "Netflix mobile games include no ads, no extra fees, and no in-app purchases.")]),
     dim("ENGAGEMENT", 2.5, ids(9, 10), "Autoplay Next Episode and Autoplay Previews encourage continuous back-to-back episode viewing.",
         "Both autoplay settings can be turned off per profile in Manage Profiles.", "Turn off Autoplay Next Episode and Autoplay Previews on your child's profile.",
         [mit(p, 8, "ENGAGEMENT", ids(9, 10), 0.25, REC, "Parents can turn off Autoplay Next Episode and Autoplay Previews for each profile.")]),
    ]
apps.append(build("netflix", "com.netflix.mediaclient", "netflix", "Netflix", "Netflix, Inc.", "https://play.google.com/store/apps/details?id=com.netflix.mediaclient", "Video", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10], netflix))

# ---- Clash Royale: all six dimensions covered from official Supercell Parent's Guide, Privacy Policy, and Safe and Fair Play Policy. No general age limit; Young Player mode applies under 16.
def clash_royale(ids):
    p = "clashroyale"
    return [
     dim("PRIVACY", 2.0, ids(1, 2), "Limits data processing to internal operations for players under 16 and does not serve personalized ads or share young players' personal data for marketing.",
         "Players who enter an age of 16+ are subject to standard analytics and personalized advertising unless they opt out.", "Make sure your child enters their real age when first launching the game so Young Player privacy protections apply.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.35, ON, "For players under 16, Supercell limits data processing to internal operations and does not serve personalized ads or offers.", [U13, T])]),
     dim("SECURITY", 2.0, ids(3), "Supercell ID authenticates logins with two-step email verification codes rather than reusable passwords, and offers Account Protection.",
         "Only Supercell's Parent's Guide was verified for account security; no independent vulnerability advisories were collected.", "Link the game to a parent-controlled Supercell ID email and enable Account Protection.",
         [mit(p, 2, "SECURITY", ids(3), 0.15, REC, "Parents can set up a Supercell ID with two-step email verification codes using a parent-controlled email address.")]),
     dim("STRANGER_CONTACT", 2.5, ids(4, 5), "Players can join player-created Clans with group text chat; Young Players are restricted to Family Friendly Teams with stricter personal-info and link filtering.",
         "Clan chat is still multi-player group chat if a child joins an open Clan.", "Ensure your child's age is set accurately so they are restricted to Family Friendly Clans, or agree on a private family/friends Clan.",
         [mit(p, 3, "STRANGER_CONTACT", ids(5), 0.3, ON, "Young Players can only join Family Friendly Teams that filter personal information and external links.", [U13, T])]),
     dim("CONTENT", 2.0, ids(6, 7), "Fantasy strategy card battle game; user-submitted text in Clan chat, player names, and Clan descriptions is checked by an always-on word filter and human moderation.",
         "Automated chat filters can miss novel phrasing in Clan chat.", "Show your child how to tap a chat message and select Report if someone is disruptive.",
         [mit(p, 4, "CONTENT", ids(6), 0.25, ON, "An automated word filter is enabled by default across all chat, player names, team names, and descriptions.")]),
     dim("SPENDING", 3.5, ids(8, 9), "Free-to-play game with non-refundable real-money in-app purchases ranging from $0.99 to $99.99 (plus taxes) to speed up progress, buy cosmetics, or acquire resources.",
         "Progression speed-ups and high-tier bundles ($99.99) create commercial pressure during competitive play.", "Require parental approval for all Google Play purchases and do not store unguarded payment methods on the device.", []),
     dim("ENGAGEMENT", 3.0, ids(10, 11), "Special events, limited-time challenges with unique rewards, and ID Rewards missions encourage frequent return play.",
         "Built-in daily timers are not provided inside the app; Supercell offers support-assisted temporary account self-exclusion on parental request.", "Use Android Family Link daily time limits, or contact Supercell Support if you want a temporary self-exclusion break.",
         [mit(p, 5, "ENGAGEMENT", ids(11), 0.1, REC, "Parents can request a temporary self-exclusion account suspension from Supercell Support while preserving game progress.")]),
    ]
apps.append(build("clash_royale", "com.supercell.clashroyale", "clashroyale", "Clash Royale", "Supercell", "https://play.google.com/store/apps/details?id=com.supercell.clashroyale", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], clash_royale))

# ---- Minecraft: all six dimensions covered from official Minecraft, Xbox Family Hub, and Microsoft Privacy Statement docs. Designed for all ages with Microsoft Child Accounts under 16.
def minecraft(ids):
    p = "minecraft"
    return [
     dim("PRIVACY", 2.0, ids(1, 2), "Microsoft's Privacy Statement governs Minecraft Services, requiring parental consent for under-13 Microsoft accounts and prohibiting personalized advertising for accounts under 18.",
         "Multiplayer servers operated by third parties may have their own data practices if a child joins non-official servers.", "Create a child Microsoft account in your Microsoft family group so under-18 ad restrictions and parental consent controls apply.",
         [mit(p, 1, "PRIVACY", ids(1), 0.2, ON, "Users under 13 require parental or guardian consent or authorization when creating a Microsoft account.", [U13]),
          mit(p, 2, "PRIVACY", ids(2), 0.3, ON, "Microsoft does not deliver personalized advertising to accounts whose birthdate identifies the user as under 18.", [U13, T, O])]),
     dim("SECURITY", 2.0, ids(3), "Uses Microsoft account authentication and Microsoft security infrastructure, with parental controls locked to the associated adult Microsoft account.",
         "Only developer documentation was verified; no Minecraft Bedrock Android client vulnerability advisories were collected.", "Keep Minecraft updated to the latest release and protect the parent Microsoft account with two-step verification.", []),
     dim("STRANGER_CONTACT", 3.0, ids(0, 4, 5), "Supports online multiplayer Realms, servers, clubs, and voice/text chat; child accounts (<16 in US/EU) have online multiplayer and chat settings controlled by the parent account.",
         "If a parent sets 'Others can communicate with voice, text, or invites' to Everyone, the child can chat with strangers on multiplayer servers.", "In account.xbox.com/settings, set 'Others can communicate with voice, text, or invites' to Friends or Block for your child's account.",
         [mit(p, 3, "STRANGER_CONTACT", ids(0, 4), 0.35, REC, "Parents control whether a child account (<16) can join multiplayer games, add friends, or communicate with Everyone, Friends, or Block."),
          mit(p, 4, "STRANGER_CONTACT", ids(5), 0.15, ON, "Players can mute all messages from any player or report abusive chat messages to moderators from the pause menu.")]),
     dim("CONTENT", 2.5, ids(6, 7), "Block-building sandbox game with Community Standards prohibiting hate speech, harassment, and sexual solicitation; user-created worlds in Realms and multiplayer servers are not pre-screened.",
         "Mojang notes it is technically impossible to pre-screen all user-built creations inside private Realms or servers.", "Play in single-player or family-only Realms with younger children and review any multiplayer servers before allowing access.",
         [mit(p, 5, "CONTENT", ids(6), 0.2, ON, "Minecraft enforces Community Standards with zero tolerance for hate speech, sexual solicitation, bullying, and threats.")]),
     dim("SPENDING", 2.5, ids(8, 9), "Paid base game that also offers optional paid subscriptions (Minecraft Realms) and downloadable Marketplace content.",
         "Marketplace add-ons and Realms subscriptions cost extra beyond the initial game purchase.", "Enable 'Ask a Parent' purchase approval on your child's Microsoft account and require Google Play authentication.",
         [mit(p, 6, "SPENDING", ids(9), 0.25, REC, "Microsoft Family Settings provides 'Ask a Parent' purchase approval and spending passkeys.")]),
     dim("ENGAGEMENT", 2.5, ids(10), "Open-ended creative and survival sandbox play can lead to long play sessions without natural stopping points.",
         "The Android app relies on OS-level or Microsoft Family screen-time limits rather than a built-in in-app session timer.", "Set daily game time limits via Google Family Link or Microsoft Family Settings.",
         [mit(p, 7, "ENGAGEMENT", ids(10), 0.2, REC, "Parents can set game and device screen-time limits and view activity reports in Microsoft Family Settings.")]),
    ]
apps.append(build("minecraft", "com.mojang.minecraftpe", "minecraft", "Minecraft", "Mojang", "https://play.google.com/store/apps/details?id=com.mojang.minecraftpe", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10], minecraft))

# ---- Pinterest: all six dimensions covered from official Pinterest Help Center documentation. Minimum age 13.
def pinterest(ids):
    p = "pinterest"
    return [
     dim("PRIVACY", 2.5, ids(1, 2), "Uses on- and off-Pinterest activity from advertiser tags and partner lists to personalize ads unless opted out; under-18 accounts in the EU/UK are opted out of ad personalization by default.",
         "Teens outside the EU/UK may still have off-Pinterest ad personalization enabled unless turned off in Privacy and data settings.", "Turn off 'Use of partner info' in Privacy and data settings and lock privacy settings with a parental passcode.",
         [mit(p, 1, "PRIVACY", ids(1), 0.15, REC, "Users can opt out of personalized ads based on partner info in Privacy and data settings."),
          mit(p, 2, "PRIVACY", ids(2), 0.2, ON, "Users under 18 in the EU or UK are automatically opted out of all ad personalization settings.", [T, O])]),
     dim("SECURITY", 1.5, ids(3, 4), "Offers two-factor authentication (2FA) and a parental passcode to lock account management, privacy, and social permission settings.",
         "Only developer documentation was verified; no independent security advisories were collected.", "Enable two-factor authentication and set a parental passcode to lock teen account and privacy settings.",
         [mit(p, 3, "SECURITY", ids(3), 0.15, REC, "Users can turn on two-factor authentication requiring a password and verification code at login."),
          mit(p, 4, "SECURITY", ids(4), 0.2, REC, "Parents and teens can set up a passcode to lock settings for account management, privacy and data, and social permissions.", [T, O])]),
     dim("STRANGER_CONTACT", 2.0, ids(5, 6, 7), "Profiles for users under 18 are private by default (non-discoverable), comments on teen-created Pins are off by default, and users under 16 can only message mutual followers.",
         "Teens aged 16-17 can choose to make their profile public or re-enable comments unless settings are locked with a parental passcode.", "Lock social permissions with a parental passcode and review mutual followers with your teen.",
         [mit(p, 5, "STRANGER_CONTACT", ids(5, 6), 0.35, ON, "Profiles are private by default under 18 (mandatory for 13-15), and under-16 messaging is limited to mutual followers.", [T, O]),
          mit(p, 6, "STRANGER_CONTACT", ids(7), 0.15, ON, "Comments are automatically turned off by default on Pins created by users under 18.", [T, O])]),
     dim("CONTENT", 2.5, ids(8, 9), "Visual discovery feed of user-saved and generative-AI Pins; includes reporting/blocking tools and feed refinement controls to reduce AI or unwanted topics.",
         "Visual search and home feed recommendations can still surface body-image, aesthetic, or mature themes that do not cross removal thresholds.", "Use 'Refine your recommendations' together to tune home-feed topics and turn off unwanted categories or AI content.",
         [mit(p, 7, "CONTENT", ids(8, 9), 0.2, REC, "Users can report or block accounts and use Refine your recommendations to turn off specific topics or AI content.")]),
     dim("SPENDING", 2.0, ids(10), "Product Pins showcase items from merchants and link out to external merchant websites to buy products.",
         "Checkout happens on external merchant websites, but shoppable Product Pins and 'Shop the look' prompts appear throughout search and boards.", "Discuss external shopping links with your teen and avoid saving payment cards in mobile browsers.", []),
     dim("ENGAGEMENT", 2.5, ids(9, 11), "Infinite visual recommendation grid based on saves, searches, and browsing activity; Pinterest experiments with school-day reminders for teens to pause notifications.",
         "The school-day reminder is described by Pinterest as an experiment rather than an enforced daily time cap.", "Set a daily app timer in Android Digital Wellbeing or Family Link.",
         [mit(p, 8, "ENGAGEMENT", ids(11), 0.1, ON, "Pinterest displays school-day reminders prompting teens to put down their phone and pause notifications.", [T, O])],
         traits=["AUTOPLAY_INFINITE_FEED"]),
    ]
apps.append(build("pinterest", "com.pinterest", "pinterest", "Pinterest", "Pinterest", "https://play.google.com/store/apps/details?id=com.pinterest", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], pinterest))

# ---- Telegram: 5 of 6 dimensions covered from official Telegram Privacy Policy, Terms of Service, and FAQ. ENGAGEMENT is left unassessed because Telegram's official documentation contains no claims on engagement design or screen-time controls. Unscored.
def telegram(ids):
    p = "telegram"
    return [
     dim("PRIVACY", 3.0, ids(1, 2, 3), "Standard cloud chats store messages and media on Telegram's servers (encrypted with distributed keys) rather than end-to-end encrypting by default; phone numbers are visible only to saved contacts by default, and metadata (IP, devices) may be retained up to 12 months.",
         "End-to-end encryption applies only to Secret Chats, not standard cloud chats or groups.", "In Settings > Privacy and Security, set Phone Number visibility to Nobody or My Contacts.",
         [mit(p, 1, "PRIVACY", ids(2), 0.2, ON, "By default, a user's phone number is visible only to people added to their address book as contacts.")]),
     dim("SECURITY", 2.5, ids(4, 5), "Supports optional end-to-end encrypted Secret Chats, Two-Step Verification passwords, and remote termination of active device sessions.",
         "Two-Step Verification and Secret Chats are not enabled by default on new accounts.", "Turn on Two-Step Verification in Settings > Privacy and Security and review Active Sessions.",
         [mit(p, 2, "SECURITY", ids(4), 0.15, REC, "Users can start Secret Chats that use device-specific end-to-end encryption."),
          mit(p, 3, "SECURITY", ids(5), 0.2, REC, "Users can enable Two-Step Verification so a phone number alone cannot log into the account.")]),
     dim("STRANGER_CONTACT", 4.0, ids(6, 7), "Setting a public username places the account in Global Search so anyone can message the user without knowing their phone number; also supports public channels, 200,000-member groups, Live Location, and People Nearby.",
         "There is no parent-managed account mode or teen-specific default messaging lock.", "Do not set a public username on a minor's account and keep People Nearby / Live Location turned off.",
         [], traits=["OPEN_STRANGER_MESSAGING", "LOCATION_SHARING"]),
     dim("CONTENT", 3.5, ids(8, 9), "Public channels, bots, and large groups can host unmoderated user content; Terms prohibit violence, child abuse, illegal goods, and illegal pornography on public channels/bots, and apps include a Report button.",
         "Moderation on Telegram primarily targets illegal content and reported spam/abuse rather than age-inappropriate mature content.", "Avoid unsupervised access to public Telegram channels and bots for younger teens.",
         [mit(p, 4, "CONTENT", ids(9), 0.1, ON, "All Telegram apps provide a Report button on messages to flag illegal content to moderators.")],
         traits=["UNMODERATED_USER_CONTENT"]),
     dim("SPENDING", 2.5, ids(10, 11), "Offers recurring Telegram Premium subscriptions and in-app purchases of Telegram Stars to buy digital goods, games, and paid channel posts in bots and mini-apps.",
         "Deleting the Telegram app or account does not cancel an active recurring Telegram Premium subscription.", "Require Google Play authentication for all purchases and manage subscriptions in Google Play.", []),
    ]
apps.append(build("telegram", "org.telegram.messenger", "telegram", "Telegram", "Telegram FZ-LLC", "https://play.google.com/store/apps/details?id=org.telegram.messenger", "Messaging", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], telegram))

# ---- Candy Crush Saga: 5 of 6 dimensions covered from official King Privacy Policy and Terms of Use. ENGAGEMENT is left unassessed because King's static legal and privacy pages do not document engagement mechanics, timers, or screen-time controls. Minimum age 13; unscored.
def candy_crush(ids):
    p = "candycrush"
    return [
     dim("PRIVACY", 3.0, ids(1, 2, 3), "Collects gameplay, device, and purchase data to customize in-game offers and target third-party ads; prohibits targeted ads under 13 (or higher local age threshold) and provides an in-app targeted-ad opt-out.",
         "Teens aged 13+ may still receive targeted ads and customized in-game offers unless they opt out in Privacy and Security settings.", "Open the in-game Privacy and Security settings to opt out of targeted advertising.",
         [mit(p, 1, "PRIVACY", ids(2), 0.2, ON, "King states it does not knowingly collect personal information from or target interest-based ads to anyone under 13.", [U13]),
          mit(p, 2, "PRIVACY", ids(3), 0.2, REC, "Players can opt out of targeted ads in the in-game Privacy and Security settings.")]),
     dim("SECURITY", 2.0, ids(4), "King states it applies technical, organizational, and physical security measures to protect player data from unauthorized access.",
         "Only King's Privacy Policy statement was verified; no independent vulnerability advisories were collected.", "Avoid linking social network accounts unnecessarily.", []),
     dim("STRANGER_CONTACT", 2.0, ids(5, 6), "Primarily a single-player puzzle game, though King Services include leaderboard usernames, searchable profiles when synced with third-party accounts, and chat in some King Services.",
         "Syncing a third-party account makes the King Profile username searchable unless opted out.", "Do not sync a child's social network account to a King Profile.", []),
     dim("CONTENT", 1.5, ids(7), "Casual match-3 puzzle game; King uses automated content filters to exclude illegal, harmful, or prohibited content in usernames, profile photos, and chat.",
         "Only King's Terms of Use content-filtering statement was verified.", "Choose a non-identifying username and avatar.",
         [mit(p, 3, "CONTENT", ids(7), 0.25, ON, "Automated content filters proactively block illegal, harmful, or prohibited content across King Services.")]),
     dim("SPENDING", 3.5, ids(8, 9), "Offers non-refundable virtual currencies (gold bars and gems), virtual goods (boosters/extra moves), and paid subscriptions, alongside customized in-game offers.",
         "Purchases of Virtual Money and Virtual Goods are final and non-refundable outside statutory EEA withdrawal windows.", "Require Google Play authentication for all purchases and do not save unguarded payment methods on the device.", []),
    ]
apps.append(build("candy_crush", "com.king.candycrushsaga", "candycrush", "Candy Crush Saga", "King", "https://play.google.com/store/apps/details?id=com.king.candycrushsaga", "Games", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9], candy_crush))

# ---- Google Classroom: 5 of 6 dimensions covered from official Google Classroom Help Center documentation. ENGAGEMENT is left unassessed because Classroom is a school coursework tool and its docs contain no claims on engagement mechanics or screen-time controls. Unscored.
def google_classroom(ids):
    p = "classroom"
    return [
     dim("PRIVACY", 1.0, ids(1, 2), "Contains no ads, never uses student or teacher content/data for advertising purposes, and Google does not assume ownership of user data in Google Workspace for Education.",
         "Personal Google Accounts (13+) used outside a school Google Workspace domain are subject to standard Google consumer terms.", "Have your child sign in with their school-issued Google Workspace for Education account rather than a personal Google Account.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.35, ON, "Classroom contains no ads, never uses content or data for advertising, and Google does not assume ownership of school data.")]),
     dim("SECURITY", 1.5, ids(3, 4), "School administrators provision and manage student accounts, gate additional services on parental consent, and review or block third-party app access.",
         "Security controls depend on the school domain administrator's configuration.", "Sign out of school accounts on shared family devices when finished.",
         [mit(p, 2, "SECURITY", ids(3, 4), 0.25, ON, "School administrators manage student accounts, age-based permissions, and third-party app access.")]),
     dim("STRANGER_CONTACT", 1.0, ids(5, 6), "Students can only join classes via a teacher-supplied class link, class code, or email invite, and teachers control who can post or comment on the class stream.",
         "Students within the same class can still comment on the class stream unless restricted by the teacher.", "Ask the teacher to restrict stream posting permissions if class stream comments become distracting.",
         [mit(p, 3, "STRANGER_CONTACT", ids(5, 6), 0.35, ON, "Class enrollment requires a teacher invite/code and teachers control who can comment or reply on the class stream.")]),
     dim("CONTENT", 1.0, ids(7, 8), "Contains teacher-assigned coursework; K-12 accounts designated as under 18 have automatic YouTube content/feature restrictions, and guardians can receive daily or weekly email summaries.",
         "Guardian email summaries are off by default until a teacher or administrator invites the guardian.", "Ask your child's teacher for a guardian email summary invitation to review upcoming and missing assignments.",
         [mit(p, 4, "CONTENT", ids(7), 0.25, ON, "K-12 accounts designated as under 18 automatically restrict YouTube content and features."),
          mit(p, 5, "CONTENT", ids(8), 0.15, REC, "Guardians can subscribe to daily or weekly email summaries of class activity and assignments.")]),
     dim("SPENDING", 0.5, ids(1, 9), "Provided to schools via Google Workspace for Education with no ads, and YouTube purchase features are disabled for K-12 under-18 accounts.",
         "Only Classroom Help Center documentation was verified.", "None needed.",
         [mit(p, 6, "SPENDING", ids(1, 9), 0.3, ON, "Classroom is provided through school Workspace accounts and contains no ads or in-app purchase flows.")]),
    ]
apps.append(build("google_classroom", "com.google.android.apps.classroom", "classroom", "Google Classroom", "Google LLC", "https://play.google.com/store/apps/details?id=com.google.android.apps.classroom", "Education", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9], google_classroom))

# ---- Signal: all six dimensions covered from official Signal Terms & Privacy Policy, Donate page, and official blog announcements. Minimum age 13.
def signal(ids):
    p = "signal"
    return [
     dim("PRIVACY", 1.5, ids(1, 2), "Requires a phone number to register; Signal states it never sells, rents, or monetizes personal data, end-to-end encrypts profile info and messages, and hides phone numbers from non-contacts by default.",
         "Phone numbers are still used for account registration and optional hashed contact discovery.", "In Settings > Privacy > Phone Number, review who can see or find the account by phone number.",
         [mit(p, 1, "PRIVACY", ids(1), 0.35, ON, "Signal does not sell, rent, or monetize personal data or content."),
          mit(p, 2, "PRIVACY", ids(2), 0.25, ON, "Phone numbers are hidden by default from people who do not already have the number saved in their phone contacts.")]),
     dim("SECURITY", 1.5, ids(3, 4), "Uses end-to-end encryption for all messages and calls, stores message history on the user's device, and provides an optional Registration Lock PIN.",
         "Only developer documentation was verified; no independent Android vulnerability advisories were collected.", "Enable a Registration Lock PIN in Signal's privacy settings.",
         [mit(p, 3, "SECURITY", ids(3), 0.3, ON, "All messages and calls are end-to-end encrypted by default so Signal cannot decrypt or access their contents."),
          mit(p, 4, "SECURITY", ids(4), 0.15, REC, "Users can set a Registration Lock PIN to protect account registration.")]),
     dim("STRANGER_CONTACT", 2.5, ids(5, 6, 7), "Users can be contacted by phone number (unless disabled) or by a shared unique username; message requests hold new chats and block incoming call rings from non-contacts until approved.",
         "There is no parent-supervised account mode or teen-specific contact lock.", "In Settings > Privacy > Phone Number, set 'Who can find me by number' to Nobody so only known contacts or approved usernames can reach your child.",
         [mit(p, 5, "STRANGER_CONTACT", ids(6, 7), 0.3, ON, "Message requests hold chats and group invites from non-contacts for review and prevent calls from ringing until approved."),
          mit(p, 6, "STRANGER_CONTACT", ids(5), 0.2, REC, "Users can disable phone-number lookup so strangers cannot find them by phone number.")]),
     dim("CONTENT", 2.5, ids(8), "End-to-end encrypted 1:1 chats, group chats, and Stories mean Signal cannot view or pre-screen user-shared content.",
         "Because messages are end-to-end encrypted, content moderation relies on blocking/reporting contacts rather than platform scanning.", "Discuss blocking unwanted contacts or leaving group chats if inappropriate content is shared.", []),
     dim("SPENDING", 1.0, ids(9, 10), "Operated by a 501(c)(3) nonprofit with no ads; offers optional in-app donations and an optional US$1.99/month subscription for extended media backup storage beyond 45 days.",
         "Text backups and the last 45 days of media backups are free.", "Require Google Play authentication for any in-app subscriptions or donations.",
         [mit(p, 7, "SPENDING", ids(9), 0.3, ON, "Signal is a nonprofit service with no ads or commercial product placements.")]),
     dim("ENGAGEMENT", 1.5, ids(11, 12), "Private messaging and optional 24-hour Stories shared only with selected connections or groups, with no public follower counts or algorithmic amplification feed.",
         "Stories can be turned off completely in Settings without notifying contacts.", "Turn off Stories in Settings > Stories if your child only needs direct messaging.",
         [mit(p, 8, "ENGAGEMENT", ids(11), 0.25, ON, "Signal Stories have no public amplification feed and are limited to existing connections or groups."),
          mit(p, 9, "ENGAGEMENT", ids(12), 0.2, REC, "Users can turn off Stories completely in Settings without broadcasting the choice to contacts.")]),
    ]
apps.append(build("signal", "org.thoughtcrime.securesms", "signal", "Signal", "Signal Foundation", "https://play.google.com/store/apps/details?id=org.thoughtcrime.securesms", "Messaging", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12], signal))

# ---- Reddit: all six dimensions covered from official Reddit Inc. privacy, policies, and safety announcements. Minimum age 13 (18+ for mature content).
def reddit(ids):
    p = "reddit"
    return [
     dim("PRIVACY", 2.5, ids(1, 2), "Does not require a real name or photo, strips location and personal metadata from uploaded images and videos, and provides an Anonymous Browsing mode; full consumer privacy policy on reddit.com is gated against automated clients.",
         "Public posts and comments are indexed and licensed broadly under the User Agreement unless hidden or deleted.", "Use Anonymous Browsing mode or a pseudonymous username that does not reveal your child's identity.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.3, ON, "Reddit strips location and personal metadata from uploaded media, does not require real names, and states it never sells personal information."),
          mit(p, 2, "PRIVACY", ids(2), 0.15, REC, "Users can browse in Anonymous Browsing mode so searches and browsing are not associated with their account.")]),
     dim("SECURITY", 2.5, ids(3, 4), "In February 2023, an attacker used an employee phishing campaign to access internal documents, limited code, and employee/advertiser contact info; Reddit recommends strong passwords and two-factor authentication.",
         "Reddit stated production systems and user passwords were not impacted in the 2023 phishing incident.", "Enable two-factor authentication on the Reddit account.",
         [mit(p, 3, "SECURITY", ids(4), 0.15, REC, "Users can enable two-factor authentication on their Reddit account.")]),
     dim("STRANGER_CONTACT", 3.5, ids(5, 6), "Open pseudonymous community forum where all public posts and comments are visible on a user's profile by default.",
         "Users can hide public post/comment history on their profile under 'Curate your profile', though community moderators retain 28-day visibility when moderating.", "In 'Curate your profile', hide public post and comment history and hide follower counts.",
         [mit(p, 4, "STRANGER_CONTACT", ids(5), 0.2, REC, "Users can hide all public posts and comments on their profile under 'Curate your profile'.") ],
         traits=["PUBLIC_PROFILE_DEFAULT"]),
     dim("CONTENT", 3.5, ids(0, 7, 8), "Hosts hundreds of thousands of user-run communities including mature (18+ / NSFW) topics alongside general-interest forums.",
         "Moderation relies on automated tooling, internal safety teams, and volunteer subreddit moderators.", "Ensure the account is set up with an accurate birth date (mature content requires 18+) and keep the NSFW toggle off.",
         [mit(p, 5, "CONTENT", ids(0, 7), 0.2, ON, "Mature content requires users to be at least 18, and graphic or sexually explicit communities must be labeled NSFW.", [U13, T, O]),
          mit(p, 6, "CONTENT", ids(8), 0.15, ON, "Internal safety teams and community moderators use automated tooling and human review to remove rule-violating content.")]),
     dim("SPENDING", 2.0, ids(9), "Offers recurring Reddit Premium subscriptions, digital gifts, and third-party digital goods; all purchases are final and non-refundable.",
         "Free trial subscriptions convert into recurring paid subscriptions unless canceled before the trial ends.", "Require Google Play authentication for all purchases and do not link a payment method to the Reddit account.", []),
     dim("ENGAGEMENT", 3.0, ids(10), "Algorithmic 'For You' feed recommends posts and communities based on user activity alongside karma and contribution counts; users can switch to the 'Following' feed.",
         "No verified built-in daily screen-time limit or quiet-hours feature was found on redditinc.com.", "Switch the default view to the 'Following' feed so only joined communities appear, and set a daily app timer in Android Family Link.",
         [mit(p, 7, "ENGAGEMENT", ids(10), 0.15, REC, "Users can switch from the algorithmic 'For You' feed to the 'Following' feed that shows only joined communities.")],
         traits=["AUTOPLAY_INFINITE_FEED"]),
    ]
apps.append(build("reddit", "com.reddit.frontpage", "reddit", "Reddit", "Reddit Inc.", "https://play.google.com/store/apps/details?id=com.reddit.frontpage", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10], reddit))

# ---- X: all six dimensions covered from official X Privacy Policy, Terms of Service, and Purchaser Terms. Minimum age 13.
def x_app(ids):
    p = "x"
    return [
     dim("PRIVACY", 3.5, ids(1, 2), "Collects usage, device, location, and ad-interaction data; may use collected and public information to train its AI/ML models and share data with third-party collaborators (including for their AI training) unless the user opts out.",
         "help.x.com is gated against automated clients, so teen-specific default settings on X were not independently verified.", "Review Privacy and Safety settings to opt out of third-party collaborator data sharing, AI training, and location sharing.", []),
     dim("SECURITY", 2.0, ids(3), "Recommends unique strong passwords and two-factor authentication via an authenticator app or security key, and runs a vulnerability reporting program on HackerOne.",
         "Only X's Terms of Service security statement was verified; no independent client vulnerability advisories were collected.", "Turn on two-factor authentication using an authenticator app or security key.",
         [mit(p, 1, "SECURITY", ids(3), 0.15, REC, "Users can enable two-factor authentication via an authenticator app or security key.")]),
     dim("STRANGER_CONTACT", 4.0, ids(4, 5), "Public platform by default where display names, usernames, profile pictures, and posts are viewable by the general public and search engines; also supports Direct Messages, live Spaces, and optional location sharing.",
         "Posts and profile activity are public unless the user enables protected posts in settings.", "Use a pseudonym, enable protected posts in Privacy and Safety settings, and keep location sharing and address-book uploads off.",
         [], traits=["PUBLIC_PROFILE_DEFAULT", "LOCATION_SHARING"]),
     dim("CONTENT", 3.5, ids(6, 7), "Open real-time social feed; X warns users they may be exposed to offensive, harmful, inaccurate, or mislabeled content and states it may not monitor or control posted or generated content.",
         "X reserves the right to remove User Agreement violations and enforces against harmful categories such as bullying, eating-disorder promotion, and self-harm encouragement where required by law.", "Discuss critically evaluating posts and reporting abusive or harmful content.",
         [mit(p, 2, "CONTENT", ids(7), 0.1, ON, "X reserves the right to remove User Agreement violations and enforces against unlawful or harmful content categories.")],
         traits=["UNMODERATED_USER_CONTENT"]),
     dim("SPENDING", 2.0, ids(8), "Offers one-time and recurring Paid Services including X Premium and Creator Subscriptions; purchasers must be at least 18 or have express parental or guardian consent.",
         "Paid subscriptions auto-renew unless canceled.", "Do not store payment methods on a teen's X or Google Play account.",
         [mit(p, 3, "SPENDING", ids(8), 0.2, ON, "Purchasing Paid Services on X requires the user to be 18+ or have express parental or guardian consent.")]),
     dim("ENGAGEMENT", 3.5, ids(9), "Algorithmic feeds personalize content, ads, and suggested accounts/topics, and video content autoplays unless adjusted in settings.",
         "No built-in daily screen-time limit or quiet-hours feature was verified in X's legal documentation.", "Adjust video autoplay settings to off and set a daily app timer in Android Family Link.",
         [mit(p, 4, "ENGAGEMENT", ids(9), 0.15, REC, "Users can adjust video autoplay settings so videos do not play automatically.")],
         traits=["AUTOPLAY_INFINITE_FEED"]),
    ]
apps.append(build("x", "com.twitter.android", "x", "X", "X Corp.", "https://play.google.com/store/apps/details?id=com.twitter.android", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9], x_app))

# ---- Pokémon GO: all six dimensions covered from official Scopely Explore (formerly Niantic) Parent Guide, Privacy Policy, and Player Guidelines. Welcomes all ages (under-13 requires Kids @ Scopely Explore or Pokémon Trainer Club child account).
def pokemon_go(ids):
    p = "pokemongo"
    return [
     dim("PRIVACY", 3.0, ids(1, 2), "Real-world AR gameplay requires device GPS location (and optional background location tracking); for under-13 child accounts, parental consent is required before collecting location, sponsored content is disabled by default, and user data is not sold.",
         "Teens aged 13+ on standard accounts share GPS location during gameplay and may see sponsored locations unless opted out.", "Use a Kids @ Scopely Explore child account for under-13s and disable background location tracking if not needed.",
         [mit(p, 1, "PRIVACY", ids(2), 0.3, ON, "For child accounts under 13, sponsored content is disabled by default and children's information is not shared with third-party sponsors.", [U13])],
         traits=["LOCATION_SHARING"]),
     dim("SECURITY", 2.0, ids(0, 3), "Kids @ Scopely Explore is ESRB Privacy Certified and kidSAFE Seal certified to verify parental consent and manage child account permissions.",
         "Only developer documentation was verified; no independent Android client vulnerability advisories were collected.", "Register under-13 players through the Kids @ Scopely Explore Parent Portal and protect linked Google or Trainer Club accounts.",
         [mit(p, 2, "SECURITY", ids(3), 0.2, ON, "Kids @ Scopely Explore verifies parental consent and restricts child login methods for players under 13.", [U13])]),
     dim("STRANGER_CONTACT", 3.0, ids(4, 5), "Players can team up at real-world Pokémon Gyms and raids, where nicknames are visible, and older users can chat on Campfire; in-game chat and Campfire are disabled for under-13 child accounts.",
         "Real-world PokéStops and Gyms are physical public locations where players can encounter other players in person.", "Choose a nickname that does not include your child's real name, supervise real-world raid meetups, and review friend permissions in the Parent Portal.",
         [mit(p, 3, "STRANGER_CONTACT", ids(4), 0.35, ON, "In-game chat, online forums, and Campfire are unavailable for under-13 child accounts, and parents receive a digest email of new friendships.", [U13])]),
     dim("CONTENT", 2.0, ids(6), "Rated ESRB Everyone (mild fantasy violence) and PEGI 7; Player Guidelines prohibit harassment, bullying, stalking, and sharing others' personal information.",
         "User-submitted PokéStop photos and player nicknames appear on the map.", "Review the Scopely Explore Player Guidelines together.",
         [mit(p, 4, "CONTENT", ids(6), 0.2, ON, "Player Guidelines prohibit harassment, stalking, and non-consensual sharing of personal details or photos.")]),
     dim("SPENDING", 3.0, ids(7), "Free-to-play game offering optional real-money in-app purchases from $0.99 to $99.99 for virtual currency (PokéCoins), item bundles, and event tickets.",
         "High-tier bundles ($99.99) and event tickets can add up quickly without device purchase approvals.", "Enable Google Play purchase approvals so every in-app transaction requires parental permission.", []),
     dim("ENGAGEMENT", 2.5, ids(8, 9), "Encourages outdoor movement and exploration to visit PokéStops and Gyms; automatically disables gameplay when driving speeds are detected.",
         "The app relies on Android or iOS device-level screen-time limits rather than an in-app daily timer.", "Set daily game time limits in Google Family Link and agree on safe physical boundaries and hours for outdoor play.",
         [mit(p, 5, "ENGAGEMENT", ids(8), 0.15, ON, "The app detects movement at driving speeds and automatically disables gameplay.")]),
    ]
apps.append(build("pokemon_go", "com.nianticlabs.pokemongo", "pokemongo", "Pokémon GO", "Niantic, Inc.", "https://play.google.com/store/apps/details?id=com.nianticlabs.pokemongo", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9], pokemon_go))

# ---- Among Us: 5 of 6 dimensions covered from official Innersloth Privacy Policy, Terms of Use, and FAQ. ENGAGEMENT is left unassessed because Innersloth's official documentation contains no claims on engagement mechanics or screen-time controls. Unscored.
def among_us(ids):
    p = "amongus"
    return [
     dim("PRIVACY", 1.5, ids(1, 2), "Does not collect precise geolocation and does not sell or share personal information for targeted advertising; Child Users under the age of digital consent require verified parental consent via Kids Web Services.",
         "Username, IP address, and gameplay info may be stored for moderation if a player in a lobby is reported.", "Ensure your child enters their real birth date so Kids Web Services parental permissions apply.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.35, ON, "Innersloth does not sell or share personal data for targeted advertising and routes Child User permissions through Kids Web Services.")]),
     dim("SECURITY", 2.0, ids(3), "Uses encryption in transit (DTLS, TLS 1.2+, HTTPS) and salted SHA-256 hashing for stored personal data.",
         "Only developer documentation was verified; no independent Android vulnerability advisories were collected.", "Use a unique password on linked game platform accounts.", []),
     dim("STRANGER_CONTACT", 3.0, ids(4, 5, 6), "Online multiplayer social deduction lobbies where players discuss and vote in chat; Child Users are placed in Quick-Chat Mode (fixed phrases only) and given randomized usernames by default.",
         "Teens aged 13+ (or Child Users granted Free Chat permission by a parent) can use open text chat in public lobbies.", "Keep Child Users in Quick-Chat Mode with a randomized username, or play in private code-locked lobbies with known friends.",
         [mit(p, 2, "STRANGER_CONTACT", ids(4, 5), 0.35, ON, "Child Users default to Quick-Chat Mode (fixed phrases only) and randomized usernames unless a parent grants permission otherwise.", [U13]),
          mit(p, 3, "STRANGER_CONTACT", ids(6), 0.1, ON, "Players can kick or report misbehaving players directly from the in-game chat Kick Menu.")]),
     dim("CONTENT", 2.5, ids(7), "Cartoon social deduction game where Impostors sabotage and kill Crewmates; Terms of Use prohibit defamatory, abusive, hateful, or adult user content in lobbies.",
         "Open Free Chat lobbies can still expose older players to unmoderated user text before a player is kicked or reported.", "Keep Quick-Chat Mode enabled if you want to avoid unmoderated lobby text.", []),
     dim("SPENDING", 2.0, ids(8), "Offers optional in-game cosmetic purchases billed through Google Play and governed by Google Play refund policies.",
         "Only the Terms of Use in-game purchases clause was verified.", "Require Google Play authentication for all purchases.", []),
    ]
apps.append(build("among_us", "com.innersloth.spacemafia", "amongus", "Among Us", "Innersloth LLC", "https://play.google.com/store/apps/details?id=com.innersloth.spacemafia", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8], among_us))

# ---- Kahoot!: 5 of 6 dimensions covered from official Kahoot! Trust Center Privacy Notice, Terms and Conditions, and Acceptable Use Policy. ENGAGEMENT is left unassessed because Kahoot!'s official documentation contains no claims on engagement mechanics or screen-time controls. Unscored.
def kahoot(ids):
    p = "kahoot"
    return [
     dim("PRIVACY", 1.5, ids(0, 1), "Does not include third-party or targeted advertising; for child accounts, Kahoot! permanently alters the email address so it can only be used for password reminders and cannot be used to contact the child.",
         "Automatically collected device and usage information is still processed to operate the service.", "Create a child profile under a parent account or ensure your child enters their real age at signup.",
         [mit(p, 1, "PRIVACY", ids(0), 0.3, ON, "Kahoot! does not include third-party or targeted advertising and prohibits branded partners from collecting user data for ads."),
          mit(p, 2, "PRIVACY", ids(1), 0.25, ON, "For child accounts, Kahoot! permanently hashes the email address for password reminders only and collects no other personal contact details.", [U13])]),
     dim("SECURITY", 1.5, ids(2), "Restricts internal access to personal information through login credentials, multi-factor authentication, need-to-know access, and restricted administrative accounts.",
         "Only developer documentation was verified; no independent Android vulnerability advisories were collected.", "Use a unique password and keep the app updated.", []),
     dim("STRANGER_CONTACT", 1.5, ids(3, 4), "User-created quizzes are private by default unless published as Public User Content, and the Acceptable Use Policy prohibits soliciting personal information.",
         "Live hosted games allow players to enter nicknames and submit gameplay responses.", "Remind your child not to use their full real name as a nickname in public Kahoot! sessions.",
         [mit(p, 3, "STRANGER_CONTACT", ids(3, 4), 0.3, ON, "User-created content is private by default and quizzes are prohibited from soliciting personal information.")]),
     dim("CONTENT", 2.0, ids(5, 6), "Educational quiz platform using automated filtering, content moderation, and age-based content recommendations; Kahoot! notes it does not guarantee all user-submitted content is reviewed before publication.",
         "Publicly shared or AI-generated quizzes may not be pre-screened before publication.", "Ensure your child's age is set accurately so age-appropriate recommendations apply.",
         [mit(p, 4, "CONTENT", ids(5, 6), 0.25, ON, "Kahoot! applies automated content filtering and uses account age to recommend age-appropriate content.")]),
     dim("SPENDING", 2.0, ids(7, 8), "Offers Free Service Plans alongside Paid Service Plans, Content Subscriptions (Kahoot!+ AccessPass), and Marketplace content; trials that collect payment details auto-convert into paid subscriptions unless canceled.",
         "Content directed at under-13s in the US (or under-16s elsewhere) is prohibited from encouraging children to buy products or ask parents for purchases.", "Do not enter payment details for free trials unless you intend to manage the subscription renewal.",
         [mit(p, 5, "SPENDING", ids(8), 0.2, ON, "Acceptable Use rules prohibit commercial purchase appeals in content directed at children under 13 in the US or under 16 elsewhere.", [U13, T])]),
    ]
apps.append(build("kahoot", "no.mobitroll.kahoot.android", "kahoot", "Kahoot!", "Kahoot!", "https://play.google.com/store/apps/details?id=no.mobitroll.kahoot.android", "Education", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8], kahoot))

# ---- Subway Surfers: 5 of 6 dimensions covered from official SYBO ApS Privacy Policy and Terms of Service. ENGAGEMENT is left unassessed because SYBO's static legal documentation contains no claims on engagement mechanics or screen-time controls. Unscored.
def subway_surfers(ids):
    p = "subwaysurfers"
    return [
     dim("PRIVACY", 2.0, ids(1, 2), "Uses an in-game age gate; never serves targeted advertising to players under 16 and does not collect location data more granular than city level without explicit consent.",
         "Device, log, and consumption information are still collected to operate the game.", "Ensure your child enters their real age at the in-game age gate so under-16 targeted-advertising restrictions apply.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.35, ON, "SYBO never serves targeted advertising to players under 16 and limits location collection to city level without explicit consent.", [U13, T])]),
     dim("SECURITY", 2.0, ids(3), "SYBO states it applies data encryption and pseudonymization where applicable to protect personal information.",
         "Only developer documentation was verified; no independent Android vulnerability advisories were collected.", "Keep the app updated and avoid linking third-party social accounts unnecessarily.", []),
     dim("STRANGER_CONTACT", 1.5, ids(4), "Single-player endless runner where creating a Display Name for friend lists and leaderboards is optional; players 13+ (or 16+ in parts of the EU) may optionally connect Facebook.",
         "Connecting a Facebook account shares friend list and profile information.", "Play without linking a Facebook account and avoid using a real name as an optional Display Name.", []),
     dim("CONTENT", 1.5, ids(5), "Cartoon endless runner; Terms of Service prohibit threatening, racist, harassing, or offensive conduct and monitor display names and communications.",
         "In-game advertisements are shown during free play.", "Review in-game ad prompts with younger children.", []),
     dim("SPENDING", 3.0, ids(6, 7), "Offers Virtual Goods and Virtual Currency purchased with real money or earned via in-game ads/offers; all payments are non-refundable and non-transferable.",
         "Rewarded ads and in-app currency bundles encourage repeat microtransactions.", "Require Google Play authentication for all purchases and do not save payment methods on a child's device.", []),
    ]
apps.append(build("subway_surfers", "com.kiloo.subwaysurf", "subwaysurfers", "Subway Surfers", "SYBO Games", "https://play.google.com/store/apps/details?id=com.kiloo.subwaysurf", "Games", None,
                  [0, 1, 2, 3, 4, 5, 6, 7], subway_surfers))

# ---- BeReal: all six dimensions covered from official BeReal Privacy Policy, Terms of Service, and Child Safety documentation. Minimum age 13.
def bereal(ids):
    p = "bereal"
    return [
     dim("PRIVACY", 2.5, ids(1, 2, 3), "Collects account, usage, and photo data (inferring interests and gender for adult internal ad targeting); for minors under 18, targeted advertising and ad profiling are switched off, and optional GPS sharing defaults to approximate (city-level) location.",
         "Users can still choose to share approximate location on posts if enabled.", "Keep post location sharing turned off and decline address-book contact importing.",
         [mit(p, 1, "PRIVACY", ids(2), 0.3, ON, "BeReal does not serve targeted advertising to anyone under 18 and switches off advertising profiling for minors.", [U13, T, O]),
          mit(p, 2, "PRIVACY", ids(1), 0.15, ON, "For minors who opt into sharing location on a post, only approximate (city-level) location is shared by default.", [U13, T, O])],
         traits=["LOCATION_SHARING"]),
     dim("SECURITY", 2.0, ids(4), "Authenticates accounts using phone-number SMS verification and sends SMS security alerts.",
         "Only developer documentation was verified; no independent Android vulnerability advisories were collected.", "Keep the phone number linked to the account up to date.", []),
     dim("STRANGER_CONTACT", 2.0, ids(5, 6), "Daily photo-sharing and chat app; minor accounts are private with no public profile, and strangers cannot find an account without already knowing its phone number or username.",
         "Even if a user declines address-book access, BeReal may still suggest friends based on phone numbers uploaded by other users who imported their contacts.", "Review friend requests together so your teen only accepts people they know in real life.",
         [mit(p, 3, "STRANGER_CONTACT", ids(5), 0.35, ON, "Minor accounts are private with no public profile and require knowing the phone number or username plus friend acceptance.", [U13, T, O])]),
     dim("CONTENT", 2.5, ids(7), "Friends share daily dual-camera photos and videos; automated classifiers scan every image at upload and route flagged posts and young-user reports to a prioritized 24/7 human moderation queue.",
         "Unfiltered daily photos from accepted friends are visible once the user posts their own BeReal.", "Discuss what is appropriate to capture in daily photos and how to use in-app reporting.",
         [mit(p, 4, "CONTENT", ids(7), 0.25, ON, "Every image is scanned by automated classifiers at upload, with 24/7 human moderation prioritizing reports involving young users.")]),
     dim("SPENDING", 1.5, ids(8, 9), "BeReal's Child Safety page states there is nothing in the app for a child to buy, whereas its September 2026 Terms of Service and November 2026 Privacy Policy document a paid 'No Ads' subscription in the United States.",
         "Official pages conflict on whether in-app purchases exist because the 'No Ads' subscription was introduced in the US Terms of Service.", "Require Google Play authentication for any app-store subscriptions.", []),
     dim("ENGAGEMENT", 2.5, ids(10, 11), "Prompts users once a day to post a photo and locks viewing friends' posts until the user posts their own daily BeReal, without an endless scrolling feed.",
         "The daily notification prompt and reciprocal lock ('post to see friends') create daily social pressure to post on time.", "Agree that your teen can skip or mute the daily notification during school, homework, or family time.",
         [mit(p, 5, "ENGAGEMENT", ids(11), 0.2, ON, "BeReal is limited to one daily post prompt with friends and has no endless scrolling feed.")]),
    ]
apps.append(build("bereal", "com.bereal.ft", "bereal", "BeReal", "BeReal", "https://play.google.com/store/apps/details?id=com.bereal.ft", "Social", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11], bereal))

# ---- Zoom: 5 of 6 dimensions covered from official Zoom Privacy Statement, Children's Educational Privacy Statement, Trust Center, Acceptable Use Guidelines, and Terms of Service. ENGAGEMENT is left unassessed because Zoom's official documentation contains no claims on engagement mechanics or screen-time controls. Minimum age 16 (unless via K-12 school subscriber); unscored.
def zoom(ids):
    p = "zoom"
    return [
     dim("PRIVACY", 2.0, ids(1, 2), "Does not use meeting, webinar, or messaging content for marketing or promotions; on Zoom for Education (K-12) accounts, students cannot make personal information public and school-installed third-party apps require parental consent for under-13s.",
         "Standard consumer website and app interactions may involve advertising and analytics services unless opted out.", "Use a school-managed Zoom for Education account for schoolwork and opt out of targeted advertising on personal accounts.",
         [mit(p, 1, "PRIVACY", ids(1, 2), 0.3, ON, "Zoom does not use meeting or messaging content for marketing and blocks public personal info on educational accounts.")]),
     dim("SECURITY", 2.0, ids(3), "Zoom's Trust Center states its platform uses advanced encryption, multi-factor authentication, and data protection measures.",
         "Only developer Trust Center documentation was verified; no independent Android client advisories were collected.", "Use meeting passcodes/waiting rooms and enable multi-factor authentication on Zoom accounts.",
         [mit(p, 2, "SECURITY", ids(3), 0.15, REC, "Zoom supports multi-factor authentication and encryption safeguards.")]),
     dim("STRANGER_CONTACT", 2.0, ids(4, 5), "Video meetings and webinars expose participants' display names, emails, profile pictures, and shared messages/files to hosts and other meeting attendees.",
         "Joining open or un-passcoded public meeting links can expose participants to uninvited attendees.", "Join only trusted meeting links from school or family, and use a non-identifying display name when appropriate.",
         [mit(p, 3, "STRANGER_CONTACT", ids(5), 0.25, ON, "Zoom does not pre-install third-party apps on educational accounts without school approval.")]),
     dim("CONTENT", 2.0, ids(6, 7), "Acceptable Use Guidelines prohibit violent threats, hateful conduct, harassment, and abusive speech; automated tools scan virtual backgrounds, profile images, and chat files in educational accounts.",
         "Live audio and video in meetings are not pre-screened before being seen by participants.", "Report abusive meetings or participants and leave any meeting with inappropriate content.",
         [mit(p, 4, "CONTENT", ids(6, 7), 0.25, ON, "Acceptable Use rules ban harassment and hate speech, and automated tools scan educational chat files, virtual backgrounds, and profile images.")]),
     dim("SPENDING", 1.5, ids(8), "Offers recurring paid subscription plans where charges are non-cancelable during the term and non-refundable unless required by law.",
         "Free basic accounts can join meetings without purchasing a paid subscription.", "Keep teens on free or school-provided accounts without a stored payment method.", []),
    ]
apps.append(build("zoom", "us.zoom.videomeetings", "zoom", "Zoom", "Zoom Communications", "https://play.google.com/store/apps/details?id=us.zoom.videomeetings", "Communication", 16,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8], zoom))

json.dump({"revision": "real-2026-11-14", "apps": apps}, open(OUT, "w"), indent=1, ensure_ascii=False)
print("wrote", os.path.relpath(OUT), [(a["identity"]["displayName"], len(a["evidence"]), len(a["dimensions"])) for a in apps])
