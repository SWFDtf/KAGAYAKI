# AGENTS.md — KAGAYAKI

Einstiegspunkt für alle KI-Agenten (Claude Code, Antigravity/agy, Gemini, Copilot …), die in diesem Repository arbeiten.
Diese Datei gibt den **Überblick**; Details stehen in den paketweisen `AGENT_CONTEXT.md`-Dateien und in `docs/`.

---

## 1. Projekt in einem Satz

**KAGAYAKI** ist eine Visual-Novel- / 2D-3D-Hybrid-Game-Engine in **Java 21** auf **LWJGL 3.3.6**
(OpenGL 3.3 Core, GLFW, OpenAL, STB) mit eigener Skriptsprache **vJava** (`.vjava`, Spezifikation `vJava 1.1`)
und einer **Dual-Window-Studio-IDE** (Fenster A = Studio, Fenster B = Live-Game). Engine-Version `1.0.0`, Paket-Root `de.swfdtf`.

| Bereich | Technik |
| :--- | :--- |
| Sprache | Java 21 LTS (Gradle, `sourceCompatibility = 21`) |
| Grafik / Fenster / Audio | LWJGL 3.3.6: OpenGL 3.3 Core, GLFW, OpenAL, STB (Bilder, Vorbis, Fonts) |
| Mathe / JSON | JOML 1.10.8 · Gson 2.11.0 |
| Tests | JUnit 6.0.0, Mockito 5.14.2, Source-Set `e2eTest` |
| Qualität | Checkstyle, Javadoc `-Xdoclint:all -Werror`, JaCoCo |
| Lizenz | MIT |

---

## 2. Verzeichnisstruktur

```
KAGAYAKI/
├── AGENTS.md                 ← diese Datei
├── ZIELE.md                  ← Ziel-Roadmap (#0001–#1021 erledigt, Ausbau v2.x–v3.x #1022+ offen)
├── README.md · CONTRIBUTING.md · SECURITY.md · LICENSE
├── build.gradle              ← Haupt-Build inkl. runStudio / runStandalone / packageStandalone / jpackageBundle / e2eTest
├── src/
│   ├── main/java/de/swfdtf/  ← Engine-, Studio- & Runtime-Code (10 Pakete, je mit AGENT_CONTEXT.md)
│   ├── test/java/            ← Unit-Tests (JUnit 6 / Mockito)
│   └── e2eTest/java/         ← End-to-End-Tests (eigenes Source-Set, Task `e2eTest`)
├── demo/                     ← Eigenständiges Gradle-Demo-Projekt „Schneewittchen“ (7 Kapitel, .vjava-Skripte, Assets)
├── plugin/                   ← IntelliJ-Plugin für .vjava (Gradle Kotlin DSL, IntelliJ Platform + GrammarKit, Lexer `VJavaLexer.flex`)
├── docs/                     ← Gesamte Dokumentation (Markdown + generierte HTML-Seiten)
├── scripts/hooks/pre-commit  ← optionaler Hook (Checkstyle)
├── skills/                   ← Agenten-Skills (nicht anfassen, s. §8)
└── .github/                  ← PR-Template, Workflow `static.yml` (GitHub Pages der docs)
```

---

## 3. Paket-Landkarte (`src/main/java/de/swfdtf/`)

Jedes Paket hat eine **`AGENT_CONTEXT.md`** mit Zweck, Abhängigkeiten, Typ-Tabelle und öffentlichen API-Signaturen.
**Vor Änderungen in einem Paket immer dessen `AGENT_CONTEXT.md` lesen.**

| Paket | Inhalt (Kurzfassung) | Kontext |
| :--- | :--- | :--- |
| `de.swfdtf` | Einstiegspunkte `Main` (Studio, `--standalone`, `--create-template <dir>`) und `StandaloneMain` | [AGENT_CONTEXT](src/main/java/de/swfdtf/AGENT_CONTEXT.md) |
| `core` | `EngineApplication`, `EngineConfig`/`EngineMode`, `ProjectDescriptor` (`project.vjava.json`), Logging, 60-Hz-Simulationsuhr, `InputManager`, `EngineAPI`, `StudioBridge`, `GameHost`, `EngineVersion` | [AGENT_CONTEXT](src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) |
| `parser` | vJava-Pipeline: `VJavaLexer`, `VJavaParser`/`VJavaAst` (73 Statement-Typen), `JavaBlockCompiler` (In-Memory-Java-21 für `@->{ … }<<`), `ConditionEvaluator`, `ScriptRuntime`, `ScriptSession` | [AGENT_CONTEXT](src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md) |
| `graphics` | GLFW/Dual-Window (`WindowManager`), `SceneGraph`, `RenderPipeline2D` (Premultiplied Alpha, 1920×1080-Letterbox-FBO), `RenderPipeline3D`, Shader, Texturen, Text/Typografie, ATL-Animationen, Transitions, Partikel, Video | [AGENT_CONTEXT](src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md) |
| `ui` | Screen-Stack, Layout-Container & Widgets, `ScreenAstBuilder`, Dialogmodi ADV/NVL/BUBBLE, Meta-Screens (Save/Load, Preferences, Gallery …), `GameRuntimeCoordinator` | [AGENT_CONTEXT](src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md) |
| `audio` | OpenAL-Engine, Ogg/WAV-Dekodierung, DSP (Biquad, RMS, DFT, Goertzel), Kanäle & Crossfades, Lip-Sync, TTS | [AGENT_CONTEXT](src/main/java/de/swfdtf/audio/AGENT_CONTEXT.md) |
| `state` | 4-Schichten-State: Session, Rollback (`Revertable*`, `HistoryLog`), Save/Load (`.ksav`), Persistent/Achievements/Gallery/Endings, Lokalisierung | [AGENT_CONTEXT](src/main/java/de/swfdtf/state/AGENT_CONTEXT.md) |
| `math` | `Vec2f`, `Rect2f`, `ColorMatrix4f`, `Easing`, `Transform2D`, `ScreenShake` (keine internen Abhängigkeiten) | [AGENT_CONTEXT](src/main/java/de/swfdtf/math/AGENT_CONTEXT.md) |
| `tools` | Studio-UI (`StudioWindowController`), `VJavaLinter`, `VpakArchiver`, `StandaloneBuilder`, `ProjectTemplateGenerator`, Live-Director & Inspectors, QA-/Release-Services (`RoadmapProgressReporter`) | [AGENT_CONTEXT](src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md) |
| `git` | Nicht-interaktive Git-CLI-Steuerung mit Commit-Policy für das Studio | [AGENT_CONTEXT](src/main/java/de/swfdtf/git/AGENT_CONTEXT.md) |

Abhängigkeitsrichtung grob: `math` ← `core` ⇄ `graphics` ← `parser`/`state`/`audio` ← `ui` ← `tools` ← `de.swfdtf` (Einstieg).

---

## 4. Dokumentation (`docs/`)

| Datei | Inhalt |
| :--- | :--- |
| `ARCHITEKTUR.md` | Gesamtarchitektur, Laufzeitmodi, Subsysteme |
| `API_REFERENZ.md` | Öffentliche Java-API |
| `VJAVA_SPEZIFIKATION.md` | Formale Spezifikation der vJava-DSL |
| `sprachreferenz.md` / `.html` | Alle vJava-Befehle mit Argumenten & Beispielen |
| `getting-started.md` / `.html` | Setup, CLI, Hello World |
| `HANDBUCH_DE.md` · `GUIDE_EN.md` | Entwickler-Handbücher |
| `CHANGELOG_DEV.md` | Entwicklungs-Changelog (Wellen/Ziele) |
| `SAVE_SCHEMA.md` · `PACKAGING_AND_MODDING.md` · `WEBASSEMBLY_FEASIBILITY.md` · `BENCHMARKS.md` | Spezialthemen |
| `TUTORIAL_ERSTES_PROJEKT.md` · `GUI_SMOKE_CHECKLIST.md` | Tutorial & manuelle GUI-Checkliste |
| `md/` + `*.html` + `md2html.py` | Quell-Markdown der Website und Generator für die HTML-Seiten |

Wird Verhalten oder API geändert → zugehörige Doku **und** `AGENT_CONTEXT.md` mitpflegen.

---

## 5. Build, Start & Tests

```bash
./gradlew runStudio                                   # Studio (Dual-Window); optional -PkagayakiProject=/pfad
./gradlew runStandalone                               # nur Game-Fenster
./gradlew packageStandalone                           # build/dist/kagayaki-standalone-*.jar
./gradlew jpackageBundle                              # natives App-Bundle
./gradlew check javadoc test e2eTest                  # volle Verifikation (Pflicht vor Commit)
./gradlew -p demo check test lintDemo                 # Demo-Projekt prüfen
```

- macOS: GLFW braucht `-XstartOnFirstThread` (im Build hinterlegt).
- `test` und `e2eTest` gemeinsam **ohne** `--tests`-Filter ausführen.
- Umfang: ~106 Unit-Test-Klassen, ~29 E2E-Test-Klassen, ~129k Zeilen Main-Code.

---

## 6. Harte Code-Regeln

1. **Kein `java.awt.*` und kein `javax.imageio.*`** — wird durch Architektur-Guards/Tests erzwungen (macOS-Main-Thread-Sicherheit). Bilder über STB.
2. **Checkstyle:** 4 Leerzeichen, K&R-Klammern, max. 120 Zeichen/Zeile, sortierte Imports (`de.swfdtf.*`/`org.*`/`com.*` · Leerzeile · `java.*` · Leerzeile · `import static`), keine ungenutzten Imports.
3. **Javadoc vollständig** für alle öffentlichen Klassen/Konstruktoren/Methoden/Records (`@param`, `@return`, `@throws`) — `-Werror`.
4. **Neue Top-Level-Klasse ⇒ Eintrag in der `AGENT_CONTEXT.md` ihres Pakets.**
5. Tests vor/mit der Änderung schreiben; Headless-Fallbacks (z. B. Virtual-Mixer, Stub-Pipelines) beibehalten, damit Tests ohne GPU/Audio laufen.
6. Code, Kommentare und Doku sind überwiegend **Deutsch**; Bezeichner Englisch.

---

## 7. Ziel-Roadmap `ZIELE.md`

- Format jeder Zielzeile (einzeilig, wird von `RoadmapProgressReporter` per Regex geparst):
  ```
  - [ ] **#1234** `[P2]` `de.swfdtf.<paket>` — **Titel:** Beschreibung. *Akzeptanz:* testbares Kriterium.
  ```
- Status `[x]` = implementiert & verifiziert, `[ ]` = offen. Prioritäten `[P0]` (kritisch) … `[P5]` (Langfrist-Vision/Forschung).
- `#0001`–`#1021` (12 Kapitel) sind erledigt. Der Ausbau v2.x–v3.x (`#1022`–`#6222`, 26 Kapitel) wird als `[ ]` geführt;
  Kapitel 13–26 führen neue Ziel-Pakete ein (`ecs`, `physics`, `world`, `gameplay`, `narrative`, `ai`, `vfx`, `net`, `lsp`, `platform`, `assets`, `liveops`, `xr`), die im Code noch nicht existieren.
- Beim Abhaken eines Ziels: Zeile auf `[x]` setzen, Kopfzählung in `ZIELE.md` aktualisieren, Eintrag in `docs/CHANGELOG_DEV.md`.
- IDs nie umnummerieren oder bestehende Zeilen umformulieren.

---

## 8. Dateien, die Agenten NICHT ändern oder stagen dürfen

`.idea/*`, `.obsidian/`, `.gemini/`, `.claude/`, `skills/`, `plugin/error.log`, `master_prompt_architektur_blaupause_java_lwjgl_3_vjava.md`, `demo/project/saves/*` —
außer der Nutzer verlangt es ausdrücklich. Immer **gezielt einzelne Dateien stagen**, nie `git add -A` / `git add .`.

---

## 9. Git-Workflow am Ende einer Aufgabe (gilt für alle Agenten inkl. Antigravity/agy)

- **Immer committen:** Nach Abschluss von Dateiänderungen Änderungen stagen und lokal mit klarer Commit-Nachricht committen (`git commit`), **sofern der Nutzer keinen expliziten Gegenbefehl gegeben hat** (z. B. „nicht committen“).
- **Saubere Commit-Nachrichten:** Kurzer, präziser Titel (`docs: …`, `feat: …`, `fix: …`, `test: …`, `refactor: …`), bei größeren Änderungen kurze Stichpunkt-Liste im Body.
- **Gepusht (`git push`) wird nur, wenn mindestens eines zutrifft:**
  1. 5 oder mehr unpushed lokale Commits liegen vor,
  2. ein Teilziel (Milestone / Feature) ist abgeschlossen,
  3. ein kritischer Fix (Bugfix/Hotfix) wurde committet,
  4. der Nutzer fordert es explizit an.

---

## 10. Weiterführend

- Ursprüngliche Architektur-Blaupause: `master_prompt_architektur_blaupause_java_lwjgl_3_vjava.md` (nur lesen).
- Demo-Projekt: `demo/README.md` (Schneewittchen, 7 Kapitel).
- IntelliJ-Plugin: `plugin/` (eigener Gradle-Build, `./gradlew -p plugin buildPlugin`).
