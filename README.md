# Phone Mouse

An Android app that turns a phone into a Bluetooth HID mouse. It sends relative mouse movement, left/middle/right button, and vertical scroll reports directly over Bluetooth, with no computer companion app or network connection required.

> Bluetooth HID Device support varies by phone manufacturer and system software. Android 9 (API 28) is the minimum, but not every phone exposes the system HID Device profile; test on the intended phone before relying on it.

## Develop in VS Code

### Prerequisites

- Windows, macOS, or Linux; VS Code and the Kotlin extension are optional editing aids.
- JDK 17 (the Android Gradle Plugin requires JDK 17).
- Android SDK Platform 36 and Android SDK Build-Tools 35.0.0 or newer. Install them through Android Studio's SDK Manager or the standalone SDK command-line tools; Android Studio itself is not required after the SDK is installed.
- A USB-connected Android phone with USB debugging enabled for install/run, or use a device already attached to `adb`.

Set `ANDROID_HOME` to the SDK directory (for example, `%LOCALAPPDATA%\Android\Sdk` on Windows, `$HOME/Android/Sdk` on Linux, or `$HOME/Library/Android/sdk` on macOS) and add its `platform-tools` directory to `PATH`. If needed, create a local-only `local.properties` containing `sdk.dir=<absolute SDK path>`; this file is ignored by Git.

The checked-in Gradle wrapper pins the Gradle version. On Windows, use PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

On macOS/Linux, first make the wrapper executable with `chmod +x gradlew`, then use `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, and `./gradlew installDebug`. Open the repository root in VS Code, use its integrated terminal, and run the wrapper command. The debug APK is written under `app/build/outputs/apk/debug/`.

## Use the mouse

1. Grant the nearby Bluetooth permission when prompted, then turn Bluetooth on if necessary.
2. Tap **Pair a computer** and approve Android's temporary discoverability prompt. Discoverability is requested for five minutes; Android controls and may limit the actual duration.
3. During that window, use the computer's Bluetooth settings to pair with **Phone Mouse**.
4. Return to the app, refresh **Paired computers**, and tap **Connect** for that computer. Keep the app available while using the mouse.
5. Drag the touchpad to move the cursor; tap to left-click; press and hold a mouse button to hold it; swipe the side strip to scroll. Revoke Bluetooth access or disconnect from either device when finished.

The app only lists devices already paired through Android. It does not scan for nearby computers.

## Tests and release preparation

Run `testDebugUnitTest` for the HID report encoder tests and `assembleDebug` to compile/package the app. Validate pairing and cursor/buttons/scroll on the actual phone and host operating systems: HID Device availability and host pairing behavior depend on OEM/system support and cannot be confirmed by JVM unit tests alone.

Before any future Play submission, review current Play policies and target-SDK requirements (the app currently targets API 36), provide accurate privacy/data-safety and store-listing details, test a signed release build on devices, and configure a private release keystore. Never commit keystores, passwords, signing properties, or generated release bundles to the repository. This repository is not published or deployed by these instructions.
