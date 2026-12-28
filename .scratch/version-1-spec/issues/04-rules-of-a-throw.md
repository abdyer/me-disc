# What are the rules of a throw?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: none

## Question

What does the app save for each throw, and how do the throws and penalties make the hole score?

- Penalties: out of bounds, a missed mandatory, a lost disc, and a throw again from the same lie.
- Which facts must the player tap, and which facts does the app calculate? GPS cannot find a fairway hit, for example.
- Which tap ends a hole, and how does the app know that the last throw went into the basket?
- What occurs when the player forgets a mark, marks two times, or marks at the wrong place?
- What occurs to the throws when the player changes the score with + or −?

## Answer

The user confirmed these rules on 2026-12-27.

**The hole score is always the number of throws plus the penalty strokes.** The app calculates it from the saved throws. The player never enters it as a number, thus the score and the throws cannot disagree.

### The taps

| Tap | Effect on the score | Effect on the throws |
|---|---|---|
| Mark | +1 | Completes a throw. It means "my disc stopped here". The position becomes the next lie. |
| In the basket | +1 | Adds the last throw with the landing zone "basket", and ends the hole. |
| Penalty, then a reason | +2 | Adds a throw with one penalty stroke. The reason decides the next lie. |
| + | +1 | Adds an unplaced throw as the newest throw. The next lie is not known. |
| − | −1 | Removes the penalty stroke of the newest throw. If there is none, removes the newest throw. |
| Undo | Reverses the last tap | Reverses the newest action of any type. The player can repeat it back to the start of the hole. It is on the watch and the phone. |

A hole starts at the tee, and the tee needs no tap.

### Penalties

The four PDGA cases in the question each add one penalty stroke. Only the next lie is different.

| Reason | Next lie |
|---|---|
| OB (out of bounds) | The player taps "Here" or "Previous lie". |
| Mandatory (missed mandatory) | The player taps "Here" (the drop zone) or "Previous lie". |
| Lost (lost disc) | The previous lie, with no more taps. |
| Re-throw (abandoned throw) | The previous lie, with no more taps. |
| Other (hazard, disc above 2 m, stance violation) | The player taps "Here" or "Previous lie". |

- "Here" saves the current position. It obeys the same 5-second and 10-second rules as a mark.
- For a lost disc with a drop zone, the player corrects the lie on the phone.
- If − removes a penalty stroke, the throw stays, its penalty reason goes away, and the next lie does not change.

Sources: [PDGA Official Rules](https://www.pdga.com/book/export/html/236656) 804.01, 805.02, 805.03, 806.02, 806.05, 808 and 809.01. The [changes for 2027](https://www.pdga.com/news/official-rules-disc-golf-and-competition-manual-disc-golf-events-updated-2027) start on 2027-01-01. The proposed change to the lie after an abandoned throw is not in them.

### Facts from the player and facts from the app

The player taps:

- The marks, the penalties and their reasons, and "In the basket".
- **Fairway or off fairway**, for the tee throw only. The question comes after the first mark, if the lie is not in circle 1 or circle 2. If the player ignores it, the app saves "not known".
- **The putt distance range**, for each putt, made or missed. When a lie is in circle 1 or circle 2, the app shows the suggested range for the next throw. The player confirms or changes it. If the player ignores it, the app keeps the suggestion as "not confirmed". The question never stops the next tap.

The app calculates:

- The hole score.
- The throw distance and the distance to the basket, if both positions are known.
- Circle 1 and circle 2, from the distance to the basket.
- The landing zone "out of bounds" (from the penalty reason) and "basket" (from the end tap).

A putt from a lie that is not known, or on an unmapped hole, has no suggested range. The player can enter the range.

### The end of a hole

- "In the basket" ends the hole. GPS cannot show that the disc is in the basket.
- If the player goes to the next hole without this tap, the app asks, for example, "Hole 4: last throw in the basket? Score 3". "Yes" adds the basket throw and ends the hole. "No" keeps the hole not complete, and the player can correct it later.
- After the end, + and − change the throws immediately before the basket throw. The basket throw stays last and keeps its putt range. The hole stays ended. The lowest score is 1.

### Errors with marks

- **Forgotten mark, before the next mark:** tap +, then mark. The two throws that touch the lie that is not known have no throw distance.
- **Forgotten mark, after the next mark:** Undo, tap +, then mark again. If the player only taps +, the score is correct, but the unplaced throw is at the wrong place in the order. The player can correct the order on the phone.
- **Double mark:** the app ignores a second mark for 5 seconds. For a later double mark, use Undo or −. There is no distance check, because the lie after a missed putt can be nearer than the GPS error.
- **Mark at the wrong place:** Undo, go to the disc, and mark again. The player can also move the lie on the phone.
- **No good position:** the throw counts immediately. The device tries to find a position for 10 seconds. If it finds none, the throw becomes an unplaced throw and the watch vibrates. This confirms the proposal from [ticket 02](02-watch-own-gps.md).

### Corrections on the phone

During or after a round, the player can correct all facts of a throw: move a lie, give a position to an unplaced throw, add or remove a throw at any place in the order, and change the penalty, the landing zone or the putt range. The app then calculates the hole score again.

### Saved facts of a throw

- Its place in the order of the hole.
- The next lie: a saved position with its GPS error, the previous lie, or not known. The start of a throw is the next lie of the throw before it, or the tee.
- The landing zone, or "not known".
- The penalty: none, or one penalty stroke with its reason.
- For a putt: the distance range, and if the player confirmed it. The range can also be "Not a putt". [Ticket 10](10-statistic-definitions.md) added this value and set the limits of the ranges.

Only a throw with a next lie that is not known is an unplaced throw. A Lost or Re-throw penalty is not an unplaced throw, because its next lie is the previous lie.

For each hole, the app also saves if the hole is ended.

### Example holes

M = mark, B = In the basket.

| Hole | Taps | Hole score |
|---|---|---|
| Normal | M, M, B | 3 |
| Ace | B | 1 |
| Tee throw out of bounds | Penalty OB Here, M, B | 4 (3 throws + 1 penalty stroke) |
| Lost disc from the tee | Penalty Lost, M, B | 4 (throw 2 starts at the tee) |
| Second lie forgotten, seen at the third lie | M, +, M, B | 4 |
| Mark forgotten, seen after the end | M, B, + | 3 |
| Double mark after 5 seconds | M, M, Undo, B | 2 |
| End tap forgotten | M, M, next hole, Yes | 3 |
