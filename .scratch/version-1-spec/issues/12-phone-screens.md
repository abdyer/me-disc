# How do the phone screens look and operate?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:prototype
Type: prototype
Status: open
Blocked by: 04, 05

## Question

How does the player start, play, finish, examine and correct a round on the phone?

- Make a simple prototype of these screens: course selection, live round with the hole map, round summary, correction of a round, past rounds, and statistics.
- Include the first round on a course that has no data.
- Decide how the player corrects a lie. Obey the limits from ticket 03, if it is resolved.
- From [ticket 03](03-google-map-limits.md): the hole has two views, the Google map and the plain drawing, with only one on the screen at a time. The player cannot place or move a point on the Google map. Show if the plain drawing is sufficient to correct a lie.
- From [ticket 04](04-rules-of-a-throw.md): the player can correct all facts of a throw. This includes a moved lie, a position for an unplaced throw, and a throw added at any place in the order.
- From [ticket 05](05-what-is-a-course.md): include a new course (name and number of holes), the tee selection for the round and for one hole, the par with + and −, the "Mark the tee" and "Mark the basket" prompts, the question "It moved" or "Correct the position", and changes to the list of holes.
- From [ticket 06](06-backup-without-a-server.md): include Export and Import, the import warning, the return to the safety copy, the backup dates with the 14-day warning, the reminder after 5 finished rounds without an export, and "Import a file" on the first screen of an empty app.
- From [ticket 07](07-build-tools-and-install.md): a build without the real API key shows the plain drawing.
- From [ticket 09](09-phone-watch-agreement.md): include the conflict question, the "check" sign, the message about late marks, the warning when the player finishes a round without a connection to the watch, and the "Delete" or "Later" question after an import.
- From [ticket 10](10-statistic-definitions.md): the statistics screen shows the numbers for all finished rounds, and the round summary shows them for one round. Each percentage shows its count, and "–" means no data. The player can set a putt range on any throw except a throw from the tee. The throw details show "moved by hand".
