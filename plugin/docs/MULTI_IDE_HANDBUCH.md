# Multi-IDE-Handbuch (VS Code, Neovim, TextMate & Fleet)

Nicht jeder arbeitet in IntelliJ IDEA. Deshalb bündelt das Verzeichnis `plugin/multi-ide/` eine abgestimmte **Multi-IDE-Suite**, die auf demselben Engine-LSP/DAP-Kern aufsetzt — mit sauberer Degradation auf statische Grammatiken, falls Java 21 oder der Engine-Klassenpfad gerade nicht verfügbar sind.

---

## 1. Gemeinsame Grundlagen: LSP & DAP der Engine

| Komponente | Main-Klasse | Protokoll | Aufgaben |
| :--- | :--- | :--- | :--- |
| **Language Server** | `de.swfdtf.lsp.VJavaLanguageServer --stdio` | LSP 3.17 | Inkrementelle CST-Diagnosen (`VJavaSyntaxTree`), Semantic Tokens (`label`, `character`, `asset`, `mutable`, `deprecated`), Hover, Go-to-Definition, Find References, Completion & `vjfmt`-Formatierung |
| **Debug Adapter** | `de.swfdtf.lsp.VJavaDebugAdapter --stdio` | DAP | Line-Breakpoints, Step/Continue, Call-Stack & Variablen-Inspektion |

### Engine-Klassenpfad vorbereiten (einmalig im KAGAYAKI-Root)

```bash
./gradlew compileJava processResources installDist
```

Damit liegen alle Klassen unter `build/classes/java/main`, Ressourcen unter `build/resources/main` und Abhängigkeiten unter `build/install/KAGAYAKI/lib/*` bereit und werden von VS Code und Neovim **automatisch erkannt**.

---

## 2. Visual Studio Code / Cursor / VSCodium (`>= 1.85`)

### Artefakte & Quellen
- Quelle: `plugin/multi-ide/vscode/` (`package.json`, `extension.js`, `language-configuration.json`, `themes/`, `snippets/`)
- Gebautes Paket: `plugin/build/distributions/vjava-vscode-1.1.0.vsix`
- Entpacktes Dev-Verzeichnis: `plugin/build/vscode-dev/` (via `./gradlew -p plugin prepareVsCodeDev`)

### Installation oder Direktstart

```bash
# Bauen & dauerhaft installieren:
./gradlew -p plugin packageMultiIde
code --install-extension plugin/build/distributions/vjava-vscode-1.1.0.vsix

# Oder ohne Installation direkt starten:
./gradlew -p plugin prepareVsCodeDev
code --extensionDevelopmentPath=/Users/swfd/IdeaProjects/KAGAYAKI/plugin/build/vscode-dev /Users/swfd/IdeaProjects/KAGAYAKI/demo/project
```

### Enthaltene Funktionen
- **Zero-Dependency-Bridge (`extension.js`):** Startet ohne externe `npm`-Abhängigkeiten direkt den KAGAYAKI LSP-3.17- und DAP-Server per `child_process`.
- **Fallback-Schutz:** Ist kein Engine-Klassenpfad vorhanden (oder `vjava.lsp.enabled = false`), wechselt die Extension geräuschlos in den **TextMate-Modus** (`$(sparkle) vJava (TextMate)` in der Statusleiste).
- **Eingebettete Sprachen:** `meta.embedded.block.java.vjava` delegiert an `java`, `meta.embedded.glsl.vjava` an `glsl`.
- **WCAG-2.2-AA-Themes:**
  - *KAGAYAKI Dark Slate* (`themes/kagayaki-dark.json`)
  - *KAGAYAKI Light* (`themes/kagayaki-light.json`)
- **Snippets (`snippets/vjava.code-snippets`):** Vorlagen für `label`, `menu`, `screen`, `transform`, `@->{ … }<<`, `object3d`, `room3d`, `def`/`record`.
- **Debugger (`"type": "vjava"`):** Beispiel für `.vscode/launch.json`:
  ```json
  {
    "version": "0.2.0",
    "configurations": [
      {
        "type": "vjava",
        "request": "launch",
        "name": "KAGAYAKI vJava Debug",
        "program": "${workspaceFolder}/main.vjava",
        "startLabel": "start"
      }
    ]
  }
  ```

### Einstellungen in `settings.json`

| Schlüssel | Standard | Bedeutung |
| :--- | :--- | :--- |
| `vjava.lsp.enabled` | `true` | Aktiviert `de.swfdtf.lsp.VJavaLanguageServer` (bei `false` reines TextMate-Highlighting) |
| `vjava.javaPath` | `"java"` | Pfad zur Java-21-Executable für LSP & DAP |
| `vjava.engineClasspath` | `""` | Optionaler manueller Klassenpfad (überschreibt die automatische Workspace-Erkennung) |

---

## 3. Neovim (`>= 0.10`) + Tree-sitter

### Artefakte & Quellen
- Tree-sitter-Grammatik & Queries: `plugin/multi-ide/tree-sitter/` (`grammar.js`, `queries/highlights.scm`, `queries/folds.scm`, `queries/injections.scm`, `queries/indents.scm`)
- Neovim-Plugin: `plugin/multi-ide/neovim/` (`ftdetect/vjava.vim`, `lua/kagayaki_vjava/init.lua`)
- Gebautes Paket: `plugin/build/distributions/vjava-neovim-treesitter-1.1.0.zip`

### Einrichtung in `init.lua`

Entpacke `vjava-neovim-treesitter-1.1.0.zip` (oder verweise direkt auf `plugin/multi-ide/neovim` im Repo) und registriere das Plugin:

```lua
vim.opt.runtimepath:append("/Users/swfd/IdeaProjects/KAGAYAKI/plugin/multi-ide/neovim")

require("kagayaki_vjava").setup({
  java_path = "java",
  -- optional, wird im KAGAYAKI-Workspace automatisch erkannt:
  -- engine_classpath = "/pfad/zu/build/classes/java/main:/pfad/zu/build/install/KAGAYAKI/lib/*"
})
```

### Tree-sitter-Queries aktivieren
Kopiere oder verlinke die `.scm`-Dateien aus `plugin/multi-ide/tree-sitter/queries/` in deinen Neovim-`queries/vjava/`-Ordner (`highlights.scm`, `folds.scm`, `injections.scm`, `indents.scm`) und generiere den Parser aus `grammar.js` mit `tree-sitter generate`. `injections.scm` aktiviert automatisch Java-Highlighting innerhalb von `@->{ … }<<` sowie GLSL in Shader-Blöcken.

---

## 4. Universelles TextMate-Bundle (`vjava.tmbundle`)

Für alle Editoren mit TextMate-Unterstützung — u. a. **Sublime Text**, **Eclipse (TM4E)**, **JetBrains Fleet / PyCharm / CLion / WebStorm** und **`bat`**:

- Quelle: `plugin/multi-ide/shared/vjava.tmLanguage.json` + `plugin/multi-ide/textmate/`
- Gebautes Paket: `plugin/build/distributions/vjava-textmate-bundle-1.1.0.zip`

### Einbindung nach Editor
- **JetBrains Fleet / CLion / PyCharm / WebStorm:** Archiv entpacken → *Settings → Editor → TextMate Bundles → `+` → Verzeichnis `vjava.tmbundle` auswählen*.
- **Sublime Text:** `vjava.tmbundle` entpacken und in den Sublime-`Packages/`-Ordner kopieren.
- **`bat` (Terminal-Pager):** `vjava.tmLanguage.json` in `$(bat --config-dir)/syntaxes/` ablegen und `bat cache --build` ausführen.
