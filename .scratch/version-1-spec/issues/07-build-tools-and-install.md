# Which tools do we build with, and how do you install and test the app?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: none

## Question

Which language, libraries, project structure and minimum Android and Wear OS versions does me-disc use, and how does it get onto the two devices?

- The devices are a Pixel 8 and a Pixel Watch 3. No other device needs support.
- Known: Android Studio and the Android SDK are installed on the Mac of the user.
- Compare a direct install from the Mac with a private test track on Google Play. Include how the watch app installs and how updates occur.
- Decide which parts have automatic tests, and how to test GPS behavior without a visit to a course.
- From [ticket 03](03-google-map-limits.md): keep the Google API key out of git, restrict it to the signing certificate of each build, and do not use a map ID. Decide how the project does this.

## Answer

The user confirmed these decisions on 2026-12-27.

**me-disc is a native Kotlin project with a phone app, a watch app and shared code. One command on the Mac installs both apps directly with adb. Version 1 does not use Google Play.**

### Install and updates

| Method | Advantages | Disadvantages | Decision |
|---|---|---|---|
| Direct install from the Mac | No fee, account or review. | The user must be at the Mac for each update, and must keep the signing key safe. | Use |
| Google Play internal test | Updates come through Google Play, also away from the Mac. A new build is available in minutes. | A fee of $25, an identity check, and Google can close an account that is not active. | Do not use |

- The phone app and the watch app are two separate installs. The install of one app does not install the other.
- The project has one install command. It builds both release builds and installs one on each device. It names the target device for each install, and gives a clear error if a device is not connected.
- The watch connects through Wi-Fi debugging. The user pairs it with the Mac one time with a code. Wear OS 3 and later do not support debugging through Bluetooth.
- An update is the same command. It replaces the apps and keeps their data. It must never uninstall an app, because that deletes the rounds.
- Both apps always get the same version number, and it increases with each release.
- The user does not update during a round.
- The rule of 12 testers for 14 days applies only to production on Google Play. It does not apply to an internal test.
- The Google rules for developer verification do not stop an install with adb.

If the user selects Google Play later, Google normally signs the app with a different key. Both apps then probably need an uninstall, and an import of the export file from [ticket 06](06-backup-without-a-server.md).

### Signing and identity

- The package name of both apps is `com.andydyer.medisc`. It is permanent. The Data Layer operates only if the package name and the signature of both apps are the same.
- The Android debug key of the Mac (`~/.android/debug.keystore`) signs all builds of both apps. The certificate is valid until 2047-02-07.
- The user keeps a copy of this file in 1Password. On a new Mac, the user puts it back before the first install. This obeys the signing key rule in ticket 06.
- The release build is for real rounds, because a Compose debug build is slower. The debug build is for development. One replaces the other, thus only one is installed at a time.

### Language and libraries

The versions are the newest stable versions on 2026-12-27. No build has proved that they operate together.

| Part | Selection | Version |
|---|---|---|
| Language | Kotlin | 2.5.0 |
| Build | Android Gradle plugin, Gradle | 9.5.3, 9.9.4 |
| Phone screens | Jetpack Compose with Material 3 | BOM 2026.12.00 |
| Watch screens | Compose for Wear OS with Material 3 | 1.7.2 |
| Watch round in progress | Wear ongoing activity | 1.1.1 |
| Database, phone only | Room 3 with KSP | 3.0.3, KSP 2.3.16 |
| Phone and watch messages | Wearable Data Layer (`play-services-wearable`) | 20.0.1 |
| Map, phone only | Maps Compose and the Maps SDK | 10.1.0, 20.1.0 |
| Asynchronous work | Kotlin coroutines | 1.11.0 |
| Message and export formats | Kotlin serialization | 1.13.0 |

- The watch GPS uses the platform `LocationManager`, from [ticket 02](02-watch-own-gps.md).
- There is no framework for dependency injection.
- If two versions do not operate together, use the newest pair that does. This does not need a new decision.

### System versions

- The minimum and the target are API 37 on both devices: Android 17 and Wear OS 7. The user examined both devices and confirmed these versions.
- After a reset or a replacement, the user must update the device before the install.

### Project structure

One repository has three parts:

| Part | Contents |
|---|---|
| `phone` | The phone screens, the database, the map, the export and the backup. |
| `watch` | The watch screens, the foreground service and the watch GPS. |
| `shared` | Pure Kotlin without Android code: the rules of a throw, the distances, circle 1 and circle 2, and the message formats. |

Both apps use the same rules from `shared`, thus the watch can calculate a correct hole score without a connection. The phone still holds the only official copy of the round. Ticket 09 decides how the watch saves the marks that it did not send.

### Automatic tests

- **Fast tests on the Mac:** all rules in `shared`, with the example holes from [ticket 04](04-rules-of-a-throw.md); the database and its migrations; the export and import; and the message queue after a lost connection.
- **Emulator tests:** a small number of key flows, such as one full hole on the phone and one on the watch.
- **No picture comparison tests** of the screens.
- **Automatic tests never run on the real phone or watch.** A test run can uninstall the app and delete the rounds. The test command must select an emulator.

### GPS tests without a course

- Each app gets its positions through one replaceable GPS part. The real part uses the GPS of the device. The test part plays a list of positions.
- The lists include large errors, delays, gaps, and no good position for 10 seconds.
- For a manual check, the emulator plays a route. The phone emulator can load a GPX file. The documentation says that the watch emulator can simulate routes, but does not name GPX files.
- The positions that ticket 08 records become test data.
- An emulator cannot prove that the real watch uses its own GPS, or show its true error. Only ticket 08 can do this.

### Google API key

- The Secrets Gradle Plugin (2.0.1) reads the key from `secrets.properties`. Git ignores this file. The user keeps a copy of the key in 1Password.
- `local.defaults.properties` is in git and contains a false key. Thus a new copy of the project builds, and all tests operate, without the real key. The phone then shows the plain drawing.
- The key is always readable in the installed app. The restriction is the real protection: the package name `com.andydyer.medisc`, the SHA-1 fingerprint of the debug key, and only the Maps SDK for Android.
- One fingerprint is sufficient, because the same key signs all builds.
- Only the phone app contains the key. The project does not use a map ID.
- If the plugin does not operate with the current Android Gradle plugin, the build file reads the same two files itself.

### State of the Mac

- Installed: Android Studio 2026.2 with Java 25, SDK platforms 35 to 37.1, adb 37.0.3, the emulator, and one phone emulator with API 36.
- Absent: a phone system image for API 37, a Wear OS system image, and the SDK command-line tools. The first build task must install them. This needs the approval of the user.

### Not proved yet

- The build with this set of versions.
- The Wi-Fi debugging connection to the Pixel Watch 3. The test app of ticket 08 is the first check.
- The connection between a phone emulator and a watch emulator. Google documents it, but it needs a Google sign-in on the phone emulator. The automatic tests must not depend on it.

### Sources

- Install: [debug a Wear OS app](https://developer.android.com/training/wearables/get-started/debugging), [package Wear OS apps](https://developer.android.com/training/wearables/packaging), [developer verification questions](https://developer.android.com/developer-verification/guides/faq).
- Signature and package name: [Data Layer overview](https://developer.android.com/training/wearables/data/overview).
- Google Play: [test tracks](https://support.google.com/googleplay/android-developer/answer/9845334), [test rules for personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465), [registration](https://support.google.com/googleplay/android-developer/answer/6112435), [accounts that are not active](https://support.google.com/googleplay/android-developer/answer/11605267), [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756).
- Versions: [Google Maven repository](https://maven.google.com/web/index.html), [Maven Central](https://repo1.maven.org/maven2/), [Gradle](https://services.gradle.org/versions/current), [Android Gradle plugin 9.5](https://developer.android.com/build/releases/agp-9-5-0-release-notes), [Room 3](https://developer.android.com/jetpack/androidx/releases/room3).
- Emulators: [location and routes](https://developer.android.com/studio/run/emulator-extended-controls), [Wear OS emulator](https://developer.android.com/training/wearables/get-started/emulator), [connect a watch to a phone](https://developer.android.com/training/wearables/get-started/connect-phone).
- API key: [Secrets Gradle Plugin](https://developers.google.com/maps/documentation/android-sdk/secrets-gradle-plugin).
