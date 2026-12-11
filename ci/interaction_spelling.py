#!/usr/bin/env python3
"""Does the interaction read path treat two spellings of one substance as one substance?

The catalogue cleanup renames rows like "valproate Sodium" to "Sodium valproate". The app never
sends an ingredient name to the server: it posts the row number and api.product_interactions_for
resolves the product's own ingredient text against the dataset. So the rename is only safe if that
resolution is insensitive to word order and case.

This leg does not need the emulator. It asks the live function the same question the app asks, for
pairs of products that hold the two spellings in the catalogue today (read 2026-12-11 06:44), and
requires each pair to resolve to the same ingredients. Two empty answers are NOT a pass: a product
that is in the dataset but resolves to nothing would make the comparison meaningless, so that case
is reported inconclusive, not green.

Run it where CLINICAL_URL and YP_API_KEY are set (the emulator job has both). Without them the leg
skips and says so; it never silently passes.
"""
import json, os, sys, urllib.request, urllib.error

CASES = [
    # (spelling A row, spelling A text, spelling B row, spelling B text, substance)
    (181, "valproate Sodium", 3223, "Sodium valproate", "valproate"),
    (54626, "valproate Sodium", 3655, "Sodium valproate", "valproate"),
    (3377, "valproate Sodium", 2830, "Sodium valproate", "valproate"),
    (54913, "valproate Sodium", 74702, "Sodium valproate", "valproate"),
    (182, "valproate Sodium", 80999, "Sodium Valproate", "valproate"),
]

def call(base, key, pid):
    url = base.rstrip("/") + "/rest/v1/rpc/product_interactions_for"
    body = json.dumps({"p_product_id": pid}).encode()
    req = urllib.request.Request(url, data=body, headers={
        "apikey": key, "Authorization": "Bearer " + key,
        "Content-Type": "application/json",
        "Content-Profile": "api", "Accept-Profile": "api",
    })
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode())

def ingredients(resp):
    out = []
    for i in resp.get("ingredients") or []:
        if isinstance(i, dict):
            out.append(str(i.get("ingredient") or i.get("name") or i.get("key") or "").strip().lower())
        else:
            out.append(str(i).strip().lower())
    return sorted(x for x in out if x)

def main():
    base = os.environ.get("CLINICAL_URL", "").strip()
    key = os.environ.get("YP_API_KEY", "").strip()
    lines = []
    if not base or not key:
        print("interaction spelling: skipped, CLINICAL_URL/YP_API_KEY not set in this job")
        return 0
    verdict = "PASS"
    for a, atxt, b, btxt, substance in CASES:
        try:
            ra, rb = call(base, key, a), call(base, key, b)
        except urllib.error.HTTPError as e:
            print(f"row {a}/{b}: HTTP {e.code} {e.read().decode()[:200]}")
            verdict = "FAIL"
            continue
        ia, ib = ingredients(ra), ingredients(rb)
        same = ia == ib
        covered = bool(ia) and bool(rb.get("in_dataset", False))
        state = "same" if same else "DIFFERENT"
        lines.append(f"{substance}: row {a} '{atxt}' -> {ia} | row {b} '{btxt}' -> {ib} | {state}")
        if not same:
            verdict = "FAIL"
        elif not covered:
            lines.append(f"  row {a}/{b}: no resolved ingredient or not in the dataset, the match proves nothing")
            verdict = "INCONCLUSIVE" if verdict == "PASS" else verdict
    os.makedirs("out", exist_ok=True)
    with open("out/interaction-spelling.txt", "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + f"\nverdict={verdict}\n")
    print("\n".join(lines))
    print("verdict=" + verdict)
    return 0 if verdict == "PASS" else 1

if __name__ == "__main__":
    sys.exit(main())
