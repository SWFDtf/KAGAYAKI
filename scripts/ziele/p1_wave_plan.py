"""Erzeugt docs/P1_WELLENPLAN.md: offene [P1]-Ziele nach Paket-Abhängigkeiten in Wellen zu 2 x 6 Zielen."""
import re
import sys

ORDER = ["math", "core", "ecs", "state", "parser", "assets", "platform", "audio", "net", "physics", "world",
         "graphics", "vfx", "ui", "narrative", "gameplay", "ai", "lsp", "liveops", "xr", "tools", "git", "demo", "docs"]
LINE = re.compile(r"^- \[ \] \*\*#(\d+)\*\* `\[P1\]` `(?:de\.swfdtf\.)?([a-z]+)` — \*\*(.+?):\*\*")


def main(ziele, out):
    goals = {}
    for line in open(ziele, encoding="utf-8"):
        m = LINE.match(line)
        if m:
            goals.setdefault(m.group(2), []).append((int(m.group(1)), m.group(3).strip()))
    unknown = sorted(set(goals) - set(ORDER))
    if unknown:
        raise SystemExit("Unbekannte Pakete: " + ", ".join(unknown))
    chunks = []
    for pkg in ORDER:
        ids = sorted(goals.get(pkg, []))
        for i in range(0, len(ids), 6):
            chunks.append((pkg, ids[i:i + 6]))
    rows = []
    for w in range(0, len(chunks), 2):
        pair = chunks[w:w + 2]
        cells = []
        for pkg, ids in pair:
            cells.append("`%s`: %s" % (pkg, ", ".join("`#%04d`" % i for i, _ in ids)))
        while len(cells) < 2:
            cells.append("—")
        rows.append("| P1-%d | %s | %s | offen |" % (w // 2 + 1, cells[0], cells[1]))
    total = sum(len(v) for v in goals.values())
    with open(out, "w", encoding="utf-8") as f:
        f.write("# P1-Wellenplan\n\n")
        f.write("Umsetzung der offenen `[P1]`-Ziele aus `ZIELE.md` (Stand der Erzeugung: %d offen) in Wellen zu je\n" % total)
        f.write("12 Zielen, verteilt auf 2 parallel arbeitende Subagenten (A/B). Reihenfolge nach Paket-Abhängigkeiten:\n")
        f.write("%s.\n\n" % " → ".join("`%s`" % p for p in ORDER))
        f.write("Leitplanken (/grill-me 2026-11-30): reine Java-Lösung zuerst, neue Bibliotheken nur nach Rückfrage;\n")
        f.write("GL-Kriterien per echtem `gpuTest` (Apple M3 / OpenGL 4.1); Kriterien werden wörtlich und streng geprüft;\n")
        f.write("1 Commit + Push je Welle nach grünem `check javadoc test e2eTest gpuTest` + Demo-Lauf.\n\n")
        f.write("| Welle | Agent A | Agent B | Status |\n| :--- | :--- | :--- | :--- |\n")
        f.write("\n".join(rows) + "\n")
    print("waves=%d goals=%d" % (len(rows), total))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
