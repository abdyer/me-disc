# Research: GPS error and battery use of the watch in a full round

Ticket: [08-course-test-gps-battery.md](../issues/08-course-test-gps-battery.md)

State: not complete. Only the provider check is done. There are no position or battery measurements yet.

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
