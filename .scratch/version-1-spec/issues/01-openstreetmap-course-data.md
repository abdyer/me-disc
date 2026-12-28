# Does OpenStreetMap have the tees and baskets of your courses?

Part of: [Map: me-disc version 1 spec](../map.md)
Label: wayfinder:research
Type: research
Status: resolved
Blocked by: none

## Question

Does OpenStreetMap have correct tee and basket positions, for each hole, for the courses that the user plays?

- First, ask the user which courses they play most. They have not named them yet.
- Find the tags that OpenStreetMap uses for disc golf, and what its license requires from a personal app.
- For each course, report how many holes have a tee, a basket, a hole number and a par.
- Recommend if an import belongs in version 1. The default is on-course marks only.

## Answer

No. OpenStreetMap has almost no data for the course that the user plays. Do not put an import in version 1. Use on-course marks only.

- **Course:** the user named one course, West Fork Disc Golf Course in Highlands Ranch, Colorado. It has 18 holes.
- **Tags:** the usual tags are `leisure=disc_golf_course`, `disc_golf=tee`, `disc_golf=basket` and `disc_golf=hole`. The hole line has the number in `ref` and the par in `par`. West Fork uses the golf tags `golf=hole` and `golf=pin` instead.
- **License (ODbL):** private use by one person has no duty to give credit or to share data. A public app must give credit. It must probably also share the tee and basket positions, and this includes the user's own marks if they are mixed with OpenStreetMap positions. This is an interpretation, not legal advice.
- **Data for West Fork on 2026-12-28 (UTC):**

| Item | Holes that have it, of 18 |
| --- | --- |
| Tee | 0 (the hole 1 line has a start point without a tee tag) |
| Basket | 1 (hole 1) |
| Hole number | 1 (hole 1) |
| Par | 1 (hole 1, par 3) |

- **Correct positions:** not confirmed. The mapped length of hole 1 is plausible, but only a visit to the course can prove the positions.
- **For a later import:** store the source of each position. Then OpenStreetMap positions stay separate from the user's own marks.

Details and sources: [OpenStreetMap course data](../research/01-openstreetmap-course-data.md)
