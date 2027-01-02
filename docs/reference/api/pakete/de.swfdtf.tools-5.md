# `de.swfdtf.tools`: LightmapUvGenerator.Config bis NoveltyPlaytestBot.Game

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `LightmapUvGenerator.Config`

```text
static final record LightmapUvGenerator.Config
```

Parameter des Unwrappers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxNormalAngleDegrees` | `double` | größte erlaubte Normalenabweichung innerhalb eines Charts in Grad (`1..89`) |
| `maxAtlasSize` | `int` | größte Atlas-Kantenlänge in Texeln (Vielfaches von 4) |
| `paddingTexels` | `int` | Gutter in Texeln zwischen Charts und zum Atlasrand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double maxNormalAngleDegrees, int maxAtlasSize, int paddingTexels)` | Prüft die Parameter. | `maxNormalAngleDegrees`<br>`maxAtlasSize`<br>`paddingTexels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightmapUvGenerator.Config defaults()` | Standardwerte: 45° Normalenwinkel, Atlas bis 1024 Texel, 2 Texel Gutter. | – | Standard-Konfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double maxNormalAngleDegrees()` | – | – | – | – |
| `int maxAtlasSize()` | – | – | – | – |
| `int paddingTexels()` | – | – | – | – |

## `LightmapUvGenerator.Mesh`

```text
static final record LightmapUvGenerator.Mesh
```

Dreiecksnetz als Eingabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Positionen `x,y,z` je Vertex |
| `indices` | `int[]` | Dreiecksindizes (Vielfaches von 3, gegen den Uhrzeigersinn von außen gesehen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] positions, int[] indices)` | Prüft Längen und Indexbereich. | `positions`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Liefert die Dreieckszahl. | – | Dreiecke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `LightmapUvGenerator.Result`

```text
static final record LightmapUvGenerator.Result
```

Ergebnis des Unwraps. Die Vertexliste ist je Chart aufgetrennt; `sourceVertex()` verweist auf den Ursprungsvertex, damit weitere Attribute kopiert werden können.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Positionen der neuen Vertexliste |
| `indices` | `int[]` | Dreiecksindizes in dieselbe Reihenfolge wie das Eingabenetz |
| `lightmapUv` | `float[]` | UV-Set `u,v` in `[0,1]` je neuem Vertex |
| `sourceVertex` | `int[]` | Ursprungsindex je neuem Vertex |
| `charts` | `List<LightmapUvGenerator.Chart>` | alle Charts |
| `atlasWidth` | `int` | Atlasbreite in Texeln |
| `atlasHeight` | `int` | Atlashöhe in Texeln |
| `paddingTexels` | `int` | verwendeter Gutter |
| `utilization` | `double` | Summe der UV-Dreiecksflächen geteilt durch die Atlasfläche |
| `texelsPerUnit` | `double` | gemeinsame Texeldichte (Texel je Welteinheit, flächengemittelt je Chart) |
| `minTriangleDensity` | `double` | kleinste Dichte eines Dreiecks (Texel je Welteinheit) nach der Projektion |
| `maxTriangleDensity` | `double` | größte Dichte eines Dreiecks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float[] positions, int[] indices, float[] lightmapUv, int[] sourceVertex, List<LightmapUvGenerator.Chart> charts, int atlasWidth, int atlasHeight, int paddingTexels, double utilization, double texelsPerUnit, double minTriangleDensity, double maxTriangleDensity)` | – | `positions`<br>`indices`<br>`lightmapUv`<br>`sourceVertex`<br>`charts`<br>`atlasWidth`<br>`atlasHeight`<br>`paddingTexels`<br>`utilization`<br>`texelsPerUnit`<br>`minTriangleDensity`<br>`maxTriangleDensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `float[] lightmapUv()` | – | – | – | – |
| `int[] sourceVertex()` | – | – | – | – |
| `List<LightmapUvGenerator.Chart> charts()` | – | – | – | – |
| `int atlasWidth()` | – | – | – | – |
| `int atlasHeight()` | – | – | – | – |
| `int paddingTexels()` | – | – | – | – |
| `double utilization()` | – | – | – | – |
| `double texelsPerUnit()` | – | – | – | – |
| `double minTriangleDensity()` | – | – | – | – |
| `double maxTriangleDensity()` | – | – | – | – |

## `LineIdAssigner`

```text
final class LineIdAssigner
```

Vergibt stabile, im Quelltext verankerte IDs für Dialogzeilen (`#5398`). Eine Dialogzeile ist eine Codezeile mit einem Zeichenkettenliteral außerhalb von Kommentaren und `@->{ … }<<`-Java-Blöcken. Die ID steht als eigene Kommentarzeile `# @id <ID>` unmittelbar darüber, mit gleicher Einrückung. Da der `VJavaFormatter` Kommentarzeilen unverändert lässt und ein verschobener Block die ID-Zeile mitführt, überleben IDs Formatierung und Verschieben. Die ID ist einmal vergeben und wird nie neu erzeugt; `assign(String)` ist idempotent. Ein Block umfasst die ID-Zeile, die Dialogzeile und deren Umbruchfortsetzungen (Zeilen mit größerer Einrückung). Mehrere Dialogzeilen ohne Leerzeile dazwischen sind getrennte Blöcke, sobald jede eine eigene ID-Zeile erhält.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID_PREFIX` | `String` | `"# @id "` | Präfix der ID-Kommentarzeile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String assign(String source)` | Fügt jeder Dialogzeile ohne unmittelbar darüber stehende ID-Zeile eine neue ID-Zeile hinzu. | `source`: Quelltext | Quelltext mit ergänzten ID-Zeilen; Zeilenumbrüche als `\n` | – |
| `static Map<String, String> idToContent(String source)` | Liefert je ID den normalisierten Inhalt ihres Blocks (alle Leerraumzeichen entfernt), damit Umbrüche und Einrückungen den Vergleich nicht verfälschen. | `source`: Quelltext | Abbildung ID → normalisierter Blockinhalt in Quelltextreihenfolge | – |

## `LinguistDefinition`

```text
final class LinguistDefinition
```

GitHub-Linguist-Sprachdefinition für vJava (`#5368`): Eintrag für `languages.yml` und `.gitattributes`-Zeile. GitHub erkennt eine neue Sprache erst, wenn der Eintrag in `github-linguist/linguist` übernommen wurde; die `language_id` vergibt dort das Skript `script/update-ids` und fehlt deshalb hier.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAME` | `String` | `"vJava"` | Sprachname. |
| `COLOR` | `String` | `"#2558d9"` | Sprachfarbe in der GitHub-Statistik. |
| `EXTENSION` | `String` | `".vjava"` | Dateiendung. |
| `TM_SCOPE` | `String` | `"source.vjava"` | Scope der TextMate-Grammatik. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String languagesYaml()` | Eintrag für `lib/linguist/languages.yml`. | – | YAML | – |
| `static String gitattributesLine()` | Zeile für `.gitattributes` eines Repositorys. | – | Attributzeile | – |
| `static void write(Path dir)` | Schreibt `languages.yml` und `gitattributes` in ein Verzeichnis. | `dir`: Zielverzeichnis | – | `IOException`: bei Schreibfehlern |

## `LintAutofixer`

```text
final class LintAutofixer
```

Automatische Lint-Fixes für `vjlint --fix` (`#5312`): wendet sichere, idempotente Korrekturen projektweit über alle `.vjava`-Dateien auf Basis von `VJavaLintEngine` an. Behebt sicher und deterministisch: • unbekannte Sprecher (`UNDEFINED_SPEAKER` / `VJ0037`) durch `Character`-Definitionen, • fehlende Sprung-, Aufruf-, Menü-, Kollisions-, Timer-, Trigger-, Event-, Interaktions-, Overlap-, Cutscene-, Timeout-, Tween-End- und Einstiegs-Labels (`MISSING_*_TARGET`, `MISSING_ENTRY_LABEL`) durch Stub-Labels mit `return`, • negative Fade-Dauern (`NEGATIVE_FADE_DURATION` / `VJ0031`) durch Klemmen auf `0.0`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AUTO_FIXABLE_LINT_CODES` | `Set<String>` | – | Interne Lint-Codes, für die eine sichere automatische Korrektur existiert. |
| `AUTO_FIXABLE_CODES` | `Set<String>` | – | Katalog-Codes (`VJxxxx`), die zu `AUTO_FIXABLE_LINT_CODES` gehören. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isAutoFixable(VJavaDiagnostic diagnostic)` | Prüft, ob eine Diagnose aus `VJavaLintEngine` automatisch sicher behebbar ist. | `diagnostic`: Diagnose | `true`, wenn ein sicherer Auto-Fix existiert | – |
| `static LintAutofixer.FixResult fixProject(Path projectRoot)` | Wendet alle sicheren Korrekturen projektweit an und lintet danach erneut. | `projectRoot`: Projektwurzelverzeichnis | Ergebnis mit angewandten Korrekturen und verbleibenden Diagnosen | `IOException`: wenn das Verzeichnis fehlt oder Dateien nicht gelesen/geschrieben werden können |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | Kommandozeileneinstieg für `vjlint [--fix] <projektverzeichnis>`. | `args`: Argumente<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code: `0` fehlerfrei, `1` bei verbleibenden Fehlern, `2` bei Aufruffehlern | – |
| `static void main(String[] args)` | Hauptmethode für den direkten Aufruf als `vjlint`-CLI. | `args`: Kommandozeilenargumente | – | – |

## `LintAutofixer.FixResult`

```text
static final record LintAutofixer.FixResult
```

Ergebnis eines `vjlint --fix`-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `appliedFixes` | `int` | Anzahl angewandter Korrekturen |
| `modifiedFiles` | `List<String>` | relative Pfade aller geänderten Dateien |
| `descriptions` | `List<String>` | lesbare Beschreibungen je Korrektur |
| `remainingDiagnostics` | `List<VJavaDiagnostic>` | alle verbleibenden Diagnosen nach dem Korrekturlauf |
| `remainingAutoFixable` | `List<VJavaDiagnostic>` | verbleibende automatisch behebbare Diagnosen (nach Erfolg leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FixResult(int appliedFixes, List<String> modifiedFiles, List<String> descriptions, List<VJavaDiagnostic> remainingDiagnostics, List<VJavaDiagnostic> remainingAutoFixable)` | Kopiert die Listen unveränderlich. | `appliedFixes`: Anzahl angewandter Korrekturen<br>`modifiedFiles`: geänderte Dateien<br>`descriptions`: Beschreibungen<br>`remainingDiagnostics`: verbleibende Diagnosen<br>`remainingAutoFixable`: verbleibende automatisch behebbare Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int appliedFixes()` | – | – | – | – |
| `List<String> modifiedFiles()` | – | – | – | – |
| `List<String> descriptions()` | – | – | – | – |
| `List<VJavaDiagnostic> remainingDiagnostics()` | – | – | – | – |
| `List<VJavaDiagnostic> remainingAutoFixable()` | – | – | – | – |

## `LiveDirectorOverlay`

```text
class LiveDirectorOverlay extends Screen
```

In-engine Live Director overlay (`Z = 1000`, toggleable via `D`) for inspecting active stage sprites, interactively adjusting transform properties (`xpos`, `ypos`, `zoom`, `alpha`) and attributes, and atomically writing edits back into the originating `.vjava` source script.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"live_director"` | Canonical screen registry name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveDirectorOverlay(ScriptSession session)` | Creates a `LiveDirectorOverlay` bound to `session` without a `ScreenManager`. | `session`: active script session | – |
| `LiveDirectorOverlay(ScriptSession session, ScreenManager screenManager)` | Creates a `LiveDirectorOverlay` bound to `session` and optional `ScreenManager`. | `session`: active script session<br>`screenManager`: UI screen manager (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean toggle()` | Toggles visibility of the Live Director overlay and refreshes stage state when opened. | – | new visibility state (`true` if now visible) | – |
| `Screen setVisible(boolean visible)` | – | `visible` | – | – |
| `void onShow()` | – | – | – | – |
| `boolean triggerKeyBindings(int key, int mods)` | – | `key`<br>`mods` | – | – |
| `void refreshFromStage()` | Synchronizes sprite tabs, transform sliders, and attribute controls from `SceneController`. | – | – | – |
| `void selectSprite(String tag)` | Selects an active stage sprite by semantic tag and loads its transform and attributes into controls. | `tag`: active sprite tag | – | – |
| `boolean commitCurrentSpriteEdit(String tag)` | Writes the live sprite's current attributes and transform back into the active `.vjava` script file at the `VJavaAst.ShowStatement` associated with `tag`. | `tag`: semantic sprite tag on stage | `true` if the source file was located and atomically updated | – |
| `static boolean updateShowLineInScript(Path vjavaFile, int oneBasedLine, String tag, List<String> attributes, String positionExpr)` | Atomically updates a matching `show <tag>...` statement in `vjavaFile`, preserving exact leading indentation, trailing `with <transition>` clauses, and trailing comments while replacing attributes, `at <pos>`, and/or inline ATL properties. | `vjavaFile`: target `.vjava` script file path<br>`oneBasedLine`: 1-based hint line number (nearest matching `show <tag>` line is preferred)<br>`tag`: semantic sprite tag<br>`attributes`: replacement attribute list (may be empty or `null`)<br>`positionExpr`: replacement position expression or inline ATL properties (may be `null`) | `true` if a matching `show <tag>` statement was found and written atomically | – |
| `String getLastGeneratedSnippet()` | Returns the most recently generated `move ... xpos ... ypos ...` transform snippet. | – | last generated transform snippet (empty string if none yet) | – |
| `ScriptSession getSession()` | Returns the bound script session. | – | bound `ScriptSession` | – |
| `void setSession(ScriptSession session)` | Rebinds this overlay to an updated `ScriptSession` (e.g. after Live Reload). | `session`: new script session | – | – |
| `String getSelectedSpriteTag()` | Returns the currently selected stage sprite tag. | – | currently selected stage sprite tag, or `null` | – |
| `WindowBox getPanelBox()` | Returns the root inspector panel window box. | – | root `WindowBox` inspector panel | – |
| `Slider getXposSlider()` | Returns the `xpos` slider control. | – | `xpos` slider control | – |
| `Slider getYposSlider()` | Returns the `ypos` slider control. | – | `ypos` slider control | – |
| `Slider getZoomSlider()` | Returns the `zoom` slider control. | – | `zoom` slider control | – |
| `Slider getAlphaSlider()` | Returns the `alpha` slider control. | – | `alpha` slider control | – |
| `TextInput getAttributesInput()` | Returns the attributes text input field. | – | attributes text input field | – |
| `TextButton getApplyButton()` | Returns the Apply &amp; Write button. | – | `Apply & Write to .vjava` button | – |
| `TextButton getRefreshButton()` | Returns the stage refresh button. | – | stage refresh button | – |
| `TextWidget getStatusLabel()` | Returns the status feedback text widget. | – | status feedback text widget | – |
| `List<TextButton> getSpriteButtons()` | Returns an immutable view of active sprite selection buttons. | – | immutable view of active sprite selection buttons | – |

## `LocaleCollation`

```text
final class LocaleCollation
```

Sortierung alphabetischer Listen nach den Regeln der Sprache statt nach Codepoints (`#2796`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> sort(List<String> values, Locale locale)` | Sortiert mit dem `Collator` der Sprache. | `values`: Werte<br>`locale`: Sprache | neue sortierte Liste | – |

## `LocaleSmokeRunner`

```text
final class LocaleSmokeRunner
```

Sprach-Smoke-Test ohne Fenster (`#2693`): öffnet je Sprache alle eingebauten Screens und meldet fehlende Glyphen und nicht aufgelöste Schlüssel, in den Screens und in den Übersetzungen des Projekts. Die Sprache `pseudo` verlängert alle Texte. Ausnahmen aus Screens brechen den Lauf ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocaleSmokeRunner.Finding> run(Path projectDir, List<OpenTypeFontFile> fonts, List<String> locales)` | Läuft über alle Sprachen. | `projectDir`: Projekt<br>`fonts`: Schriften des Spiels in Fallback-Reihenfolge<br>`locales`: Namen der `translate`-Blöcke, dazu optional `pseudo` | Befunde ohne Doppelte; leer heißt bestanden | `IOException`: wenn das Projekt nicht lesbar ist |

## `LocaleSmokeRunner.Finding`

```text
static final record LocaleSmokeRunner.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locale` | `String` | Sprache |
| `where` | `String` | Screen oder Übersetzung |
| `problem` | `String` | `MissingGlyph U+....` oder `MissingKey ...` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String locale, String where, String problem)` | – | `locale`<br>`where`<br>`problem` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locale()` | – | – | – | – |
| `String where()` | – | – | – | – |
| `String problem()` | – | – | – | – |

## `LocalizationAudit`

```text
final class LocalizationAudit
```

Vollständigkeits- und Platzhalter-Audit für Lokalisierungsdateien (`#3262`). Vergleicht alle gefundenen Zielsprachen in `VJavaAst.ProjectAst#translations()` gegen die Basis-Locale (Dialogzeilen, Menütexte, Eingabeaufforderungen und Basis-Übersetzungsblöcke) auf: • fehlende Übersetzungsschlüssel (`IssueKind#MISSING_KEY`), • verwaiste Einträge ohne Gegenstück in der Basis-Locale (`IssueKind#ORPHAN_KEY`), • fehlende/zusätzliche Format-Platzhalter (`IssueKind#PLACEHOLDER_MISSING`, `IssueKind#PLACEHOLDER_EXTRA`), • Typfehler in Format-Platzhaltern (`IssueKind#PLACEHOLDER_TYPE_MISMATCH`) sowie • ungültige ICU-MessageFormat-Ausdrücke (`IssueKind#ICU_ERROR`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationAudit.AuditReport audit(Path projectDir)` | Scannt und prüft ein Projektverzeichnis. | `projectDir`: Projektwurzel | Audit-Bericht | – |
| `static LocalizationAudit.AuditReport audit(VJavaAst.ProjectAst project)` | Prüft einen bereits gescannten Projekt-AST. | `project`: Projekt-AST | Audit-Bericht | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `<projectDir> [--json]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code (`0` bestanden, `1` Befunde, `2` falscher Aufruf) | – |
| `static void main(String[] args)` | Einstieg für Gradle-Task `auditLocalization`. | `args`: `<projectDir> [--json]` | – | – |

## `LocalizationAudit.AuditReport`

```text
static final record LocalizationAudit.AuditReport
```

Gesamtergebnis eines Lokalisierungs-Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseLanguage` | `String` | Basis-Locale |
| `baseKeyCount` | `int` | Anzahl eindeutiger Schlüssel in der Basis-Locale |
| `languages` | `List<LocalizationAudit.LanguageSummary>` | Zusammenfassungen je Zielsprache |
| `findings` | `List<LocalizationAudit.Finding>` | alle Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AuditReport(String baseLanguage, int baseKeyCount, List<LocalizationAudit.LanguageSummary> languages, List<LocalizationAudit.Finding> findings)` | Kopiert Listen unveränderlich. | `baseLanguage`<br>`baseKeyCount`<br>`languages`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int missingKeyCount()` | Anzahl fehlender Übersetzungsschlüssel über alle Zielsprachen. | – | Anzahl `IssueKind#MISSING_KEY` | – |
| `int orphanKeyCount()` | Anzahl verwaister Einträge über alle Zielsprachen. | – | Anzahl `IssueKind#ORPHAN_KEY` | – |
| `int placeholderErrorCount()` | Anzahl inkonsistenter oder fehlerhafter Platzhalter und ICU-Ausdrücke. | – | Anzahl Platzhalter-/ICU-Befunde | – |
| `boolean passed()` | Liefert `true`, wenn keine fehlenden Schlüssel und keine Platzhalter-/ICU-Fehler vorliegen. | – | `true` bei bestandenem Audit | – |
| `String toJson()` | Serialisiert den Bericht als JSON. | – | formatiertes JSON | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseLanguage()` | – | – | – | – |
| `int baseKeyCount()` | – | – | – | – |
| `List<LocalizationAudit.LanguageSummary> languages()` | – | – | – | – |
| `List<LocalizationAudit.Finding> findings()` | – | – | – | – |

## `LocalizationAudit.Finding`

```text
static final record LocalizationAudit.Finding
```

Einzelner Audit-Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `LocalizationAudit.IssueKind` | Befundart |
| `language` | `String` | Zielsprache |
| `key` | `String` | betroffener Schlüssel bzw. Quelltext |
| `sourceFile` | `String` | Quelldatei (leer falls projektweit) |
| `lineNumber` | `int` | 1-basierte Zeilennummer (`<= 0` falls unbekannt) |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(LocalizationAudit.IssueKind kind, String language, String key, String sourceFile, int lineNumber, String message)` | Prüft Pflichtfelder und normalisiert Texte. | `kind`<br>`language`<br>`key`<br>`sourceFile`<br>`lineNumber`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `LocalizationAudit.IssueKind kind()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationAudit.IssueKind`

```text
static final enum LocalizationAudit.IssueKind
```

Art eines Audit-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_KEY` | Schlüssel aus der Basis-Locale fehlt oder ist leer. |
| `ORPHAN_KEY` | Eintrag in der Zielsprache existiert nicht in der Basis-Locale. |
| `PLACEHOLDER_MISSING` | Platzhalter aus der Quelle fehlt in der Übersetzung. |
| `PLACEHOLDER_EXTRA` | Übersetzung enthält einen zusätzlichen Platzhalter ohne Quelle. |
| `PLACEHOLDER_TYPE_MISMATCH` | Format- oder ICU-Typ eines Platzhalters weicht von der Quelle ab. |
| `ICU_ERROR` | Ungültige ICU-Syntax in der Übersetzung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationAudit.IssueKind[] values()` | – | – | – | – |
| `static LocalizationAudit.IssueKind valueOf(String name)` | – | `name` | – | – |

## `LocalizationAudit.LanguageSummary`

```text
static final record LocalizationAudit.LanguageSummary
```

Zusammenfassung für eine einzelne Zielsprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprachkennung |
| `baseKeys` | `int` | Anzahl der Basisschlüssel |
| `targetKeys` | `int` | Anzahl der übersetzten Schlüssel |
| `missingKeys` | `int` | Anzahl fehlender Schlüssel |
| `orphanKeys` | `int` | Anzahl verwaister Einträge |
| `placeholderErrors` | `int` | Anzahl Platzhalter-/ICU-Fehler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguageSummary(String language, int baseKeys, int targetKeys, int missingKeys, int orphanKeys, int placeholderErrors)` | – | `language`<br>`baseKeys`<br>`targetKeys`<br>`missingKeys`<br>`orphanKeys`<br>`placeholderErrors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int baseKeys()` | – | – | – | – |
| `int targetKeys()` | – | – | – | – |
| `int missingKeys()` | – | – | – | – |
| `int orphanKeys()` | – | – | – | – |
| `int placeholderErrors()` | – | – | – | – |

## `LocalizationTextChecks`

```text
final class LocalizationTextChecks
```

Textprüfungen des Linters für Lokalisierung: geschützte Token (`#2678`), Zeilenumbrüche und Randleerzeichen (`#2677`), BiDi-Isolate (`#2676`), gemischte Schriftsysteme (`#2711`) und zusammengesetzte Sätze (`#2675`).

## `LocalizationToolingServices`

```text
final class LocalizationToolingServices
```

Chapter 9 localization QA tooling: pseudo-localization stress generator, per-chapter translator worklist splitting, missing source word counts, real-time &gt;130% length warnings, LQA note extraction, unclosed inline tag / escape / hardcoded UI string validators, translated full-text search, localized marketing screenshot path layout, and DE/EN demo audit verification (`#0703`, `#0706`, `#0713`, `#0716`, `#0721`, `#0722`, `#0731`, `#0736`, `#0746`, `#0752`, `#0753`, `#0757`, `#0761`, `#0765`).

## `LocalizationToolingServices.PseudoLocalizationGenerator`

```text
static final class LocalizationToolingServices.PseudoLocalizationGenerator
```

Generates pseudo-localized strings `[!! ... !!]` with accented Latin characters and ~40% length expansion while keeping `[var]` and formatting tags intact (`#0703`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocalizationGenerator()` | Creates a `PseudoLocalizationGenerator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String pseudoLocalize(String sourceText)` | Converts source text into expanded accented pseudo-localization preserving `[var]` and inline rich tags verbatim (`#0703`). | `sourceText`: source English/German string | accented +40% padded pseudo-localized string | – |

## `LocalizationToolingServices.TranslationStaticValidator`

```text
static final class LocalizationToolingServices.TranslationStaticValidator
```

Static translation syntax/tag validation, bilingual translated search, screenshot export paths, and DE/EN demo completeness verification (`#0706`, `#0713`, `#0721`, `#0746`, `#0752`, `#0753`, `#0757`, `#0761`, `#0765`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationStaticValidator()` | Creates a `TranslationStaticValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocalizationToolingServices.TranslationStaticValidator.ValidationIssue> validateTranslationLines(List<String> translationLines)` | Checks text entries or `tl/` script lines for unclosed inline tags and broken escape or quote syntax (`#0713`, `#0753`, `#0761`). | `translationLines`: ordered script lines from a `tl/<lang>/*.vjava` file | list of `ValidationIssue`s with 1-based line numbers | – |
| `static List<LocalizationToolingServices.TranslationStaticValidator.ValidationIssue> warnHardcodedUiStrings(List<String> uiSourceLines)` | Flags potential hardcoded UI string literals outside localization tables (`#0706`). | `uiSourceLines`: Java/script UI lines | list of warnings with line numbers | – |
| `static List<LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit> searchTranslatedEntries(String language, Map<String, String> labelById, List<TranslationEntry> entries, String query)` | Searches translated entries matching `query` and returns bilingual hits showing source label and source text (`#0757`). | `language`: target language<br>`labelById`: map of entryId to enclosing label name<br>`entries`: target language translation entries<br>`query`: search term | matching `BilingualSearchHit`s | – |
| `static Path resolveLocalizedScreenshotPath(Path distRoot, String language, String sceneName)` | Builds per-language marketing screenshot output path `dist/screenshots/<lang>/<scene>.png` (`#0752`). | `distRoot`: distribution root directory<br>`language`: language directory segment<br>`sceneName`: normalized screenshot scene name | resolved screenshot target path | – |
| `static List<String> verifyMultiLanguageCompleteness(LocalizationManager localization, List<String> requiredKeys, List<String> languages)` | Audits bilingual DE/EN completeness across registered keys using `LocalizationManager` (`#0721`, `#0746`, `#0765`). | `localization`: populated `LocalizationManager`<br>`requiredKeys`: UI &amp; dialogue keys that must resolve to non-blank strings in both DE &amp; EN<br>`languages`: languages to verify (e.g. `List.of("deutsch", "english")`) | list of missing `lang:key` errors (empty if 100% localized) | – |

## `LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit`

```text
static final record LocalizationToolingServices.TranslationStaticValidator.BilingualSearchHit
```

Bilingual search match linking translated text back to source label (`#0757`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | language identifier |
| `labelName` | `String` | originating label name |
| `entryId` | `String` | entry ID |
| `translatedText` | `String` | matched target text |
| `sourceText` | `String` | corresponding source text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BilingualSearchHit(String language, String labelName, String entryId, String translatedText, String sourceText)` | – | `language`<br>`labelName`<br>`entryId`<br>`translatedText`<br>`sourceText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String labelName()` | – | – | – | – |
| `String entryId()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |

## `LocalizationToolingServices.TranslationStaticValidator.ValidationIssue`

```text
static final record LocalizationToolingServices.TranslationStaticValidator.ValidationIssue
```

Issue reported by translation linter (`#0706`, `#0713`, `#0753`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineNumber` | `int` | 1-based line number |
| `code` | `String` | issue code |
| `message` | `String` | human-readable diagnostic |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValidationIssue(int lineNumber, String code, String message)` | – | `lineNumber`<br>`code`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineNumber()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationToolingServices.TranslatorWorklistAndStatsService`

```text
static final class LocalizationToolingServices.TranslatorWorklistAndStatsService
```

Translator worklist splitting per chapter, missing word count estimation (Dialogue vs UI), live &gt;130% length ratio traffic-light warning, and `## LQA Note:` extraction (`#0716`, `#0722`, `#0731`, `#0736`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslatorWorklistAndStatsService()` | Creates a `TranslatorWorklistAndStatsService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry>> buildUntranslatedWorklistByChapter(List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry> entries, Set<String> existingTargets)` | Groups untranslated entries cleanly by chapter without introducing duplicate entry IDs (`#0716`). | `entries`: extracted project entries<br>`existingTargets`: already translated entry IDs | map of chapter/label name to deduplicated untranslated entries | – |
| `static LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats computeMissingWordStats(List<TranslationEntry> allEntries, Map<String, String> translatedById)` | Sums missing words separated by Dialogue vs UI context (`#0736`). | `allEntries`: ordered entries in project<br>`translatedById`: completed translations keyed by entry ID | `MissingWordStats` | – |
| `static String evaluateLengthTrafficLight(String originalText, String translatedText)` | Evaluates live translation expansion traffic light: warns above 130% original length (`#0731`). | `originalText`: source text<br>`translatedText`: candidate translation | `"WARN_OVER_130_PERCENT"` or `"OK"` | – |
| `static List<String> extractLqaNotes(String scriptText)` | Extracts special `## LQA Note: ...` comments for translators while ignoring standard `//` developer comments (`#0722`). | `scriptText`: raw `.vjava` script content | list of extracted LQA note strings | – |

## `LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats`

```text
static final record LocalizationToolingServices.TranslatorWorklistAndStatsService.MissingWordStats
```

Missing word summary split cleanly between dialogue and UI strings (`#0736`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `missingDialogueWords` | `int` | missing dialogue source word count |
| `missingUiWords` | `int` | missing UI source word count |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MissingWordStats(int missingDialogueWords, int missingUiWords)` | – | `missingDialogueWords`<br>`missingUiWords` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalMissingWords()` | Returns total missing words across dialogue and UI. | – | total missing word count | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int missingDialogueWords()` | – | – | – | – |
| `int missingUiWords()` | – | – | – | – |

## `LocalizationWorkspace`

```text
final class LocalizationWorkspace
```

Arbeitsstand der Übersetzungs-Ansicht im Studio (`#2747`): Zeilen, Vorschläge, Glossar, Lektor-Hinweise und Speichern nach `tl/`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMENTS_FILE` | `String` | `"lqa-comments.json"` | Datei mit den Hinweisen externer Lektoren (`#2763`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationWorkspace open(Path root, String language)` | Öffnet ein Projekt für eine Zielsprache. | `root`: Projektordner<br>`language`: Name des `translate`-Blocks | Arbeitsstand | `IOException`: bei Lesefehlern |
| `String language()` | Zielsprache. | – | Name des `translate`-Blocks | – |
| `List<LocalizationWorkspace.Row> rows()` | Alle Zeilen. | – | Zeilen in Skriptreihenfolge | – |
| `int nextOpen(int from, int step)` | Nächste oder vorige Zeile ohne Übersetzung (`#2798`), am Ende von vorn. | `from`: Ausgangszeile<br>`step`: `1` oder `-1` | Index; `from`, wenn nichts offen ist | – |
| `void edit(int index, String text)` | Setzt die Übersetzung als Entwurf. | `index`: Zeile<br>`text`: Übersetzung | – | – |
| `List<TranslationFuzzyIndex.Suggestion> suggestions(int index)` | Die drei besten Vorschläge aus den übrigen übersetzten Zeilen (`#2699`). | `index`: Zeile | Vorschläge, bester zuerst | – |
| `Map<String, String> terms(int index, String sourceLanguage, String targetLanguage)` | Glossarbegriffe der Zeile. | `index`: Zeile<br>`sourceLanguage`: Sprachcode der Quelle<br>`targetLanguage`: Sprachcode der Übersetzung | Quellbegriff auf Zielbegriff | – |
| `static Map<String, String> variables(String text)` | Variablen der ICU-Blöcke eines Texts und ihre Art (`#2751`). | `text`: Text | Name auf `plural`, `selectordinal` oder `select` | – |
| `void loadComments()` | Liest `{@value #COMMENTS_FILE}` neu; jeder Hinweis erscheint als Marke an seiner Zeile. | – | – | `IOException`: bei unlesbarer Datei |
| `void importComments(String json)` | Übernimmt eine von einem Lektor heruntergeladene Datei in das Projekt. | `json`: Liste aus `{"id": …, "comment": …}` | – | `IOException`: bei ungültigem Inhalt |
| `int save()` | Schreibt Entwürfe nach `tl/`: vorhandene `new`-Zeilen werden ersetzt, neue Einträge stehen in `tl/<sprache>/studio.vjava`. | – | Zahl der geschriebenen Zeilen | `IOException`: bei Lese- oder Schreibfehlern |

## `LocalizationWorkspace.Row`

```text
static final class LocalizationWorkspace.Row
```

Eine Zeile des Spiels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Zeilen-ID. | – | ID wie im Sprecher-Drehbuch | – |
| `String speaker()` | Sprecher. | – | Anzeigename | – |
| `String source()` | Quelltext. | – | Text mit Tags | – |
| `String target()` | Übersetzung. | – | Text, leer wenn offen | – |
| `LocalizationWorkspace.Status status()` | Stand. | – | Stand | – |
| `List<String> comments()` | Offene Hinweise von Lektoren. | – | Hinweise | – |

## `LocalizationWorkspace.Status`

```text
static final enum LocalizationWorkspace.Status
```

Bearbeitungsstand einer Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPEN` | Noch ohne Übersetzung. |
| `DRAFT` | Übernommen oder geändert, noch zu prüfen. |
| `DONE` | Aus den Projektdateien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LocalizationWorkspace.Status[] values()` | – | – | – | – |
| `static LocalizationWorkspace.Status valueOf(String name)` | – | `name` | – | – |

## `LocCiNotifier`

```text
final class LocCiNotifier
```

Meldet nach einem CI-Lauf neue unübersetzte Wörter je Sprache an einen Discord-kompatiblen Webhook (`#2768`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WEBHOOK_VARIABLE` | `String` | `"LOC_WEBHOOK_URL"` | Umgebungsvariable mit der Webhook-Adresse; sie steht nie in Projektdateien oder Meldungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocCiNotifier.Delta> deltas(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, List<String> languages)` | Vergleicht zwei Stände. | `before`: alter Stand<br>`after`: neuer Stand<br>`languages`: Sprachen | je Sprache die neuen unübersetzten Wörter | – |
| `static String toJson(List<LocCiNotifier.Delta> deltas)` | Webhook-Nachricht mit einem Embed und je Sprache einem Feld. | `deltas`: Stände | JSON | – |
| `static boolean send(URI webhook, List<LocCiNotifier.Delta> deltas)` | Sendet die Meldung, wenn es neue unübersetzte Wörter gibt. | `webhook`: Adresse<br>`deltas`: Stände | `true`, wenn gesendet wurde | `IOException`: bei Netzfehlern oder Ablehnung; die Meldung nennt die Adresse nicht |
| `static void main(String[] args)` | `<projekt> <alte-revision> <sprache>...`; die Adresse kommt aus `{@value #WEBHOOK_VARIABLE}`. | `args`: Argumente | – | `IOException`: bei Fehlern |

## `LocCiNotifier.Delta`

```text
static final record LocCiNotifier.Delta
```

Stand einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprache |
| `newWords` | `int` | Quellwörter neuer oder geänderter Zeilen ohne Übersetzung |
| `coverage` | `double` | übersetzter Anteil aller Quellwörter im neuen Stand, 0 bis 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(String language, int newWords, double coverage)` | – | `language`<br>`newWords`<br>`coverage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `int newWords()` | – | – | – | – |
| `double coverage()` | – | – | – | – |

## `LocDeltaPackager`

```text
final class LocDeltaPackager
```

Delta-Paket für Übersetzungsagenturen (`#2731`): nur die seit einem Stand neuen oder geänderten Zeilen, mit Fuzzy-Vorschlägen aus dem alten Stand und den zugehörigen Aufnahmen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocDeltaPackager.Entry> delta(VJavaAst.ProjectAst before, VJavaAst.ProjectAst after, String language)` | Zeilen, die es im alten Stand nicht gab (neu oder geändert). | `before`: alter Stand<br>`after`: neuer Stand<br>`language`: Name des `translate`-Blocks für die Vorschläge | Zeilen in Skriptreihenfolge | – |
| `static String toJson(List<LocDeltaPackager.Entry> entries)` | Paket als JSON. | `entries`: Zeilen | JSON | – |
| `static VJavaAst.ProjectAst scanRevision(Path projectDir, String revision, Path target)` | Liest den Projektstand eines Git-Tags oder Commits. | `projectDir`: Projektordner in einem Git-Arbeitsbaum<br>`revision`: Tag oder Commit<br>`target`: leerer Ordner, in den die Skripte geschrieben werden | Projekt-AST des Stands | `IOException`: wenn git scheitert |
| `static void main(String[] args)` | `<projekt> <tag> <sprache> <ausgabe.json>`. | `args`: Argumente | – | `IOException`: bei Lese-, Schreib- oder git-Fehlern |

## `LocDeltaPackager.Entry`

```text
static final record LocDeltaPackager.Entry
```

Eine zu übersetzende Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Zeilen-ID wie im Sprecher-Drehbuch |
| `speaker` | `String` | Sprecher |
| `source` | `String` | Quelltext |
| `suggestions` | `List<TranslationFuzzyIndex.Suggestion>` | ähnliche alte Quellzeilen samt Übersetzung, beste zuerst |
| `audio` | `List<String>` | Aufnahmen der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String speaker, String source, List<TranslationFuzzyIndex.Suggestion> suggestions, List<String> audio)` | – | `id`<br>`speaker`<br>`source`<br>`suggestions`<br>`audio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `List<TranslationFuzzyIndex.Suggestion> suggestions()` | – | – | – | – |
| `List<String> audio()` | – | – | – | – |

## `LocReviewWorkspace`

```text
final class LocReviewWorkspace extends Screen
```

Übersetzungs-Ansicht im Studio (`#2747`), im Studio-Modus mit Shift+F4: Zeilenliste, Quelle und Ziel nebeneinander, Vorschau der Dialogbox, Vorschläge und Glossar (`#2699`), Steuerzeichen (`#2749`), ICU-Proben (`#2751`), Lesezeit (`#2776`) und Satzbild (`#2718`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"loc_review"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocReviewWorkspace(ScriptSession session, ScreenManager screens)` | Erzeugt die Ansicht; das Projekt wird beim ersten Öffnen gelesen. | `session`: laufende Sitzung<br>`screens`: Screen-Stapel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onShow()` | – | – | – | – |
| `void open(String targetLanguage)` | Öffnet eine Zielsprache und springt zur ersten offenen Zeile. | `targetLanguage`: Name des `translate`-Blocks | – | – |
| `void select(int index)` | Wählt eine Zeile; die Liste rückt sie in die Mitte. | `index`: Zeile, wird begrenzt | – | – |
| `void apply(int index)` | Übernimmt einen Vorschlag als Entwurf. | `index`: Nummer des Vorschlags | – | – |

## `LocSnapshotSuite`

```text
final class LocSnapshotSuite
```

Text-Schnappschüsse der Übersetzungen (`#2710`): Umbruch bei fester Breite und ICU-Ausgaben für Beispielwerte. Ändert sich eine Regel, zeigt `diff` die betroffenen Zeilen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> snapshot(VJavaAst.ProjectAst project, int columns)` | Hält Umbruch und ICU-Ausgaben eines Projekts fest. | `project`: Projekt<br>`columns`: Zeilenbreite in Zeichen | eine Zeile je Übersetzung und Beispielwert | – |
| `static List<String> diff(List<String> expected, List<String> actual)` | Vergleicht zwei Schnappschüsse. | `expected`: gespeicherter Schnappschuss<br>`actual`: aktueller Schnappschuss | `-` entfallene und `+` neue Zeilen, leer bei Gleichstand | – |

## `LoreCrossReferenceIndex`

```text
final class LoreCrossReferenceIndex
```

Bidirektionale Querverweise zwischen Lore-Dokumenten (Story-Bible, Charakter-Steckbriefe, `@codex`-Einträge) und Skript-Quellen (`#1340`). Erwähnungen sind ganze Wörter; eine Umbenennung im Skript liefert sofort die Lore-Stellen, die noch den alten Namen tragen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoreCrossReferenceIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putLoreDocument(String docId, String markdown)` | Legt ein Lore-Dokument an oder ersetzt es. | `docId`: Dokument-Kennung<br>`markdown`: Inhalt | – | – |
| `void putScript(String scriptId, String source)` | Legt ein Skript an oder ersetzt es. | `scriptId`: Skript-Kennung<br>`source`: Quelltext | – | – |
| `List<String> referencingDocuments(String name)` | Liefert die Dokument-Kennungen (Lore und Skripte), in denen `name` als ganzes Wort vorkommt. | `name`: Name, z. B. einer Fraktion | Kennungen in Einfügereihenfolge, Lore vor Skripten | – |
| `List<LoreCrossReferenceIndex.StaleReference> renameInScripts(String oldName, String newName)` | Benennt einen Namen in allen Skripten um und liefert die Lore-Verweise, die nun veraltet sind. | `oldName`: bisheriger Name<br>`newName`: neuer Name | veraltete Lore-Stellen, zeilenweise in Dokumentreihenfolge | – |

## `LoreCrossReferenceIndex.StaleReference`

```text
static final record LoreCrossReferenceIndex.StaleReference
```

Ein veralteter Lore-Verweis nach einer Umbenennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `docId` | `String` | Dokument-Kennung (z. B. `bible/fraktionen.md`) |
| `line` | `int` | 1-basierte Zeilennummer |
| `text` | `String` | Zeileninhalt |
| `oldName` | `String` | nicht mehr gültiger Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaleReference(String docId, int line, String text, String oldName)` | – | `docId`<br>`line`<br>`text`<br>`oldName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String docId()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String oldName()` | – | – | – | – |

## `LqaAuditRunner`

```text
final class LqaAuditRunner
```

LQA-Audit nach MQM/DQF mit gewichtetem Release-Score (`#2650`). Automatische Checks und ihre MQM-Kategorie: Tag-/Platzhalter-Mismatch (Design, major), Längenüberschreitung (Design, minor), Glossar-Verstoß über `GlossaryVerifier` (Terminology, major), ungeprüftes Fuzzy (Accuracy, major), leere Übersetzung (Accuracy, critical), doppelte Leerzeichen/Wörter (Fluency, minor). Score = 100 − 100 · Σ(Schweregrad · Kategoriegewicht) / Quellwörter, mindestens 0. Projekt-Konfiguration `{@value #CONFIG_FILE}` (alle Felder optional): `threshold` (98.0), `maxLengthRatio` (1.3), `glossary` (TBX-Pfad im Projekt), `language` (Glossarsprache), `weights` (Kategorie → Faktor). Fuzzy-Status kommt aus `#, fuzzy`-Einträgen der `.po`-Dateien des Projekts. `backTranslations` nennt eine JSON-Datei `{"Übersetzung": "Rückübersetzung"}`; Abweichungen bei Zahlen, Einheiten und Verneinungen sind kritisch (`#2684`). `StandaloneBuilder` bricht einen Release-Build unter der Schwelle ab, sobald die Datei existiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIG_FILE` | `String` | `"lqa.json"` | Konfigurationsdatei im Projektverzeichnis. |
| `DEFAULT_THRESHOLD` | `double` | `98.0` | Standard-Schwelle für Releases. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LqaAuditRunner(double threshold, double maxLengthRatio, GlossaryVerifier glossary, Map<LqaAuditRunner.Category, Double> weights)` | Erzeugt einen Runner. | `threshold`: Mindestpunktzahl<br>`maxLengthRatio`: maximales Längenverhältnis Ziel/Quelle<br>`glossary`: Glossarprüfung oder `null`<br>`weights`: Faktor je Kategorie (fehlende = 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LqaAuditRunner.Report audit(List<LqaAuditRunner.Segment> segments)` | Prüft Segmente. | `segments`: Übersetzungen | Bericht | – |
| `static LqaAuditRunner.Report auditProject(Path projectDir)` | Prüft die Übersetzungsblöcke eines Projekts mit dessen `{@value #CONFIG_FILE}`. | `projectDir`: Projektwurzel | Bericht | `IOException`: bei unlesbarer oder ungültiger Konfiguration |
| `static LqaAuditRunner.Report enforceReleaseGate(Path projectDir, Path reportDir)` | Release-Gate: schreibt `lqa-report.json` und `lqa-report.html` und bricht unter der Schwelle ab. | `projectDir`: Projektwurzel<br>`reportDir`: Zielverzeichnis der Berichte | Bericht | `IOException`: bei Lese- oder Schreibfehlern<br>`IllegalStateException`: wenn der Score unter der Schwelle liegt |

## `LqaAuditRunner.Category`

```text
static final enum LqaAuditRunner.Category
```

MQM-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCURACY` | Inhaltliche Treue. |
| `FLUENCY` | Sprachfluss. |
| `TERMINOLOGY` | Fachbegriffe. |
| `DESIGN` | Markup und Layout. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Category[] values()` | – | – | – | – |
| `static LqaAuditRunner.Category valueOf(String name)` | – | `name` | – | – |

## `LqaAuditRunner.Issue`

```text
static final record LqaAuditRunner.Issue
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segment` | `String` | Fundstelle |
| `category` | `LqaAuditRunner.Category` | MQM-Kategorie |
| `severity` | `LqaAuditRunner.Severity` | Schweregrad |
| `check` | `String` | Kennung des Checks |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(String segment, LqaAuditRunner.Category category, LqaAuditRunner.Severity severity, String check, String message)` | – | `segment`<br>`category`<br>`severity`<br>`check`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String segment()` | – | – | – | – |
| `LqaAuditRunner.Category category()` | – | – | – | – |
| `LqaAuditRunner.Severity severity()` | – | – | – | – |
| `String check()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LqaAuditRunner.Report`

```text
static final record LqaAuditRunner.Report
```

Ergebnis eines Audits.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `score` | `double` | Release-Score 0..100 |
| `threshold` | `double` | geforderte Mindestpunktzahl |
| `words` | `int` | Quellwörter |
| `penalties` | `Map<LqaAuditRunner.Category, Double>` | gewichtete Strafpunkte je Kategorie |
| `issues` | `List<LqaAuditRunner.Issue>` | Befunde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(double score, double threshold, int words, Map<LqaAuditRunner.Category, Double> penalties, List<LqaAuditRunner.Issue> issues)` | – | `score`<br>`threshold`<br>`words`<br>`penalties`<br>`issues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Prüft die Schwelle. | – | `true`, wenn der Score die Schwelle erreicht | – |
| `String toJson()` | Serialisiert den Bericht maschinenlesbar. | – | Bericht als JSON | – |
| `String toHtml()` | Erzeugt den lesbaren Bericht; alle Texte sind maskiert. | – | eigenständiger HTML-Bericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double score()` | – | – | – | – |
| `double threshold()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `Map<LqaAuditRunner.Category, Double> penalties()` | – | – | – | – |
| `List<LqaAuditRunner.Issue> issues()` | – | – | – | – |

## `LqaAuditRunner.Segment`

```text
static final record LqaAuditRunner.Segment
```

Eine zu prüfende Übersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Fundstelle |
| `source` | `String` | Quelltext |
| `target` | `String` | Übersetzung |
| `fuzzyUnreviewed` | `boolean` | Fuzzy-Treffer ohne Prüfung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(String id, String source, String target, boolean fuzzyUnreviewed)` | – | `id`<br>`source`<br>`target`<br>`fuzzyUnreviewed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `boolean fuzzyUnreviewed()` | – | – | – | – |

## `LqaAuditRunner.Severity`

```text
static final enum LqaAuditRunner.Severity
```

MQM-Schweregrad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MINOR` | Geringfügig. |
| `MAJOR` | Erheblich. |
| `CRITICAL` | Kritisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LqaAuditRunner.Severity[] values()` | – | – | – | – |
| `static LqaAuditRunner.Severity valueOf(String name)` | – | `name` | – | – |

## `MacNotarizationPipeline`

```text
final class MacNotarizationPipeline
```

Codesign-, Notarisierungs- und Staple-Pipeline für macOS-`.app`-Bundles (`#2831`). Reihenfolge von innen nach außen: `.dylib`/`.jnilib`-Einträge in JARs (LWJGL-Natives) signieren und zurückschreiben, lose Mach-O-Dateien und eingebettete Bundles signieren, zuletzt das `.app` selbst (Hardened Runtime + JVM-Entitlements), verifizieren, per `notarytool submit --wait` einreichen, Ticket stapeln und mit `spctl --assess` prüfen. Zugangsdaten liegen ausschließlich im Schlüsselbund (`notarytool store-credentials`); übergeben wird nur der Profilname. Aufruf: `./gradlew notarizeMac` mit `{@value #IDENTITY_ENV}` und `{@value #PROFILE_ENV}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY_ENV` | `String` | `"KAGAYAKI_SIGN_IDENTITY"` | Umgebungsvariable mit der „Developer ID Application“-Identität. |
| `PROFILE_ENV` | `String` | `"KAGAYAKI_NOTARY_PROFILE"` | Umgebungsvariable mit dem `notarytool`-Schlüsselbundprofil. |
| `ENTITLEMENTS` | `String` | `"<?xml version="1.0" encoding="UTF-8"?> <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd"> <plist version="1.0"> <dict> <key>com.apple.security.cs.allow-jit</key><true/> <key>com.apple.security.cs.allow-unsigned-executable-memory</key><true/> <key>com.apple.security.cs.disable-library-validation</key><true/> </dict> </plist> "` | Entitlements, die eine JVM unter Hardened Runtime benötigt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline(MacNotarizationPipeline.CommandRunner runner, String identity)` | Erzeugt die Pipeline. | `runner`: Kommando-Ausführung, z. B. `processRunner()`<br>`identity`: Signier-Identität; `"-"` signiert ad hoc (nur für Tests, nicht notarisierbar) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MacNotarizationPipeline.CommandRunner processRunner()` | Liefert die Standard-Ausführung über `ProcessBuilder` (Zeitlimit 60 Minuten). | – | Runner | – |
| `void sign(Path app)` | Signiert das Bundle rekursiv und verifiziert die Signatur. | `app`: `.app`-Verzeichnis | – | `IOException`: wenn ein Schritt fehlschlägt |
| `String notarize(Path app, String keychainProfile)` | Reicht das signierte Bundle zur Notarisierung ein, stapelt das Ticket und prüft es mit Gatekeeper. | `app`: signiertes `.app`<br>`keychainProfile`: Profilname aus `notarytool store-credentials` | Ausgabe von `spctl` | `IOException`: wenn Apple die Einreichung nicht akzeptiert oder ein Schritt fehlschlägt |
| `static void main(String[] args)` | Kommandozeile: `<App.app>`; Identität und Profil aus der Umgebung. | `args`: Pfad zum Bundle | – | `IOException`: wenn ein Schritt fehlschlägt |

## `MacNotarizationPipeline.CommandRunner`

```text
static interface MacNotarizationPipeline.CommandRunner
```

Führt externe Kommandos aus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MacNotarizationPipeline.Result run(List<String> command)` | Führt ein Kommando aus. | `command`: Programm und Argumente | Ergebnis | `IOException`: wenn das Programm nicht startet oder nicht rechtzeitig endet |

## `MacNotarizationPipeline.Result`

```text
static final record MacNotarizationPipeline.Result
```

Ergebnis eines Kommandos.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exit-Code |
| `output` | `String` | Ausgabe (stdout und stderr) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int exitCode, String output)` | – | `exitCode`<br>`output` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |

## `MaterialBackendLinter`

```text
final class MaterialBackendLinter
```

Material-Kompatibilitätsprüfer beim Wechsel zwischen Vulkan- und OpenGL-Backends (`#4679`). Untersucht einen `ShaderGraphDocument` auf die 12 Vulkan-exklusiven Knotentypen (z. B. Ray-Query, Fragment-Shader-Interlock, Bindless-Sampling, Buffer-Device-Address, Subgroup-Operationen, Meshlet-ID, VRS, Sparse-Residency, Debug-Printf), meldet die jeweils benötigte Vulkan-Extension und schlägt für OpenGL-, OpenGL-ES- und WebGL-Backends konkrete Ersatzknoten vor.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialBackendLinter()` | Erzeugt einen `MaterialBackendLinter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, MaterialBackendLinter.VulkanOnlyRule> vulkanOnlyRules()` | Liefert alle 12 hinterlegten Vulkan-only-Regeln inklusive ihrer GL-Ersatzknoten. | – | unveränderliche Regel-Map (`nodeKind -> VulkanOnlyRule`) | – |
| `MaterialBackendLinter.LintReport lint(ShaderGraphDocument document, MaterialBackendLinter.TargetBackend target)` | Prüft einen Shader-Graphen auf Inkompatibilitäten gegenüber dem gewählten Ziel-Backend. | `document`: zu prüfender Shader-Graph<br>`target`: Ziel-Backend | Linter-Bericht mit allen erkannten Vulkan-only-Knoten und Ersatzvorschlägen | – |
| `ShaderGraphDocument applyFallbacks(ShaderGraphDocument document, MaterialBackendLinter.TargetBackend target)` | Erstellt eine portierbare Kopie des Shader-Graphen, in der alle für `target` nicht unterstützten Vulkan-only-Knoten durch ihre vorgeschlagenen Ersatzknoten ersetzt wurden. | `document`: Ausgangsgraph<br>`target`: Ziel-Backend | neuer Graph mit eingesetzten Fallback-Knoten | – |

## `MaterialBackendLinter.Finding`

```text
static final record MaterialBackendLinter.Finding
```

Einzelner Befund des Kompatibilitätsprüfers an einem konkreten Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `int` | Knoten-ID im geprüften Graphen |
| `nodeKind` | `String` | gefundener Vulkan-only-Knotentyp |
| `severity` | `MaterialBackendLinter.Severity` | Schweregrad |
| `requiredExtension` | `String` | benötigte Vulkan-Extension |
| `replacementKind` | `String` | vorgeschlagener Ersatzknoten |
| `fallbackHint` | `String` | Fallback-Hinweis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(int nodeId, String nodeKind, MaterialBackendLinter.Severity severity, String requiredExtension, String replacementKind, String fallbackHint)` | Validiert alle Felder des Befunds. | `nodeId`<br>`nodeKind`<br>`severity`<br>`requiredExtension`<br>`replacementKind`<br>`fallbackHint` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int nodeId()` | – | – | – | – |
| `String nodeKind()` | – | – | – | – |
| `MaterialBackendLinter.Severity severity()` | – | – | – | – |
| `String requiredExtension()` | – | – | – | – |
| `String replacementKind()` | – | – | – | – |
| `String fallbackHint()` | – | – | – | – |

## `MaterialBackendLinter.LintReport`

```text
static final record MaterialBackendLinter.LintReport
```

Ergebnisbericht einer Backend-Kompatibilitätsprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `MaterialBackendLinter.TargetBackend` | geprüftes Ziel-Backend |
| `findings` | `List<MaterialBackendLinter.Finding>` | Liste aller Befunde in Knoten-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LintReport(MaterialBackendLinter.TargetBackend target, List<MaterialBackendLinter.Finding> findings)` | Prüft das Ziel-Backend und kopiert die Befundliste defensiv. | `target`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isCompatible()` | Meldet, ob der Graph ohne Fehler auf dem Ziel-Backend lauffähig ist. | – | `true` bei null Fehlern | – |
| `int errorCount()` | Zählt alle Befunde mit Schweregrad `Severity#ERROR`. | – | Fehleranzahl | – |
| `List<MaterialBackendLinter.Finding> findingsForKind(String nodeKind)` | Liefert alle Befunde zu einem bestimmten Knotentyp. | `nodeKind`: gesuchter Knotentyp | gefilterte Befunde | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MaterialBackendLinter.TargetBackend target()` | – | – | – | – |
| `List<MaterialBackendLinter.Finding> findings()` | – | – | – | – |

## `MaterialBackendLinter.Severity`

```text
static final enum MaterialBackendLinter.Severity
```

Schweregrad eines Linter-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Knoten ist auf dem Ziel-Backend nicht ausführbar und erfordert einen Ersatzknoten. |
| `WARNING` | Knoten läuft nur mit Qualitäts- oder Funktionsverlust über Fallback. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialBackendLinter.Severity[] values()` | – | – | – | – |
| `static MaterialBackendLinter.Severity valueOf(String name)` | – | `name` | – | – |

## `MaterialBackendLinter.TargetBackend`

```text
static final enum MaterialBackendLinter.TargetBackend
```

Ziel-Render-Backend für die Kompatibilitätsprüfung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULKAN_1_3` | Vulkan 1.3 mit Erweiterungen (alle Vulkan-Knoten verfügbar). |
| `OPENGL_3_3` | OpenGL 3.3 Core (keine Vulkan-exklusiven Knoten). |
| `OPENGL_4_6` | OpenGL 4.6 Core (keine Vulkan-exklusiven Knoten). |
| `OPENGLES_3_0` | OpenGL ES 3.0 (keine Vulkan-exklusiven Knoten). |
| `WEBGL_2` | WebGL 2.0 (keine Vulkan-exklusiven Knoten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialBackendLinter.TargetBackend[] values()` | – | – | – | – |
| `static MaterialBackendLinter.TargetBackend valueOf(String name)` | – | `name` | – | – |

## `MaterialBackendLinter.VulkanOnlyRule`

```text
static final record MaterialBackendLinter.VulkanOnlyRule
```

Regel für einen Vulkan-exklusiven Shader-Graph-Knoten inklusive GL-Ersatzknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeKind` | `String` | Vulkan-exklusiver Knotentyp im `ShaderGraphDocument` |
| `requiredExtension` | `String` | benötigte Vulkan-Extension oder Vulkan-Feature |
| `replacementKind` | `String` | vorgeschlagener portabler Ersatzknotentyp für OpenGL/WebGL |
| `fallbackHint` | `String` | deutschsprachige Erklärung der Fallback-Strategie |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanOnlyRule(String nodeKind, String requiredExtension, String replacementKind, String fallbackHint)` | Validiert alle Regelfelder. | `nodeKind`<br>`requiredExtension`<br>`replacementKind`<br>`fallbackHint` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeKind()` | – | – | – | – |
| `String requiredExtension()` | – | – | – | – |
| `String replacementKind()` | – | – | – | – |
| `String fallbackHint()` | – | – | – | – |

## `MaterialPreviewModel`

```text
final class MaterialPreviewModel
```

Headless-Kern der Material-Vorschau (`#4639`) ohne GL-Kontext. Entscheidet bei jeder Änderung eines `ShaderGraphDocument`, ob nur Konstantenwerte geändert wurden (dann genügt ein Uniform-Update, kein neues Programm) oder die Struktur (Knoten, Typen, Verbindungen) sich geändert hat (dann wird neu übersetzt). Erzeugt den Fragment-Quelltext des Graphen. Unterstützte Knotenarten: `uv` (FLOAT2, Varying), `constant` (FLOAT1 oder FLOAT4, als Uniform), `scale` (FLOAT4 × FLOAT1), `mix` (FLOAT4, FLOAT4, FLOAT1) und `output` (FLOAT4). Texturen und Sampler gehören nicht zur Vorschau; andere Knotenarten werden mit einer Fehlermeldung abgewiesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialPreviewModel()` | Startzustand: Kugel, Studioumgebung, noch kein Graph übersetzt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialPreviewModel.Shape shape()` | Liefert die Vorschauform. | – | Form | – |
| `void setShape(MaterialPreviewModel.Shape shape)` | Wählt die Vorschauform. | `shape`: Form | – | – |
| `MaterialPreviewModel.Environment environment()` | Liefert die gewählte Umgebung. | – | Umgebung | – |
| `void setEnvironment(MaterialPreviewModel.Environment environment)` | Wählt die Umgebung. | `environment`: Umgebung | – | – |
| `MaterialPreviewModel.Update update(ShaderGraphDocument doc)` | Prüft den Graphen gegen den zuletzt übersetzten Stand. | `doc`: aktueller Graph | `Update#RECOMPILED` bei Strukturänderung oder erster Übersetzung, sonst `Update#UNIFORMS_ONLY` | `IllegalArgumentException`: wenn der Graph nicht in der Vorschau darstellbar ist |
| `int recompileCount()` | Anzahl der Übersetzungen seit Erstellung. | – | Zähler | – |
| `int uniformUpdateCount()` | Anzahl der reinen Wertaktualisierungen seit Erstellung. | – | Zähler | – |
| `Map<String, float[]> uniformValues(ShaderGraphDocument doc)` | Liefert die Uniform-Werte des Graphen (je konstantem Knoten `u_<id>`) und die Umgebungstönung `u_env`. | `doc`: Graph | Uniform-Name auf Werte, in Knotenreihenfolge | – |
| `static String fragmentSource(ShaderGraphDocument doc)` | Erzeugt den Fragment-Quelltext des Graphen. | `doc`: Graph mit genau einem Ausgangsknoten `output` | GLSL-330-Fragment-Quelltext | `IllegalArgumentException`: bei nicht unterstützten Knoten, fehlendem oder unverbundenem Ausgang |

## `MaterialPreviewModel.Environment`

```text
static final enum MaterialPreviewModel.Environment
```

Prozedurale Umgebungsvorgaben. Echte HDRI-Dateien liegen im Repository nicht vor; diese Vorgaben ersetzen sie als Farbtönung der Beleuchtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO` | Neutrale Studiobeleuchtung. |
| `DUSK` | Warmes Abendlicht. |
| `NIGHT` | Kühles Nachtlicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Environment[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Environment valueOf(String name)` | – | `name` | – | – |
| `float[] tint()` | Farbtönung der Umgebung als RGB-Werte. | – | Kopie der Werte | – |

## `MaterialPreviewModel.Shape`

```text
static final enum MaterialPreviewModel.Shape
```

Vorschauform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPHERE` | UV-Kugel. |
| `CUBE` | Würfel. |
| `SPRITE_QUAD` | Quad in Bildschirmkoordinaten (ohne Projektion). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Shape[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Shape valueOf(String name)` | – | `name` | – | – |

## `MaterialPreviewModel.Update`

```text
static final enum MaterialPreviewModel.Update
```

Ergebnis einer Aktualisierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECOMPILED` | Struktur geändert oder erste Übersetzung: neues Programm nötig. |
| `UNIFORMS_ONLY` | Nur Konstantenwerte geändert: Uniform-Update genügt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialPreviewModel.Update[] values()` | – | – | – | – |
| `static MaterialPreviewModel.Update valueOf(String name)` | – | `name` | – | – |

## `MaterialPreviewViewport`

```text
final class MaterialPreviewViewport implements AutoCloseable
```

OpenGL-Vorschau eines Materials (`#4639`): zeigt den `ShaderGraphDocument` auf Kugel, Würfel oder Sprite-Quad. Konstantenänderungen laufen über `glUniform*` auf dem bestehenden Programm; nur Strukturänderungen (siehe `MaterialPreviewModel#update(ShaderGraphDocument)`) übersetzen und linken neu. Diese Klasse braucht einen aktuellen OpenGL-3.3-Core-Kontext; die Entscheidungslogik ist im Headless-Kern getestet. Nicht eingebaut: Die Vorschau ist nicht in `StudioWindowController` verdrahtet, und es gibt keine echten HDRI-Dateien; die Umgebung ist eine prozedurale Farbtönung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialPreviewViewport(MaterialPreviewModel.Shape shape)` | Erzeugt die Vorschau mit Geometrie und Vertex-Shader. Benötigt einen aktuellen GL-Kontext. | `shape`: Vorschauform | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialPreviewModel.Shape shape()` | Form der Vorschau. | – | Form | – |
| `void setEnvironment(MaterialPreviewModel.Environment environment)` | Wählt die Umgebung (nur Uniform-Update). | `environment`: Umgebung | – | – |
| `MaterialPreviewModel.Update setDocument(ShaderGraphDocument doc)` | Übernimmt den Graphen. Bei Strukturänderung wird neu übersetzt, sonst nur die Uniforms aktualisiert. | `doc`: Graph; die Werte werden beim nächsten Aufruf erneut gelesen | Art der Aktualisierung | `IllegalArgumentException`: wenn der Graph nicht darstellbar ist<br>`IllegalStateException`: wenn Shader oder Programm nicht übersetzt oder gelinkt werden können |
| `void render(int width, int height)` | Zeichnet die Vorschau in den Standard-Framebuffer. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | – | – |
| `float[] centerPixel(int width, int height)` | Liest die Farbe des Bildmittelpunkts nach dem letzten `render(int, int)` aus. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | RGBA-Werte im Bereich 0 bis 1 | – |
| `int programHandle()` | Name des aktuellen GL-Programms; bleibt bei reinen Wertänderungen unverändert. | – | Programm-Handle | – |
| `int linkCount()` | Anzahl der Programm-Links seit Erstellung. | – | Zähler | – |
| `int recompileCount()` | Anzahl der Übersetzungen des Headless-Kerns. | – | Zähler | – |
| `void close()` | Gibt alle GL-Ressourcen frei. | – | – | – |

## `MemoryMonitor`

```text
final class MemoryMonitor implements AutoCloseable
```

Live-Monitor für Heap-Pools, Allokationsrate, GC-Pausen (JMX) und Textur-/Puffer-VRAM (`VramTracker`) als Zeitreihe (`#1246`). Der Sampler läuft in einem Daemon-Thread und ruft nie OpenGL auf. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryMonitor(VramTracker tracker, int capacity)` | Erzeugt einen Monitor. | `tracker`: VRAM-Buchführung<br>`capacity`: maximale Länge der Zeitreihe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<MemoryMonitor.Sample> listener)` | Meldet jeden neuen Messpunkt (auf dem Sampler-Thread). | `listener`: Empfänger | – | – |
| `void start(long periodMillis)` | Startet das periodische Sampling. | `periodMillis`: Abstand in Millisekunden, mindestens 10 | – | – |
| `MemoryMonitor.Sample sample()` | Nimmt sofort einen Messpunkt auf. | – | Messpunkt | – |
| `List<MemoryMonitor.Sample> series()` | Liefert die Zeitreihe. | – | Kopie, ältester Punkt zuerst | – |
| `void close()` | – | – | – | – |

## `MemoryMonitor.Sample`

```text
static final record MemoryMonitor.Sample
```

Ein Messpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nanos` | `long` | Zeitpunkt (`System#nanoTime()`) |
| `heapUsedByPool` | `SortedMap<String, Long>` | belegte Bytes je Heap-Pool |
| `heapUsed` | `long` | belegte Heap-Bytes gesamt |
| `allocationMbPerSecond` | `double` | Allokationsrate aller Threads in MB/s (10^6 Bytes) seit dem vorigen Punkt |
| `gcCount` | `long` | neue Collections seit dem vorigen Punkt |
| `gcPauseMillis` | `long` | dabei akkumulierte GC-Zeit (ohne rein nebenläufige Collectoren) |
| `textureBytes` | `long` | Textur-VRAM |
| `bufferBytes` | `long` | Puffer-VRAM |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sample(long nanos, SortedMap<String, Long> heapUsedByPool, long heapUsed, double allocationMbPerSecond, long gcCount, long gcPauseMillis, long textureBytes, long bufferBytes)` | – | `nanos`<br>`heapUsedByPool`<br>`heapUsed`<br>`allocationMbPerSecond`<br>`gcCount`<br>`gcPauseMillis`<br>`textureBytes`<br>`bufferBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long nanos()` | – | – | – | – |
| `SortedMap<String, Long> heapUsedByPool()` | – | – | – | – |
| `long heapUsed()` | – | – | – | – |
| `double allocationMbPerSecond()` | – | – | – | – |
| `long gcCount()` | – | – | – | – |
| `long gcPauseMillis()` | – | – | – | – |
| `long textureBytes()` | – | – | – | – |
| `long bufferBytes()` | – | – | – | – |

## `MeshletBuilder`

```text
final class MeshletBuilder
```

Greedy-Meshlet-Builder für den Asset-Import mit Bounding-Sphere, Normalenkegel und binärem `.kagmesh`-Format (`#4653`). Zerlegt Dreiecks-Meshes anhand der Vertex-Dreieck-Adjazenz gierig in kompakte Meshlets mit konfigurierbarer Höchstzahl an Vertices und Dreiecken (Standard `{@value #DEFAULT_MAX_VERTICES}` Vertices, `{@value #DEFAULT_MAX_TRIANGLES}` Dreiecke; bis zu 256 unterstützt, z. B. 128/124). Bevorzugt Kandidatendreiecke mit höchster Vertex-Wiederverwendung, geringstem Abstand zum Cluster-Schwerpunkt und niedrigster Restvalenz, sodass die mittlere Dreiecksauslastung auf regulären Meshes deutlich über 90 % liegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_VERTICES` | `int` | `64` | Standard-Obergrenze eindeutiger Vertices je Meshlet. |
| `DEFAULT_MAX_TRIANGLES` | `int` | `64` | Standard-Obergrenze der Dreiecke je Meshlet. |
| `MAX_SUPPORTED_VERTICES` | `int` | `256` | Höchstzulässige Vertex-Obergrenze (8-Bit-Lokalindizes). |
| `MAX_SUPPORTED_TRIANGLES` | `int` | `256` | Höchstzulässige Dreiecks-Obergrenze je Meshlet. |
| `MAGIC` | `int` | `1262569293` | Formatkennung (ASCII `"KAGM"`) der `.kagmesh`-Binärdatei. |
| `FORMAT_VERSION` | `int` | `1` | Formatversion der `.kagmesh`-Binärdatei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeshletBuilder.MeshletData build(Mesh3D mesh)` | Zerlegt ein `Mesh3D` mit den Standardgrenzen (`{@value #DEFAULT_MAX_VERTICES}` Vertices, `{@value #DEFAULT_MAX_TRIANGLES}` Dreiecke). | `mesh`: Eingangs-Mesh | zerlegte Meshlet-Daten | – |
| `static MeshletBuilder.MeshletData build(String name, float[] positions, int[] indices)` | Zerlegt ein Mesh aus Positions- und Indexarrays mit den Standardgrenzen. | `name`: Asset-Name<br>`positions`: XYZ-Vertexpositionen (`vertexCount * 3`)<br>`indices`: Dreiecksindizes (durch 3 teilbar) | zerlegte Meshlet-Daten | – |
| `static MeshletBuilder.MeshletData build(String name, float[] positions, int[] indices, int maxVertices, int maxTriangles)` | Zerlegt ein Mesh gierig in Meshlets mit frei wählbaren Vertex- und Dreiecksgrenzen. | `name`: Asset-Name<br>`positions`: XYZ-Vertexpositionen (`vertexCount * 3`)<br>`indices`: Dreiecksindizes (durch 3 teilbar)<br>`maxVertices`: Obergrenze eindeutiger Vertices (`3..256`)<br>`maxTriangles`: Obergrenze der Dreiecke (`1..256`) | zerlegte Meshlet-Daten | – |
| `static MeshletBuilder.MeshletData fromBytes(byte[] data)` | Lädt `.kagmesh`-Binärdaten und prüft Kennung, Version und Struktur. | `data`: Binärdaten | geladene Meshlet-Daten | `IllegalArgumentException`: bei ungültigem Format oder abgeschnittenen Daten |
| `static MeshletBuilder.MeshletData read(Path path)` | Liest eine `.kagmesh`-Datei von der Festplatte. | `path`: Dateipfad | geladene Meshlet-Daten | `IOException`: bei Lesefehlern |

## `MeshletBuilder.BoundingCone`

```text
static final record MeshletBuilder.BoundingCone
```

Normalenkegel eines Meshlets für konservatives Backface-Cone-Culling im Task-Shader. Ein Meshlet ist von einer Kameraposition `eye` vollständig abgewandt, wenn `dot(normalize(apex - eye), axis) > cutoff` gilt (bei `cutoff >= 1.0f` ist Culling deaktiviert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `apexX` | `float` | Kegelspitze X |
| `apexY` | `float` | Kegelspitze Y |
| `apexZ` | `float` | Kegelspitze Z |
| `axisX` | `float` | normierte mittlere Normalenachse X |
| `axisY` | `float` | normierte mittlere Normalenachse Y |
| `axisZ` | `float` | normierte mittlere Normalenachse Z |
| `cutoff` | `float` | Sinus des halben Öffnungswinkels in `[0, 1]` (`1.0f` = nicht cullbar) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingCone(float apexX, float apexY, float apexZ, float axisX, float axisY, float axisZ, float cutoff)` | – | `apexX`<br>`apexY`<br>`apexZ`<br>`axisX`<br>`axisY`<br>`axisZ`<br>`cutoff` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isBackfacing(float eyeX, float eyeY, float eyeZ)` | Prüft konservativ, ob alle Dreiecke des Meshlets von `(eyeX, eyeY, eyeZ)` abgewandt sind. | `eyeX`: Kameraposition X<br>`eyeY`: Kameraposition Y<br>`eyeZ`: Kameraposition Z | `true`, wenn das gesamte Meshlet abgewandt ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float apexX()` | – | – | – | – |
| `float apexY()` | – | – | – | – |
| `float apexZ()` | – | – | – | – |
| `float axisX()` | – | – | – | – |
| `float axisY()` | – | – | – | – |
| `float axisZ()` | – | – | – | – |
| `float cutoff()` | – | – | – | – |

## `MeshletBuilder.BoundingSphere`

```text
static final record MeshletBuilder.BoundingSphere
```

Hüllkugel eines Meshlets im Objektkoordinatenraum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `centerX` | `float` | Mittelpunkt X |
| `centerY` | `float` | Mittelpunkt Y |
| `centerZ` | `float` | Mittelpunkt Z |
| `radius` | `float` | Radius (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingSphere(float centerX, float centerY, float centerZ, float radius)` | – | `centerX`<br>`centerY`<br>`centerZ`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float centerX()` | – | – | – | – |
| `float centerY()` | – | – | – | – |
| `float centerZ()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `MeshletBuilder.Meshlet`

```text
static final record MeshletBuilder.Meshlet
```

Deskriptor eines einzelnen Meshlets innerhalb von `MeshletData`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertexOffset` | `int` | Startindex in `MeshletData#meshletVertices()` |
| `vertexCount` | `int` | Anzahl eindeutiger Vertices im Meshlet |
| `triangleOffset` | `int` | Startbyte in `MeshletData#meshletTriangles()` (je Dreieck 3 Bytes) |
| `triangleCount` | `int` | Anzahl der Dreiecke im Meshlet |
| `bounds` | `MeshletBuilder.BoundingSphere` | Hüllkugel des Meshlets |
| `cone` | `MeshletBuilder.BoundingCone` | Normalenkegel des Meshlets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Meshlet(int vertexOffset, int vertexCount, int triangleOffset, int triangleCount, MeshletBuilder.BoundingSphere bounds, MeshletBuilder.BoundingCone cone)` | Prüft die Deskriptor-Grenzen. | `vertexOffset`<br>`vertexCount`<br>`triangleOffset`<br>`triangleCount`<br>`bounds`<br>`cone` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int vertexOffset()` | – | – | – | – |
| `int vertexCount()` | – | – | – | – |
| `int triangleOffset()` | – | – | – | – |
| `int triangleCount()` | – | – | – | – |
| `MeshletBuilder.BoundingSphere bounds()` | – | – | – | – |
| `MeshletBuilder.BoundingCone cone()` | – | – | – | – |

## `MeshletBuilder.MeshletData`

```text
static final record MeshletBuilder.MeshletData
```

Fertig zerlegtes Meshlet-Asset im `.kagmesh`-Datenmodell.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Asset-Name |
| `maxVertices` | `int` | verwendete Vertex-Obergrenze je Meshlet |
| `maxTriangles` | `int` | verwendete Dreiecks-Obergrenze je Meshlet |
| `positions` | `float[]` | Vertex-Positionen (`vertexCount * 3`) |
| `meshletVertices` | `int[]` | globale Vertex-Indizes aller Meshlets hintereinander |
| `meshletTriangles` | `byte[]` | lokale 8-Bit-Dreiecksindizes (3 Bytes je Dreieck) |
| `meshlets` | `List<MeshletBuilder.Meshlet>` | Liste aller erzeugten Meshlets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshletData(String name, int maxVertices, int maxTriangles, float[] positions, int[] meshletVertices, byte[] meshletTriangles, List<MeshletBuilder.Meshlet> meshlets)` | Kopiert Arrays und Liste defensiv. | `name`<br>`maxVertices`<br>`maxTriangles`<br>`positions`<br>`meshletVertices`<br>`meshletTriangles`<br>`meshlets` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] positions()` | Liefert eine defensive Kopie der Vertex-Positionen. | – | XYZ-Positionen | – |
| `int[] meshletVertices()` | Liefert eine defensive Kopie der globalen Meshlet-Vertex-Indizes. | – | Vertex-Indizes | – |
| `byte[] meshletTriangles()` | Liefert eine defensive Kopie der lokalen 8-Bit-Dreiecksindizes. | – | lokale Dreiecksindizes | – |
| `int totalTriangles()` | Liefert die Gesamtanzahl aller Dreiecke über alle Meshlets. | – | Dreiecksanzahl | – |
| `double meanTriangleUtilization()` | Liefert die mittlere Dreiecksauslastung bezogen auf `maxTriangles()` in `[0, 1]`. | – | mittlere Auslastung | – |
| `double meanVertexUtilization()` | Liefert die mittlere Vertex-Auslastung bezogen auf `maxVertices()` in `[0, 1]`. | – | mittlere Vertex-Auslastung | – |
| `byte[] toBytes()` | Serialisiert die Meshlet-Daten in das binäre `.kagmesh`-Format. | – | Binärdaten | – |
| `void write(Path path)` | Schreibt die Meshlet-Daten als `.kagmesh`-Datei. | `path`: Zielpfad | – | `IOException`: bei Schreibfehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int maxVertices()` | – | – | – | – |
| `int maxTriangles()` | – | – | – | – |
| `List<MeshletBuilder.Meshlet> meshlets()` | – | – | – | – |

## `ModDependencyResolver`

```text
final class ModDependencyResolver
```

PubGrub-Abhängigkeits-Resolver für Mods und Plugins mit SemVer-2.0.0-Bereichen sowie `conflicts`- und `provides`-Regeln (`#2825`). Implementiert den PubGrub-Algorithmus (Weizenbaum, 2018): Inkompatibilitäten, Unit-Propagation über eine partielle Lösung mit Entscheidungsebenen, konfliktgetriebenes Lernen mit Rücksprung (Backjumping) und eine Erklärung aus dem Ableitungsbaum. Der Suchraum ist endlich (alle bekannten Releases); ein Term ist daher eine Bitmenge über „nicht ausgewählt“ (`Bit 0`) und die Versionen eines Pakets — positive Terme schließen „nicht ausgewählt“ aus, negative ein. Ergebnisse sind deterministisch (feste Iterationsreihenfolgen, Paketwahl nach wenigsten Kandidaten und Name, höchste passende Version zuerst) und zyklusfest (Zyklen im Abhängigkeitsgraphen sind bloße Inkompatibilitäten, es gibt keine Rekursion über Abhängigkeiten). `provides`: Stellt Mod `X 2.0.0` das virtuelle Paket `api 1.1.0` bereit, wird `api 1.1.0 (via X 2.0.0)` eine eigene Kandidatenversion von `api`, die `X 2.0.0` erfordert. Gibt es einen echten Mod gleichen Namens, konkurrieren beide Kandidatenarten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModDependencyResolver(Collection<ModDependencyResolver.ModRelease> available)` | Erzeugt einen Resolver über die verfügbaren Releases. | `available`: alle bekannten Releases (doppelte `id@version` sind unzulässig) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ModDependencyResolver.Result resolve(Map<String, String> requirements)` | Löst die angeforderten Mods auf. | `requirements`: Mod-Kennung → SemVer-Bereich | `Solved` oder `Unsolvable` | – |

## `ModDependencyResolver.ModRelease`

```text
static final record ModDependencyResolver.ModRelease
```

Ein verfügbares Release eines Mods.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-Kennung |
| `version` | `SemVer.Version` | Version |
| `depends` | `Map<String, String>` | Abhängigkeiten: Mod-Kennung → SemVer-Bereich |
| `conflicts` | `Map<String, String>` | Konflikte: Mod-Kennung → SemVer-Bereich der unverträglichen Versionen |
| `provides` | `Map<String, String>` | bereitgestellte virtuelle Pakete: Kennung → Version |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModRelease(String id, SemVer.Version version, Map<String, String> depends, Map<String, String> conflicts, Map<String, String> provides)` | Validiert und kopiert die Felder (sortiert für deterministische Iteration). | `id`: Mod-Kennung<br>`version`: Version<br>`depends`: Abhängigkeiten<br>`conflicts`: Konflikte<br>`provides`: virtuelle Pakete | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModDependencyResolver.ModRelease of(String id, String version, Map<String, String> depends)` | Kurzform ohne Konflikte und virtuelle Pakete. | `id`: Mod-Kennung<br>`version`: Versionstext<br>`depends`: Abhängigkeiten | Release | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `SemVer.Version version()` | – | – | – | – |
| `Map<String, String> depends()` | – | – | – | – |
| `Map<String, String> conflicts()` | – | – | – | – |
| `Map<String, String> provides()` | – | – | – | – |

## `ModDependencyResolver.Result`

```text
static sealed interface ModDependencyResolver.Result
```

Ergebnis einer Auflösung.

## `ModDependencyResolver.Solved`

```text
static final record ModDependencyResolver.Solved implements ModDependencyResolver.Result
```

Erfolgreiche Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `selection` | `Map<String, SemVer.Version>` | gewählte Version je Mod (sortiert, ohne virtuelle Pakete) |
| `decisions` | `int` | Anzahl Entscheidungen |
| `conflicts` | `int` | Anzahl gelöster Konflikte (gelernte Inkompatibilitäten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Solved(Map<String, SemVer.Version> selection, int decisions, int conflicts)` | – | `selection`<br>`decisions`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, SemVer.Version> selection()` | – | – | – | – |
| `int decisions()` | – | – | – | – |
| `int conflicts()` | – | – | – | – |

## `ModDependencyResolver.Unsolvable`

```text
static final record ModDependencyResolver.Unsolvable implements ModDependencyResolver.Result
```

Unlösbare Anforderungen mit menschenlesbarer Erklärungskette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `explanation` | `List<String>` | nummerierte Begründungszeilen; die letzte endet mit „version solving failed“ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unsolvable(List<String> explanation)` | – | `explanation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Liefert die Erklärung als mehrzeiligen Text. | – | Erklärung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> explanation()` | – | – | – | – |

## `ModLockFile`

```text
final class ModLockFile
```

Lock-Datei `mods.lock.json` für reproduzierbare Modpacks und Server (`#2842`). Die Datei friert Mod-IDs, SemVer-Versionen, SHA-256-Prüfsummen und die topologische Ladereihenfolge ein. Vor jeder Initialisierung prüft `loadVerified(Collection, Map, Consumer)` alle Mod-JARs gegen die Lock-Datei; fehlt eine Datei, ist eine Prüfsumme falsch oder liegt eine unbekannte JAR vor, wird mit `HashMismatchException` abgebrochen, bevor auch nur eine Mod initialisiert wurde. Die Lock-Datei enthält keine Dateipfade, daher gibt es keine Pfad-Traversal-Oberfläche. Zustandslos und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT` | `int` | `1` | Format-Version der Lock-Datei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ModLockFile.Entry> lock(Map<String, String> versions, Map<String, List<String>> dependencies, Map<String, Path> jars)` | Erzeugt die Lock-Einträge aus den Mod-JARs und ihrer Abhängigkeitsliste. | `versions`: Mod-ID zu SemVer-Version<br>`dependencies`: Mod-ID zu Abhängigkeits-IDs (muss alle Mods in `versions` abdecken, darf leer sein)<br>`jars`: Mod-ID zu JAR-Pfad | Einträge in topologischer Ladereihenfolge (bei Gleichstand alphabetisch) | `IOException`: wenn eine JAR nicht gelesen werden kann<br>`IllegalArgumentException`: bei fehlender JAR, fehlender Abhängigkeit oder Zyklus |
| `static String toJson(List<ModLockFile.Entry> entries)` | Serialisiert die Lock-Datei als JSON. | `entries`: Einträge | JSON-Text mit Zeilenumbrüchen | – |
| `static List<ModLockFile.Entry> fromJson(String json)` | Liest eine Lock-Datei und validiert jeden Eintrag. | `json`: JSON-Text | Einträge in Dateireihenfolge | `IllegalArgumentException`: bei falschem Format oder ungültigen Feldern |
| `static void verify(Collection<ModLockFile.Entry> lock, Map<String, Path> jars)` | Prüft alle Mods gegen die Lock-Datei, ohne etwas zu laden. | `lock`: Lock-Einträge<br>`jars`: Mod-ID zu JAR-Pfad des aktuellen Modpacks | – | `IOException`: wenn eine JAR nicht gelesen werden kann<br>`HashMismatchException`: bei fehlender, unbekannter oder manipulierter Mod-JAR |
| `static void loadVerified(Collection<ModLockFile.Entry> lock, Map<String, Path> jars, Consumer<ModLockFile.Entry> initializer)` | Prüft das komplette Modpack und initialisiert erst danach alle Mods in Ladereihenfolge. | `lock`: Lock-Einträge<br>`jars`: Mod-ID zu JAR-Pfad<br>`initializer`: Initialisierer je Mod, in `loadOrder`-Reihenfolge | – | `IOException`: bei Lesefehlern<br>`HashMismatchException`: bei Abweichung; in diesem Fall wurde nichts initialisiert |

## `ModLockFile.Entry`

```text
static final record ModLockFile.Entry
```

Eingefrorene Mod in der Lock-Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-ID (Kleinbuchstaben, Ziffern, `_.-`) |
| `version` | `String` | SemVer-Version |
| `sha256` | `String` | SHA-256 der Mod-JAR in Kleinbuchstaben-Hex |
| `loadOrder` | `int` | Position in der topologischen Ladereihenfolge (0 zuerst) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String version, String sha256, int loadOrder)` | Validiert die Felder. | `id`<br>`version`<br>`sha256`<br>`loadOrder` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `int loadOrder()` | – | – | – | – |

## `ModLockFile.HashMismatchException`

```text
static final class ModLockFile.HashMismatchException extends IOException
```

Wird geworfen, wenn eine Mod-JAR nicht exakt der Lock-Datei entspricht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HashMismatchException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung der Abweichung | – |

## `ModLocLayering`

```text
final class ModLocLayering
```

Ladereihenfolge der Übersetzungen aus Spiel, DLCs und Fan-Mods (`#2762`): erst das Spiel, dann DLCs, dann Mods, darin nach Priorität und Name. Spätere Lagen überschreiben nur die Zeilen, die sie enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, ModLocLayering.Entry> resolve(List<ModLocLayering.Layer> layers, String language)` | Legt die Lagen übereinander. | `layers`: Lagen in beliebiger Reihenfolge<br>`language`: Name des `translate`-Blocks | Quelltext auf gewählte Übersetzung | `IOException`: bei Lesefehlern |
| `static void apply(Map<String, ModLocLayering.Entry> resolved, String language, LocalizationManager target)` | Trägt das Ergebnis in die Sprachverwaltung des Spiels ein. | `resolved`: Ergebnis von `resolve`<br>`language`: Sprache<br>`target`: Sprachverwaltung | – | – |

## `ModLocLayering.Entry`

```text
static final record ModLocLayering.Entry
```

Gewählte Übersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Übersetzung |
| `layer` | `String` | Herkunft |
| `overridden` | `List<String>` | Namen der überschriebenen Lagen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String text, String layer, List<String> overridden)` | – | `text`<br>`layer`<br>`overridden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String layer()` | – | – | – | – |
| `List<String> overridden()` | – | – | – | – |

## `ModLocLayering.Kind`

```text
static final enum ModLocLayering.Kind
```

Art einer Lage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Das Spiel. |
| `DLC` | Offizielle Erweiterung. |
| `MOD` | Mod der Community. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModLocLayering.Kind[] values()` | – | – | – | – |
| `static ModLocLayering.Kind valueOf(String name)` | – | `name` | – | – |

## `ModLocLayering.Layer`

```text
static final record ModLocLayering.Layer
```

Eine Lage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Anzeigename |
| `kind` | `ModLocLayering.Kind` | Art |
| `priority` | `int` | innerhalb der Art, größer gewinnt |
| `directory` | `Path` | Ordner mit `.vjava`-Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, ModLocLayering.Kind kind, int priority, Path directory)` | – | `name`<br>`kind`<br>`priority`<br>`directory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ModLocLayering.Kind kind()` | – | – | – | – |
| `int priority()` | – | – | – | – |
| `Path directory()` | – | – | – | – |

## `ModSdkExporter`

```text
final class ModSdkExporter
```

Mod-SDK-Export (`#5846`, Befehl `mod-sdk <projectDir> <outDir>`): erzeugt für ein konkretes Spiel ein Paket mit API-Stubs (`api/`), JSON-Schema für Mod-Manifeste (`schema/`), einem Beispielmod (`examples/hello-mod/`) und Dokumentation (`README.md`). Die Ausgabe enthält keine Kopien des Spielquellcodes; ein Mod baut nur gegen die Stubs. Der Projekttitel stammt aus einer Projektdatei und wird vor dem Einsetzen in Quelltext und Doku auf unkritische Zeichen reduziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `API_VERSION` | `String` | `"1.0"` | Version der Mod-Schnittstelle, die das Paket beschreibt. |
| `API_PACKAGE` | `String` | `"de.swfdtf.modsdk"` | Java-Paket der API-Stubs. |
| `EXAMPLE_PACKAGE` | `String` | `"de.swfdtf.modsdk.example"` | Java-Paket des Beispielmods. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModSdkExporter.Result export(Path projectDir, Path outDir)` | Schreibt das SDK-Paket für das Spiel im Projektverzeichnis nach `outDir`. | `projectDir`: Projektverzeichnis mit `project.vjava.json`<br>`outDir`: Zielverzeichnis (wird angelegt) | Ergebnis mit Dateiliste | `IOException`: wenn der Deskriptor fehlt oder nicht geschrieben werden kann |

## `ModSdkExporter.Result`

```text
static final record ModSdkExporter.Result
```

Ergebnis eines Exports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `root` | `Path` | Wurzel des Pakets |
| `files` | `List<String>` | relative Pfade der geschriebenen Dateien in sortierter Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Path root, List<String> files)` | Kopiert die Dateiliste. | `root`<br>`files` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path root()` | – | – | – | – |
| `List<String> files()` | – | – | – | – |

## `ModularSocketSnapper`

```text
final class ModularSocketSnapper
```

Präzisions-Snapping für den Level-Editor: Socket-, Grid-, Vertex- und Surface-Ray-Snap sowie Winkel-Inkremente (`#3848`). Die Drehung eines Prefabs ist eine Vierteldrehung um die Y-Achse (`quarterTurnsY` in `0..3`). Sie wird über Vorzeichenwechsel und Vertauschen von X und Z berechnet, ohne `sin`/`cos`. Dadurch sind Socket-Positionen mit gerundeten Maßen exakt. Ein Socket-Snap liefert die neue Position des beweglichen Prefabs; die Abweichung wird über `socketDeviation(Prefab, Socket, Prefab, Socket)` unabhängig von der Snap-Rechnung gemessen. Nicht in der Studio-Oberfläche verdrahtet; nur als Rechen- und Prüfkomponente verfügbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ANGLE_INCREMENTS` | `Set<Integer>` | – | Erlaubte Winkel-Inkremente in Grad. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModularSocketSnapper.Point rotateY(ModularSocketSnapper.Point p, int quarterTurns)` | Dreht einen lokalen Punkt um die Y-Achse in Vierteldrehungen (exakt, ohne Trigonometrie). | `p`: lokaler Punkt<br>`quarterTurns`: Anzahl der Vierteldrehungen, `0..3` | gedrehter Punkt | – |
| `static ModularSocketSnapper.Point worldSocket(ModularSocketSnapper.Prefab prefab, ModularSocketSnapper.Socket socket)` | Liefert die Weltposition eines Sockets eines platzierten Prefabs. | `prefab`: platziertes Prefab<br>`socket`: Socket am Prefab | Weltposition | – |
| `static ModularSocketSnapper.Prefab snapSocket(ModularSocketSnapper.Prefab moving, ModularSocketSnapper.Socket movingSocket, ModularSocketSnapper.Prefab fixed, ModularSocketSnapper.Socket fixedSocket)` | Schnappt das bewegliche Prefab so an ein festes, dass sich die beiden Sockets an derselben Weltposition treffen. Die Drehung des beweglichen Prefabs bleibt erhalten. | `moving`: bewegliches Prefab (Position wird ignoriert)<br>`movingSocket`: Socket am beweglichen Prefab<br>`fixed`: festes Prefab<br>`fixedSocket`: Socket am festen Prefab | neu platziertes bewegliches Prefab | – |
| `static float socketDeviation(ModularSocketSnapper.Prefab a, ModularSocketSnapper.Socket sa, ModularSocketSnapper.Prefab b, ModularSocketSnapper.Socket sb)` | Misst die Abweichung zweier Sockets unabhängig über die Transformation beider Prefabs. | `a`: erstes Prefab<br>`sa`: Socket am ersten Prefab<br>`b`: zweites Prefab<br>`sb`: Socket am zweiten Prefab | euklidische Distanz der Weltpositionen (exakt `0.0f` bei Übereinstimmung) | – |
| `static float snapToGrid(float value, float step)` | Rastet einen Wert auf ein Gitter ein. | `value`: Wert<br>`step`: Rastergröße, muss größer als 0 sein | nächstes Vielfaches von `step` | – |
| `static float snapAngle(float degrees, int increment)` | Rastet einen Winkel auf ein erlaubtes Inkrement ein. | `degrees`: Winkel in Grad<br>`increment`: Inkrement, einer der Werte in `ANGLE_INCREMENTS` | nächstes Vielfaches des Inkrements in Grad | `IllegalArgumentException`: bei unerlaubtem Inkrement |
| `static ModularSocketSnapper.Point snapToVertex(ModularSocketSnapper.Point point, float[] vertices, float radius)` | Rastet auf den nächsten Vertex innerhalb eines Radius ein, sonst bleibt der Punkt unverändert. | `point`: Punkt<br>`vertices`: Vertices als flaches Array `x,y,z,...`<br>`radius`: maximaler Fangradius, nicht negativ | nächster Vertex im Radius oder der ursprüngliche Punkt | – |
| `static Optional<ModularSocketSnapper.Point> raySurfaceHit(ModularSocketSnapper.Point origin, ModularSocketSnapper.Point dir, float surfaceY)` | Schneidet einen Strahl mit der horizontalen Fläche `y = surfaceY` (Surface-Ray-Snap). | `origin`: Strahlursprung<br>`dir`: Richtung, Y-Komponente darf nicht 0 sein<br>`surfaceY`: Höhe der Fläche | Trefferpunkt, falls der Strahl vorwärts auf die Fläche trifft | – |

## `ModularSocketSnapper.Point`

```text
static final record ModularSocketSnapper.Point
```

Punkt oder Vektor im Raum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | X-Komponente |
| `y` | `float` | Y-Komponente |
| `z` | `float` | Z-Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(float x, float y, float z)` | – | `x`<br>`y`<br>`z` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |

## `ModularSocketSnapper.Prefab`

```text
static final record ModularSocketSnapper.Prefab
```

Platziertes Prefab.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `ModularSocketSnapper.Point` | Weltposition des Ursprungs |
| `quarterTurnsY` | `int` | Drehung um die Y-Achse in Vierteldrehungen, `0..3` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Prefab(ModularSocketSnapper.Point position, int quarterTurnsY)` | Prüft die Komponenten und den Wertebereich der Drehung. | `position`<br>`quarterTurnsY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModularSocketSnapper.Point position()` | – | – | – | – |
| `int quarterTurnsY()` | – | – | – | – |

## `ModularSocketSnapper.Socket`

```text
static final record ModularSocketSnapper.Socket
```

Anschlussstelle eines Prefabs in lokalen Koordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Socket-Name, z. B. `east` |
| `local` | `ModularSocketSnapper.Point` | lokale Position relativ zum Prefab-Ursprung (vor der Drehung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Socket(String id, ModularSocketSnapper.Point local)` | Prüft die Komponenten. | `id`<br>`local` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ModularSocketSnapper.Point local()` | – | – | – | – |

## `MotionDatabaseBuilder`

```text
final class MotionDatabaseBuilder
```

Builder für normalisierte Motion-Matching-Datenbanken im Binärformat `.kagmotion` (`#4853`). Extrahiert aus Mocap-Takes je Frame einen 24-dimensionalen Feature-Vektor im lokalen Wurzelraum (3 Zukunftspunkte `+0.2 / +0.4 / +0.6 s` mit Position `(x, z)` und Blickrichtung `(dx, dz)`, sowie Position und Geschwindigkeit beider Füße), normalisiert über Mittelwert und Standardabweichung der gesamten Datenbank, wendet Tag-Bitmasken sowie Ausschlussbereiche an und serialisiert das Ergebnis kompakt im Format `.kagmotion` (Magic `KAGM`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXTENSION` | `String` | `".kagmotion"` | Dateiendung serialisierter Datenbanken. |
| `FEATURE_DIM` | `int` | `24` | Anzahl Komponenten je Feature-Vektor. |
| `MAX_TAGS` | `int` | `64` | Maximale Anzahl unterschiedlicher Tag-Namen (64-Bit-Bitmaske). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionDatabaseBuilder(SkeletonAsset skeleton, String rootBone, String leftFootBone, String rightFootBone)` | Erzeugt einen Builder für ein Skelett. | `skeleton`: Skelett aller hinzuzufügenden Takes<br>`rootBone`: Name des Root-Bones<br>`leftFootBone`: Name des linken Fuß-Bones<br>`rightFootBone`: Name des rechten Fuß-Bones | `IllegalArgumentException`: bei unbekannten Bone-Namen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MotionDatabaseBuilder addTake(ClipAsset clip)` | Fügt einen Take ohne Tags oder Ausschlussbereiche hinzu. | `clip`: Clip | `this` | – |
| `MotionDatabaseBuilder addTake(ClipAsset clip, List<MotionDatabaseBuilder.TagRange> tags, List<MotionDatabaseBuilder.ExclusionRange> exclusions)` | Fügt einen Take mit Tag- und Ausschlussbereichen hinzu. | `clip`: Clip<br>`tags`: Tag-Bereiche<br>`exclusions`: Ausschlussbereiche | `this` | `IllegalArgumentException`: bei abweichender Bone-Anzahl |
| `MotionDatabaseBuilder.MotionDatabase build()` | Berechnet normalisierte Feature-Vektoren, Tags und Ausschlussmarkierungen für alle Takes. | – | fertige Datenbank | `IllegalStateException`: wenn keine Takes hinzugefügt wurden oder mehr als `{@value #MAX_TAGS}` Tags genutzt werden |

## `MotionDatabaseBuilder.ExclusionRange`

```text
static final record MotionDatabaseBuilder.ExclusionRange
```

Markiert einen halboffenen Frame-Bereich `[startFrame, endFrame)` als ausgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startFrame` | `int` | Startframe (inklusiv) |
| `endFrame` | `int` | Endframe (exklusiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExclusionRange(int startFrame, int endFrame)` | Validiert die Grenzen. | `startFrame`: Startframe<br>`endFrame`: Endframe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startFrame()` | – | – | – | – |
| `int endFrame()` | – | – | – | – |

## `MotionDatabaseBuilder.MotionDatabase`

```text
static final class MotionDatabaseBuilder.MotionDatabase
```

Fertige, unveränderliche Motion-Matching-Datenbank mit `.kagmotion`-Serialisierung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int featureDim()` | Liefert die Feature-Dimension. | – | Dimension | – |
| `int entryCount()` | Liefert die Anzahl der Einträge. | – | Einträge | – |
| `int takeCount()` | Liefert die Anzahl der enthaltenen Takes. | – | Takes | – |
| `List<String> tagNames()` | Liefert alle Tag-Namen in Bit-Reihenfolge. | – | Tag-Namen | – |
| `long tagBit(String tag)` | Liefert das Bit für einen Tag-Namen. | `tag`: Tag-Name | Bitmaske oder `0L`, falls unbekannt | – |
| `float[] means()` | Liefert eine Kopie der Mittelwerte. | – | Mittelwerte je Dimension | – |
| `float[] stdDevs()` | Liefert eine Kopie der Standardabweichungen. | – | Standardabweichungen je Dimension | – |
| `float[] normalizedFeatures()` | Liefert eine Kopie der normalisierten Feature-Vektoren. | – | Feature-Matrix (`entryCount * featureDim`) | – |
| `int[] clipIds()` | Liefert die Clip-IDs. | – | Clip-ID je Eintrag | – |
| `int[] frameIndices()` | Liefert die Frame-Indizes. | – | Frame-Index je Eintrag | – |
| `long[] tagMasks()` | Liefert die Tag-Bitmasken. | – | Tag-Maske je Eintrag | – |
| `boolean[] excluded()` | Liefert die Ausschlussmarkierungen. | – | `true`, wenn ausgeschlossen | – |
| `MotionMatcher toMatcher()` | Baut einen `MotionMatcher` über diese Datenbank. | – | Such-Instanz | – |
| `byte[] toBytes()` | Serialisiert die Datenbank im Binärformat `.kagmotion` (Big Endian, Magic `KAGM`). | – | Bytes | – |
| `void write(Path path)` | Schreibt die Datenbank als `.kagmotion`-Datei. | `path`: Zielpfad | – | `IOException`: bei Schreibfehlern |
| `static MotionDatabaseBuilder.MotionDatabase fromBytes(byte[] data)` | Liest eine `.kagmotion`-Datenbank aus Bytes. | `data`: Rohdaten | geladene Datenbank | `IllegalArgumentException`: bei ungültigen oder beschädigten Daten |
| `static MotionDatabaseBuilder.MotionDatabase read(Path path)` | Liest eine `.kagmotion`-Datei. | `path`: Dateipfad | geladene Datenbank | `IOException`: bei Lesefehlern |

## `MotionDatabaseBuilder.TagRange`

```text
static final record MotionDatabaseBuilder.TagRange
```

Markiert einen halboffenen Frame-Bereich `[startFrame, endFrame)` mit einem Tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | Tag-Name |
| `startFrame` | `int` | Startframe (inklusiv) |
| `endFrame` | `int` | Endframe (exklusiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TagRange(String tag, int startFrame, int endFrame)` | Validiert Namen und Grenzen. | `tag`: Tag-Name<br>`startFrame`: Startframe<br>`endFrame`: Endframe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `int startFrame()` | – | – | – | – |
| `int endFrame()` | – | – | – | – |

## `MtDraftAdapter`

```text
final class MtDraftAdapter
```

Vorübersetzung über ein OpenAI-kompatibles Backend (`#2733`). Glossarbegriffe gehen mit der Anfrage mit; jede Antwort ist ein ungeprüfter Entwurf. Gesendet wird nur an die ausdrücklich angegebene Adresse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MtDraftAdapter(URI endpoint, String model, String apiKey, TbxGlossary glossary)` | Erzeugt den Adapter. | `endpoint`: Chat-Completions-Adresse, lokal oder beim Anbieter<br>`model`: Modellname<br>`apiKey`: Schlüssel oder `null` für lokale Backends; er erscheint in keiner Meldung<br>`glossary`: Glossar oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MtDraftAdapter.Draft draft(String text, String from, String to)` | Übersetzt eine Zeile als Entwurf. | `text`: Quelltext<br>`from`: Quellsprache, z. B. `de`<br>`to`: Zielsprache, z. B. `en` | Entwurf mit Prüfhinweisen | `IOException`: bei Netzfehlern oder unbrauchbarer Antwort |
| `static String toVjava(String language, List<MtDraftAdapter.Draft> drafts)` | Vorlage für `tl/`: jeder Eintrag ist als `# mt-draft unreviewed` markiert. | `language`: Name des `translate`-Blocks<br>`drafts`: Entwürfe | vJava-Quelltext | – |

## `MtDraftAdapter.Draft`

```text
static final record MtDraftAdapter.Draft
```

Ein Entwurf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |
| `translation` | `String` | Vorschlag des Backends |
| `problems` | `List<String>` | verlorene Tags oder Glossarbegriffe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draft(String source, String translation, List<String> problems)` | – | `source`<br>`translation`<br>`problems` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String status()` | Entwürfe sind nie geprüft. | – | `unreviewed` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |
| `List<String> problems()` | – | – | – | – |

## `MutationTestingGate`

```text
final class MutationTestingGate
```

Mutation-Testing-Gate mit paketweisen Qualitäts-Budgets („Mutation-Testing-Light“, `#3227`). Erzeugt Mutanten auf Quelltextebene (PIT-Standardoperatoren: Bedingungsgrenzen, negierte Bedingungen, Arithmetik/Bit-Operatoren, logische Verknüpfungen, boolesche Rückgabewerte), kompiliert jeden Mutanten mit dem JDK-Compiler gegen die Produktionsklassen und lässt die zugeordneten Tests in einem eigenen „Minion“-JVM-Prozess (Child-First-Klassenlader, Zeitlimit je Mutant, Neustart nach Timeout) laufen. Nicht kompilierbare Mutanten zählen nicht (wie bei PIT). Ein Mutant gilt als getötet, wenn mindestens ein Test fehlschlägt oder das Zeitlimit überschritten wird. Inkrementell: Ergebnisse werden pro Zielklasse unter dem SHA-256 von Quelltext und Testquellen zwischengespeichert, und `selectChanged(List, List)` beschränkt den Lauf auf geänderte Dateien. Das Gate (`GateResult#exitCode()`) blockiert, sobald ein Paket seine Kill-Ratio unterschreitet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OPERATOR_VERSION` | `String` | `"kagayaki-mutation-1"` | Versionskennung der Operatoren (Teil des Cache-Schlüssels). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MutationTestingGate(Path mainClasses, String testRuntimeClasspath, String minionMainClass, Duration timeoutPerMutant, Path workDir, Path cacheFile)` | Erzeugt ein Gate. | `mainClasses`: Produktionsklassen (Klassenpfad für Mutanten-Kompilierung)<br>`testRuntimeClasspath`: Klassenpfad des Minion-Prozesses (Produktion, Tests, JUnit)<br>`minionMainClass`: Hauptklasse des Minions (führt Tests je Mutant aus)<br>`timeoutPerMutant`: Zeitlimit je Mutant<br>`workDir`: Arbeitsverzeichnis für Mutanten-Klassen<br>`cacheFile`: Ergebnis-Cache (inkrementelle Läufe) oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MutationTestingGate.Mutant> generateMutants(String source)` | Erzeugt alle Mutanten eines Quelltexts (Kommentare, Zeichenketten, Importe und Annotationen ausgenommen; Vergleichs- und Arithmetikoperatoren nur mit Leerzeichen auf beiden Seiten, damit Generics unberührt bleiben). | `source`: Quelltext | Mutanten in Quelltextreihenfolge | – |
| `static List<MutationTestingGate.Target> selectChanged(List<MutationTestingGate.Target> targets, List<String> changedFiles)` | Inkrementelle Auswahl: nur Ziele, deren Quelldatei oder Testklassen in der Liste geänderter Dateien (z. B. `git diff --name-only`) vorkommen. | `targets`: alle Ziele<br>`changedFiles`: geänderte Pfade (relativ, mit `/`) | betroffene Ziele | – |
| `MutationTestingGate.GateResult run(List<MutationTestingGate.Target> targets, Map<String, Double> budgets, int maxMutantsPerTarget)` | Führt das Gate aus. | `targets`: Ziele<br>`budgets`: Mindest-Kill-Ratio je Paket<br>`maxMutantsPerTarget`: Höchstzahl Mutanten je Ziel (gleichmäßig verteilte Stichprobe) | Gate-Ergebnis | `IOException`: wenn Dateien nicht gelesen oder Prozesse nicht gestartet werden können |
| `static List<String> testsReferencing(Path testRoot, String simpleName)` | Ermittelt Testklassen, die eine Zielklasse per einfachem Namen referenzieren. | `testRoot`: Wurzel der Testquellen<br>`simpleName`: einfacher Klassenname | voll qualifizierte Testklassen (sortiert) | `IOException`: bei Lesefehlern |

## `MutationTestingGate.GateResult`

```text
static final record MutationTestingGate.GateResult
```

Gate-Ergebnis über alle Pakete.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `killRatios` | `Map<String, Double>` | Kill-Ratio je Paket (`(KILLED + TIMED_OUT) / lebensfähige Mutanten`) |
| `budgets` | `Map<String, Double>` | geforderte Mindest-Ratio je Paket |
| `targets` | `List<MutationTestingGate.TargetResult>` | Einzelergebnisse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GateResult(Map<String, Double> killRatios, Map<String, Double> budgets, List<MutationTestingGate.TargetResult> targets)` | Kopiert die Sammlungen. | `killRatios`: Kill-Ratios<br>`budgets`: Budgets<br>`targets`: Ergebnisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> failingPackages()` | Pakete, die ihr Budget verfehlen (nicht geprüfte Pakete eines inkrementellen Laufs zählen nicht). | – | Paketnamen | – |
| `int exitCode()` | Exit-Code des Gates. | – | 0 wenn alle Budgets erfüllt, sonst 1 | – |
| `String describe()` | Lesbarer Bericht inklusive überlebender Mutanten. | – | Bericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Double> killRatios()` | – | – | – | – |
| `Map<String, Double> budgets()` | – | – | – | – |
| `List<MutationTestingGate.TargetResult> targets()` | – | – | – | – |

## `MutationTestingGate.Mutant`

```text
static final record MutationTestingGate.Mutant
```

Ein Mutant.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Kennung |
| `operator` | `MutationTestingGate.Operator` | Operator |
| `line` | `int` | Zeilennummer (1-basiert) |
| `offset` | `int` | Zeichenposition im Quelltext |
| `original` | `String` | ersetzter Text |
| `replacement` | `String` | Ersatztext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mutant(String id, MutationTestingGate.Operator operator, int line, int offset, String original, String replacement)` | – | `id`<br>`operator`<br>`line`<br>`offset`<br>`original`<br>`replacement` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String apply(String source)` | Wendet den Mutanten auf einen Quelltext an. | `source`: Originalquelltext | mutierter Quelltext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `MutationTestingGate.Operator operator()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `String original()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `MutationTestingGate.Operator`

```text
static final enum MutationTestingGate.Operator
```

Mutationsoperator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONDITIONALS_BOUNDARY` | `<` ↔ `<=`, `>` ↔ `>=`. |
| `NEGATE_CONDITIONALS` | `==` ↔ `!=`, `<` → `>=` usw. |
| `MATH` | `+` ↔ `-`, `*` ↔ `/`, `%`, Bit- und Schiebeoperatoren. |
| `LOGICAL` | `&&` ↔ `\|\|`. |
| `BOOLEAN_RETURN` | `return true;` ↔ `return false;`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MutationTestingGate.Operator[] values()` | – | – | – | – |
| `static MutationTestingGate.Operator valueOf(String name)` | – | `name` | – | – |

## `MutationTestingGate.Status`

```text
static final enum MutationTestingGate.Status
```

Status eines Mutanten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KILLED` | Mindestens ein Test schlug fehl. |
| `TIMED_OUT` | Zeitlimit überschritten (zählt als getötet). |
| `SURVIVED` | Alle Tests bestanden. |
| `NON_VIABLE` | Mutant kompiliert nicht (zählt nicht). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MutationTestingGate.Status[] values()` | – | – | – | – |
| `static MutationTestingGate.Status valueOf(String name)` | – | `name` | – | – |

## `MutationTestingGate.Target`

```text
static final record MutationTestingGate.Target
```

Ziel: eine Quelldatei mit den Testklassen, die sie prüfen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `packageName` | `String` | Paket des Ziels (z. B. `de.swfdtf.core`) |
| `sourceFile` | `Path` | Quelldatei |
| `testClasses` | `List<String>` | voll qualifizierte Testklassen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(String packageName, Path sourceFile, List<String> testClasses)` | Kopiert die Liste. | `packageName`: Paket<br>`sourceFile`: Quelldatei<br>`testClasses`: Testklassen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String packageName()` | – | – | – | – |
| `Path sourceFile()` | – | – | – | – |
| `List<String> testClasses()` | – | – | – | – |

## `MutationTestingGate.TargetResult`

```text
static final record MutationTestingGate.TargetResult
```

Ergebnis einer Zielklasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `MutationTestingGate.Target` | Ziel |
| `statuses` | `Map<String, MutationTestingGate.Status>` | Status je Mutanten-ID |
| `mutants` | `List<MutationTestingGate.Mutant>` | erzeugte Mutanten |
| `cached` | `boolean` | ob das Ergebnis aus dem Cache stammt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetResult(MutationTestingGate.Target target, Map<String, MutationTestingGate.Status> statuses, List<MutationTestingGate.Mutant> mutants, boolean cached)` | Kopiert die Sammlungen. | `target`: Ziel<br>`statuses`: Status<br>`mutants`: Mutanten<br>`cached`: Cache-Treffer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long count(MutationTestingGate.Status status)` | Anzahl Mutanten eines Status. | `status`: Status | Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MutationTestingGate.Target target()` | – | – | – | – |
| `Map<String, MutationTestingGate.Status> statuses()` | – | – | – | – |
| `List<MutationTestingGate.Mutant> mutants()` | – | – | – | – |
| `boolean cached()` | – | – | – | – |

## `NarrativeFlowExtractor`

```text
final class NarrativeFlowExtractor
```

Extrahiert den Story-Flussgraphen eines Skripts aus dessen KIR-Senkung (`IrLowering#lowerScript`). Knoten sind Labels, die vom Einstiegslabel aus erreichbar sind. Eine Kante `A -> B` entsteht, wenn in Label `A` ein Sprung nach Label `B` liegt. Eine Kante hat die Art `EdgeKind#MENU`, wenn der Sprung von einer Auswahlzeile eines `menu` stammt, sonst `EdgeKind#JUMP`. Die Zuordnung von KIR-Blöcken zu Labels folgt den Quellankern: Ein Block gehört dem Label, dessen Zeilenbereich seine erste Anweisung enthält. Sprünge innerhalb desselben Labels sind keine Kanten des Graphen. Sprünge aus `if`-Zweigen werden über den Sprung im Zweig erfasst. Menüoptionen in verschachtelten Blöcken werden als `EdgeKind#JUMP` geführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeFlowExtractor.FlowGraph extract(VJavaAst.ProjectAst project, String entryLabel)` | Senkt das Skript ab dem Einstiegslabel und extrahiert den Flussgraphen. | `project`: gescanntes Projekt<br>`entryLabel`: Einstiegslabel | Flussgraph | `IrLowering.UnsupportedConstructException`: bei Konstrukten, die die KIR-Senkung nicht unterstützt |

## `NarrativeFlowExtractor.Edge`

```text
static final record NarrativeFlowExtractor.Edge implements Comparable<NarrativeFlowExtractor.Edge>
```

Gerichtete Kante zwischen zwei Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quelllabel |
| `to` | `String` | Zielllabel |
| `kind` | `NarrativeFlowExtractor.EdgeKind` | Art der Kante |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, NarrativeFlowExtractor.EdgeKind kind)` | Prüft, dass alle Felder gesetzt sind. | `from`<br>`to`<br>`kind` | `NullPointerException`: bei fehlenden Feldern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(NarrativeFlowExtractor.Edge other)` | Sortiert nach Quelle, Ziel und Art. | `other`: andere Kante | Vergleichsergebnis | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `NarrativeFlowExtractor.EdgeKind kind()` | – | – | – | – |

## `NarrativeFlowExtractor.EdgeKind`

```text
static final enum NarrativeFlowExtractor.EdgeKind
```

Art einer Kante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung über `jump` oder über den Abschluss eines Zweiges. |
| `MENU` | Auswahl einer Menüoption, die zu einem anderen Label führt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeFlowExtractor.EdgeKind[] values()` | – | – | – | – |
| `static NarrativeFlowExtractor.EdgeKind valueOf(String name)` | – | `name` | – | – |

## `NarrativeFlowExtractor.FlowGraph`

```text
static final record NarrativeFlowExtractor.FlowGraph
```

Flussgraph eines Skripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entry` | `String` | Einstiegslabel |
| `labels` | `SortedSet<String>` | erreichbare Labels, sortiert |
| `edges` | `SortedSet<NarrativeFlowExtractor.Edge>` | Kanten, sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowGraph(String entry, SortedSet<String> labels, SortedSet<NarrativeFlowExtractor.Edge> edges)` | Kopiert die Mengen unveränderlich. | `entry`: Einstiegslabel<br>`labels`: Labels<br>`edges`: Kanten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toText()` | Serialisiert den Graphen als deterministischen Text, der sich mit einer Referenz vergleichen lässt. Format: Zeile `entry <label>`, je Label eine Zeile `label <label>`, je Kante eine Zeile `edge <von> -> <nach> <jump\|menu>`. | – | Text mit abschließendem Zeilenumbruch | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entry()` | – | – | – | – |
| `SortedSet<String> labels()` | – | – | – | – |
| `SortedSet<NarrativeFlowExtractor.Edge> edges()` | – | – | – | – |

## `NarrativeLintCli`

```text
final class NarrativeLintCli
```

Kommandozeilen-Einstieg des Narrative-Linters (`#4250`), genutzt vom Gradle-Task `checkNarrative`. Exitcodes: `0` ohne Fehler (Warnungen sind erlaubt), `1` mit mindestens einem Fehler, `2` bei Aufrufs- oder Lesefehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exitcode ohne Fehler. |
| `EXIT_ERRORS` | `int` | `1` | Exitcode bei mindestens einem Fehler. |
| `EXIT_USAGE` | `int` | `2` | Exitcode bei Aufrufs- oder Lesefehlern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt den Linter aus und schreibt Diagnosen samt Zusammenfassung. | `args`: genau ein Argument: Projektverzeichnis<br>`out`: Ausgabe für Diagnosen und Zusammenfassung<br>`err`: Ausgabe für Aufrufs- und Lesefehler | Exitcode, siehe Klassenbeschreibung | – |
| `static void main(String[] args)` | Startpunkt für `java -cp … de.swfdtf.tools.NarrativeLintCli <projektverzeichnis>`. | `args`: Projektverzeichnis | – | – |

## `NarrativeLinter`

```text
final class NarrativeLinter
```

Erweiterbarer Narrative-Linter (`#4250`). Ein Lauf parst alle `.vjava`-Dateien eines Projekts einmal und führt danach die registrierten `Rule`s aus. Jede Regel liefert `Diagnostic`s mit Diagnosecode, Schweregrad und Fundstelle. Der Lauf gilt als fehlgeschlagen, sobald eine Diagnose den Schweregrad `Severity#ERROR` hat. Registrierte Codes: `NAR001` (unerreichbare Szene), `NAR002` (Sackgasse), `NAR003` (Zwangs-Loop ohne Ausgang), `NAR004_UNSAT_GUARD`, `NAR002_ORPHAN_FLAG` (`#4244`), `NAR005_EMPTY_CHOICE` und `NAR006_UNKNOWN_SPEAKER`. Weitere Codes bis `NAR020` entstehen durch zusätzliche `Rule`s, ohne Leerregeln zu erfinden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_EMPTY_CHOICE` | `String` | `"NAR005_EMPTY_CHOICE"` | Diagnosecode für eine leere Auswahlmöglichkeit. |
| `CODE_UNKNOWN_SPEAKER` | `String` | `"NAR006_UNKNOWN_SPEAKER"` | Diagnosecode für einen Sprecher, der in keiner Figurendefinition vorkommt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<NarrativeLinter.Rule> defaultRules()` | Liefert die Standardregeln des Linters. | – | unveränderliche Regelliste | – |
| `static NarrativeLinter.Report lint(Path projectRoot)` | Lintet ein Projekt mit den Standardregeln. | `projectRoot`: Projektwurzel | Bericht | – |
| `static NarrativeLinter.Report lint(Path projectRoot, List<NarrativeLinter.Rule> rules)` | Lintet ein Projekt mit den angegebenen Regeln. | `projectRoot`: Projektwurzel<br>`rules`: auszuführende Regeln | Bericht mit nach Datei, Zeile und Code sortierten Diagnosen | `UncheckedIOException`: bei Lesefehlern |

## `NarrativeLinter.Context`

```text
static final record NarrativeLinter.Context
```

Eingabe einer Regel: Projekt, geparste Skripte, Story-Graph und Einstiegsschlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectRoot` | `Path` | Projektwurzel |
| `scripts` | `List<VJavaAst.ScriptFileAst>` | geparste Skripte |
| `graph` | `StoryGraph` | aus den Skripten abgeleiteter Story-Graph |
| `entryKey` | `String` | Schlüssel des Einstiegslabels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Context(Path projectRoot, List<VJavaAst.ScriptFileAst> scripts, StoryGraph graph, String entryKey)` | Kopiert die Skriptliste defensiv. | `projectRoot`<br>`scripts`<br>`graph`<br>`entryKey` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectRoot()` | – | – | – | – |
| `List<VJavaAst.ScriptFileAst> scripts()` | – | – | – | – |
| `StoryGraph graph()` | – | – | – | – |
| `String entryKey()` | – | – | – | – |

## `NarrativeLinter.Diagnostic`

```text
static final record NarrativeLinter.Diagnostic
```

Eine Diagnose mit Fundstelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode, z. B. `NAR003` |
| `severity` | `NarrativeLinter.Severity` | Schweregrad |
| `sourceFile` | `String` | Quelldatei (leer, wenn nicht zuordenbar) |
| `lineNumber` | `int` | 1-basierte Zeile (0, wenn nicht zuordenbar) |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, NarrativeLinter.Severity severity, String sourceFile, int lineNumber, String message)` | Prüft die Komponenten. | `code`<br>`severity`<br>`sourceFile`<br>`lineNumber`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `NarrativeLinter.Severity severity()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `NarrativeLinter.Report`

```text
static final record NarrativeLinter.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `diagnostics` | `List<NarrativeLinter.Diagnostic>` | sortierte Diagnosen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<NarrativeLinter.Diagnostic> diagnostics)` | Kopiert die Diagnoseliste defensiv. | `diagnostics` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long count(NarrativeLinter.Severity severity)` | Anzahl der Diagnosen mit dem Schweregrad. | `severity`: Schweregrad | Anzahl | – |
| `boolean hasErrors()` | Gibt an, ob mindestens ein Fehler vorliegt. | – | `true` bei `Severity#ERROR` | – |
| `String summary()` | Zusammenfassung für Konsole und Gradle-Log. | – | eine Zeile mit Zählern je Schweregrad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<NarrativeLinter.Diagnostic> diagnostics()` | – | – | – | – |

## `NarrativeLinter.Rule`

```text
static interface NarrativeLinter.Rule
```

Eine Lint-Regel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NarrativeLinter.Diagnostic> check(NarrativeLinter.Context context)` | Prüft den Kontext. | `context`: Eingabe der Regel | gefundene Diagnosen (leer, wenn keine) | – |

## `NarrativeLinter.Severity`

```text
static final enum NarrativeLinter.Severity
```

Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler: lässt `checkNarrative` scheitern. |
| `WARNING` | Warnung: wird gemeldet, bricht den Lauf aber nicht ab. |
| `INFO` | Hinweis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeLinter.Severity[] values()` | – | – | – | – |
| `static NarrativeLinter.Severity valueOf(String name)` | – | `name` | – | – |

## `NarrativeScriptImporter`

```text
final class NarrativeScriptImporter
```

Gemeinsamer Import von Ink- und Yarn-Spinner-Skripten (`#5373`). Wählt nach Dateiendung: `.yarn` → `YarnImporter`, `.ink.json` (kompiliert) → `InkJsonTranspiler`, `.ink` (Quelltext) → `InkSourceTranslator`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NarrativeScriptImporter.Result importScript(String fileName, String source)` | Konvertiert eine Geschichte. | `fileName`: Dateiname mit Endung `.ink`, `.ink.json` oder `.yarn`<br>`source`: Dateiinhalt | Ergebnis | `IllegalArgumentException`: bei unbekannter Endung oder Strukturfehlern |

## `NarrativeScriptImporter.Result`

```text
static final record NarrativeScriptImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugtes Skript |
| `warnings` | `List<String>` | nicht abbildbare Konstrukte (leer bei verlustfreiem Import) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, List<String> warnings)` | Kopiert die Warnungen. | `vjava`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void writeTo(Path target, String title)` | Schreibt ein lauffähiges Projekt. | `target`: Projektverzeichnis<br>`title`: Titel | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `NativeImageMetadataGenerator`

```text
final class NativeImageMetadataGenerator
```

Erzeugt GraalVM-`native-image`-Metadaten aus einem Smoke-Lauf (`#2846`), ohne GraalVM zu benötigen. Der Lauf (`NativeImageSmoke`) wird in einem eigenen Classloader ausgeführt, der jede geladene `de.swfdtf`-Klasse und jeden über ihn angeforderten Classpath-Ressourcenpfad aufzeichnet. Ergänzt werden statisch alle Klassen des vJava-Laufzeitpakets `de.swfdtf.parser`, die aus Java-Blöcken übersetzten Klassen und alle Ressourcen unter `de/swfdtf`. Die Block-Klassen muss ein Native-Image-Build zusätzlich als vorübersetzten Bytecode auf dem Classpath erhalten. Nicht erfasst: Zugriffe über JNI-Aufrufe aus nativem Code und Ressourcen über andere Classloader.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOCATION` | `String` | `"META-INF/native-image/de.swfdtf/kagayaki"` | Ablage relativ zum Ausgabeverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeImageMetadataGenerator.Metadata generate(Path projectDir, Path outputDir)` | Führt den Smoke-Lauf aus und schreibt `reflect-config.json`, `jni-config.json`, `resource-config.json` und `reachability-metadata.json`. | `projectDir`: Projekt mit `.vjava`-Skripten<br>`outputDir`: Ausgabeverzeichnis | erfasste Metadaten | `IOException`: wenn der Smoke-Lauf fehlschlägt oder nicht geschrieben werden kann |
| `static SortedSet<String> runtimeClasses()` | Alle Klassen des vJava-Laufzeitpakets, statisch vom Classpath gelesen. | – | vollqualifizierte Namen | `IOException`: bei Lesefehlern |

## `NativeImageMetadataGenerator.Metadata`

```text
static final record NativeImageMetadataGenerator.Metadata
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `SortedSet<String>` | reflektiv registrierte Klassen |
| `jniClasses` | `SortedSet<String>` | Klassen mit `native`-Methoden |
| `resources` | `SortedSet<String>` | Ressourcenpfade |
| `directory` | `Path` | Verzeichnis der geschriebenen Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Metadata(SortedSet<String> classes, SortedSet<String> jniClasses, SortedSet<String> resources, Path directory)` | – | `classes`<br>`jniClasses`<br>`resources`<br>`directory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SortedSet<String> classes()` | – | – | – | – |
| `SortedSet<String> jniClasses()` | – | – | – | – |
| `SortedSet<String> resources()` | – | – | – | – |
| `Path directory()` | – | – | – | – |

## `NativeImageSmoke`

```text
final class NativeImageSmoke
```

Begrenzter Headless-Smoke-Lauf eines Projekts für `NativeImageMetadataGenerator` (`#2846`): parsen, starten, Dialoge weiterschalten und jeweils die erste Menüoption wählen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void run(Path projectDir)` | Führt den Smoke-Lauf aus. | `projectDir`: Projektwurzel | – | – |
| `static void main(String[] args)` | CLI-Einstieg für einen Lauf in eigener JVM. | `args`: `<projektverzeichnis>` | – | – |

## `NoveltyPlaytestBot`

```text
final class NoveltyPlaytestBot
```

Playtest-Bot mit Neugier-Exploration per Novelty-Search (`#1412`). Der Bot wählt in jedem Schritt die Aktion, deren Folgezustand am seltensten besucht wurde; Gleichstände entscheidet der Zufall. Nach jedem Ende startet er neu am Anfangszustand. Zum Vergleich dient `randomWalk(Game, long, int, int)`, das gleichverteilt zufällige Aktionen wählt. Die Klasse prüft nur Zustandsmodelle; eine Anbindung an vJava-Projekte und Java-Minispiele folgt separat.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NoveltyPlaytestBot.Result noveltySearch(NoveltyPlaytestBot.Game game, long seed, int totalEndings, int maxSteps)` | Sucht Enden per Novelty-Search. | `game`: Spielmodell<br>`seed`: Startwert des Zufalls für Gleichstände<br>`totalEndings`: Anzahl der Enden, bei deren Fund der Lauf endet<br>`maxSteps`: Obergrenze der Schritte | Ergebnis des Laufs | – |
| `static NoveltyPlaytestBot.Result randomWalk(NoveltyPlaytestBot.Game game, long seed, int totalEndings, int maxSteps)` | Sucht Enden mit gleichverteilten Zufallsaktionen, zum Vergleich mit `noveltySearch`. | `game`: Spielmodell<br>`seed`: Startwert des Zufalls<br>`totalEndings`: Anzahl der Enden, bei deren Fund der Lauf endet<br>`maxSteps`: Obergrenze der Schritte | Ergebnis des Laufs | – |

## `NoveltyPlaytestBot.Game`

```text
static interface NoveltyPlaytestBot.Game
```

Zustandsmodell eines Spiels; Zustände sind als `long` kodiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long initialState()` | Anfangszustand jedes Durchlaufs. | – | kodierter Anfangszustand | – |
| `int actionCount()` | Anzahl der Aktionen in jedem Zustand. | – | Anzahl Aktionen, größer als 0 | – |
| `long apply(long state, int action)` | Folgezustand nach einer Aktion. | `state`: aktueller Zustand<br>`action`: Aktion im Bereich `[0, actionCount())` | Folgezustand | – |
| `boolean isEnding(long state)` | Prüft, ob ein Zustand ein Ende darstellt. | `state`: Zustand | `true` bei einem Ende | – |
