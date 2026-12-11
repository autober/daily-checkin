# Install Daily Check-In on your phone

## 1. Read the risks first

**Do not install or grant permissions unless you understand and accept the risks and have read [DISCLAIMER.md](DISCLAIMER.md). If reliable banking access is essential, the safest choice is to leave this helper uninstalled on that banking device.**

- **Banking compatibility:** banking apps or security software may flag this helper, its accessibility permissions, developer options or USB debugging as risky. A bank may warn you or prevent access until the condition is addressed. This is a compatibility risk, not a claim that a bank has specifically classified this project as malware. For example, [Maybank explains that accessibility-enabled apps can prevent access to MAE](https://www.maybank2u.com.my/maybank2u/malaysia/en/personal/security-enhancement/accessibility-mode.page), and separately documents [developer-mode security warnings](https://www.maybank2u.com.my/maybank2u/malaysia/en/personal/security-enhancement/developer-mode.page). Follow your bank's current security instructions; do not bypass its protections.
- **Sensitive screen access:** Android accessibility services can read accessible screen content and interact with other apps. Granting access creates a real privacy and device-control risk. See [Google's restricted-settings explanation](https://support.google.com/android/answer/12623953?hl=en-GB). Only use a build and source you trust.
- **Powerful additional permission:** automatic switching requires `WRITE_SECURE_SETTINGS`. Android describes this as permission to read or write secure system settings and says it is not for ordinary third-party use. It is broader than a simple check-in permission. See the [Android permission reference](https://developer.android.com/reference/android/Manifest.permission#WRITE_SECURE_SETTINGS). The grant persists until revoked or the app is uninstalled; disconnecting USB does not revoke it.
- **Automation mistakes and interruption:** third-party layouts, popups, translations and updates can change. The helper can fail, tap an unintended control, interrupt what you are doing, or miss a scheduled run. Reopening ShopeePay may interrupt an unfinished payment. Keep independent bill reminders and supervise use.
- **Financial consequences:** wrong references, duplicate manual payments, missed bills, late fees, unavailable banking, data loss, account restrictions or other losses are possible. No reward, completed check-in, bill lookup, successful payment or uninterrupted access is guaranteed.
- **No automatic payment:** the intended bill flow fills references and presses **Check Bill** once. You must check the biller, references, amount and any fees yourself and handle checkout, confirmation, PIN and payment. Intended safeguards do not eliminate software risk. The app does not know whether a payment succeeded.

The helper is designed to switch its accessibility service off when idle when automatic switching is configured. **That behavior is not a security guarantee and may not satisfy a bank or device security policy.** Other permissions and developer settings may still matter.

<img src="docs/images/permissions-safety.png" width="640" alt="Accessibility setup options and safety: manual setup or optional computer setup; screen access, banking restrictions and manual payment responsibilities." />

*Illustrative guide. Phone screens may differ; follow the written instructions and your device's security prompts.*

## 2. Download the APK or build the source

### Option A: install the signed APK directly

<img src="docs/images/installation.png" width="640" alt="Four installation steps: read the warnings, download the APK from GitHub Releases, install only from a trusted source, then choose apps and enter your own bill references." />

*The image summarizes installation. The detailed steps and optional computer setup are below.*

1. On your Android phone, open this public repository or the release link below. No GitHub account or invitation is required.
2. Read the risk warnings above and the [disclaimer](DISCLAIMER.md).
3. Open [the v1.0.4 release](https://github.com/autober/daily-checkin/releases/tag/v1.0.4) and download **DailyCheckIn-v1.0.4.apk** from Assets. [Direct APK download](https://github.com/autober/daily-checkin/releases/download/v1.0.4/DailyCheckIn-v1.0.4.apk).
4. Finish any ongoing payment, then open the APK in the phone's browser or file manager. If Android asks whether that particular app may install unknown apps, enable that permission only if you deliberately trust this source, then turn it off again after installation. Do not disable Play Protect or ignore an unexplained security warning.
5. Open **Daily Check-In** and continue with the permissions and configuration sections below. No computer or compilation is needed just to install this APK. The optional automatic accessibility-switching setup in section 4 still needs a trusted computer; manually enabled accessibility must be turned off by you after use.

The release APK is signed, has debugging disabled, uses package `com.dailycheckin.app` and requires Android 8.0 / API 26 or newer. It contains no prefilled personal bill references, account data or phone settings. Each user must enter their own details on a fresh installation; a compatible update preserves existing local details and settings.

The configured third-party apps are the Malaysian versions of Shopee, Starbucks and ShopeePay. Versions for other regions are not configured or verified.

The release also includes `SHA256SUMS.txt`. To verify a downloaded file on Windows, compare its hash with the listed value:

```powershell
Get-FileHash .\DailyCheckIn-v1.0.4.apk -Algorithm SHA256
```

Only obtain the APK from the repository's release page or a maintainer you already trust. A checksum verifies that two files match; it does not establish that software is safe or that a mirror is trustworthy. Bank and Android security warnings still apply to a signed APK.

### Option B: build the source yourself

Requirements:

- An Android phone running Android 8.0 / API 26 or newer. This minimum does not guarantee compatibility with every device or third-party app.
- A computer you control, Git, Android Studio or an equivalent Android SDK setup, and a compatible JDK.
- Android SDK platform `android-37.0`, as specified by this project's build file, and Android SDK Platform-Tools (`adb`).
- Internet access to download this public repository or its release APK.

The source tree does not contain a prebuilt APK; signed downloads are attached separately to GitHub Releases. Building from source is optional. Do not install APKs from unknown mirrors or chat forwards.

Windows PowerShell example:

```powershell
git clone https://github.com/autober/daily-checkin.git
Set-Location daily-checkin
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA/Android/Sdk"
.\gradlew.bat assembleDebug
```

Install the required SDK platform using Android Studio's SDK Manager if it is missing. An untracked `local.properties` with `sdk.dir` can be used instead of `ANDROID_HOME`.

The generated debug APK is `build/outputs/apk/debug/DailyCheckIn-debug.apk`. This is a development build. Protect your computer and local signing keys; do not commit or distribute signing keys, environment credentials, preference exports or personal screenshots.

## 3. Install over USB

This section is optional if you already installed the downloaded APK directly.

1. Finish or cancel any banking/payment activity on the phone before installation or testing.
2. Enable Developer options and USB debugging on your own phone, connect it to your trusted computer, and approve its USB-debugging authorization prompt.
3. Identify the correct phone and install the APK. Replace `DEVICE_SERIAL` below with the serial shown on your computer; do not publish it.

```powershell
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
& $adb devices -l
& $adb -s DEVICE_SERIAL install -r .\build\outputs\apk\debug\DailyCheckIn-debug.apk
```

If the phone asks you to approve installation, review and approve it yourself. Do not disable Play Protect or other security protections to force an installation. Stop if you do not trust the build or understand a warning.

The repository uses package `com.dailycheckin.app`. It installs separately from builds with another package identifier and cannot automatically inherit their data. A same-package upgrade also needs compatible signing; if an upgrade reports a signature mismatch, obtain a build signed with the original key rather than immediately uninstalling and losing saved settings.

Reinstalling an already configured app while a task is due can bring the **Proceed** prompt back. Do not install an update during an unfinished payment.

## 4. Understand and choose permissions

Open **Daily Check-In** and allow notifications for scheduled prompts and results. Scheduled runs require you to tap **Proceed**; they do not start if you ignore the prompt. If notifications are denied or hidden, you may not see that action or a payment handoff. You can still start a run explicitly from the app.

Choose one accessibility setup:

### Automatic switching — additional privileged access

Only after reading the risks above, grant the additional permission from your trusted computer. Even if you installed the APK directly and skipped section 3, this optional setup needs Android SDK Platform-Tools on the computer. Enable USB debugging on your phone, connect it and approve that trusted computer's debugging prompt. In PowerShell, set the path to `adb`, check that it exists and list connected devices:

```powershell
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
if (!(Test-Path -LiteralPath $adb)) {
    throw 'Install Android SDK Platform-Tools, then set $adb to the full path of adb.exe.'
}
& $adb devices -l
```

If Platform-Tools is installed elsewhere, change `$adb` to that location. Replace `DEVICE_SERIAL` below with the serial listed for your phone. It must show `device`, not `unauthorized` or `offline`. Then run:

```powershell
& $adb -s DEVICE_SERIAL shell pm grant com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS
```

The helper can then enable its accessibility service for a run and disable it when idle. Check that the service is actually off before opening a banking app. A blocked or interrupted run may require you to disable accessibility manually. Some devices may refuse this grant; do not root a phone or bypass device security to force it.

### Manual accessibility — no additional secure-settings grant

You can enable **Daily Check-In** under the phone's Accessibility settings yourself. Without the secure-settings grant, unattended switching is unavailable and the service may remain enabled; turn it off yourself after use. Banking compatibility risks still apply. This is not equivalent to fully configured automatic operation.

If Android restricts access to a sideloaded app's settings, first read [Google's explanation](https://support.google.com/android/answer/12623953?hl=en-GB). Allow restricted settings only if you have deliberately chosen to trust this app; otherwise stop installation. Never override a bank's security block.

After setup, disconnect the phone and turn off USB debugging. Revoke the computer's USB-debugging authorization if it is no longer needed. Developer options may also need to be disabled under your bank's policy. These steps do not revoke the app's secure-settings grant.

## 5. Configure this phone

### Daily

- Choose independently whether the Malaysian versions of Shopee, Starbucks and ShopeePay should be checked in. Install and sign in to the official apps you intend to use. Apps for other regions may have different package identifiers and screens and are not configured or verified here.
- Tap **Change time** (on Daily or Bills) to choose the shared run time. Daily and monthly preparation use the same time, based on the phone's local clock.
- Use the header moon/sun icon for the theme.
- Scroll to **Help & feedback** for the installed version, setup help, bug reports and improvement suggestions. Links open your browser; nothing is submitted automatically. Never put private references or account details in a public report.

### Bills

1. Add your own biller code and Ref-1, and Ref-2 if your provider requires it. Copy them from your actual bill; public biller codes are not customer references. To change a saved bill, tap **Edit** on its card.
2. Up to three bills are supported. Each bill has an individual switch; paused bills are skipped. The top switch controls the monthly automatic schedule.
3. Confirm all details before selecting **Prepare bill**. The helper fills the JomPAY form, selects an exact biller-code result and presses **Check Bill** once, then leaves the remaining steps to you.
4. Enter and review the amount yourself, check for fees or an existing payment, and decide whether to pay. Never share a bank password, PIN or OTP with the helper or maintainers.
5. Select **I've paid** only after the official payment app confirms success. This records the bill as paid and may open the next enabled unpaid bill. It does not make or independently verify a payment. Do not use it as a test button.

Each phone stores its own settings. Paid records are not synchronized across phones. If the same bill is configured on multiple devices, check the provider's payment history before paying to avoid duplicates. Do not copy another person's references or upload personal details to this repository.

## 6. First test and ongoing use

- Choose a time when you are not making a payment or using a banking app. Keep the phone unlocked, supervise the run and be ready to authenticate manually if ShopeePay asks for a fingerprint.
- At the scheduled prompt, tap **Proceed** to start or **Later (1h)** to be reminded later. Swiping the prompt away counts as **Later**. After a phone restart or app update, a check-in that is still due asks again. There is no 60-second countdown and no automatic start when the prompt is ignored. Automatic accessibility switching leaves the service off while awaiting your choice.
- Start with one daily app enabled and use **Check in now**. Check the official app's result yourself.
- For bill preparation, stop at the lookup/review stage if you only want to test. Do not enter an amount, proceed through checkout, authorize a payment or mark paid for a test.
- Verify the helper's accessibility service is off after the run. If your banking app warns, follow the steps below rather than repeatedly running the helper.
- The monthly attempt is on the 1st at the configured time, after daily check-ins. A locked phone, denied notifications, battery restrictions or changed screens can prevent completion. Subsequent bills depend on **I've paid**. A missed or failed monthly attempt may need manual preparation; do not rely on the helper as your only bill reminder.

## 7. If a bank flags the app, or you want to stop

1. Pause the daily app switches and the master monthly switch. Do not start another run.
2. Turn off **Daily Check-In** in Android Accessibility settings. If a run was interrupted, verify the service has stopped.
3. If the additional permission was granted, revoke it from your trusted computer:

```powershell
& $adb -s DEVICE_SERIAL shell pm revoke com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS
```

4. Turn off USB debugging and, if required by the bank, Developer options. Follow the bank's official instructions, which may include uninstalling the helper. Contact the bank through an official channel if access remains blocked. Disabling this service is not a promise that access will be restored.
5. To remove the helper, uninstall it through Android settings, or use the following command. **Uninstalling deletes this app's locally saved bill details and settings.**

```powershell
& $adb -s DEVICE_SERIAL uninstall com.dailycheckin.app
```

Never conceal the helper, rename it to evade detection, or bypass bank/Android security controls. If you suspect a financial account has been compromised, stop using the helper and contact the provider through its official security process.

## Review run history

Open **Daily → Run history** to review check-ins and bill preparation from the last seven days (up to 100 attempts). Each entry shows its time, outcome and a suggested next step when needed. “Bill ready for review” means preparation only; verify and pay manually in ShopeePay. An interrupted attempt does not prove success or failure: check the official app before retrying.

History stays on your phone and contains no screen text or bill references. New history starts after this update; older last-run logs are removed. Nothing is attached automatically to feedback. Review and redact any screenshot before posting it publicly.
