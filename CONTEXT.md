# me-disc

me-disc is a personal app that records disc golf rounds on a phone and a watch. It keeps the score and the position of each throw.

## Language

**Course**:
A named place with holes in a fixed order.
_Avoid_: Layout, track

**Hole**:
One part of a course, with one or more tees and one or more baskets. Its name is text, such as "7" or "15b".
_Avoid_: Basket (when you mean the full hole)

**Tee**:
The place where the player makes the first throw of a hole. A hole can have more than one tee. Each tee has a name. Most holes have one tee.
_Avoid_: Tee box, pad

**Basket**:
The target of a hole. A hole can have more than one basket, and each basket has a name. The player throws to one of them in a round. Each basket has one current position, and old rounds keep the position that they used.
_Avoid_: Pin, target, goal

**Par**:
The expected hole score from one tee to one basket. Old rounds keep the par that they used.
_Avoid_: Hole par

**Throw**:
One release of a disc by a player on a hole. A throw starts at a lie and has a result.
_Avoid_: Shot, drive (a drive is only one type of throw)

**Lie**:
The position from which the player makes the next throw. The tee is the first lie of a hole.
_Avoid_: Spot, landing point

**Mark**:
The act of saving the current position as a lie, a tee or a basket. The position is that of the device that the player taps. A mark of a lie means that the disc stopped there, and only this mark completes a throw.
_Avoid_: Drop pin, check in

**Unplaced throw**:
A throw that counts in the score, but the lie after it is not known.
_Avoid_: Missing throw, manual throw

**Penalty stroke**:
One stroke that the rules add to a throw, for example for a disc that is out of bounds. It counts in the hole score, but it is not a throw.
_Avoid_: Penalty throw

**Re-throw**:
A throw again from the previous lie, because the player abandons the last throw. The abandoned throw counts and gets one penalty stroke.
_Avoid_: Mulligan, do-over

**Putt**:
A throw from a lie in circle 1 or circle 2, but not from the tee. If the player selects a putt range or "Not a putt", that choice decides.
_Avoid_: Tap-in

**Hole score**:
The number of throws on a hole plus the penalty strokes. It is always correct, even when some throws are unplaced.
_Avoid_: Strokes (when you mean the total)

**Unmapped hole**:
A hole with no saved position for the basket or for the tee that the player uses. The player can play it and score it, but a distance is absent if one of its two positions is absent.
_Avoid_: New hole, empty hole

**Landing zone**:
The type of area where a throw stops: fairway, off fairway, circle 1, circle 2, out of bounds, or basket.
_Avoid_: Result, area

**Automatic backup**:
The copy of all rounds and courses that Android makes with no work from the player. Only the newest copy exists, and the player cannot open it.
_Avoid_: Sync, cloud save

**Export file**:
A file with all rounds and courses that the player makes and keeps outside the app.
_Avoid_: Backup file, dump

**Import**:
The act of replacing all data in the app with the data from an export file. An import does not merge.
_Avoid_: Sync, merge

**Course file**:
A file with one or more courses and no rounds, that a person or a program makes outside the app. The app adds its courses to the data that it has.
_Avoid_: Import, export file

**Safety copy**:
The one copy of the replaced data that the app keeps on the phone after an import. If the player goes back to it, it exchanges places with the current data.
_Avoid_: Backup

**Action**:
One tap or double pinch that changes a hole: a mark, a penalty, +, −, Undo or an end tap. The app applies each action one time.
_Avoid_: Event, command

**Waiting action**:
An action on the watch that the phone did not confirm yet.
_Avoid_: Pending mark, unsynced change

**Hole version**:
The throws and penalty strokes of one hole, as one device knows them.
_Avoid_: Copy, state

**Conflict**:
The condition in which the watch and the phone each changed the same hole before they received the change from the other device.
_Avoid_: Sync error, merge

**Circle 1**:
The area 10 m (33 ft) or less from the basket.
_Avoid_: Putting circle, green

**Circle 2**:
The area more than 10 m and up to 20 m (66 ft) from the basket.
_Avoid_: Outer circle

**Tee throw**:
The first throw of a hole. A second throw from the tee, after a lost disc or a re-throw, is not a tee throw.
_Avoid_: Drive

**Fairway hit**:
A tee throw that stops on the fairway, in circle 1, in circle 2 or in the basket, without a penalty.
_Avoid_: Good drive

**Putt range**:
The distance group of a putt: 0–11 ft, 11–33 ft or 33–66 ft. The player can confirm it, change it, or select "Not a putt".
_Avoid_: Putt distance (when you mean the group)

**Throw distance**:
The distance from the lie where a throw starts to the place where the disc stopped. A throw with a penalty has none.
_Avoid_: Throw length

**Ended hole**:
A hole on which the last throw is in the basket. Only an ended hole has a score in the average and best score.
_Avoid_: Complete hole, finished hole

**Plain drawing**:
The picture of a hole that the app draws from the saved positions, without a map. It is the only place where the player can move a lie.
_Avoid_: Offline map, sketch

**Correction**:
A change that the player makes on the phone to a saved throw, or to the order of the throws, during or after a round.
_Avoid_: Edit, fix

**First hole**:
The hole on which the player starts the round. The other holes continue in the order of the course, and hole 1 comes after the last hole.
_Avoid_: Starting hole, shotgun start
