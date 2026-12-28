# What is the exact definition of each statistic?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: resolved
Blocked by: 04, 05

## Question

Which statistics does version 1 show, and what is the exact calculation of each one?

- Start with the average and best score for each hole, fairway hits, circle 1 and circle 2 putts, and throw distances.
- Decide how an unplaced throw, a penalty, an unmapped hole and an unfinished round change each statistic.
- Decide the distance for circle 1 and circle 2, and the units that the app shows.
- Confirm that the throw data from ticket 04 is sufficient for each statistic.
- From [ticket 03](03-google-map-limits.md): does a position that the player corrected by hand have a label, and do the statistics include it?
- From [ticket 04](04-rules-of-a-throw.md): the fairway fact exists only for the tee throw and can be "not known". A putt range can be "not confirmed". Decide if a throw with a penalty has a throw distance, because the lie after an out of bounds throw is not where the disc stopped.
- From [ticket 05](05-what-is-a-course.md): the average and best score use the same tee, with all basket positions. "Correct the position" changes the distances in old rounds, so it can also change their statistics.

## Answer

The user confirmed these definitions, rules and examples on 2026-12-27.

**Version 1 shows five statistics: the average and best score of each hole, the fairway hit percentage, the putts made percentage for three ranges, and the average and longest tee throw.** The app calculates all of them from the saved throws. The player enters no statistic.

### Definitions

| Statistic | Calculation | Rounds |
|---|---|---|
| Average score of a hole | The sum of the hole scores, divided by the number of ended holes. | All finished rounds from the same tee, with all basket positions |
| Best score of a hole | The lowest hole score of the ended holes. | The same as the average |
| Fairway hit percentage | Fairway hits, divided by the tee throws with a known result. | All finished rounds on all courses, and each round separately |
| Putts made percentage, one for each range | Putts with the landing zone "basket", divided by all putts from that range. | The same as fairway hits |
| Average and longest tee throw | The mean and the maximum of the throw distances of all tee throws that have one. | The same as fairway hits |

- **Tee throw:** the first throw of a hole. A second throw from the tee, after a lost disc or a re-throw, is not a tee throw.
- **Fairway hit:** the tee throw stops on the fairway, in circle 1, in circle 2 or in the basket. The rule is the same for each par. If the lie is in a circle, the throw is a hit, also if the player answered "off fairway".
- **Fairway miss:** the tee throw stops off the fairway, or has a penalty with any reason.
- **Throw distance:** the distance from the lie where the throw starts to the lie where the disc stopped. For a throw into the basket, it ends at the basket. Thus an ace counts with the distance from the tee to the basket.

### Circles, putt ranges and units

- Circle 1 is 10 m or less from the basket. Circle 2 is more than 10 m and up to 20 m. These are the PDGA distances.
- The app saves meters and shows whole feet. It shows the circles as 33 ft and 66 ft. There is no setting for units.
- The player selects from **0–11 ft**, **11–33 ft**, **33–66 ft** and **"Not a putt"**. The first two ranges are circle 1, and the third is circle 2. "Not a putt" removes the throw from the putt statistics.
- A distance exactly at a limit goes into the nearer range. The app compares with exactly 10 m and 20 m, and not with the rounded feet.
- The app shows no total for circle 1.
- If GPS measures more than 20 m, the app asks no putt question. The player can open the throw on the phone and set a range.
- A throw from the tee is never a putt.

### Which data counts

| Condition | Average and best score | Fairway hits | Putts | Tee throw distance |
|---|---|---|---|---|
| Unplaced throw | Counts, because the score is correct | Not counted, unless the player sets the landing zone on the phone | A miss, if its start or its range is known. A putt from a lie that is not known counts only if the player enters the range. | None |
| Throw with a penalty | Counts, with the penalty stroke | A miss | A miss | None, for all five reasons |
| Hole with no basket position | Counts | The answer of the player counts | Counts only if the player enters the range | Counts if the tee has a position. A throw into the basket has no distance. |
| Hole with no tee position | Counts | Counts | Counts | None |
| Hole that is not ended | Not counted | Counts | Counts | Counts |
| Fairway fact "not known" | No effect | Not counted | No effect | No effect |
| Putt range "not confirmed" | No effect | No effect | The suggested range counts | No effect |
| Putt range that the player confirmed | No effect | No effect | Counts in place of the GPS distance | No effect |
| Lie that the player moved by hand | No effect | Counts | Counts | Counts, also as the longest |

- **Penalty:** the lie after an out of bounds throw is not where the disc stopped. Thus the throw has no distance. The map still shows the line to the next lie.
- **Moved lie:** the label "moved by hand" shows only in the details of the throw, and not in the statistics.
- **Unfinished round:** a round goes into the statistics for all rounds when the player finishes it, also if some holes are not ended. A round that the player still plays does not count there.
- **Corrections:** after each correction, the app calculates the statistics again, including old rounds. This includes "Correct the position" for a tee or a basket, and a first mark that gives old throws their distances. A confirmed range does not change. A range that is "not confirmed" gets the new suggestion.

### Display

- Distances are in whole feet, percentages are whole numbers, and an average score has one decimal.
- Each percentage shows its count, for example "40% (4 of 10)".
- A statistic with no data shows "–".
- The round summary shows the fairway, putt and tee throw statistics of that round. The statistics screen shows them for all finished rounds. There are no filters.

### Is the throw data from ticket 04 sufficient?

Yes, with one addition: the putt range of a throw needs the value "Not a putt". Ticket 04 also gave no limits for the ranges, and this ticket sets them.

### Example round

| Hole | What happens | Score | Fairway | Tee throw | Putts |
|---|---|---|---|---|---|
| 1, normal | The tee throw stops 30 ft from the basket. The player misses the putt, then makes one from 5 ft. | 3 | Hit (circle 1) | 270 ft | 11–33: 0 of 1. 0–11: 1 of 1. |
| 2, penalty | The tee throw is out of bounds, "Here". The next throw stops at 25 ft, and the player makes the putt. | 4 | Miss | None | 11–33: 1 of 1. |
| 3, unplaced throw | The tee throw stops on the fairway. The player forgets the second mark and taps +. The third throw stops at 8 ft, and the player makes the putt. | 4 | Hit | 310 ft | 0–11: 1 of 1. |
| 4, no basket position | The tee throw stops off the fairway, then one mark and the basket. The player enters no putt range. | 3 | Miss | 240 ft | None |
| 5, not ended | The player ignores the fairway question. The second throw stops at 50 ft. The player misses the putt and goes home. | None | Not counted | 300 ft | 33–66: 0 of 1. |

Results of the round:

- **Fairway hits:** 50% (2 of 4).
- **Putts made:** 100% (2 of 2) from 0–11 ft, 50% (1 of 2) from 11–33 ft, and 0% (0 of 1) from 33–66 ft.
- **Tee throws:** (270 + 310 + 240 + 300) ÷ 4 = 280 ft average, and 310 ft longest.
- **Hole 1:** with a score of 4 in an earlier round from the same tee, the average is 3.5 and the best is 3. This is also true if the basket moved between the rounds.

### Sources

Read as search results, and not as full pages:

- [PDGA scorekeeping help](https://www.pdga.com/node/304441): circle 1 is within 10 m, circle 2 is 10 m to 20 m, and a circle has priority over the fairway fact.
- [UDisc Stats Definitions](https://udisc.com/blog/post/stats-definitions): the 11 ft limit for short putts, and a different fairway rule for par 3 that version 1 does not use.
