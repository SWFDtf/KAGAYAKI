#!/usr/bin/env python3
"""Prüft die Dokumentation gegen den Quellcode und erzeugt die Indexseiten.

Aufruf aus der Repository-Wurzel:
    python3 scripts/docs/check_docs.py --write-index   # Indexseiten neu schreiben
    python3 scripts/docs/check_docs.py                 # prüfen, Exitcode 1 bei Befunden
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / "docs"
REF = DOCS / "reference"
SRC = ROOT / "src/main/java/de/swfdtf"
PARSER = SRC / "parser"
AST_FILES = ["VJavaAst", "VJavaCoreAst", "VJavaAudioAst", "VJavaInputAst"]
REPO_PAGES = ["README.md", "CONTRIBUTING.md", "SECURITY.md", "demo/README.md", "plugin/README.md",
              "src/web/README.md", "plugin/multi-ide/vscode/README.md",
              *(str(p.relative_to(ROOT)) for p in sorted((ROOT / "plugin/docs").glob("*.md")))]
FILLER = re.compile(r"\b(usw|etc|u\. ?a|bzw\. weitere)\.|\bTODO\b|und weitere Optionen")

problems = []


def read(path):
    return path.read_text(encoding="utf-8")


def java_code(path):
    """Quelltext ohne Kommentare."""
    return re.sub(r"/\*.*?\*/|^\s*//.*?$", "", read(path), flags=re.S | re.M)


def prose(text):
    """Seite ohne Codeblöcke."""
    return re.sub(r"^\s*```.*?^\s*```\s*$", "", text, flags=re.S | re.M)


def slug(heading):
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", heading).replace("`", "").strip().lower()
    return re.sub(r"[^\w\- ]", "", text).replace(" ", "-")


def headings(text):
    """Überschriften mit Ankern nach GitHub-Regel: (Ebene, Text, Anker)."""
    seen, out = {}, []
    for m in re.finditer(r"^(#{1,6}) (.+?)\s*$", prose(text), re.M):
        base = slug(m.group(2))
        n = seen.get(base, 0)
        seen[base] = n + 1
        out.append((len(m.group(1)), m.group(2), base if n == 0 else f"{base}-{n}"))
    return out


def summary(text, heading):
    """Erster Satz der Kurzbeschreibung eines Eintrags."""
    body = text.split(f"\n{heading}\n", 1)[-1]
    body = re.split(r"^## ", body, maxsplit=1, flags=re.M)[0]
    m = re.search(r"### Kurzbeschreibung\s*\n+(.+?)(?:\n\n|\n#|\Z)", body, re.S)
    if not m:
        return ""
    line = " ".join(m.group(1).split())
    line = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", line)
    first = re.match(r"(.+?[^A-Z.\d][.!])(?: (?=[A-ZÄÖÜ`])|$)", line)
    return (first.group(1) if first else line).replace("|", "\\|") if "\\|" not in line else line


def entries(folder):
    """Alle Einträge (`## `name``) der Seiten eines Referenzordners."""
    out = []
    for page in sorted(folder.glob("*.md")):
        if page.name == "index.md":
            continue
        text = read(page)
        title = headings(text)[0][1]
        for level, head, anchor in headings(text):
            if level == 2 and (head.startswith("`") or "**AST-Knoten:**" in section(text, head)):
                out.append((head, f"{page.name}#{anchor}", title, summary(text, f"## {head}")))
    return sorted(out, key=lambda e: (re.sub(r"[^\w]", "", e[0]).lower(), e[1]))


def section(text, head):
    part = ("\n" + text).split(f"\n## {head}\n", 1)
    return re.split(r"^## ", part[1], maxsplit=1, flags=re.M)[0] if len(part) == 2 else ""


def table(items, prefix=""):
    rows = ["| Name | Seite | Kurzbeschreibung |", "| :--- | :--- | :--- |"]
    for head, link, title, text in items:
        rows.append(f"| [{head}]({prefix}{link}) | {title} | {text or '–'} |")
    return "\n".join(rows)


def pages_list(folder):
    return "\n".join(f"- [{headings(read(p))[0][1]}]({p.name})" for p in sorted(folder.glob("*.md"))
                     if p.name != "index.md")


GENERATED = "<!-- Erzeugt von scripts/docs/check_docs.py --write-index. Nicht von Hand ändern. -->"


def index_pages():
    st, fn, ui = (entries(REF / d) for d in ("statements", "functions", "ui"))
    api = entries(REF / "api")
    out = {
        "statements/index.md": f"# Alle Anweisungen und Deklarationen\n\n{GENERATED}\n\n"
        "Alphabetische Übersicht aller Anweisungen, Deklarationen und Sprachelemente von vJava.\n\n"
        f"## Seiten nach Bereich\n\n{pages_list(REF / 'statements')}\n\n## Alphabetisch\n\n{table(st)}\n",
        "functions/index.md": f"# Alle Funktionen und eingebauten Objekte\n\n{GENERATED}\n\n"
        "Alphabetische Übersicht der eingebauten Funktionen, Methoden und Objekte.\n\n"
        f"## Seiten nach Bereich\n\n{pages_list(REF / 'functions')}\n\n## Alphabetisch\n\n{table(fn)}\n",
        "ui/index.md": f"# Alle UI-Elemente\n\n{GENERATED}\n\n"
        "Alphabetische Übersicht der Elemente, Blöcke und Regeln für Screens.\n\n"
        f"## Seiten nach Bereich\n\n{pages_list(REF / 'ui')}\n\n## Alphabetisch\n\n{table(ui)}\n",
    }
    total = len(st) + len(fn) + len(ui) + len(api)
    top = "\n".join(f"- [{headings(read(p))[0][1]}]({p.name})" for p in sorted(REF.glob("*.md"))
                    if p.name != "index.md")
    out["index.md"] = (
        f"# Referenz\n\n{GENERATED}\n\nGesamtindex mit {total} Einträgen. Die Suche im Browser (`Strg+F`) oder die Suche der "
        "Website findet jeden Namen.\n\n## Bereiche\n\n"
        "- [Anweisungen und Deklarationen](statements/index.md)\n- [Funktionen und Objekte](functions/index.md)\n"
        "- [UI-Elemente](ui/index.md)\n"
        + "\n".join(f"- [{headings(read(p))[0][1]}](api/{p.name})" for p in sorted((REF / "api").glob("*.md")))
        + f"\n- [Java-API aller Pakete](api/pakete/index.md)\n{top}\n\n"
        f"## Anweisungen und Deklarationen\n\n{table(st, 'statements/')}\n\n"
        f"## Funktionen und Objekte\n\n{table(fn, 'functions/')}\n\n"
        f"## UI-Elemente\n\n{table(ui, 'ui/')}\n\n## Java-Schnittstellen für Spiele\n\n{table(api, 'api/')}\n")
    return out


def require(kind, names, text):
    missing = sorted(n for n in names if n not in text)
    print(f"{kind}: {len(names) - len(missing)}/{len(names)}")
    problems.extend(f"{kind} fehlt: {n}" for n in missing)


def ticked(text):
    """Alle Wörter, die auf einer Seite in Backticks oder Codeblöcken stehen."""
    code = re.findall(r"`+([^`]+)`+", text) + re.findall(r"^\s*```.*?^\s*```", text, re.S | re.M)
    return set(re.findall(r"[@\w][\w.\-]*", " ".join(code)))


def method_body(source, name):
    m = re.search(r"\b" + name + r"\(\s*[\w.<>\[\]]+ \w+[^;{()]*\)\s*(?:throws [\w, ]+)?\{",
                  source)
    if not m:
        return ""
    depth, i = 1, m.end()
    while depth and i < len(source):
        depth += {"{": 1, "}": -1}.get(source[i], 0)
        i += 1
    return source[m.end():i]


def check_statements():
    pages = {p: read(p) for p in sorted((REF / "statements").glob("*.md")) if p.name != "index.md"}
    text = "\n".join(pages.values())
    nodes = set()
    for name in AST_FILES:
        source = java_code(PARSER / f"{name}.java")
        for m in re.finditer(r"sealed interface \w+(?: extends \w+)? permits([^{]+)\{", source):
            nodes.update(re.findall(r"\w+", m.group(1)))
        for iface in re.findall(r"sealed interface (\w+)(?: extends \w+)? \{", source):
            nodes.update(re.findall(r"record (\w+)\([^{]*\)\s*implements [^{]*\b" + iface + r"\b", source))
    # Die Knoten der Typangaben stehen in der Spezifikation.
    lines = " ".join(re.findall(r"\*\*AST-Knoten:\*\*(.*)", text)
                     + re.findall(r"`(\w+TypeRef)`", read(REF / "vjava-specification.md")))
    require("AST-Knoten", nodes, set(re.findall(r"\w+", lines)))

    source = java_code(PARSER / "VJavaParser.java") + java_code(PARSER / "VJavaStage3DDslParser.java")
    words, options = set(), 0
    for m in re.finditer(r'case ((?:"\w+"(?:, )?)+) -> ([^;]*?(?:parse\w+|VJavaStage3DDslParser\.\w+)\([^;]*);', source):
        call = re.search(r"(parse\w+|VJavaStage3DDslParser\.\w+)\(", m.group(2)).group(1).split(".")[-1]
        for keyword in re.findall(r'"(\w+)"', m.group(1)):
            if not re.search(r"(Statement|Def|Decl|Block|Directive|Var|Define)$|^[a-z0-9]+3d$", call):
                continue
            words.add(keyword)
            parts = [section(t, h[1]) for t in pages.values() for h in headings(t)
                     if h[0] == 2 and keyword in re.findall(r"\w+", h[1])]
            if not parts:
                continue
            known = ticked("\n".join(parts))
            body = method_body(source, call)
            if keyword == "define":
                body += method_body(source, "parseCharacterDef")
            literals = set(re.findall(r'case "(\w+)"', body))
            for extra in re.findall(r'case ((?:"\w+"(?:, )?)+) ->', body):
                literals.update(re.findall(r'"(\w+)"', extra))
            literals.update(re.findall(r'"(\w+)"\.equals(?:IgnoreCase)?\(', body))
            literals.update(re.findall(r'\.equals(?:IgnoreCase)?\("(\w+)"\)', body))
            options += len(literals)
            problems.extend(f"Option von {keyword} fehlt: {x}" for x in sorted(literals - known))
    require("Schlüsselwörter des Parsers", words, {w for t in pages.values() for h in headings(t) if h[0] == 2
                                                 for w in re.findall(r"\w+", h[1])})
    print(f"Optionen der Anweisungen geprüft: {options}")


def check_ui():
    source = java_code(SRC / "ui/ScreenAstBuilder.java")
    text = "\n".join(read(p) for p in (REF / "ui").glob("*.md"))
    heads = {w for h in headings(text) if h[0] == 2 for w in re.findall(r"\w+", h[1])}
    block = re.search(r'case "vbox" ->.*?case "draw"', source, re.S).group(0)
    require("UI-Elemente", set(re.findall(r'"(\w+)"', " ".join(re.findall(r'case ((?:"\w+"(?:, )?)+) ->', block + " ->")))),
            heads)
    attrs = set(re.findall(r'props\.(?:get|getOrDefault|containsKey)\("([\w-]+)"', source))
    attrs.update(re.findall(r'parse\w+\(props, "([\w-]+)"', source))
    require("UI-Attribute", attrs, ticked(text))


def check_functions():
    source = java_code(PARSER / "VJavaTypeChecker.java")
    names = re.findall(r'"(\w+)"', re.search(r"BUILTINS = Set\.of\((.*?)\);", source, re.S).group(1))
    text = "\n".join(read(p) for p in (REF / "functions").glob("*.md"))
    # Namen mit Unterstrich ruft nur der Compiler auf.
    require("Eingebaute Funktionen", {n for n in names if not n.startswith("_")}, {w for h in headings(text) for w in re.findall(r"\w+", h[1])})
    blocked = set()
    for const in ("BLOCKED_MEMBERS", "BLOCKED_METHODS"):
        m = re.search(const + r" = Set\.of\((.*?)\);", java_code(PARSER / "ConditionEvaluator.java"), re.S)
        blocked.update(re.findall(r'"(\w+)"', m.group(1)))
    require("Gesperrte Namen", blocked, ticked(text))


def check_tooling():
    cli = read(REF / "cli-and-build-tasks.md")
    known = ticked(cli)
    tasks, props = set(), set()
    builds = [ROOT / "build.gradle", ROOT / "demo/build.gradle", *sorted((ROOT / "gradle").glob("*.gradle")),
              ROOT / "gradle-plugin/build.gradle"]
    for build in builds:
        text = re.sub(r"^\s*//.*$", "", read(build), flags=re.M)
        tasks.update(re.findall(r"tasks\.register\('(\w+)'", text))
        props.update(re.findall(r"(?:findProperty|hasProperty|gradleProperty)\('(\w+)'\)", text))
    plugin = java_code(ROOT / "gradle-plugin/src/main/java/de/swfdtf/gradle/KagayakiPlugin.java")
    tasks.update(re.findall(r'register\("(\w+)"', plugin))
    props.update(re.findall(r'(?:findProperty|hasProperty|gradleProperty)\("(\w+)"\)', plugin))
    require("Gradle-Tasks", tasks, known)
    require("Gradle-Properties", props, {k[1:] if k.startswith("P") else k for k in
                                         re.findall(r"-(P\w+)", cli)} | known)
    mains, system, env = set(), set(), set()
    for path in SRC.rglob("*.java"):
        text = java_code(path)
        if re.search(r"static void main\(", text):
            mains.add(path.stem)
        system.update(re.findall(r'(?:getProperty|getBoolean|getInteger|getLong)\("(kagayaki\.[\w.]+)"', text))
        env.update(re.findall(r'getenv\("(KAGAYAKI_\w+)"', text))
    require("Kommandozeilenklassen", mains, set(re.findall(r"\w+", cli)))
    require("Systemeigenschaften", system, known)
    require("Umgebungsvariablen", env, known)
    templates = re.search(r"enum TemplateType \{(.*?)\}", java_code(SRC / "tools/ProjectTemplateGenerator.java"), re.S)
    require("Vorlagen", set(re.findall(r"\b[A-Z][A-Z0-9_]+\b", templates.group(1))),
            ticked(read(REF / "templates.md")))
    catalog = java_code(SRC / "tools/DiagnosticCatalog.java")
    codes = {c for pair in re.findall(r'entry\("(VJ\d+)", "(\w+)"', catalog) for c in pair}
    require("Diagnosecodes", codes, set(re.findall(r"\w+", read(REF / "diagnostics-and-lints.md"))))


def check_api():
    text = "\n".join(read(p) for p in (REF / "api/pakete").glob("*.md"))
    documented = {h[1].strip("`") for h in headings(text) if h[0] == 2}
    types = {p.stem for p in SRC.rglob("*.java")
             if re.search(r"^public [\w\s@-]*\b(?:class|interface|enum|record) " + p.stem + r"\b", java_code(p), re.M)}
    require("Öffentliche Java-Typen", types, documented)
    game = read(REF / "api/engine-api.md")
    methods = set()
    for path in (SRC / "game").glob("*.java"):
        if re.search(r"public (?:final class|interface) ", java_code(path)):
            source = re.sub(r"@Override\s+public[^{]*\{", "", java_code(path))
            for name in re.findall(r"^    (?:public |default )?(?:static )?[\w<>\[\], ?]+ (\w+)\([^)]*\)(?:;| \{)",
                                   source, re.M):
                if name[0].islower():
                    methods.add(f"{path.stem}.{name}")
    require("Methoden von de.swfdtf.game", methods, {h[1].strip("`") for h in headings(game)} | ticked(game))


def check_pages():
    pages = [p for p in DOCS.rglob("*.md")] + [ROOT / p for p in REPO_PAGES if (ROOT / p).exists()]
    anchors, links = {}, 0
    for page in pages:
        text = read(page)
        for raw in re.findall(r"\]\(([^)\s]+)(?: \"[^\"]*\")?\)", re.sub(r"`[^`\n]+`", "", prose(text))):
            if re.match(r"[a-z][a-z0-9+.-]*:", raw):
                continue
            links += 1
            target, _, anchor = raw.partition("#")
            path = (page.parent / target).resolve() if target else page
            name = page.relative_to(ROOT)
            if not path.exists():
                problems.append(f"Toter Link in {name}: {raw}")
            elif anchor and path.suffix == ".md":
                if path not in anchors:
                    anchors[path] = {h[2] for h in headings(read(path))}
                if anchor not in anchors[path]:
                    problems.append(f"Toter Anker in {name}: {raw}")
    print(f"Interne Links geprüft: {links}")
    for quadrant in ("tutorials", "how-to", "reference", "explanation"):
        for page in (DOCS / quadrant).rglob("*.md"):
            text = read(page)
            name = page.relative_to(ROOT)
            if sum(h[0] == 1 for h in headings(text)) != 1:
                problems.append(f"Nicht genau eine H1: {name}")
            if "api/pakete" not in str(name) and FILLER.search(prose(text)):
                problems.append(f"Platzhalter in {name}: {FILLER.search(prose(text)).group(0)}")


def main():
    pages = index_pages()
    if "--write-index" in sys.argv:
        for name, text in pages.items():
            (REF / name).write_text(text, encoding="utf-8")
        return
    for name, text in pages.items():
        if not (REF / name).exists() or read(REF / name) != text:
            problems.append(f"Index veraltet: docs/reference/{name} (--write-index ausführen)")
    check_statements()
    check_ui()
    check_functions()
    check_tooling()
    check_api()
    check_pages()
    print(f"Befunde: {len(problems)}")
    print("\n".join(problems))
    sys.exit(1 if problems else 0)


if __name__ == "__main__":
    main()
