# Daily Check-In

An Android app that does your daily check-ins and gets your monthly ShopeePay JomPAY bills ready to pay. Plain Java, no third-party libraries.

> **Read first:** this app uses accessibility permissions. Banking apps may see that as risky and block access. Use it at your own risk. Read the [install guide and risks](INSTALL.md) and the [disclaimer](DISCLAIMER.md) before installing.

## Install

**[Download the APK (v1.0.4)](https://github.com/autober/daily-checkin/releases/download/v1.0.4/DailyCheckIn-v1.0.4.apk)** · [Release notes and SHA-256 checksum](https://github.com/autober/daily-checkin/releases/latest)

No GitHub account or computer needed. Then follow [INSTALL.md](INSTALL.md).

- The APK has no bill details in it. You enter your own.
- Updating keeps your saved details and settings.
- Turning accessibility on and off by itself needs a one-time computer setup (optional, see the guide).

## What it does

- **Daily:** checks in to Shopee, Starbucks and ShopeePay (Malaysian versions only). Pick which ones and what time.
- **Asks first:** at run time you get a notification with **Proceed** or **Later (1h)**. Swiping it away = Later. Ignoring it never starts a run.
- **Bills:** up to three monthly JomPAY bills (biller code, Ref-1, optional Ref-2), each with its own on/off switch.
- On the 1st, after the daily check-ins, it fills in the first bill and presses **Check Bill** once. Then it stops.
- **You** enter the amount, check out, confirm and pay. The app can't tell if a payment worked.
- After paying, tap **I've paid** to get the next bill ready.
- **Run history:** last 7 days at a glance, up to 100 attempts, with what to do next.
- **Help & feedback:** app version and links to report bugs or suggest ideas.
- Light and dark theme (moon/sun button).

<img src="docs/images/app-overview.png" width="640" alt="Daily Check-In overview: choose daily apps, prepare up to three monthly bills, and review and pay manually." />

*Demo picture. See the [install guide](INSTALL.md) for setup.*

## Privacy

- Everything stays on your phone. Android backup is off.
- History stores only times and fixed status codes. No screen text, no bill references.
- This repo has no personal data, screenshots, keys or device settings. Biller codes in the code are public, not account numbers.
- Package name is `com.dailycheckin.app`. It doesn't share data with other builds.

## Feedback

**[Report a bug](https://github.com/autober/daily-checkin/issues/new?template=bug_report.yml)** · **[Suggest an improvement](https://github.com/autober/daily-checkin/issues/new?template=improvement.yml)** · [See existing reports](https://github.com/autober/daily-checkin/issues)

Needs a GitHub account. **Reports are public.** Never post bill references, account details, receipts, names, passwords, PINs, OTPs or device serials. Blur screenshots. Don't pay or tap **I've paid** just to show a bug. Report security problems privately, not in an issue.

## Build

Needs a JDK for Android Gradle Plugin 8.13 and SDK platform `android-37.0`. Set `ANDROID_HOME` or add `sdk.dir` to `local.properties`.

```powershell
.\gradlew.bat assembleDebug
```

Output: `build/outputs/apk/debug/`. Signed APKs are only on [Releases](https://github.com/autober/daily-checkin/releases).

Signed release (maintainers): set `DAILY_CHECKIN_KEYSTORE`, `DAILY_CHECKIN_STORE_PASSWORD`, `DAILY_CHECKIN_KEY_ALIAS` and `DAILY_CHECKIN_KEY_PASSWORD`, then run `.\gradlew.bat assembleRelease '-PreleaseVersion=1.0.4'`. Without them the APK is unsigned. Updates must use the same key and a higher version code.

## Tests

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/BillSchedule.java tests/com/dailycheckin/app/BillScheduleTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.BillScheduleTest
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/RunApproval.java tests/com/dailycheckin/app/RunApprovalTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.RunApprovalTest
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/HistoryEntry.java tests/com/dailycheckin/app/HistoryEntryTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.HistoryEntryTest
```

Expect 27 bill-date, 13 Proceed-prompt and 53 history checks to pass.

## Limits

- Other apps can change their screens. If a screen looks wrong, the app stops and you finish by hand.
- Only the first bill starts on its own. The rest need **I've paid**.
- Not yet fully tested on a real phone: the whole monthly flow, every error or popup, and moving to the next bill after paying.
- v1.0.4: lint clean, all tests pass. Prompt, history, help and bills screens checked on one phone with the same code under another package name.
