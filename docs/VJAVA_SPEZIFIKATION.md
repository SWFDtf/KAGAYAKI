# `.vjava` Sprach- und Projekt-Spezifikation (`vJava 1.1` / `KAGAYAKI v1.0.0`)

> **Implementierungsstand**: Dieses Dokument beschreibt die `.vjava`-Sprachkonstrukte (`75` ausführbare `VJavaAst.Statement`-Typen, vollständige Referenz in [sprachreferenz.md](sprachreferenz.md)), Projektscan-Regeln, Ausdrucks- und Bedingungsgrammatiken, die In-Memory-Java-21-Kompilierung, das 4-Tier-State-/Rollback-/Save-/Lokalisierungssystem, die Audio-, ATL-Animations-, Transitions-, Partikel-, Video-, TTS-, 2D-Motion-/A*- und 3D-Subsysteme (`RenderPipeline3D`), `LayeredImage`, das deklarative Dark-Slate-UI-Subsystem (`de.swfdtf.ui`) sowie die komplette Studio-/Tooling-/Packager-Pipeline (`de.swfdtf.tools`) sind im Folgenden nach Meilensteinen zusammengefasst. Spätere Erweiterungen (typisierte Kernsprache, weitere Deklarationsblöcke) stehen in [Abschnitt 11](#11-typisierte-kernsprache-vjavacoreparser) und [Abschnitt 12](#12-weitere-deklarationen-und-vorverarbeitung); dort ist auch vermerkt, was noch nicht an die Laufzeit angeschlossen ist:
> * **M1**: Projekt-Metadaten (`ProjectDescriptor` für `project.vjava.json`), Laufzeit-Konfiguration (`EngineConfig`) und Java-Skript-Fassade (`EngineAPI`, Binding `engine`).
> * **M2**: Komplette Inline-Rich-Text-Syntax inklusive Variableninterpolation, Flow-Control-Cues, Furigana, Inline-Bildern, Hyperlinks und Text-Animationstags (`TextTagParser`, `StyledTextLayout`, `TypewriterController`, `FontAtlas`, `FontManager`) sowie `CustomDisplayable`.
> * **M3**: Vollständiger Lexer (`VJavaLexer`), rekursiv-absteigender AST-Parser (`VJavaParser` / `VJavaAst`), rekursiver Projektscanner (`ProjectScanner`), In-Memory-Java-21-Compiler (`JavaBlockCompiler` / `VJavaExecutable`), Ausdrucks-Evaluator (`ConditionEvaluator`), nicht-blockierende Skript-Laufzeit (`ScriptRuntime`), Bühnensteuerung (`SceneController`, Binding `scene`) sowie State-Verträge (`StateStore` als `state`, `PersistentAccess` als `persistent`).
> * **M4**: Sitzungskoordinator (`ScriptSession`), deterministischer Rollback-/Roll-Forward-Speicher (`RevertableStateStore`, `RevertableMap`, `RevertableList`), 4-Tier-Persistenz (`SessionState`, `PersistentState`, `PreferencesState`), `HistoryLog`, atomares GZIP-JSON-Save/Load mit PNG-Thumbnails und `__vjavaClass`-Codec (`SaveManager`, `SaveSlotData`, `SaveValueCodec`), Meta-Progression (`AchievementManager`, `GalleryManager`, `EndingsManager`) sowie Live-Lokalisierung (`LocalizationManager`).
> * **M5**: OpenAL-/Virtual-Mixer-Audio-Engine (`AudioEngine`, `AudioChannel`, `AudioDecoder`, `AudioDsp`, `LipSyncAnalyzer`, `TextToSpeechService`), zeitgesteuerte ATL-Animationsausführung (`ATLTransform`, `AnimationEngine`), Dual-FBO-Transitions-Compositor (`Transition`, `TransitionManager`), 2D-Partikelsystem (`ParticleSystem`) sowie Video-Playback (`VideoPlayer`, `MovieSprite`).
> * **M6**: Mehrstufige Composite-Sprites (`LayeredImage` + `SceneController`-Anbindung), Dark-Slate-UI-Framework (`ThemePalette`, `Screen`, `ScreenManager`, Container, Widgets, `ScreenAstBuilder` für `screen`-ASTs), 3 Dialog-Modi (`AdvDialogueScreen`, `NvlDialogueScreen`, `BubbleDialogueScreen` inkl. `Shift+B`-Editor) sowie alle eingebauten System-, Meta- und Toast-Screens.
> * **M7**: Starterprojekt-Generator (`ProjectTemplateGenerator`, `--create-template`), statischer Validator (`VJavaLinter`), `.vpak`-Archiver (`VpakArchiver`), Standalone-Exporter (`StandaloneBuilder`), Live-Regie-Overlay (`LiveDirectorOverlay` mit atomarem `show`-Write-Back), Entwickler-Inspektoren (`DeveloperInspectors`: Live-Reload, Style-Inspektor, Koordinaten-Picker, Live-Java-Konsole, Warp), Dual-Window-Studio (`StudioWindowController`) sowie Spiel-Laufzeitkoordinator (`GameRuntimeCoordinator` via `GameHost`).

---

## 1. Projekt-Dateisystemstruktur & `ProjectScanner`

Ein KAGAYAKI-Projekt besitzt folgende Struktur:

```text
mein_vn_projekt/
├── project.vjava.json        # Projekt-Metadaten (geladen über ProjectDescriptor, sonst Defaults)
├── main.vjava                # Beliebig im Projektordner platzierbar
├── kapitel_1/
│   └── szene_01.vjava        # Rekursiv gescannte *.vjava-Dateien in beliebiger Tiefe
├── assets/                   # Feste Asset-Verzeichnisse (rekursiv durch ProjectScanner indiziert)
│   ├── images/               # Hintergründe, Sprites, Layered-Parts, UI-9Slice
│   ├── audio/                # Musik, SFX, Voice-Over
│   ├── video/                # Cutscenes & animierte Hintergründe
│   └── fonts/                # TTF/OTF-Schriftarten
├── tl/                       # Übersetzungsdateien (.vjava translate) & tl/<lang>/-Assets (M4)
└── saves/                    # Spielstände (*.ksav), persistent.dat & preferences.json (M4)
```

### Regeln des `ProjectScanner`
* **Rekursive Skriptsuche**: Alle `*.vjava`-Dateien unter `projectRoot` werden rekursiv gefunden, unabhängig von der Verzeichnistiefe.
* **Ausgeschlossene Verzeichnisse (`ProjectScanner.SKIPPED_DIRECTORIES`)**: `.git`, `build`, `.gradle`, `saves`, `out`, `dist`.
* **Deterministische Reihenfolge**: Gefundene Dateien werden lexikografisch nach ihrem relativen Unix-Pfad (`/`-getrennt) sortiert geparst.
* **Duplikat-Semantik (Last-Wins)**: Doppelte Definitionen (`character`, `image`, `layeredimage`, `transform`, `label`, `screen`) erzeugen eine nicht-fatale Warnung in `ProjectAst.warnings()` (mit Datei- und Zeilenangabe) und werden deterministisch durch den späteren Eintrag überschrieben.
* **`project.vjava.json`**: Fehlt die Datei, erzeugt `ProjectScanner` automatisch `ProjectDescriptor.createDefault(ordnername)`.

### Verifizierte `project.vjava.json`-Felder (`ProjectDescriptor`)
| JSON-Feld | Typ | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `title` | `String` | `"Untitled KAGAYAKI Project"` | Projekt-Titel |
| `version` | `String` | `"1.0.0"` | Semantische Projektversion |
| `author` | `String` | `""` | Autor oder Studio-Name |
| `renderMode` | `String` | `"2D"` | Render-Modus (`"2D"` oder `"3D"`) |
| `logicalWidth` | `int` | `1920` | Logische Canvas-Breite |
| `logicalHeight` | `int` | `1080` | Logische Canvas-Höhe |
| `entryLabel` | `String` | `"start"` | Einstiegs-Label beim Spielstart |
| `defaultLanguage` | `String` | `"deutsch"` | Standard-Sprachkennung |
| `dialogueMode` | `String` | `"ADV"` | Standard-Dialogmodus (`"ADV"`, `"NVL"`, `"BUBBLE"`) |
| `windowTitle` | `String` | entspricht `title` | Fenstertitel-Override |
| `iconPath` | `String` | `""` | Relativer Pfad zum Fenster-Icon |
| `vpakEncryptionKey` | `String` | `""` | Optionaler AES-256-CTR-Schlüssel für verschlüsselte `.vpak`-Distributionen (`VpakArchiver`) |
| `accentColorHex` | `String` | `""` | Optionaler Projekt-Akzentfarbe-Hex-Override für `ThemePalette.resolveProjectAccentHex(...)` |
| `useCustomMainMenuScreen` | `boolean` | `false` | Schaltet überlappungsfrei zwischen Dark-Slate-`MainMenuScreen` (`false`) und projektspezifischem `.vjava`-Screen (`true`, `#0341`) |
| `customMainMenuScreenName` | `String` | `"template_main_menu"` | Name des `.vjava`-Hauptmenü-Screens (Fallback auf `"main_menu"`, wenn `useCustomMainMenuScreen = true`) |

---

## 2. Lexikalische Regeln & Einrückung (`VJavaLexer`)

`.vjava`-Dateien kombinieren zwei klar getrennte Syntaxebenen:

### 2.1 Zeilen-, Kommentar- & Einrückungsregeln (VN-Skriptebene)
* **Kodierung & Zeilenenden**: UTF-8 (ein optionales UTF-8-BOM `\uFEFF` wird entfernt); `\r\n` und `\r` werden zu `\n` normalisiert.
* **Einrückung (`INDENT` / `DEDENT`)**:
  * Blöcke nach `:` werden über konsistente Einrückung strukturiert (Konvention: **4 Leerzeichen**; ein Tabulator `\t` zählt als `4` Spalten).
  * Ein `VJavaLexer` verwaltet einen Einrückungs-Stack (Start bei `0`). Jede tiefere Einrückung erzeugt `INDENT`, jedes Zurückspringen erzeugt ein oder mehrere `DEDENT`-Tokens bis zur passenden Stack-Tiefe.
  * Passt ein Zurückspringen auf keine vorherige Einrückungsebene, wird sofort `VJavaParseException` mit Quelldatei und Zeilennummer geworfen.
  * Leerzeilen und reine Kommentarzeilen beeinflussen den Einrückungs-Stack nicht.
* **Kommentare (außerhalb von `@->{ ... }<<`)**:
  * Sowohl `# ...` als auch `// ...` leiten Zeilen- bzw. Endkommentare außerhalb von Anführungszeichen (`"..."`, `'...'`) ein.
  * `#`-Kommentare unmittelbar vor Einträgen in `translate`-Blöcken werden vom Lexer mitgeführt, sodass `VJavaParser` den Originaltext automatisch aus `# "..."` bzw. `# speaker "..."` extrahieren kann.
* **Geschweifte Klammern `{ ... }`**: Auf VN-Skriptebene existieren **keine** `{}`-Codeblöcke; `{ ... }` innerhalb von Dialog-Strings sind ausschließlich Inline-Rich-Text-Tags (siehe Abschnitt 6).

### 2.2 Native Java-Ebene (`:: Kode für VN ... @->{ ... }<<`)
* Eingebettete Java-21-Blöcke werden mit `@->{` geöffnet und mit `}<<` geschlossen:
  * **Einzeilig**: `@->{ state.set("punkte", 10); }<<` oder `:: Punkte setzen @->{ state.set("punkte", 10); }<<`
  * **Mehrzeilig mit Einzeilen-Header**:
<!-- verify: skip Fragment (#3240) -->
    ```vjava
    :: Kode für VN: Eigene Logik @->{
        state.set("besucht", true);
    }<<
    ```
  * **Zweizeiliger Header** (`::` auf der Zeile unmittelbar vor `@->{`):
<!-- verify: skip Fragment (#3240) -->
    ```vjava
    :: Kode für VN: Beschreibung
    @->{
        engine.logInfo("Hallo");
    }<<
    ```
* Das Präfix `::` (mit optionalem `Kode für VN:` / `Kode fuer VN:`) wird bereinigt und als `JavaBlockNode.description()` gespeichert.
* Innerhalb von `@->{ ... }<<` verfolgt `VJavaLexer` Java-Kommentare (`//`, `/* ... */`), String-Literale (`"..."`), Java-Textblöcke (`""" ... """`) und Zeichenliterale (`'...'`), sodass geschweifte Klammern `{ ... }` und selbst die Zeichenfolge `}<<` innerhalb von Strings oder Kommentaren den Block nicht vorzeitig schließen.
* Nach `}<<` sind auf derselben Zeile nur noch Leerzeichen oder Kommentare (`//`, `#`) zulässig; alles andere wirft `VJavaParseException`. Ein fehlendes `}<<` vor Dateiende wirft ebenfalls `VJavaParseException`.

---

## 3. Top-Level-Deklarationen (`VJavaParser`)

Auf Einrückungstiefe `0` sind folgende Deklarationen gültig:

### 3.1 `define`, `default` & Top-Level-`$`
* **Charakterdefinition (`CharacterDef`)**:
<!-- verify: skip Fragment (#3240) -->
  ```vjava
  define lena = Character("Lena", color="#58a6ff", outline_color="#000000", image="lena", voice_tag="lena", textbox="modern", voice_bleep="assets/audio/bleep.ogg")
  define narrator = Character(None)
  ```
  * Erstes Positionsargument ist der Anzeigename (`None` oder `null` erzeugt einen leeren Anzeigenamen).
  * Unterstützte benannte Felder: `name`, `color` / `who_color`, `outline_color` / `who_outline_color`, `image`, `voice_tag`, `textbox`, `voice_bleep` sowie beliebige Zusatz-Properties in `CharacterDef.properties()`.
* **Konstanten / globale `define`-Werte**: `define max_punkte = 100` (wird als `SetVarStatement(..., isDefaultOnly=false)` gespeichert und vor Spielstart über `ConditionEvaluator` ausgewertet).
* **Standardvariablen (`default`)**: `default punkte = 0` — setzt die Variable bei Spielstart nur, falls `state.has(varName)` noch `false` ist (`isDefaultOnly=true`).
* **Top-Level-Zuweisung (`$`)**: `$ debug_modus = true` (unterstützt `=`, `+=`, `-=`, `*=`, `/=`).

### 3.2 `image`
<!-- verify: skip Fragment (#3240) -->
```vjava
image bg_akademie = "assets/images/bg/akademie.png"
image lena happy winter = "assets/images/char/lena_happy_winter.png"
```
* Das erste Wort nach `image` ist `tag`, alle weiteren Wörter vor `=` sind `attributes`. Der zusammengesetzte Schlüssel (`ImageDef.fullKey()`) wird automatisch bei `SceneController.registerImageDefinition(...)` registriert.

### 3.3 `layeredimage` (`LayeredImage` & `SceneController`, M6)
<!-- verify: skip Fragment (#3240) -->
```vjava
layeredimage lena:
    always "assets/images/char/lena_base.png"
    group gesicht:
        attribute neutral default "assets/images/char/lena_neutral.png"
        attribute happy if stimmung > 0:
            "assets/images/char/lena_happy.png"
    if hat_brille:
        "assets/images/char/lena_brille.png"
    elif stimmung < 0:
        "assets/images/char/lena_traurig.png"
    else:
        "assets/images/char/lena_normal.png"
```
* **Syntax**: `always` akzeptiert einen direkten Pfad/Ausdruck oder einen eingerückten Block (`always:`). `group <name>:` enthält `attribute <name> [default] [if <cond>] ["<asset>" | : "<asset>"]`-Einträge; `if`/`elif`/`else` steuern bedingte Overlay-Ebenen.
* **Laufzeitsemantik (`LayeredImage`, `SceneController`, `ScriptRuntime`)**:
  * `ScriptRuntime` registriert beim Start alle `LayeredImageDef`s über `SceneController.registerLayeredImage(...)` und verknüpft `StateStore`/`PersistentAccess` via `SceneController.setStateContext(...)`.
  * Bei `show <tag> [attrs...]` erzeugt oder aktualisiert `SceneController` einen `SpriteNode` mit `LayeredImage` (`CustomDisplayable`).
  * Attributwechsel innerhalb einer `group` lösen einen glatten `0.20s`-Crossfade (`LayeredImage.DEFAULT_CROSSFADE_DURATION_SECONDS`) zwischen vorheriger und neuer Ebene aus (`SceneController.update(dt)` / `LayeredImage.update(dt)`).
  * Über `LayeredImage.bindLipSync(LipSyncAnalyzer)` bzw. `applyMouthShape(MouthShape)` steuert der Voice-RMS-Analysator automatisch die Gruppe `mouth` (`closed`, `half`/`half_open`, `open`).

### 3.4 `transform` (ATL-Transformationsblöcke, `ATLTransform` & `AnimationEngine`)
<!-- verify: skip Fragment (#3240) -->
```vjava
transform center_zoom:
    xalign 0.5 yalign 1.0
    zoom 1.0 alpha 0.0
    easein 0.5 zoom 1.1 alpha 1.0
    pause 0.2
    parallel:
        linear 1.0 rotate 5.0
    repeat
```
* **Unterstützte ATL-Schritte (`VJavaAst.AtlStep` / `ATLTransform`)**:
  * **Property-Set (`set`)**: `xpos`, `ypos`, `pos` (`(x, y)`), `xanchor`, `yanchor`, `anchor`, `xalign`, `yalign`, `align` (inkl. `none`/`null`), `zoom`, `xzoom`, `yzoom`, `rotate`, `alpha`, `blur`, `parallax_x`/`parallaxX`, `parallax_y`/`parallaxY`, `crop` (`(x, y, w, h)` oder `none`), sowie `matrixcolor` (Syntax `key val`, `key=val`, inkl. einfacher Rechenausdrücke im Parser).
  * **`matrixcolor`-Ausdrücke (`ATLTransform.parseColorMatrix`)**: `identity()`/`IdentityMatrix`, `brightness(b)`/`BrightnessMatrix`, `contrast(c)`/`ContrastMatrix`, `saturation(s)`/`SaturationMatrix`, `hue(deg)`/`hueRotate(deg)`/`HueMatrix`, `opacity(a)`/`OpacityMatrix`, `invert([t])`/`InvertMatrix`, `tint(r, g, b[, a])` / `tint("#hex")`/`TintMatrix` sowie verkettete `*`-Matrixprodukte.
  * **Warper-Interpolation (`interpolate`)**: `linear`, `ease`, `easein`/`ease_in`, `easeout`/`ease_out`, `easeinout`/`ease_in_out`, `smoothstep`, `ease_back`/`easeback`, sowie `cubic_bezier(p1x, p1y, p2x, p2y)` jeweils mit Dauer in Sekunden sowie optionalen Inline-Properties oder eingerücktem `:`-Block; alternativ `warp <warperExpr> <duration> [props]`.
  * **Steuerung & Container**: `pause <seconds>`, `repeat [count|infinite|forever]` (`<= 0` = endlos), `pass`, `parallel:` (alle Zweige gleichzeitig), `block:`, `choice:` (zufällige Auswahl eines Zweigs), `contains:`, `on <event>:`.
* **Ausführung zur Laufzeit**: `ATLTransform.fromAst(transformDef)` überführt beliebige `VJavaAst.TransformDef`-/`AtlStep`-Bäume in zeitgesteuerte Timelines auf `Transform2D`, die über `AnimationEngine.play(id, sceneNode, atl)` pro Frame (`update(dt)`) aktualisiert werden können. `ScriptRuntime` wendet numerische ATL-Schritte beim `show`/`transform`-Aufruf zusätzlich unmittelbar auf die registrierten/initialen `Transform2D`-Werte an.

### 3.5 `screen` (Deklarative UI-Screens & `ScreenAstBuilder`, M6)
<!-- verify: skip Fragment (#3240) -->
```vjava
screen status_hud(titel):
    modal false
    zorder 250
    frame xpos 40 ypos 40:
        vbox spacing 8:
            text "[titel]" size 28
            bar value VariableValue("hp", 100)
            slider value VariableValue("sfx_level", 1.0)
            textbutton "Schließen" action "hide_screen"
    key K_ESCAPE action "Return()"
    timer 2.0 repeat true action "Refresh()"
```
* Kopfzeile: `screen <name>:` oder `screen <name>(param1, param2):`.
* Direktiven auf oberster Screen-Ebene: `modal true|false`, `zorder <int>` (Standard `SceneLayer.Z_SCREENS = 200`).
* **Parser-Schlüsselwörter (`VJavaParser`)**: `vbox`, `hbox`, `grid` (inkl. `grid <cols> <rows>`), `fixed`, `frame`, `window`, `viewport`, `vpgrid`, `textbutton`, `imagebutton`, `text`, `label`, `bar`, `vbar`, `slider`, `input`, `hotspot`, `hotbar`, `imagemap`, `draggroup`, `drag`, `key`, `timer`, `custom`, `add`, `null`, `button`, `side`, `mousearea`, `use`, `on`, `if`, `elif`, `else`, `for` sowie `@->{ ... }<<` (`keyword="java_block"`).
* **AST-Instanziierung über `ScreenAstBuilder.build(ScreenDef, ScriptRuntime, Consumer<String>)`**:
  * **Container-Mapping**: `vbox` → `VBox` (`spacing`, `fill_width`, `xalign=0.5`), `hbox` → `HBox` (`spacing`, `yalign=0.5`), `grid` → `Grid` (`cols`/`rows` oder `primaryArg`, `spacing`/`xspacing`/`yspacing`), `fixed` → `Fixed` (unterstützt `xpos`/`ypos` und `xalign`/`yalign`), `frame` → `Frame`, `window` → `WindowBox`, `viewport` → `Viewport` (`scrollbars`, `yinitial`), `vpgrid` → `VpGrid` (`cols`, `cell_width`/`xsize`, `cell_height`/`ysize`, `spacing`/`xspacing`/`yspacing`), `imagemap` → `Imagemap` (`ground`, `hover`), `draggroup` → `DragGroup`.
  * **Widget-Mapping**: `text`/`label` → `TextWidget` (mit `[var]`-Interpolation, `size`, `color`, `drop_shadow`, `cps`), `textbutton`/`button` → `TextButton` (`action`, `selected`, `size`), `imagebutton` → `ImageButton` (`auto` mit `%s` → `idle`/`hover`/`insensitive`, oder explizit `idle`/`hover`/`disabled`/`insensitive`, `action`), `bar` → `Bar`, `vbar` → `VBar`, `slider` → `Slider` (`min`, `range`, `step`), `input` → `TextInput` (`value=VariableInputValue("var")`, `default`, `length`, `allow`, `placeholder`, `action`), `hotspot` → `Hotspot` (`(x, y, w, h)`, `hovered_color`, `action`), `hotbar` → `Hotbar`, `drag` → `DragItem` (`drag_name`, `payload`, `draggable`, `droppable`/`drop_target`, `snappable`), `custom <Klassenname>` → `CustomDisplayableWidget` (Auflösung aus `CompiledProjectBlocks.findUserType` oder `Class.forName`).
  * **Kontrollfluss, Bindings & Properties**: `if`/`elif`/`else` werden über `ConditionEvaluator` ausgewertet; `key <KEY>` (z. B. `K_ESCAPE`, `ESCAPE`, `RETURN`, `SPACE`, `A`–`Z`) registriert `Screen.KeyBinding`; `timer <sec>` (`repeat`, `action`) registriert `Screen.ScreenTimer`; `VariableValue("var", max)` und `VariableInputValue("var")` lesen/schreiben direkt nach `StateStore`. Gemeinsame Properties auf allen Knoten: `id`, `xsize`/`width`, `ysize`/`height`, `padding`/`xpadding`/`ypadding`, `background` (`#...`), `border_color`, `border_thickness`, `corner_radius`, `alpha`, `sensitive`/`enabled`.

### 3.6 `translate` (Lokalisierungsblöcke & M4-Laufzeitauflösung)
<!-- verify: skip Fragment (#3240) -->
```vjava
translate deutsch kapitel_1_01:
    # lena "Good morning!"
    lena "Guten Morgen!"

    old "Start Game"
    new "Spiel starten"
```
* **Syntax & Parser (`VJavaParser`)**:
  * Kopfzeile: `translate <lang> <id>:`.
  * String-Paare `old "..."` gefolgt von `new "..."` (konventionsgemäß unter `translate <lang> strings:`).
  * Narrator-Einträge `"<übersetzt>"` (optional mit `# "<original>"` in der Kommentarzeile davor).
  * Sprecher-Einträge `<speaker> "<übersetzt>"` (optional mit `# <speaker> "<original>"` davor).
* **Laufzeitauflösung (`LocalizationManager` & `ScriptRuntime`, M4)**:
  * `LocalizationManager.indexProject(ProjectAst)` indiziert alle `TranslateBlock`-Einträge (case-insensitiv nach Sprachkennung) sowohl über `(language, id)` (sofern `id != "strings"`) als auch über `(language, originalText)`. Leere Übersetzungstexte (`""`, z. B. unausgefüllte Templates) werden übersprungen, sodass sauber auf den Originaltext zurückgefallen wird.
  * **Dialog-Übersetzung**: Bei Eintritt in `WAITING_DIALOGUE` (und beim Laden über `restoreSavedPosition`) fragt `ScriptRuntime` den angehängten oder über `EngineAPI` bezogenen `LocalizationManager.translateDialogue(...)` zunächst mit `<currentLabel>_<lineNumber>` und anschließend mit der kanonischen `lineId` (`<sourceFile>:<lineNumber>:<hash>`) bzw. dem Originaltext ab, **bevor** `[var]`-Platzhalter interpoliert werden.
  * **UI- & Menü-Übersetzung**: Menü-Captions, `MenuChoice`-Texte und `input`-Prompts werden analog über `LocalizationManager.translateUi(...)` aufgelöst.
  * **Live-Sprachwechsel & Asset-Overrides**: `LocalizationManager.setLanguage(lang)` schaltet die aktive Sprache zur Laufzeit ohne Neustart um (inkl. Listener-Benachrichtigung). `resolveLocalizedAsset(projectRoot, assetPath)` prüft automatisch `tl/<lang>/<assetPath>` sowie bei `assets/...`-Pfaden `tl/<lang>/<ohne-assets-prefix>`, bevor auf das Original-Asset zurückgefallen wird.
  * **Template-Extraktion**: `LocalizationManager.extractTranslationTemplate(project, targetLanguage)` scannt alle `LabelNode`s und `ScreenDef`s und erzeugt eine direkt von `VJavaParser` einlesbare `.vjava`-Übersetzungsvorlage (`translate <lang> <id>:` + `translate <lang> strings:`).

### 3.7 `label` & Top-Level-Java-Blöcke
* `label <name>:` (oder `label <name>(...):`) definiert ein ausführbares Skript-Label mit eingerücktem Statement-Block (`LabelNode`).
* Top-Level-`@->{ ... }<<`-Blöcke werden vor Eintritt in das Entry-Label einmalig beim `ScriptRuntime.start(...)` in Deklarationsreihenfolge ausgeführt (ideal für Klassen-, Record- und Hilfsmethoden-Definitionen).

---

## 4. Label-Statements & Laufzeitsemantik (`VJavaParser` & `ScriptRuntime`)

Innerhalb eines `label:`-Blocks (sowie verschachtelt in `if`/`elif`/`else` und `menu`-Auswahlblöcken) sind folgende Anweisungen verfügbar:

### 4.1 Dialog & Textfenster
| Syntax | AST-Typ / Bedeutung |
| :--- | :--- |
| `"<text>" [with <trans>]` | Narrator-Dialogzeile (`SayStatement` mit `speakerId = null`); wartet im Zustand `WAITING_DIALOGUE`. |
| `<speakerId> "<text>" [with <trans>]` | Charakter-Dialogzeile; löst `CharacterDef.displayName()` und `colorHex()` auf. |
| `nvl show` / `nvl hide` / `nvl clear` | Aktiviert/deaktiviert den kumulativen NVL-Puffer (`nvlMode`) bzw. leert `nvlLines`. |
| `window show` / `window hide` / `window auto` | Steuert das Dialogfenster-Verhalten (`ScriptRuntime.getWindowAction()` und `EngineAPI`-Property `"dialogueWindowAction"`). |

* Vor jeder Dialogzeile interpoliert `ScriptRuntime` `[var]`-Platzhalter über `TextTagParser.interpolateVariables` (Lookup in `state`, `persistent` und für `.`/`[`/`(`-Ausdrücke via `ConditionEvaluator`).
* Jede Zeile erhält eine deterministische `lineId` (`<sourceFile>:<lineNumber>:<hash>`). `DialoguePrompt.alreadyRead()` gibt an, ob die Zeile vor Anzeige bereits in `persistent.isLineRead(lineId)` markiert war; danach wird `persistent.markLineRead(lineId)` aufgerufen.
* **Präsentationsmodi (`de.swfdtf.ui`, M6)**: `AdvDialogueScreen` (klassische Bottom-Box `(140, 790, 1640, 250)` mit Bleeps, Auto/Skip, TTS und QuickMenu), `NvlDialogueScreen` (Vollbild-`Viewport` über `ScriptRuntime.getNvlLines()`) sowie `BubbleDialogueScreen` (dynamische Sprechblasen über dem Sprecher-Sprite inklusive `Shift+B`-Layout-Editor und `saves/bubble_layouts.json`).

### 4.2 Bühne, Sprites, Transitions & Pausen (`SceneController`, `Transition`, `TransitionManager`)
| Syntax | Verhalten |
| :--- | :--- |
| `scene <bgTag> [with <trans>]` | Leert `LAYER_MASTER`, setzt den Hintergrund auf `LAYER_BACKGROUND` (`1920×1080`) und löst optionale Transition aus. |
| `show <tag> [attrs...] [at <pos>] [with <trans>]` | Zeigt/aktualisiert ein Sprite auf `LAYER_MASTER`. Ist `tag` bereits sichtbar und wird kein `at <pos>` angegeben, bleibt Position/Transform erhalten; `at` und `with` dürfen in beliebiger Reihenfolge stehen. |
| `show <tag> ... :` + ATL-Block | Wie `show`, wendet zusätzlich Inline-ATL-Schritte auf das `Transform2D` des erzeugten `SpriteNode` an. |
| `hide <tag> [with <trans>]` | Entfernt das Sprite mit dem semantischen `tag` aus `LAYER_MASTER`. |
| `with <transitionExpr>` | Löst Transitionseffekte aus (setzt `EngineAPI`-Property `"lastTransition"`; `vpunch` und `hpunch` starten `ScreenShake.vpunch()` / `ScreenShake.hpunch()` am `SceneGraph`). |
| `pause` / `pause hard` | Pausiert im Zustand `PAUSING` bis `advance()`. |
| `pause <seconds>` | Zeitgesteuerte Pause in `PAUSING`; läuft über `ScriptRuntime.update(dt)` ab oder wird per `advance()` übersprungen. |

* **Deklarative Transition-Ausdrücke (`Transition.parse(expr)` & `TransitionManager`, M5)**:
  * Standard-Dauer bei weggelassener Sekundenzahl: `0.5s` (`Transition.DEFAULT_DURATION_SECONDS`), Standard-Fade-Farbe: `#000000`.
  * **Überblendung & Farbe**: `none`, `dissolve(t)`, `fade(t)` / `fade(t, #RRGGBB)` / `fade(out, hold, in, color=#RRGGBB)`, `pixellate(t)` / `pixelate(t)`, `move(t)`, `ease(t)`, `easein(t)`, `easeout(t)`, `easeinout(t)`.
  * **Geometrische Blenden & Verschiebungen**: `wipeleft(t)`, `wiperight(t)`, `wipeup(t)`, `wipedown(t)`, `slideleft(t)`, `slideright(t)`, `pushleft(t)`, `pushright(t)`, `irisin(t)`, `irisout(t)`, `blinds(t[, slices])` (Standard `16`), `squares(t[, slices])` (Standard `16`).
  * **Masken-Dissolve & Verkettung**: `imagedissolve("mask.png", t[, ramplen=8][, reverse=true])` (Graustufen-Luma-Rampenübergang via `TextureManager`), `multiple(t1, t2, ...)` / `MultipleTransition([t1, t2, ...])` (sequenzielle Sub-Transitions über `TransitionManager.getActiveStepIndex()` / `getActiveStepProgress()`).
  * **Screen-Shake-Presets**: `vpunch` (`ScreenShake.vpunch()`), `hpunch` (`ScreenShake.hpunch()`).
* **Eingebaute benannte Positionen in `SceneController`**:
  * `left` (`xalign=0.15, yalign=1.0`)
  * `center` (`xalign=0.5, yalign=1.0`, Standard bei neuem Sprite ohne `at`)
  * `truecenter` (`xalign=0.5, yalign=0.5`)
  * `right` (`xalign=0.85, yalign=1.0`)
  * `offscreenleft` (`xpos=-600, yalign=1.0`)
  * `offscreenright` (`xpos=2520, yalign=1.0`)
  * `reset` (Standard-`Transform2D()`)
* **Asset-Pfad-Auflösung in `SceneController`**: Prüft zuerst `image`-/`layeredimage`-Definitionen (`"<tag> <attrs...>"`, dann `"<tag>"`), danach direkte Pfade (enthält `/` oder endet auf `.png`/`.jpg`/`.webp`), ansonsten Fallback-Kandidaten unter `assets/images/`, `assets/images/bg/`, `assets/images/char/`, `assets/images/sprites/`.

### 4.3 Audio (`play`, `queue`, `stop`, `voice`, `AudioEngine`)
| Syntax | Verhalten |
| :--- | :--- |
| `play <channel> "<asset>" [loop\|noloop] [fadein <sec>] [volume <vol>]` | Spielt Audio auf `<channel>` ab (`loop` ist standardmäßig `true` für `music` und `ambient`, sonst `false`). Bei `channel="music"` wird automatisch `persistent.unlockTrack(assetPath)` aufgerufen. `AudioEngine` löst relative Pfade (inkl. `assets/`- und `tl/<lang>/`-Overrides) auf, dekodiert `.ogg`/`.wav` und startet bei `fadein > 0` einen Dual-Slot-Crossfade auf dem `AudioChannel`. |
| `queue <channel> "<a.ogg>", "<b.ogg>"` / `queue <channel> ["a.ogg", "b.ogg"]` / `queue <channel>:` + eingerückte Liste | Reiht einen oder mehrere Audio-Pfade in die FIFO-Warteschlange des Kanals ein; `AudioEngine.update(dt)` startet den nächsten Eintrag automatisch nach Abschluss des aktuellen Tracks. |
| `stop <channel> [fadeout <sec>]` | Stoppt den Kanal (`channel="all"` stoppt alle registrierten Kanäle) sofort oder mit linearem Fade-Out und leert die Kanal-Queue. |
| `voice "<asset>"` | Hinterlegt den Voice-Pfad für die nachfolgende Dialogzeile und spielt ihn über `AudioBridge.voice(...)` auf dem `voice`-Kanal ab (inklusive Echtzeit-RMS-Auswertung für `LipSyncAnalyzer`). |

* **Mixer-Verhalten in `AudioEngine` (M5)**:
  * **Standardkanäle**: `music`, `sound`, `voice`, `ambient` (beliebige benutzerdefinierte Kanalnamen werden bei Bedarf automatisch angelegt).
  * **Lautstärkekopplung**: Jeder Kanal multipliziert `fadeGain * targetVolume * (masterVolume * channelVolume)` aus `PreferencesState`.
  * **DSP, Voice-Bleeps & Self-Voicing**: `AudioChannel.setFilter(AudioDsp.BiquadFilter)` erlaubt Lowpass/Highpass/Bandpass-Effekte pro Kanal; `AudioEngine.playVoiceBleep(freqHz[, duration])` synthetisiert Typografie-Voice-Bleeps; `TextToSpeechService` spricht bei aktivem `selfVoicing` Dialogzeilen nicht-blockierend nach Bereinigung über `TextTagParser`.

### 4.4 Auswahlmenüs (`menu`)
`ScriptRuntime` wechselt in `Status.WAITING_MENU` und unterstützt sowohl **Inline-Sprünge** als auch **eingerückte Statement-Blöcke** sowie **Timeouts** und **Bedingungen**:
<!-- verify: skip Fragment (#3240) -->
```vjava
menu "Was möchtest du tun?":
    timeout 5.0 -> jump zeit_abgelaufen

    "Den Flur untersuchen" -> jump flur_szene
    "Mit Lena sprechen" if kennt_lena -> lena_gespraech
    "Geheime Tür öffnen" disabled if hat_schluessel:
        $ tuer_offen = true
        "Die Tür öffnet sich knarrend."
```
* **Caption**: Optional direkt nach `menu` (`menu "Frage":`) oder als erste alleinstehende String-Zeile im `menu:`-Block.
* **Timeout**: `timeout <sec> -> [jump] <label>` oder `timeout <sec>:` mit eingerücktem `jump <label>`. Läuft der Timer in `update(dt)` ab, springt die Laufzeit zum `timeoutJumpLabel` (oder wählt die erste sichtbare/aktive Option).
* **Auswahloptionen**:
  * Inline-Sprung: `"<text>" [qualifiers] -> [jump] <label>`
  * Eingerückter Block: `"<text>" [qualifiers]:` gefolgt von beliebigen Statements.
  * Qualifier: `if <cond>` (versteckt die Option bei `false`), `disabled` (dauerhaft deaktiviert), `disabled if <cond>` / `if <cond> disabled` (sichtbar, aber bei `false` nicht auswählbar).

### 4.5 Bedingungen, Variablen, Sprünge, Subroutinen & Eingabe
| Syntax | Verhalten |
| :--- | :--- |
| `if <cond>:` / `elif <cond>:` / `else:` | Wertet Zweige über `ConditionEvaluator.evaluateBoolean(...)` aus und betritt den ersten passenden Block. |
| `$ <var> = <expr>` / `+=` / `-=` / `*=` / `/=` | Wertet `<expr>` via `ConditionEvaluator.evaluate(...)` aus und speichert das Ergebnis in `state`. Verbundoperatoren werden zu `<var> <op> <expr>` expandiert. |
| `jump <label>` / `jump expression <expr>` | Leert lokale Block-Frames und springt direkt in das Ziel-Label (kein Call-Frame). |
| `call <label>` / `call <label>(arg1, arg2)` / `call expression <expr>` | Wertet optionale Argumente aus (abgelegt in `state.get("_call_args")`), legt ein `StackFrame(isCallBoundary=true)` auf den Call-Stack und springt ins Sub-Label. |
| `return` / `return <expr>` | Speichert optionalen Rückgabewert in `state.get("_return")`. Kehrt zum Aufrufer zurück; ist der Call-Stack leer, endet das Skript (`Status.ENDED`). |
| `input <var> "<prompt>" [default "..."] [allow "..."] [length <n>]` | Pausiert in `WAITING_INPUT`; `submitInput(text)` filtert anhand `allow` (Zeichen-Whitelist) und `length` (Maximalzeichenzahl) und schreibt nach `state`. |
| `block_rollback` | Ruft `state.blockRollback()` auf und setzt in `RevertableStateStore` eine unumkehrbare Rollback-Barriere (`pendingRollbackBarrier` → `Checkpoint.rollbackBarrierBefore`). Weder schrittweises `rollback()` noch `HistoryLog`-`jumpToCheckpoint(...)` können diese Grenze rückwärts überschreiten. |
| `pass` | Expliziter No-Op-Platzhalter in ansonsten leeren Blöcken. |
| `:: ... @->{ ... }<<` / `@->{ ... }<<` | Führt den kompilierten Java-Block mit `(state, persistent, engine, scene)` aus. |

---

## 5. Ausdrucks- & Bedingungssprache (`ConditionEvaluator`)

`ConditionEvaluator` wird für `if`/`elif`, `menu`-`if`-Qualifier, `$`-Zuweisungen, `jump expression`, `return <expr>`, `call`-Argumente und komplexe `[...]`-Textinterpolationen verwendet.

* **Literale**: Ganzzahlen (`int`/`long`, Dezimal & Hex `0x...`, `_`-Trennzeichen), Gleitkomma (`float`/`double`, z. B. `.5`, `1.25f`, `1e-3`), Strings (`"..."` und `'...'` mit Escapes `\n`, `\t`, `\r`, `\\`, `\"`, `\'`), `true`, `false`, `null`.
* **Operatoren (nach Präzedenz)**:
  1. Postfix: `.feld`, `.getFeld()`, `.isFeld()`, `.methode(args...)`, `[index]` (`Map`, `List`, `String`, Array, `array.length`)
  2. Unär: `!`, `not`, `-`, `+`
  3. Multiplikativ: `*`, `/`, `%`
  4. Additiv: `+`, `-` (`+` unterstützt String-Konkatenation)
  5. Relational: `<`, `<=`, `>`, `>=`
  6. Gleichheit: `==`, `!=` (inkl. numerischer Typ-Coercion `int`/`long`/`double`)
  7. Logisches UND: `&&`, `and` (Short-Circuit)
  8. Logisches ODER: `||`, `or` (Short-Circuit)
  9. Ternär: `<cond> ? <a_expr> : <b_expr>`
* **Bereiche, Ausschnitte, sicherer Zugriff**: `a..b` (halboffen) und `a..=b` erzeugen Listen; `liste[von:bis]` schneidet Listen und Strings aus (negative Werte zählen vom Ende); `liste.get?(i)` liefert `Option.Some`/`Option.None` statt eines Fehlers. Die Prüfung `x in a..b` schließt beide Grenzen ein.
* **Vordefinierte Bezeichner**: `state` (`StateStore`), `persistent` (`PersistentAccess`), `Math` (`java.lang.Math`), sowie jeder Variablenname direkt aus `state` (Priorität) bzw. `persistent`.
* **KAGAYAKI-Truthiness (`isTruthy`)**:
  * `null` → `false`
  * `Boolean` → direkt `b`
  * `Number` → `d != 0.0 && !Double.isNaN(d)`
  * `String` → `!s.isEmpty()`
  * `Character` → `c != '\0'`
  * Jedes andere nicht-`null`-Objekt → `true`

---

## 6. Native Java-Kompilierung (`JavaBlockCompiler`) & Bindings

`JavaBlockCompiler` kompiliert alle `@->{ ... }<<`-Blöcke (Top-Level sowie innerhalb von `label`, `if`, `menu`) zur Laufzeit über `javax.tools.ToolProvider.getSystemJavaCompiler()` vollständig im Arbeitsspeicher (ohne temporäre `.java`/`.class`-Dateien auf der Festplatte):

1. **Segmentierung**: Jeder Block wird unter Berücksichtigung von Kommentaren, Strings, Textblöcken und Klammer-Tiefen in vier Kategorien zerlegt:
   * `import`-Anweisungen (werden projektweit dedupliziert und allen Snippets sowie `VJavaUserTypes` vorangestellt)
   * Benutzerdefinierte Typen (`class`, `interface`, `enum`, `record`, `@interface`, inkl. Unterklassen z. B. `extends CustomDisplayable`)
   * Top-Level-Statik-Member (Methoden, Felder, `static { ... }`-Blöcke)
   * Ausführbare Snippet-Anweisungen
2. **Gemeinsamer Typ-Container (`de.swfdtf.vjava.gen.VJavaUserTypes`)**:
   * Alle deklarierten Typen und statischen Hilfsmethoden werden als `public static ...` in `VJavaUserTypes` gebündelt und **vor** den Snippets kompiliert.
   * Dadurch können nachfolgende `@->{ ... }<<`-Blöcke und `ConditionEvaluator`-Ausdrücke (z. B. `aktives_item.wert`) nahtlos auf eigene Klassen, Records, Enums und Methoden aus demselben oder anderen `.vjava`-Dateien zugreifen.
   * Über `CompiledProjectBlocks.loadUserType(name)` / `findUserType(name)` sind diese Klassen auch direkt aus Java ladbar.
3. **Snippet-Klassen (`de.swfdtf.vjava.gen.VJavaSnippet_<i>`)**:
   * Implementieren `VJavaExecutable` (`execute(StateStore state, PersistentAccess persistent, EngineAPI engine, SceneController scene) throws Exception`).
   * Automatisch importierte Pakete: `de.swfdtf.state.*`, `de.swfdtf.core.*`, `de.swfdtf.graphics.*`, `de.swfdtf.math.*`, `java.util.*`, `de.swfdtf.parser.VJavaExecutable` sowie `VJavaUserTypes.*` und `static VJavaUserTypes.*`.
4. **Zeilen-gemappte Fehlerdiagnose**: Kompilierungsfehler werfen `VJavaCompileException` mit strukturierten `CompileDiagnostic`-Einträgen (`blockId`, `sourceFile`, auf die `.vjava`-Ursprungszeile zurückgemappte `lineNumber`, `columnNumber`, `kind`, `message`).

### Verfügbare Bindings innerhalb von `@->{ ... }<<`
| Binding | Typ | Verantwortung |
| :--- | :--- | :--- |
| `state` | `de.swfdtf.state.StateStore` | Veränderbare Spielvariablen (`set`, `get`, `getOrDefault`, `getString`, `getInt`, `getDouble`, `getBoolean`, `has`, `remove`, `keys`, `blockRollback`, `clear`). |
| `persistent` | `de.swfdtf.state.PersistentAccess` | Globale spielstandübergreifende Daten (`set`, `get`, `has`, `markLineRead`/`isLineRead`, `unlockCg`, `unlockTrack`, `unlockEnding`, `unlockAchievement`). |
| `engine` | `de.swfdtf.core.EngineAPI` | Engine-Logging (`logInfo`, `logWarn`, `logError`, `logDebug`), `getConfig()`, `getProjectDescriptor()`, `getClock()`, `getInput()`, `requestQuit()`, `requestLiveReload()`, Properties & Service-Locator. |
| `scene` | `de.swfdtf.graphics.SceneController` | Programmatische Bühnensteuerung (`setScene`, `showSprite`, `hideSprite`, `registerImageDefinition`, `registerTransform`, `clearMasterSprites`, `getActiveSprite`, `getSceneGraph`). |

---

## 7. Verifizierte Inline-Rich-Text-Tags & Interpolation (`TextTagParser`, M2)

Alle hier aufgeführten Tags, Interpolationen und Escape-Sequenzen sind in `de.swfdtf.graphics.TextTagParser`, `StyledTextLayout` und `StyledTextLayout.TypewriterController` aktiv und werden von `ScriptRuntime` automatisch für Dialoge, Sprechernamen, Menü-Captions, Menü-Optionen und Input-Prompts genutzt:

### 7.1 Variablen-Interpolation & Escaping
| Syntax | Verhalten |
| :--- | :--- |
| `[variablenname]` | Ersetzt den Platzhalter vor dem Tag-Parsing über `state`/`persistent` (oder via `ConditionEvaluator` bei `.`/`[`/`(`); unbekannte Schlüssel bleiben wörtlich als `[key]` stehen. |
| `[engine.version]`, `[engine.vjava]` | Eingebaute Werte: laufende Engine-Version und vJava-Version, in Dialogen und Screens. |
| `[[` | Erzeugt eine wörtliche öffnende eckige Klammer `[` ohne Interpolation. |
| `{{` | Erzeugt eine wörtliche öffnende geschweifte Klammer `{` ohne Tag-Interpretation. |

### 7.2 Formatierungs-, Farb- & Metrik-Tags
| Tag | Schließen / Reset | Wirkung |
| :--- | :--- | :--- |
| `{b}` | `{/b}` | Fettdruck (Embolden-Pass im `StyledTextLayout`). |
| `{i}` | `{/i}` | Kursivschrift (gescherte Rendering-Slices). |
| `{u}` | `{/u}` | Unterstreichung (`LineDecoration` mit `DecorationKind.UNDERLINE`). |
| `{s}` | `{/s}` | Durchstreichung (`LineDecoration` mit `DecorationKind.STRIKETHROUGH`). |
| `{sc}` | `{/sc}` | Kapitälchen (Kleinbuchstaben werden in `0.78×`-Skalierung als Großbuchstaben gerendert). |
| `{plain}` | — | Setzt sämtliche aktiven Formatierungs- und Effekt-Stacks auf den Standardzustand zurück. |
| `{color=#RRGGBB}` | `{/color}` | Überschreibt die Textfarbe (unterstützt `#RGB`, `#RGBA`, `#RRGGBB`, `#RRGGBBAA`, auch ohne `#`). |
| `{alpha=0.5}` | `{/alpha}` | Multipliziert die Deckkraft im Bereich `[0.0, 1.0]`. |
| `{size=36}` / `{size=+8}` / `{size=-4}` | `{/size}` | Absolute Pixel-Schriftgröße (`> 0`) oder relatives Größen-Delta. |
| `{font=pfad}` | `{/font}` | Wechselt die Schriftart (Asset-Pfad oder registrierter `FontManager`-Schlüssel). |
| `{k=2.5}` | `{/k}` | Zusätzlicher Zeichenabstand (Kerning) in logischen Pixeln. |

### 7.3 Ablauf-, Pausen- & Typewriter-Cues
| Tag | `CueKind` / Verhalten |
| :--- | :--- |
| `{w}` | `WAIT_CLICK` — pausiert den Typewriter bis zum Klick/Bestätigen des Spielers. |
| `{w=1.5}` | `WAIT_TIMED` — pausiert den Typewriter für die angegebene Dauer in Sekunden (`>= 0`). |
| `{p}` / `{p=0.5}` | `PARAGRAPH` — fügt `\n` ein und pausiert bis zum Klick bzw. für `t` Sekunden. |
| `{nw}` | `NO_WAIT` — markiert den Text für automatisches Weiterblättern ohne Klick-Pause am Ende (`shouldAutoAdvance()`). |
| `{fast}` | `FAST` — deckt alle Zeichen vor dem Tag sofort und ohne Typewriter-Verzögerung auf. |
| `{cps=60}` ... `{/cps}` | Lokale Typewriter-Geschwindigkeit in Zeichen/Sekunde (`0` = sofortige Ausgabe). |

### 7.4 Furigana, Inline-Bilder, Hyperlinks & Echtzeit-Effekte
| Tag | Wirkung |
| :--- | :--- |
| `{rb}漢字{/rb}{rt}かんじ{/rt}` | Ordnet die Lautlesung (`RubyPair` / `RubyLayout`) zentriert oberhalb des Basistexts an und reserviert automatisch Zeilen-Headroom. |
| `{image=pfad}` | Fügt einen `\uFFFC`-Platzhalter (`OBJECT_REPLACEMENT_CHAR`) ein und rendert ein inline skaliertes Bild (`InlineImageSpan` / `InlineImageLayout`); `spokenText()` blendet den Platzhalter für TTS/Logs aus. |
| `{a=ziel}...{/a}` | Erzeugt klickbare `HyperlinkHitbox`-Rechtecke (`StyledTextLayout.hitTestHyperlink(...)`). |
| `{wave}...{/wave}` | Vertikale Sinuswellen-Animation pro Zeichen. |
| `{jitter}...{/jitter}` / `{shake}...{/shake}` | Hochfrequente Zitter-/Shake-Animation pro Zeichen. |
| `{gradient=#c1,#c2}...{/gradient}` | Linearer 2-Stop-Farbverlauf über alle Zeichen des Spans (Trennzeichen `,`, `;` oder Leerzeichen). |

---

## 8. Verifiziertes Referenzbeispiel (M3)

<!-- verify: skip Fragment (#3240) -->
```vjava
define lena = Character("Lena", color="#58a6ff", image="lena", voice_tag="lena")
default punktzahl = 0

:: Kode für VN: Eigene Java-Klasse definieren @->{
    public static class InventarItem {
        public final String name;
        public final int wert;

        public InventarItem(String name, int wert) {
            this.name = name;
            this.wert = wert;
        }
    }
}<<

label start:
    scene bg_akademie_nacht with dissolve(0.8)
    show lena happy at left with easeinleft
    :: Kode für VN: Zustand, Persistent & Engine-API nutzen @->{
        engine.logInfo("Szene gestartet in " + engine.getEngineVersion());
        state.set("aktives_item", new InventarItem("Sternenschlüssel", 42));
        persistent.unlockCg("cg_akademie_intro");
    }<<
    lena "Willkommen in {gradient=#58a6ff,#f0f6fc}KAGAYAKI{/gradient}, du hast [aktives_item.name] ({w=0.4}{rb}準備{/rb}{rt}じゅんび{/rt})."
    menu "Wie weiter?":
        "Schlüssel einsetzen" if aktives_item.wert >= 40 -> jump geheimraum
        "Zurückgehen" -> jump ende
    return
```

---

## 9. Werkzeugkette, Starter-Vorlage, Linting, Live-Regie & Standalone-Export (M7)

* **Starter-Vorlage (`ProjectTemplateGenerator` & `--create-template <dir>`)**:
  * Generiert `project.vjava.json`, `main.vjava` (mit eigenen Java-Klassen/Unterklassen in `@->{ ... }<<`, `layeredimage lena` mit `outfit`/`face`/`mouth`-Gruppen, Verzweigung und Übergang in Dialog 2), `ui/screens.vjava` (`screen hud_badge`), `tl/english/translations.vjava` sowie prozedurale PNG- und WAV-Assets ohne `java.awt`.
* **Statisches Linting (`VJavaLinter`)**:
  * Prüft `ProjectAst` vor Start oder Export auf `MISSING_ENTRY_LABEL`, `MISSING_JUMP_TARGET`, `MISSING_CALL_TARGET`, `MISSING_MENU_TARGET`, `MISSING_TIMEOUT_TARGET`, `UNREACHABLE_LABEL` (Graph-Traversierung ab `entryLabel` inkl. `Screen`-`Jump`/`Call`-Aktionen), `MISSING_ASSET` (über `assets/`-Index), `UNDEFINED_SPEAKER`, `DUPLICATE_DEFINITION`, `PARSE_ERROR` und `JAVA_COMPILE_ERROR` (`JavaBlockCompiler`).
* **In-Engine-Regie & Inspektoren (nur im Studio-Modus)**:
  * **`LiveDirectorOverlay` (`D`)**: Passt aktive Bühnen-Sprites (`xpos`, `ypos`, `zoom`, `alpha`, Attribute) live an und schreibt Änderungen über `updateShowLineInScript(...)` atomar zurück in die `.vjava`-Quelldatei (unter Erhalt von Einrückung, `with`-Klauseln und Kommentaren).
  * **`DeveloperInspectors`**: `Shift+R` (Live-Reload mit Erhalt von Label, Statement-Index und `StateStore`), `Shift+I` (Style-Inspektor), `Shift+C` (Koordinaten-Picker für `xpos/ypos` & `xalign/yalign`), `Shift+O` (Live-Java-Konsole gegen `VJavaUserTypes` und Label-Warp).
* **`.vpak`-Archiv & Standalone-Export (`VpakArchiver`, `StandaloneBuilder`)**:
  * `StandaloneBuilder.build(...)` verweigert den Export bei Lint-Fehlern und bündelt `project.vjava.json`, `**/*.vjava`, `assets/**` und `tl/**` (ohne `saves/`, `.git/`, `build/`, `dist/`) in ein Deflate-/CRC32-geprüftes `game.vpak` samt `run_game.sh`, `run_game.bat`, optionalem `kagayaki-standalone.jar` (`de.swfdtf.StandaloneMain --standalone .`) und `standalone-packaging.json`.
* **vJava-1.1-Ausbau & Studio-Erweiterungen (`[P0]`–`[P3]`)**:
  * **75 ausführbare Statement-Typen**: Vollständige Syntax für 2D-/3D-Bewegung (`move`, `move_by`, `move_path`, `wasd_init`/`wasd3d_init`, `physics_init`, `on_collide`, `scene3d`, `spawn3d`, `camera3d`, `fog3d`, `material3d`), Kontrollfluss (`match`, `repeat`, `while`, `parallel`, `after`) und A*-/`GridPathfinder2D` in [sprachreferenz.md](sprachreferenz.md).
  * **Vorkompilierte Skript-Bundles & Node-Graph**: `CompiledScriptBundle` (`META-INF/compiled-scripts.vjc`) für schnelle `.vpak`-Starts sowie verlustfreier `VisualNodeGraphEditor`-Round-Trip unter Erhalt eingebetteter `@->{ ... }<<`-Java-Blöcke.
  * **Pacing-Linter & Hauptmenü-Flag**: `DialogPacingLinter` ergänzt optionale `Severity.INFO`-Monologhinweise ab 15 Sätzen; `ProjectDescriptor.useCustomMainMenuScreen` steuert die überlappungsfreie Umschaltung auf `template_main_menu`.

---

## 10. Host-Befehle für Partikeleffekte (`vfx.*`)

Anweisungen der Form `vfx.<befehl>(...)` innerhalb eines Labels werden an den vom Host registrierten Empfänger
gereicht (`ScriptRuntime.setHostCommandHandler("vfx", api::execute)`, `de.swfdtf.vfx.VfxScriptApi`). Ohne
Empfänger bricht die Ausführung mit `ScriptExecutionException` ab; Studio und Standalone registrieren derzeit keinen.

```
vfx.play("spark", at = hero.hand_r, id = "s1")   // id optional, Standard ist der Effektname
vfx.attach("s1", hero.hand_l)
vfx.set("s1", "rate", 20)                        // rate, sizeScale, tint = [r, g, b, a]
vfx.stop("s1")
```

---

## 11. Typisierte Kernsprache (`VJavaCoreParser`)

### 11.1 Einordnung

Neben der Story-DSL enthält eine `.vjava`-Datei auf oberster Ebene optional Deklarationen einer statisch typisierten Sprache: `module`, `import`, `from`, `export`, `pub`, `def`/`fn`, `async def`, `gen fn`, `record`, `struct`, `enum`, `sealed enum`, `trait`, `impl`, `extend`, `typealias`, `newtype`, `defmacro`, `let`, `var`. Ablauf: `VJavaParser` erfasst jede Deklaration als `VJavaAst.CoreDeclaration` und prüft ihre Syntax; `VJavaCoreParser` baut daraus den AST (`VJavaCoreAst`); `VJavaModuleSystem` verlinkt Module; `VJavaTypeChecker` prüft mit Typinferenz.

| Ausführung | Weg | Grenzen |
| :--- | :--- | :--- |
| Interpreter | `VJavaCoreInterpreter.fromSource(…)` bzw. `fromChecked(…)`, `call(modul, funktion, …)` | einzige Ausführung für Koroutinen, Kanäle und Task-Scopes |
| Bytecode | `VJavaBytecodeEmitter.emit(…)` | nur die skalare Teilsprache (`UNSUPPORTED_BYTECODE` sonst) |
| Prüfung ohne Ausführung | `VJavaLinter` | |

**Nicht angeschlossen:** `ScriptRuntime` führt Kerndeklarationen nicht aus; Label-Anweisungen und `ConditionEvaluator` können Kernfunktionen nicht aufrufen.

### 11.2 Sprachumfang

| Bereich | Konstrukte |
| :--- | :--- |
| Module | `module`, `import … as`, `from … import … as`, `pub`, `export`, `pub use a::x as y`; Zyklen sind ein Fehler |
| Funktionen | Standard- und variadische Parameter, benannte und gespreizte Argumente (nur bei direktem Parsen als Kernsprache, in `.vjava`-Dateien des Projektscans ein Parserfehler), Lambdas `(a, b) => …`, `\|>`, `>>`, Comprehensions, `extend` |
| Daten | `record`, `struct` (mit `invariant`), `sealed enum`, Generics mit Trait-Schranken, `typealias`, `newtype`, Union `A \| B`, `T?` mit `?.`/`?:`, `Int<a..b>`, `NonEmptyList[T]` |
| Muster | `match` mit Guards `when`, Tupel, Listen mit `..rest`, Konstruktoren, Typmuster, eigene `unapply`-Muster; Vollständigkeits- und Erreichbarkeitsprüfung |
| Fehler | `?` für `Result`/`Option` |
| Abstraktion | `trait`/`impl` mit Default-Methoden und Orphan-Regel, hygienische `defmacro`/`quote`/`unquote`, `@derive(Eq, Hash, Json, Debug)` |
| Nebenläufigkeit | `async`/`await`, `frame()`, `sleep`, Kanäle, `select`, `task_scope` mit `spawn`, `cancel`, `await_all`, `await_race`, `gen fn`/`yield`, `@async_iter` |
| Prüfungen | `requires`, `ensures`, Effekte `!io`/`!scene`/`!state`, `@pure`, `@tailrec`, `@inline`, `@hot`, `@deprecated`, `@trace`, `@serializable` |
| Literale | `"""…"""`, `r"…"`, `path"…"`, `regex"…"`, `color"…"` (beim Parsen geprüft) |

Eingebaute Funktionen: `print`, `str`, `toInt`, `toFloat`, `sqrt`, `atan2`, `map`, `filter`, `fold`, `take`, `frame`, `sleep`, `trace`, `channel`, `send`, `recv`, `close`, `spawn`, `cancel`, `cancel_task`, `is_cancelled`, `await_all`, `await_race`.

Beispiel:

<!-- verify: skip Fragment -->
```vjava
record Item(name: String, price: Int)

def total(items: List[Item]) -> Int = fold(items, 0, (sum, item) => sum + item.price)

def cheapest() -> String:
    let items = [Item("Apfel", 2), Item("Schwert", 90)]
    let names = [i.name for i in items if i.price < 10]
    return match names:
        [first, ..] => first
        [] => "nichts"
```

Die Grammatik steht in [VJAVA_EBNF.md](VJAVA_EBNF.md#5-typisierte-kernsprache), Beispiele zu allen Bereichen in [sprachreferenz.md](md/sprachreferenz.md#13-typisierte-kernsprache).

### 11.3 Diagnosecodes (`VJavaDiagnostic.Code`)

| Gruppe | Codes |
| :--- | :--- |
| Typen | `TYPE_MISMATCH`, `UNKNOWN_SYMBOL`, `UNKNOWN_TYPE`, `UNKNOWN_FIELD`, `AMBIGUOUS_FIELD`, `ARITY_MISMATCH`, `INFINITE_TYPE`, `IMMUTABLE_ASSIGNMENT`, `UNSATISFIED_TYPE_BOUND`, `NULLABLE_DEREF`, `INVALID_TYPE_DECLARATION`, `REFINEMENT_OUT_OF_RANGE` |
| Muster | `NON_EXHAUSTIVE_MATCH`, `UNREACHABLE_MATCH_ARM` |
| Module, Traits | `DUPLICATE_SYMBOL`, `CYCLIC_MODULE_IMPORT`, `UNKNOWN_MODULE`, `DUPLICATE_MODULE`, `SYMBOL_NOT_EXPORTED`, `AMBIGUOUS_METHOD`, `MISSING_TRAIT_METHOD`, `ORPHAN_IMPL_FORBIDDEN` |
| Ablauf, Effekte | `AWAIT_OUTSIDE_ASYNC`, `AWAIT_POSITION`, `INVALID_TAILREC`, `INVALID_TRY_OPERATOR`, `IMPURE_IN_PURE_FN`, `UNDECLARED_EFFECT` |
| Sonstiges | `UNSUPPORTED_BYTECODE`, `MIXED_INDENTATION`, `INCONSISTENT_DEDENT`, `DEPRECATED_SYMBOL`, `HIGH_COGNITIVE_COMPLEXITY` |

---

## 12. Weitere Deklarationen und Vorverarbeitung

| Konstrukt | Wirkung | Stand |
| :--- | :--- | :--- |
| `macro name(a, b):` | textuelle Ersetzung je Datei vor dem Lexen (`MacroRegistry`) | wirkt im Projektscan |
| `theme <name> [extends <eltern>]:` | Design-Tokens, in Screens per `var(--…)` | wirkt in Screens |
| `startup:` | Startbildschirm (`StartupConfig`) | wirkt in Studio und Standalone |
| Screens: `flexbox`, `cssgrid`, `selectbox`, `checkbox`, `toggleswitch`, `tabpanel`, `bind`/`twoWay`/`expr`, `@media`/`@container`, `transition:` | siehe [sprachreferenz.md](md/sprachreferenz.md#9-screen-sprache-ui) | wirkt; bei `transition:` wird nur `alpha` gezeichnet |
| `preload chapter\|asset "…"` | Aufruf eines `ScriptRuntime.PreloadHandler` | kein Handler in Engine oder Studio |
| `{n, plural, …}`, `{v, select, …}` in Dialogtexten | `IcuMessageFormatter` | wirkt in der Laufzeit |
| `music_graph`, `dsp_bus`, `dsp_node`, `audio_zone` | Audio-Deklarationen (`VJavaAudioDslParser`) | Linter und Java-API |
| `input_set`, `combo`, `trigger_profile` | Eingabe-Deklarationen (`VJavaInputDslParser`) | Linter und Java-API |
| `@Rigidbody`, `@…Collider`, `@Trigger` + `body` | Physikkörper (`PhysicsBodyCompiler`) | Java-API |
| `@tilemap`, `@layer`, `@autotile` + `tilemap` | Tilemap (`VJavaTilemapDslParser`), Linter-Codes `WLD-104`, `WLD-105` | Linter |
| `behavior Name(…) { … }` | Behavior-Tree (`de.swfdtf.ai.BehaviorDslCompiler`) | Java-API |
| `@platform(web, mobile) { … }` | entfernt Blöcke fremder Ziele | nur `VJavaParser.parse(pfad, quelle, zielId)`, nicht der Projektscan |
| `// vJava-Edition: 1.1` im Dateikopf | Sprachedition | nur `LanguageEdition.parse` lehnt Unbekanntes ab |
