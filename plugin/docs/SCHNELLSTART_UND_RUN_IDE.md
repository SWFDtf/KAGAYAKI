# Schnellstart: IDE direkt starten & Plugin installieren

Dieses Dokument erklärt alle Möglichkeiten, eine IDE **sofort** mit geladenem `vjava`-Plugin zu starten — ohne manuelles Konfigurieren.

---

## 1. IntelliJ IDEA direkt als Sandbox starten (`runIde`)

Das `plugin/`-Verzeichnis besitzt einen eigenen Gradle-Build mit dem `org.jetbrains.intellij.platform`-Plugin (Zielplattform **IntelliJ IDEA Community 2024.3** inkl. gebündeltem Java-Plugin für `@->{ … }<<`-Injection).

### Standardstart (aus dem Repository-Root oder aus `plugin/`)

```bash
# Aus dem KAGAYAKI-Root:
./gradlew -p plugin runIde

# Oder direkt aus plugin/:
cd plugin && ./gradlew runIde
```

Gradle kompiliert automatisch den JFlex-Lexer (`generateLexer`), synchronisiert die Engine-Parser-Klassen (`engineSources`), baut das Plugin und startet eine isolierte **IntelliJ-IDEA-Sandbox-Instanz** mit aktiviertem `vjava`-Plugin.

### Direkt mit einem Demo-Projekt öffnen (`-Pvjava.openProject`)

Damit die Sandbox-IDE sofort ein konkretes KAGAYAKI-Projekt lädt, übergib `-Pvjava.openProject=<pfad>`:

```bash
# 2D-Demo „Schneewittchen“ direkt öffnen:
./gradlew -p plugin runIde -Pvjava.openProject=demo/project

# 2D-Feature-Demo öffnen:
./gradlew -p plugin runIde -Pvjava.openProject=2d-dem

# 3D-Bühnen-Demo öffnen:
./gradlew -p plugin runIde -Pvjava.openProject=3d-dem
```

> [!TIP]
> Beim Öffnen von `demo/project` (oder dem KAGAYAKI-Root als Projekt) erkennt der Java-21-Injector (`VJavaJavaInjector`) automatisch die Engine-Klassen (`de.swfdtf.state.*`, `de.swfdtf.core.*`, `de.swfdtf.graphics.*`, `de.swfdtf.math.*`). Außerhalb eines Java-Gradle-Projekts greift automatisch ein typsicheres Fallback-Interface für `state`, `persistent`, `engine` und `scene`.

### Sandbox zurücksetzen

Falls Test-Einstellungen oder Caches in der Sandbox-Instanz verworfen werden sollen:

```bash
./gradlew -p plugin clean runIde
```

---

## 2. Feste Installation in deiner lokalen IntelliJ IDEA (oder anderen JetBrains IDE)

Um das Plugin dauerhaft in deiner regulär installierten IntelliJ IDEA (`>= 2024.3`) zu verwenden:

1. **Plugin-Archiv bauen:**
   ```bash
   ./gradlew -p plugin buildPlugin
   ```
   Ergebnis: `plugin/build/distributions/vjava-plugin-1.1.0.zip`.

2. **In IntelliJ IDEA installieren:**
   - Öffne *Settings / Preferences → Plugins*.
   - Klicke oben rechts auf das Zahnrad **⚙ → Install Plugin from Disk…**.
   - Wähle `plugin/build/distributions/vjava-plugin-1.1.0.zip` und starte die IDE neu.

3. **Farben prüfen oder anpassen:**
   - *Settings → Editor → Color Scheme → vjava* zeigt sowohl alle semantischen Scopes als auch eine Live-Vorschau der Demo-Datei.
   - Die mitgelieferten WCAG-2.2-AA-Attribute greifen automatisch für die Schemata **Default** und **Darcula**.

---

## 3. VS Code / Cursor / VSCodium direkt starten

### Option A: Direkt als installierte Extension (`.vsix`)

1. Paket bauen (falls noch nicht geschehen):
   ```bash
   ./gradlew -p plugin packageMultiIde
   ```
2. Extension installieren und ein Projekt öffnen:
   ```bash
   code --install-extension plugin/build/distributions/vjava-vscode-1.1.0.vsix
   code demo/project
   ```
   *(Für Cursor entsprechend `cursor --install-extension ...`, für VSCodium `codium --install-extension ...`.)*

### Option B: Ohne Installation direkt im Extension-Host starten

Für schnelles Ausprobieren oder Plugin-Entwicklung erzeugt `prepareVsCodeDev` ein entpacktes Extension-Verzeichnis unter `plugin/build/vscode-dev/`:

```bash
./gradlew -p plugin prepareVsCodeDev
code --extensionDevelopmentPath=/Users/swfd/IdeaProjects/KAGAYAKI/plugin/build/vscode-dev /Users/swfd/IdeaProjects/KAGAYAKI/demo/project
```

### LSP & Audio-Preview freischalten (empfohlen)

Damit sowohl die VS-Code-Extension (LSP 3.17) als auch der IntelliJ-Audio-Player (`.ogg`) die übersetzten Engine-Klassen finden, einmal im KAGAYAKI-Root bauen:

```bash
./gradlew compileJava processResources installDist
```

Danach erkennt die VS-Code-Extension den KAGAYAKI-Klassenpfad automatisch (Statusleiste unten rechts wechselt von `$(sparkle) vJava (TextMate)` auf `$(check) vJava LSP`).

---

## 4. Checkliste: Was du in der geöffneten IDE sofort testen kannst

Öffne eine beliebige `.vjava`-Datei (z. B. in `demo/project`, `2d-dem` oder `3d-dem`):

1. **Semantisches Highlighting:** `label`-Deklarationen vs. `jump`-Ziele, Sprecher-Tags (`Character`), `define`/`let` (Konstante) vs. `default`/`var`/`$` (unterstrichen), `@deprecated` (durchgestrichen).
2. **String-Sub-Highlighting:** In Dialogzeilen erscheinen `[variablen]`, `{b}…{/b}`, `[beat 300ms]`, `[[codex:id|Text]]` und `{n, plural, …}` farblich abgesetzt; ein ungeschlossenes `{b}` erzeugt eine lokalisierte Warnung.
3. **Java-21-Injection:** Innerhalb von `@->{ … }<<` funktioniert Java-Syntax-Highlighting und Auto-Completion auf `state.`, `persistent.`, `engine.` und `scene.` (Ctrl+Space / Cmd+Klick).
4. **Farbpicker & Gutter:** Bei Hex-Farben wie `"#58a6ff"` erscheint ein klickbares Farbkästchen am Rand; bei `.png`/`.wav`/`.ogg`-Pfaden erscheinen Thumbnail- bzw. Play-Icons am Editorrand.
5. **ToolWindows (IntelliJ):** Rechte Seitenleiste **vjava Preview** (Live-Dialogbox unter dem Cursor) und untere Leiste **vjava Story Graph** (`jump`/`call`-Flussdiagramm).
6. **Ausführen & Debuggen:** Grüner Run-Pfeil im Gutter neben `label start:` startet die Konfiguration als Studio, Standalone oder im XDebugger mit Breakpoints.
