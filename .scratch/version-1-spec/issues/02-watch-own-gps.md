# How does the watch use its own GPS while it is connected to the phone?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:research
Type: research
Status: resolved
Blocked by: none

## Question

How does an app on a Pixel Watch 3 get a position from the GPS of the watch, and not from the phone, while the two are connected?

- This is a possible problem, not a confirmed fact: a connected watch can possibly use the position of the phone to save battery. If the phone is in a bag, each lie would then be wrong. Confirm it in the Android documentation.
- Compare the available location sources on Wear OS. Include Health Services if it applies.
- Find how an app keeps the GPS ready for a full round, and which permissions and services this needs.
- State how the app can know which device gave a position, and how large its error is.

## Answer

**Use the platform `LocationManager` with `GPS_PROVIDER` on the watch, and examine `GnssStatus` to make sure that the GPS chip of the watch is in use.** The full findings and sources are in [the research file](../research/02-watch-own-gps.md).

- **The possible problem is real.** Google documents that the fused location provider on a watch can use the position of the phone. The app cannot select the device. Health Services also has a status for a position that comes through the phone (`ACQUIRED_TETHERED`).
- **Location sources.** The fused location provider is rejected, because Google selects the device. Health Services is rejected as the primary source. It can report a phone position but not prevent it, and it permits only one exercise at a time on the watch. `GPS_PROVIDER` uses the GPS chip in standard Android. A manufacturer can replace this provider, and no source says if the Pixel Watch 3 does so.
- **GPS ready for a full round.** Request a position each second in a foreground service of type `location`, together with an ongoing activity. The app needs the precise location, foreground service and notification permissions. The service must start while the watch app is visible. Thus the phone cannot start the watch GPS by itself, and the player must tap one time on the watch.
- **Which device, and how large is the error.** A position has no field that names the device. The app accepts a position only if the provider is `gps` and 4 or more satellites are in use on the watch. `Location.getAccuracy()` gives the error as a radius in meters with a confidence of 68%.

If no good position comes in 10 seconds, the throw becomes an unplaced throw. The app does not use a position from a different source.

**Not proved yet:** only a test on the real watch can show that `GPS_PROVIDER` gives the position of the watch while the phone is connected. Ticket 08 must do this test before the full round. The research file gives the steps.
