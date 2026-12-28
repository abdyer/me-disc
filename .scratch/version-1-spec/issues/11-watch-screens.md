# How do the watch screens look and operate?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:prototype
Type: prototype
Status: resolved
Blocked by: 04, 09

## Question

How does the player mark a lie, correct the score, confirm a putt and read the distance on the watch?

- Make a simple prototype of the screens for one hole, from the tee to the basket.
- The mark is the most frequent action. It must need only one tap.
- Decide how the player reverses a wrong tap.
- Decide the use of the crown, the vibration and the always-on display.
- From [ticket 02](02-watch-own-gps.md): the phone cannot start the watch GPS by itself. Include the one tap that starts the GPS for a round, a "GPS ready" status, and a warning if Battery Saver stops the GPS.
- From [ticket 04](04-rules-of-a-throw.md): include Mark, In the basket, Penalty (five reasons, and "Here" or "Previous lie" for three of them), +, − and Undo. The player can ignore the fairway and putt range questions. The watch vibrates when a throw becomes unplaced.
- From [ticket 05](05-what-is-a-course.md): if ticket 09 permits a mark of a tee or a basket on the watch, include the prompts for it.
- From [ticket 09](09-phone-watch-agreement.md): the watch can do the first mark of a tee or a basket. Include the "Mark the tee" and "Mark the basket" prompts, the "no phone" sign with the number of waiting actions, the conflict question and the "check" sign.
- From [ticket 10](10-statistic-definitions.md): the putt question has four choices: 0–11 ft, 11–33 ft, 33–66 ft and "Not a putt". Distances are in whole feet.

## Answer

The user confirmed this design on 2026-12-27.

**The hole screen has one wide Mark band. Near the basket, the band divides into "Missed, Mark" and "In the basket". Undo is always visible, and a list has all other controls.**

The prototype is [index.html](../prototypes/watch-screens/index.html). Open it in a browser. It is temporary, and its code must not go into the app. The design is layout C, with the first choice in each line of "Choices to compare". Layouts A and B were rejected.

**This design depends on [ticket 08](08-course-test-gps-battery.md).** If that test shows that the watch gives the position of the phone, the decision about marks on the watch must open again.

### The hole screen

From top to bottom:

| Part | Content |
|---|---|
| Top line | The hole name and the par, for example "Hole 4 · Par 3". While a question shows, the distance replaces the par. |
| Distance | The distance to the basket in whole feet, in large numbers. "–" if it is not known. |
| Small line | The hole score, or the signs if there are any. |
| Center band | Mark, or two buttons: "Missed, Mark" and "In the basket". |
| Bottom | Undo, and "Score 2, more", which opens the list. |

The center band changes with these rules:

| Condition | Center band |
|---|---|
| No throw on the hole yet | Mark |
| The distance is known and more than 66 ft (20 m) | Mark |
| The distance is known and 66 ft (20 m) or less | "Missed, Mark" and "In the basket" |
| The distance is not known, or the GPS error is too large | "Mark" and "In the basket" |

For an ace, the player opens the list and taps "In the basket".

The list has, in this order: In the basket, Penalty, Undo, − and +, Putt range, "Which score is correct?" (only with a "check" sign), the previous and the next hole, and Back.

### Controls

| Control | Behavior |
|---|---|
| Mark | One tap saves the mark. The button then shows "Marked ✓" and ignores more taps for 5 seconds. If there is no good position yet, it shows "Finding position…". |
| Undo | Reverses the newest action of the hole that the watch shows. It is on the hole screen and on the screen of an ended hole, and has no time limit. This is how the player reverses a wrong tap. |
| Penalty | In the list. The player taps the reason. For OB, Mandatory and Other, the player then taps "Here" or "Previous lie". |
| − and + | In the list, and on the screen of an ended hole. |
| Crown, turn | Down opens the list from the hole screen. In a list, it scrolls. It never changes the score or other data. |
| Crown, press | Not available to the app. The system uses it. |
| Double pinch | The same as a tap on Mark, only on the hole screen. It also makes a mark when two buttons show, and it never selects "In the basket". It has no function on other screens. |

### Questions after a mark

The questions show in the place of the distance, above the center band. The player can ignore them. They never stop the next tap.

- **Fairway:** "Fairway" or "Off", after the first mark, with the conditions of ticket 04.
- **Putt range:** "0–11", "11–33" and "33–66" next to each other, with the suggested range highlighted. One tap confirms it or changes it. The fourth choice, "Not a putt", is in the list below "Putt range", because four buttons of sufficient size do not fit. The player also uses "Putt range" to change an answer, or to enter a range when the app has no suggestion.
- Undo does not reverse an answer alone. The player corrects a fairway answer on the phone.

### Start of a round

1. Before the round: "No round. Start the round on the phone".
2. When the phone starts the round: a large "Start GPS" button. This is the one necessary tap on the watch.
3. "Finding GPS…", with a "Go to hole 4" button. When the GPS is ready, the watch vibrates and opens the hole.

If the player goes to the hole before the GPS is ready, a "finding GPS" sign shows. The score is correct, but a mark with no good position in 10 seconds becomes an unplaced throw.

**Battery Saver:** the watch shows "Battery Saver is on. It stops the GPS. Marks have no position", with "Open settings" and "Play without GPS". The warning shows at the start, and also if Battery Saver starts during the round. After "Play without GPS", a "Battery Saver" sign stays on the hole screen.

### Tee and basket prompts

- **"Mark the tee"** shows before the first throw, if the tee has no position.
- **"Mark the basket"** shows after the hole ends, if the basket has no position.
- Each prompt has "Skip". It shows again in the next round.
- If there is no good position, the watch gives two long vibrations and the prompt stays.

### End of a hole

- After "In the basket", the watch shows the hole score, the difference from par, −, Undo, +, and a large "Hole 5 ›" button.
- The player goes to the next hole with one tap. The app never does it automatically, because Undo operates only on the hole that the watch shows.
- The screen of an ended hole has no Mark button. Thus a forgotten tap on "Hole 5 ›" cannot put a mark on the wrong hole.
- If the player selects the next hole in the list and the hole has throws but is not ended, the watch asks "Last throw in the basket?" with the score, "Yes" and "No, not ended". A hole with no throws needs no question.
- After the last hole, the watch shows "Finish the round on the phone".

### Signs and the conflict question

- **"no phone · 3 waiting"**, **"check"**, **"finding GPS"**, **"GPS off"** and **"Battery Saver"** are small orange text on the hole screen. A lost phone connection gives no vibration.
- **Conflict:** "Hole 4. Which is correct?", with two large buttons that show "Watch" and "Phone" with their scores, and "Later". After "Later", the "check" sign stays, and the player can open the question from the list.

### Large GPS error

- The watch shows an approximate distance in orange, for example "≈271" with "GPS ±60 ft".
- The center band shows "Mark" and "In the basket" after the first mark, because the circle is not known.
- **Open:** the limit between a good and a large error. The prototype uses 33 ft only as an example. Ticket 08 must recommend the value.

### Always-on display

- It shows the time, the hole, the par, the score and the signs, in dim text on black. It does not show the distance, because the system usually updates this screen only about once each minute.
- A tap on it only starts the full screen. It never makes a mark.

### Vibrations

| Pattern | Meaning | When |
|---|---|---|
| One short | The action is saved | Mark, Penalty, +, −, Undo, and the mark of a tee or a basket |
| Two short | Something is ready or needs a look | GPS ready, hole ended, conflict question |
| Two long | A problem | A throw becomes unplaced, a tee or basket mark has no good position, Battery Saver stops the GPS |

The answers to questions and the loss of the phone connection give no vibration.

### Rain, cold weather and gloves

- The Mark band is as wide as the screen, and it is the largest control.
- The double pinch makes a mark without the touch screen. The short vibration confirms it without a look at the screen.
- The other actions need a tap. No setting for gloves was found for the Pixel Watch 3.
- **Not tested:** how frequently a wrong double pinch occurs, for example when the player holds a disc. A test on the real watch must show it. The app must keep this function separate, so that a builder can remove it easily.

### Sizes

- The Pixel Watch 3 has 456 × 456 pixels (45 mm) or 408 × 408 pixels (41 mm). With an assumed scale of 2 pixels for each dp, this is 228 dp and 204 dp. The design must operate on both sizes.
- A touch target is 48 × 48 dp or larger. Essential text is 12 sp or larger, and other text is 10 sp or larger. The prototype does not obey the text rule for each small text, but the app must.
- The app must also obey the font size setting of the system.

### Tests

- The score rules in the prototype gave the correct results for the example holes of ticket 04 and for two conflict cases of ticket 09.
- The prototype ran only in a browser on a computer. No test on the watch was done.

### Effects on other decisions

- **Ticket 09:** its list of actions does not contain the answers to the fairway and putt questions. The watch must also save, number and send them. Undo ignores them.
- **Ticket 12:** the phone must use the same names for the controls, the same penalty steps and the same conflict question.
- **Still open:** which hole each device shows when the connection returns, if the player moved to a different hole on only one device.

### Sources

- [Accessibility on Wear OS](https://developer.android.com/training/wearables/accessibility) and [Wear OS app quality](https://developer.android.com/docs/quality-guidelines/wear-app-quality): touch targets and text sizes.
- [Screen sizes](https://developer.android.com/design/ui/wear/guides/foundations/screen-sizes): the 225 dp limit between small and large screens.
- [Always-on apps](https://developer.android.com/training/wearables/always-on): updates about once each minute, and 85% black pixels.
- [One-handed gestures with Compose](https://developer.android.com/training/wearables/compose/one-handed-gestures): double pinch on the Pixel Watch 3 with Wear OS 7.
- [Physical buttons](https://developer.android.com/training/wearables/ui/multi-function): the power button is not available to the app.
- [Vodafone device guide](https://deviceguides.vodafone.co.uk/google/pixel-watch-3-android-wear-os/specifications/): the screen pixels, read as a search result.
