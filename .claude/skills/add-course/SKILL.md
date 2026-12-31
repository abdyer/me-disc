---
name: add-course
description: Add a real disc golf course to the me-disc phone app, from public course data to the course file on the phone. Use when the user names a course, or gives a map link, and wants it in the app.
---

# Add a course

Every par and position in the course file is **sourced**: a page, a document or an OpenStreetMap feature gives it. Without a source, a position stays absent, and the player marks it during a round. Without a source for a par, ask the user.

The app only adds. After the send, only the course editor of the app can correct the course, so do the checks before it.

Run the scripts from the project directory. Put downloads and the facts file in the scratchpad.

## 1. Find the pars and the layout

Look in `courses/` first. If the course is there, tell the user, and go to step 4 if it only needs the send.

Search the web for the course. Read these sources with the `web-fetch` agent, and ask it for each hole separately, with the missing values named:

- **The owner of the course** (city, park, school): a hole list, a sign or a scorecard. If the agent cannot read a PDF, open the saved copy with Read. It shows the page as an image.
- **UDisc**, `udisc.com/courses/<name>-<id>`: par and length of each hole, for the main layout. The `/details` page needs a login.
- **PDGA**: the number of holes and the total length only.

DGCourseReview refuses automatic reads. Its search results can still show the layouts and the total par.

Use the layout of the owner, or the main layout of UDisc if the owner gives none. Ask the user only if the sources give different pars for that layout, or if the number of holes is different.

Done when each hole has the names of its tees and baskets and a sourced par for each pair, and the total agrees with a total that a source prints. If no source prints a total, say so in the report.

## 2. Find the positions

```bash
python3 -I .claude/skills/add-course/scripts/osm.py "<map link or lat,lng>" <scratchpad>/osm.json
```

It saves the disc golf features of OpenStreetMap near the point, and prints one line for each, with its reference (`way/123`, or `way/123:start` and `way/123:end` for a line from tee to basket). The link must contain the coordinates. Open a short link in the browser first to get the long one.

Match the features to the holes with their tags. If the tags also give a par or a length, compare it with step 1: a difference can mean an old layout.

Done when each tee and each basket has a reference, or is known to have none. No features at all is a normal result.

## 3. Build the course file

Write the facts file:

```json
{
  "name": "North Park",
  "totals": { "Long": 7, "Short": 6 },
  "holes": [
    { "tees": { "Long": { "par": 4 }, "Short": { "par": 3 } }, "baskets": { "Main": { "at": "way/123" } } },
    { "tees": { "Long": { "par": { "A": 3, "B": 4 }, "at": "way/456:start" }, "Short": { "par": 3 } }, "baskets": { "A": {}, "B": {} } }
  ]
}
```

- `totals` has the total par of each tee, to the first basket of each hole. Copy it from the source, because it finds errors in the pars.
- `par` is one number for all baskets, or one number for each basket.
- `at` is a reference from step 2. Omit it if there is no position.
- Without `baskets`, a hole has one basket with the name Main. Use Main also for the only tee.
- Without `name`, a hole gets its number in the list.

```bash
python3 -I .claude/skills/add-course/scripts/build.py <scratchpad>/facts.json <scratchpad>/osm.json
```

It makes the IDs, writes `courses/<id>.json`, and prints a table. Omit `osm.json` if no `at` is in the facts.

Done when the script succeeds and you compared each row of the table with the source: the pars, and each length that the table can calculate.

## 4. Send the file to the phone

```bash
.claude/skills/add-course/scripts/send.sh courses/<id>.json
```

If the script cannot find the phone, give the user its message, and wait for the user to connect the phone.

Done when the app answers `Added: <name>`. The app examines the file, and adds all of it or nothing.

## 5. Report

Tell the user:

- the answer of the app
- the number of holes, the tees and the total par, with a link to each source
- the layouts that you did not add
- the positions that the file has, their source and its age, and the positions that the player must mark

Git ignores `courses/`, so there is nothing to commit.
