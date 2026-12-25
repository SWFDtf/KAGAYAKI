# Werkzeuge und Linting einrichten

Du hast ein Spielprojekt und willst Fehler finden, bevor du es startest: im Editor, beim Commit und in der CI. CI heißt, dass ein Server jede Änderung automatisch prüft. Diese Anleitung richtet Formatter, Linter, Language Server und Debugger ein.

## Voraussetzungen

- ein JDK ab Version 21
- ein vJava-Projekt mit `project.vjava.json`, hier der Ordner `project`
- die Engine als JAR-Datei oder als Gradle- oder Maven-Projekt, siehe [KAGAYAKI als Bibliothek nutzen](use-as-library.md)

Die Beispiele nutzen die JAR-Datei `kagayaki-all.jar`. Im Repository der Engine baust du sie so:

```bash
./gradlew releaseAllJar -PkagayakiVersion=1.5.0
cp build/release/kagayaki-1.5.0-all.jar kagayaki-all.jar
```

In einem eigenen Gradle-Projekt brauchst du keine JAR-Datei. Trage einmal diese Aufgabe in `build.gradle` ein:

```groovy
tasks.register('vjtool', JavaExec) {
    classpath = sourceSets.main.runtimeClasspath
    mainClass = providers.gradleProperty('tool')
}
```

| Statt | Schreibst du |
| :--- | :--- |
| `java -cp kagayaki-all.jar <Klasse> <Argumente>` | `./gradlew vjtool -Ptool=<Klasse> --args="<Argumente>"` |
| dasselbe mit Maven | `mvn compile exec:java -Dexec.mainClass=<Klasse> -Dexec.args="<Argumente>"` |

Für Language Server und Debugger nimmst du immer `java` direkt. Ausgaben von Gradle oder Maven würden ihr Protokoll stören.

## Skripte formatieren

Schreibe alle Dateien einheitlich um:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.FormatterCli project
```

Prüfe nur, ohne etwas zu ändern:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.FormatterCli --check project
java -cp kagayaki-all.jar de.swfdtf.tools.FormatterCli --diff project
```

| Option | Wirkung |
| :--- | :--- |
| ohne Option | Formatiert die Dateien und schreibt `formatiert: <Datei>`. |
| `--check` | Ändert nichts. Exitcode `1`, wenn eine Datei abweicht. |
| `--diff` | Ändert nichts und zeigt die Unterschiede. |
| `--stdin` | Liest den Text von der Standardeingabe. |
| `--root <Ordner>` | Legt fest, ab welchem Ordner der Formatter seine Konfiguration sucht. |

Der Stil steht in `.vjavafmt.toml` im Projektordner. Ohne Datei gelten die Standardwerte.

```toml
width = 100
indent = 4
brace_style = "same_line"
dialogue_wrap = false
max_blank_lines = 2
```

Alle Schlüssel und Grenzen: [`.vjavafmt.toml`](../reference/config-and-file-formats.md#vjavafmttoml).

## Projekt linten

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner lint project
```

Exitcode `0` heißt: kein Fehler. `1` heißt: mindestens ein Fehler.

Einen Code nachschlagen:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner --explain MISSING_JUMP_TARGET
```

Regeln stellst du in `.vjavalint.json` im Projektordner ein:

```json
{
  "rules": {
    "UNREACHABLE_LABEL": "off",
    "UNDEFINED_SPEAKER": "error"
  }
}
```

`lint` prüft Typfehler der Kernsprache nicht. Diese siehst du im Editor über den [Language Server](#language-server-und-debugger-starten). Alle Codes stehen in [Diagnosen und Lint-Regeln](../reference/diagnostics-and-lints.md).

### Story prüfen

Der Story-Lint findet Sackgassen und unerreichbare Teile:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.NarrativeLintCli project
```

Er beginnt beim Label `start`. Labels, die mit `ending` beginnen, gelten als Ende.

## Berichte für SARIF und GitHub erzeugen

SARIF ist ein Dateiformat für Prüfergebnisse, das GitHub und viele Editoren lesen. Für SARIF, JSON und GitHub-Annotationen gibt es keinen fertigen Befehl. Du brauchst dieses kleine Programm. Speichere es als `LintProject.java`:

```java
import de.swfdtf.tools.SarifExporter;
import de.swfdtf.tools.VJavaDiagnostic;
import de.swfdtf.tools.VJavaGithubAnnotations;
import de.swfdtf.tools.VJavaLintEngine;
import de.swfdtf.tools.VJavaLinter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class LintProject {
    public static void main(String[] args) throws Exception {
        List<VJavaDiagnostic> found = VJavaLintEngine.run(Path.of(args[0]));
        Files.writeString(Path.of("vjava-lint.sarif"), SarifExporter.toSarif(found, "1.5.0"));
        Files.writeString(Path.of("vjava-lint.json"), SarifExporter.toJson(found));
        System.out.print(VJavaGithubAnnotations.annotations(found));
        boolean failed = found.stream().anyMatch(d -> d.severity() == VJavaLinter.Severity.ERROR);
        System.exit(failed ? 1 : 0);
    }
}
```

Starte es ohne eigenen Übersetzungsschritt:

```bash
java -cp kagayaki-all.jar LintProject.java project
```

Die Ausgabe besteht aus Zeilen, die GitHub Actions direkt an der Codezeile anzeigt:

```text
::warning file=main.vjava,line=5,col=1,title=invalid-move-duration::<Meldung>
```

`file` gilt ab dem Projektordner. Damit GitHub die Datei findet, muss das Projekt im Stammordner des Repositorys liegen.

Dieses Programm liest `.vjavalint.toml` und den Kommentar `vjlint:allow(<Regel>)`. `lint` und Studio kennen beide nicht. Wie du sie schreibst, steht unter [Regeln einstellen und unterdrücken](../reference/diagnostics-and-lints.md#regeln-einstellen-und-unterdrücken).

## In der CI prüfen

Dieser Ablauf für GitHub Actions nutzt ein Gradle-Projekt mit der Aufgabe `vjtool`. Speichere ihn als `.github/workflows/vjava.yml`:

```yaml
name: vJava prüfen
on: [push, pull_request]

jobs:
  lint:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - name: Format prüfen
        run: ./gradlew vjtool -Ptool=de.swfdtf.tools.FormatterCli --args="--check project"
      - name: Lint
        run: ./gradlew vjtool -Ptool=de.swfdtf.tools.StudioCliRunner --args="lint project"
      - name: Story-Lint
        run: ./gradlew vjtool -Ptool=de.swfdtf.tools.NarrativeLintCli --args="project"
```

Jeder Schritt stoppt bei Exitcode `1`.

Für den SARIF-Bericht legst du `LintProject.java` nach `src/main/java` und ergänzt diese Schritte. Der Job braucht dazu das Recht `security-events: write`.

```yaml
      - name: SARIF-Bericht
        run: ./gradlew vjtool -Ptool=LintProject --args="project"
      - name: SARIF hochladen
        if: always()
        uses: github/codeql-action/upload-sarif@v3
        with:
          sarif_file: vjava-lint.sarif
```

In anderen CI-Systemen rufst du dieselben Befehle auf und wertest den Exitcode aus.

## Vor jedem Commit prüfen

Ein Pre-Commit-Hook ist ein Skript, das Git vor jedem Commit startet. Dieser Hook prüft nur `.vjava`-Dateien, die du zum Commit vorgemerkt hast.

Lege `.git/hooks/pre-commit` an. Trage bei `-cp` den absoluten Pfad zu deiner JAR-Datei ein:

```sh
#!/bin/sh
# vjava-pre-commit
exec java -cp '/pfad/zu/kagayaki-all.jar' de.swfdtf.tools.VJavaPreCommitHooks "$(git rev-parse --show-toplevel)"
```

Mache die Datei ausführbar:

```bash
chmod +x .git/hooks/pre-commit
```

Oder installiere den Hook aus Java. Das klappt nur auf Systemen mit POSIX-Dateirechten, also unter Linux und macOS. Einen fremden Hook überschreibt der Aufruf nicht.

```java
import de.swfdtf.tools.VJavaPreCommitHooks;
import java.nio.file.Path;

static void installHook() throws Exception {
    VJavaPreCommitHooks.install(Path.of("."), "java", "/pfad/zu/kagayaki-all.jar");
}
```

| Fund | Was der Hook tut |
| :--- | :--- |
| Syntaxfehler | Er zeigt Datei und Fehler und blockiert den Commit. |
| Datei nicht formatiert | Er formatiert sie und blockiert den Commit. Merke die Datei mit `git add` neu vor und committe noch einmal. |
| alles in Ordnung | Er meldet `vjava-pre-commit: <Zahl> Dateien geprüft` und lässt den Commit zu. |

## Language Server und Debugger starten

Der Language Server liefert dem Editor Fehler, Vorschläge und Sprünge zur Definition. Das Protokoll heißt LSP. Der Debug-Adapter hält dein Skript an Haltepunkten an, sein Protokoll heißt DAP. Dein Editor startet beide selbst:

```bash
java -cp kagayaki-all.jar de.swfdtf.lsp.VJavaLanguageServer --stdio
java -cp kagayaki-all.jar de.swfdtf.lsp.VJavaDebugAdapter --stdio
```

| Argument | Gilt für | Wirkung |
| :--- | :--- | :--- |
| `--stdio` | beide | Spricht über Ein- und Ausgabe. Das ist der Standard. |
| `--socket <Port>` | beide | Wartet auf eine Verbindung vom eigenen Rechner. |
| `--connect <Host>:<Port>` | Language Server | Verbindet sich mit einem wartenden Editor. |
| `--engine-api <Klasse>` | Language Server | Nutzt eine andere Klasse als Quelle für die Engine-API. |

`--socket` und `--connect` müssen als erstes Argument stehen.

Die nächsten Abschnitte richten die Editoren ein. Die Pakete baust du im Repository der Engine. `<repo>` steht für dessen Ordner.

```bash
./gradlew compileJava processResources installDist
./gradlew -p plugin buildPlugin packageMultiIde
```

Die Pakete liegen danach in `plugin/build/distributions`.

| Datei | Editor |
| :--- | :--- |
| `vjava-plugin-1.1.0.zip` | IntelliJ IDEA ab 2024.3 |
| `vjava-vscode-1.1.0.vsix` | VS Code, Cursor, VSCodium ab 1.85 |
| `vjava-neovim-treesitter-1.1.0.zip` | Neovim ab 0.10 |
| `vjava-textmate-bundle-1.1.0.zip` | Sublime Text, Eclipse, andere JetBrains-Editoren, `bat` |

## IntelliJ IDEA

1. Öffne **Settings → Plugins**.
2. Klicke auf das Zahnrad und wähle **Install Plugin from Disk**.
3. Wähle `vjava-plugin-1.1.0.zip` und starte die IDE neu.

Zum Ausprobieren ohne Installation startest du eine zweite IDE:

```bash
./gradlew -p plugin runIde -Pvjava.openProject=demo/project
```

Das Plugin prüft den Code selbst und braucht dafür keinen Language Server.

- **Formatieren:** „Reformat Code“ nutzt denselben Formatter wie die Kommandozeile und liest `.vjavafmt.toml`. Unter **Settings → Editor → Code Style → vjava** kannst du mit „Use these settings instead of .vjavafmt.toml“ eigene Werte erzwingen.
- **Prüfungen:** „Unused variable“, „Unreachable label“ und „Deprecated usage“ sind eingeschaltet. Unbenutzte Variablen löscht ein Quick-Fix.
- **Starten:** Klicke auf das Startsymbol neben einem Label. Du wählst das Spiel (Standalone) oder das Studio.
- **Debuggen:** Setze Haltepunkte am Rand und starte eine Konfiguration vom Typ „vJava Debug“. Findet das Plugin die Engine nicht, trage bei **Engine classpath** den Pfad zu `kagayaki-all.jar` ein.

## VS Code, Cursor und VSCodium

Installiere die Erweiterung:

```bash
code --install-extension plugin/build/distributions/vjava-vscode-1.1.0.vsix
```

Für Cursor heißt der Befehl `cursor`, für VSCodium `codium`.

Trage den Klassenpfad in `settings.json` ein:

```json
{
  "vjava.lsp.enabled": true,
  "vjava.javaPath": "java",
  "vjava.engineClasspath": "/pfad/zu/kagayaki-all.jar"
}
```

Lässt du `vjava.engineClasspath` leer, sucht die Erweiterung nur nach `build/classes/java/main` im geöffneten Ordner. Das klappt im Repository der Engine nach dem Bauen.

Unten rechts zeigt die Statusleiste, was läuft:

| Anzeige | Bedeutung |
| :--- | :--- |
| `vJava LSP` | Der Language Server läuft. |
| `vJava (TextMate)` | Der Server ist aus oder die Engine wurde nicht gefunden. Es gibt nur Farben. |
| `vJava (Fallback)` | Der Server ist beendet oder nicht gestartet. |

Mit Server bekommst du Fehleranzeige, Hinweise beim Überfahren, Sprung zur Definition, Verweise, Vorschläge und Formatierung. Umbenennen und Schnellkorrekturen kann der Server, die Erweiterung bindet sie aber nicht an.

Zum Debuggen legst du `.vscode/launch.json` an:

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "vjava",
      "request": "launch",
      "name": "vJava debuggen",
      "program": "${workspaceFolder}/project",
      "entryLabel": "start"
    }
  ]
}
```

Die Erweiterung schlägt den Schlüssel `startLabel` vor. Der Debug-Adapter liest aber nur `entryLabel`. Zeigt VS Code dafür eine Warnung, kannst du sie übergehen.

Im Ordner `editors/vscode` liegt eine zweite, kleinere Erweiterung. Sie enthält nur Spracheinstellungen und Textbausteine, keinen Language Server.

## Neovim

Entpacke `vjava-neovim-treesitter-1.1.0.zip`. Der Ordner `neovim-vjava` enthält das Plugin. Trage in `init.lua` ein:

```lua
vim.opt.runtimepath:append("/pfad/zu/neovim-vjava")

require("kagayaki_vjava").setup({
  java_path = "java",
  engine_classpath = "/pfad/zu/kagayaki-all.jar",
})
```

Öffne eine `.vjava`-Datei. Das Plugin startet den Server mit dem Ordner, in dem `project.vjava.json`, `build.gradle` oder `.git` liegt. Ohne `engine_classpath` sucht es in diesem Ordner nach `build/classes/java/main`.

Ob der Server läuft, zeigt `:lua vim.print(vim.lsp.get_clients())`.

### Farben mit Tree-sitter

Tree-sitter zerlegt Code für die Farbgebung. Der Ordner `tree-sitter-vjava` enthält die Grammatik, aber keinen fertigen Parser. Erzeuge ihn einmal:

```bash
cd tree-sitter-vjava
tree-sitter generate
tree-sitter build --output vjava.so
```

Kopiere dann `vjava.so` in einen Ordner `parser/` und die vier Dateien aus `queries/` in einen Ordner `queries/vjava/` deines Neovim-Pfads. Schalte die Farben ein:

```lua
vim.api.nvim_create_autocmd("FileType", {
  pattern = "vjava",
  callback = function() vim.treesitter.start() end,
})
```

### Debugger

Das Plugin richtet keinen Debugger ein. Nutzt du `nvim-dap`, trägst du den Adapter selbst ein:

```lua
local dap = require("dap")
dap.adapters.vjava = {
  type = "executable",
  command = "java",
  args = { "-cp", "/pfad/zu/kagayaki-all.jar", "de.swfdtf.lsp.VJavaDebugAdapter", "--stdio" },
}
dap.configurations.vjava = {
  {
    type = "vjava",
    request = "launch",
    name = "vJava debuggen",
    program = "${workspaceFolder}/project",
    entryLabel = "start",
  },
}
```

## Sublime Text, Eclipse und andere

### TextMate-Bundle

Das Bundle liefert Farben und Kommentarzeichen, aber keine Fehleranzeige. Entpacke `vjava-textmate-bundle-1.1.0.zip`. Der Ordner heißt `vjava.tmbundle`.

| Programm | Einrichtung |
| :--- | :--- |
| Sublime Text | Kopiere `vjava.tmbundle` in den Ordner `Packages`. |
| PyCharm, CLion, WebStorm | Öffne **Settings → Editor → TextMate Bundles** und füge den Ordner hinzu. |
| Eclipse mit TM4E | Füge die Grammatik aus `vjava.tmbundle/Syntaxes` in den TextMate-Einstellungen hinzu. |
| `bat` | Kopiere die Grammatik in `$(bat --config-dir)/syntaxes/` und starte `bat cache --build`. |

### Language Server in Sublime Text

Mit dem Paket „LSP“ für Sublime Text trägst du den Server in dessen Einstellungen ein. Der `selector` muss zum Scope der Grammatik passen:

```json
{
  "clients": {
    "vjava": {
      "enabled": true,
      "command": ["java", "-cp", "/pfad/zu/kagayaki-all.jar", "de.swfdtf.lsp.VJavaLanguageServer", "--stdio"],
      "selector": "source.vjava"
    }
  }
}
```

### Language Server in Eclipse

Die Engine schreibt den Quelltext eines Eclipse-Plugins, das den Server über LSP4E startet:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.AdditionalIdeClients eclipse-vjava /pfad/zu/kagayaki-all.jar
```

Importiere den Ordner `eclipse-vjava` in Eclipse als Plugin-Projekt und starte es von dort.

### Webseiten und GitHub

- `editors/highlighting` enthält Farben für Prism (`prism-vjava.js`) und Shiki (`vjava.shiki.json`) sowie zwei Farbschemata.
- `editors/linguist` enthält die Sprachbeschreibung für GitHub. Die Zeile aus `gitattributes` gehört in deine Datei `.gitattributes`.

## Troubleshooting

| Problem | Ursache | Lösung |
| :--- | :--- | :--- |
| `lint` meldet Warnungen, zeigt sie aber nicht | Einzelne Befunde erscheinen nur, wenn ein Fehler dabei ist. | Öffne das Projekt im Studio oder nutze `LintProject.java`. |
| `Unknown Studio CLI command: <Befehl>` | Der Befehl ist falsch geschrieben. | Prüfe die Liste unter [`StudioCliRunner`](../reference/cli-and-build-tasks.md#studioclirunner). |
| `.vjavalint.json` wirkt nicht | Die Datei enthält ungültiges JSON, oder der Schlüssel ist eine VJ-Nummer. | Prüfe Kommas und Klammern. Nutze den Lint-Code, zum Beispiel `UNREACHABLE_LABEL`. |
| `vjlint:allow` wirkt nicht | `lint` und Studio lesen den Kommentar nicht. | Nutze `.vjavalint.json` oder `LintProject.java`. |
| `lint` ist sauber, der Editor zeigt Typfehler | `lint` prüft die Typen der Kernsprache nicht. | Behebe die Fehler aus dem Editor. Sie sind echt. |
| Formatter: `keine .vjava-Datei: <Pfad>` | Der Pfad zeigt auf eine andere Dateiart. | Gib einen Ordner oder eine `.vjava`-Datei an. |
| Formatter: `Zeitlimit überschritten` | Eine Datei braucht länger als 30 Sekunden. | Teile die Datei auf. |
| Editor und `FormatterCli --check` sind uneinig | Der Language Server rückt immer mit 4 Leerzeichen ein und liest `.vjavafmt.toml` nicht. | Formatiere vor dem Commit mit `FormatterCli`. |
| Commit wird jedes Mal blockiert | Der Hook hat Dateien formatiert, aber sie sind nicht neu vorgemerkt. | Führe `git add` für die genannten Dateien aus. |
| Hook startet nicht | Die Datei ist nicht ausführbar oder heißt anders als `pre-commit`. | Prüfe Name und Rechte. |
| `fremder pre-commit-Hook vorhanden, Installation abgebrochen` | Es gibt schon einen anderen Hook. | Trage den Aufruf von Hand in deinen Hook ein. |
| VS Code zeigt nur `vJava (TextMate)` | Die Erweiterung findet die Engine nicht. | Setze `vjava.engineClasspath` und starte „vJava: Language Server neu starten“. |
| VS Code zeigt `vJava (Fallback)` | Der Server ist abgestürzt oder Java ist zu alt. | Lies den Ausgabekanal „KAGAYAKI vJava“. Setze `vjava.javaPath` auf ein JDK ab 21. |
| Neovim zeigt Farben, aber keine Fehler | Ohne Klassenpfad startet das Plugin keinen Server und meldet nichts. | Setze `engine_classpath`. |
| Einstellungen wie `vjava.diagnostics` ändern nichts | Der Server speichert `vjava.diagnostics`, `vjava.formatter.indentSize` und `vjava.features` nur. | Nutze die Konfigurationsdateien des Projekts. |
| Debugger startet am falschen Label | In `launch.json` steht `startLabel`. | Nutze `entryLabel`. |
| Haltepunkt wird nicht erreicht | Er liegt in einem verschachtelten Block. Haltepunkte gelten nur auf der obersten Ebene eines Labels. | Setze ihn auf eine Zeile direkt im Label. |
| Debugger wählt im Menü von allein | Er läuft ohne Fenster und nimmt die erste wählbare Option. | Setze `entryLabel` auf das Label, das du untersuchen willst. |
| `launch erwartet das Argument 'program' (Projektordner oder .vjava-Datei)` | `program` fehlt. | Trage den Projektordner ein. |
| `Keine laufende Engine verbunden` | Die Konfiguration nutzt `attach`. Das klappt nur, wenn ein Programm die Engine selbst einbettet. | Nutze `"request": "launch"`. |

## Siehe auch

- [Diagnosen und Lint-Regeln](../reference/diagnostics-and-lints.md)
- [Parser-, Compiler- und Laufzeitmeldungen](../reference/diagnostics-parser-errors.md)
- [Kommandozeile und Build-Tasks](../reference/cli-and-build-tasks.md)
- [Konfiguration und Dateiformate](../reference/config-and-file-formats.md)
- [Mit dem Studio arbeiten](work-with-studio.md)
