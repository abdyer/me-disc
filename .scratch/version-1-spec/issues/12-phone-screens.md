# How do the phone screens look and operate?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:prototype
Type: prototype
Status: resolved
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

## Answer

The user confirmed this design on 2026-12-27, one group of screens at a time.

**The live round shows the hole on the full screen, with the controls at the bottom. The player moves a lie on the plain drawing below a fixed cross, and the plain drawing is sufficient for this in version 1.**

The prototype is [index.html](../prototypes/phone-screens/index.html). Open it in a browser. It is temporary, and its code must not go into the app. Its positions and rounds are invented.

| Choice | Selected | Rejected |
|---|---|---|
| Live round | Picture first | Picture and throw list; numbers first |
| Move a lie | Move the drawing below the cross | Drag the point; step buttons |
| First screen | One page | Four tabs |
| Round summary | Scorecard | List of holes |

### First screen

From top to bottom:

1. Messages from the watch, if there are any.
2. "Play West Fork", which is the course of the last round. During a round, this button is "Continue the round".
3. The export reminder, if it applies.
4. The other courses, and "New course".
5. The last three rounds, and "All rounds".
6. "Statistics" and "Settings".

An empty app shows only "Add a course" and "Import a file".

### New course

- The player enters the name, the number of holes, and the number of tees on each hole.
- **Correction on 2026-12-28:** the player also enters the number of baskets on each hole, and the app suggests two. The basket has the same choices as the tee on all screens. Refer to the correction in [ticket 05](05-what-is-a-course.md).
- **Addition to ticket 05:** the number of tees is one, two (A, B) or three (A, B, C). The usual value is one, and the tee then has the name "Main".
- Each tee starts with par 3.

### Start of a round

- The player selects the tee and the first hole, then taps "Start the round". The tee choice does not show if the course has only one tee name.
- The first hole is hole 1, unless the player changes it. The holes continue in the order of the course, and hole 1 comes after the last hole. A round that starts on hole 10 thus ends after hole 9.
- The screen reminds the player to tap "Start GPS" on the watch.

### Live round

| Part | Content and behavior |
|---|---|
| Top | ‹ and ›, and the hole name with the par, the tee and the total. A tap on the name opens the hole menu. |
| Distance | The distance from the phone to the basket in whole feet. "–" with "no basket position" if it is not known. A large GPS error shows "≈256 ft" and "GPS ±60 ft", as on the watch. |
| Map, Drawing | Changes between the Google map and the plain drawing. Only one shows. |
| +, −, Fit | Changes the zoom. The player can also drag the picture. |
| A number on the picture | Opens the details of that throw. This operates on both views. |
| Throws | Opens the throw list. |
| Question | Fairway or off fairway, or the putt range with the suggestion highlighted. The player can ignore it. "Not a putt" is one of the four buttons. |
| −, score, + | As in ticket 04. |
| Penalty | The reason, then "Here" or "Previous lie" for OB, Mandatory and Other. |
| Undo | Reverses the newest change of the hole. The player can repeat it. |
| Mark | One tap. It then shows "Marked ✓" for 5 seconds, or "Finding position…". After the first throw, it shows "Missed, Mark" if the distance is known and 66 ft (20 m) or less. |
| In the basket | Always visible next to Mark. It ends the hole. |

- **Difference from the watch:** the watch shows "In the basket" only near the basket, or if the distance is not known. The phone has space for both buttons. The user was told about this difference and did not reject it.
- **No network:** the plain drawing shows, with the sign "no network: plain drawing".
- **Build without the API key:** the plain drawing shows, and there are no Map and Drawing buttons.
- **No watch:** a small "no watch" sign shows.

### End of a hole and the next hole

- An ended hole shows its result against par, −, +, Undo and a large "Hole 5 ›" button. It has no Mark button.
- The player goes to the next hole with one tap, never automatically.
- If the hole has throws but is not ended, the phone asks "Last throw in the basket?" with the score, "Yes" and "No, not ended".

### Which hole each device shows

1. If both devices are connected and show the same hole, a tap for the next hole on one device moves both.
2. All other changes of the hole move only one device. An open list or correction on the phone does not close when the watch moves.
3. After a lost connection, no device moves by itself. If the holes are different, the phone shows "Watch: hole 6 ›". A tap goes to that hole.

### Skipped hole and early finish

- › goes past a hole with no throws without a question. The hole shows "–", and the player can go back to it.
- "Finish the round" is in the hole menu. After the last hole, the large button does the same.
- The question shows the total, the holes that are not ended, and the holes that were not played. If a group has six holes or fewer, the player can tap one to go to it.
- Only ended holes count in the total and in the comparison with par.

### If the phone stops the app

- On the same day, the app opens directly on the hole that the player played, with "The round continues. All your taps are saved." The phone must thus save each tap before it shows the result.
- If the phone still looked for the position of a mark, that throw becomes an unplaced throw, and the message says so.
- On a later day, the app asks "The round of yesterday is not finished", with "Finish the round" and "Continue to play". The app never finishes a round by itself.

### Hole menu

A tap on the hole name shows:

- The tee, "+ Tee", and the par with − and +.
- "Mark the tee" and "Mark the basket", or "again" if the position exists.
- The average and best score of the player from this tee.
- All holes with their scores, to go to a hole.
- "Home screen" and "Finish the round".

### First round on a course with no data

- **"Mark the tee"** shows before the first throw, and **"Mark the basket"** shows after the hole ends. Each has "Skip", and it shows again in the next round.
- The score is correct without these marks. After a mark, the app calculates the missing distances.
- If there is no good position, the prompt stays, and the phone says "No good position. Try again."
- A second mark asks "Why do you mark it again?", with "It moved" and "Correct the position", an explanation of each, and the distance from the old mark.

### Changes to a course

- "Edit" on the start screen opens the list of holes, with the pars and the absent positions. It is not available during a round.
- The player can rename the course, a hole or a tee, change a par, add a tee, add a hole before or after a hole, and remove a hole.
- A hole in old rounds becomes hidden, and "Show again" brings it back. A hole in no round is removed.
- The player cannot remove a tee or move a hole in the order. The user accepted this.

### Corrections

The same screens operate during and after a round.

- **Throw list:** all throws with their distance and facts. "Add a throw here" shows between all throws. A new throw has no position.
- **Throw details:** the lie, the landing zone, the penalty, the putt range, "Add a throw before", "Add a throw after" and "Remove this throw". They also show the source, for example "Marked on the watch, GPS ±10 ft" or "Moved by hand".
- The landing zone comes from the position if the lie is in circle 1 or circle 2, and from the penalty for OB. The player cannot change it then.
- A throw from the tee has no putt range.
- If the player removes the basket throw, the hole is not ended.
- **Save:** each tap saves immediately, with no question. Undo reverses it. Undo is also in the throw list and the throw details.
- **Move a lie:** the lie stays below a cross in the center, and the player drags the drawing. The top shows three distances that change: this throw, to the basket with its circle, and the next throw. A dashed ring shows the old lie. "Save" or "Cancel" closes the screen.
- **Position for an unplaced throw:** the same screen. It starts halfway between the known lies before and after the throw.
- **"Use my position now"** is available during a round. It saves a position from GPS, with the usual GPS error, and not a position "moved by hand".

**Is the plain drawing sufficient to correct a lie? Yes, for version 1.** The tee, the basket, the other lies, the circles and the distances are the references. The weak point is a lie far from the basket after the round: the drawing has no trees or paths, so that position is only an estimate. The hole score stays correct.

### Round summary and past rounds

- The summary shows after the finish, and for each past round. It has the total, "17 of 18 holes" if some holes are not ended, the scorecard, and the statistics of the round.
- The scorecard shows the score and par of each hole. Green is below par, and red is above par. A tap opens the hole.
- The hole of a past round has the same picture and corrections, with −, +, Undo and "Throws". If it is not ended, "In the basket" ends it.
- **Addition: tee of a past hole.** The player can change the tee that the hole used. The hole then uses the par and position of that tee.
- **Addition: "Delete this round".** The app asks one time, and the player cannot reverse it. The user confirmed both additions.

### Statistics

- One page has the fairway hits, the average and longest tee throw, and the putts made for three ranges, for all finished rounds on all courses.
- Below, a table has the par, average, best score and number of rounds of each hole, for the selected course and tee.
- Each percentage shows its count, and "–" means no data. There are no graphs and no filters.

### Export, import and backup

- **Export:** "Export all data" opens the Android share menu. The settings show the date of the last export and the number of finished rounds since then.
- **Reminder:** it shows on the first screen after 5 finished rounds without an export, with "Export" and "Not now". After "Not now", it shows again when the player finishes one more round.
- **Import:** the warning shows the number of rounds in the file and on the phone, and the dates of the rounds that are not in the file. The buttons are "Replace all data" and "Cancel". Import is not available during a round. A file from a newer version gives "Update the app first".
- **Safety copy:** "Go back to the old data" exchanges the safety copy and the current data. The player can thus reverse it.
- **Automatic backup:** the settings show the date on which Android last asked for the data. They show a warning after 14 days, or if the data is too large. The Settings button then has a "!" sign.
- "About" in the settings contains the short notice about the Google terms.

### Messages about the watch

| Message | Choices |
|---|---|
| "Hole 4. Which is correct?", with the score and the number of throws of each version | "Watch", "Phone" or "Later" |
| "The watch added 3 throws to holes 17 and 18", after the round | "See the round" or "OK" |
| "The watch has 3 throws for a round that is not in the app", after an import | "Delete" or "Later" |
| "The watch possibly has marks that it did not send", when the player finishes without a connection | "Finish the round" or "Continue to play" |
| "Both devices marked the tee of hole 4. The app uses the position of the phone." | None |
| "Update both apps", if the phone app and the watch app have different versions. [Ticket 09](09-phone-watch-agreement.md) added this message. | None |

After "Later" for a conflict, the hole has a "check" sign and uses the watch version. A tap on the sign opens the question. The question shows again when the player finishes the round. The player can select "Later" there also, and the finished round keeps the sign.

### Agreement with the watch

The names of the controls, the penalty steps, the conflict question, the tap to the next hole and the prompts agree with [ticket 11](11-watch-screens.md). The one difference is the "In the basket" button, as written above.

### Effects on other tickets

- **Ticket 05:** a new course also asks for the number of tees. The player can change the tee of a past hole.
- **Ticket 06:** the return to the safety copy is an exchange.
- **Ticket 09:** a correction is a change of the hole, but it is not in the list of actions. Undo also reverses it, from either device. The devices must also send each other the hole that they show, and the watch must obey the rules above. If the player deletes a round, rule 17 applies to its waiting actions.
- **Ticket 11:** the open item about the hole on each device is decided here.

### Not tested

- The prototype ran only in a browser on a computer. No test on the Pixel 8 was done, thus the touch control of the cross, and the use in sun, in rain or with gloves are not known.
- The satellite map, the share menu, the file picker and the return after a stop of the app are only placeholders.
- "Replace all data" had an error when the user first tried it. The error was corrected and tested before the last group. The user confirmed the import design, but did not say that they tried it again.
- In the prototype, Undo also reverses the mark of a tee or a basket, including "It moved" and "Correct the position". The user confirmed this later, in [ticket 09](09-phone-watch-agreement.md).
- The limit between a good and a large GPS error comes from [ticket 08](08-course-test-gps-battery.md).
