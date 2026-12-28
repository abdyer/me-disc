# What is a course?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:grilling
Type: grilling
Status: open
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
