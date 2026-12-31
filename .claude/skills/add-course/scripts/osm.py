"""Saves the disc golf features of OpenStreetMap near a point, and prints one line for each.

Use: python3 -I osm.py "<Google Maps link or lat,lng>" <output.json> [radius in m, default 900]
"""
import json
import re
import sys
import urllib.parse
import urllib.request

NUMBER = r"(-?\d+(?:\.\d+)?)"


def point(text):
    # !3d..!4d.. is the place. @lat,lng is only the center of the map view.
    for pattern in (f"!3d{NUMBER}!4d{NUMBER}", f"@{NUMBER},{NUMBER}", rf"^\s*{NUMBER}\s*,\s*{NUMBER}\s*$"):
        found = re.search(pattern, text)
        if found:
            return found.groups()
    sys.exit("The link has no coordinates. Open it in a browser and use the long link, or give lat,lng.")


def main():
    if len(sys.argv) not in (3, 4):
        sys.exit(__doc__)
    lat, lng = point(sys.argv[1])
    near = f"(around:{int(sys.argv[3]) if len(sys.argv) == 4 else 900},{lat},{lng})"
    query = (
        f'[out:json][timeout:40];(nwr{near}[sport~"disc_golf"];nwr{near}[~"^disc_golf"~"."];'
        f'nwr{near}[leisure=disc_golf_course];);out meta geom;'
    )
    request = urllib.request.Request(
        "https://overpass-api.de/api/interpreter",
        urllib.parse.urlencode({"data": query}).encode(),
        {"User-Agent": "course-lookup/1.0"},  # The server refuses the default name.
    )
    with urllib.request.urlopen(request, timeout=50) as answer:
        data = json.load(answer)
    if "remark" in data:
        sys.exit(f"OpenStreetMap did not complete the search: {data['remark']}")

    features = {}
    for e in data["elements"]:
        ref = f"{e['type']}/{e['id']}"
        line = e.get("geometry") or []
        places = {}
        if e["type"] == "node":
            places[ref] = [e["lat"], e["lon"]]
        elif len(line) > 1 and line[0] != line[-1]:
            places[f"{ref}:start"] = [line[0]["lat"], line[0]["lon"]]
            places[f"{ref}:end"] = [line[-1]["lat"], line[-1]["lon"]]
        elif "bounds" in e:
            b = e["bounds"]
            places[ref] = [round((b["minlat"] + b["maxlat"]) / 2, 7), round((b["minlon"] + b["maxlon"]) / 2, 7)]
        features.update(places)
        print(e.get("timestamp", "")[:10], places, json.dumps(e.get("tags", {}), ensure_ascii=False))
    with open(sys.argv[2], "w") as out:
        json.dump(features, out, indent=1)
    print(f"{len(data['elements'])} features near {lat},{lng}")


main()
