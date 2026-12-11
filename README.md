# Daily Check-In

**Never miss a daily check-in again, and get your monthly bills ready in one tap.**

Daily Check-In is a free Android app. Every day it opens Shopee, Starbucks and ShopeePay and collects your check-in rewards for you. Once a month it fills in your JomPAY bill in ShopeePay so it's ready for you to pay.

<img src="docs/images/app-overview.png" width="640" alt="Daily Check-In overview: choose daily apps, prepare up to three monthly bills, and review and pay manually." />

> ⚠️ **Before you install:** this app needs accessibility access to tap through other apps for you. Some banking apps don't like that and may refuse to open. Please read the [risks](INSTALL.md#1-read-the-risks-first) and the [disclaimer](DISCLAIMER.md) first. Use at your own risk.

## 🚀 Get started in 3 steps

1. **[Download the app (v1.0.4)](https://github.com/autober/daily-checkin/releases/download/v1.0.4/DailyCheckIn-v1.0.4.apk)** on your Android phone. No account needed.
2. **Open it and install.** Android 8.0 or newer.
3. **Follow the [setup guide](INSTALL.md)** to turn on permissions and pick your apps.

## 🤖 Let your AI assistant check it first

Not sure if it's safe? Paste this into an AI coding assistant that can use your computer (Claude Code, Codex, Cursor or similar). It reviews the code, explains the risks in plain English, and then walks you through installing.

```text
I want to install the Android app "Daily Check-In" from
https://github.com/autober/daily-checkin on my phone. Please help me in two parts.

PART 1 - Security review (do this first, change nothing on my phone):
1. Clone the repo into a new empty folder and read the code yourself.
   Don't run any scripts from it yet.
2. Check AndroidManifest.xml: list every permission and explain each in plain English.
   Confirm whether the app can use the internet.
3. Read the accessibility service code. Tell me which apps it acts on, what it
   reads from the screen, what it taps, and whether it could ever enter an amount,
   confirm a payment or type a PIN.
4. Check what data it saves on the phone and whether any of it leaves the phone.
5. Look for anything suspicious: hidden network calls, obfuscated code, code
   loaded at runtime, or anything that doesn't match the README.
6. Give me a short verdict: safe to install or not, the main risks
   (especially for my banking apps), and anything you couldn't check.
Then stop and wait for my go-ahead.

PART 2 - Install (only after I say yes):
1. Either download the signed APK from the GitHub release and check its SHA-256
   against SHA256SUMS.txt, or build it from the source you reviewed.
   Tell me which you recommend and why.
2. Guide me step by step through INSTALL.md: USB debugging, installing, and the
   optional WRITE_SECURE_SETTINGS permission. Explain each step before I do it
   and ask before running any command that touches my phone.
3. Remind me to turn USB debugging off afterwards.

Rules: never ask for or type my bill numbers, passwords, PINs or OTPs. I enter
those myself in the app. Don't post my phone's serial number anywhere.
Keep your answers short and simple.
```

An AI review helps, but it isn't a guarantee. The [risks](INSTALL.md#1-read-the-risks-first) still apply.

## ⚙️ How it works

### ☀️ Every day

1. At your chosen time, you get a notification.
2. Tap **Proceed** to start, or **Later** to be reminded in an hour.
3. The app checks in for you, then tells you how it went.

Nothing runs unless you tap **Proceed**.

### 💡 Once a month (on the 1st)

1. The app opens ShopeePay → JomPAY and fills in your bill details.
2. It stops at the bill page. **You** enter the amount and pay.
3. Tap **I've paid**, and the next bill gets ready.

**The app never pays for you.** It can't see your PIN, and it doesn't know if a payment went through.

## ✨ Features

| | |
|---|---|
| ✅ **Daily check-ins** | Shopee, Starbucks, ShopeePay (Malaysia). Switch each on or off. |
| 🧾 **Up to 3 bills** | Any JomPAY biller, e.g. TNB, Unifi, Indah Water. |
| 🔔 **Always asks first** | Proceed or Later. Ignore it and nothing happens. |
| 📅 **Run history** | See the last 7 days and what to do if something failed. |
| 🌙 **Dark mode** | Tap the moon/sun button. |
| 🔒 **Private** | Everything stays on your phone. |

## 🔒 Your privacy

- Your bill details stay on your phone. Nothing is uploaded.
- History keeps only times and results, never what was on your screen.
- No ads, no tracking, no account.

## 📌 Good to know

- Apps like Shopee sometimes change their screens. If the app gets confused, it stops and you finish by hand.
- Keep your own bill reminders too. Don't rely on this app alone.
- Turning accessibility on and off by itself needs a one-time setup on a computer. You can also switch it on and off yourself. See the [setup guide](INSTALL.md#4-choose-permissions).

## 🙋 Need help?

- 📖 [Setup guide](INSTALL.md)
- 🐞 [Report a bug](https://github.com/autober/daily-checkin/issues/new?template=bug_report.yml)
- 💬 [Suggest an idea](https://github.com/autober/daily-checkin/issues/new?template=improvement.yml)

**Reports are public.** Never post bill numbers, account details, passwords, PINs or OTPs, and blur your screenshots. Please report security problems privately.

---

<details>
<summary><b>👩‍💻 For developers</b></summary>

### 🛠️ Build

Needs a JDK for Android Gradle Plugin 8.13 and SDK platform `android-37.0`. Set `ANDROID_HOME` or add `sdk.dir` to `local.properties`.

```powershell
.\gradlew.bat assembleDebug
```

Output: `build/outputs/apk/debug/`. Signed APKs are only on [Releases](https://github.com/autober/daily-checkin/releases).

Signed release: set `DAILY_CHECKIN_KEYSTORE`, `DAILY_CHECKIN_STORE_PASSWORD`, `DAILY_CHECKIN_KEY_ALIAS` and `DAILY_CHECKIN_KEY_PASSWORD`, then run `.\gradlew.bat assembleRelease '-PreleaseVersion=1.0.4'`. Without them the APK is unsigned. Updates need the same key and a higher version code.

### 🧪 Tests

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/BillSchedule.java tests/com/dailycheckin/app/BillScheduleTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.BillScheduleTest
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/RunApproval.java tests/com/dailycheckin/app/RunApprovalTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.RunApprovalTest
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/HistoryEntry.java tests/com/dailycheckin/app/HistoryEntryTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.HistoryEntryTest
```

Expect 27 bill-date, 13 Proceed-prompt and 53 history checks to pass.

### 📝 Notes

- Package: `com.dailycheckin.app`. Plain Java, no third-party libraries. Android backup is off.
- This repo has no personal data, keys or device settings. Biller codes in the code are public, not account numbers.
- Only the first bill starts by itself; the rest need **I've paid**.
- Not yet fully tested on a real phone: the whole monthly flow, every error or popup, and moving to the next bill after paying.
- v1.0.4: lint clean, all tests pass. Screens checked on one phone with the same code under another package name.
- [Release notes and SHA-256 checksums](https://github.com/autober/daily-checkin/releases/latest)

</details>
