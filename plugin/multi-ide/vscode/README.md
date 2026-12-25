# KAGAYAKI vJava Language Support (VS Code / Cursor / VSCodium)

Offizielle Multi-IDE-Extension für die Skriptsprache **vJava (`.vjava`)** der **KAGAYAKI Visual-Novel- & 3D-Hybrid-Engine**.

## Features

- **Inkrementelles semantisches Highlighting über LSP (`VJavaLanguageServer`)**: unterscheidet Labels, Charaktere, Assets, veränderliche Variablen (`var` / `default`), Konstanten (`define` / `let`), Funktionen, Namespaces und `@deprecated`-Symbole.
- **Präzise TextMate-Grammatik (`vjava.tmLanguage.json`)** als sofortiger Zero-Dependency-Fallback:
  - Fehlerisolierte Single-Line-Strings (offene Anführungszeichen bluten nicht auf Folgezeilen aus)
  - `"""..."""` Heredocs sowie `r"..."`, `regex"..."`, `path"..."`, `color"#..."`
  - Rich-Text-Sub-Scopes: `[interpolation]`, `{b}...{/b}`, `[beat 400ms]`, `[[codex:id|Text]]`, `{n, plural, ...}`
  - Vollständige vJava 1.1, 3D-Bühne (`object3d`, `room3d`, `explore3d`, `@figure`) & Typisierte Kernsprache
- **Eingebettetes Java 21 & GLSL**: `@->{ ... }<<` schaltet nativ in `source.java`, inkl. `/*glsl*/` / `#version` für `source.glsl`.
- **WCAG 2.2 AA Themes**: *KAGAYAKI Dark Slate* und *KAGAYAKI Light* (Kontrast >= 4,5:1).
- **LSP & DAP Debugger**: Diagnostik, Hover, Go-to-Definition, Find References, Completion, Formatierung (`vjfmt`) und Step-/Step-Back-Debugging über `VJavaDebugAdapter`.

## Installation

```bash
code --install-extension vjava-vscode-1.1.0.vsix
```
