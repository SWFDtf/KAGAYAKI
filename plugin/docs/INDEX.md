# KAGAYAKI `vjava` Plugin — Dokumentation

Willkommen in der Dokumentation der **KAGAYAKI `vjava` IDE-Suite** (`plugin/`, Version `1.1.0`).
Das Plugin bietet vollständige Sprachunterstützung für `.vjava`-Skripte (`vJava 1.1`, Typisierte Kernsprache und 3D-Bühne) — sowohl als natives **IntelliJ-IDEA-Plugin** als auch als **Multi-IDE-Suite** für **VS Code / Cursor / VSCodium**, **Neovim (`>= 0.10`)** und **TextMate-Editoren**.

---

## Dokumentations-Übersicht

| Dokument | Zielgruppe & Inhalt |
| :--- | :--- |
| [SCHNELLSTART_UND_RUN_IDE.md](SCHNELLSTART_UND_RUN_IDE.md) | **Direkter Start:** IntelliJ-Sandbox (`./gradlew runIde`), Projektöffnung via `-Pvjava.openProject`, feste `.zip`-Installation, direkter VS-Code-Start (`.vsix` & `--extensionDevelopmentPath`) |
| [ARCHITEKTUR_UND_HIGHLIGHTING.md](ARCHITEKTUR_UND_HIGHLIGHTING.md) | **Technik & Tiefe:** JFlex-Lexer mit Fehlertoleranz, PSI & Stub-Index, Semantik-Matrix, AST-Rich-Text in Strings, Java-21-Injection (`@->{ … }<<`) und WCAG-2.2-AA-Farbschemata |
| [WERKZEUGE_UND_DEBUGGING.md](WERKZEUGE_UND_DEBUGGING.md) | **Produktivität:** Dialogvorschau (`vjava Preview`), `vjava Story Graph`, Asset-Gutter & Audio-Player, `vjfmt`-Formatierung, Inspektionen, Run/Debug & XDebugger |
| [MULTI_IDE_HANDBUCH.md](MULTI_IDE_HANDBUCH.md) | **Andere IDEs:** VS Code / Cursor / VSCodium (LSP 3.17 + DAP + TextMate-Fallback), Neovim (`Tree-sitter` + `vim.lsp.start`) und TextMate-Bundle (`vjava.tmbundle`) |

---

## Feature-Matrix nach IDE

| Funktion | IntelliJ IDEA (Plugin) | VS Code / Cursor (LSP + Extension) | Neovim `>= 0.10` (LSP + Tree-sitter) | TextMate-Editoren (Sublime, Fleet, TM4E) |
| :--- | :--- | :--- | :--- | :--- |
| **Syntax-Highlighting** | JFlex-Lexer + PSI-Struktur | TextMate + LSP Semantic Tokens | Tree-sitter Queries + LSP Semantic Tokens | TextMate-Grammatik (`vjava.tmLanguage.json`) |
| **Semantische Unterscheidung** (Labels, Sprecher, `const` vs. `var`, `@deprecated`) | Vollständig (`VJavaSemanticAnnotator`) | Vollständig über `VJavaLanguageServer` | Vollständig über `VJavaLanguageServer` | Heuristisch über Scopes |
| **String-Sub-Highlighting** (`[expr]`, `{b}`, `[beat]`, `[[codex:...]]`, ICU) | AST-basiert (`DialogueMarkupParser` u. a.) + unbalancierte-Tag-Diagnose | TextMate-Sub-Scopes + LSP-CST-Diagnosen | Tree-sitter + LSP-CST-Diagnosen | TextMate-Sub-Scopes |
| **Java 21 in `@->{ … }<<`** | Echte Java-21-Language-Injection (`VJavaJavaInjector`) mit Completion & KAGAYAKI-Bindings | Embedded Scope (`source.java`) | Tree-sitter Injection (`@injection.language "java"`) | Embedded Scope (`source.java`) |
| **GLSL in Shader-/Heredoc-Blöcken** | Multi-Line-Heredocs & Delimiter | Embedded Scope (`source.glsl`) | Tree-sitter Injection (`@injection.language "glsl"`) | Embedded Scope (`source.glsl`) |
| **Diagnosen, Hover, Go-to-Def, Rename** | Nativ über Stub-Index (`VJavaDeclarationIndex`) & PSI | Über `de.swfdtf.lsp.VJavaLanguageServer --stdio` | Über `de.swfdtf.lsp.VJavaLanguageServer --stdio` | — |
| **Code-Formatierung (`vjfmt`)** | *Reformat Code* (`VJavaFormattingModelBuilder`) | *Format Document* (LSP `textDocument/formatting`) | `vim.lsp.buf.format()` | — |
| **Dialogvorschau, Story-Graph, Asset-Gutter** | Integrierte ToolWindows & Gutter-Icons | — (CLI/Studio-Start möglich) | — | — |
| **Debugging (Breakpoints, Step)** | XDebugger + DAP (`VJavaDebugProcess`) | DAP (`VJavaDebugAdapter --stdio`) | `nvim-dap` (via `VJavaDebugAdapter`) | — |
| **WCAG-2.2-AA-Farbschemata** | `VJavaDefault.xml`, `VJavaDarcula.xml` | `KAGAYAKI Dark Slate`, `KAGAYAKI Light` | Standard-Highlight-Groups / Theme | Theme-abhängig |

---

## Verwandte Dokumente im Repository

- Einstieg in das Plugin-Verzeichnis: [../README.md](../README.md)
- Entwickler-Kontext für KI-Agenten & Contributors: [../AGENT_CONTEXT.md](../AGENT_CONTEXT.md)
- KAGAYAKI vJava-Sprachreferenz: [../../docs/sprachreferenz.md](../../docs/sprachreferenz.md)
- Formale vJava-Spezifikation: [../../docs/VJAVA_SPEZIFIKATION.md](../../docs/VJAVA_SPEZIFIKATION.md)
