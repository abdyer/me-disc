# Map: me-disc version 1 spec

Label: wayfinder:map

## Destination

A version 1 spec for me-disc, a personal disc golf app for a Pixel 8 phone and a Pixel Watch 3. The spec has all product and technical decisions, so that agents can build the app without more questions. Version 1 is the smallest app that the user would use for a full round in place of UDisc.

## Notes

- **Tracker:** local markdown. The map is this file. Each ticket is a file in `issues/`. A ticket has a `Type:`, a `Status:` (`open`, `claimed` or `resolved`) and a `Blocked by:` line. Put the answer below an `## Answer` heading in the ticket.
- **Skills:** use `/grilling` and `/domain-modeling` for interview tickets, `/research` for research tickets, and `/prototype` for prototype tickets.
- **Interviews:** ask one question at a time and give a recommended answer.
- **Language:** write all prose in Simplified Technical English. Use the terms in [CONTEXT.md](../../CONTEXT.md).
- **Plan only:** the tickets make decisions. They do not build the app. Test code in a ticket is temporary.
- **At the end:** when no tickets and no fog remain, use `/to-spec` to write the spec.

### Settled during charting

The user made these decisions before the tickets existed. Do not ask about them again.

- **GPS throws.** The player marks each lie with one tap. The app calculates the throw distance, the distance to the basket, and circle 1 or circle 2. The player taps only for facts that GPS cannot find.
- **The hole score is always correct.** The player can correct it with + or −. A throw without a position is an unplaced throw, and the hole stays valid.
- **The player confirms the putt distance.** The app suggests a distance range, and the player can change it.
- **Course data comes from on-course marks.** The player records the tee and the basket on the course, and enters the par. The data model must permit a course import later. A round on a course with no data must operate.
- **One player for each round.** There is no group scorecard, server or user account.
- **The phone controls the round.** The player starts and finishes the round on the phone. The watch is a remote for marks and scores. The phone holds the only official copy of the round.
- **A mark uses the position of the device that the player taps.** After a lost connection, the watch sends its saved marks and score changes.

### Features in version 1

- Start, play and finish a round on the phone.
- Marks, scores and putts on the watch.
- Distance to the basket on the watch and the phone.
- Hole map on the phone (Google Maps), with the throws of the player.
- Corrections after a round.
- All past rounds.
- The average and best score of the player for each hole.
- Statistics for fairways, putts and throw distances.

## Decisions so far

- [Does OpenStreetMap have the tees and baskets of your courses?](issues/01-openstreetmap-course-data.md) — No. OpenStreetMap has 1 of 18 holes for West Fork, the course that the user named. Version 1 has no course import and uses on-course marks only.
- [How does the watch use its own GPS while it is connected to the phone?](issues/02-watch-own-gps.md) — The watch uses the platform `LocationManager` with `GPS_PROVIDER`, and accepts a position only while its own GPS chip is in use. The fused location provider is rejected, because it can use the position of the phone. Only the test in ticket 08 can prove the method.
- [What can the Google hole map show with a weak network, and what do the terms permit?](issues/03-google-map-limits.md) — With a network, the phone shows the throws on the Google satellite map. Without one, it shows a plain drawing from the saved positions. The player corrects positions only on the plain drawing, because the terms are not clear about a point that the player moves on the Google map.
- [What are the rules of a throw?](issues/04-rules-of-a-throw.md) — A mark means "my disc stopped here" and completes a throw. "In the basket" adds the last throw and ends the hole. A penalty adds a throw and one penalty stroke, and its reason decides the next lie. The app always calculates the hole score from the throws.
- [What is a course?](issues/05-what-is-a-course.md) — A course is an ordered list of holes with text names. Each hole has named tees, each with its own par, and one current basket. The player marks tees and baskets during play. Old rounds keep their positions and par, unless the player corrects a bad mark. There are no layouts.
- [How do you back up your rounds without a server?](issues/06-backup-without-a-server.md) — Android automatic backup runs about once a day, and the player also makes a JSON export file through the share menu. An import replaces all data after a warning and a safety copy. Both restore methods must pass a test on the Pixel 8 before the first real round.
- [Which tools do we build with, and how do you install and test the app?](issues/07-build-tools-and-install.md) — Native Kotlin with Compose and Room 3, in three parts: `phone`, `watch` and `shared`. Both devices need API 37. One command on the Mac installs both apps with adb, without Google Play. The Android debug key signs all builds, with a copy in 1Password. Automatic tests run only on the Mac and on emulators, with recorded GPS data.
- [How do the phone and the watch agree after a lost connection?](issues/09-phone-watch-agreement.md) — The watch saves and numbers each action, and the phone applies each one time, in order, also after the round is finished. If both devices changed the same hole and the scores are different, the app asks the player which version is correct. If the scores are the same, it uses the watch version.
- [What is the exact definition of each statistic?](issues/10-statistic-definitions.md) — Version 1 shows the average and best score of each hole, fairway hits, putts made for three ranges (0–11, 11–33 and 33–66 ft), and the average and longest tee throw. All come from the saved throws. A throw with a penalty has no throw distance. An ended hole counts, also in an unfinished round. The app shows feet only.
- [How do the watch screens look and operate?](issues/11-watch-screens.md) — One wide Mark band fills the center of the screen. Within 66 ft of the basket, or if the distance is not known, it shows Mark and "In the basket" after the first mark. Undo is always visible, and the crown opens a list with the other controls. A double pinch also makes a mark. One tap goes to the next hole. The design depends on the GPS test in ticket 08.
- [How do the phone screens look and operate?](issues/12-phone-screens.md) — The live round shows the hole on the full screen, with the controls at the bottom. The player moves a lie on the plain drawing below a fixed cross, and the plain drawing is sufficient for version 1. The first screen is one page, and the round summary is a scorecard. The same corrections operate during and after a round.

## Not yet specified

### Decisions

- What occurs if the phone app and the watch app have different versions, because the two apps install one after the other.
- If Undo reverses a second mark of a tee or a basket. The phone prototype does this, but the user did not confirm it.
- How large a GPS error the app accepts as a good position. Ticket 08 can measure the error.
- If the suggested putt range of 0–11 ft is useful, because 11 ft (3.4 m) can be less than the GPS error. The result of ticket 08 can show it.
- What the player sees if a system update changes the source of the watch position. The result of ticket 08 can change this question.

### Tests during the build

These items need the real app or the two devices. They do not prevent the spec, but the spec must list them.

- If the selected library versions operate together. Ticket 07 permits the newest versions that do.
- How long the Pixel 8 and the Pixel Watch 3 need to connect again, and if the "no phone" sign is reliable.
- The real size limit of the automatic backup (the Android pages say 25 MB or 2 MB), and if it restores onto a different phone.
- What the Google map shows on the Pixel 8 without a network, and if the satellite image is sharp enough for a hole. This needs an API key, so the user must first make a Google Cloud project with billing.
- How frequently a wrong double pinch occurs, for example when the player holds a disc.
- The touch control of the cross on the plain drawing, and the use of the phone in sun, in rain or with gloves.

## Out of scope

These items are for later versions:

- Hole map on the watch. The distance is the most necessary fact, and a map on a small screen is much more work.
- Lock-screen rangefinder. The watch already shows the distance.
- Round ratings and player ratings, and statistics filters. They have little value until there are many rounds.
- Scorecard import from UDisc. The CSV file possibly has no throw data.
- Tracking of each disc.
- Group scorecards, and a round on the watch without the phone.

These items are not possible for a personal app, because they need data from many players:

- Live course traffic, global hole averages and global leaderboards.
