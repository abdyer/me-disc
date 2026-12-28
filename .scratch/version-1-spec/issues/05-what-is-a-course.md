# What is a course?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: none

## Question

What are the parts of a course in the data model, and how does the player record and change them?

- Layouts, more than one tee on a hole, and more than one basket position on a hole.
- A basket that moves: do the old rounds keep the old position?
- When and how the player records the tee, the basket and the par during the first round on a course.
- A second mark of the same tee or basket: does it replace the old position, or does the app calculate an average?
- Which rounds the app compares when it calculates the average and best score for a hole.
- From [ticket 01](01-openstreetmap-course-data.md): does the app save the source of each position, so that a later import stays separate from the marks of the player? Is a hole number text, because values such as `15b` occur? West Fork seems to have two sets of tees, A (green) and B (orange). Confirm this with the user.
- From [ticket 03](03-google-map-limits.md): the player must not set a tee or a basket from the Google satellite image.

## Answer

The user confirmed this model on 2026-12-27.

> **Correction on 2026-12-28: a hole has one or more named baskets.** The fact about West Fork below was wrong. West Fork has one tee and two baskets, A and B, on each hole. One tee and two baskets is the usual case for this player.
>
> - Each basket has a name, its current position and its earlier positions, the same as a tee.
> - The par, the average and the best score belong to the combination of a tee and a basket.
> - The player selects one basket for the round, and can change it on a single hole.
> - "It moved" is for one basket that has a new position. It is not for a change to a different basket.
>
> Where the text below disagrees with this correction, the correction is valid. The spec has the full model.

**A course is an ordered list of holes. Each hole has one or more tees and one current basket. Each round saves the tee, the par and the basket position that it used on each hole.**

### Parts of a course

| Part | Facts |
|---|---|
| Course | Its name, and its holes in an order. |
| Hole | Its name (text, such as `7` or `15b`), its place in the order, one or more tees, and one basket. |
| Tee | Its name (such as "A"), its par, its current position and its earlier positions. |
| Basket | Its current position and its earlier positions. |
| Position of a tee or a basket | The coordinates, the source, the device, the GPS error and the time. |
| Hole in a round | The tee, the par, the tee position and the basket position that the round used. |

A position can be absent. The hole is then playable, and the score is correct.

### Layouts and tees

- Version 1 has no layouts. A later version can add them, because each round saves the tee of each hole.
- The player selects the tee when the round starts. The player can change it on a single hole.
- If a course has one tee for each hole, the app names it "Main" and does not ask the player to select a tee.
- ~~West Fork has two tees on each hole, A (green) and B (orange).~~ This was wrong. Refer to the correction above.

### A new course and the first round

- The player enters the name of the course and the number of holes. The app makes the hole names 1, 2, 3 and so on. All other data can come later. [Ticket 12](12-phone-screens.md) added the number of tees on each hole, from one to three. It also lets the player change the tee of a past hole.
- The player can rename, add or remove a hole later. If a removed hole has old rounds, the app hides it from new rounds, and the old rounds keep it.
- If the tee has no position, the app shows "Mark the tee" before the first throw.
- If the basket has no position, the app shows "Mark the basket" after the hole ends.
- These two marks are not throws, and they do not change the score. The player can ignore each one. The app then shows it again in the next round.
- The par belongs to the tee. The app suggests par 3 for a new hole, and the par of the first tee for a second tee. The player changes it with + or −. Old rounds keep the par that they used.
- After the first mark of a tee or a basket, the app also calculates the distances for the throws that the player already made. This includes the throws in old rounds that had no position for that tee or basket.

### A second mark of the same tee or basket

The app asks for the cause. It never calculates an average of the marks.

- **"It moved":** the new position becomes the current one. It applies to the hole that the player plays now and to later rounds. Old rounds keep the old position.
- **"Correct the position":** the new position replaces the wrong one. The app calculates the distances again in all rounds that used it.

If a basket goes back to an earlier position, the player marks it again and taps "It moved".

Undo reverses a second mark, the same as each other change. The user confirmed this in [ticket 09](09-phone-watch-agreement.md).

### Average and best score

The app compares all rounds from the same tee of the hole, with all basket positions. When the basket moves, the average continues. Ticket 10 decides how an unfinished round changes the statistics.

### Source of a position

- The app saves the source of each position: marked, moved by hand, or imported.
- In version 1, a tee or a basket can only be marked. The player stands at it and taps. The player cannot move it by hand on the plain drawing, or set it from the Google satellite image.
- "Moved by hand" is for lies only.
- "Imported" is for a later version. An import never replaces a position that the player marked.

### Examples

| Event | Result |
|---|---|
| Round 1 uses basket position P1 on hole 7. In round 2, the player marks P2 and taps "It moved". | Round 1 keeps P1. Round 2 uses P2. Both rounds are in the same average. |
| In round 2, the player taps "Correct the position". | P2 replaces P1, and the distances in round 1 change. |
| The basket moved before round 2, but the player marks it only in round 3 and taps "It moved". | Round 2 keeps P1, so its distances are wrong. Its score is correct. This is an accepted limit of version 1. |
| The player plays A, but uses B on hole 5. | Hole 5 uses the par and the average of B. |
| Hole 5 is par 4 from A. The player changes it to par 3. | Old rounds keep par 4. New rounds use par 3. |
| The player ignores "Mark the basket" on hole 3. | Hole 3 stays unmapped. The score is correct, and the app shows the prompt again in the next round. |
| The course has a hole `15b`. | The order of the course puts it between 15 and 16. |
