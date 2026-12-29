# What are the GPS error and the battery use of your watch in a full round?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:task
Type: task
Status: resolved
Blocked by: 02

## Question

What GPS error and battery use does the Pixel Watch 3 have during a full round, with the method from ticket 02?

- The agent makes a small temporary app that records positions, the reported error and the battery level.
- The user plays a round with it. They mark some points two times, such as tees and baskets, to show the true error.
- Report the usual and largest error in the open and below trees, and the battery use for each hour.
- State if the results are sufficient for throw distances, circle 1 and circle 2.
- From [ticket 03](03-google-map-limits.md): if an API key exists, also record the network strength, the map load time and the image quality on each hole.
- From [ticket 04](04-rules-of-a-throw.md): recommend how large a GPS error the app can accept as a good position.
- From [ticket 07](07-build-tools-and-install.md): install the test app with adb through Wi-Fi debugging. This is also the first check of that connection to the watch. Give the test app its own package name, so that it stays separate from the real app. Keep the recorded positions in a file, because they become test data.

## Answer

The user confirmed these decisions on 2026-12-28, after a full round at West Fork with the real app.

| Part | Decision |
|---|---|
| Source of the position | `LocationManager` with `GPS_PROVIDER`. The watch received a position each second while the phone GPS was off. |
| Good position | A reported error of 10 m or less, an age of 2 seconds or less, and 4 or more satellites. The limit rejects only very bad positions, because the watch reported 3.79 m for all its marks. |
| Marks on the watch | The design of [ticket 11](11-watch-screens.md) is final. |
| 0–11 ft putt range | The app keeps the suggestion. The player can change it with one tap. |
| Battery | About 12% each hour is acceptable. |
| A system update changes the source | No special message. The app cannot find a position of the phone that has the name `gps`. The user accepts this limit. |

- **Error:** the usual error of a distance is probably about 5 ft, from a comparison with the official lengths. It is not a tape measurement.
- **End of a hole:** no change. There was one wrong tap in 18 holes, and the player corrected it on the watch.
- **Not done:** the bag check, the tape measure, the comparison of open areas and trees, a slower interval, a battery run without GPS, and the map measurements from ticket 03. The user accepted the result without them.
- **Not tested:** the functions that need a saved basket position. The manual checks in the [spec](../spec.md) contain them.

Details: [GPS error and battery use of the watch in a full round](../research/08-course-test-gps-battery.md).
