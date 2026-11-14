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
    if pub: o["publishedAt"] = pub
    if e.get("eventDate"): o["eventDate"] = e["eventDate"]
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

# ---- TikTok: all six dimensions covered (thinly). Minimum age 13 per Terms (evidence 4).
def tiktok(ids):
    p = "tiktok"
    return [
     dim("PRIVACY", 3.5, ids(0, 2), "The Irish DPC found GDPR infringements concerning child users' data (2023) and fined TikTok EUR 345M; the privacy policy says the service is not directed at under-13s.",
         "The decision concerns past practice; current default settings were not verified in this research.", "Review the account's privacy settings together.", []),
     dim("SECURITY", 2.0, ids(3), "Microsoft reported one TikTok Android vulnerability (CVE-2022-28799) that the report says is fixed.",
         "This is a single source about one issue. No other advisories were collected; the absence of other reports is not proof of good security.", "Keep the app updated.", []),
     dim("STRANGER_CONTACT", 3.5, ids(5, 6), "Strangers can reach users through comments, duets and (for older teens) messages.",
         "Direct messaging and comment limits apply only to accounts under 16; older teens' defaults were not verified.", "Check who can comment and message on the account.",
         [mit(p, 1, "STRANGER_CONTACT", ids(5), 0.35, ON, "TikTok says accounts for teens under 16 do not have direct messaging.", [U13, T]),
          mit(p, 2, "STRANGER_CONTACT", ids(6), 0.1, ON, "TikTok says teens under 16 cannot change their comment permissions.", [U13, T])]),
     dim("CONTENT", 3.0, ids(11), "User-generated video and LIVE content.", "Only one content-policy source (LIVE restricted to 18+ when content is unsuitable for young people) was collected.", "Use the app's content controls and watch together at first.",
         [mit(p, 3, "CONTENT", ids(11), 0.15, ON, "Community Guidelines restrict LIVE sessions with unsuitable content to users 18 and older.")]),
     dim("SPENDING", 2.0, ids(9), "Virtual Coins can be bought in the app.", "The policy is the ROW version; US and EEA wording was not checked.", "Keep payment methods off the device.",
         [mit(p, 4, "SPENDING", ids(9), 0.4, ON, "TikTok's Virtual Items Policy says Coins can be purchased only by users 18 or older.")]),
     dim("ENGAGEMENT", 3.5, ids(8), "Short-video feeds are designed for continued viewing.", "Only one engagement source (overnight notification quiet hours) was collected; screen-time prompts were not verified.", "Agree on a daily limit.",
         [mit(p, 5, "ENGAGEMENT", ids(8), 0.15, ON, "Push notifications are disabled overnight for teens (from 9pm for 13-15, 10pm for 16-17).", [T, O])]),
    ]
apps.append(build("tiktok", "com.zhiliaoapp.musically", "tiktok", "TikTok", "TikTok Ltd.", "https://play.google.com/store/apps/details?id=com.zhiliaoapp.musically", "Video", 13,
                  [0, 2, 3, 4, 5, 6, 8, 9, 11], tiktok))

# ---- Roblox: all six dimensions covered (thinly). No hard minimum age verified.
def roblox(ids):
    p = "roblox"
    return [
     dim("PRIVACY", 2.5, ids(0, 1), "Age checks can involve facial age estimation.", "Roblox's general data collection was not assessed here; only the age-check media handling statement was verified.", "Read Roblox's privacy notice before an age check.",
         [mit(p, 1, "PRIVACY", ids(0), 0.15, ON, "Roblox says images and video used for facial age estimation are deleted immediately after processing.")]),
     dim("SECURITY", 2.0, ids(14), "A news report says a Roblox vendor (FNTech) was breached, exposing conference attendees' names, emails and IP addresses.",
         "That concerns a vendor's systems, not Roblox's own, and only one news source was collected. No Roblox security advisory was found.", "Use a unique password and enable 2-step verification.", []),
     dim("STRANGER_CONTACT", 4.0, ids(2, 3, 4, 5), "An open social platform where players can chat with others.", "Protections are age-based; settings for older teens and how well age checks hold up were not verified.", "Review chat settings and who your child can talk to.",
         [mit(p, 2, "STRANGER_CONTACT", ids(2, 4), 0.25, ON, "Roblox says chat is disabled for users under 9 and age checks are required to chat.", [U13, T]),
          mit(p, 3, "STRANGER_CONTACT", ids(3), 0.1, ON, "Roblox says age-based chat is designed to stop children under 16 from communicating with adults.", [U13, T]),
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
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 14], roblox))

# ---- Instagram: SECURITY from the 2026 account-takeover disclosure (news report of Meta's filing). The 2022 DPC fine is treated as privacy.
def instagram(ids):
    p = "instagram"
    return [
     dim("SECURITY", 3.5, ids(15, 16), "Meta told the Maine Attorney General that a bug in its High Touch Support account-recovery tool let attackers take over Instagram accounts; 20,225 people were potentially affected (reported June 2026).",
         "These are news reports relaying Meta's disclosure; the final resolution was not verified. The absence of other incidents is not proof of good security.", "Turn on two-factor authentication and review login activity.", []),
     dim("PRIVACY", 3.5, ids(2, 3), "The Irish DPC fined Meta EUR 405M over public disclosure of children's contact details on business accounts and public-by-default children's accounts (decision 2022).",
         "The fine concerns past practice; the appeal status was not verified.", "Check the account is set to private.",
         [mit(p, 1, "PRIVACY", ids(4), 0.3, ON, "Teen Accounts are private by default and require teens to accept new followers.", [T, O])]),
     dim("STRANGER_CONTACT", 3.5, ids(4, 5, 6, 7), "Strangers can try to follow, message and tag users.", "Defaults apply to Teen Accounts; whether a given account has been set up as one was not verified on this device.", "Confirm the account is a Teen Account and supervision is on.",
         [mit(p, 2, "STRANGER_CONTACT", ids(5), 0.3, ON, "Teens can only be messaged by people they follow or are connected to.", [T, O]),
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
apps.append(build("instagram", "com.instagram.android", "instagram", "Instagram", "Meta Platforms, Inc.", "https://play.google.com/store/apps/details?id=com.instagram.android", "Social", None,
                  [2, 3, 4, 5, 6, 7, 9, 11, 12, 13, 14, 1, 8, 15, 16], instagram))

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
     dim("SPENDING", 1.5, ids(13), "Optional paid features exist.", "Only the 'basic features are free' terms statement was verified.", "Do not store a card on the child's account.", []),
     dim("ENGAGEMENT", 3.0, ids(15, 16, 17), "Always-on chat and voice. Discord says it is still considering time-management and screen-time approaches for teens, and Family Center shows guardians a teen's total call minutes.",
         "No verified time-limit or quiet-hours feature was found; Family Center reports call minutes but does not limit them.", "Agree family rules about time; use Family Center to see call minutes.", []),
    ]
apps.append(build("discord", "com.discord", "discord", "Discord", "Discord Inc.", "https://play.google.com/store/apps/details?id=com.discord", "Messaging", 13,
                  [0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 12, 13, 14, 15, 16, 17], discord))

# ---- Duolingo: no hard minimum age stated by Duolingo itself. ENGAGEMENT rests on one blog post about streaks.
def duolingo(ids):
    p = "duolingo"
    return [
     dim("PRIVACY", 2.5, ids(0, 1, 2), "Profiles are public by default; children's data is collected under COPPA for internal operations only.", "Only the privacy policy was collected; practices for older teens were not assessed.", "Make the profile private.",
         [mit(p, 1, "PRIVACY", ids(0, 1), 0.2, ON, "Child users may sign up with a username not tied to their real name; data from under-13s is collected solely for internal operations.", [U13])]),
     dim("SECURITY", 3.0, ids(10, 11), "A news report says about 2.6 million user records were scraped from public profiles through an exposed API (2023).",
         "The report says the API was still open at publication; whether it was later closed was not verified. Sources are news reports, not Duolingo or a regulator.", "Use a unique password.", []),
     dim("STRANGER_CONTACT", 2.5, ids(2, 3, 4, 5), "Public profiles, leaderboards and follows make users visible to others.", "Protections described are for child users; their precise age scope was not reconciled with the help center.", "Keep the profile private and review who follows the child.",
         [mit(p, 2, "STRANGER_CONTACT", ids(3), 0.3, ON, "Child users can be found only by exact username or referral link.", [U13]),
          mit(p, 3, "STRANGER_CONTACT", ids(4), 0.2, ON, "Child users are shown under a random fake name on leaderboards.", [U13])],
         traits=["PUBLIC_PROFILE_DEFAULT"]),
     dim("CONTENT", 2.0, ids(6), "Limited user-generated content.", "Only a community-guidelines statement was collected.", "Review community features together.", []),
     dim("SPENDING", 3.0, ids(7, 8), "Subscriptions auto-renew and gems can be bought with real money.", "Practices for purchases by minors were not found.", "Do not store a card; check subscriptions regularly.", []),
     dim("ENGAGEMENT", 3.5, ids(14, 15, 16), "Duolingo describes streaks as a number meant to hold learners accountable to practicing every day, and offers Streak Freezes to protect a streak.",
         "No verified source on turning reminders off or on parental time limits was found.", "Talk about streak pressure and agree a daily time budget.", []),
    ]
apps.append(build("duolingo", "com.duolingo", "duolingo", "Duolingo", "Duolingo, Inc.", "https://play.google.com/store/apps/details?id=com.duolingo", "Education", None,
                  [0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 11, 13, 14, 15, 16], duolingo))

# ---- WhatsApp: only 1 of 16 claims could be machine-verified (Meta blocks automated fetching). Not assessed.
w = load("whatsapp")
wev = [ev_obj("com.whatsapp", "whatsapp", i, e) for i, e in enumerate(w["evidence"]) if e["verification"] == "VERIFIED"]
apps.append({"identity": {"packageName": "com.whatsapp", "developer": "WhatsApp LLC", "displayName": "WhatsApp", "storeUrl": "https://play.google.com/store/apps/details?id=com.whatsapp"},
             "category": "Messaging", "minimumAge": None, "isDemo": False, "evidence": wev, "dimensions": [], "reviewThemes": [],
             "assessmentNote": NOTE + " Most WhatsApp help-center and policy pages could not be fetched for verification, so only one claim is included."})

json.dump({"revision": "real-2026-11-14", "apps": apps}, open(OUT, "w"), indent=1, ensure_ascii=False)
print("wrote", os.path.relpath(OUT), [(a["identity"]["displayName"], len(a["evidence"]), len(a["dimensions"])) for a in apps])
