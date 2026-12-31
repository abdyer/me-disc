"""Makes courses/<id>.json from a facts file. SKILL.md gives the form of the facts.

Use: python3 -I build.py <facts.json> [osm.json]
Run it from the project directory. It does not replace a course file.
"""
import json
import math
import re
import sys
import unicodedata
from pathlib import Path

MAX_BYTES = 45_000  # adb does not accept a much larger command.
MAX_SPREAD_M = 3_000


def need(condition, message):
    if not condition:
        sys.exit(f"No file written. {message}")


def slug(name):
    plain = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode().lower().replace("'", "")
    result = re.sub(r"[^a-z0-9]+", "-", plain).strip("-")
    need(result, f'"{name}" gives an empty ID.')
    return result


def keys(thing, allowed, where):
    need(isinstance(thing, dict), f"{where} is not an object.")
    need(set(thing) <= set(allowed), f"{where} has unknown keys: {sorted(set(thing) - set(allowed))}")


def meters(a, b):
    x = math.radians(b[1] - a[1]) * math.cos(math.radians((a[0] + b[0]) / 2))
    return 6_371_000 * math.hypot(x, math.radians(b[0] - a[0]))


def main():
    if len(sys.argv) not in (2, 3):
        sys.exit(__doc__)
    need(Path("courses").is_dir(), "There is no courses directory here. Run the script from the project directory.")
    facts = json.loads(Path(sys.argv[1]).read_text())
    osm = json.loads(Path(sys.argv[2]).read_text()) if len(sys.argv) == 3 else {}
    keys(facts, ("name", "totals", "holes"), "The facts file")
    course_id = slug(facts["name"])
    used, holes, rows, sums = {}, [], [], {}

    def site(item, owner_id):
        ref = item.get("at")
        if ref is None:
            return {}
        need(ref in osm, f"{owner_id}: {ref} is not in the OpenStreetMap file.")
        need(ref not in used, f"{owner_id} and {used.get(ref)} both use {ref}.")
        used[ref] = owner_id
        lat, lng = osm[ref]
        position = {"id": f"{owner_id}-position", "lat": lat, "lng": lng, "source": "imported", "device": "phone", "timeMs": 0}
        return {"site": {"positions": [position], "currentId": position["id"]}}

    need(facts["holes"], "The course has no holes.")
    for number, hole in enumerate(facts["holes"], 1):
        keys(hole, ("name", "tees", "baskets"), f"Hole {number}")
        name = str(hole.get("name", number))
        hole_id = f"{course_id}-{slug(name)}"
        baskets_in = hole.get("baskets") or {"Main": {}}
        need(hole.get("tees"), f"Hole {name} has no tee.")
        baskets, basket_ids = [], {}
        for basket_name, basket in baskets_in.items():
            keys(basket, ("at",), f"Hole {name}, basket {basket_name}")
            basket_ids[basket_name] = f"{hole_id}-basket" + ("" if list(baskets_in) == ["Main"] else f"-{slug(basket_name)}")
            baskets.append({"id": basket_ids[basket_name], "name": basket_name, **site(basket, basket_ids[basket_name])})
        tees = []
        for tee_name, tee in hole["tees"].items():
            keys(tee, ("par", "at"), f"Hole {name}, tee {tee_name}")
            par = tee.get("par")
            pars = par if isinstance(par, dict) else dict.fromkeys(baskets_in, par)
            need(set(pars) == set(baskets_in), f"Hole {name}, tee {tee_name}: give one par for each basket.")
            need(all(type(p) is int and 2 <= p <= 6 for p in pars.values()), f"Hole {name}, tee {tee_name}: a par is absent or not from 2 to 6.")
            tee_id = f"{hole_id}-tee-{slug(tee_name)}"
            tees.append({"id": tee_id, "name": tee_name, "pars": {basket_ids[b]: pars[b] for b in baskets_in}, **site(tee, tee_id)})
            sums[tee_name] = sums.get(tee_name, 0) + pars[next(iter(baskets_in))]
            for basket_name, basket in baskets_in.items():
                ends = [osm.get(tee.get("at")), osm.get(basket.get("at"))]
                length = f"{meters(*ends) / 0.3048:.0f} ft" if all(ends) else "-"
                marks = " + ".join(w for w, p in zip(("tee", "basket"), ends) if p) or "none"
                rows.append((name, tee_name, basket_name, pars[basket_name], length, marks))
        holes.append({"id": hole_id, "name": name, "tees": tees, "baskets": baskets})

    for tee_name, total in facts.get("totals", {}).items():
        need(sums.get(tee_name) == total, f"The pars from tee {tee_name} add to {sums.get(tee_name)}, but the source gives {total}.")
    places = [osm[ref] for ref in used]
    spread = max((meters(a, b) for a in places for b in places), default=0)
    need(spread <= MAX_SPREAD_M, f"Two positions are {spread:.0f} m apart.")
    ids = [course_id] + [i["id"] for h in holes for i in (h, *h["tees"], *h["baskets"])]
    need(len(ids) == len(set(ids)), "Two names give the same ID.")

    text = json.dumps(
        {"format": "me-disc-courses", "formatVersion": 1, "courses": [{"id": course_id, "name": facts["name"], "holes": holes}]},
        indent=2, ensure_ascii=False,
    )
    need(len(text.encode()) < MAX_BYTES, f"The file has {len(text.encode())} bytes. adb accepts less than {MAX_BYTES}.")
    path = Path("courses", f"{course_id}.json")
    need(not path.exists(), f"{path} is there already. The app possibly has this course.")
    path.write_text(text)

    print("hole  tee  basket  par  length (straight line)  positions")
    for row in rows:
        print("  ".join(map(str, row)))
    print("Total par to the first basket:", ", ".join(f"{t} {s}" for t, s in sums.items()))
    if "totals" not in facts:
        print("No total from a source was compared.")
    print(f"Wrote {path}: {len(holes)} holes, {len(used)} positions.")


main()
