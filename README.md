# Daily Check-In

An Android accessibility helper for daily check-ins and monthly ShopeePay JomPAY bill preparation. Built with Java and Android platform widgets, without third-party app libraries.

## Features

- **Daily:** choose Shopee, Starbucks and ShopeePay independently; adjust the daily run time and review results.
- **Bills:** configure up to three monthly bills with biller code, Ref-1 and optional Ref-2. Each bill has its own on/off switch.
- On the 1st, preparation follows daily check-ins at the shared run time. After paying, the user can select **I've paid** to prepare the next enabled, unpaid bill.
- Light and dark themes, selected using the moon/sun button in the header.

The helper fills JomPAY details and presses **Check Bill** once. Amount entry, checkout, confirmation, payment and PIN entry remain manual. It cannot verify payment success. Fingerprint authentication also remains manual.

## Privacy

This repository contains source code and synthetic scheduling tests. It does not include bill references, account data, device identifiers, screenshots, local configuration, signing keys or existing device preferences. Configure bills separately inside the app. Provider biller codes in the source are public service identifiers, not customer account references.

Bill details are stored in private app preferences and Android backup is disabled. Do not commit preference exports or screenshots showing personal information. Local instructions and build outputs are ignored by Git.

The shared source uses the neutral package identifier `com.dailycheckin.app`. Builds from this repository install separately from versions with a different package identifier; existing device data is not imported automatically.

## Build

Use a JDK compatible with Android Gradle Plugin 8.13 and install Android SDK platform `android-37.0`. Set `ANDROID_HOME` to your SDK directory or create an untracked `local.properties` with `sdk.dir`.

```powershell
.\gradlew.bat assembleDebug
```

The APK is generated under `build/outputs/apk/debug/`. The repository does not include a release signing key or prebuilt APK.

## Device setup

Install the APK and allow notifications. For automatic accessibility switching, grant the app its requested secure-settings permission once from an authorized USB-debugging computer:

```powershell
adb shell pm grant com.dailycheckin.app android.permission.WRITE_SECURE_SETTINGS
```

The permission allows the helper to enable its accessibility service for a run and disable it when idle. Accessibility can also be enabled manually in Android settings. The device must be unlocked for a run. The prompt offers Skip and Later; failed daily check-ins have a limited retry policy.

## Scheduling checks

Run with a JDK on your PATH:

```powershell
javac -d build/bill-policy-tests src/main/java/com/dailycheckin/app/BillSchedule.java tests/com/dailycheckin/app/BillScheduleTest.java
java -cp build/bill-policy-tests com.dailycheckin.app.BillScheduleTest
```

There are 27 checks covering monthly dates, rollover, paid records, disabled bills and next-bill selection.

## Limitations

- Third-party app screens can change. Ambiguous fields and unsupported screens stop preparation for manual completion.
- Automatic bill preparation is attempted on the 1st only. Subsequent bills depend on the user's **I've paid** action.
- The complete monthly alarm flow, every error/popup state and payment-to-next-bill handoff have not all been verified on physical devices.
- Android lint validation has not been completed.
