# Research: GPS error and battery use of the watch in a full round

Ticket: [08-course-test-gps-battery.md](../issues/08-course-test-gps-battery.md)

State: the first round is measured (section 3). The decisions are in the ticket.

## 1. Provider check (2026-12-27)

Method: `adb shell dumpsys location` on the watch, from section 7A of [02-watch-own-gps.md](02-watch-own-gps.md).

| Item | Value |
|---|---|
| Watch | Pixel Watch 3 |
| API level | 37 |
| System build | CP4A.261205.006 |
| Google Play services | 26.50.31 |
| GPS chip | luna;MPSS.HA.2.1-00395-ATHERTON_GEN_PACK-1 |
| Provider with the name `gps_hardware` | Absent |
| Owner of the `gps` provider | `1000/android[GnssService]`, the Android system |
| Owner of the `fused` provider | `com.google.android.gms[fused_location_provider]`, Google Play services |

**Result:** no system app replaces `GPS_PROVIDER` on this watch with this software. This agrees with the method from ticket 02. It does not prove that the positions come from the watch while the phone is connected. The bag check in the test round must show that.

## 2. Change of the test plan (2026-12-27)

The user decided to include the device test in the first test round. The reason: the phone and the watch are near each other during play, and especially at a throw.

- The separate test with three runs is not necessary. A bag check of 3 minutes at the start of the round replaces it.
- The comparison run with the fused location provider is optional.
- Two facts from the round show the source of the position: the bag check, and a comparison of each position with the raw GPS text of the watch in the first 10 minutes.
- If the position comes from the phone, the error of a mark includes the distance between the watch and the bag. The user must then decide if this is acceptable.
- In that case, the round does not show the error or the battery use of the watch GPS, and a second round is necessary.

The checklist is in [README.md](../gps-test/README.md).

## 3. First round at West Fork (2026-12-28)

The user played 18 holes to the B baskets with app version 6, not with the GPS test app. There was no bag check, no tape measure and no battery comparison run.

Sources: the export file of the app, and `dumpsys location`, `dumpsys batterystats` and `dumpsys usagestats` from both devices. The export file is not in git, because it contains the positions of the player.

### Source of the position

- The phone GPS was off from 15:12:08 to 16:17:55. The watch received a position each second in that time.
- The owner of the `gps` provider on the watch is the Android system (section 1).
- **Result:** the positions come from the watch. This is strong evidence, but the bag check did not occur.

### Reliability

- The app received 4,518 positions in 75 minutes. The system reported 0% failures.
- The mean time to the first position was 11.5 seconds, from two starts.
- All marks had a position immediately. There were no unplaced throws. The oldest position was 1.0 second old.
- All 131 numbered watch items were confirmed. There were no conflicts.

### Reported error

- All 97 saved watch positions have the same reported error: 3.79 m (12.4 ft). For all positions in the system report, the mean is 3.80 m and the standard deviation is 0.41 m.
- **Result:** 3.79 m is probably the lowest value that the watch reports. It is not a measurement of the error. The limit of 10 m rejected no mark.

### Comparison with the official lengths

The official lengths are search results for the [Highlands Ranch page](https://www.highlandsranch.org/recreation/facilities/-item-56) and its news post. The page was not read directly.

| Hole | App, ft | Official, ft | Difference, ft |
|---|---|---|---|
| 1 | 280 | 295 | -15 |
| 2 | 374 | 365 | +9 |
| 3 | 417 | 397 | +20 |
| 4 | 389 | 378 | +11 |
| 5 | 455 | 452 | +3 |
| 6 | 302 | 291 | +11 |
| 7 | 416 | 406 | +10 |
| 8 | 364 | 357 | +7 |
| 9 | 223 | 211 | +12 |
| 10 | 405 | 400 | +5 |
| 11 | 334 | 321 | +13 |
| 12 | 174 | 164 | +10 |
| 13 | 257 | 245 | +12 |
| 14 | 263 | 255 | +8 |
| 15 | 353 | 337 | +16 |
| 16 | 407 | 404 | +3 |
| 17 | 721 | 734 | -13 |
| 18 | 369 | 358 | +11 |

- The app is longer on 16 of 18 holes. On these holes the mean difference is 10 ft and the standard deviation is 4.4 ft. A constant difference is probably from the method, for example a different point on the tee. It is probably not from GPS noise.
- Holes 1 and 17 are shorter than the official length. Hole 1 is the only hole with a mark from the phone. The player made it 11 seconds after the phone GPS started.
- **Result:** the usual error of a watch distance is probably about 5 ft, plus a constant difference. This is an estimate, not a tape measurement.
- Two marks of the same basket, 6 seconds apart, were 0.1 ft apart. Fast repeats do not show the error.

### Battery of the watch

The level went from 73% to 58% in 75 minutes, about 12% each hour. This includes the screen and all other use.

### Use of the app

- On holes 8, 9, 10 and 11, the player marked a lie 0 to 2 ft from the basket, and tapped "In the basket" 2 to 4 seconds later. On hole 11, the player then removed one throw with −. The user confirmed on 2026-12-28 that the other three were real putts. Thus there was one wrong tap in 18 holes, and the player corrected it on the watch. The score of 77 is correct.
- The last lie was 11.0 ft or less from the basket on 13 of 18 holes. On 6 of 18 holes it was 6 to 16 ft away, near the 11 ft limit.
- The player answered the fairway question on 13 of 18 holes.
- The official par is 4 on holes 3 and 7. The app has 3.

### Not tested

No basket had a position before the end of its hole. Thus these functions did not show in this round: the distance to the basket, "Missed, Mark", and the putt range question. The next round to the B baskets can test them.
