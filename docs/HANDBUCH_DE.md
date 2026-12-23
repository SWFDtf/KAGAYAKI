# KAGAYAKI Entwickler-Handbuch (Deutsch)

> **Engine:** KAGAYAKI (`de.swfdtf`) · Java 21 LTS · LWJGL 3 (OpenGL 3.3 Core, GLFW, OpenAL, STB) · `.vjava` 1.1 Hybrid-DSL

## 0. Schnellstart als Bibliothek

Ein eigenes Spiel braucht das Repository nicht: Das Gradle-Plugin `io.github.swfdtf.kagayaki` bindet Engine und Studio ein. `./gradlew createProject` legt das Projekt an, `./gradlew run` startet das Spiel (Standalone), `./gradlew runStudio` das Studio zum Debuggen. Einrichtung, Optionen und Maven: [BIBLIOTHEK.md](BIBLIOTHEK.md).

## 1. Architektur-Überblick

```mermaid
flowchart TD
    Core["de.swfdtf.core (Config, Clock, Input, Exceptions, Diagnostics)"] --> Math["de.swfdtf.math (Vec2f, Rect2f, Transform2D)"]
    State["de.swfdtf.state (RevertableStateStore, SaveManager, Localization, Progression)"] --> Math
    Graphics["de.swfdtf.graphics (OpenGL 3.3, SceneGraph, ATL, WASD/Physics Motion, Text)"] --> Core
    Audio["de.swfdtf.audio (OpenAL, WAV/OGG Decoder, DSP, LipSync)"] --> Core
    Parser["de.swfdtf.parser (VJavaLexer, VJavaParser, ScriptRuntime, JavaBlockCompiler)"] --> State
    Ui["de.swfdtf.ui (16 Screens, ScreenManager, Widgets, Accessibility)"] --> Graphics
    Tools["de.swfdtf.tools (Studio Window A, VJavaLinter, Templates, Packager, QA)"] --> Ui
```

Details zu den Paketgrenzen liegen in [ARCHITEKTUR.md](ARCHITEKTUR.md) und in den jeweiligen `AGENT_CONTEXT.md`-Dateien (z. B. [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md)).

## 2. `.vjava` 1.1 DSL & Interaktive Steuerung

- **Visual Novel Basis:** `define`, `image`, `layeredimage`, `label`, `jump`, `call`, `menu`, `if`/`else`/`elif`, `match`, `pause`, `return`.
- **Bewegung & Physik:** `move <tag> to <x> <y>`, `move_by`, `move_path`, `rotate`, `scale`, `wasd_init`, `wasd_stop`, `physics_init`, `physics_stop`, `solid_platform`, `on_collide`, `on_overlap`, `camera follow`.
- **Bedingungen:** `==`, `!=`, `<`, `<=`, `>`, `>=`, `and`, `or`, `not`, `in <low>..<high>`, `between <low> and <high>`.
- **Eingebettetes Java 21:** `@->{ ... }<<` kompiliert im Arbeitsspeicher gegen `engine`, `state`, `persistent` und `scene`.

Siehe die vollständige Syntax-Referenz in [VJAVA_SPEZIFIKATION.md](VJAVA_SPEZIFIKATION.md) und [sprachreferenz.md](sprachreferenz.md).

## 3. Dual-Window Studio (Window A + Window B)

1. Das Studio (`./gradlew runStudio`; `./gradlew run` startet nur das Spiel) startet im Project Hub mit Version-Banner (`EngineVersion`: `KAGAYAKI v1.0.0 (vJava 1.1)`), Vorlagen-Generator (`FULL_DEMO`, `STARTER`, `MINIMAL`, `ACTION_ADVENTURE_2D`, `HYBRID_3D_EXPLORATION`, `HYBRID_3D_MYSTERY`, `NVL_LITERARY`, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB`, `TOP_DOWN_RPG`), persistenter Workspace-Speicherung (`~/.kagayaki/studio.json` über `StudioWorkspaceState`), klickbarer Recent-Projects-Liste inkl. Live-Reload auf Window B, `ProjectDescriptor.useCustomMainMenuScreen`-Umschaltung (`template_main_menu` vs. Dark-Slate-Hauptmenü) und Live-Inspektoren.
2. Vorlagen-Walkthrough: [TUTORIAL_ERSTES_PROJEKT.md](TUTORIAL_ERSTES_PROJEKT.md).
3. Release-Smoke-Prüfung: [GUI_SMOKE_CHECKLIST.md](GUI_SMOKE_CHECKLIST.md).
4. Architektur- & Build-Guards (`ArchitectureGuardTest`): Automatisierte Import-Audits sichern schichtsaubere Pakete (`0` Imports aus `parser`/`ui`/`tools` in `de.swfdtf.state`) und verbieten `java.awt.*`/`javax.imageio.*` im Produktivcode.

## 4. Packaging, Save-System, 3D & Cloud/WASM-Ausbau

- Speicherstände (`saves/slot_*.ksav`, `saves/persistent.dat`, `saves/preferences.json`) und plattformneutrale Cloud-Sync-Manifeste (`CloudSyncManifest`): dokumentiert in [SAVE_SCHEMA.md](SAVE_SCHEMA.md).
- `.vpak`-Bundles inkl. vorkompilierter `.vjava`-Bytecode-Bundles (`META-INF/compiled-scripts.vjc`), VFS-Prioritäten (`Mods > DLC > Base > Classpath`) und Ed25519-Prüfsummen: dokumentiert in [PACKAGING_AND_MODDING.md](PACKAGING_AND_MODDING.md).
- Erweiterte 3D- & Studio-Funktionen: 2D-A*-Pfadfindung (`GridPathfinder2D`), 2D-Skeletal-Adapter (`Skeletal2DAdapter`), Label-Hot-Swap ohne State-Reset, 3D-IBL/SSAO/DoF/God-Rays/SSS/Panorama-Baking/RenderDoc-Marker, glTF-Skinning, `InstancedMeshNode`, OpenAL-3D-Hörer-Kopplung, Git-`HEAD`-Dialogdiff, Multi-Window-Abdocken, `DialogPacingLinter` sowie `VisualNodeGraphEditor`.
- Browser-/WASM-Machbarkeitsstudie: [WEBASSEMBLY_FEASIBILITY.md](WEBASSEMBLY_FEASIBILITY.md).
- Performance-Baselines: [BENCHMARKS.md](BENCHMARKS.md).
- Englische Dokumentation: [GUIDE_EN.md](GUIDE_EN.md) · Sicherheit: [SECURITY.md](../SECURITY.md) · Mitwirken: [CONTRIBUTING.md](../CONTRIBUTING.md).

## 5. Neuere Funktionen im Überblick

### In Spiel und Skript nutzbar

- **Startbildschirm:** `startup:`-Block in `main.vjava` (`title`, `subtitle`, `logo`, `background`, `min_duration`, `progress_bar`, `skip_key`, `reduced_motion`, `enabled`). Im 3D-Modus erscheint kein Startbildschirm. Tabelle in der [Sprachreferenz](sprachreferenz.md).
- **Themes:** `theme <name> [extends <basis>]:` definiert Werte wie `--color-accent`, Screens lesen sie mit `var(--color-accent)` (auch mit Ersatzwert `var(--x, #abcdef)`). Umschalten mit der Screen-Aktion `SetTheme("name")`, Startwert über `theme = "name"` im `config:`-Block.
- **Daten-Bindung:** `bind(...)` und `expr(...)` halten Texte, Balken und Sichtbarkeit an Spielvariablen, `twoWay($var)` schreibt Regler- und Checkbox-Werte zurück. Der Linter meldet Fehler als `VJ-UI-101`.
- **Responsive Screens:** `@media (orientation: …)`, `@media (aspect: …)` und `@container (max-width: …)`; maßgeblich ist die Auflösung beim Start. Auswahllisten ab vier Optionen sind in 16:9 zweispaltig.
- **Gamepad:** Menüs lassen sich räumlich mit Steuerkreuz bzw. Stick bedienen.

<!-- verify: skip Fragment -->
```vjava
theme dunkel:
    --color-surface = "#101820"
    --color-accent = "#58a6ff"

theme hell extends dunkel:
    --color-surface = "#f5f5f5"

screen optionen():
    vbox:
        background "var(--color-surface)"
        text "Lautstärke":
            color "var(--color-accent)"
        slider value twoWay($lautstaerke)
        textbutton "Helles Design" action "SetTheme(\"hell\")"
```

### Kommandozeilen-Werkzeuge

| Klasse (mit Argumenten) | Zweck |
| :--- | :--- |
| `de.swfdtf.tools.StudioCliRunner lint <projekt>` | Skripte und Assets prüfen |
| `de.swfdtf.tools.StudioCliRunner story-lint <projekt>` | Unerreichbare Szenen, Sackgassen, unerfüllbare Bedingungen |
| `de.swfdtf.tools.NarrativeLintCli <projekt>` | Story-Regeln `NAR001`–`NAR006` |
| `de.swfdtf.tools.FormatterCli --check <pfad>` | `.vjava`-Formatierung prüfen (ohne `--check`: formatieren) |
| `de.swfdtf.lsp.VJavaLanguageServer --stdio` | Sprachserver für Editoren |

Aufruf mit Maven wie in [BIBLIOTHEK.md](BIBLIOTHEK.md) über `-Dexec.mainClass=…`, in Gradle über eine eigene `JavaExec`-Task:

```groovy
tasks.register('lintGame', JavaExec) {
    classpath = sourceSets.main.runtimeClasspath
    mainClass = 'de.swfdtf.tools.StudioCliRunner'
    args 'lint', 'project'
}
```

Für VS Code liegen Sprachkonfiguration und Snippets im Repository unter `editors/vscode`, das IntelliJ-Plugin unter `plugin/`.

### Vorhanden, aber noch nicht eingebaut

Die Engine-JAR enthält viele Java-Bausteine (unter anderem für Physik, Audio-DSP, Netzwerk, Gameplay, KI, LiveOps und zusätzliche Studio-Widgets), die weder im Spielablauf noch im Studio angeschlossen sind. Wer sie nutzen will, ruft sie aus eigenem Java-Code auf. Auch einige Skript-Deklarationen wie `behavior`, `@tilemap`, `def`/`record`/`enum` werden bisher nur gelesen, nicht im Spiel ausgeführt. Der Browser-Build (`./gradlew webBuild`) ist ein Prototyp.
