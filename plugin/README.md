# KAGAYAKI `vjava` IDE-Suite (`plugin/`)

Professionelle IDE-Unterstützung für die Skriptsprache **vJava (`vJava 1.1` + Typisierte Kernsprache + 3D-Bühne)** der Engine **KAGAYAKI** — für **IntelliJ IDEA / JetBrains IDEs** sowie **VS Code / Cursor / VSCodium, Neovim (Tree-sitter + LSP) und TextMate-Editoren (Sublime Text, Eclipse TM4E, JetBrains Fleet/CLion/PyCharm)**.

---

## Funktionsumfang

### 1. Semantisches Highlighting & Tiefe statt Regex-Flickwerk
- **IntelliJ IDEA (`VJavaPsiParser` + `VJavaSemanticAnnotator`):** Inkrementeller, verlustfreier PSI-/Stub-Baum kombiniert mit kontextsensitivem Annotator. Unterscheidet unter anderem:
  - Label-Deklarationen (`VJAVA_LABEL_DECLARATION`) vs. `jump`/`call`/`->`-Ziele (`VJAVA_LABEL_REFERENCE`)
  - Charakter-Sprecher (`VJAVA_CHARACTER_SPEAKER`), Bild-/3D-Tags (`VJAVA_IMAGE_TAG`) und Sprite-Attribute (`VJAVA_SPRITE_ATTRIBUTE`)
  - Screens, Transforms, Funktionen (`def`/`fn`/`macro`), eingebaute Typen vs. benutzerdefinierte Typen (`record`/`struct`/`enum`/`trait`)
  - Parameter (`VJAVA_PARAMETER`), unveränderliche Konstanten (`define`/`let`) vs. veränderliche Variablen (`default`/`$`/`var` mit Unterstreichung als nicht-farblichem Hinweis)
  - Benannte Argumente/Eigenschaften (`VJAVA_PROPERTY_KEY`), Annotationen (`@pure`, `@derive`, `@Rigidbody`, `@tilemap`, `@media`, `@figure`) und `@deprecated`-Symbole (durchgestrichen)
  - Dokumentationskommentare (`///`) mit `@param`, `@returns` und `[[label]]`-Querverweisen
- **Fehlertoleranz beim Tippen:** Nicht geschlossene einzeilige Strings enden sauber am Zeilenende (`yypushback`), sodass nachfolgende Zeilen und Einrückungsebenen niemals falsch eingefärbt werden.
- **VS Code & Neovim:** Verbinden sich direkt mit dem KAGAYAKI **LSP-3.17-Server** (`de.swfdtf.lsp.VJavaLanguageServer --stdio`) für inkrementelle CST-Diagnosen (`VJavaSyntaxTree`) und `textDocument/semanticTokens`, mit sauberem Fallback auf TextMate bzw. Tree-sitter.

### 2. AST-basiertes Sub-Highlighting in Strings (`VJavaStringAnnotator`)
Verwendet die Engine-eigenen Parser (`DialogueMarkupParser`, `DialogueBeatTokenizer`, `CodexLinkTokenizer`, `ModalLexer`):
- Verschachtelte `[expr]`-Interpolationen (inkl. Strings und Indexzugriffen wie `[items[0]]`)
- Inline-Text-Tags (`{b}…{/b}`, `{color=#58a6ff}`, `{w=0.5}`, …) mit **lokalisierten Warnungen** bei ungeschlossenen/unerwarteten Tags in Dialog- und UI-Texten
- Regie-Cues (`[beat 400ms]`, `[breath]`, `[overlap +150ms]`, `[cut]`)
- Codex- & Beweis-Hyperlinks (`[[codex:id|Text]]`, `[[ev:id]]`)
- ICU-MessageFormat (`{n, plural, =0 {…} one {…} other {#}}`)
- Präfix-Strings ohne Fehlalarme: `r"…"`, `regex"…"`, `path"…"`, `color"#…"`, `"""…"""`-Heredocs

### 3. Eingebettete Sprachen (Java 21 & GLSL)
- **IntelliJ (`VJavaJavaInjector` + `VJavaJavaBlockElement`):** Injiziert **Java 21** nativ in `@->{ … }<<`-Blöcke (inkl. 1- und 2-zeiliger `:: Beschreibung @->{`-Header und führender `import`-Anweisungen). KAGAYAKI-Bindings (`state`, `persistent`, `engine`, `scene`) werden automatisch aus dem Klassenpfad oder per Fallback-Interface bereitgestellt.
- **VS Code & Tree-sitter:** Saubere Sub-Scopes (`meta.embedded.block.java.vjava` → `source.java`, `/*glsl*/` / `#version` → `source.glsl`).

### 4. Ergonomie, Barrierefreiheit (WCAG 2.2 AA) & Editor-Komfort
- Alle mitgelieferten Paletten (`VJavaDefault.xml`, `VJavaDarcula.xml`, `kagayaki-dark.json`, `kagayaki-light.json`) erfüllen durchgehend **WCAG 2.2 AA (Kontrast >= 4,5:1)** und setzen zusätzlich auf typografische Signale (Fett, Kursiv, Unterstreichung für mutierbare Variablen, Durchstreichung für `deprecated`), um Rot-Grün-Fehlsichtigkeit zu vermeiden.
- **IntelliJ-Extras:** Code-Folding (`VJavaFoldingBuilder`), Klammer-Matching (`VJavaPairedBraceMatcher`), Zeilenkommentare (`Cmd+/` / `Ctrl+/`), Inline-Farbvorschau & Color-Picker für Hex-Farben (`VJavaColorProvider`), Formatierung (`vjfmt`), Go to Symbol, Find Usages, Dialogvorschau, Story-Graph & XDebugger/DAP.

---

## IDE direkt starten

### IntelliJ IDEA (Sandbox mit geladenem Plugin)

```bash
# Aus dem KAGAYAKI-Root:
./gradlew -p plugin runIde

# Oder direkt mit einem Demo-Projekt (z. B. demo/project, 2d-dem oder 3d-dem) öffnen:
./gradlew -p plugin runIde -Pvjava.openProject=demo/project
```

### VS Code / Cursor direkt mit der Extension starten

```bash
# Einmalig entpacken und Extension-Host direkt mit Demo-Projekt starten:
./gradlew -p plugin prepareVsCodeDev
code --extensionDevelopmentPath=/Users/swfd/IdeaProjects/KAGAYAKI/plugin/build/vscode-dev /Users/swfd/IdeaProjects/KAGAYAKI/demo/project
```

> Alle Details zur festen Installation (`.zip` / `.vsix`), Neovim-Einrichtung, Architektur, ToolWindows und Debugging stehen im Ordner **[docs/](docs/INDEX.md)**.

---

## Dokumentation (`docs/`)

| Datei | Inhalt |
| :--- | :--- |
| [docs/INDEX.md](docs/INDEX.md) | Übersicht & Feature-Matrix über alle unterstützten IDEs |
| [docs/SCHNELLSTART_UND_RUN_IDE.md](docs/SCHNELLSTART_UND_RUN_IDE.md) | Direkter Start (`runIde`, `-Pvjava.openProject`), `.zip`/`.vsix`-Installation & Demo-Checkliste |
| [docs/ARCHITEKTUR_UND_HIGHLIGHTING.md](docs/ARCHITEKTUR_UND_HIGHLIGHTING.md) | JFlex-Fehlertoleranz, PSI/Stub-Index, Semantik-Scopes, String-AST & Java-21-Injection |
| [docs/WERKZEUGE_UND_DEBUGGING.md](docs/WERKZEUGE_UND_DEBUGGING.md) | Dialogvorschau, Story-Graph, Asset-Gutter, `vjfmt`, Inspektionen, Run/Debug & XDebugger |
| [docs/MULTI_IDE_HANDBUCH.md](docs/MULTI_IDE_HANDBUCH.md) | VS Code / Cursor, Neovim + Tree-sitter & TextMate-Bundle (`vjava.tmbundle`) |

---

## Bauen & Testen (aus `plugin/`)

```bash
# 1. IntelliJ IDEA Plugin bauen & Sandbox-IDE starten
./gradlew generateLexer buildPlugin
./gradlew runIde

# 2. Multi-IDE-Pakete bauen (VS Code .vsix, TextMate-Bundle, Tree-sitter + Neovim, vscode-dev)
./gradlew packageMultiIde

# 3. Plugin-Tests ausführen
./gradlew test
```

### Erzeugte Artefakte in `plugin/build/distributions/`

| Datei | Ziel-IDE / Editor | Installation |
| :--- | :--- | :--- |
| `vjava-plugin-1.1.0.zip` | IntelliJ IDEA / JetBrains IDEs (`>= 2024.3`) | *Settings → Plugins → ⚙ → Install Plugin from Disk…* |
| `vjava-vscode-1.1.0.vsix` | VS Code, Cursor, VSCodium (`>= 1.85`) | `code --install-extension vjava-vscode-1.1.0.vsix` oder *Extensions → Install from VSIX…* |
| `vjava-textmate-bundle-1.1.0.zip` | Sublime Text, Eclipse TM4E, JetBrains Fleet/CLion/PyCharm, `bat` | Entpacken und als TextMate-Bundle einbinden |
| `vjava-neovim-treesitter-1.1.0.zip` | Neovim `>= 0.10` + Tree-sitter | `neovim-vjava` in `runtimepath` aufnehmen, `require("kagayaki_vjava").setup()` |
