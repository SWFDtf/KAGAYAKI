# Architektur der Engine

Diese Seite erklärt, wie KAGAYAKI aufgebaut ist und warum: vom Programmstart über den einzelnen Frame bis zum Weg eines Skriptbefehls auf die Bühne. Sie beschreibt den Stand von Version 1.5.0. Signaturen und Argumente stehen in der [Referenz](../reference/index.md).

## Leitideen

| Entscheidung | Warum | Preis |
| :--- | :--- | :--- |
| Feste Simulationsschritte von 1/60 Sekunde | Bewegung und Physik hängen nicht von der Bildrate ab. | Auf Bildschirmen mit mehr als 60 Hz wird derselbe Zustand mehrfach gezeichnet. |
| Ein Thread für Spiel, Skript und Zeichnen | Skripte und Java-Code brauchen keine Sperren. | Langsamer Code hält das Bild an. |
| `core` kennt weder Spiel-Oberfläche noch Studio | Das Spiel lässt sich ohne Studio ausliefern. | Die Verbindung entsteht zur Laufzeit per Reflection (Zugriff auf Klassen über ihren Namen). |
| 3D zeichnet in den Hintergrund der 2D-Pipeline | Dialoge, Menüs und Übergänge funktionieren in 2D und 3D gleich. | Der Render-Modus `3D` ist für die 3D-Bühne nicht nötig und irreführend, siehe [Renderpfade](#renderpfade). |
| Kein `java.awt` und kein `javax.imageio` in der Engine | Die Engine bleibt auf macOS mit GLFW verträglich und lässt sich auf Android, iOS und Web übertragen. | Bilder, Schrift und Fenster laufen über LWJGL und STB. |

## Technische Grundlage

| Baustein | Version | Aufgabe |
| :--- | :--- | :--- |
| Java | 21 | Sprache und Laufzeit |
| LWJGL | 3.3.6 | Anbindung an OpenGL 3.3 Core (Grafik), GLFW (Fenster und Eingabe), OpenAL (Ton) und STB (Bilder und Schriften) |
| JOML | 1.10.8 | Matrizen und Vektoren |
| Gson | 2.11.0 | JSON |
| Concentus | 1.0.2 | Opus-Decoder, als Bibliothek vorhanden |
| jhdf | 0.16.0 | Lesen von HRTF-Dateien für Raumklang, als Bibliothek vorhanden |

Die Quellen liegen in getrennten Source-Sets: `main` (Engine), `test`, `e2eTest`, `gpuTest`, `jmh` (Messungen), `nativeIntegration` und `web` (Browser-Fassung).

## Die großen Teile

```mermaid
flowchart TB
    Main["Main / StandaloneMain"] --> App["EngineApplication (core)"]
    App --> Clock["GameClock"]
    App --> Input["InputManager"]
    App --> Win["WindowManager"]
    App --> Pipe["IRenderPipeline"]
    App -- "Schnittstelle GameHost" --> Coord["GameRuntimeCoordinator (ui)"]
    App -- "Schnittstelle StudioBridge" --> Studio["StudioWindowController (tools)"]
    App --> Plug["PluginRegistry"]
    Coord --> Session["ScriptSession und ScriptRuntime (parser)"]
    Coord --> Audio["AudioEngine (audio)"]
    Coord --> Screens["ScreenManager (ui)"]
    Session --> State["RevertableStateStore, SaveManager (state)"]
    Session --> Stage["SceneController und SceneGraph (graphics)"]
    Pipe --> Stage
    Pipe --> Back["Stage3DBackdrop (graphics.stage3d)"]
```

- **`EngineApplication`** besitzt Fenster, Eingabe, Uhr und Render-Pipeline. Sie weiß nicht, was ein Dialog ist.
- **`GameHost`** ist die Schnittstelle zum laufenden Spiel: `init`, `update`, `renderUi`, `onReload`, `dispose`. Die Umsetzung ist `GameRuntimeCoordinator`.
- **`StudioBridge`** ist die Schnittstelle zum Studio-Fenster. Die Umsetzung ist `StudioWindowController`. Im ausgelieferten Spiel wird sie nicht geladen.
- **`EngineAPI`** ist ein Verzeichnis für Dienste und Eigenschaften. Teile melden sich mit `registerService` an und finden sich mit `getService`. So muss `core` die anderen Pakete nicht importieren.

### Zwei Betriebsarten

| Betriebsart | Start | Fenster |
| :--- | :--- | :--- |
| `STANDALONE_GAME` | Vorgabe von `Main`, immer bei `StandaloneMain` | nur das Spielfenster |
| `STUDIO_DUAL_WINDOW` | `Main --studio` | Spielfenster und Studio-Fenster |

Im Studio entsteht zuerst das Spielfenster, danach das Studio-Fenster mit geteiltem OpenGL-Kontext. Beide nutzen dieselben Texturen, Puffer und Shader. Bedienung: [Mit dem Studio arbeiten](../how-to/work-with-studio.md).

## Lebenszyklus

```mermaid
stateDiagram-v2
    [*] --> Aufbau: Konstruktor EngineApplication
    Aufbau --> Start: initialize()
    Start --> Laeuft: run()
    Laeuft --> Laeuft: stepOnce(dt)
    Laeuft --> Neuladen: Live-Reload angefordert
    Neuladen --> Laeuft: neue Sitzung oder alte bei Fehler
    Laeuft --> Ende: Fenster geschlossen
    Ende --> [*]: close()
```

### Aufbau und Start

1. Der Konstruktor öffnet das Spielpaket (`game.vpak` oder `game.jar`), aber nur wenn keine lose `project.vjava.json` da ist. Dann entstehen Logger, Uhr, Eingabe, `EngineAPI` und `SceneGraph`.
2. `initialize()` legt den Render-Modus fest, öffnet die Fenster und startet die Pipeline.
3. Der `GameHost` startet. Er liest das Projekt, übersetzt die Java-Blöcke, legt Ton, Schriften und Screens an und springt zum Startlabel oder ins Hauptmenü.
4. Nur im Studio startet danach die `StudioBridge`.
5. Zuletzt werden die JAR-Dateien aus `plugins/` geladen.

Das Laden zeigt einen Fortschritt im Startbildschirm. Auf macOS startet sich das Programm bei Bedarf einmal neu mit `-XstartOnFirstThread`, weil Fenster dort nur auf dem ersten Thread erlaubt sind.

### Ende

`close()` räumt in dieser Reihenfolge auf: Spiel, Studio, Pipeline, Eingabe, Fenster, Plugins, Klassenlader, Spielpaket. Das Spiel sichert dabei die spielstandübergreifenden Werte und die Einstellungen.

## Reihenfolge in einem Frame

Ein Frame ist ein Durchlauf der Hauptschleife. `stepOnce(dt)` macht immer dasselbe in derselben Reihenfolge:

```mermaid
sequenceDiagram
    participant L as Hauptschleife
    participant I as InputManager
    participant C as GameClock
    participant G as GameHost
    participant S as StudioBridge
    participant R as Render-Pipeline
    L->>I: beginFrame, Fenster und Gamepads abfragen
    L->>G: onReload, falls angefordert
    L->>S: onReload, falls angefordert
    L->>C: advanceFrame(dt)
    loop 0 bis 15 feste Schritte zu 1/60 s
        L->>G: SceneGraph.update, dann update(1/60)
        L->>S: Updatables, dann update(1/60)
    end
    L->>R: beginFrame
    L->>R: renderSceneGraph
    R->>G: renderUi
    L->>R: endFrame und Anzeige
    L->>S: Studio-Fenster zeichnen
    L->>I: endFrame, oder holdFrame ohne festen Schritt
```

Drei Folgen für deinen Code:

- **Ein Frame kann keinen, einen oder mehrere Schritte enthalten.** Tastendrücke gehen dabei nicht verloren. Ohne Schritt behält `holdFrame` sie für den nächsten Frame.
- **Lange Pausen werden gekappt.** Die Uhr nimmt höchstens 0,25 Sekunden pro Frame an und macht höchstens 15 Schritte. Der Rest verfällt. So läuft das Spiel nach einem Hänger nicht im Zeitraffer weiter.
- **`renderUi` läuft nur mit der 2D-Pipeline.**

### Reihenfolge im Spiel

Innerhalb eines festen Schritts arbeitet `GameRuntimeCoordinator` so:

1. Studio: Skriptdateien auf Änderungen prüfen.
2. Steuerung der 3D-Bühne anwenden.
3. Skript weiterführen (`ScriptSession.update`), dabei auch `@EveryFrame`-Methoden, Zeitgeber, 3D-Simulation und Zwischensequenzen.
4. Automatisches Speichern prüfen.
5. Ton, Animationen, Übergänge, 2D-Bewegung, Lippenbewegung.
6. `@Draw`-Methoden. Sie bekommen die Eingabe als Erste.
7. Globale Tasten und Gamepad.
8. Dialog- und Overlay-Screens abgleichen, Untertitel und Hinweise.
9. Screens aktualisieren.
10. Klicks auf 2D-Figuren (`@OnClick`).
11. Eingabe der 3D-Bühne lesen. Erst hier darf ein Klick den Dialog weiterschalten.

Die Reihenfolge erklärt, warum ein Klick auf einen Knopf keinen Dialog überspringt: Der Screen sieht ihn zuerst. Ist das Spiel pausiert, laufen nur noch die Screens.

## Renderpfade

```mermaid
flowchart LR
    SG["SceneGraph"] --> P2["RenderPipeline2D (MODE_2D und MODE_3D)"]
    S3["Stage3DRenderer"] -- "Stage3DBackdrop" --> P2
    UI["ScreenManager über renderUi"] --> P2
    P2 --> FBO["Zwischenbild in logischer Auflösung"]
    FBO --> PP["Nachbearbeitung"]
    PP --> LB["Einpassen mit Rändern"]
    LB --> W["Fenster"]
```

### 2D

`RenderPipeline2D` zeichnet zuerst in ein Zwischenbild mit der logischen Auflösung (Vorgabe 1920 × 1080). Erst danach wird es in das Fenster eingepasst. Bei anderem Seitenverhältnis entstehen Ränder in `#0d0e15`. Deine Koordinaten bleiben dadurch auf jedem Bildschirm gleich.

Die Ebenen liegen nach ihrem Z-Wert übereinander:

| Z-Wert | Konstante | Inhalt |
| :---: | :--- | :--- |
| -100 | `Z_BACKGROUND` | Hintergründe |
| 0 | `Z_MASTER` | Figuren |
| 100 | `Z_FOREGROUND` | Partikel und Wetter |
| 200 | `Z_SCREENS` | Dialogfenster und Anzeigen |
| 300 | `Z_OVERLAY` | Auswahlmenüs und Texteingabe |
| 400 | `Z_MODAL` | Hauptmenü, Speichern, Einstellungen |
| 500 | `Z_TOAST` | Kurze Meldungen |
| 1000 | `Z_INSPECTOR` | Studio-Werkzeuge |

Bildschirmwackeln wirkt nur unter Z-Wert 200. Text und Menüs bleiben also ruhig.

### 3D-Bühne

Die 3D-Bühne (`scene3d`) läuft **innerhalb** von `RenderPipeline2D`. `Stage3DBackdrop` zeichnet sie vor allen Ebenen. Solange sie sichtbar ist, werden 2D-Ebenen bis Z-Wert -100 ausgelassen, sonst läge das Hintergrundbild davor. Die Durchgänge sind: Schatten, Himmel, Szene, Leuchten (Bloom), Zusammensetzen.

Scheitert der 3D-Aufbau an der Grafikkarte, meldet die Engine „3D abgeschaltet“ und spielt in 2D weiter.

### `MODE_3D`

`renderMode: "3D"` und der Umschalter im Studio zeichnen dasselbe wie `MODE_2D`: Bühne, Figuren und Oberfläche. Der Wert sagt nur, dass das Projekt 3D nutzt. Ein Wechsel im laufenden Spiel behält Bühne und Filter. Ohne Fenster (`headless`) bleibt für `MODE_3D` der leere `RenderPipeline3DStub`. Die Klasse `RenderPipeline3D` existiert im Code, wird aber nirgends benutzt.

## Vom Skript zur Bühne

```mermaid
flowchart LR
    F[".vjava-Dateien"] --> Scan["ProjectScanner"]
    Scan --> Lex["VJavaLexer"]
    Lex --> Par["VJavaParser"]
    Par --> AST["VJavaAst.ProjectAst"]
    AST --> JC["JavaBlockCompiler"]
    AST --> RT["ScriptRuntime"]
    JC -- "übersetzte Blöcke" --> RT
    RT -- "show, scene, hide" --> SC["SceneController"]
    RT -- "play, stop, voice" --> AU["AudioEngine"]
    RT -- "Variablen" --> ST["StateStore"]
    SC --> GR["SceneGraph"]
    RT -- "aktiver Dialog, aktives Menü" --> UI["Screens"]
```

1. **Lesen:** `ProjectScanner` sammelt alle Skripte in alphabetischer Pfadreihenfolge. Bei doppelten Namen gewinnt die letzte Datei, mit Warnung.
2. **Verstehen:** Der Parser baut einen Syntaxbaum (AST, die Struktur des Skripts als Objekte).
3. **Übersetzen:** Java-Blöcke werden einmal beim Laden übersetzt, nicht erst beim Erreichen der Zeile.
4. **Ausführen:** `ScriptRuntime` ist ein Zustandsautomat. Er läuft bis zur nächsten Stelle, an der er warten muss, und gibt dann die Kontrolle zurück. Kein Thread wird blockiert.

| Zustand | Bedeutung |
| :--- | :--- |
| `READY` | bereit für die nächste Anweisung |
| `WAITING_DIALOGUE` | Dialogzeile wartet auf Weiter |
| `WAITING_MENU` | Auswahlmenü ist offen |
| `WAITING_INPUT` | Texteingabe ist offen |
| `PAUSING` | `pause` läuft |
| `EXPLORING` | freie Bewegung auf der Bühne |
| `ENDED` | Skript ist zu Ende |

Das Skript zeichnet nie selbst. Es ändert nur den Zustand der Bühne. Deshalb lässt sich ein Moment als Schnappschuss sichern und wiederherstellen, siehe [Speichern und Sicherheit](persistence-and-security.md).

Zum Schutz vor Endlosschleifen gibt es Grenzen: 100 000 Anweisungen am Stück, 1000 Durchläufe je Schleife ohne eigene Angabe und 128 verschachtelte Aufrufe. Für Schleifen in Java-Code gibt es keine solche Grenze.

## Ton

`AudioEngine` mischt vier Standardkanäle: `music`, `sound`, `voice` und `ambient`. Die hörbare Lautstärke ist Gesamtlautstärke mal Kanallautstärke. Jeder Kanal hat zwei Plätze, damit alte und neue Musik ineinander überblenden können. Fehlt ein Audiogerät, läuft der Mixer stumm weiter, damit Skripte nicht hängen bleiben. Die Stimme liefert zugleich die Lautstärke für die Lippenbewegung. Befehle: [Audio](../reference/statements/audio.md).

## Text und Oberfläche

- `TextTagParser` zerlegt Text mit Auszeichnungen wie `{b}`. `StyledTextLayout` bricht ihn um. `FontAtlas` zeichnet Schriftzeichen bei Bedarf in eine wachsende Textur bis 4096 × 4096.
- `ScreenManager` ordnet Screens nach Z-Wert. Ein modaler Screen (einer, der alles darunter sperrt) hält Eingaben von den Screens darunter fern.
- `ScreenAstBuilder` baut aus `screen`-Definitionen im Skript dieselben Bausteine, aus denen auch die eingebauten Menüs bestehen.

Einzelheiten: [UI-Elemente](../reference/ui/elements.md).

## Pakete

„Eingebaut“ heißt: Das laufende Spiel oder Studio benutzt es. „Bibliothek“ heißt: Die Klassen sind vorhanden und getestet, aber die Engine ruft sie nicht von selbst auf. Auch eingebaute Pakete enthalten einzelne Klassen, die nicht angeschlossen sind.

| Paket | Stand | Aufgabe |
| :--- | :--- | :--- |
| `de.swfdtf` | eingebaut | Einstiegspunkte `Main` und `StandaloneMain` |
| `de.swfdtf.core` | eingebaut | Anwendung, Uhr, Eingabe, Dienste, Plugins |
| `de.swfdtf.core.api` | Bibliothek | Oberfläche für getrennt geladene Plugins |
| `de.swfdtf.game` | eingebaut | Schnittstelle für eigene Java-Klassen |
| `de.swfdtf.math` | eingebaut | Vektoren, Farben, Transformationen, Zufall |
| `de.swfdtf.graphics` | eingebaut | 2D, 3D-Bühne, Text, Übergänge, Partikel |
| `de.swfdtf.parser` | eingebaut | Lexer, Parser, Skript-Laufzeit, Java-Übersetzer |
| `de.swfdtf.state` | eingebaut | Variablen, Zurückrollen, Spielstände, Sprachen |
| `de.swfdtf.audio` | eingebaut | Mixer, Decoder, Lippenbewegung, Vorlesen |
| `de.swfdtf.ui` | eingebaut | Screens, Bausteine, Spiel-Koordination |
| `de.swfdtf.tools` | eingebaut | Studio, Linter, Vorlagen, Export |
| `de.swfdtf.platform` | Desktop-Teil eingebaut, sonst Bibliothek | Plattformdienste |
| `de.swfdtf.lsp` | Werkzeug | Sprachserver für Editoren |
| `de.swfdtf.gameplay` | Werkzeug und Bibliothek | Werte, Inventar, Kampf |
| `de.swfdtf.narrative` | Werkzeug und Bibliothek | Story-Graph und Analyse |
| `de.swfdtf.assets` | überwiegend Bibliothek | Import-Datenbank und Importer |
| `de.swfdtf.git` | Bibliothek | Git-Funktionen |
| `de.swfdtf.ecs` | Bibliothek | Entity-Component-System (Objekte als Datentabellen) |
| `de.swfdtf.physics` | Bibliothek | 2D- und 3D-Physik |
| `de.swfdtf.world` | Bibliothek | Navigation, Tilemaps, Streaming |
| `de.swfdtf.ai` | Bibliothek | Verhalten von Figuren, Anbieter-Schnittstelle |
| `de.swfdtf.net` | Bibliothek | Netzwerk |
| `de.swfdtf.liveops` | Bibliothek | Einwilligung, Telemetrie, Mods |
| `de.swfdtf.vfx` | Bibliothek | Datengetriebene Effekte |
| `de.swfdtf.xr` | Bibliothek | VR-Bausteine gegen eine simulierte Laufzeit |

Alle Klassen findest du in der [API-Übersicht](../reference/api/pakete/index.md).

## Regeln, die Tests erzwingen

`ArchitectureGuardTest` bricht den Build ab, wenn eine Regel verletzt ist:

- Pakete importieren nur, was die Abhängigkeitstabelle im Test erlaubt.
- `state` kennt weder `parser` noch `ui`, `tools`, `core`, `audio` oder `git`.
- Kein `java.awt` und kein `javax.imageio` in Engine und Demo.
- Nur `IRenderPipeline` trägt das Präfix `I`.

Diese Regeln gelten dem Quellcode der Engine. Was für dein Projekt gilt, steht unter [Plattformgrenzen](platform-constraints.md).

## Was vorbereitet, aber nicht angeschlossen ist

| Baustein | Stand |
| :--- | :--- |
| `EngineKernel` | Beispielhafte Umsetzung eines geregelten Starts der Teilsysteme. Der Start läuft weiter über `EngineApplication`. |
| `FrameDriver` | Schnittstelle für Schleifen, die das Betriebssystem oder der Browser antreibt. `EngineApplication` nutzt sie nicht. |
| Vulkan-Backend | Liegt hinter einer Schnittstelle. Gespielt wird mit OpenGL. |
| `RenderPipeline3D` | Wird nirgends erzeugt. |

Die Hintergründe stehen in [Studien, ADRs und RFCs](studies-and-rfcs.md).

## Siehe auch

- [Warum eine hybride Sprache](hybrid-dsl-design.md)
- [Plattformgrenzen](platform-constraints.md)
- [Leistung](performance-guide.md)
- [Assets und Konventionen](../reference/assets-and-conventions.md)
