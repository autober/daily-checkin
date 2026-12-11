# Install Daily Check-In

## 1. Read the risks first

**Don't install unless you accept these risks and have read [DISCLAIMER.md](DISCLAIMER.md). If you can't risk losing banking access on this phone, don't install it.**

- **Banks may block you.** Banking apps can treat accessibility apps, developer options or USB debugging as risky and refuse to open. Example: [Maybank on accessibility apps](https://www.maybank2u.com.my/maybank2u/malaysia/en/personal/security-enhancement/accessibility-mode.page) and [developer mode](https://www.maybank2u.com.my/maybank2u/malaysia/en/personal/security-enhancement/developer-mode.page). Follow your bank's rules. Don't get around them.
- **It can see your screen.** Accessibility apps can read and tap other apps. Only use a build you trust. See [Google's explanation](https://support.google.com/android/answer/12623953?hl=en-GB).
- **Optional extra permission.** Automatic on/off needs `WRITE_SECURE_SETTINGS`, a powerful system permission ([Android docs](https://developer.android.com/reference/android/Manifest.permission#WRITE_SECURE_SETTINGS)). It stays until you revoke it or uninstall. Unplugging USB doesn't remove it.
- **It can go wrong.** Apps change their screens. The helper may fail, tap the wrong thing, interrupt you or miss a run. Opening ShopeePay can interrupt a payment in progress. Keep your own bill reminders.
- **Money risk.** Wrong references, double payments, missed bills, late fees or blocked accounts can happen. Nothing is guaranteed.
- **It never pays.** It fills the references and presses **Check Bill** once. You check everything and do the amount, checkout, PIN and payment. It can't tell if a payment worked.

With automatic switching set up, accessibility turns off when idle. **That is not a security guarantee** and may not satisfy your bank.

<img src="docs/images/permissions-safety.png" width="640" alt="Accessibility setup options and safety: manual setup or optional computer setup; screen access, banking restrictions and manual payment responsibilities." />

*Demo picture. Your phone may look different.*

## 2. Get the app

### Option A: download the APK (easiest)

<img src="docs/images/installation.png" width="640" alt="Four installation steps: read the warnings, download the APK from GitHub Releases, install only from a trusted source, then choose apps and enter your own bill references." />

1. On your phone, open [the v1.0.4 release](https://github.com/autober/daily-checkin/releases/tag/v1.0.4) and download **DailyCheckIn-v1.0.4.apk** ([direct link](https://github.com/autober/daily-checkin/releases/download/v1.0.4/DailyCheckIn-v1.0.4.apk)). No account needed.
2. Finish any payment first. Then open the APK.
3. If Android asks to allow installing unknown apps, allow it only if you trust this source, and turn it off again afterwards. Don't turn off Play Protect.
4. Open **Daily Check-In** and go to section 4.

Needs Android 8.0 or newer. Works with the Malaysian versions of Shopee, Starbucks and ShopeePay only. The APK has no bill details in it; updates keep yours.

To check the download on Windows, compare with `SHA256SUMS.txt` on the release page:

```powershell
Get-FileHash .\DailyCheckIn-v1.0.4.apk -Algorithm SHA256
```

A matching checksum means the file wasn't changed, not that it's safe. Only download from the release page.

### Option B: build it yourself

Needs a computer, Git, Android Studio (or the Android SDK with platform `android-37.0` and Platform-Tools) and a JDK.

```powershell
git clone https://github.com/autober/daily-checkin.git
Set-Location daily-checkin
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA/Android/Sdk"
.\gradlew.bat assembleDebug
```

The APK is at `build/outputs/apk/debug/DailyCheckIn-debug.apk`. Never share signing keys, passwords or personal screenshots.

## 3. Install over USB (only for Option B)

1. Finish any payment on the phone.
2. Turn on Developer options and USB debugging, plug in, and approve the prompt on the phone.
3. Replace `DEVICE_SERIAL` with your phone's serial from the first command (don't post it anywhere):

```powershell
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
& $adb devices -l
& $adb -s DEVICE_SERIAL install -r .\build\outputs\apk\debug\DailyCheckIn-debug.apk
```

If you get a signature error when updating, get a build signed with the original key. Uninstalling instead deletes your settings. Reinstalling while a run is due brings back the **Proceed** prompt.

## 4. Choose permissions

Allow notifications, or you won't see the **Proceed** prompt. Runs only start when you tap **Proceed** (or start one in the app).

Then pick one:

### Automatic on/off (needs a computer once)

Turn on USB debugging, plug in and approve the prompt. You need Android Platform-Tools on the computer:

```powershell
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
if (!(Test-Path -LiteralPath $adb)) {
    throw 'Install Android SDK Platform-Tools, then set $adb to the full path of adb.exe.'
}
& $adb devices -l
```

Your phone must show `device` (not `unauthorized` or `offline`). Replace `DEVICE_SERIAL`, then run:

```powershell
& $adb -s DEVICE_SERIAL shell pm grant com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS
```

Now the app turns accessibility on for a run and off afterwards. Check it's off before opening a banking app. If a run gets stuck, turn it off by hand. If your phone refuses the grant, don't root it to force it.

### Manual

Turn on **Daily Check-In** in the phone's Accessibility settings yourself, and turn it off after each use. The bank risks still apply.

If Android blocks the setting for a downloaded app, read [Google's explanation](https://support.google.com/android/answer/12623953?hl=en-GB). Only allow it if you trust the app. Never override a bank's block.

**Afterwards:** unplug, turn off USB debugging, and turn off Developer options if your bank needs it. This doesn't remove the extra permission.

## 5. Set up

### Daily

- Pick which apps to check in (Shopee, Starbucks, ShopeePay). Sign in to them first.
- **Change time** sets one run time for check-ins and bills.
- Moon/sun icon = theme.
- **Help & feedback** has the version and links. Nothing is sent automatically.

### Bills

1. Add the biller code, Ref-1 and (if needed) Ref-2 from your real bill. Tap the pencil to edit.
2. Up to three bills, each with its own switch. The top switch turns the monthly run on or off.
3. **Prepare bill** fills the JomPAY form and presses **Check Bill** once. Then it's your turn.
4. Enter the amount, check fees and past payments, and decide whether to pay. Never give anyone your password, PIN or OTP.
5. Tap **I've paid** only after the payment app shows success. It marks the bill paid and may open the next one. Don't use it as a test.

Each phone keeps its own records. If two phones have the same bill, check the payment history before paying.

## 6. First test

- Pick a time you're not paying anything. Keep the phone unlocked and watch. ShopeePay may ask for your fingerprint.
- At the prompt: **Proceed** starts, **Later (1h)** waits. Swiping it away = Later. After a restart or update it asks again if a run is still due.
- Start with one app and tap **Check in now**. Check the result in that app.
- For a bill test, stop at the review page. Don't enter an amount, pay or tap **I've paid**.
- Check accessibility is off afterwards.
- The monthly run is on the 1st after the check-ins. A locked phone, blocked notifications, battery saver or changed screens can stop it. Don't rely on it as your only reminder.

## 7. If a bank blocks you, or to stop

1. Turn off the daily switches and the monthly switch.
2. Turn off **Daily Check-In** in Accessibility settings.
3. If you gave the extra permission, remove it:

```powershell
& $adb -s DEVICE_SERIAL shell pm revoke com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS
```

4. Turn off USB debugging (and Developer options if the bank asks). Follow the bank's instructions; contact them through official channels if still blocked.
5. To remove the app, uninstall it in Settings or run the command below. **This deletes your saved bill details.**

```powershell
& $adb -s DEVICE_SERIAL uninstall com.dailycheckin.app
```

Never hide or rename the app to dodge a bank's checks. If you think an account was compromised, stop and contact the provider.

## Run history

**Daily → Run history** shows the last 7 days (up to 100 attempts): time, result and what to do next. "Bill ready for review" means ready, not paid. An interrupted run may or may not have worked: check the app before retrying.

History stays on your phone, with no screen text or bill references. Blur any screenshot before posting it.
