# OpenStreetMap course data

All pages were read on 2026-12-27. The usage counts come from taginfo. The taginfo data ends at 2026-12-27 00:59 UTC. The counts are for the full world.

## Tags

### Summary

- OpenStreetMap (OSM) has tags for the course, tee, basket, hole line, hole number and par.
- The research found no approved proposal for a disc golf tag. The main tags have the status "de facto".
- The end nodes of the hole line are the best link between a hole, its tee and its basket.
- 87% of the hole objects have a number. Only 49% have `par`.
- Hole length has no single key and no single unit.
- There is no established tag for multiple layouts.

### Main tags

"Status" is the status that the wiki page gives.

| Item | Tag | Element | Status | Count |
| --- | --- | --- | --- | --- |
| Course | [`leisure=disc_golf_course`](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course) | node, area or relation | de facto | [2,880](https://taginfo.openstreetmap.org/api/4/tag/stats?key=leisure&value=disc_golf_course): 1,791 nodes, 904 ways, 185 relations |
| Tee | [`disc_golf=tee`](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=tee) | node | de facto | [11,742](https://taginfo.openstreetmap.org/api/4/tag/stats?key=disc_golf&value=tee): 11,453 nodes, 289 ways |
| Basket | [`disc_golf=basket`](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=basket) | node | de facto | [11,718](https://taginfo.openstreetmap.org/api/4/tag/stats?key=disc_golf&value=basket): 11,695 nodes, 23 ways |
| Hole line | [`disc_golf=hole`](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole) | way | de facto | [11,659](https://taginfo.openstreetmap.org/api/4/tag/stats?key=disc_golf&value=hole): 11,381 ways, 278 nodes |
| Fairway area | [`disc_golf=fairway`](https://wiki.openstreetmap.org/wiki/Key:disc_golf) | area | listed, no page of its own | [204](https://taginfo.openstreetmap.org/api/4/tag/stats?key=disc_golf&value=fairway) |
| Group of holes | [`type=disc_golf_course`](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course) | relation | described on the course page, no page of its own | [230 relations](https://taginfo.openstreetmap.org/api/4/tag/stats?key=type&value=disc_golf_course) |
| Sport | [`sport=disc_golf`](https://wiki.openstreetmap.org/wiki/Tag:sport=disc_golf) | node or area | in use | [3,873](https://taginfo.openstreetmap.org/api/4/tag/stats?key=sport&value=disc_golf) |

The key `disc_golf` itself has the status "in use" ([source](https://wiki.openstreetmap.org/wiki/Key:disc_golf)). It also has the values `out_of_bounds` (142), `mando` (120), `drop_zone` (51) and `island` (11) ([taginfo](https://taginfo.openstreetmap.org/api/4/key/values?key=disc_golf)).

Use `leisure=disc_golf_course` to find a course. The wiki tells data consumers not to use `sport=disc_golf` alone, because clubs, shops and wrongly tagged parts also have it ([source](https://wiki.openstreetmap.org/wiki/Tag:sport=disc_golf)).

### Hole number, par and length

- **Hole number:** `ref` on the hole way ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole)). 10,159 hole objects (87%) have it ([taginfo](https://taginfo.openstreetmap.org/api/4/tag/combinations?key=disc_golf&value=hole)). The value is text, not always a number. An example is `15b`.
- **Par:** `par` on the hole way. The wiki calls it the established key ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole)). 5,727 hole objects (49%) have it ([taginfo](https://taginfo.openstreetmap.org/api/4/tag/combinations?key=disc_golf&value=hole)).
- **Old key for par:** `disc_golf:par`. The wiki says to read it but not to add it to holes ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole)). It occurs on 525 objects that have a `disc_golf` tag ([taginfo](https://taginfo.openstreetmap.org/api/4/key/combinations?key=disc_golf)). On a course, the same key gives the total par ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)).
- **Length:** the wiki says that use is split between `dist` and `disc_golf:length` ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole)). On objects with a `disc_golf` tag, the counts are `disc_golf:length` 583, `dist` 552, `length` 497 and `distance` 414 ([taginfo](https://taginfo.openstreetmap.org/api/4/key/combinations?key=disc_golf)).
- **Number of holes:** `disc_golf:course` on the course. The status is "proposed" ([source](https://wiki.openstreetmap.org/wiki/Key:disc_golf:course)). It has 151 uses ([taginfo](https://taginfo.openstreetmap.org/api/4/keys/all?query=disc_golf)).

Interpretation: do not import the length tags. The app can calculate the length from the positions.

### Links between a hole and its course

- **Tee and basket to hole:** the hole way starts at the tee node and ends at the basket node ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). The tee and basket nodes are thus part of the way.
- **Hole to course, relation:** the wiki says that a relation *can* group the hole ways. Its tag is `type=disc_golf_course`. Each hole way has the role `hole`. The relation is optional ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)).
- **Hole to course, area:** the course can be an area, but only if its limits are clear on the ground ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)).
- **Hole to course, no link:** the basic method is one course node at the entrance or the first tee ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). This node has no link to the holes.

There are 2,880 course objects, but only 230 grouping relations. Interpretation: most courses have no relation. A query must thus search by location, not only through a relation.

### Multiple tees, baskets and layouts

- **Tee color:** the documented key is `tee`, for example `tee=blue`. If one tee has two colors, the value has a semicolon, for example `tee=white;blue` ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=tee)). `tee` occurs on 369 objects with a `disc_golf` tag. `colour` occurs on 181 and `tee:colour` on 67 ([taginfo](https://taginfo.openstreetmap.org/api/4/key/combinations?key=disc_golf)).
- **Multiple tees or baskets for one hole:** the pages for [hole](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole), [tee](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=tee) and [basket](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=basket) give no rule for the geometry. Interpretation: expect more than one hole way with the same or a similar `ref`.
- **Multiple layouts:** the wiki says that there is no established method ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). A draft proposal suggests one relation for each layout ([source](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course_2025)). Its author also suggests one relation for each set of basket positions ([RFC thread](https://community.openstreetmap.org/t/rfc-feature-proposal-disc-golf-course-2025/127516)).

### Proposals

- [Disc golf, 2009](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf), for `sport=disc_golf`: inactive.
- [Disc golf course, 2011](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course), for `leisure=disc_golf_course`: abandoned, but the tag is in wide use.
- [Disc golf course 2025](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course_2025): draft. It has no vote date.

### Disagreements

1. **`ref` on tees and baskets.** The wiki says to put `ref` only on the hole ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). In practice, 1,427 tees and 1,580 baskets have it ([tees](https://taginfo.openstreetmap.org/api/4/tag/combinations?key=disc_golf&value=tee), [baskets](https://taginfo.openstreetmap.org/api/4/tag/combinations?key=disc_golf&value=basket)).
2. **Relation members.** The wiki says that only hole ways are members, with the role `hole` ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). In practice, 2,812 of 4,745 members have an empty role. Only 1,321 have `hole`. Also, 220 have `tee` and 213 have `basket` ([taginfo](https://taginfo.openstreetmap.org/api/4/relation/roles?rtype=disc_golf_course)).
3. **Course tags on the relation.** The course page permits a relation as the course object. The same page then says that the course tags stay on the node or area ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)).
4. **Course as an area.** The wiki permits an area. The 2025 draft wants only a node ([source](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course_2025)).
5. **Position of the course node.** The wiki says the entrance or the first tee, and it says not to tag the information board ([source](https://wiki.openstreetmap.org/wiki/Tag:leisure=disc_golf_course)). The draft says the information sign ([source](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course_2025)).
6. **Unit of length.** The hole page says meters with no unit ([source](https://wiki.openstreetmap.org/wiki/Tag:disc_golf=hole)). The page for [`dist`](https://wiki.openstreetmap.org/wiki/Key:dist) permits a different unit in the value. The draft uses feet. Real values include `96m`, `160 ft`, `333'` and `176 yards` ([taginfo](https://taginfo.openstreetmap.org/api/4/key/values?key=disc_golf:length)).
7. **`disc_golf:course` values.** The wiki shows `9_hole` and `18_hole`, and it calls `9` and `18` mistakes ([source](https://wiki.openstreetmap.org/wiki/Key:disc_golf:course)). In practice, `9_hole` has 40 uses, `18_hole` 32, `9` 19 and `18` 19 ([taginfo](https://taginfo.openstreetmap.org/api/4/key/values?key=disc_golf:course)).
8. **Fairway.** The course page lists the fairway area as optional. The draft wants to remove it ([source](https://wiki.openstreetmap.org/wiki/Proposal:Disc_golf_course_2025)).

### Tags in practice without documentation

These tags occur in taginfo. The disc golf pages above do not describe them for this use.

- On objects with a `disc_golf` tag: `length` (497), `distance` (414), `hole` (84), `pin` (70), `layout` (60), `feet` (54), `dist:red` (30), `dist:blue` (20) and `range_feet` (18) ([taginfo](https://taginfo.openstreetmap.org/api/4/key/combinations?key=disc_golf)).
- Keys with a prefix: `disc_golf:course:tee_names` (45), `disc_golf:number` (15), `disc_golf:island_hole` (12), `disc_golf:colour` (7) and `disc_golf:layout` (3) ([taginfo](https://taginfo.openstreetmap.org/api/4/keys/all?query=disc_golf)).
- Life cycle prefixes: `was:disc_golf` (116) and `removed:disc_golf` (18) ([taginfo](https://taginfo.openstreetmap.org/api/4/keys/all?query=disc_golf)). Interpretation: these are features that are gone. Do not import them.
- `disc_golf=pin` (8) for a basket ([taginfo](https://taginfo.openstreetmap.org/api/4/key/values?key=disc_golf)). The course page names it as a mistake.

### Query for one course

This query ran correctly on 2026-12-27 on the example course from the wiki. Replace the box (south, west, north, east) with the box of the course.

```
[out:json][timeout:60][bbox:57.695,12.020,57.715,12.050];
(
  nwr[leisure=disc_golf_course];
  nwr[disc_golf];
  rel[type=disc_golf_course];
);
out body geom;
```

The example is the wiki example [relation 913917](https://www.openstreetmap.org/relation/913917). The result came from the [Overpass API](https://overpass-api.de/api/interpreter). It shows problems that an import must handle:

- The box contains two courses. Each course is a relation. There is no course node.
- Both relations have the course tags `leisure=disc_golf_course` and `name`.
- There are 34 hole ways, 34 tees and 39 baskets. Only 16 of the hole ways have `par`.
- One hole way ([1320019843](https://www.openstreetmap.org/way/1320019843)) starts at the basket and ends at the tee. An import must read the tags of the end nodes. It must not trust the direction of the way.
- The numbers include `15b`, `14b` and the letters `A` to `E`. The number `3` occurs two times in one box.

## License

This section is not legal advice. The OpenStreetMap Foundation (OSMF) also says that its FAQ and guidelines are not legal advice ([source](https://osmfoundation.org/wiki/Licence/Licence_and_Legal_FAQ)). The license text has priority over the guidelines ([source](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)).

### Summary

| Case | Credit to OSM | Share the database |
| --- | --- | --- |
| (a) Private use by one person | Not required by the license text | No |
| (b) Public app | Yes | Yes, if the app uses a derivative database |
| (c) OSM positions mixed with own marks | As (a) or (b) | Private: no. Public: probably yes, also for the own marks |
| (d) OSM points on a Google map | As (a) or (b) | As (a) or (b). Google terms also apply |

The table is an interpretation. The sections below give the text.

### Terms

The license is the Open Database License (ODbL) 1.0 ([source](https://www.openstreetmap.org/copyright)). The [ODbL text](https://opendatacommons.org/licenses/odbl/1-0/) defines these terms in section 1.0:

- **Publicly:** to persons other than you, or other than persons under your control.
- **Derivative Database:** a database based on the original. A new database with a substantial part of the contents is included.
- **Collective Database:** the unmodified database in a collection of independent databases.
- **Produced Work:** a work, such as an image or text, that results from the use of a substantial part of the contents.

### (a) Private use by one person

What the text says:

- The notice duties in section 4.2 apply if you publicly convey the database. The notice duty in section 4.3 applies if you publicly use a Produced Work ([ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).
- The share-alike duty in section 4.4 applies to a Derivative Database that you publicly use ([ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).
- The FAQ says that private use for yourself is not public use. It says that you then do not have to share anything ([source](https://osmfoundation.org/wiki/Licence/Licence_and_Legal_FAQ)).
- The Attribution Guidelines say that credit is necessary only for public use. They do not apply to internal use ([source](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)).
- The OSM copyright page is less exact. It asks for credit wherever you use the data, and it gives no exception for private use ([source](https://www.openstreetmap.org/copyright)).

Interpretation: the private app has no duty to give credit or to share data. A credit line in the app is still a good idea. It costs little, and case (b) needs it.

### (b) The same app, shared publicly

What the text says:

- **Credit:** name "OpenStreetMap" and make clear that the data has the ODbL license. A link to openstreetmap.org/copyright does this ([source](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)).
- **Place of the credit:** a corner of the map is typical. A position adjacent to the map or a start screen is also permitted. The credit can collapse after five seconds, but the user must still be able to find the license information ([source](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)).
- **Database in the app:** if you give the OSM data to others as a database, include the ODbL text or a link to it (section 4.2, [ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).
- **Share-alike:** a public Derivative Database must have the ODbL or a compatible license (section 4.4a, [ODbL](https://opendatacommons.org/licenses/odbl/1-0/)). This is also true if you publish only a Produced Work from that database (section 4.4c).
- **Copy of the database:** offer the recipients the Derivative Database, or a file with the changes, in a machine-readable form (section 4.6, [ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).
- **No restrictions:** do not add terms or technical measures that limit the ODbL rights, unless you also supply an unrestricted copy (section 4.7, [ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).

Small extracts have a possible exception:

- The license does not limit the use of insubstantial parts. Repeated extraction of small parts can become substantial (section 6.2, [ODbL](https://opendatacommons.org/licenses/odbl/1-0/)).
- The OSMF guideline says that less than 100 features is not substantial. The extraction must occur only one time for the project. A way is one feature, and a node in a way is not a feature. The guideline adds small extractions together ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Substantial_-_Guideline)).

Interpretation: one course with 18 holes is approximately 20 features. Tees and baskets that are part of a hole way do not count. A few courses can thus stay below 100 features. Repeated imports and more courses remove this protection. Do not plan a public app on this exception.

### (c) A local database with OSM positions and own marks

What the text says:

- OSM and other data are independent, and thus form a Collective Database, if each data type is all OSM or all non-OSM in the same regional cut ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Collective_Database_Guideline_Guideline)).
- One example in that guideline completes a private restaurant list with OSM restaurants. The guideline does not protect this combination. Share-alike can apply to the private data if the use is public ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Collective_Database_Guideline_Guideline)).
- If you use OSM and other data for the same feature type, share-alike applies. Different layers do not change this. Corrections and additions to the OSM data must be shared ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Horizontal_Map_Layers_-_Guideline)).
- A regional cut must be at least a country ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Regional_Cuts_-_Guideline)).
- You can compare your data with OSM without share-alike if you do not copy. Each change must come from your own observation or from a source that is not OSM ([source](https://osmfoundation.org/wiki/Licence/Licence_and_Legal_FAQ)).

Interpretation:

- For private use, the mix causes no duty.
- If the app becomes public with this database, the tee and basket table is probably a Derivative Database. The own marks for tees and baskets then probably have the ODbL too.
- It does not help to use OSM for one course and own marks for a different course. A course is smaller than a country.
- Scores, throws and notes are a different data type. They can probably stay private.
- Store the source of each position, for example `osm` or `own`, with the OSM element ID and the import date. Then it is possible to remove the OSM data before a public release.
- A new on-course mark that fully replaces an OSM position is the user's own observation. A mark that moves the OSM point by a small distance is a correction of OSM data.

### (d) OSM points on a Google map

What the OSM and ODbL text says:

- The ODbL permits any field of use (section 3.1), and a Produced Work can have other terms ([ODbL](https://opendatacommons.org/licenses/odbl/1-0/), [FAQ](https://osmfoundation.org/wiki/Licence/Licence_and_Legal_FAQ)).
- A Produced Work can have layers from sources with incompatible licenses ([source](https://osmfoundation.org/wiki/Licence/Community_Guidelines/Produced_Work_-_Guideline)).
- Other credits or logos must not give the false impression that the OSM data comes from a different source. The credit can say which part comes from OSM ([source](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines)).
- You must not copy data from Google into OSM ([source](https://osmfoundation.org/wiki/Licence/Licence_and_Legal_FAQ)).

What the [Google Maps Platform terms](https://cloud.google.com/maps-platform/terms) say:

- Do not change, hide or remove the Google credit (section 3.2.2b).
- Do not make content from Google Maps content. Tracing from satellite images is one example (section 3.2.3c).
- Do not use the core services with or near a non-Google map. One example forbids a link between a Google map and content that is not from Google Maps (section 3.2.3e).
- Customers with a billing address in the European Economic Area have different terms. This research did not read those terms.

Interpretation:

- The ODbL does not prevent OSM points on a Google map.
- For a public app, show an OSM credit such as "Tee and basket positions: OpenStreetMap". Put it near the Google logo, but do not cover the logo.
- Google section 3.2.3e is not clear for this case. Its heading and its purpose are about non-Google maps. Points alone are not a map, so markers are probably permitted. The user must decide if this risk is acceptable.
- Do not use the Google satellite image to find or correct a tee or basket position that the app stores. Section 3.2.3c makes this a risk, also for private use.

### Overpass API limits

These rules are for the server, not for the data.

What the text says:

- **Daily limit:** use a maximum of approximately 10,000 requests and 1 GB each day ([source](https://dev.overpass-api.de/overpass-doc/en/preface/commons.html)).
- **Slots:** each IP address has a limited number of slots. A request can wait for 15 seconds. Then the server refuses it with HTTP status 429 ([source](https://dev.overpass-api.de/overpass-doc/en/preface/commons.html)).
- **Resources:** the default limits for one request are 180 seconds and 512 MiB. If the server does not have sufficient resources, it sends HTTP status 504 ([source](https://dev.overpass-api.de/overpass-doc/en/preface/commons.html)).
- **Apps:** the manual names an app for more than OSM mappers, with the public server as its backend, as a problem ([source](https://dev.overpass-api.de/overpass-doc/en/preface/commons.html)).
- **Main server:** the wiki permits single manual queries. It strongly discourages use in apps that only read OSM data ([source](https://wiki.openstreetmap.org/wiki/Overpass_API)).
- **Operator terms:** FOSSGIS operates the main server. It permits an average of 10 requests each minute for the full application, if a person starts them. A script can use one connection. The User-Agent must identify the application. The operator forbids mass downloads ([source](https://www.fossgis.de/arbeitsgruppen/osm-server/nutzungsbedingungen/)).
- **Operator credit:** the same terms require a visible credit and a link to openstreetmap.org/fixthemap ([source](https://www.fossgis.de/arbeitsgruppen/osm-server/nutzungsbedingungen/)). They give no exception for private use.

The sources disagree about the limit. The manual gives a daily total. The operator terms give a rate for each minute. The wiki discourages use in apps.

Interpretation: do not call the main Overpass server from the app. Run one manual query for each course on a computer, and import the file. This use is far below each limit.

### Pages that were not available

- `Tag:disc_golf=course`, `Key:disc_golf:par` and `Relation:disc_golf_course` do not exist on the OSM wiki (HTTP 404).
- The Google terms for the European Economic Area were not read.

## Courses

The user named one course: West Fork Disc Golf Course in Highlands Ranch, Colorado.

### West Fork

Data date: 2026-12-28 00:39 UTC. This is the `timestamp_osm_base` value of the Overpass response. A second check with the [main OSM API](https://api.openstreetmap.org/api/0.6/map.json?bbox=-104.9957,39.5487,-104.9882,39.5598) at 00:40 UTC gave the same objects.

The course has 18 holes. This number comes from search results for the [official page](https://highlandsranch.org/explore/west-fork-disc-golf-course) and [UDisc](https://udisc.com/courses/west-fork-disc-golf-course-BG0Z). The official page and the [PDGA page](https://www.pdga.com/node/275126) refused the direct request (HTTP 403).

| Item | Holes that have it, of 18 | Detail |
| --- | --- | --- |
| Hole line | 1 | Hole 1, [way 852483711](https://www.openstreetmap.org/way/852483711), `golf=hole` |
| Tee | 0 | No object has a tee tag. The hole 1 line has a start node, but the node has no tag. |
| Basket | 1 | Hole 1, [node 7952136558](https://www.openstreetmap.org/node/7952136558), `golf=pin` |
| Hole number | 1 | `ref=1` |
| Par | 1 | `par=3` |

The course is present as an area: [way 852483710](https://www.openstreetmap.org/way/852483710), `leisure=disc_golf_course`, `name=West Fork`. The queries succeeded, so holes 2 to 18 are absent from the data. They are not the result of a failed query.

**The tags are not the usual tags.** Hole 1 has `golf=hole` and `golf=pin`, not `disc_golf=hole` and `disc_golf=basket`. The query in "Query for one course" does not find them. For this course, add `nwr[golf]` in a small box. That filter can also find ball golf holes.

### Checks of the positions

What the check shows:

- The hole 1 line has three nodes. The straight distance from the first node to the basket is approximately 314 ft. The distance along the line is approximately 346 ft.
- Search results give 296 ft ([UDisc](https://udisc.com/courses/west-fork-disc-golf-course-BG0Z)), and 261 ft and 309 ft ([DGCourseReview](https://www.dgcoursereview.com/courses/west-fork-dgc.11601)) for hole 1. They do not say which tee or basket each value uses.
- The basket position is from 2020-09-28. An edit on 2026-07-13 added the `golf=pin` tag and did not move the node ([history](https://api.openstreetmap.org/api/0.6/node/7952136558/history.json)).
- The course area has a mapper note. It says that the course was not quite visible in the satellite images.

What the check could not show:

- If the tee and the basket of hole 1 are at the correct positions. The distance is plausible, but a plausible distance does not prove a position. Only a visit to the course can prove it.
- Which tee the line starts from, or if the basket has moved since 2020.

### Queries

Overpass, `https://overpass-api.de/api/interpreter`:

```
[out:json][timeout:60];
way(852483710);map_to_area->.a;
(node(area.a)(if:count_tags()>0); way(area.a); relation(area.a););
out meta center;
```

```
[out:json][timeout:60];
way(852483710)->.c;
nwr(around.c:150)[~"^(golf|disc_golf|sport|par|ref|hole|handicap|leisure|man_made|tee|basket)$"~"."];
out meta center;
```

### Recommendation

Do not put an import in version 1. Use on-course marks only. An import gives data for 1 of 18 holes, and that hole has no tagged tee. The user must walk the course to record the other 17 holes in any case.
