# Daily Check-In

An Android accessibility helper for daily check-ins and monthly ShopeePay JomPAY bill preparation. Built with Java and Android platform widgets, without third-party app libraries.

> **Read before installing:** This app uses sensitive accessibility permissions. Banking apps or security software may flag the app or its permissions as risky and may restrict banking access. Automatic accessibility switching does not guarantee compatibility or safety. Install and use at your own risk. Read the [installation guide and risk warnings](INSTALL.md) and the [disclaimer and limitation of liability](DISCLAIMER.md) before proceeding.

## Install on another phone

**[Download the signed APK (v1.0.4)](https://github.com/autober/daily-checkin/releases/download/v1.0.4/DailyCheckIn-v1.0.4.apk)** · [Release notes and SHA-256 checksum](https://github.com/autober/daily-checkin/releases/latest)

Read the warnings above before opening the APK on your Android phone. No source build is required. The repository and release downloads are public; no GitHub account or invitation is required.

Follow [INSTALL.md](INSTALL.md) for direct installation, permissions, bill setup, safe first test and removal instructions. The APK contains no prefilled personal bill details; configure your own references on a fresh installation. A compatible update preserves that user's existing saved details and settings. The APK includes the three bill slots, not the owner's saved account data. Automatic accessibility switching still requires the optional one-time computer setup described in the guide.

## Features

- **Daily:** choose the Malaysian versions of Shopee, Starbucks and ShopeePay independently; adjust the daily run time and review results. Versions for other regions are not configured or verified.
- **Run history:** on Daily, see the last seven days at a glance, then open the full list (up to 100 attempts) of check-ins and bill preparation, with times, clear outcomes and next steps. Bill preparation is never labelled as a completed payment.
- **Bills:** every bill goes through JomPAY in the ShopeePay app. Configure up to three monthly bills with JomPAY biller code, Ref-1 and optional Ref-2. Each bill has its own on/off switch.
- On the 1st, preparation follows daily check-ins at the shared run time. After paying, the user can select **I've paid** to prepare the next enabled, unpaid bill.
- Light and dark themes, selected using the moon/sun button in the header.
- **Help & feedback** on Daily shows the installed app version and links to setup help, bug reports and improvement suggestions. Reports are public; no device or bill data is automatically attached.
- Scheduled runs wait for **Proceed** or **Later (1h)**. Swiping the prompt away counts as **Later**. Ignoring it never starts a run. With automatic switching configured, accessibility is off while waiting for your choice.

The helper fills JomPAY details and presses **Check Bill** once. Amount entry, checkout, confirmation, payment and PIN entry remain manual. It cannot verify payment success. Fingerprint authentication also remains manual.

<img src="docs/images/app-overview.png" width="640" alt="Daily Check-In overview: choose daily apps, prepare up to three monthly bills, and review and pay manually." />

*Illustrative demo. For step-by-step setup and permission warnings, see the [installation guide](INSTALL.md).*

## Privacy

This repository contains source code and synthetic scheduling tests. It does not include bill references, account data, device identifiers, screenshots, local configuration, signing keys or existing device preferences. Configure bills separately inside the app. Provider biller codes in the source are public service identifiers, not customer account references.

The visual guides use generated demo illustrations, not personal device screenshots or saved bill data.

Run history stays on the phone and records only fixed task/status codes and timestamps, without screen text or bill references. Older last-run logs are removed on update; new history starts with new attempts.

Bill details are stored in private app preferences and Android backup is disabled. Do not commit preference exports or screenshots showing personal information. Local instructions and build outputs are ignored by Git.

The shared source uses the neutral package identifier `com.dailycheckin.app`. Builds from this repository install separately from versions with a different package identifier; existing device data is not imported automatically.

## Feedback and bug reports

**[Report a bug](https://github.com/autober/daily-checkin/issues/new?template=bug_report.yml)** · **[Suggest an improvement](https://github.com/autober/daily-checkin/issues/new?template=improvement.yml)** · [Browse existing reports](https://github.com/autober/daily-checkin/issues)

Use the templates to describe the problem or suggestion. Bug reports ask for the app and Android versions, reproduction steps, and expected versus actual results. Screenshots are optional. Submitting an issue requires a GitHub account; downloading the APK does not.

**Issues and attachments are public.** Never post bill references, account details, payment receipts, balances, names, contact information, passwords, PINs, OTPs, tokens, device serials or IMEIs. Use placeholders, and crop or fully redact screenshots, QR codes, barcodes and notification previews. Do not upload full accessibility dumps, preference exports or unreviewed logs. The forms include a required privacy checklist, but cannot detect or remove secrets for you.

Do not make a payment or tap **I've paid** to reproduce a bug. Do not disclose security vulnerabilities or exploit details in a public issue; use a private reporting channel where available. For setup questions, read [INSTALL.md](INSTALL.md) first.

## Build

Use a JDK compatible with Android Gradle Plugin 8.13 and install Android SDK platform `android-37.0`. Set `ANDROID_HOME` to your SDK directory or create an untracked `local.properties` with `sdk.dir`.

```powershell
.\gradlew.bat assembleDebug
```

Development APKs are generated under `build/outputs/apk/debug/`. Signed, non-debuggable APKs are distributed as [GitHub Release assets](https://github.com/autober/daily-checkin/releases), not committed to source. Release signing keys and passwords are never published.

For a signed release build, maintainers provide `DAILY_CHECKIN_KEYSTORE`, `DAILY_CHECKIN_STORE_PASSWORD`, `DAILY_CHECKIN_KEY_ALIAS` and `DAILY_CHECKIN_KEY_PASSWORD` in the build environment, then run `.\gradlew.bat assembleRelease '-PreleaseVersion=1.0.4'`. Without these variables, release output is unsigned and is not the downloadable signed artifact. Keep the signing key secure and backed up privately; future same-package updates require the same signing identity and an appropriate increased version code.

## Device setup

Do not grant permissions without reading the [permission risks and setup instructions](INSTALL.md#4-understand-and-choose-permissions). The device must be unlocked for a run. Tap **Proceed** to start; **Later (1h)** postpones the prompt. Failed daily check-ins have a limited retry policy and require Proceed again.

## Scheduling checks

Run with a JDK on your PATH:

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/BillSchedule.java tests/com/dailycheckin/app/BillScheduleTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.BillScheduleTest
```

There are 27 checks covering monthly dates, rollover, paid records, disabled bills and next-bill selection.

Explicit Proceed approval has 13 additional checks for unanswered prompts, stale actions, single-use approval and delayed service starts:

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/RunApproval.java tests/com/dailycheckin/app/RunApprovalTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.RunApprovalTest
```

Run-history policy has 53 checks covering retention, safe codes, interrupted attempts and the distinction between bill preparation and payment:

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/HistoryEntry.java tests/com/dailycheckin/app/HistoryEntryTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.HistoryEntryTest
```

## Limitations

- Third-party app screens can change. Ambiguous fields and unsupported screens stop preparation for manual completion.
- Automatic bill preparation is attempted on the 1st only. Subsequent bills depend on the user's **I've paid** action.
- The complete monthly alarm flow, every error/popup state and payment-to-next-bill handoff have not all been verified on physical devices.
- The v1.0.4 checks passed: Android lint (no errors), 27 scheduling, 13 explicit approval and 53 history policy checks. The Proceed prompt, swipe-to-postpone, rescheduling after a restart, run history, Help & feedback and the Bills screen were checked on one Android phone using a build of the same code with a different package name. The physical-device scenarios listed above remain incomplete.
