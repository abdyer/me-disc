# Spec: me-disc version 1

Label: ready-for-agent
Status: final. The user confirmed the last open parts on 2026-12-28, after the first round in [ticket 08](issues/08-course-test-gps-battery.md).
Source: [Map: me-disc version 1 spec](map.md)

This spec uses the terms in [CONTEXT.md](../../CONTEXT.md). Each section links to the ticket that holds the detail. If the spec and a ticket disagree, stop and ask the user.

## Problem Statement

I play disc golf and want a record of my rounds: the score, the position of each throw, and my results on each hole. I now use UDisc, which is made for many players and has many functions that I do not need. I want a small personal app that I control, on my Pixel 8 and my Pixel Watch 3.

During a round, I do not want to take the phone out of the bag for each throw. I also do not want to type facts that GPS can find. The score must be correct even when I forget a tap, the GPS is bad, or the watch loses its connection to the phone. My rounds must not disappear if I lose the phone.

## Solution

me-disc is a phone app and a watch app for one player. I start the round on the phone, and then I can use the watch for most taps. At each lie, I tap Mark one time. The app saves the position and calculates the throw distance, the distance to the basket, circle 1 and circle 2. I tap "In the basket" to end the hole.

The app always calculates the hole score from the throws and the penalty strokes. I can correct each fact of a throw, during or after the round. The phone shows the hole on a satellite map, or on a plain drawing if there is no network.

I record the tees and the baskets when I play a course for the first time. Later, the app shows my average and best score for each hole, and my statistics for fairways, putts and tee throws. Android makes an automatic backup, and I can also make an export file.

## User Stories

### Courses

1. As a player, I want to add a course with its name, its number of holes, and its number of baskets and tees on each hole, so that I can play it immediately.
2. As a player, I want to play a course that has no positions, so that the first round needs no preparation.
3. As a player, I want the app to show "Mark the tee" before my first throw on a hole with no tee position, so that I record the tee during play.
4. As a player, I want the app to show "Mark the basket" after I end a hole with no basket position, so that I record the basket while I stand at it.
5. As a player, I want to skip these prompts and see them again in the next round, so that they never stop my play.
6. As a player, I want the app to calculate the absent distances after the first mark of a tee or a basket, so that my earlier throws also get distances.
7. As a player, I want to mark a tee or a basket again and select "It moved", so that new rounds use the new position and old rounds keep the old one.
8. As a player, I want to mark a tee or a basket again and select "Correct the position", so that a bad mark is corrected in all rounds that used it.
9. As a player, I want to reverse a second mark with Undo, so that a wrong tap does not damage the course.
10. As a player, I want more than one basket on a hole, each with its own name and par, so that I can play the A and B baskets at West Fork. I also want more than one tee, but fewer courses need this.
11. As a player, I want to change a par with + and −, so that the course agrees with the sign at the tee.
12. As a player, I want old rounds to keep the par that they used, so that my old results do not change.
13. As a player, I want hole names that are text, so that a hole such as "15b" has its correct name and place.
14. As a player, I want to rename the course, a hole, a basket or a tee, so that I can correct an error.
15. As a player, I want to add a basket, a tee or a hole, so that the app follows changes to the course.
16. As a player, I want to remove a hole and keep its old rounds, so that I do not lose results.
17. As a player, I want to show a hidden hole again, so that I can reverse the removal.

### Start of a round

18. As a player, I want one button for the course of my last round, so that I can start quickly.
19. As a player, I want to select the basket and the tee for the round, so that the par and the distances are correct.
20. As a player, I want to change the basket or the tee on one hole, so that I can play a different one there.
21. As a player, I want to select the first hole, so that I can start on hole 10.
22. As a player, I want the phone to remind me to start the watch GPS, so that my marks have positions.
23. As a player, I want one "Start GPS" tap on the watch, so that the watch is ready for the full round.
24. As a player, I want to go to the hole before the GPS is ready, so that I never wait to play.
25. As a player, I want a warning if Battery Saver stops the GPS, so that I can change the setting or play without positions.

### Throws and score

26. As a player, I want one tap to mark my lie, so that the record of a throw takes almost no time.
27. As a player, I want a double pinch on the watch to make a mark, so that I can mark with gloves or wet hands.
28. As a player, I want a short vibration when the watch saves my action, so that I do not have to look at the screen.
29. As a player, I want to tap "In the basket" to end the hole, so that the last throw is counted.
30. As a player, I want to record an ace with "In the basket" only, so that the score is 1.
31. As a player, I want to add a penalty with its reason, so that the score and the next lie are correct.
32. As a player, I want to select "Here" or "Previous lie" after an out of bounds throw, so that the next throw starts at the correct place.
33. As a player, I want + and − to correct the score, so that a forgotten mark does not make the score wrong.
34. As a player, I want Undo for my newest action, again and again, so that I can reverse each wrong tap.
35. As a player, I want the app to ignore a second mark for 5 seconds, so that a double tap does not add a throw.
36. As a player, I want a throw to count when the GPS finds no good position, so that the score is always correct.
37. As a player, I want a clear vibration when a throw becomes an unplaced throw, so that I know that its position is absent.
38. As a player, I want the app to ask "fairway or off fairway" after my tee throw, so that I can record what GPS cannot find.
39. As a player, I want the app to suggest a putt range, so that I confirm it with one tap.
40. As a player, I want to select "Not a putt", so that a different type of throw does not change my putt statistics.
41. As a player, I want to ignore each question, so that it never stops my next tap.

### During the hole

42. As a player, I want to see the distance to the basket in feet on the watch and the phone, so that I can select a disc.
43. As a player, I want to see an approximate distance when the GPS error is large, so that I know how much to trust it.
44. As a player, I want to see the hole and my throws on a satellite map, so that I can see where I am.
45. As a player, I want a plain drawing when there is no network, so that I still see my throws and distances.
46. As a player, I want to change between the map and the plain drawing, so that I can use the better view.
47. As a player, I want the always-on display of the watch to show the hole, the par and the score, so that I can read them without a tap.
48. As a player, I want to go to the next hole with one tap, so that the app never moves before I am ready.
49. As a player, I want both devices to move together when they show the same hole, so that I tap only one time.
50. As a player, I want a question if I leave a hole that is not ended, so that I do not forget the last throw.
51. As a player, I want to skip a hole and return to it, so that I can play around a slow group.

### Phone and watch together

52. As a player, I want the watch to continue without the phone, so that I can walk away from my bag.
53. As a player, I want a small sign with the number of waiting actions, so that I know that the phone does not have them yet.
54. As a player, I want the watch to send its actions when the connection returns, so that I have nothing to do.
55. As a player, I want each action to count only one time, so that a new connection never changes the score.
56. As a player, I want to select the correct version of a hole when the two scores are different, so that the app does not guess.
57. As a player, I want to answer that question later, so that I can continue to play.
58. As a player, I want late marks from the watch to go into a finished round, so that I do not lose the last holes.
59. As a player, I want a warning when I finish a round and the watch is not connected, so that I know that marks can be absent.
60. As a player, I want a message when the two apps have different versions, so that I know that I must update them.

### End of a round

61. As a player, I want to finish a round before the last hole, so that I can stop when it gets dark.
62. As a player, I want to see the holes that are not ended before I finish, so that I can correct them.
63. As a player, I want a scorecard with the statistics of the round, so that I can see how I played.
64. As a player, I want the app to continue a round after the phone stopped the app, so that I do not lose a tap.
65. As a player, I want the app to ask about a round of an earlier day that is not finished, so that I can finish it.

### Corrections and past rounds

66. As a player, I want a list of all my past rounds, so that I can look at each one.
67. As a player, I want to correct all facts of a throw after the round, so that the record is correct.
68. As a player, I want to move a lie on the plain drawing and see the distances change, so that I can correct a bad position.
69. As a player, I want to give an unplaced throw a position, so that its distance is known.
70. As a player, I want to use my present position for a lie during a round, so that the correction is accurate.
71. As a player, I want to add or remove a throw at any place in the order, so that a forgotten throw goes to its correct place.
72. As a player, I want each correction to save immediately, with Undo, so that I do not need a "Save" step for each fact.
73. As a player, I want to see if a position was marked or moved by hand, so that I know how reliable it is.
74. As a player, I want to change the basket or the tee of a past hole, so that its par and distances are correct.
75. As a player, I want to delete a round after one question, so that a test round does not change my statistics.

### Statistics

76. As a player, I want the average and best score of each hole from the same tee to the same basket, so that I can see my progress.
77. As a player, I want my fairway hit percentage, so that I know how good my tee throws are.
78. As a player, I want the percentage of putts made for three ranges, so that I know which distance to practice.
79. As a player, I want the average and longest tee throw, so that I know my distance.
80. As a player, I want the count next to each percentage, so that I can see how much data it has.

### Backup and installation

81. As a player, I want Android to make an automatic backup, so that I have a copy with no work.
82. As a player, I want to export all data to one file, so that I have a second copy that I control.
83. As a player, I want a reminder after 5 finished rounds without an export, so that my file does not become old.
84. As a player, I want to import a file into an empty app, so that I can continue on a new phone.
85. As a player, I want a warning and a safety copy before an import replaces my data, so that I can reverse an error.
86. As a player, I want a warning if the automatic backup stops, so that I do not trust a copy that does not exist.
87. As the owner of the app, I want one command that installs both apps, so that an update is simple.
88. As the owner of the app, I want an update to keep all data, so that I never lose a round.

## Implementation Decisions

### Modules and structure

Details: [Which tools do we build with, and how do you install and test the app?](issues/07-build-tools-and-install.md)

- The project is native Kotlin in one repository with three parts:
  - **`phone`:** the phone screens, the database, the map, the export, the import and the backup.
  - **`watch`:** the watch screens, the foreground service and the watch GPS.
  - **`shared`:** pure Kotlin with no Android code. It contains the rules of a throw, the course rules, the distances, the circles, the statistics, the rules for a lost connection, and the message and export formats.
- **The screens contain no rules.** They show the state that `shared` gives, and send taps to it.
- `shared` has one entrance for a round. It receives actions, positions and the time. It returns the state of the round: scores, throws, questions, prompts, signs, messages and statistics.
- Three parts are replaceable: the GPS, the connection between the devices, and the clock.
- The phone screens use Jetpack Compose with Material 3. The watch screens use Compose for Wear OS with Material 3. The database is Room 3, and it is only on the phone. The messages use the Wearable Data Layer. There is no framework for dependency injection.
- The ticket contains the selected versions. If two versions do not operate together, use the newest versions that do. This does not need a new decision.
- The minimum and the target are API 37 on both devices. No other device needs support.

### Identity, signature and installation

- The package name of both apps is `com.andydyer.medisc`. It is permanent. Both apps must have the same package name and the same signature, or they cannot exchange data.
- The Android debug key of the Mac signs all builds. Never replace or delete this key. Android does not restore the automatic backup to an app with a different key.
- One command builds both release builds and installs one on each device with adb. It names the target device, and gives a clear error if a device is not connected.
- An install must never uninstall an app, because that deletes the rounds.
- Both apps always get the same version number, and it increases with each release.
- If the versions are different, the phone shows "Update both apps", and the watch cannot join a new round. The watch keeps the marks that it did not send, and sends them after the update.
- Version 1 does not use Google Play.

### Course model

Details: [What is a course?](issues/05-what-is-a-course.md)

- A course has a name and an ordered list of holes. A hole has a text name, one or more tees, and one or more baskets.
- A new course has one, two or three baskets and one, two or three tees on each hole. The app suggests two baskets and one tee. The names are "Main", or A and B, or A, B and C. Each par starts as 3. A basket or a tee that the player adds later starts with the pars of the first one.
- The par belongs to the combination of a tee and a basket.
- The player selects one basket and one tee for the round, and can change them on each hole. The screens show a name only if there is more than one.
- The player can mark each tee and each basket of the hole, also if the hole does not use it. This does not change the score, the par or the selection.
- A saved position of a tee or a basket has its coordinates, source, device, GPS error and time. The model also keeps the earlier positions.
- The source is marked, moved by hand, or imported. A tee or a basket is marked, or comes from a course file and has the source "imported". "Moved by hand" is for lies only.
- Each round saves, for each hole, the tee, the basket, the par, the tee position and the basket position that it used.
- "It moved" changes the current position for the present hole and for later rounds. "Correct the position" replaces the position in all rounds that used it. The app never calculates an average of marks.
- A first mark also gives distances to old rounds that had no position for that tee or basket.
- A removed hole that has old rounds becomes hidden. A removed hole with no rounds is deleted.
- The player can delete a course that has no rounds, after one question, but not during a round. The player cannot reverse this. A course with rounds stays.
- The player cannot remove a tee or a basket, or change the order of the holes. There are no layouts.

### Rules of a throw

Details, with example holes: [What are the rules of a throw?](issues/04-rules-of-a-throw.md)

- The hole score is the number of throws plus the penalty strokes. The app always calculates it. It is never a number that the player enters.
- The actions have these effects:

| Action | Score | Effect |
|---|---|---|
| Mark | +1 | Completes a throw. The position becomes the next lie. |
| In the basket | +1 | Adds the last throw and ends the hole. |
| Penalty with a reason | +2 | Adds a throw with one penalty stroke. The reason decides the next lie. |
| + | +1 | Adds an unplaced throw as the newest throw. |
| − | −1 | Removes the penalty stroke of the newest throw. If there is none, removes the newest throw. |
| Undo | Reverses | Reverses the newest action, back to the start of the hole. |

- The penalty reasons are OB, Mandatory, Lost, Re-throw and Other. For OB, Mandatory and Other, the player selects "Here" or "Previous lie". For Lost and Re-throw, the next lie is the previous lie.
- After the end of a hole, + and − change the throws immediately before the basket throw. The lowest score of an ended hole is 1.
- The app ignores a second mark for 5 seconds. "Here" obeys the same rule.
- A throw counts immediately. The device looks for a good position for a maximum of 10 seconds. If it finds none, the throw becomes an unplaced throw.
- A saved throw has: its place in the order, its next lie, its landing zone, its penalty with the reason, and its putt range. The next lie is a position with its GPS error, the previous lie, or not known. The putt range is also "confirmed", "not confirmed" or "Not a putt".
- The app asks "fairway or off fairway" after the first mark, if the lie is not in a circle. If the player ignores it, the value is "not known".
- The app suggests a putt range for the next throw when a lie is in circle 1 or circle 2. If the player ignores it, the suggestion stays as "not confirmed".

### GPS positions

Details: [How does the watch use its own GPS while it is connected to the phone?](issues/02-watch-own-gps.md) and its [research file](research/02-watch-own-gps.md)

- The watch uses the platform `LocationManager` with `GPS_PROVIDER`. It does not use the fused location provider or Health Services, because they can give the position of the phone. In the first round, the watch received positions while the phone GPS was off.
- The watch requests a position each second, in a foreground service of type `location` with an ongoing activity.
- The service must start while the watch app is visible. The phone cannot start it. For this reason, the watch has the "Start GPS" tap.
- A good position on the watch obeys all these values: the provider is `gps`, it is not a test position, it is 2 seconds old or less, and 4 or more satellites are in use on the watch in a status that is 5 seconds old or less.
- The largest reported GPS error of a good position is 10 m (33 ft) on both devices. It is one named value. It rejects only very bad positions, because the watch reported the same error (3.79 m) for all marks of the first round. The reported error is thus not a measurement of the true error.
- If a system update changes the source of the watch position, there is no special message. The app rejects a position that is not from the `gps` provider, and shows "finding GPS". The app cannot find a position of the phone that has the name `gps`. This is an accepted limit of version 1.
- The phone uses its own platform GPS provider, the same as the watch. The user confirmed this on 2026-12-27, because ticket 02 selected a source only for the watch.
- The phone requests positions only while the live round is visible, and does not use GPS in the background. The first mark after the player opens the phone can thus need some seconds. The user confirmed this on 2026-12-27.
- A mark uses the position of the device that the player taps. The app never replaces it with a position from a different source.
- The watch app needs the precise location, foreground service, location service and notification permissions. It does not request background location.
- A distance uses meters in the saved data and whole feet on the screen.

### Phone and watch agreement

Details, with 17 rules and 12 examples: [How do the phone and the watch agree after a lost connection?](issues/09-phone-watch-agreement.md)

- The phone holds the only official copy of the round. The watch has the course positions and the pars of the round, so that it can operate alone.
- The watch saves each action before it shows the result. Each action has a unique ID, a number, its round and its hole.
- The phone applies the actions in number order, waits if a number is missing, and ignores an ID that it already has. The watch deletes an action only after the phone confirms it.
- The position of a throw can arrive after the throw, with the ID of the mark.
- The watch also saves, numbers and sends the answers to the fairway and putt questions. Undo ignores them.
- **Conflict:** each device changed the same hole before it received the change from the other device. If the scores are the same, the app uses the watch version. If they are different, the player selects one full version. Until then, the hole uses the watch version and has a "check" sign. The app never adds the two versions together.
- Late actions go into a finished round, and the phone shows a message.
- If an import or a restore removed the round, or the player deleted it, the phone asks "Delete" or "Later" about the waiting actions. They never go into a different round.
- Undo reverses the newest action or correction of the hole, from either device. It also reverses a second mark of a tee or a basket.
- The watch can do the first mark of a tee or a basket. A second mark is only on the phone. If both devices did the first mark, the phone keeps its own position and tells the player.
- **Hole on each device:** if both devices are connected and show the same hole, a tap for the next hole moves both. All other changes move one device. After a lost connection, no device moves by itself, and the phone shows, for example, "Watch: hole 6 ›".
- **Data Layer:** use data items, and not messages, for actions. Give each action its own path, and call `setUrgent()`. Only the watch writes and deletes actions. Only the phone writes the official round and the confirmations. Use the connection state only for the "no phone" sign.

### Watch screens

Details, sizes and sources: [How do the watch screens look and operate?](issues/11-watch-screens.md), with a [prototype](prototypes/watch-screens/index.html)

- The hole screen shows, from top to bottom: the hole and the par, the distance to the basket, the score or the signs, the wide Mark band, and Undo with the list.
- The band shows Mark. If the distance is 66 ft or less, it shows "Missed, Mark" and "In the basket". If the distance is not known or the GPS error is large, it shows "Mark" and "In the basket". Before the first throw of the hole, it always shows only Mark.
- The crown opens the list from the hole screen, and scrolls in a list. It never changes data. The list has all other controls.
- A double pinch is the same as a tap on Mark, only on the hole screen. Keep this function separate, so that it is easy to remove.
- Questions show in the place of the distance. "Not a putt" is in the list.
- An ended hole has no Mark button. One tap goes to the next hole.
- The signs are "no phone" with the number of waiting actions, "check", "finding GPS", "GPS off" and "Battery Saver".
- A large GPS error shows an approximate distance in orange, for example "≈271" with "GPS ±60 ft".
- The always-on display shows the time, the hole, the par, the score and the signs, but no distance. A tap on it only starts the full screen.
- One short vibration means saved. Two short vibrations mean ready, or that something needs a look. Two long vibrations mean a problem. A lost connection gives no vibration.
- The design operates on both sizes of the Pixel Watch 3. A touch target is 48 dp or larger.

### Phone screens

Details of each screen: [How do the phone screens look and operate?](issues/12-phone-screens.md), with a [prototype](prototypes/phone-screens/index.html)

- **First screen:** one page with the messages, the play button, the export reminder, the courses, the last rounds, the statistics and the settings. An empty app shows only "Add a course" and "Import a file".
- **Live round:** the picture of the hole fills the screen, with the controls at the bottom. "In the basket" is always visible next to Mark. This is a known difference from the watch.
- **Hole menu:** a tap on the hole name shows the basket, the tee, the par, the marks of each tee and each basket, the average and best score, all holes, and "Finish the round".
- **Corrections:** the same screens operate during and after a round. Each tap saves immediately, and Undo reverses it. Only the screen to move a lie has "Save" and "Cancel".
- **Move a lie:** the lie stays below a fixed cross, and the player moves the plain drawing. Three distances change at the same time.
- **Round summary:** a scorecard with the statistics of the round. The same page shows each past round.
- **If the phone stops the app:** the phone saves each tap before it shows the result. On the same day, the app opens on the same hole. On a later day, it asks if the player wants to finish or continue. The app never finishes a round by itself.
- **Course changes** are not available during a round, except the basket, the tee, the par and the marks in the hole menu.

### Hole map

Details: [What can the Google hole map show with a weak network, and what do the terms permit?](issues/03-google-map-limits.md)

- With a network, the phone shows the Google satellite map with the points, lines and circles of the player. Without a network, or if the map does not load, it shows the plain drawing.
- Only one of the two views shows at a time.
- The player cannot place or move a point on the Google map. The app saves no position that comes from the Google map.
- The app does not cache map content, load it before the round, or save map pictures. It does not hide the Google logo or credit. "About" contains the notice about the Google terms.
- The app does not use a map ID, because loads with a map ID can have a charge.
- Marks, scores and distances never wait for the map.
- The API key is not in git. A build without the real key operates fully with the plain drawing. The key has restrictions to the package name, the signing certificate and the Maps SDK for Android.

### Statistics

Exact definitions, the table of special conditions, and an example round: [What is the exact definition of each statistic?](issues/10-statistic-definitions.md)

- Version 1 shows five statistics: the average and best score of each hole, the fairway hit percentage, the putts made percentage for three ranges, and the average and longest tee throw.
- Circle 1 is 10 m or less from the basket. Circle 2 is more than 10 m and up to 20 m. Compare in meters, and not in rounded feet.
- The putt ranges are 0–11 ft, 11–33 ft and 33–66 ft. A distance at a limit goes into the nearer range.
- The app suggests the 0–11 ft range, although the GPS error can put a putt near 11 ft in the wrong range. The player can change the range with one tap.
- A throw with a penalty has no throw distance, and its tee throw is a fairway miss.
- Only ended holes count in the average and best score. The app compares rounds from the same tee to the same basket, with all positions of that basket.
- Only finished rounds count in the statistics for all rounds. The app calculates the statistics again after each correction.

### Backup, export and import

Details: [How do you back up your rounds without a server?](issues/06-backup-without-a-server.md)

- Android automatic backup contains all rounds, throws and courses. The app uses its own `BackupAgent` with full backup, to know when Android asks for the data and if the data is too large.
- The export is one JSON file with a format version number. It contains all rounds, throws and courses, and the IDs of the watch actions that the phone saved. It contains no map pictures. The Android share menu opens for the destination.
- An import replaces all data and does not merge. It shows a warning first, and keeps the old data as one safety copy. The return to the safety copy is an exchange. Import is not available during a round.
- A course file adds courses, and does not change the rounds or the courses of the app. Only adb can send it, thus there is no screen for it. The app adds all courses of the file, or none. It refuses an ID that it already has, a file that is not correct, and a file during a round.
- Each app version reads all older export files and automatic backups. An older app refuses a newer file, and changes nothing.
- The settings show the date of the last export and the last date on which Android asked for the data, with a warning after 14 days.

## Testing Decisions

### What makes a good test

- A test uses the app from the outside. It gives actions, positions and time, and examines the result that the player would see. It does not examine internal parts.
- The hole score is the most important result. Each test of a round also examines that the score is the number of throws plus the penalty strokes.
- The examples in the tickets are tests. Use their numbers without changes.

### Test places

The user confirmed these three places.

**1. One full round in `shared`, without screens.** This is the main place, and most tests go here. A test runs a phone and a watch together in memory. It uses a test GPS, a test connection and a test clock. It can stop the connection, start it again, send an action two times, and change the order. It covers:

- the 8 example holes of the throw rules
- the 12 examples of the lost connection, and the hole that each device shows
- the examples of the course model, including "It moved" and "Correct the position"
- the course file, and each reason to refuse it
- the example round of the statistics, and the table of special conditions
- GPS with large errors, delays, gaps, and no good position for 10 seconds
- the recorded positions of a round, if the user permits them in the repository.

**2. The saved data on the phone.** A test saves rounds, exports them, imports the file and compares the result. It also opens databases and export files of older versions, refuses a newer file, adds the courses of a course file, and exchanges the safety copy. It runs on the Mac.

**3. A small number of full flows on emulators.** One full hole on the phone, and one on the watch. They show that the screens connect to the rules. There are no picture comparison tests.

### Limits for automatic tests

- Automatic tests never run on the real phone or watch, because a test run can uninstall the app and delete the rounds. The test command must select an emulator.
- The tests must not depend on a connection between a phone emulator and a watch emulator.

### Prior art

There is no app code yet. The score rules in the two prototypes gave correct results for the example holes. They are a reference only, and their code must not go into the app.

### Manual checks on the real devices

An emulator cannot show these facts. Do them before the first real round, unless the table says a different time.

| Check | Time |
|---|---|
| An automatic backup, an uninstall, a new install and a restore, with a test round only | Before the first real round |
| An export to Google Drive, an uninstall, a new install and an import, with a test round only | Before the first real round |
| The time for the devices to connect again, and the "no phone" sign | Before the first real round |
| The cross on the plain drawing, on the touch screen of the Pixel 8 | Before the first real round |
| How frequently a wrong double pinch occurs | In the first rounds |
| The phone in sun, in rain and with gloves | In the first rounds |
| The distance to the basket, "Missed, Mark" and the putt range question on a hole with a saved basket position | In the next round to the B baskets at West Fork |
| The position of the tee of hole 1 at West Fork. If it is wrong, use "Correct the position" | In the next round to the B baskets at West Fork |
| The Google map without a network, and the quality of the satellite image | When an API key exists |

## Out of Scope

These items are for later versions:

- A hole map on the watch.
- A rangefinder on the lock screen.
- Round ratings, player ratings, statistics filters and graphs.
- A screen to add a course file, course data directly from OpenStreetMap, and scorecard import from UDisc.
- Tracking of each disc.
- Group scorecards, and a round on the watch without the phone.
- Two baskets of one hole in the same round, and a change of the basket on the watch.
- Layouts, the removal of a tee or a basket, and a change in the order of the holes.
- Offline maps, saved map pictures, and a share function that contains the Google map.
- A setting for units.
- Installation through Google Play.
- Merge of an export file with existing data, and an automatic upload to Google Drive.

These items are not possible for a personal app, because they need data from many players:

- Live course traffic, global hole averages and global leaderboards.

## Further Notes

### Results of the first round

The first round was at West Fork on 2026-12-28. It decided the last open parts. Details: [ticket 08](issues/08-course-test-gps-battery.md).

- The design of the marks on the watch is final.
- The watch used about 12% of its battery each hour, with a position each second. The user accepts this.

### Order of the work

This was the order of the build:

1. The three parts of the project, and `shared` with test place 1.
2. The phone database, the export and the import, with test place 2.
3. The phone screens with the plain drawing.
4. The watch screens and the connection, without a final decision about the GPS values.
5. The watch GPS.
6. The Google map, when an API key exists.

### Actions of the user

- Save a copy of the Android debug key in 1Password before the first real round.
- Approve the installation of the absent SDK parts: a phone image for API 37, a Wear OS image, and the command-line tools.
- Make a Google Cloud project with billing and a restricted API key, if the satellite map is necessary. All other functions operate without it.
- Set the par of holes 3 and 7 at West Fork to 4 for the B baskets, if the signs at the tees agree with the official par.
