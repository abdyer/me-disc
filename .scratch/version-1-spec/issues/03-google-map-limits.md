# What can the Google hole map show with a weak network, and what do the terms permit?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:research
Type: research
Status: resolved
Blocked by: none

## Question

What can the hole map on the phone show when the network is weak or absent, and which uses of the map do Google's terms permit?

- Known: the terms do not permit the app to cache map content or to create content from it (sections 3.2.3(b) and 3.2.3(c) of the [Google Maps Platform terms](https://cloud.google.com/maps-platform/terms)). Read the full text, because only a part was read during charting.
- Can the app show GPS points that the player recorded on top of the satellite map? Can the player move such a point on the map to correct it?
- What does the Maps SDK for Android show without a network, and does its internal cache help?
- What can the app draw without a map, from the saved positions only?
- Which API key, billing account and key limits does a personal app need? Map loads had no charge on the [price list](https://developers.google.com/maps/billing-and-pricing/pricing) in December 2026.

## Answer

**Show the Google satellite map with the points of the player when there is a network. Show a plain drawing from the saved positions when there is none. Correct positions only on the plain drawing.** The full findings and sources are in [the research file](../research/03-google-map-limits.md). This is not legal advice.

- **Permitted uses.** A personal app can use the map and draw its own points, lines and labels on it. It must keep the Google logo and credit visible. It must not cache or pre-fetch map content, create content from it, or use it with or near a non-Google map. The app must also show a short notice about the Google terms. A billing address in the European Economic Area gets different terms, but the recommendation is safe for both versions.
- **Recorded points.** The app can show them on the satellite map. They are the data of the player, and not map content.
- **Moved points: the terms are not clear.** The SDK supports draggable markers. But the player would select the new position with the satellite image as the reference, and the terms forbid content that is based on map content. The risk is highest for a tee or a basket, because this is almost the same as tracing. The safe choice is to save no position that the player selected on the Google map.
- **No network.** Google documents no offline mode, and no function to download an area. The documentation says nothing about the internal cache for the base map. The SDK possibly shows some recent tiles, but the app must not rely on them.
- **Without a map.** The app can draw the tee, the basket, the lies, the throw lines, all distances, circle 1, circle 2 and the GPS error. It cannot draw trees, paths, water or the fairway shape.
- **Key, account and price.** The app needs one Google Cloud project with billing enabled, and one API key. Restrict the key to the Android app (package name and SHA-1 fingerprint) and to the Maps SDK for Android. Map loads have no charge and no limit on 2026-12-27, but only without a map ID. With a map ID, 10,000 loads each month are free, and then 1,000 loads cost $7.00. A free trial account closes after 91 days if the user does not upgrade it.

### Recommendation for version 1

- **With a network:** the satellite map shows the hole and the throws. The player can move and zoom the map, but cannot place or move a point on it.
- **Without a network, or if the map does not load:** the plain drawing replaces the map and shows the same points and distances. Show only one of the two views at a time.
- **Corrections:** the player marks again, moves the point on the plain drawing, enters a distance, or changes the throw to an unplaced throw.
- **Marks, scores and distances never wait for the map.** Google can also stop the service for a project after 60 days without use, for example in winter.
- **Not in version 1:** offline tiles, saved map pictures, a map ID, and a share function that contains the Google map.

**Not proved yet:** only a test on the Pixel 8 can show what the map shows without a network, how long the cache stays, and if the satellite image is sharp enough for a hole. The research file gives the steps.
