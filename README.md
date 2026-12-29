# me-disc

me-disc is a disc golf app for one player. It has an app for the Pixel 8 phone and an app for the Pixel Watch 3. It saves each throw with its GPS position, and shows the score, the distances and the statistics. It has no server and no account.

- [The version 1 spec](.scratch/version-1-spec/spec.md) tells what the app does.
- [CONTEXT.md](CONTEXT.md) gives the terms.

## Parts

| Directory | Contents |
| --- | --- |
| `shared` | All rules: throws, score, distances, statistics, the agreement between the devices, the export format. It does not use Android. |
| `phone` | The phone app: database, screens, map, backup. |
| `watch` | The watch app: screens and GPS. |

## Install

1. Turn on wireless debugging on the watch.
2. Connect the watch with `adb connect`.
3. Connect the phone with USB or with wireless debugging.
4. Run `./install.sh`.

The command gives both apps a new version number, builds them, and installs them. Commit the change of `gradle.properties` after an install.

- **Never uninstall an app.** An uninstall deletes the rounds. Export the data first if you must do it.
- **Never replace or delete `~/.android/debug.keystore`.** This key signs all builds. Keep a copy of it in 1Password.

## Add courses

A course file adds courses to the phone app. It keeps all rounds and all courses that the app has. Connect the phone, finish the round, and send the file:

```bash
adb shell am broadcast -n com.andydyer.medisc/.platform.AddCoursesReceiver -a com.andydyer.medisc.ADD_COURSES --es courses "$(base64 < courses.json | tr -d '\n')"
```

The answer of the app is in `data`. `result=-1` means that the app added the courses. `result=0` means that nothing changed. Only adb can send a course file.

```json
{
  "format": "me-disc-courses",
  "formatVersion": 1,
  "courses": [{
    "id": "north-park", "name": "North Park",
    "holes": [{
      "id": "north-park-1", "name": "1",
      "tees": [{
        "id": "north-park-1-tee", "name": "Main", "pars": { "north-park-1-basket": 3 },
        "site": {
          "positions": [{ "id": "north-park-1-tee-position", "lat": 38.001, "lng": -97.0, "source": "imported", "device": "phone", "timeMs": 0 }],
          "currentId": "north-park-1-tee-position"
        }
      }],
      "baskets": [{ "id": "north-park-1-basket", "name": "Main" }]
    }]
  }]
}
```

- Each ID must be different from all other IDs in the file and in the app.
- Each tee has one par for each basket of its hole. The keys of `pars` are the IDs of the baskets.
- `site` is optional. Without it, the player marks the tee or the basket during a round.
- The app refuses a JSON key that it does not know, thus an error in a key cannot remove data silently.
- The source of each position is `imported`. The app refuses a course from an export file if it has marked positions.
- adb does not accept a very large command. Keep a file below 45 KB, or make more than one file. A course with 27 holes, three tees and two baskets has 30 KB.

## Google map

Without a key, the app shows only the plain drawing. To get the map, make the file `secrets.properties` in the project directory:

```
MAPS_API_KEY=<the key>
```

Git ignores this file. Restrict the key to the Maps SDK for Android, to the package `com.andydyer.medisc`, and to the SHA-1 of the debug key.

## Tests

The rules and the database, on the Mac:

```bash
./gradlew :shared:test :phone:testDebugUnitTest
```

One full hole on each app, on emulators:

```bash
./test-emulator.sh emulator-5554 emulator-5556
```

The emulator tests never run on a real device, because a test run uninstalls the app. The Gradle tasks that uninstall an app stop if `ANDROID_SERIAL` is not an emulator.

If you change the format of the export file or the database, keep the old test files in `phone/src/test/resources`, and add new ones.

## GPS limits

The limits for a good GPS position are in `GpsLimits` in [Gps.kt](shared/src/main/kotlin/com/andydyer/medisc/shared/Gps.kt). The first round in [ticket 08](.scratch/version-1-spec/issues/08-course-test-gps-battery.md) confirmed them.

The manual checks before the first real round are in the spec.
