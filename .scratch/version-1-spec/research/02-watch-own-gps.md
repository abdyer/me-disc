# Research: how the watch uses its own GPS while it is connected to the phone

Ticket: [02-watch-own-gps.md](../issues/02-watch-own-gps.md)
Date of research: 2026-12-27

Labels in this file:

- **Documented**: a primary source states it.
- **Source code**: the Android Open Source Project (AOSP) code shows it. The software of the watch can be different.
- **Inferred**: a conclusion from the other facts. No source states it.
- **Test**: only the real watch can show it.

## Short answer

1. The problem is real. With the fused location provider, a connected watch can use the position of the phone. Health Services also has a status for a position that comes through the phone.
2. Use the platform `LocationManager` with `GPS_PROVIDER` on the watch. Do not use the fused location provider or Health Services for marks.
3. `GPS_PROVIDER` is the best choice, but it is not a full guarantee. Android lets the manufacturer replace this provider. Thus the app must also examine `GnssStatus`, which comes from the GPS chip of the watch.
4. Keep the GPS on with one-second updates in a foreground service of type `location`, together with an ongoing activity.
5. No field in a position names the device. The app gets this fact from the provider and from `GnssStatus`. The error is in `Location.getAccuracy()`, with a confidence of 68%.

## 1. Does a connected watch use the position of the phone?

**Confirmed for the fused location provider (documented).**

- "The FLP may use location data from the phone." The system gets the position "from either the phone or the watch using the most power-efficient method" ([Detect location on Wear OS][detect]).
- A Google article from 2014 is more exact. If the phone is connected, the provider uses the GPS of the phone. If the phone is not connected, it uses the GPS of the watch ([GPS on Android Wear devices][blog]). The article is old, but the current page agrees with the principle.
- The priority constants select accuracy and power. They do not select a device ([Priority][prio]). The [LocationRequest.Builder][lrb] and [FusedLocationProviderClient][flp] references show no option to select the watch.

**Possible for Health Services (documented).**

- `LocationAvailability` has the values `ACQUIRED_TETHERED` ("Acquired location through connected phone") and `ACQUIRED_UNTETHERED` ("Acquired location through watch") ([LocationAvailability][hsla]).
- `ExerciseConfig` has only `isGpsEnabled`. It has no option to select the device ([ExerciseConfig][hsec]).

**A recent change can increase the risk (secondary sources only).**

- News articles say that Google Play services v26.45 (2026-11-16) lets a watch use the GNSS of the phone during outdoor workouts, when the phone is not in Battery Saver mode ([Android Police][ap], [Engadget][eng]).
- The [official release notes][sysrel] did not contain this line on 2026-12-27, in the v26.45 section or in other sections. Thus this is not confirmed by a primary source.
- Engadget says only "compatible" watches. The articles that we read give no list of watches, and do not say which location APIs change.
- Google Health help lists the Pixel Watch series as "Built-in GPS", and not as "Dynamic GPS" ([Google Health help][ghgps]). That page is about the Google Health app, and not about other apps.

## 2. Comparison of the location sources

| | Fused location provider | `LocationManager`, `GPS_PROVIDER` | Health Services exercise |
|---|---|---|---|
| Can it use the phone? | Yes (documented) | Not in standard Android. A manufacturer can replace the provider (source code) | Yes, `ACQUIRED_TETHERED` (documented) |
| Can the app select the watch? | No option found | The app selects the GPS provider by name | No option found |
| Can the app see the device? | No field found | Indirectly, with `GnssStatus` | Yes, with `LocationAvailability` |
| Error value | `Location.getAccuracy()` | `Location.getAccuracy()` | `LocationAccuracy`, in meters |
| Rate with the screen off | As requested, batches are possible | As requested | Batches, possibly 150 seconds apart |
| Conflict with other apps | None found | None found | Only one exercise on the watch at a time |
| Battery | Google selects the lowest power | Probably the highest use (inferred) | Google recommends it for workouts as more power efficient |

### Fused location provider: rejected

It fails the primary requirement, because Google selects the device and the app cannot. It also combines sources, so a position can come from Wi-Fi.

### Health Services: rejected as the primary source

- It has the best information about the device, and it has the exercise type `FRISBEE_DISC` ([ExerciseType][hset]). The app must ask the watch if it supports this type and `LOCATION` data ([ExerciseClient guide][active]).
- The app can find a phone position, but it cannot prevent it.
- "Health Services supports, at most, one exercise at a time across all apps on the device." If the player starts a workout in a different app, the exercise of me-disc stops ([ExerciseClient guide][active]). In the opposite direction, me-disc stops the workout of the player.
- When the screen is off, data comes in batches. The batches come immediately when the player looks at the screen. The one batching override that exists is for heart rate ([BatchingMode][hsbm]).
- Google recommends Health Services for workout tracking, because it uses less power ([Detect location on Wear OS][detect]). me-disc does not follow this recommendation, because a correct device is more important here. This is a cost, and ticket 08 must measure it.

### Platform `LocationManager` with `GPS_PROVIDER`: recommended

- **Documented:** this provider "determines location using GNSS satellites" ([LocationManager][lm]).
- **Source code:** in standard Android, `GPS_PROVIDER` connects to the GPS chip of the device. The default value of `config_useGnssHardwareProvider` is `true` ([config.xml][config]).
- **Source code:** if a manufacturer sets this value to `false`, a system app can replace `GPS_PROVIDER`. Android then also makes a provider with the name `gps_hardware`, but only for apps with the system permission `LOCATION_HARDWARE` ([LocationManagerService][lms], [LocationManager source][lmsrc]). me-disc cannot use it.
- **Inferred:** a replacement of this type is the only way we found for a phone position to come through `GPS_PROVIDER`.
- **Test:** we found no source that says if the Pixel Watch 3 replaces the provider.

The Pixel Watch 3 has its own receiver: GPS, Galileo and Glonass in the US, plus Beidou and QZSS in other regions. The specification gives "Dual Frequency GPS" for the Pixel Watch 4 and 5, but not for the Pixel Watch 3 ([Pixel Watch specifications][spec]). Inferred: the Pixel Watch 3 has a single-frequency receiver, so expect larger errors below trees.

## 3. How to keep the GPS ready for a full round

### Update rate

- Request updates from `GPS_PROVIDER` each 1,000 ms, with a minimum distance of 0 m and no batches.
- **Source code:** Android can let the GPS chip sleep between positions when the interval is more than 10 seconds and the chip does not do its own scheduling ([GnssLocationProvider][glp]). An interval of 1 second prevents this sleep.
- **Inferred:** a mark then uses a position that already exists, and the player does not wait for a cold start.
- Google recommends one request for each minute to save battery ([Detect location on Wear OS][detect]), and gives the GPS a "High" effect on battery life ([Power guide][power]). The method ignores this on purpose. Ticket 08 also compares a slower interval.

### Foreground service

- Use one foreground service on the watch for the full round, with `android:foregroundServiceType="location"` and `FOREGROUND_SERVICE_TYPE_LOCATION` ([Service types][fgs]).
- Without it, a background app gets positions only a few times each hour ([Background location][bgloc]).
- The six-hour limit for foreground services applies only to `dataSync` and `mediaProcessing`. The `location` type is not in this limit ([Timeouts][fgsto]).
- `GnssStatus` data comes only while the app is in the foreground ([LocationManager][lm]). **Source code:** an app with a foreground service is in the foreground for this rule ([AppForegroundHelper][afh]).
- The `health` type is not necessary, because the method uses no Health Services data (inferred).

### The start of the service: an important limit

- A location service must start while the app has a visible activity. If the app is in the background, Android 14 and later throw a `SecurityException` ([Background start restrictions][fgsbg]).
- **Inferred:** the phone starts the round, but a message from the phone cannot start the GPS of the watch by itself. The player must open the app on the watch, or tap a notification on the watch. A start from a notification is one of the documented exemptions.
- The permission `ACCESS_BACKGROUND_LOCATION` removes this limit ([Service types][fgs]). We do not recommend it for version 1. One tap on the watch is simple, and it also shows that the watch is ready.

### Permissions in the manifest of the watch app

| Permission | Reason |
|---|---|
| `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` | Request the two together at run time. The player must select "Precise" and "While using the app" ([Location permissions][perm]). |
| `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_LOCATION` | Necessary for the service ([Service types][fgs]). |
| `POST_NOTIFICATIONS` | Run-time permission from Android 13. The service can start without it, but its notification does not show ([Notification permission][nperm]). |
| `WAKE_LOCK` | Only if the test shows that it is necessary. |

### Ongoing activity

- Connect an `OngoingActivity` (`androidx.wear:wear-ongoing`) to the notification of the service. Set a static icon and a touch intent, because the API throws an exception without them ([Ongoing activity][ongoing]).
- It puts an icon on the watch face, and one tap opens the app again. On Wear OS 5 and later, it also prevents the return to the watch face after a period without use ([Always-on apps][visible]).
- The ongoing activity does not keep the GPS on. The foreground service and the location request do that (inferred).

### Screen, processor and Battery Saver

- `LocationManager` uses its own wake locks to get and deliver positions ([Wake locks][wakel]). Thus start without a wake lock in the app.
- Battery Saver can disable the GPS while the screen is off. `PowerManager.getLocationPowerSaveMode()` gives the mode ([PowerManager][pm]). The app must read this value, and tell the player if it is `LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF`, `LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF` or `LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF`.
- Google gives a battery life of up to 24 hours with the always-on display, but this value is not for continuous GPS ([Pixel Watch specifications][spec]).

## 4. Which device gave the position, and how large is the error?

### The device

`Location` has no field for the device. The app uses these facts together:

| Check | What it shows | Limit |
|---|---|---|
| `location.provider == "gps"` | The position came through `GPS_PROVIDER` | It does not show a replaced provider |
| `location.isMock == false` | It is not a test position | It says nothing about the phone |
| `GnssStatus.Callback`: started, and `usedInFix(i)` is true for 4 or more satellites | The GPS chip of the watch calculates a position now | It is indirect evidence |
| The `satellites` value in the extras of the position | The number of satellites for this position | Optional ("may contain") |

**Source code:** `GnssStatus` comes from the GNSS hardware interface of the watch, and not from the location provider ([GnssStatusProvider][gsp]). **Inferred:** if the provider sends positions but no satellites are in use on the watch, the positions come from a different device.

The limit of 4 satellites is our selection. Usually, a receiver needs 4 satellites for a position in three dimensions.

One more check is possible for the test: `addNmeaListener` gives the raw NMEA text from the GPS chip. Its GGA lines normally contain the position. A comparison with the `Location` shows if the two come from the same receiver (inferred). Android does not promise that each watch sends this text.

Each mark must save its origin: `watch` or `phone`. The app knows this from the device that the player taps. For a watch mark, also save the result of the check.

### The error

- `Location.getAccuracy()` is the horizontal radius in meters with a confidence of 68%. Positions from `LocationManager` always have this value ([Location][loc]).
- Thus, approximately 1 of 3 true positions is outside the circle. The value is an estimate of the receiver, and not a measured error.
- **Inferred:** a throw distance uses two positions. If their errors are independent, the error of the distance is approximately √(a² + b²). Two positions of 5 m give approximately 7 m.
- Circle 1 has a radius of 10 m. An error of 5 m is half of that radius. This agrees with the decision that the player confirms the putt distance.
- `getElapsedRealtimeNanos()` gives the age of the position. It is valid only on one device and until the next restart ([Location][loc]). Do not send this value to the phone as a time.

## 5. Recommended method

### During the round

1. The player opens the watch app or taps its notification. The activity is visible.
2. The app checks that:
   - the watch has `PackageManager.FEATURE_LOCATION_GPS`
   - the precise location permission is granted
   - `isProviderEnabled(GPS_PROVIDER)` is true
   - the Battery Saver mode permits GPS with the screen off.
3. The activity starts the foreground service with the type `location`. The service shows the notification and the ongoing activity.
4. The service calls `requestLocationUpdates` for `GPS_PROVIDER`, with 1,000 ms and 0 m. It also registers a `GnssStatus.Callback`.
5. The service keeps the most recent `Location` and the most recent satellite status in memory.
6. At the end of the round, the service removes the two listeners and stops.

### At a mark

1. Save the time of the tap immediately.
2. Use the most recent position if all these conditions are true:
   - the provider is `gps`, and the position is not a mock position
   - the age is 2 seconds or less
   - 4 or more satellites are in use on the watch, in a status that is 5 seconds old or less.
3. If not, wait a maximum of 10 seconds for a position that agrees with the conditions.
4. If no such position comes, count the throw as an unplaced throw. Do not use the fused location provider or the last known position as a replacement.
5. Save the latitude, longitude, accuracy, time of the position, number of satellites, origin `watch`, and a unique identifier of the mark.

The values 2, 4, 5 and 10 are first values. Ticket 08 must correct them. This file does not set a limit for a large error, because the map keeps that question open.

### If the test shows that `GPS_PROVIDER` gives the position of the phone

1. Try Health Services, and accept only positions while the status is `ACQUIRED_UNTETHERED`. Look first if the player can switch off the use of the phone GPS in the settings of the watch.
2. If this also fails, the user must decide again about marks on the watch. Do not hide a wrong device.

## 6. What only a test on the watch can show

1. If the Pixel Watch 3 replaces `GPS_PROVIDER`.
2. If the position is from the watch while the phone is connected.
3. If positions continue each second for some hours, with the screen off and the wrist down.
4. The battery use for each hour.
5. The true error in the open and below trees, compared with `getAccuracy()`.
6. The time to the first position, with and without the phone.
7. If the `satellites` value and NMEA text exist on this watch.

## 7. Input for the test app of ticket 08

**A. Check the provider before the app exists.** Connect the watch with ADB, and run:

```bash
adb shell dumpsys location
```

Look for a provider with the name `gps_hardware`. If it exists, a system app replaces `GPS_PROVIDER` (inferred from the source code). If it does not exist, `GPS_PROVIDER` probably uses the chip directly. Save the Wear OS version and the Google Play services version of the watch, because an update can change the result.

Google also has the app GnssLogger for Wear OS, which shows the satellite status of the watch ([GnssLogger][gl]).

**B. The device test.** This is the most important test, and it must come before the full round.

1. Connect the watch and the phone. Put the phone at a known point in the open. Set Battery Saver to off on the phone.
2. Walk 50 m to 80 m away with the watch. Make sure that the watch still shows a connection to the phone. If the connection stops, use a smaller distance, but not less than 30 m.
3. Stay there for 2 minutes and record.
4. If the recorded position is at the watch, the method is correct. If it is at the phone, the method fails.
5. Record the fused location provider in a separate run at the same points, as a comparison. Do not run the two at the same time, because one request can start the GPS chip for the other.
6. Do the test again while the phone runs an app that uses GPS. The phone then has a position ready to share.

**C. The round test.** Use the method from section 5 with the phone in the bag. For each position, write one line to a file on the watch:

- time of the position, elapsed time, and time of receipt
- latitude, longitude, accuracy, provider, mock value
- satellites in view, satellites in use, mean signal strength
- battery level, screen on or off, phone connected or not.

Also write the start and stop events of the GNSS, the first position time, and each tap on a "mark" button.

**D. Battery.** Compare a round at 1 second with a round at 5 seconds, if the user has time for two rounds. Record the use of the watch without GPS for the same time as a baseline. If gaps occur with the screen off, do the test again with a partial wake lock.

**E. True error.** Mark each tee and basket two times. Two marks at one point show how well the position repeats. They do not show a constant error. For the true error, use some points with a known position, or measure some distances with a tape.

## 8. Sources

Android source code is from the branch `android16-release`. The block for the replaced provider also exists in `android14-release`, `android15-release` and `main`.

[detect]: https://developer.android.com/training/wearables/apps/location-detection
[blog]: https://android-developers.googleblog.com/2014/10/gps-on-android-wear-devices.html
[prio]: https://developers.google.com/android/reference/com/google/android/gms/location/Priority
[lrb]: https://developers.google.com/android/reference/com/google/android/gms/location/LocationRequest.Builder
[flp]: https://developers.google.com/android/reference/com/google/android/gms/location/FusedLocationProviderClient
[hsla]: https://developer.android.com/reference/androidx/health/services/client/data/LocationAvailability
[hsec]: https://developer.android.com/reference/androidx/health/services/client/data/ExerciseConfig
[hset]: https://developer.android.com/reference/androidx/health/services/client/data/ExerciseType
[hsbm]: https://developer.android.com/reference/androidx/health/services/client/data/BatchingMode
[active]: https://developer.android.com/health-and-fitness/health-services/active-data
[ap]: https://www.androidpolice.com/android-smartwatches-getting-fitbit-smartest-battery-saving-feature/
[eng]: https://www.engadget.com/2352582/wear-os-watches-save-battery-using-phone-gps/
[sysrel]: https://support.google.com/product-documentation/answer/14343500?hl=en
[ghgps]: https://support.google.com/googlehealth/answer/14225688?hl=en
[lm]: https://developer.android.com/reference/android/location/LocationManager
[loc]: https://developer.android.com/reference/android/location/Location
[pm]: https://developer.android.com/reference/android/os/PowerManager
[spec]: https://support.google.com/googlepixelwatch/answer/12651869?hl=en
[fgs]: https://developer.android.com/develop/background-work/services/fgs/service-types
[fgsbg]: https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start
[fgsto]: https://developer.android.com/develop/background-work/services/fgs/timeout
[bgloc]: https://developer.android.com/develop/sensors-and-location/location/background
[perm]: https://developer.android.com/develop/sensors-and-location/location/permissions/runtime
[nperm]: https://developer.android.com/develop/ui/compose/notifications/notification-permission
[ongoing]: https://developer.android.com/training/wearables/notifications/ongoing-activity
[visible]: https://developer.android.com/training/wearables/always-on
[power]: https://developer.android.com/training/wearables/apps/power
[wakel]: https://developer.android.com/develop/background-work/background-tasks/awake/wakelock/identify-wls
[gl]: https://developer.android.com/develop/sensors-and-location/sensors/gnss-wear-share-logs
[config]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/core/res/res/values/config.xml
[lms]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/location/LocationManagerService.java
[lmsrc]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/location/java/android/location/LocationManager.java
[glp]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/location/gnss/GnssLocationProvider.java
[gsp]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/location/gnss/GnssStatusProvider.java
[afh]: https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android16-release/services/core/java/com/android/server/location/injector/AppForegroundHelper.java
