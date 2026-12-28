# What can the Google hole map show with a weak network, and what do the terms permit?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:research
Type: research
Status: open
Blocked by: none

## Question

What can the hole map on the phone show when the network is weak or absent, and which uses of the map do Google's terms permit?

- Known: the terms do not permit the app to cache map content or to create content from it (sections 3.2.3(b) and 3.2.3(c) of the [Google Maps Platform terms](https://cloud.google.com/maps-platform/terms)). Read the full text, because only a part was read during charting.
- Can the app show GPS points that the player recorded on top of the satellite map? Can the player move such a point on the map to correct it?
- What does the Maps SDK for Android show without a network, and does its internal cache help?
- What can the app draw without a map, from the saved positions only?
- Which API key, billing account and key limits does a personal app need? Map loads had no charge on the [price list](https://developers.google.com/maps/billing-and-pricing/pricing) in December 2026.
