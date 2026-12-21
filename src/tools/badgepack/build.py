import collections, gzip, json, os, re, struct, sys, time, urllib.request
from concurrent.futures import ThreadPoolExecutor

HEADERS = {"User-Agent": "MTGInventoryApp/0.1 (Android)", "Accept": "application/json;q=0.9,*/*;q=0.8"}
W, H = 240, 335
BADGE_X, BADGE_W, BADGE_H = 190, 38, 18
SAMPLES = 5
SAME = .75
ALIKE = .88
NOT_CARDS = {"token", "art_series", "emblem", "double_faced_token", "vanguard", "scheme", "planar", "split", "saga",
             "class", "case", "battle", "reversible_card"}
STAND_INS = {"star", "dci", "default", "planeswalker"}
NO_BADGE = {"lea", "leb", "2ed", "3ed", "sum", "4ed", "4bb", "fbb", "5ed", "ced", "cei", "ren", "rin", "itp", "rqs", "chr", "bchr"}
BLANK_SAMPLES = 60
TYPE = re.compile(r"^\W*(basic|legendary|snow|world|kindred|tribal|artifact|creature|enchantment|instant|sorcery|land|planeswalker|summon|interrupt|token)", re.I)


def get(url):
    for attempt in range(6):
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS), timeout=120).read()
        except OSError:
            time.sleep(2 + 2 * attempt)
    raise SystemExit("Gave up on " + url)


def icon(s): return s["icon_svg_uri"].split("?")[0].rsplit("/", 1)[1][:-4]


def fetch(work):
    os.makedirs(work + "/en", exist_ok=True)
    sets = json.loads(get("https://api.scryfall.com/sets"))["data"]
    json.dump(sets, open(work + "/sets.json", "w"))
    if not os.path.exists(work + "/cards.jsonl.gz"):
        bulk = json.loads(get("https://api.scryfall.com/bulk-data"))["data"]
        open(work + "/cards.jsonl.gz", "wb").write(get(next(b["jsonl_download_uri"] for b in bulk if b["type"] == "default_cards")))
    icons = {s["code"]: icon(s) for s in sets}
    groups = collections.defaultdict(list)
    for line in gzip.open(work + "/cards.jsonl.gz", "rt"):
        if not line.startswith("{"): continue
        c = json.loads(line.strip().rstrip(","))
        if c["digital"] or c["layout"] in NOT_CARDS or "image_uris" not in c or c["image_status"] == "placeholder" or c["lang"] != "en": continue
        if icons[c["set"]] in STAND_INS or re.fullmatch(r"[A-Z0-9]{3,5}-\w+", c["collector_number"]): continue
        groups[("none", "") if c["set"] in NO_BADGE else (icons[c["set"]], c["rarity"])].append(c)
    chosen = {}
    for (badge, rarity), cards in groups.items():
        cards.sort(key=lambda c: (c["full_art"], c["border_color"] == "borderless", "showcase" in c.get("frame_effects", []),
                                  len(c["type_line"]) > 34, c["promo"], c["id"]))
        seen = collections.Counter(); order = []
        for c in cards[:60 if badge != "none" else 400]:
            color = "".join(c.get("colors", [])) or c["type_line"][:4]; order.append((seen[color], len(order), c)); seen[color] += 1
        for _, _, c in sorted(order, key=lambda o: o[:2])[:SAMPLES if badge != "none" else BLANK_SAMPLES]:
            chosen[c["id"]] = {"badge": badge, "rarity": rarity, "set": c["set"], "name": c["name"], "url": c["image_uris"]["normal"]}
    json.dump(chosen, open(work + "/chosen.json", "w"))
    print(len(groups), "badges,", len(chosen), "pictures")

    def picture(item):
        path = f"{work}/en/{item[0]}.jpg"
        if not os.path.exists(path):
            data = get(item[1]["url"]); open(path, "wb").write(data)
    with ThreadPoolExecutor(8) as pool: list(pool.map(picture, chosen.items()))


def pack(work, target):
    import numpy as np
    from PIL import Image
    chosen = json.load(open(work + "/chosen.json"))
    sets = json.load(open(work + "/sets.json"))
    heights = {}
    for line in open(work + "/lands.jsonl"):
        record = json.loads(line)
        found = [l for l in record["lines"] if .5 < l[2] < .7 and l[1] < .7 and len(l[0]) < 60 and TYPE.search(l[0])]
        if found and record["id"] in chosen: heights[record["id"]] = min(found, key=lambda l: abs(l[2] - .585))[2]

    def signed(values):
        values = values - values.mean()
        return values / max(np.linalg.norm(values), 1e-3)

    def badge_of(i):
        gray = np.asarray(Image.open(f"{work}/en/{i}.jpg").convert("L"), float)
        h, w = gray.shape
        total = np.pad(gray.cumsum(0).cumsum(1), ((1, 0), (1, 0)))
        cx = (BADGE_X + .5 + np.arange(BADGE_W)) / W
        cy = heights[i] + (np.arange(BADGE_H) + .5 - BADGE_H / 2) / H
        x0 = np.clip(np.round((cx - .5 / W) * w), 0, w - 1).astype(int); x1 = np.clip(np.round((cx + .5 / W) * w), x0 + 1, w).astype(int)
        y0 = np.clip(np.round((cy - .5 / H) * h), 0, h - 1).astype(int); y1 = np.clip(np.round((cy + .5 / H) * h), y0 + 1, h).astype(int)
        part = (total[y1][:, x1] - total[y0][:, x1] - total[y1][:, x0] + total[y0][:, x0]) / ((y1 - y0)[:, None] * (x1 - x0)[None])
        return signed(part) if part.std() > 8 else None

    ids = sorted(heights)
    with ThreadPoolExecutor(8) as pool: found = dict(zip(ids, pool.map(badge_of, ids)))
    groups = collections.defaultdict(list)
    for i in ids:
        if found[i] is not None: groups[chosen[i]["badge"], chosen[i]["rarity"]].append(found[i])
    looks = []
    for (badge, rarity), pictures in sorted(groups.items()):
        clusters = []
        for p in pictures:
            for c in clusters:
                if float((signed(sum(c)) * p).sum()) > SAME: c.append(p); break
            else: clusters.append([p])
        clusters.sort(key=len, reverse=True)
        for c in [c for c in clusters if len(c) > 1 or len(clusters) > 2 or len(pictures) < 3][:3 if badge != "none" else 12]:
            look = signed(sum(c))
            if not any(b == badge and float((look * other).sum()) > ALIKE for b, other in looks): looks.append((badge, look))
    members = collections.defaultdict(list)
    for s in sets:
        if s["digital"]: continue
        members["none" if s["code"] in NO_BADGE else icon(s)].append(s["code"])
        parent = next((p for p in sets if p["code"] == s.get("parent_set_code")), None)
        if parent and s["set_type"] == "promo" and icon(s) in STAND_INS: members[icon(parent)].append(s["code"])
    names = {s["code"]: s for s in sets}
    real = lambda code: names[code]["set_type"] not in ("token", "minigame", "vanguard")
    head = "\n".join("\t".join([b, ",".join(c for c in members[b] if real(c))]) for b, _ in looks).encode()
    with open(target, "wb") as out:
        out.write(struct.pack(">ii", len(looks), len(head)) + head)
        for _, look in looks: out.write(np.round(look * 127 / np.abs(look).max()).astype("int8").tobytes())
    print(len(looks), "looks of", len({b for b, _ in looks}), "badges,", os.path.getsize(target) // 1024, "KB; none for",
          sorted({c["badge"] for c in chosen.values()} - {b for b, _ in looks}))


{"fetch": fetch, "pack": pack}[sys.argv[1]](*sys.argv[2:])
