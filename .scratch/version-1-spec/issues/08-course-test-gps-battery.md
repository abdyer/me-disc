# What are the GPS error and the battery use of your watch in a full round?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:task
Type: task
Status: claimed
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
