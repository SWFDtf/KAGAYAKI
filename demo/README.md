# Schneewittchen — Interaktives vJava-1.1-Tutorial & Befehls-Referenz (KAGAYAKI)

Dieses Verzeichnis enthält das offizielle, direkt ausführbare **Lern- und Referenzprojekt** für **vJava 1.1** auf der Visual-Novel- und 2D/3D-Hybrid-Engine **KAGAYAKI**. Anhand des Märchens **„Schneewittchen und die sieben Zwerge“** wird **jeder zentrale Sprachbefehl** aus der [Referenz der Anweisungen](../docs/reference/statements/index.md) und der [Spezifikation](../docs/reference/vjava-specification.md) in einer echten Szene demonstriert — ausschließlich mit den vorhandenen prozeduralen PNG- und WAV-Assets (**0 zusätzliche Bilddateien**, **0 Lint-Fehler**, **0 Lint-Warnungen**, **100 % englische Live-Übersetzung**).

---

## 1. Didaktischer Aufbau: 7 Lektionen (Kapitel) + Akt 2

| Lektion / Datei | Märchenhandlung | Demonstrierte vJava-Befehle & Konzepte |
| :--- | :--- | :--- |
| **Grundgerüst**<br>`project/main.vjava` | Deklarationen, Domänenmodell & Spielstart | `config:`, `include`, `define Character(...)`, globale `define`-Konstanten, `default`, Top-Level-`$`, `image` (mit Attributen), `layeredimage` (`always`, `group kleid/zustand/mouth`, bedingtes `if`-Overlay), `transform` (ATL mit `matrixcolor`, `parallel:`, `repeat`), `@->{ ... }<<` (`VJavaUserTypes`), `label start:`, `set:`, `jump` |
| **UI-Screens**<br>`project/ui/screens.vjava` | Live-HUD, In-Game-Spickzettel & Barrierefreiheit | `screen`, `modal`, `zorder`, `key`, `timer`, `frame`, `vbox`, `hbox`, `grid`, `if`/`else` im Screen, `text`, `bar`, `slider`, `checkbox`, `textbutton`, `VariableValue(...)`, Screen-Aktionen (`show_screen`, `ShowMenu`, `Hide`, `QuickSave`, `QuickLoad`, `Return`) |
| **Lektion 1 (Kapitel 1)**<br>`01_vorgeschichte_und_spiegel.vjava` | Winterwunsch am Ebenholzfenster & Geburt | `preload asset/chapter`, `scene ... with dissolve`, `play music` (`loop`, `fadein`, `volume`), `queue music`, `window hide`/`window auto`, `pause`, `input` (`default`, `length`), `nvl show`/`clear`/`hide`, `show ... :` (Inline-ATL), `play sound`, `with vpunch`, `voice`, `hide ... with fade`, `pass`, Inline-Tags (`{b}`, `{i}`, `{sc}`, `{{`, `{rb}/{rt}`, `{a=codex:...}`) |
| **Lektion 2 (Kapitel 2)**<br>`01_vorgeschichte_und_spiegel.vjava` | Die eitle Stiefmutter & der Zauberspiegel | `fade(t, #hex)`, `show ... at <transform>`, `parallel:` mit `move`, `move_by`, `rotate`, `scale`, `call zauberspiegel_befragen(runde)`, `label ...(runde):`, `local`, `repeat`, `if`/`elif`/`else`, `return <ausdruck>` (`[_return]`), eigenständiges `with hpunch`, `{shake}` |
| **Lektion 3 (Kapitel 3)**<br>`02_flucht_und_zwerge.vjava` | Der Jäger & begehbare WASD-Waldflucht | `wipeleft`, `patrol`, `ysort`, `camera clamp`, `camera follow`, `camera stop`, `move_path` (kubische Bézier-Kurve), `hitbox`, `collision_mask`, `wasd_init` (`speed`, `bounds`, `diagonal_norm`, `auto_flip`), `physics_init` (`gravity`, `jump_force`, `ground_y`), `on_collide`, `wasd_stop`, `physics_stop`, `shake`, `time_scale` |
| **Lektion 4 (Kapitel 4)**<br>`02_flucht_und_zwerge.vjava` | Das Zwergenhäuschen, 3-Item-Suche & Schwur | `{image=...}`-Inline-Icon, `attract`, 3× `on_collide`-Sammelobjekte, `match` / `case` / `default`, `while`-Schleife (7 Bettchen), `follow`, `{gradient=...}`, `menu` mit `if`- und `disabled`-Qualifiern |
| **Lektion 5 (Kapitel 5)**<br>`03_drei_mordversuche.vjava` | Schnürriemen, Giftkamm & Giftapfel | `blinds`, `squares`, `pixellate`, `random:` mit `weight`, `spawn` / `despawn`, `attach ... offset`, `knockback`, `impulse`, `on_event`, `spawn_cutscene`, Java-Feldinterpolation `[letzter_anschlag.giftMittel]`, automatisches `layeredimage`-`if`-Overlay (`sw_apfel_aura.png`) |
| **Lektion 6 & 7 (Kapitel 6–7)**<br>`04_glassarg_und_hochzeit.vjava` | Berg-Glassarg, Erlösung & Hochzeit | Hybrid-3D (`scene3d courtyard`, `fog3d`, `camera3d move/look_at`, `material3d`), verkettete `multiple(...)`-Blende, `block_rollback`-Schicksalsbarriere, `irisin` / `irisout`, `{wave}`, `stop music fadeout`, `return` |
| **Lokalisierung**<br>`project/tl/english/translations.vjava` | Vollständige englische Übersetzung | `translate english strings:` (`old`/`new` für Dialoge, Menüs & Prompts) sowie `translate english <id>:` mit `#`-Quellkommentar und 100 % Tag-Parität |
| **Akt 2 (Migration)**<br>`akt2/*.vjava` | Zwergenmine-Dungeon (3 Ebenen, `#3042`), Spiegel-Bosskampf `mirror_boss_encounter` (3 Phasen, `#3043`) & Epilog-Matrix mit 4 Nachspiel-Kapiteln (`#3044`) | Savegame-Migration (`#3025`) aus v1-Clear-Save via `SnowWhiteActTwoBootstrap`, `repeat`, `menu`, `if`/`elif`, `jump`, Labelketten mit begrenzten Rätsel-Schleifen und Aufräum-Label ohne State-Lecks; Java-Modelle in `de.swfdtf.demo.act2` und `SnowWhiteEpilogueRouter` |

---

## 2. Schnellindex: Wo finde ich welchen Befehl?

### Top-Level-Deklarationen (`project/main.vjava` & `project/ui/screens.vjava`)
- **`config:`** & **`include`** → `project/main.vjava` (Abschnitt 1 & 2) und `akt2/main.vjava`
- **`define`** (`Character(...)`, `Character(None)`, Konstante `max_anschlaege`) → `project/main.vjava` (Abschnitt 3)
- **`default`** & Top-Level-**`$`** → `project/main.vjava` (Abschnitt 4)
- **`image`** (einfach & mit Attributen `normal`, `wuetend`, `kraemerin`, `baeuerin`) → `project/main.vjava` (Abschnitt 5)
- **`layeredimage`** (`always`, `group`, `attribute ... default`, Lip-Sync `group mouth`, `if`-Overlay) → `project/main.vjava` (Abschnitt 6)
- **`transform`** (ATL: `easein`, `easeout`, `easeinout`, `linear`, `pause`, `parallel:`, `repeat`, `matrixcolor`) → `project/main.vjava` (Abschnitt 7)
- **`@->{ ... }<<`** (`enum`, `class`, `Serializable`, `static`-Helfer, `state`/`persistent`/`engine`) → `project/main.vjava` (Abschnitt 8 & 9)
- **`screen`** (`maerchen_hud`, `befehls_spickzettel`, `accessibility_profile`) → `project/ui/screens.vjava`
- **`translate`** (`strings` & Zeilen-ID-Blöcke) → `project/tl/english/translations.vjava`

### Dialog, Bühne, Audio & Kontrollfluss (`project/kapitel/*.vjava`)
- **Dialog, `[var]`-Interpolation & Inline-Text-Tags** (`{b}`, `{i}`, `{sc}`, `{color}`, `{gradient}`, `{shake}`, `{wave}`, `{rb}/{rt}`, `{image}`, `{a=codex:...}`, `{{`) → alle Kapitel
- **`nvl show` / `nvl clear` / `nvl hide`** & **`window hide` / `window auto`** → `01_vorgeschichte_und_spiegel.vjava` (`kapitel_1_vorgeschichte`)
- **`scene`**, **`show`** (Positionen, Attribute, Transform, Inline-ATL `:`), **`hide`**, **`with`** (`dissolve`, `fade`, `wipeleft`, `blinds`, `squares`, `pixellate`, `irisin`, `irisout`, `multiple`, `vpunch`, `hpunch`) → Kapitel 1–7
- **`play music` / `play sound`**, **`queue music`**, **`voice`**, **`stop music fadeout`** → Kapitel 1, 2, 6, 7
- **`pause`** & **`preload asset` / `preload chapter`** → `01_vorgeschichte_und_spiegel.vjava` (`kapitel_1_vorgeschichte`)
- **`input`** → `01_vorgeschichte_und_spiegel.vjava` (`kapitel_1_vorgeschichte`)
- **`$`** (`=`, `+=`, `-=`), **`set:`**, **`local`** → `main.vjava`, `01_vorgeschichte_und_spiegel.vjava`, `akt2/`
- **`if` / `elif` / `else`**, **`pass`**, **`match` / `case` / `default`** → Kapitel 1, 2, 4, 5, 7 & `akt2/07_epilog_matrix.vjava`
- **`repeat`** & **`while`** → `zauberspiegel_befragen` (Kapitel 2), `zwergenhaus_abend` (Kapitel 4), `akt2/`
- **`random:` / `weight`** → `03_drei_mordversuche.vjava` (`kapitel_5_mordversuche`)
- **`menu`** (inkl. `if`- und `disabled`-Qualifiern) → `02_flucht_und_zwerge.vjava` (`zwergenhaus_abend`) & `akt2/`
- **`call` / `return`** (mit Argument & Rückgabewert `[_return]`) & **`jump`** → `01_vorgeschichte_und_spiegel.vjava`
- **`block_rollback`** → `04_glassarg_und_hochzeit.vjava` (`kapitel_7_hochzeit_und_ende`) & `akt2/06_spiegel_bosskampf.vjava`

### Bewegung, 2D-Physik, KI, Nebenläufigkeit & 3D
- **`parallel:`**, **`move`**, **`move_by`**, **`rotate`**, **`scale`** → `01_vorgeschichte_und_spiegel.vjava` (`kapitel_2_stiefmutter_spiegel`)
- **`move_path`**, **`wasd_init` / `wasd_stop`**, **`physics_init` / `physics_stop`**, **`hitbox`**, **`collision_mask`**, **`on_collide`**, **`camera follow/clamp/stop`**, **`ysort`**, **`patrol`**, **`shake`**, **`time_scale`** → `02_flucht_und_zwerge.vjava` (`kapitel_3_flucht_in_den_wald`)
- **`attract`** & **`follow`** → `02_flucht_und_zwerge.vjava` (`kapitel_4_haus_der_zwerge`)
- **`spawn` / `despawn`**, **`attach`**, **`knockback`**, **`impulse`**, **`on_event`**, **`spawn_cutscene`** → `03_drei_mordversuche.vjava`
- **`scene3d`**, **`fog3d`**, **`camera3d`**, **`material3d`** → `04_glassarg_und_hochzeit.vjava` (`kapitel_6_glassarg_und_erloesung`)

---

## 3. Projektstruktur

```text
demo/
├── build.gradle                     # Gradle-Konfiguration (Java 21, KAGAYAKI Composite Build, LWJGL 3.3.6, JUnit 6)
├── settings.gradle                  # Composite-Build-Einbindung des Hauptprojekts (..)
├── README.md                        # Dieses Tutorial- & Befehls-Handbuch
├── project/                         # Eigenständiges KAGAYAKI-.vjava-Tutorial-Projekt
│   ├── project.vjava.json           # Projekt-Metadaten (ProjectDescriptor)
│   ├── main.vjava                   # Top-Level-Tutorial: config, include, define, default, image, layeredimage, transform, Java 21
│   ├── kapitel/                     # Die 7 Lektionen / Märchenkapitel in 4 kommentierten .vjava-Dateien
│   ├── ui/screens.vjava             # HUD (maerchen_hud), Befehls-Spickzettel & Barrierefreiheits-Dialog
│   ├── tl/english/translations.vjava# Vollständige englische Live-Übersetzung (100 % Abdeckung)
│   └── assets/                      # Bestehende prozedurale PNG-Bilder & WAV-Audiodateien (keine neuen Bilddateien!)
├── akt2/                            # Akt-2-Kampagne (Zwergenmine-Dungeon, Spiegel-Bosskampf, Epilog-Matrix; #3025, #3042-#3044); lintDemo prüft sie mit
└── src/
    ├── main/java/de/swfdtf/demo/    # CLI, StoryRunner, AssetGenerator, Progression-, Regie- & QA-Services
    ├── main/java/de/swfdtf/demo/act2/   # Zwergenmine-Dungeon-Modell, Kristalllicht-Rätsel, Spiegel-Bosskampf (Java-Zwilling der Skripte)
    ├── main/java/de/swfdtf/demo/bench/  # Benchmark-Szenen: Glühwürmchen-Sturm, Schattenhöhle, 1.000-Agenten-Coroutinen (#3047-#3049)
    ├── test/java/de/swfdtf/demo/        # JUnit-6-Tests für Linter, Befehls-Tutorial, Handlung, Rollback, I18n & .vpak-Export
    └── gpuTest/java/de/swfdtf/demo/     # Echte OpenGL-Tests der Benchmark-Szenen (./gradlew -p demo gpuTest, lokal, auf CI übersprungen)
```

---

## 4. Tutorial ausführen & ausprobieren

Alle Befehle werden vom Wurzelverzeichnis des Repositories aus mit dem Gradle-Wrapper gestartet:

```bash
# 1. Automatisierte Konsolen-Vorführung (erzählt alle 7 Lektionen + zeigt aktive vJava-Befehle)
./gradlew -p demo runDemoAuto

# 2. Interaktive Konsolen-Steuerung (Enter = Weiter, r = Rollback, f = Roll-Forward, s/l = QuickSave/Load, e = DE/EN)
./gradlew -p demo runDemoInteractive --console=plain

# 3. Grafische Ausführung im KAGAYAKI Dual-Window-Studio (inkl. Live-Reload mit Shift+R & HUD-Spickzettel)
./gradlew -p demo runDemoStudio
./gradlew -p demo runDemoStandalone

# 4. Statische Projektprüfung mit VJavaLinter (0 Fehler, 0 Warnungen) & JUnit-6-Tests
./gradlew -p demo check test lintDemo

# 5. Vollständigen Showcase-Bericht generieren (Flow-Graph, Audit, Diagnostik, Manifest & Pre-Flight)
./gradlew -p demo runDemoShowcase
```
