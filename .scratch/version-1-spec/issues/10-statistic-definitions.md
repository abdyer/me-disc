# What is the exact definition of each statistic?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: open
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
