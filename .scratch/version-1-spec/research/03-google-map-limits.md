# Research: what the Google hole map can show, and what the terms permit

Ticket: [03-google-map-limits.md](../issues/03-google-map-limits.md)
Date of research: 2026-12-27

This is not legal advice. Google support cannot give legal advice or exceptions to the terms ([SDK policies][policies]).

Labels in this file:

- **Documented**: a primary source states it.
- **Inferred**: a conclusion from the documented facts. No source states it.
- **Not clear**: the terms permit more than one reading. The file gives the safe choice.
- **Test**: only the phone can show it.

## Short answer

1. The app can show its own GPS points and lines on the Google satellite map.
2. Do not let the player move a point on the Google map. The terms do not name this case, but the new position would probably come from the satellite image. The player can correct a lie on a plain drawing that has no Google content.
3. Google documents no offline mode for the Maps SDK for Android. Do not rely on its internal cache.
4. From saved positions only, the app can draw the tee, the basket, the lies, the throw lines, the distances and the circles.
5. The app needs one restricted API key and one Google Cloud project with a billing account. Map loads have no charge, if the app does not use a map ID.

## 1. Which terms apply

- The billing address selects the terms (documented). A billing address in the European Economic Area (EEA) gets the [EEA terms][eea]. All other addresses get the [standard terms][terms].
- The user plays in Colorado (ticket 01), so the standard terms probably apply. The user must confirm the country of the billing address.
- Both versions showed "Last modified August 26, 2026". The [standard service-specific terms][sst] showed "Last modified December 16, 2026".
- Google can change the terms. Material changes usually become effective 30 days after notice (section 1.3(b)).

Section numbers below are from the standard terms. The last table shows the differences in the EEA terms.

## 2. Which uses the terms permit

| Use | Result | Basis |
|---|---|---|
| Use the SDK in a personal app | Permitted | 3.1 gives a license for a "Customer Application". It must have "material value independent of the Services" (section 20). A score app has such value (inferred). No text requires a public app (inferred from the full text). |
| Show own points, lines and labels on the map | Permitted | The SDK has [markers][marker] and [shapes][shapes] for this. The [geo guidelines][geo] also permit points, lines and labels. |
| Save own GPS positions with no time limit | Permitted | GPS positions from the phone or watch do not come through the Google services. Thus they are not "Google Maps Content" (inferred from the definition in section 20). |
| Save map tiles, or load them before the round for use offline | Not permitted | 3.2.3(a) forbids pre-fetch and storage outside the services. 3.2.3(b) forbids a cache, unless the service-specific terms permit it. Section B.11 (Maps SDK for Android) contains no cache permission. |
| Save a map picture with `snapshot()` for use offline | Not clear. Do not do it | The [reference][gmap] permits a snapshot in the app, for example as a thumbnail, and forbids its use outside the app. It does not say that the app can save the picture. 3.2.3(b) forbids a cache. |
| Put a map picture in a backup or an export | Do not do it | The same reference says that map images must not be "used outside of the application". Export positions only. |
| Find a tee, basket, tree or fairway on the image and save its position | Not permitted | 3.2.3(c) forbids content "based on Google Maps Content". The [SDK policies][policies] give the example "trace or digitize features from satellite imagery". |
| Hide or change the Google logo or credit | Not permitted | 3.2.2(b). Set the map padding so that app controls do not cover the logo. |
| Show the Google map near a different map | Not permitted | 3.2.3(e). See the note on the plain drawing in section 5. |
| Make a copy of Google Maps or of real-time navigation | Not permitted | 3.2.3(d). A hole map with throws is a different function (inferred). |

The app also has these duties:

- **Notice to the user.** The terms of the app must say that it includes Google Maps, and must refer to the Google end user terms and privacy policy (3.2.2(a)). The text has no exception for a personal app. A short text on an "About" screen is a simple solution (inferred).
- **Location consent.** The app must say which data it collects, and get consent that the user can remove (4.4(c)(iii)). The Android location permission, together with a short explanation, is a reasonable solution for one user (inferred).
- **Privacy.** Google receives data such as IP addresses and coordinates (4.4(a)). Do not send names or other personal data to Google (4.4(c)(ii)).

Two rules about the end of the service:

- Google can stop the service for a project after 60 days with no requests and no fees, with 30 days of notice (10.3). A winter with no rounds can cause this (inferred).
- Google can also end the agreement for convenience with 30 days of notice (10.4).

Thus the round, the score and the distances must not need the map (inferred).

### Differences in the EEA terms

| Rule | Standard terms | EEA terms |
|---|---|---|
| No scraping, no cache, no content from Google content | 3.2.3(a), (b), (c) | 3.3.2(a), (b), (c), with almost the same text |
| No use with or near a non-Google map | 3.2.3(e) | Removed. The app developer is responsible for differences in alignment (3.2.1(c)) |
| No copy of Google products | 3.2.3(d) | Removed |

The [EEA FAQ][eeafaq] confirms the removed rules. The recommendation in this file is safe for both versions.

## 3. Recorded points, and points that the player moves

### Recorded points: permitted

The app draws its own data on the Google map. It takes nothing from the map. This is the usual function of markers and lines.

### Moved points: not clear

**What the sources state:**

- The SDK has draggable markers. After a drag, the app can read the new position ([markers][marker]). Thus a drag is a supported function.
- The app must not "create content based on Google Maps Content" (3.2.3(c)). Map content includes imagery (section 20).
- The examples are about features in the image, such as roads, buildings and utility posts. No example is about a point that a user moves.

**Two readings (inferred):**

- *For permission:* the player corrects their own data from memory. A lie is not visible in the image. Google supplies draggable markers, so some moved points must be acceptable.
- *Against permission:* the player looks at the image, finds a tree or a path, and puts the point near it. The saved coordinates then come from the image. The app keeps them and calculates distances from them.

The risk is not the same for each point:

| Point | Risk | Reason |
|---|---|---|
| Tee or basket | High | It is a physical feature. To find it on the image is almost the same as the "digitize" example. |
| Lie | Medium | It is not a feature, but the player selects it with the image as the reference. |
| View only, not saved | Low | No content is made. An example is a tap that shows a distance. |

**Safe choice:** save no coordinate that the player selected on a Google map. This applies to drags, taps and long presses, and to all points: tee, basket and lie. Keep markers non-draggable, which is the default in the SDK.

If the user wants the drag function later, Google sales is the contact that the [SDK policies][policies] give for special licenses.

### How the player can correct a point without Google content

All these methods are inferred from the terms. None uses Google content.

1. **Mark again** at the correct position, while the player is on the hole.
2. **Move the point on the plain drawing** (section 5). The references are the tee, the basket, the other lies, a scale and the distances.
3. **Enter a distance**, for example the distance to the basket. The point then moves along its line to the basket.
4. **Remove the position.** The throw becomes an unplaced throw. The hole score does not change.

After a correction, the Google map can show the new point. A small gap remains: a player can look at the Google map, remember it, and then move the point on the drawing. The app does not cause this, but do not show the two views together during a correction.

Mark each corrected position as "corrected by hand" in the data, so that statistics can include or exclude it. Ticket 04 or 10 must decide this.

## 4. The Maps SDK for Android without a network

**Documented:**

- `OnMapLoadedCallback` does not fire if the map does not load "due to connectivity issues" ([reference][loaded]). It also does not fire while the user continuously moves the map.
- The API has no function to download an area, to set the size of the cache, or to ask if an area is available offline ([GoogleMap reference][gmap]).
- We searched the SDK overview, start, map, renderer, memory, support, shapes, lite mode and marker pages for "offline" and "cache". They contain no statement about offline maps or about the cache for the base map. The word "cache" occurs only for tile overlays that an app supplies ([tile overlays][tiles]).

**Inferred:**

- Without a network and without cached tiles, the map area has no imagery. The markers and lines of the app are drawn by the SDK and possibly stay visible.
- The SDK probably keeps some tiles for a time. Google does not document which tiles, how many or for how long. Thus the app cannot promise a map from this cache.
- If the SDK shows cached tiles by itself, that is the behavior of the Google software, and not a cache that the app makes. But do not design the app to fill this cache. For example, do not open all 18 holes before the round, because 3.2.3(a) forbids pre-fetch.
- Offline areas in the Google Maps app are a function of that app. No SDK page that we read says that the SDK can use them.
- The first start after an installation possibly needs a network, because the SDK must check the API key.

**The app can find the condition itself (inferred):** start a timer when the map opens. If `OnMapLoadedCallback` does not fire in approximately 5 seconds, or if Android reports no network, show the plain drawing. The time is a proposal. The test must confirm it.

## 5. What the app can draw without a map

The app draws on its own canvas and does not use the Maps SDK. It needs only saved positions. It converts them to meters from the tee and turns the picture so that the basket is at the top.

| Saved data | What the app can draw |
|---|---|
| Tee and basket | Both points, the straight line, the hole length, circle 1 and circle 2 |
| Lies | The points, the throw lines, the distance of each throw, the distance from each lie to the basket |
| GPS error of each position | A circle with this radius around the point |
| Current position | The player, and the distance to the basket |
| Compass or direction of movement | A north arrow |
| Lies from past rounds | All past lies on the same hole |

The app cannot draw trees, paths, water, the fairway shape or out of bounds areas, because no saved position contains them. An unmapped hole has only the lies and their distances. An unplaced throw has no point, so show it as text.

**Is this drawing a "non-Google map"?** The terms do not define this term, so this is not clear. The drawing has no map data from a different supplier, but it does show positions to scale. Section 3.2.3(e) forbids use of the Google map "with or near" such a map, and one example is about the "same screen". The safe choice is to show only one of the two views at a time. Do not link them with a split screen, an inset or an overlay. The separation reduces the risk, but does not remove it fully.

## 6. API key, billing account and price

### What the app needs (documented)

- A Google Cloud project with billing enabled, and an API key ([setup][key], [billing][billing]).
- A billing account. The free trial signup asks for a credit card or a different payment method ([free trial][trial]).
- Only one billing account. The [FAQ][faq] says that more than one is a violation of the terms.

**Free trial:** a trial account closes after 91 days, or when the credit of $300 is used, if the user does not upgrade it. The projects then stop ([FAQ][faq]). For an app that must work for years, upgrade to a paid account. Map loads then still have no charge.

### Limits for the key

- **Application restriction:** Android apps, with the package name and the SHA-1 fingerprint of the signing certificate ([security][sec]). If the debug and release builds have different certificates, add both, or use one key for each.
- **API restriction:** only "Maps SDK for Android". Do not enable other APIs in the project.
- **Storage:** keep the key out of git. Google recommends the Secrets Gradle Plugin ([security][sec]). The key is still in the installed app, so the restrictions are the real protection.
- **Budget alert:** set a low one, for example $1. An alert sends an email but does not stop the use or the charges ([cost control][costs]).

### Price on 2026-12-27

| SKU | When | Free each month | Then |
|---|---|---|---|
| Maps SDK (6DE1-4D9C-5B67) | A map load without a map ID | Unlimited | No charge |
| Dynamic Maps (FAF4-3B2D-51B2) | A map load **with a map ID** | 10,000 loads | $7.00 for each 1,000 loads |

Sources: [price list][price], [map ID page][mapid]. Mobile use of the SDK has no usage limit ([billing][billing]).

**Rule for the spec:** do not use a map ID. This excludes cloud-based styles and Advanced Markers. Standard markers, polylines and circles are sufficient. If a map ID gets into the app by mistake, one user stays far below 10,000 loads (inferred). Google can change prices.

## 7. Recommendation for version 1

**With a network**

- Show the Google satellite map with the tee, the basket, the lies, the throw lines, circle 1 and circle 2.
- The player can move and zoom the map, and tap a point to see its distance. The player cannot place or move a point on this map.
- Keep the Google logo and credit visible.

**Without a network, or if the map does not load**

- Show the plain drawing in place of the Google map, with the same points, lines and distances.
- Show a short text: "No map connection".
- The player can always change to the plain drawing by hand.
- Marks, scores and distances never wait for the map.

**Corrections**

- Always use the plain drawing, also when a network is available. One method is easier to learn, and it is the safe choice for the terms.

**Not in version 1**

- Offline tiles, saved map pictures, a map ID, and a share function that contains the Google map.

If imagery without a network becomes necessary, Google Maps is not the correct supplier. A different map supplier with an offline license would then be a new decision. This research did not compare suppliers.

## 8. What only a test on the phone can show

Do these tests on the Pixel 8. An API key is necessary. Tests 1 to 4 can be done at home, and tests 5 to 7 need the course.

1. Install the app, set airplane mode, and open the map for the first time. Does the map start, and are the markers visible?
2. Open a hole with a network. Set airplane mode and open the same hole again: immediately, after an app restart, after a phone restart, and after one day. Which imagery stays?
3. Does `OnMapLoadedCallback` fire when only cached tiles are available?
4. Is the plain drawing sufficient to correct a lie? The prototype in ticket 12 can answer this.
5. How strong is the network on each hole at West Fork, and how long does the satellite map need to load?
6. Is the satellite image sharp enough for one hole, and how old is it? The maximum zoom can be lower for satellite than for the standard map ([reference][gmap]).
7. How far are the recorded points from their place on the image? A shift can come from GPS or from the image.

## 9. What remains open

- The country of the billing address. It selects the terms.
- If a moved point is content from the map. Only Google or a lawyer can answer this. The recommendation does not need the answer.
- If the plain drawing is a "non-Google map". Only one view at a time keeps this risk small.
- How the internal cache operates. Google does not document it.

## 10. Sources

All pages were read on 2026-12-27.

[terms]: https://cloud.google.com/maps-platform/terms
[sst]: https://cloud.google.com/maps-platform/terms/maps-service-terms
[eea]: https://cloud.google.com/terms/maps-platform/eea
[eeafaq]: https://developers.google.com/maps/comms/eea/faq
[policies]: https://developers.google.com/maps/documentation/android-sdk/policies
[geo]: https://about.google/brand-resource-center/products-and-services/geo-guidelines/
[marker]: https://developers.google.com/maps/documentation/android-sdk/marker
[shapes]: https://developers.google.com/maps/documentation/android-sdk/shapes
[tiles]: https://developers.google.com/maps/documentation/android-sdk/tileoverlay
[gmap]: https://developers.google.com/android/reference/com/google/android/gms/maps/GoogleMap
[loaded]: https://developers.google.com/android/reference/com/google/android/gms/maps/GoogleMap.OnMapLoadedCallback
[key]: https://developers.google.com/maps/documentation/android-sdk/get-api-key
[billing]: https://developers.google.com/maps/documentation/android-sdk/usage-and-billing
[price]: https://developers.google.com/maps/billing-and-pricing/pricing
[mapid]: https://developers.google.com/maps/documentation/android-sdk/map-ids/mapid-over
[costs]: https://developers.google.com/maps/billing-and-pricing/manage-costs
[sec]: https://developers.google.com/maps/api-security-best-practices
[faq]: https://developers.google.com/maps/faq
[trial]: https://cloud.google.com/free/docs/free-cloud-features

- [Google Maps Platform terms][terms], [service-specific terms][sst], [EEA terms][eea], [EEA FAQ][eeafaq]
- [SDK policies][policies], [geo guidelines][geo]
- [Markers][marker], [shapes][shapes], [tile overlays][tiles], [GoogleMap][gmap], [OnMapLoadedCallback][loaded]
- [Setup][key], [billing][billing], [price list][price], [map IDs][mapid], [cost control][costs], [key security][sec], [FAQ][faq], [free trial][trial]
