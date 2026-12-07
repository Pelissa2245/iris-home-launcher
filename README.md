# Íris Home

An Android TV launcher for homemade and older TV boxes. It is built with Kotlin and Jetpack Compose and aims to stay light enough for modest hardware, including x86 systems.

Íris Home is a normal Android app. It does not replace the operating system or require a custom ROM. Android must let the user choose it as the Home app.

## Features

- Five app favorites in a dock, with focus scaling and keyboard or remote navigation.
- A five-column app grid with recent apps first, then the remaining apps in alphabetical order.
- A floating app menu for favorites, hiding, moving and uninstalling user apps.
- Separate launcher settings for appearance, wallpaper, favorites, widgets, recent-app access, media and app information.
- Light, Dark and Automatic modes; Glass, Solid and Low Profile styles; 16 accent colors; English and Portuguese.
- Static and animated backgrounds, plus a photo picker that can import images from a folder on the TV box.
- Optional CPU, memory and storage widgets with add, move, reorder and remove controls.
- A home mini-player with app launch and play/pause/previous/next controls when Android media-session access is enabled.
- Quick access to Wi-Fi and Bluetooth system controls. Android limits ordinary apps from directly switching these radios, so Íris Home opens the Android controls for the user.
- A keep-awake mode while Íris Home is the foreground Home app. It requests that Android keep the display awake and holds a Wi-Fi lock while the launcher is visible.

## Permissions

- **Usage Access** lets the app include recently used apps opened outside Íris Home. The user enables it in Android settings.
- **Notification Access** lets the media widget read active media sessions and send playback controls. Android requires the user to enable this access.
- **Nearby devices** access on Android 13+, or location access on Android 10–12, is used to show the Wi-Fi network name and the most recently connected Bluetooth device. Those names stay on the TV box.

Íris Home does not include ads or analytics. Wallpaper files supplied by the project owner are excluded from this repository; import your own images through the app.

## Build

Requirements: JDK 17 and Android SDK 36. The Gradle wrapper downloads the configured build tools and dependencies.

```bash
./gradlew :app:assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions also builds this APK on pushes and pull requests; tagged builds attach it to a GitHub Release.

The APK uses Android's debug signing key. It is suitable for evaluation and sideloading. If Android reports a signature mismatch while updating another build, uninstall that build first. A private release signing key is not included in this public repository.

## Install on a TV box

1. Enable Developer options and **Wireless debugging** on the TV box, or use USB debugging.
2. For Wireless debugging, pair with the pairing address and code shown by the TV:

   ```bash
   adb pair TV_IP:PAIRING_PORT
   adb connect TV_IP:ADB_PORT
   ```

   The pairing port and ADB connection port are different. Use the values shown on the TV; port `5555` is only used by some older setups.
3. Install the APK:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
4. Press Home and choose **Íris Home** as the default launcher.
5. Open **Íris Home Settings** in the app grid to configure permissions and widgets.

The default Android TV launcher is not disabled by the app. Keep it available until Íris Home has launched successfully and has been selected as the default Home app.

## Known Android limits

- Android 10 and later prevent regular apps from enabling or disabling Wi-Fi directly. Wi-Fi opens the system Wi-Fi panel. Bluetooth uses Android's own Bluetooth settings or system enable prompt.
- Android must grant Usage Access and Notification Access through its own settings screens; an ordinary app cannot silently grant them.
- Keep-awake applies while Íris Home is the foreground Home app. The TV box's own firmware may have additional power settings that still need to be changed in Android TV Settings.
- This project has been built locally, but hardware behavior, playback controls and performance still need confirmation on each target ROM and TV box.

## Licensing

Source code is available under the MIT License. The license does not cover third-party assets, trademarks or images users add to their own builds.
