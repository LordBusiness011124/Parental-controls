# 3-minute demo video: shot list and script

Goal: show the hybrid on-device/cloud AI **in the first 45 seconds**, then one story that joins parental controls and security awareness: *a new app appears, the parent finds out, the app is locked until the parent decides, and the parent decides with sources.* Keep it under 3:00 (the contest limit).

## Before you hit record (10 minutes)
- Latest debug APK installed on the Samsung Galaxy S26 Ultra. PIN set (write it down), one child created.
- App Check debug token registered in the Firebase console for this device (Parent → logcat → console).
- Parent → Family: **Strict mode ON**, **Uninstall protection ON**, **Accessibility service ✓ Active**, On-device AI card shows the model is ready (tap download first and wait).
- A second APK ready to install during the video (a harmless test app; `dist/DemoNewGame-test.apk` if you keep it). The lab's install button installs it in seconds.
- Dry-run once without recording. Keep the app in the foreground the whole time (on-device AI only runs in the foreground).
- If Nano says "Unavailable", say so on camera and show the cloud fallback: honest beats staged.

## Script

| Time | On screen | Say |
| --- | --- | --- |
| 0:00–0:15 | App icon, then the Parent home | "When a child asks for a new app, parents have store ratings and guesswork. Family App Check gives them age-specific, source-backed evidence, and tells them the moment a new app shows up." |
| 0:15–0:45 | Parent → Family → On-device AI card ("ready"), then open an app report and point at the label *on-device Gemini Nano* | "All AI goes through Firebase AI Logic with App Check, in hybrid mode: Gemini Nano on this phone first, cloud Gemini only as a fallback. This explanation was written on the device. The safety score is not AI: it comes from a fixed, tested formula." |
| 0:45–1:15 | Child mode → type an app name → live Google Play results → tap one → *Download on Google Play* | "The child searches like in a store. Tapping Download tells the parent and opens Google Play. The child never sees a safety rating; that's for the parent." |
| 1:15–1:50 | Install the second APK. Show the notification. Open the app: **"Ask a parent first"** | "The parent is notified when anything is installed. With strict mode on, a new app is locked until a parent decides. System apps like Phone and Settings are never blocked, and Emergency call is always there." |
| 1:50–2:30 | Parent mode (PIN) → Home: *New apps* and the request → *Safety review* (six dimensions, source quote, "AI explains, code scores") → Allow with a 30-minute limit | "The parent sees what could go wrong and why: every claim has a source and an exact quote checked against the real page. Missing evidence shows as unknown, never as safe. The parent allows it with a limit; nothing is ever approved automatically." |
| 2:30–2:50 | Family tab: *Uninstall protection: On*; flip the accessibility service off and show the *Protection was off* alert | "A determined child will try to switch this off. Android refuses to uninstall it, the Settings pages that switch it off are locked, and if protection goes quiet the parent gets an alert." |
| 2:50–3:00 | Home screen | "It's an honest prototype: best-effort blocking on one phone. Approving from the parent's own phone is next. Thank you." |

## Tips
- Record the phone screen with the lab's tools or your Mac's screen recorder; talk over it afterwards if the audio is noisy.
- Upload to YouTube as **Public**, title it with the project name and #BuildHybridAI.
- If a step fails, cut it. A clean 2:30 beats a stumbling 3:00.
