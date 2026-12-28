# me-disc

me-disc is a personal app that records disc golf rounds on a phone and a watch. It keeps the score and the position of each throw.

## Language

**Throw**:
One release of a disc by a player on a hole. A throw starts at a lie and has a result.
_Avoid_: Shot, drive (a drive is only one type of throw)

**Lie**:
The position from which the player makes the next throw. The tee is the first lie of a hole.
_Avoid_: Spot, landing point

**Mark**:
The act of saving the place where the disc stopped as the next lie. A mark completes a throw, and its position is that of the device that the player taps.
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
A throw from a lie in circle 1 or circle 2.
_Avoid_: Tap-in

**Hole score**:
The number of throws on a hole plus the penalty strokes. It is always correct, even when some throws are unplaced.
_Avoid_: Strokes (when you mean the total)

**Unmapped hole**:
A hole that has no saved tee position or no saved basket position. A player can play it and score it, but it has no distances to the basket.
_Avoid_: New hole, empty hole

**Landing zone**:
The type of area where a throw stops: fairway, off fairway, circle 1, circle 2, out of bounds, or basket.
_Avoid_: Result, area
