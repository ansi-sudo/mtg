import collections, json, os, re, struct, sys, time, urllib.error, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor

HEADERS = {"User-Agent": "MTGInventoryApp/0.1 (Android)", "Accept": "application/json;q=0.9,*/*;q=0.8"}
BASICS = ["Plains", "Island", "Swamp", "Mountain", "Forest"]
W, H = 240, 335
BADGE_X, BADGE_W, BADGE_H = 190, 38, 18
ART_COLS, ART_ROWS = 24, 18


def get(url):
    for attempt in range(6):
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers=HEADERS), timeout=60).read()
        except urllib.error.HTTPError as e:
            if e.code == 404: raise
            time.sleep(2 + 2 * attempt)
        except OSError:
            time.sleep(2 + 2 * attempt)
    raise SystemExit("Gave up on " + url)


def fetch(work):
    os.makedirs(work + "/en", exist_ok=True)
    cards = []
    for name in BASICS + ["Snow-Covered " + n for n in BASICS]:
        url = "https://api.scryfall.com/cards/search?" + urllib.parse.urlencode(
            {"q": f'!"{name}" game:paper', "unique": "prints", "include_variations": "true"})
        while url:
            page = json.loads(get(url)); cards += page["data"]; url = page.get("next_page"); time.sleep(0.6)
        print(name, len(cards))
    json.dump(cards, open(work + "/en.json", "w"))

    def picture(card):
        path = f"{work}/en/{card['id']}.jpg"
        if card["image_status"] != "placeholder" and "image_uris" in card and not os.path.exists(path):
            data = get(card["image_uris"]["normal"])
            open(path, "wb").write(data)
    with ThreadPoolExecutor(8) as pool: list(pool.map(picture, cards))


def type_line_y(record):
    word = re.compile(r"basic|land|terra|terrain|tierra|standard|base|snow", re.I)
    found = [l for l in record["lines"] if .4 < l[2] < .92 and l[1] < .7 and len(l[0]) < 40 and word.search(l[0])]
    found.sort(key=lambda l: (0 if word.match(l[0]) else 1, l[2]))
    return found[0][2] if found else None


def pack(work, target):
    import numpy as np
    from PIL import Image
    cards = {c["id"]: c for c in json.load(open(work + "/en.json"))}
    heights = {}
    for line in open(work + "/lands.jsonl"):
        record = json.loads(line)
        if record["id"] in cards: heights[record["id"]] = type_line_y(record)
    look = lambda i: (cards[i]["set"], cards[i]["full_art"], cards[i]["frame"])
    mates = collections.defaultdict(list)
    for i, y in heights.items():
        if y: mates[look(i)].append(y)
    for i, y in heights.items():
        near = mates[look(i)]
        if y is None and len(near) > 1 and max(near) - min(near) < .02: heights[i] = float(np.median(near))

    def signed(values):
        values = values - values.mean()
        return np.round(values * 127 / max(np.abs(values).max(), 1)).astype("int8")

    def features(i):
        gray = np.asarray(Image.open(f"{work}/en/{i}.jpg").convert("L"), float)
        h, w = gray.shape
        total = np.pad(gray.cumsum(0).cumsum(1), ((1, 0), (1, 0)))
        def mean(cx, cy, bw, bh):
            x0 = np.clip(np.round((cx - bw / 2) * w), 0, w - 1).astype(int); x1 = np.clip(np.round((cx + bw / 2) * w), x0 + 1, w).astype(int)
            y0 = np.clip(np.round((cy - bh / 2) * h), 0, h - 1).astype(int); y1 = np.clip(np.round((cy + bh / 2) * h), y0 + 1, h).astype(int)
            return (total[y1][:, x1] - total[y0][:, x1] - total[y1][:, x0] + total[y0][:, x0]) / ((y1 - y0)[:, None] * (x1 - x0)[None])
        art = mean(np.linspace(.09, .91, ART_COLS), np.linspace(.12, .52, ART_ROWS), .024, .017)
        y, badge = heights[i], None
        if y is not None:
            badge = mean((BADGE_X + .5 + np.arange(BADGE_W)) / W, y + (np.arange(BADGE_H) + .5 - BADGE_H / 2) / H, 1 / W, 1 / H)
            if badge.std() <= 27: badge = None
        return signed(art).tobytes(), None if badge is None else signed(badge).tobytes()

    ids = sorted(heights, key=lambda i: (cards[i]["name"], cards[i]["released_at"], i))
    with ThreadPoolExecutor(8) as pool: found = list(pool.map(features, ids))
    rows = []
    for i, (_, badge) in zip(ids, found):
        c = cards[i]
        rows.append("\t".join([i, c["name"], c["set"], c["collector_number"], c.get("artist", ""), c["released_at"][:4],
                               c.get("illustration_id", i), "1" if badge else "0", "1" if c["border_color"] == "gold" else "0"]))
    head = "\n".join(rows).encode()
    with open(target, "wb") as out:
        out.write(struct.pack(">ii", len(ids), len(head)) + head)
        for art, badge in found: out.write(art + (badge or bytes(BADGE_W * BADGE_H)))
    print(len(ids), "printings,", sum(b is None for _, b in found), "without a badge,", os.path.getsize(target) // 1024, "KB")


{"fetch": fetch, "pack": pack}[sys.argv[1]](*sys.argv[2:])
