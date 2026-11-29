"""Просмотр кандидатов из датасета Wikibooks Cookbook (CC BY-SA 4.0).

Датасет: https://huggingface.co/datasets/gossminn/wikibooks-cookbook
Скачай recipes_parsed.mini.json и запусти:

  python -I tools/import_wikibooks.py data/recipes_parsed.mini.json            # список кандидатов (номер, категория, время, название)
  python -I tools/import_wikibooks.py data/recipes_parsed.mini.json --cats     # сколько рецептов в каждой категории
  python -I tools/import_wikibooks.py data/recipes_parsed.mini.json --show "Shepherd's Salad"   # ингредиенты и шаги
  python -I tools/import_wikibooks.py data/recipes_parsed.mini.json --dump out.txt   # все кандидаты целиком в файл

Скрипт только отбирает и показывает кандидатов. Пересказ по-русски, граммовки и
ключи ингредиентов делаются вручную в recipes-wikibooks.js.
"""
import json
import re
import sys
from collections import Counter

# Категории, которые сразу отбрасываем: десерты, выпечка, напитки, соусы, заготовки.
SKIP_CAT = re.compile(
    r"cake|cookie|dessert|candy|confection|pie_recipe|pastr|frosting|icing|pudding|ice_cream|"
    r"beverage|drink|cocktail|alcohol|wine|beer|liqueur|punch|tea_recipe|coffee|"
    r"sauce|dressing|condiment|spice_mix|seasoning|marinade|preserve|jam|jelly|pickl|chutney|relish|"
    r"bread_recipe|yeast|biscuit|muffin|doughnut|sweet|stock_recipe|baby_food|pet|"
    r"cheese_recipe|dip_recipe|spread",
    re.I,
)
SKIP_TITLE = re.compile(
    r"cake|cookie|brownie|fudge|candy|frosting|icing|syrup|liqueur|cocktail|martini|wine|beer|"
    r"punch|lemonade|tea\b|coffee|sauce|dressing|marinade|rub\b|seasoning|stock\b|broth\b|"
    r"jam\b|jelly|pickle|chutney|relish|bread\b|dough|pie crust|tart\b|truffle|toffee|caramel",
    re.I,
)
MAX_MIN = 90


def minutes(t):
    """Грубо переводит строку времени из инфобокса в минуты; None, если не понять."""
    if not t:
        return None
    t = t.lower().replace("–", "-")
    total, found = 0, False
    for num, unit in re.findall(r"(\d+(?:\.\d+)?)(?:\s*-\s*\d+(?:\.\d+)?)?\s*(h|hour|hr|min|day|d\b)", t):
        found = True
        n = float(num)
        if unit.startswith("h"):
            total += n * 60
        elif unit.startswith("d"):
            total += n * 1440
        else:
            total += n
    return total if found else None


def load(path):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    out = []
    for item in data:
        r = item["recipe_data"]
        box = r.get("infobox") or {}
        cat = (box.get("category") or "").replace("/wiki/Category:", "")
        lines = r.get("text_lines") or []
        ingr = [l["text"] for l in lines if (l.get("section") or "").lower().startswith("ingredient")]
        steps = [l["text"] for l in lines if re.match(r"(procedure|method|directions|preparation|instructions)", (l.get("section") or ""), re.I)]
        out.append({
            "title": r["title"], "url": r["url"], "cat": cat, "servings": box.get("servings"),
            "time": box.get("time"), "min": minutes(box.get("time")), "ingr": ingr, "steps": steps,
        })
    return out


def is_candidate(r):
    if SKIP_CAT.search(r["cat"]) or SKIP_TITLE.search(r["title"]):
        return False
    if r["min"] is not None and r["min"] > MAX_MIN:
        return False
    return 3 <= len(r["ingr"]) <= 20 and 1 <= len(r["steps"]) <= 15


def show(r, out=sys.stdout):
    print(f"## {r['title']}  [{r['cat']}]  time={r['time']}  servings={r['servings']}", file=out)
    print(f"   {r['url']}", file=out)
    for x in r["ingr"]:
        print(f"   - {x}", file=out)
    for i, x in enumerate(r["steps"], 1):
        print(f"   {i}. {x[:300]}", file=out)
    print(file=out)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2:
        print(__doc__)
        return
    recs = load(sys.argv[1])
    args = sys.argv[2:]
    if "--cats" in args:
        for c, n in Counter(r["cat"] for r in recs).most_common():
            print(f"{n:5}  {c}")
        return
    if "--show" in args:
        q = args[args.index("--show") + 1].lower()
        for r in recs:
            if q in r["title"].lower():
                show(r)
        return
    cands = [r for r in recs if is_candidate(r)]
    if "--dump" in args:
        with open(args[args.index("--dump") + 1], "w", encoding="utf-8") as f:
            for r in cands:
                show(r, f)
        print(f"Всего: {len(recs)}, кандидатов: {len(cands)}")
        return
    for i, r in enumerate(cands):
        m = int(r["min"]) if r["min"] is not None else "?"
        print(f"{i:5}  {m:>4}  {r['cat'][:30]:30}  {r['title']}")
    print(f"Всего: {len(recs)}, кандидатов: {len(cands)}")


if __name__ == "__main__":
    main()
