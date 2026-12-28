# GPS test app (temporary)

This watch app records positions for [ticket 08](../issues/08-course-test-gps-battery.md). It is not part of me-disc. Its package name is `com.andydyer.medisc.gpstest`.

Each run makes one CSV file on the watch, in `/sdcard/Android/data/com.andydyer.medisc.gpstest/files/`. If you uninstall the app, the watch deletes the files.

| Button | Use |
|---|---|
| GPS 1 s, GPS 5 s | Records the GPS of the watch each 1 or 5 seconds. |
| Fused 1 s | Optional. Records the fused location provider, as a comparison. |
| No GPS | Records only the battery. |
| Keep processor on | Only for a second test, if the first test has gaps. |
| Area | Changes between OPEN and TREES. Set it before a mark. |
| − and + | Sets the number of the hole or point. |
| Mark TEE, BASKET, OTHER | Saves a mark. The watch vibrates. |
| Hold to STOP | Hold for one second to stop the run. |

## 1. Pair the watch with the Mac

1. Connect the watch and the Mac to the same Wi-Fi network.
2. On the watch, open Settings > System > About > Versions. Tap "Build number" 7 times.
3. Open Settings > Developer options. Set "ADB debugging" to on, then "Wireless debugging" to on.
4. In "Wireless debugging", tap "Pair new device". The watch shows a code, and an address with a port.
5. On the Mac, run `adb pair ADDRESS:PORT` with that address and port. Type the code.
6. Go back one screen on the watch. It shows a second address, with a different port. Run `adb connect ADDRESS:PORT` with that one.
7. Run `adb devices`. The watch must be in the list as `device`.

The menu names can be a little different on your watch.

## 2. Provider check and installation

```bash
adb shell dumpsys location
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open "GPS test" on the watch. Permit the location with "While using the app" and "Precise", and permit notifications.

## 3. Test round

One round gives the data for the source of the position, the error and the battery. There is no separate device test, because the phone and the watch are near each other during play.

Before the round:

1. Charge the watch to 100%. Do not charge it during the test.
2. Set "Wireless debugging" to off, because Wi-Fi uses the battery.
3. Set Battery Saver to off on the phone and on the watch. Do not start a workout in another app.
4. Put the phone in the bag, connected to the watch.
5. Start "GPS 1 s" near the first tee, in the open. Wait until the watch shows a position.

Bag check (approximately 3 minutes, in the same run, before the first throw):

1. Do this immediately after the start. The app records the raw GPS text only for the first 10 minutes.
2. Put the bag with the phone down. Set the number to 91, hold the watch above the bag, and tap "Mark OTHER".
3. Walk 30 m to 50 m away, and keep the bag in sight. Set the number to 92. Make sure that the watch shows "Phone: near".
4. Tap "Mark OTHER", stay for 1 minute, and tap "Mark OTHER" again.
5. Get the bag, and set the number to 1. Do not stop the run.

This check shows if the position comes from the watch or from the phone. Play the round in each case.

During the round:

1. Set the hole number, and set the area to OPEN or TREES for the point where you stand.
2. At each tee, hold the watch above the same point. Tap "Mark TEE" when you arrive, and again immediately before you leave.
3. At each basket, hold the watch above the basket. Tap "Mark BASKET" when you arrive, and again immediately before you leave.
4. Let 1 minute or more go by between the two marks if you can. Two fast marks can have the same error.
5. If you tap by mistake, do nothing. Write down the hole.
6. Use the watch as usual, and let the screen go off.

After the last basket, hold "Hold to STOP".

## 4. True error (approximately 15 minutes, on the course)

Two marks at one point show only how well the position repeats. A tape measure shows the true error of a distance.

1. In the open, use a tape to measure two points that are 10 m apart, and a third point 20 m from the first point, on the same line. These are the sizes of circle 1 and circle 2.
2. Use the numbers 101, 102 and 103. Stay 30 seconds at each point, then tap "Mark OTHER". Do the three points three times.
3. Do the same below trees with the numbers 201, 202 and 203, and with the area TREES.
4. If the tape is shorter, write down the distances that you used.

You can do this in the same run as the round, or in a separate "GPS 1 s" run.

## 5. Battery comparison

1. Necessary: on another day or later on the same day, record "No GPS" for the same time as the round. Wear the watch, with Wi-Fi debugging off.
2. Optional: play a second round with "GPS 5 s".

## 6. Copy the data

Connect the watch again as in step 1 (pairing is not necessary again), then run:

```bash
adb pull /sdcard/Android/data/com.andydyer.medisc.gpstest/files/ DESTINATION
```
