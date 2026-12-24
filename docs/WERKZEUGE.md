# KAGAYAKI-Werkzeuge: Studio, Debugger, Kommandozeile, Plattformen

Wie du KAGAYAKI in dein Projekt einbindest, steht in [BIBLIOTHEK.md](BIBLIOTHEK.md). Wie du ein Spiel verpackst
und mit Plugins erweiterst, steht in [PACKAGING_AND_MODDING.md](PACKAGING_AND_MODDING.md).

## Spiel und Studio starten

| Weg | Spiel (Standalone) | Studio |
| :--- | :--- | :--- |
| Gradle-Plugin | `./gradlew run` | `./gradlew runStudio` |
| Engine-Repository | `./gradlew runStandalone` | `./gradlew runStudio` |
| Java direkt | `de.swfdtf.Main --project <Ordner>` | `de.swfdtf.Main --studio --project <Ordner>` |

Ohne `--studio` öffnet `de.swfdtf.Main` nur das Spielfenster. Das Studio besteht aus dem Studio-Fenster und der
Live-Vorschau. Unter macOS braucht jeder direkte Java-Aufruf mit Fenster `-XstartOnFirstThread`.

Weitere Schalter von `de.swfdtf.Main`: `--create-template <Ordner>` (Vorlagenprojekt anlegen und starten),
`--mode 2D|3D`, `--headless`, `--smoke-test` und `--benchmark-suite`.

## Studio

Die Werkzeugleiste bietet Hauptmenü, Neues Projekt, Speichern, Run Lint, Flow-Graph, Step Into, Step Over,
Continue, Reload, die Umschaltung 2D/3D, Export und die Befehlspalette.

| Bereich | Inhalt |
| :--- | :--- |
| Projekt, Editor, Assets | `.vjava`-Dateien bearbeiten, Asset-Vorschau, unbenutzte Assets aufräumen (mit Rückgängig), „Importieren…“ kopiert eine `.vjava`-Datei ins Projekt |
| Statische Analyse, Flow-Graph | Lint-Meldungen mit Sprung zur Zeile, One-Click Auto-Fix, Story-Graph (Klick auf ein Label springt dorthin) |
| Variablen, Debugger | Zustandsvariablen live ansehen und ändern, Debugger-Status |
| Konsole | Ausgaben von Studio und Engine |

Die **Befehlspalette** (`Ctrl+Shift+P`) enthält außerdem:

- Run Release PreFlight (Prüfung vor dem Export)
- Multi-Instanz-Test (Server und 3 Clients, Ausgaben in der Konsole)
- KIR-Explorer (Zwischencode und Optimierungs-Passes des offenen Skripts)
- Zielprofil wählen (Geräte-Simulation)
- Auf Gerät ausführen (Android, siehe [Plattformen](#plattformen))

### Tastenkürzel

| Fenster | Taste | Wirkung |
| :--- | :--- | :--- |
| Studio | `F1` | Hilfe ein/aus |
| Studio | `Esc` | Dialog schließen |
| Studio | `Ctrl+Shift+P` | Befehlspalette |
| Studio | `Ctrl+S` | Speichern und Lint |
| Studio | `Tab` / `Shift+Tab` | Fokus weiter / zurück |
| Studio | `F8` | Barrierefreiheits-Inspektor |
| Vorschau | `Shift+R` | Live Reload |
| Vorschau | `Shift+I` | Style-Inspektor |
| Vorschau | `Shift+C` | Koordinaten-Picker |
| Vorschau | `D` | Live-Regisseur |

Das Studio verwendet auch unter macOS die Taste `Ctrl`.

Die Klassen unter `de.swfdtf.tools` und `de.swfdtf.ui` enthalten weitere Bausteine (zum Beispiel Timeline-,
Kurven-, Git-Diff-, Merge-, Partikel- und Welt-Editoren). Sie sind noch nicht in das Studio-Fenster eingebaut und
deshalb hier nicht beschrieben.

## Debugger

### Im Studio

**Step Into**, **Step Over** und **Continue** steuern das laufende Skript. Variablen änderst du in der rechten
Spalte. Breakpoints lassen sich in der Studio-Oberfläche noch nicht setzen; dafür nutzt du den Debug-Adapter.

### Debug-Adapter (DAP)

`de.swfdtf.lsp.VJavaDebugAdapter` spricht das Debug Adapter Protocol, über Standard-Ein-/Ausgabe oder mit
`--socket <Port>` (nur lokal).

- `launch` mit `program` (Projektordner oder `.vjava`-Datei) startet eine eigene Laufzeit für das Skript.
- Breakpoints mit Bedingung und Trefferzahl, Step Into/Over/Out, Continue.
- Variablen, Aufrufstapel, Ausdrücke auswerten, Schritte zurück.
- Breakpoints gelten für Anweisungen auf oberster Ebene eines Labels. In `if`- oder `menu`-Blöcken rücken sie
  zur nächsten solchen Anweisung.
- `attach` an ein bereits laufendes Spiel funktioniert beim Start über die Kommandozeile nicht.

## Kommandozeilenwerkzeuge

### Aufrufen

Die Werkzeuge sind Java-Klassen in der Bibliothek. Mit Gradle legst du dafür einen Task in `build.gradle` an:

```groovy
tasks.register('vjtool', JavaExec) {
    classpath = sourceSets.main.runtimeClasspath
    mainClass = providers.gradleProperty('tool')
}
```

```bash
./gradlew vjtool -Ptool=de.swfdtf.tools.FormatterCli --args="--check project"
```

Mit Maven:

```bash
mvn compile exec:java -Dexec.mainClass=de.swfdtf.tools.FormatterCli -Dexec.args="--check project"
```

Server für Editoren (LSP, DAP, MCP) startest du direkt mit `java -cp <Klassenpfad> <Klasse>`, damit keine
Ausgaben des Build-Werkzeugs das Protokoll stören.

### Projekt prüfen und exportieren: `de.swfdtf.tools.StudioCliRunner`

| Befehl | Wirkung |
| :--- | :--- |
| `lint <Projekt>` | Skripte prüfen |
| `preflight <Projekt>` | Prüfung vor dem Export |
| `story-lint <Projekt>` | unerreichbare Story-Teile und unerfüllbare Bedingungen ab Label `start` |
| `flow-graph <Projekt> <Datei>` | Story-Graph als Mermaid, bei Endung `.dot` als Graphviz |
| `standalone-build <Projekt> <Ordner>` | Export, siehe [Packaging](PACKAGING_AND_MODDING.md) |
| `release-check <Projekt>` | Release-Bereitschaft |
| `html-report <Projekt> <Datei>` | HTML-Übersicht |
| `perf-budget <Projekt>` | Performance-Budget eines automatischen Durchlaufs |
| `mod-sdk <Projekt> <Ordner>` | Mod-SDK erzeugen |
| `port <Projekt> --target android [--run] [--adb <Pfad>]` | Portierung prüfen, mit `--run` per ADB installieren |
| `import --all [--fail-on-warning] [--project <Ordner>]` | alle Assets importieren |
| `--list` / `--explain <Code>` | Diagnosecodes auflisten / erklären |

Exit-Code `0` bedeutet Erfolg, `1` Fehler oder Befunde, `2` falscher Aufruf.

### Weitere Werkzeuge

| Klasse | Aufruf | Zweck |
| :--- | :--- | :--- |
| `de.swfdtf.tools.CreateProjectCli` | `[--dir …] [--template …] [--with-main] [--java-dir …]` | Projekt anlegen |
| `de.swfdtf.tools.FormatterCli` | `[--check] [--diff] [--stdin] [--root <Ordner>] <Pfad>…` | `.vjava` formatieren |
| `de.swfdtf.tools.NarrativeLintCli` | `<Projekt>` | Story-Lint (Repository: `./gradlew checkNarrative`) |
| `de.swfdtf.tools.DocTestRunner` | `<Datei oder Ordner>` | `vjava`-Beispiele in `///`-Kommentaren ausführen (nur Kernsprache) |
| `de.swfdtf.tools.FormatterPlayground` | `[Port]` | lokale Seite zum Ausprobieren der Formatter-Optionen (Port 8765), Sprach-Tour unter `/tour` |
| `de.swfdtf.tools.VJavaPreCommitHooks` | `<Repository>` | gestagte `.vjava`-Dateien vor dem Commit prüfen |
| `de.swfdtf.tools.LicenseHeaderLint` | `[--fix] [--header <Datei>] <Projekt>` | Lizenzköpfe prüfen und ergänzen |
| `de.swfdtf.graphics.ShaderValidatorCli` | `[--engine-core] [--external] [Dateien…]` | Shader prüfen |
| `de.swfdtf.ui.UiAccessibilityAuditRunner` | `--project <Ordner> [--out <Datei>]` | Kontrast und Touch-Ziele prüfen |
| `de.swfdtf.parser.VJavaPackageResolver` | `<manifest.json>` | Paketversionen auflösen (`vjava.lock`) |
| `de.swfdtf.lsp.VJavaLanguageServer` | `[--stdio]` oder `--socket <Port>` | Language Server |
| `de.swfdtf.lsp.VJavaMcpServer` | `<Projekt>` | lesender MCP-Server (Projektüberblick, Symbole, Story-Graph) |

## Editoren

**IntelliJ** (Plugin im Ordner `plugin/` des Repositorys): Syntax-Hervorhebung, Navigation und Verwendungssuche,
Formatierung, Struktur-Ansicht, Inspektionen, Werkzeugfenster für Dialog-Vorschau und Story-Graph,
Run-Konfigurationen für Studio und Standalone (nur mit Java-Plugin) sowie Skript-Debugging über den Debug-Adapter. Findet das Plugin
keinen Engine-Build, trägst du beim Debuggen den Klassenpfad unter „Engine classpath“ ein.

**VS Code** (Ordner `editors/vscode/`): Sprachkonfiguration und Snippets für `.vjava`. Die Erweiterung startet
weder Language Server noch Debugger.

## Plattformen

### Desktop

Das Gradle-Plugin bringt die Natives für Windows, macOS und Linux (x64, arm64) mit. Beim Start gilt:

- Unter Linux nutzt die Engine Wayland, wenn die Sitzung alles Nötige bietet, sonst X11 bzw. XWayland.
- Unter macOS startet sich die Engine bei Bedarf selbst mit `-XstartOnFirstThread` neu.
- Unter Windows werden lange Projektpfade unterstützt.
- Die Logdatei liegt unter macOS in `~/Library/Logs/KAGAYAKI`, unter Windows in `%LOCALAPPDATA%\KAGAYAKI\Logs`,
  unter Linux in `~/.local/state/KAGAYAKI/logs` (bzw. unter `XDG_STATE_HOME`).
- Für Zeichen, die der Spielschrift fehlen, greift die Engine auf Systemschriften zurück. Ist die Steam-Bibliothek
  vorhanden, reagiert das Spiel auch auf das Steam-Overlay.
- Den Startbildschirm stellst du im `startup:`-Block der `main.vjava` ein. Im 3D-Modus erscheint er nicht.

Nur bei `de.swfdtf.StandaloneMain` (exportierte Spiele, `runStandalone`), nicht bei `run` des Gradle-Plugins:

- In einer Gamescope-Sitzung (Steam Deck) wird VSync eingeschaltet.
- Bei Steam Remote Play, Sunshine oder Windows-Remotedesktop wird die Schrift vergrößert.

### Android

Die Engine baut **kein** APK. `port … --target android` und „Auf Gerät ausführen“ prüfen das Projekt und
installieren ein fertiges APK per ADB. In `kagayaki.toml`:

```toml
[android]
application_id = "com.example.meinspiel"
apk = "dist/android/app-debug.apk"
```

`de.swfdtf.tools.AndroidWrapperGenerator` erzeugt aus einem Projekt und dem Web-Build ein Gradle-Projekt mit einer
WebView-Hülle (minSdk 29). Dafür gelten `application_id` (Standard `io.github.swfdtf.<Projektordner>`), `name`,
`version` und `orientation` (`landscape` oder `portrait`, Standard `landscape`), jeweils unter `[android]` und
überschrieben durch `[platform.android]`. Im Engine-Repository baut `buildAndroid` daraus APK und AAB, siehe
[BUILD.md](BUILD.md).

### Browser

Der Web-Export ist ein Task im Engine-Repository und noch experimentell:

```bash
./gradlew webBuild -PwebProject=<Ordner>
```

Das Ergebnis liegt in `build/web/`. Gebaut wird die Web-Anwendung `demo-vn` mit dem angegebenen Projekt, mit Ton und
Schnellspeicherstand im Browser. Getestet wird mit Playwright in Chromium, Firefox und WebKit, nicht in Google
Chrome oder Safari.

### Cross-Build

`./gradlew buildTarget -Ptarget=<os-arch>` (Engine-Repository) plant einen Build unter `build/targets/`. Er
erzeugt noch kein fertiges Programm für die Zielplattform.
