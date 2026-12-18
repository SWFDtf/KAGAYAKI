"""Mark ZIELE.md goals as done and refresh the header counts. Usage: mark_done.py ZIELE.md 3422 3423 ..."""
import re
import sys
from collections import Counter
from pathlib import Path

PR = ["P0", "P1", "P2", "P3", "P4", "P5"]
LINE = re.compile(r"^- \[([ x])\] \*\*#(\d{4})([a-z]?)\*\* `\[(P[0-5])\]`")


def de(n):
    return f"{n:,}".replace(",", ".")


def main():
    path = Path(sys.argv[1])
    ids = {int(a) for a in sys.argv[2:]}
    lines = path.read_text(encoding="utf-8").split("\n")
    flipped = set()
    for i, l in enumerate(lines):
        m = LINE.match(l)
        if m and not m.group(3) and int(m.group(2)) in ids:
            if m.group(1) == "x":
                sys.exit(f"#{m.group(2)} already done")
            lines[i] = "- [x]" + l[5:]
            flipped.add(int(m.group(2)))
    missing = ids - flipped
    if missing:
        sys.exit(f"not found: {sorted(missing)}")
    c = Counter()
    for l in lines:
        m = LINE.match(l)
        if m:
            c[(m.group(1), m.group(4))] += 1
    done = sum(c[("x", p)] for p in PR)
    open_ = sum(c[(" ", p)] for p in PR)
    v2done = done - 1021
    for i, l in enumerate(lines):
        for p in PR:
            if l.startswith(f"| `[{p}]` |"):
                lines[i] = f"| `[{p}]` | {de(c[('x', p)])} | {de(c[(' ', p)])} | {de(c[('x', p)] + c[(' ', p)])} |"
        if l.startswith("| **Summe** |"):
            lines[i] = f"| **Summe** | **{de(done)}** | **{de(open_)}** | **{de(done + open_)}** |"
        if l.startswith("> **Ausbau v2.x–v3.x"):
            lines[i] = re.sub(r"\*\*[\d.]+\*\* offene Ziele \(`\[ \]`\)( \(\*\*[\d.]+\*\* umgesetzt\))?",
                              f"**{de(open_)}** offene Ziele (`[ ]`) (**{de(v2done)}** umgesetzt)", l)
    path.write_text("\n".join(lines), encoding="utf-8")
    print(f"flipped={len(flipped)} done={done} open={open_} v2done={v2done}")


if __name__ == "__main__":
    main()
