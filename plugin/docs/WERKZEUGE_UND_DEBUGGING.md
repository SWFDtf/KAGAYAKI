# Werkzeuge, Navigation & Debugging in IntelliJ IDEA

Neben dem Syntax-Highlighting integriert das Plugin den KAGAYAKI-Workflow tief in IntelliJ IDEA.

---

## 1. Navigation, Struktur & Refactoring

- **Go to Symbol (`Cmd+Alt+O` / `Ctrl+Alt+Shift+N`):** Durchsucht den persistenten Stub-Index (`VJavaDeclarationIndex`) nach `label`, `screen`, `transform`, `define`, `default`, `image`, `layeredimage`, `object3d`, `room3d`, `def`/`fn`, `record`, `enum`, `trait`, `type`, `macro`, `theme`, `music_graph`, `input_set`.
- **Find Usages & Go to Declaration (`Cmd+B` / `Cmd+Klick`):** Verknüpft `jump`/`call`/`->`-Referenzen auf Labels, `show`/`scene`/`hide`-Ziele auf Image-/3D-Tags, `use`/`ShowMenu` auf Screens sowie `at <transform>` auf Transforms (`VJavaReferenceContributor`, `VJavaFindUsagesProvider`, `VJavaImageReferencesSearch`).
- **Structure View (`Cmd+7` / `Alt+7`) & Breadcrumbs:** Zeigt die hierarchische Gliederung von Labels, Menüs, Screens, Transforms und Typed-Core-Deklarationen (`VJavaStructureViewFactory`, `VJavaBreadcrumbsProvider`).
- **Editor-Komfort:**
  - Zeilenkommentare toggeln (`Cmd+/` / `Ctrl+/` via `VJavaCommenter`)
  - Klammer-Paar-Highlighting für `()`, `[]`, `{}`, `@->{ … }<<` (`VJavaPairedBraceMatcher`)
  - Code-Folding für Blöcke und Java-Blöcke (`VJavaFoldingBuilder`)
  - Inline-Farbkästchen & Color-Picker für Hex-Literale (`VJavaColorProvider`)

---

## 2. Formatierung (`vjfmt`) & Code-Style

- **Reformat Code (`Cmd+Alt+L` / `Ctrl+Alt+L`):** Ruft über `VJavaFormattingModelBuilder` und `VJavaFormatPostProcessor` direkt den Engine-Formatter `de.swfdtf.tools.VJavaFormatter` auf.
- **Konfiguration:**
  - Projektweit über `.vjavafmt.toml` im Projektverzeichnis
  - Oder IDE-weit unter *Settings → Editor → Code Style → vjava* (`VJavaCodeStyleSettingsProvider`, Gruppe `vjfmt`: `Line width`, `Indent`, `Brace on next line`, `Wrap dialogue lines`, `Maximum blank lines` sowie `Use these settings instead of .vjavafmt.toml`).

---

## 3. Statische Inspektionen & Quick-Fixes

Drei eingebaute Inspektionen (Gruppe `vjava`, standardmäßig aktiv als `WARNING`):

| Inspektion | Klasse | Beschreibung & Quick-Fix |
| :--- | :--- | :--- |
| **Unused variable** | `VJavaUnusedVariableInspection` | Erkennt definierte, aber nie gelesene Variablen; Quick-Fix `VJavaRemoveDeclarationFix` entfernt die Deklaration sicher. |
| **Unreachable label** | `VJavaUnreachableLabelInspection` | Warnt bei Labels (außer Einstiegspunkten wie `start`), die weder per `jump`/`call`/`->` noch über `Jump()`/`Call()` angesprungen werden. |
| **Deprecated usage** | `VJavaDeprecatedUsageInspection` | Warnt bei Verwendungen von Symbolen, die mit `# @deprecated` oder `/// @deprecated` markiert sind. |

---

## 4. Visuelle & Audio-Tools für Visual Novels

### Live-Dialogvorschau (`vjava Preview`)
- **ToolWindow:** Rechte Seitenleiste **`vjava Preview`** (`DialoguePreviewToolWindow`).
- Zeigt eine Live-Vorschau der ADV-Textbox für die Zeile unter dem Editor-Cursor — inklusive Sprechernamen, Sprecherfarbe und interpretierten Inline-Tags (`DialoguePreviewModel`, `DialoguePreviewPanel`). *(Hinweis: Es handelt sich um eine schnelle Swing-Annäherung der Textbox ohne OpenGL-Engine-Start.)*

### Story-Flow-Graph (`vjava Story Graph`)
- **ToolWindow:** Untere Leiste **`vjava Story Graph`** (`StoryGraphToolWindow`, `StoryGraphPanel`).
- Visualisiert alle `label`-Knoten des Projekts samt ausgehender `jump`- und `call`-Kanten zur schnellen Kontrolle von Story-Verzweigungen und Sackgassen.

### Asset-Gutter & Audio-Player (`AssetGutterIconProvider`)
- **Bilder (`.png`, `.jpg`, `.jpeg`, `.webp`):** Zeigt bei `image`-/`layeredimage`-Pfaden und String-Asset-Referenzen ein skalierbares Thumbnail-Gutter-Icon am linken Editorrand; ein Klick öffnet die Bilddatei.
- **Audio (`.wav`, `.ogg`):** Zeigt ein Play-Icon im Gutter (`AudioPreviewPlayer`).
  - `.wav`-Dateien werden direkt über Java-Sound abgespielt.
  - `.ogg`-Dateien nutzen das Engine-CLI `de.swfdtf.tools.AudioPreviewCli` (Voraussetzung: einmalig `./gradlew installDist` im KAGAYAKI-Root ausführen).

---

## 5. Run-Konfigurationen & XDebugger (`#5286`, `#5356`)

### Direktes Starten über Gutter oder Run-Konfiguration
- Neben `label`-Deklarationen erscheint ein Run-Icon (`KagayakiRunLineMarker`).
- `KagayakiRunConfiguration` unterstützt zwei Modi (`KagayakiRunConfiguration.Mode`):
  - **STANDALONE (`de.swfdtf.StandaloneMain`):** Startet direkt ins Spiel-Fenster — optional gezielt bei diesem Label dank Engine-Schalter `--start-label <label>`.
  - **STUDIO (`de.swfdtf.Main`):** Startet die Dual-Window-Studio-IDE.
- Da der Start auf der JVM erfolgt, lassen sich `@->{ … }<<`-Java-Blöcke mit dem normalen Java-Debugger untersuchen.

### vJava XDebugger über DAP (`VJavaDebugProcess`)
- **Konfigurationstyp:** `VJavaDebugConfigurationType` + `VJavaDebugRunner` + `VJavaLineBreakpointType`.
- Setze Breakpoints direkt links im `.vjava`-Gutter und starte die **vJava Debug**-Konfiguration.
- Die IDE kommuniziert per `DapClient` über `--stdio` mit `de.swfdtf.lsp.VJavaDebugAdapter`.
- **Headless-Hinweis:** Der Debug-Adapter führt das `.vjava`-Skript ohne Engine-Fenster aus; Dialoge laufen automatisch weiter und `menu`-Blöcke wählen deterministisch die erste Option, sodass du Logik, Verzweigungen, Variablen und Call-Stack gezielt inspizieren kannst.
