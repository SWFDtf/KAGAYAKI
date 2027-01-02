# `de.swfdtf.tools`: DiagnosticRenderer bis GameVfsAndModServices.ModManager.ModDescriptor

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `DiagnosticRenderer`

```text
final class DiagnosticRenderer
```

Rendert `VJavaDiagnostic`s als Terminal-Text im Stil von `rustc`: Kopfzeile, Code-Ausschnitt, Unterstreichung (`^`) bei einzeiligen Spannen, Randmarkierung (`/` und `|`) bei mehrzeiligen Spannen sowie `= note:`- und `= help:`-Zeilen. Farben sind optional über ANSI-Sequenzen; ohne Farbe ist die Ausgabe reiner Text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(VJavaDiagnostic diagnostic, List<String> lines, boolean color)` | Rendert eine Diagnose. | `diagnostic`: Diagnose<br>`lines`: Zeilen der Quelldatei; Zeile 1 ist der erste Eintrag, fehlende Zeilen erscheinen leer<br>`color`: `true` für ANSI-Farben | mehrzeiliger Text mit abschließendem Zeilenumbruch | – |
| `static String renderAll(List<VJavaDiagnostic> diagnostics, Function<String, List<String>> sourceLoader, boolean color)` | Rendert mehrere Diagnosen mit einer Zusammenfassung am Ende. | `diagnostics`: Diagnosen in Ausgabereihenfolge<br>`sourceLoader`: liefert die Zeilen einer Datei (projektrelativer Pfad)<br>`color`: `true` für ANSI-Farben | vollständiger Text inklusive Zusammenfassung | – |

## `DialogDraftPanel`

```text
final class DialogDraftPanel extends UiNode
```

Studio-Panel des Dialog-Entwurfsassistenten (`#6036`): zeigt einen Vorschlag als Diff; die Datei ändert sich erst durch den Knopf „Übernehmen“.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogDraftPanel()` | Erzeugt ein leeres Panel. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(List<DialogDraftProposal> newProposals)` | Zeigt neue Vorschläge an. | `newProposals`: Vorschläge | – | – |
| `List<String> diffRows()` | Angezeigte Diff-Zeilen. | – | Zeilen im Klartext | – |
| `TextButton acceptButton()` | Knopf „Übernehmen“. | – | Knopf | – |
| `TextButton rejectButton()` | Knopf „Verwerfen“ (zeigt den nächsten Vorschlag). | – | Knopf | – |
| `String status()` | Rückmeldung nach dem letzten Knopfdruck. | – | Text, eventuell leer | – |

## `DialogPacingLinter`

```text
final class DialogPacingLinter
```

Optional dialog mood and pacing linter analyzing uninterrupted monologue runs without player interaction (`menu`, `input`) or scene switches (`#0169`). Emits advisory `VJavaLinter.Severity#INFO` hints starting at `{@value #DEFAULT_MAX_MONOLOGUE_SENTENCES}` uninterrupted sentences.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_MONOLOGUE_SENTENCES` | `int` | `15` | Default sentence threshold before emitting an advisory pacing hint (`#0169`). |
| `ISSUE_CODE_LONG_MONOLOGUE` | `String` | `"PACING_LONG_MONOLOGUE"` | Machine-readable diagnostic code emitted for overly long uninterrupted monologues. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaLinter.LintIssue> analyze(VJavaAst.ProjectAst project)` | Analyzes `project` using `DEFAULT_MAX_MONOLOGUE_SENTENCES` (`15`). | `project`: parsed project AST (must not be `null`) | immutable list of `VJavaLinter.Severity#INFO` pacing diagnostics | – |
| `static List<VJavaLinter.LintIssue> analyze(VJavaAst.ProjectAst project, int maxMonologueSentences)` | Analyzes `project` using an explicit `maxMonologueSentences` threshold. | `project`: parsed project AST (must not be `null`)<br>`maxMonologueSentences`: sentence count at or above which an `INFO` hint appears (`>= 1`) | immutable list of `VJavaLinter.Severity#INFO` pacing diagnostics | – |
| `static DialogPacingLinter.PacingMetrics analyzeMetrics(VJavaAst.ProjectAst project)` | Computes aggregate pacing telemetry across all labels in `project`. | `project`: parsed project AST (must not be `null`) | immutable `PacingMetrics` summary | – |
| `static DialogPacingLinter.PacingMetrics analyzeMetrics(VJavaAst.ProjectAst project, int maxMonologueSentences)` | Computes aggregate pacing telemetry across all labels using an explicit threshold. | `project`: parsed project AST (must not be `null`)<br>`maxMonologueSentences`: threshold applied for flagging labels | immutable `PacingMetrics` summary | – |
| `static int countSentences(String text)` | Counts sentence units inside a single dialogue line using terminal sentence punctuation (`.`, `!`, `?`), returning at least `1` when text is non-blank. | `text`: raw dialogue text | estimated sentence count (`>= 0`) | – |

## `DialogPacingLinter.PacingMetrics`

```text
static final record DialogPacingLinter.PacingMetrics
```

Summary pacing metrics collected across a project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `longestMonologueSentences` | `int` | maximum consecutive sentences without choice or scene change |
| `totalSayStatements` | `int` | total dialogue lines scanned |
| `totalInteractiveMenus` | `int` | total choice menus encountered |
| `flaggedLabels` | `Set<String>` | label names exceeding the pacing threshold |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PacingMetrics(int longestMonologueSentences, int totalSayStatements, int totalInteractiveMenus, Set<String> flaggedLabels)` | Enforces defensive set copy. | `longestMonologueSentences`<br>`totalSayStatements`<br>`totalInteractiveMenus`<br>`flaggedLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int longestMonologueSentences()` | – | – | – | – |
| `int totalSayStatements()` | – | – | – | – |
| `int totalInteractiveMenus()` | – | – | – | – |
| `Set<String> flaggedLabels()` | – | – | – | – |

## `DialogScriptGitDiffService`

```text
final class DialogScriptGitDiffService
```

Computes dialogue- and choice-focused diffs of `.vjava` story scripts against Git `HEAD` for paginated Story-Review views in Studio (`#0128`). Unchanged labels are strictly excluded from emitted diff reports.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogScriptGitDiffService()` | Creates a `DialogScriptGitDiffService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DialogScriptGitDiffService.ScriptDiffReport diffAgainstGitHead(Path projectRoot)` | Compares all working-tree `**``/*.vjava` files under `projectRoot` against Git `HEAD` and returns only labels whose dialogue lines or choices changed. | `projectRoot`: Git repository / KAGAYAKI project root (must not be `null`) | paginated `ScriptDiffReport` | `IOException`: if directory traversal fails |
| `DialogScriptGitDiffService.ScriptDiffReport diffSources(String relativePath, String headSource, String workingSource)` | Compares an older `HEAD` script source string against a newer working script source string without requiring disk or Git I/O, omitting all unchanged labels. | `relativePath`: display source file path<br>`headSource`: baseline script text from Git `HEAD` (nullable/empty if new file)<br>`workingSource`: current working-tree script text (nullable/empty if deleted file) | `ScriptDiffReport` containing exclusively changed labels | – |

## `DialogScriptGitDiffService.ChangeKind`

```text
static final enum DialogScriptGitDiffService.ChangeKind
```

Granular change classification for a label or dialogue/choice entry.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Label or entry exists in working tree but not in Git `HEAD`. |
| `REMOVED` | Label or entry existed in Git `HEAD` but was removed. |
| `MODIFIED` | Label or dialogue entry exists in both versions with modified content. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogScriptGitDiffService.ChangeKind[] values()` | – | – | – | – |
| `static DialogScriptGitDiffService.ChangeKind valueOf(String name)` | – | `name` | – | – |

## `DialogScriptGitDiffService.LabelDiff`

```text
static final record DialogScriptGitDiffService.LabelDiff
```

Aggregated dialogue and choice delta for one modified/added/removed label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labelName` | `String` | script label name |
| `sourceFile` | `String` | project-relative `.vjava` path |
| `kind` | `DialogScriptGitDiffService.ChangeKind` | overall label change classification |
| `lineDiffs` | `List<DialogScriptGitDiffService.LineDiff>` | changed dialogue lines within this label |
| `addedChoices` | `List<String>` | menu choices present in working script but absent in `HEAD` |
| `removedChoices` | `List<String>` | menu choices present in `HEAD` but absent in working script |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelDiff(String labelName, String sourceFile, DialogScriptGitDiffService.ChangeKind kind, List<DialogScriptGitDiffService.LineDiff> lineDiffs, List<String> addedChoices, List<String> removedChoices)` | Normalizes null collections to immutable empty lists. | `labelName`<br>`sourceFile`<br>`kind`<br>`lineDiffs`<br>`addedChoices`<br>`removedChoices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String labelName()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `DialogScriptGitDiffService.ChangeKind kind()` | – | – | – | – |
| `List<DialogScriptGitDiffService.LineDiff> lineDiffs()` | – | – | – | – |
| `List<String> addedChoices()` | – | – | – | – |
| `List<String> removedChoices()` | – | – | – | – |

## `DialogScriptGitDiffService.LineDiff`

```text
static final record DialogScriptGitDiffService.LineDiff
```

Difference on a single dialogue line within a changed label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineNumber` | `int` | 1-based line number in the working (or `HEAD` if removed) script |
| `kind` | `DialogScriptGitDiffService.ChangeKind` | line change kind |
| `beforeLine` | `String` | previous dialogue line text (empty when added) |
| `afterLine` | `String` | new dialogue line text (empty when removed) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineDiff(int lineNumber, DialogScriptGitDiffService.ChangeKind kind, String beforeLine, String afterLine)` | Normalizes optional strings. | `lineNumber`<br>`kind`<br>`beforeLine`<br>`afterLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineNumber()` | – | – | – | – |
| `DialogScriptGitDiffService.ChangeKind kind()` | – | – | – | – |
| `String beforeLine()` | – | – | – | – |
| `String afterLine()` | – | – | – | – |

## `DialogScriptGitDiffService.ScriptDiffReport`

```text
static final record DialogScriptGitDiffService.ScriptDiffReport
```

Story-review diff report listing exclusively changed labels with paging helpers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changedLabels` | `List<DialogScriptGitDiffService.LabelDiff>` | ordered list of changed, added, or removed labels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptDiffReport(List<DialogScriptGitDiffService.LabelDiff> changedLabels)` | Copies changed label list defensively. | `changedLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DialogScriptGitDiffService.LabelDiff> page(int pageIndex, int pageSize)` | Returns a single page slice of changed labels for paginated Studio reviews. | `pageIndex`: zero-based page index<br>`pageSize`: maximum labels per page (`> 0`) | immutable sublist of `LabelDiff` entries for the requested page | – |
| `int totalPages(int pageSize)` | Computes total page count for `pageSize`. | `pageSize`: labels per page (`> 0`) | number of pages (`>= 0`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogScriptGitDiffService.LabelDiff> changedLabels()` | – | – | – | – |

## `DialogTreeMonteCarlo`

```text
final class DialogTreeMonteCarlo
```

Simuliert gewichtete Spieldurchläufe eines Dialogbaums und zählt die erreichten Endings (`#1378`). Ein Durchlauf wählt in jedem `Step` zufällig eine `Option` nach Gewicht, wendet deren Zustandsänderungen an und prüft danach die Endings in Reihenfolge. Das erste Ending, dessen Bedingung zutrifft, wird gezählt. Endings ohne Treffer erzeugen eine Balance-Warnung. Der Zufall ist seed-basiert und daher reproduzierbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_RUNS` | `int` | `10000` | Standardanzahl an Durchläufen aus `#1378`. |
| `NO_ENDING` | `String` | `"(kein Ending)"` | Schlüssel im Ergebnis für Durchläufe, die kein Ending erreichen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogTreeMonteCarlo.Report simulate(List<DialogTreeMonteCarlo.Step> steps, List<DialogTreeMonteCarlo.Ending> endings, int runs, long seed)` | Simuliert den Dialogbaum. | `steps`: Entscheidungspunkte in Reihenfolge<br>`endings`: mögliche Endings in Prioritätsreihenfolge<br>`runs`: Anzahl der Durchläufe<br>`seed`: Zufallsseed | Trefferkarte und Warnungen | – |

## `DialogTreeMonteCarlo.Ending`

```text
static final record DialogTreeMonteCarlo.Ending
```

Ende des Dialogs mit Bedingung über den Endzustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung des Endings |
| `condition` | `Predicate<Map<String, Integer>>` | Bedingung über die Zustandsvariablen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ending(String id, Predicate<Map<String, Integer>> condition)` | – | `id`<br>`condition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Predicate<Map<String, Integer>> condition()` | – | – | – | – |

## `DialogTreeMonteCarlo.Option`

```text
static final record DialogTreeMonteCarlo.Option
```

Wahlmöglichkeit mit Gewicht und Zustandsänderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `weight` | `double` | relatives Gewicht, muss größer als 0 sein |
| `effect` | `Map<String, Integer>` | Zustandsvariable auf Zuwachs (kann leer sein) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Option(double weight, Map<String, Integer> effect)` | Macht die Wirkung unveränderlich. | `weight`<br>`effect` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double weight()` | – | – | – | – |
| `Map<String, Integer> effect()` | – | – | – | – |

## `DialogTreeMonteCarlo.Report`

```text
static final record DialogTreeMonteCarlo.Report
```

Ergebnis einer Simulation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `runs` | `int` | Anzahl der Durchläufe |
| `hits` | `Map<String, Integer>` | Trefferzahl je Ending in der Reihenfolge der Eingabe, zuletzt `NO_ENDING` |
| `warnings` | `List<String>` | Balance-Warnungen für Endings ohne Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int runs, Map<String, Integer> hits, List<String> warnings)` | Macht Trefferkarte und Warnungen unveränderlich. | `runs`<br>`hits`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int runs()` | – | – | – | – |
| `Map<String, Integer> hits()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `DialogTreeMonteCarlo.Step`

```text
static final record DialogTreeMonteCarlo.Step
```

Entscheidungspunkt mit mindestens einer Option.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `options` | `List<DialogTreeMonteCarlo.Option>` | Optionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(List<DialogTreeMonteCarlo.Option> options)` | Macht die Optionsliste unveränderlich und prüft, dass sie nicht leer ist. | `options` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<DialogTreeMonteCarlo.Option> options()` | – | – | – | – |

## `DocSandboxRunner`

```text
final class DocSandboxRunner
```

Doku-Sandbox-Runner für eingebettete vJava-Beispiele (`#3239`). Jeder `vjava`-Block aus den Markdown-Dateien unter `docs` wird mit `VJavaParser` übersetzt. Fragmente (mit `<!-- verify: skip -->` markiert) werden wie im Referenzgenerator in ein `label`-Gerüst gelegt, falls der Block ohne Gerüst nicht übersetzbar ist. Die Ausgabe ist der SHA-256 der kanonischen Darstellung von `de.swfdtf.parser.VJavaAst.ScriptFileAst`; sie ist deterministisch, weil der Parser keine Zufallswerte und keine Zeitstempel verwendet. Der lokale Worker `startWorker()` hört nur auf die Loopback-Adresse und bietet eine interaktive HTML-Oberfläche (`GET /`), die eingebetteten Snippets als JSON (`GET /snippets`), den Text-Digest (`POST /run`) sowie eine deterministische PNG-Szenenvorschau (`POST /preview`) über `PngImageCodec`. Er ist keine Netzwerkdienst-Schnittstelle: Eingaben sind nicht vertrauenswürdig, es gibt ein Größenlimit von `{@value #MAX_BODY_BYTES}` Byte, und Antworten enthalten nur Digest, Vorschau-PNG oder Fehlermeldung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BODY_BYTES` | `int` | `1048576` | Größenlimit für einen eingehenden Snippet-Body in Byte. |
| `PREVIEW_WIDTH` | `int` | `240` | Breite der deterministischen Szenenvorschau in Pixeln. |
| `PREVIEW_HEIGHT` | `int` | `135` | Höhe der deterministischen Szenenvorschau in Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocSandboxRunner.Outcome> runAll(Path docsDir)` | Führt alle `vjava`-Blöcke der Markdown-Dateien in `docsDir` und ihren Unterordnern aus. | `docsDir`: Dokumentationsordner | Ergebnisse in Dateireihenfolge und Blockreihenfolge | `IOException`: bei Lesefehlern |
| `static List<DocSandboxRunner.Block> vjavaBlocks(Path docsDir)` | Sammelt alle `vjava`-Blöcke der Markdown-Dateien in `docsDir` mit Unterordnern. Die Einrückung des Zauns wird je Zeile abgezogen, wie es CommonMark vorsieht; so stehen Blöcke in Listen korrekt am Zeilenanfang. | `docsDir`: Dokumentationsordner | Blöcke in Dateireihenfolge und Blockreihenfolge | `IOException`: bei Lesefehlern |
| `static DocSandboxRunner.Outcome run(String location, String source)` | Übersetzt ein einzelnes Snippet und liefert den Digest oder die Fehlermeldung. | `location`: Herkunft für die Ausgabe<br>`source`: vJava-Quelltext | Ergebnis, nie `null` | – |
| `static byte[] previewPng(String source)` | Rendert für ein gültiges vJava-Snippet eine deterministische `{@value #PREVIEW_WIDTH}`×`{@value #PREVIEW_HEIGHT}` PNG-Szenenvorschau ohne OpenGL oder `java.awt`. | `source`: vJava-Quelltext | deterministische PNG-Bytes | `IllegalArgumentException`: wenn das Snippet nicht übersetzt werden kann |
| `static HttpServer startWorker()` | Startet den lokalen Worker auf `127.0.0.1` mit zufälligem freien Port und Dokumentationsordner `docs`. | – | laufender Server; Aufrufer ruft `HttpServer#stop(int)` | `IOException`: wenn der Port nicht gebunden werden kann |
| `static HttpServer startWorker(Path docsDir, int port)` | Startet den lokalen Worker auf `127.0.0.1` mit konfigurierbarem Dokumentationsordner und Port. | `docsDir`: Dokumentationsordner für `GET /` und `GET /snippets`<br>`port`: Port (`0` für zufälligen freien Port) | laufender Server; Aufrufer ruft `HttpServer#stop(int)` | `IOException`: wenn der Port nicht gebunden werden kann |
| `static void main(String[] args)` | Kommandozeileneinstieg zum Start des lokalen Sandbox-Workers. | `args`: optional `[--docs <Ordner>] [--port <Port>]` | – | `IOException`: bei Start- oder Lesefehlern |

## `DocSandboxRunner.Block`

```text
static final record DocSandboxRunner.Block
```

Ein vJava-Block aus der Dokumentation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Herkunft, z. B. `sprachreferenz.md:42` |
| `source` | `String` | Quelltext ohne Zaun-Einrückung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(String location, String source)` | – | `location`<br>`source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String source()` | – | – | – | – |

## `DocSandboxRunner.Outcome`

```text
static final record DocSandboxRunner.Outcome
```

Ergebnis eines Snippet-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `location` | `String` | Herkunft, z. B. `sprachreferenz.md:42` |
| `digest` | `String` | SHA-256 der kanonischen Ausgabe, `null` bei Fehler |
| `error` | `String` | Fehlermeldung, `null` bei Erfolg |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Outcome(String location, String digest, String error)` | – | `location`<br>`digest`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String location()` | – | – | – | – |
| `String digest()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `DocSnippetVerifier`

```text
final class DocSnippetVerifier
```

Prüft die Codeblöcke der Dokumentation gegen die aktuelle Engine-API (#3240). `` ```java ``-Blöcke werden mit dem JDK-Compiler gegen den Laufzeit-Klassenpfad übersetzt; Imports stehen oben, der restliche Inhalt wird in eine Klasse gelegt. `` ```vjava ``-Blöcke laufen durch den `VJavaLinter`. Ein Block, dem unmittelbar eine Zeile `<!-- verify: skip ... -->` vorausgeht, ist ein bewusst unvollständiges Fragment und wird nicht geprüft; die Anzahl wird ausgegeben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIP_MARKER` | `String` | `"<!-- verify: skip"` | Markierung, die einen Block als nicht prüfbares Fragment kennzeichnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocSnippetVerifier.Snippet> extract(Path markdown)` | Extrahiert alle `java`- und `vjava`-Blöcke einer Markdown-Datei. | `markdown`: Datei | Blöcke, auch übersprungene (ohne Marker-Auswertung hier, siehe `verifyAll(Path)`) | `IOException`: bei Lesefehlern |
| `static DocSnippetVerifier.Result verifyAll(Path docsDir)` | Prüft alle `.md`-Dateien in `docsDir` und seinen Unterordnern. | `docsDir`: Dokumentationsordner | Ergebnis mit Fehlschlägen | `IOException`: bei Lese- oder Schreibfehlern im Arbeitsverzeichnis |
| `static void main(String[] args)` | Einstieg für Gradle (`verifyDocSnippets`). Beendet den Prozess mit 1 bei Fehlschlägen. | `args`: optional: Dokumentationsordner (Standard: `docs`) | – | `IOException`: bei Lesefehlern |

## `DocSnippetVerifier.Failure`

```text
static final record DocSnippetVerifier.Failure
```

Ein fehlgeschlagener Block mit Diagnose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `snippet` | `DocSnippetVerifier.Snippet` | betroffener Block |
| `message` | `String` | Fehlermeldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Failure(DocSnippetVerifier.Snippet snippet, String message)` | – | `snippet`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DocSnippetVerifier.Snippet snippet()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DocSnippetVerifier.Result`

```text
static final record DocSnippetVerifier.Result
```

Ergebnis eines Laufs über alle Markdown-Dateien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `checked` | `int` | Anzahl geprüfter Blöcke |
| `skipped` | `int` | Anzahl als Fragment übersprungener Blöcke |
| `failures` | `List<DocSnippetVerifier.Failure>` | fehlgeschlagene Blöcke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int checked, int skipped, List<DocSnippetVerifier.Failure> failures)` | – | `checked`<br>`skipped`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int checked()` | – | – | – | – |
| `int skipped()` | – | – | – | – |
| `List<DocSnippetVerifier.Failure> failures()` | – | – | – | – |

## `DocSnippetVerifier.Snippet`

```text
static final record DocSnippetVerifier.Snippet
```

Ein extrahierter Codeblock.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Markdown-Datei |
| `line` | `int` | Zeilennummer der öffnenden Zeile |
| `lang` | `String` | Sprache (`java` oder `vjava`) |
| `code` | `String` | Blockinhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snippet(Path file, int line, String lang, String code)` | – | `file`<br>`line`<br>`lang`<br>`code` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String lang()` | – | – | – | – |
| `String code()` | – | – | – | – |

## `DocTestRunner`

```text
final class DocTestRunner
```

Führt die Code-Blöcke (`` ```vjava ``) in `///`-Dokumentationskommentaren als Tests aus (`#5364`). Jedes Beispiel wird mit dem echten Parser, Typprüfer und Interpreter der Kernsprache als Funktionsrumpf im Modul seiner Datei übersetzt und ausgeführt; es sieht also alle Deklarationen dieser Datei. Eine Zeile `ausdruck // => wert` prüft zusätzlich die Textdarstellung des Ergebnisses. Fehler werden mit Datei und Zeilennummer im Original gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DocTestRunner.Example> extract(Path file, String source)` | Sammelt die Beispiele eines Quelltexts. | `file`: Quelldatei<br>`source`: Quelltext | Beispiele in Dokumentreihenfolge | – |
| `static DocTestRunner.Report run(Path root)` | Führt alle Beispiele aller `.vjava`-Dateien aus. | `root`: Datei oder Verzeichnis (rekursiv) | Ergebnis | `IOException`: bei Lesefehlern |
| `static void main(String[] args)` | Kommandozeileneinstieg: `DocTestRunner <datei\|verzeichnis>`. | `args`: Argumente | – | `IOException`: bei Lesefehlern |

## `DocTestRunner.Example`

```text
static final record DocTestRunner.Example
```

Ein Beispiel aus einem Doc-Kommentar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Quelldatei |
| `fenceLine` | `int` | 1-basierte Zeile des öffnenden Zauns |
| `lines` | `List<String>` | Code-Zeilen (Zeile `i` steht in der Datei bei `fenceLine + 1 + i`) |
| `closed` | `boolean` | ob der Zaun geschlossen wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Example(Path file, int fenceLine, List<String> lines, boolean closed)` | Kopiert die Zeilen. | `file`<br>`fenceLine`<br>`lines`<br>`closed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int fenceLine()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |
| `boolean closed()` | – | – | – | – |

## `DocTestRunner.Failure`

```text
static final record DocTestRunner.Failure
```

Ein fehlgeschlagenes Beispiel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Quelldatei |
| `line` | `int` | 1-basierte Zeile des Fehlers |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Failure(Path file, int line, String message)` | – | `file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `DocTestRunner.Report`

```text
static final record DocTestRunner.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `examples` | `int` | Anzahl der gefundenen Beispiele |
| `failures` | `List<DocTestRunner.Failure>` | Fehlschläge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int examples, List<DocTestRunner.Failure> failures)` | Kopiert die Liste. | `examples`<br>`failures` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Liefert, ob alle Beispiele bestanden haben. | – | `true` ohne Fehlschlag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int examples()` | – | – | – | – |
| `List<DocTestRunner.Failure> failures()` | – | – | – | – |

## `DrawCallBatchBenchmark`

```text
final class DrawCallBatchBenchmark
```

Draw-Call-Batching-Effizienz-Benchmark für gemischte Sprites, Partikel und Text-Glyphen (`#3254`). Speist `{@value #DEFAULT_ITEM_COUNT}` gemischte, verschachtelt eingereichte Renderelemente (Sprites, Partikel und Glyphen) in den produktiven `MultiDrawIndirectBatcher` samt `MultiDrawIndirectBatcher.TextureArrayIndirection` und prüft, dass identische Material-Layer auf höchstens `{@value #DEFAULT_MAX_DRAW_CALLS}` Draw-Calls zusammengefasst werden. Zusätzlich misst `DynamicTextureAtlas#computeBatchStats(List)` die Textur-Bind-Reduktion.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ITEM_COUNT` | `int` | `1000` | Standardanzahl gemischter Elemente pro Frame. |
| `DEFAULT_MAX_DRAW_CALLS` | `int` | `12` | Standard-Obergrenze für Draw-Calls pro Frame. |
| `DEFAULT_FRAMES` | `int` | `100` | Standard-Anzahl gemessener Frames. |
| `DEFAULT_WARMUP` | `int` | `20` | Standard-Anzahl Warmup-Frames. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DrawCallBatchBenchmark.Report runDefault()` | Führt den Standard-Benchmark mit 1.000 gemischten Sprites (500), Partikeln (300) und Glyphen (200) über 8 Material-Layer aus (Limit: `{@value #DEFAULT_MAX_DRAW_CALLS}` Draw-Calls). | – | `Report` | – |
| `static DrawCallBatchBenchmark.Report run(int itemCount, int spriteMaterials, int particleMaterials, int glyphMaterials, int maxAllowedDrawCalls, int frames, int warmup)` | Führt den Batching-Benchmark mit konfigurierbarer Material- und Elementverteilung aus. | `itemCount`: Gesamtanzahl Elemente pro Frame (`> 0`)<br>`spriteMaterials`: Anzahl Sprite-Material-Buckets (`>= 1`)<br>`particleMaterials`: Anzahl Partikel-Material-Buckets (`>= 0`)<br>`glyphMaterials`: Anzahl Text-Glyphen-Material-Buckets (`>= 0`)<br>`maxAllowedDrawCalls`: erlaubtes Draw-Call-Limit (`>= 1`)<br>`frames`: gemessene Frames (`>= 1`)<br>`warmup`: Warmup-Frames (`>= 0`) | `Report` | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `[--max-draw-calls N]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | `0` bestanden, `1` Limit überschritten, `2` falscher Aufruf | – |
| `static void main(String[] args)` | Startpunkt für den Gradle-Task `drawCallBenchmark`. | `args`: CLI-Argumente | – | – |

## `DrawCallBatchBenchmark.Report`

```text
static final record DrawCallBatchBenchmark.Report
```

Messbericht des Batching-Benchmarks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemsPerFrame` | `int` | Anzahl eingereichter Sprites/Partikel/Glyphen pro Frame |
| `distinctMaterials` | `int` | Anzahl genutzter Material-Buckets |
| `unbatchedDrawCalls` | `int` | Draw-Calls ohne Batching (= `itemsPerFrame`) |
| `batchedDrawCalls` | `int` | Draw-Calls mit `MultiDrawIndirectBatcher` |
| `materialStateChanges` | `int` | Anzahl `bindMaterial`-Zustandswechsel pro Frame |
| `maxAllowedDrawCalls` | `int` | konfiguriertes Draw-Call-Limit |
| `atlasBindReduction` | `double` | Bind-Reduktion laut `DynamicTextureAtlas` in `[0, 1]` |
| `avgFrameMicros` | `double` | durchschnittliche CPU-Zeit pro Batch-Frame in Mikrosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int itemsPerFrame, int distinctMaterials, int unbatchedDrawCalls, int batchedDrawCalls, int materialStateChanges, int maxAllowedDrawCalls, double atlasBindReduction, double avgFrameMicros)` | – | `itemsPerFrame`<br>`distinctMaterials`<br>`unbatchedDrawCalls`<br>`batchedDrawCalls`<br>`materialStateChanges`<br>`maxAllowedDrawCalls`<br>`atlasBindReduction`<br>`avgFrameMicros` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Prüft, ob Draw-Calls und State-Changes das Limit einhalten. | – | `true` bei `batchedDrawCalls <= maxAllowedDrawCalls` | – |
| `String formatSummary()` | Formatiert eine kompakte Ergebniszeile. | – | formatierte Kennzahlenzeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int itemsPerFrame()` | – | – | – | – |
| `int distinctMaterials()` | – | – | – | – |
| `int unbatchedDrawCalls()` | – | – | – | – |
| `int batchedDrawCalls()` | – | – | – | – |
| `int materialStateChanges()` | – | – | – | – |
| `int maxAllowedDrawCalls()` | – | – | – | – |
| `double atlasBindReduction()` | – | – | – | – |
| `double avgFrameMicros()` | – | – | – | – |

## `DrawCallInspector`

```text
final class DrawCallInspector
```

Draw-Call-Inspektor eines Einzel-Frames (`#1321`): listet die Draw-Calls mit gebundenem Ziel und Zustand und hebt den gewählten im Vorschau-Framebuffer hervor. Die Nummern beginnen bei 1. Zur Hervorhebung wird der Frame neu eingereicht, abgedunkelt und genau die Geometrie des gewählten Draws unter seinem Viewport und Scissor in Magenta darübergezeichnet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIM` | `float` | `0.25` | Anteil, auf den der übrige Frame abgedunkelt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawCallInspector(RenderDevice device, RenderCommandBuffer frame, RenderTarget target)` | Erzeugt den Inspektor. | `device`: Backend<br>`frame`: aufgezeichnete Befehle des Frames<br>`target`: Vorschau-Framebuffer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DrawCallInspector.Draw> draws()` | Liefert die Draw-Calls in Reihenfolge. | – | Liste | – |
| `void renderFrame()` | Rendert den Frame unverändert in das Ziel. | – | – | – |
| `void highlight(int number)` | Hebt einen Draw-Call hervor. | `number`: Nummer ab 1 | – | `IllegalArgumentException`: bei unbekannter Nummer |

## `DrawCallInspector.Draw`

```text
static final record DrawCallInspector.Draw
```

Ein Draw-Call.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `int` | Nummer ab 1 |
| `triangles` | `int` | Anzahl Dreiecke |
| `blend` | `RenderBlendMode` | aktiver Mischmodus |
| `viewport` | `RenderCommandBuffer.Viewport` | aktiver Viewport oder `null` |
| `scissor` | `RenderCommandBuffer.Scissor` | aktiver Scissor oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(int number, int triangles, RenderBlendMode blend, RenderCommandBuffer.Viewport viewport, RenderCommandBuffer.Scissor scissor)` | – | `number`<br>`triangles`<br>`blend`<br>`viewport`<br>`scissor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int number()` | – | – | – | – |
| `int triangles()` | – | – | – | – |
| `RenderBlendMode blend()` | – | – | – | – |
| `RenderCommandBuffer.Viewport viewport()` | – | – | – | – |
| `RenderCommandBuffer.Scissor scissor()` | – | – | – | – |

## `DslFuzzer`

```text
final class DslFuzzer
```

Coverage-gestütztes Fuzzing-Harness für `VJavaLexer`, `VJavaParser` und `ConditionEvaluator` (`#3223`). Arbeitet wie ein LibFuzzer-Lauf in reinem Java (ohne Jazzer): Mutatoren (Bit-Flips, Einfügen/Löschen, Wörterbuch-Token, Zeilen-Duplikate, Splicing mit anderen Korpus-Einträgen) erzeugen Eingaben; jede Ausführung liefert über eine `FeatureSink` Abdeckungsmerkmale; Eingaben mit neuen Merkmalen wandern in den Korpus. Als Abdeckungssignal dienen statt Bytecode-Kanten Verhaltensmerkmale des Zielcodes (Token-Typ-Bigramme und Längenklassen, AST-Knotenarten und deren Bigramme, Ergebnistypen sowie normalisierte Fehlerpfade — je Fehlermeldungs-Schablone ein eigener Zweig). Erwartete, dokumentierte Ausnahmen gelten als behandelt; jede andere Ausnahme, jeder `Error` (z. B. `StackOverflowError`, `OutOfMemoryError`) und jede Überschreitung des Zeitlimits je Eingabe ist ein `Finding`, dessen Eingabe per Delta-Debugging minimiert wird. Der Korpus wird am Ende auf eine minimale merkmalserhaltende Teilmenge reduziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_INPUT_LENGTH` | `int` | `4096` | Höchstlänge einer generierten Eingabe in Zeichen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DslFuzzer.FuzzTarget> defaultTargets()` | Standardziele: Lexer, Parser (inklusive Makro-Vorverarbeitung) und Bedingungs-Auswerter. | – | Ziele | – |
| `static DslFuzzer.Report fuzz(DslFuzzer.FuzzTarget target, DslFuzzer.Options options)` | Fuzzt ein Ziel. | `target`: Ziel<br>`options`: Laufparameter | Bericht | – |
| `static List<String> minimizeCorpus(Map<String, Set<String>> featuresByInput)` | Reduziert einen Korpus auf eine merkmalserhaltende Teilmenge (wie `-merge=1` bei LibFuzzer: kürzeste Eingaben zuerst, eine Eingabe bleibt nur, wenn sie ein noch nicht abgedecktes Merkmal beiträgt). | `featuresByInput`: Eingabe → Merkmale | minimierter Korpus | – |
| `static void main(String[] args)` | Kommandozeilen-Einstieg für CI (`./gradlew fuzzDsl -PfuzzSeconds=600`): fuzzt alle Standardziele und beendet sich mit Exit-Code 1, wenn es Funde gibt. | `args`: `[Gesamtsekunden] [Saat]` | – | – |

## `DslFuzzer.FeatureSink`

```text
static interface DslFuzzer.FeatureSink
```

Empfängt Abdeckungsmerkmale einer Ausführung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hit(String feature)` | Meldet ein Merkmal. | `feature`: Merkmal (beliebiger stabiler Text) | – | – |

## `DslFuzzer.Finding`

```text
static final record DslFuzzer.Finding
```

Ein Fund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Zielname |
| `kind` | `DslFuzzer.FindingKind` | Art |
| `signature` | `String` | Ausnahmeklasse und oberster Stack-Frame |
| `minimizedInput` | `String` | minimierte Eingabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String target, DslFuzzer.FindingKind kind, String signature, String minimizedInput)` | – | `target`<br>`kind`<br>`signature`<br>`minimizedInput` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `DslFuzzer.FindingKind kind()` | – | – | – | – |
| `String signature()` | – | – | – | – |
| `String minimizedInput()` | – | – | – | – |

## `DslFuzzer.FindingKind`

```text
static final enum DslFuzzer.FindingKind
```

Art eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRASH` | Unbehandelte Ausnahme oder `Error`. |
| `TIMEOUT` | Zeitlimit je Eingabe überschritten. |
| `OOM` | `OutOfMemoryError`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DslFuzzer.FindingKind[] values()` | – | – | – | – |
| `static DslFuzzer.FindingKind valueOf(String name)` | – | `name` | – | – |

## `DslFuzzer.FuzzTarget`

```text
static interface DslFuzzer.FuzzTarget
```

Ein Fuzzing-Ziel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Ziels. | – | Name | – |
| `void execute(String input, DslFuzzer.FeatureSink sink)` | Führt das Ziel mit einer Eingabe aus. | `input`: Eingabe<br>`sink`: Abdeckungsmerkmale | – | `Exception`: wenn das Ziel eine Ausnahme wirft |
| `boolean expected(Throwable failure)` | Gibt an, ob eine Ausnahme dokumentiert und damit behandelt ist. | `failure`: aufgetretene Ausnahme | `true`, wenn erwartet | – |
| `List<String> seeds()` | Start-Korpus. | – | Saat-Eingaben | – |

## `DslFuzzer.Options`

```text
static final record DslFuzzer.Options
```

Laufparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | Zufallssaat (Läufe sind bei gleicher Saat und Ausführungszahl reproduzierbar) |
| `budget` | `Duration` | Zeitbudget je Ziel |
| `maxExecutions` | `long` | Höchstzahl Ausführungen je Ziel |
| `inputTimeout` | `Duration` | Zeitlimit je Eingabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(long seed, Duration budget, long maxExecutions, Duration inputTimeout)` | Validiert die Parameter. | `seed`: Saat<br>`budget`: Zeitbudget<br>`maxExecutions`: Höchstzahl Ausführungen<br>`inputTimeout`: Zeitlimit je Eingabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `Duration budget()` | – | – | – | – |
| `long maxExecutions()` | – | – | – | – |
| `Duration inputTimeout()` | – | – | – | – |

## `DslFuzzer.Report`

```text
static final record DslFuzzer.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Zielname |
| `executions` | `long` | Anzahl Ausführungen |
| `features` | `int` | Anzahl unterschiedlicher Merkmale |
| `corpusSize` | `int` | Korpusgröße vor der Minimierung |
| `minimizedCorpus` | `List<String>` | merkmalserhaltend minimierter Korpus |
| `findings` | `List<DslFuzzer.Finding>` | Funde (leer = sauber) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String target, long executions, int features, int corpusSize, List<String> minimizedCorpus, List<DslFuzzer.Finding> findings)` | Kopiert die Listen unveränderlich. | `target`: Zielname<br>`executions`: Ausführungen<br>`features`: Merkmale<br>`corpusSize`: Korpusgröße<br>`minimizedCorpus`: minimierter Korpus<br>`findings`: Funde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |
| `long executions()` | – | – | – | – |
| `int features()` | – | – | – | – |
| `int corpusSize()` | – | – | – | – |
| `List<String> minimizedCorpus()` | – | – | – | – |
| `List<DslFuzzer.Finding> findings()` | – | – | – | – |

## `DubTimingRiskChecker`

```text
final class DubTimingRiskChecker
```

Zielsprachabhängige Lip-Flap- und Voice-Budget-Prüfung (`#2642`). Schätzt die Sprechdauer einer Übersetzung aus Silben pro Sekunde je Zielsprache und setzt sie ins Verhältnis zur Referenz-Audiodauer der Quellsprache. Jede Zeile erhält ein Duration-Ratio (`geschätzt / Referenz`); Zeilen mit einem Ratio über `RISK_RATIO` (1,25) werden als `CODE_RISK` markiert. Die Silbenzahl ist eine Näherung über Vokalgruppen je Wort bzw. für Japanisch über Schriftzeichen; die Silben-pro-Sekunde-Werte sind feste Richtwerte je Sprache. CLI: `run(args, out, err)` liest eine TSV-Datei mit den Spalten `id`, `lang`, `referenzSekunden`, `text` (eine Kopfzeile ist optional) und gibt einen Bericht aus. Rückgabe `0` ohne Risiko, `1` bei mindestens einem Risiko, `2` bei Nutzungs- oder Lesefehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RISK_RATIO` | `double` | `1.25` | Schwelle des Duration-Ratio, ab der eine Zeile riskant ist (exklusiv). |
| `CODE_RISK` | `String` | `"DUB_TIMING_RISK"` | Diagnosecode für riskante Zeilen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DubTimingRiskChecker()` | Erstellt einen `DubTimingRiskChecker`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DubTimingRiskChecker.Row evaluate(String lineId, String language, String translatedText, double referenceSeconds)` | Bewertet eine einzelne Übersetzungszeile. | `lineId`: Zeilen-ID<br>`language`: Zielsprache (z. B. `de`, `ru`; unbekannte Sprachen nutzen 4,5 Silben/s)<br>`translatedText`: übersetzter Text<br>`referenceSeconds`: Referenz-Audiodauer der Quellsprache in Sekunden (muss `> 0` sein) | bewertete Zeile | `NullPointerException`: wenn ein Textargument `null` ist<br>`IllegalArgumentException`: wenn die Referenzdauer nicht positiv ist |
| `static String formatReport(List<DubTimingRiskChecker.Row> rows)` | Formatiert Bewertungszeilen als Text-Tabelle mit Duration-Ratio je Zeile. | `rows`: bewertete Zeilen | Bericht mit einer Zeile je Eintrag und Zusammenfassung | `NullPointerException`: wenn `rows` `null` ist |
| `static int run(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg: liest eine TSV-Datei und schreibt den Bericht auf `out`. | `args`: `<datei.tsv>` mit Spalten `id`, `lang`, `referenzSekunden`, `text`<br>`out`: Ausgabe für den Bericht<br>`err`: Ausgabe für Fehlermeldungen | `0` ohne Risiko, `1` mit Risiko, `2` bei Nutzungs- oder Lesefehlern | `NullPointerException`: wenn ein Argument `null` ist |

## `DubTimingRiskChecker.Row`

```text
static final record DubTimingRiskChecker.Row
```

Ergebniszeile der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineId` | `String` | Zeilen-ID |
| `language` | `String` | Zielsprache (Kleinbuchstaben, z. B. `de`) |
| `estimatedSeconds` | `double` | geschätzte Sprechdauer der Übersetzung in Sekunden |
| `referenceSeconds` | `double` | Referenz-Audiodauer der Quellsprache in Sekunden |
| `ratio` | `double` | Duration-Ratio (`estimatedSeconds / referenceSeconds`) |
| `risk` | `boolean` | `true`, wenn `ratio > RISK_RATIO` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String lineId, String language, double estimatedSeconds, double referenceSeconds, double ratio, boolean risk)` | Prüft die Felder. | `lineId`: Zeilen-ID<br>`language`: Zielsprache<br>`estimatedSeconds`: geschätzte Sprechdauer<br>`referenceSeconds`: Referenzdauer<br>`ratio`: Duration-Ratio<br>`risk`: Risikoflag | `NullPointerException`: wenn ein Textfeld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String lineId()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `double estimatedSeconds()` | – | – | – | – |
| `double referenceSeconds()` | – | – | – | – |
| `double ratio()` | – | – | – | – |
| `boolean risk()` | – | – | – | – |

## `DuckCurve`

```text
final record DuckCurve
```

Ducking-Hüllkurve in dB (`#1343`): nach einem Voice-Trigger zum Zeitpunkt 0 senkt die Kurve die Lautstärke von Musik und Ambient linear in dB auf `-duckDb` (Attack), hält den Wert (Hold) und hebt ihn linear wieder auf 0 dB an (Release). Die Live-Hörprobe in OpenAL liegt außerhalb dieser Klasse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `duckDb` | `double` | Absenkung in dB als positive Zahl |
| `attackMs` | `double` | Dauer der Absenkung in Millisekunden |
| `holdMs` | `double` | Haltezeit auf der Absenkung in Millisekunden |
| `releaseMs` | `double` | Dauer der Rückkehr auf 0 dB in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DuckCurve(double duckDb, double attackMs, double holdMs, double releaseMs)` | Prüft die Parameter. | `duckDb`<br>`attackMs`<br>`holdMs`<br>`releaseMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double gainDbAt(double tMs)` | Pegeländerung zu einem Zeitpunkt nach dem Trigger. | `tMs`: Millisekunden seit dem Trigger | Pegeländerung in dB, zwischen `-duckDb` und 0; vor dem Trigger 0 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double duckDb()` | – | – | – | – |
| `double attackMs()` | – | – | – | – |
| `double holdMs()` | – | – | – | – |
| `double releaseMs()` | – | – | – | – |

## `DuplicateAssetDetector`

```text
final class DuplicateAssetDetector
```

Erkennt nahezu identische Bilder (dHash, 256 Bit) und neu kodierte WAV/OGG-Duplikate (Hüllkurven- Fingerprint) über Hamming-Distanzen (`#1313`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THRESHOLD` | `double` | `0.95` | Mindest-Ähnlichkeit eines gemeldeten Paars. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DuplicateAssetDetector()` | Erzeugt den Detektor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DuplicateAssetDetector.Duplicate> find(Collection<Path> files)` | Vergleicht alle Bilder und alle Audiodateien paarweise; andere Endungen werden ignoriert. | `files`: Assets aus dem Katalog | Paare mit Ähnlichkeit ab `THRESHOLD` | `IOException`: bei Lese- oder Dekodierfehlern |

## `DuplicateAssetDetector.Duplicate`

```text
static final record DuplicateAssetDetector.Duplicate
```

Ein gemeldetes Dubletten-Paar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `first` | `Path` | erste Datei |
| `second` | `Path` | zweite Datei |
| `similarity` | `double` | Ähnlichkeit in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Duplicate(Path first, Path second, double similarity)` | – | `first`<br>`second`<br>`similarity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path first()` | – | – | – | – |
| `Path second()` | – | – | – | – |
| `double similarity()` | – | – | – | – |

## `EditorAnimLayers`

```text
final class EditorAnimLayers
```

Nicht-destruktive Korrekturebenen über einem Basis-`ClipAsset` im Keyframe-Editor (`#4977`). Der Original-Clip bleibt jederzeit unverändert. Sichtbare Ebenen mit Gewicht `> 0` werden in Reihenfolge auf die Basispose überblendet; das Ausblenden aller Korrekturebenen stellt den Original-Clip bitidentisch wieder her.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditorAnimLayers(ClipAsset baseClip)` | Erzeugt einen Ebenenstapel über dem unveränderlichen Basis-Clip. | `baseClip`: Original-Clip (z. B. Mocap) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EditorAnimLayers.Layer addLayer(String name, ClipAsset clip, float weight, boolean visible)` | Fügt eine neue Korrekturebene oben auf den Stapel an. | `name`: Ebenenname<br>`clip`: Korrektur-Clip (gleiche Bone-Anzahl)<br>`weight`: Anfangsgewicht in `[0, 1]`<br>`visible`: Anfangssichtbarkeit | angelegte Ebene | – |
| `void evaluate(float timeSeconds, PoseBuffer out, int poseIndex, PoseBuffer scratch)` | Wertet Basis-Clip und alle sichtbaren Korrekturebenen zum Zeitpunkt `timeSeconds` aus. | `timeSeconds`: Zeit in Sekunden<br>`out`: Ziel-Pose-Puffer<br>`poseIndex`: Ziel-Pose-Index<br>`scratch`: Hilfspuffer für aktive Ebenen (gleiche Bone-Anzahl) | – | – |
| `ClipAsset baseClip()` | Liefert den unveränderten Basis-Clip. | – | Basis-Clip | – |
| `List<EditorAnimLayers.Layer> layers()` | Liefert alle Korrekturebenen unveränderlich. | – | Ebenenliste | – |

## `EditorAnimLayers.Layer`

```text
static final class EditorAnimLayers.Layer
```

Einzelne nicht-destruktive Korrekturebene.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, ClipAsset clip, float weight, boolean visible)` | Erzeugt eine sichtbare Korrekturebene. | `name`: Ebenenname<br>`clip`: Korrektur-Clip (gleiche Bone-Anzahl wie Basis-Clip)<br>`weight`: Gewicht in `[0, 1]`<br>`visible`: Sichtbarkeitsflag | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Ebenennamen. | – | Name | – |
| `ClipAsset clip()` | Liefert den zugehörigen Korrektur-Clip. | – | Clip | – |
| `float weight()` | Liefert das aktuelle Mischgewicht in `[0, 1]`. | – | Gewicht | – |
| `void setWeight(float weight)` | Setzt das Mischgewicht (geklemmt auf `[0, 1]`). | `weight`: Gewicht | – | – |
| `boolean isVisible()` | Prüft, ob die Ebene sichtbar (aktiv) ist. | – | `true`, wenn sichtbar | – |
| `void setVisible(boolean visible)` | Blendet die Ebene ein oder aus. | `visible`: Sichtbarkeitsflag | – | – |

## `EditorConfigsBundle`

```text
final class EditorConfigsBundle
```

Erzeugt die Editor-Konfiguration für Zed und Helix mit Anbindung an den vJava-Sprachserver und die Tree-sitter-Grammatik (`#5351`). Helix liest `languages.toml` direkt. Zed verlangt für eine neue Sprache eine Extension mit Rust-Teil, die Zed beim Installieren selbst übersetzt (Rust-Toolchain nötig).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> serverCommand(Path engineLib)` | Baut den Startbefehl des Sprachservers aus einem Engine-Build. | `engineLib`: Verzeichnis mit den Jars (`build/install/KAGAYAKI/lib`) | Befehl samt Argumenten | – |
| `static Map<String, String> files(List<String> command, Path treeSitterDir)` | Erzeugt alle Dateien. | `command`: Startbefehl des Sprachservers, mindestens das Programm<br>`treeSitterDir`: Verzeichnis der Tree-sitter-Grammatik (Git-Arbeitskopie) | Inhalte je relativem Pfad | – |
| `static void write(Path target, List<String> command, Path treeSitterDir)` | Schreibt die Dateien von `files(List, Path)` unter ein Verzeichnis. | `target`: Zielverzeichnis<br>`command`: Startbefehl des Sprachservers<br>`treeSitterDir`: Verzeichnis der Tree-sitter-Grammatik | – | `IOException`: bei Schreibfehlern |

## `EditorMacro`

```text
final class EditorMacro
```

Makro-Rekorder mit parametrisierbaren Editor-Aktionsketten und `.kagmacro`-Format (`#1332`). Format (UTF-8): je Zeile ein Schritt, Befehl und Argumente durch Tabulatoren getrennt. In Argumenten stehen `\\`, `\t` und `\n` für Backslash, Tabulator und Zeilenumbruch; `${name}` ist ein Parameter. Zeilen mit `#` sind Kommentare. Befehle: `goto <offset>`, `find <text>` (markiert den nächsten Treffer ab Cursor, sonst Fehler), `insert <text>` (ersetzt die Markierung), `delete`, `replaceAll <alt> <neu>`, `gotoStart`, `gotoEnd`, `lineStart`, `lineEnd`, `action <paletten-id>`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditorMacro()` | Erzeugt ein leeres Makro. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<EditorMacro.Step> steps()` | Liefert die Schritte (editierbar durch Speichern und Laden). | – | unveränderliche Kopie | – |
| `void record(EditorMacro.Document document, StudioCommandPalette palette, String command, String... args)` | Führt einen Schritt aus und zeichnet ihn auf. | `document`: Dokument<br>`palette`: Command-Palette für `action`<br>`command`: Befehl<br>`args`: Argumente | – | – |
| `void play(EditorMacro.Document document, StudioCommandPalette palette, Map<String, String> parameters)` | Spielt das Makro ab. | `document`: Dokument<br>`palette`: Command-Palette<br>`parameters`: Werte für `${name}` | – | `IllegalArgumentException`: bei unbekanntem Befehl, fehlendem Parameter oder Treffer |
| `void bind(StudioCommandPalette palette, String name, Supplier<EditorMacro.Document> target, Map<String, String> parameters)` | Bindet das Makro als Befehl `macro.<name>` an die Palette. | `palette`: Palette<br>`name`: Makroname<br>`target`: liefert das aktive Dokument<br>`parameters`: Parameterwerte | – | – |
| `void save(Path file)` | Schreibt eine `.kagmacro`-Datei. | `file`: Ziel | – | `IOException`: bei Schreibfehlern |
| `static EditorMacro load(Path file)` | Lädt eine `.kagmacro`-Datei. | `file`: Quelle | Makro | `IOException`: bei Lesefehlern |

## `EditorMacro.Document`

```text
static final class EditorMacro.Document
```

Editorzustand: Text, Cursor und Markierungsende.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Document(String content)` | Erzeugt ein Dokument. | `content`: Inhalt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den Inhalt. | – | Text | – |

## `EditorMacro.Step`

```text
static final record EditorMacro.Step
```

Ein Schritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `command` | `String` | Befehl |
| `args` | `List<String>` | Argumente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String command, List<String> args)` | Kopiert die Argumente. | `command`<br>`args` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String command()` | – | – | – | – |
| `List<String> args()` | – | – | – | – |

## `EditorSupportMatrix`

```text
final class EditorSupportMatrix
```

Plugin-Kompatibilitätsmatrix (`#5395`): erzeugt aus JUnit-XML-Testberichten (Ausgabe der CI-Läufe) eine Tabelle, welche Features in welchen Editor-Versionen unterstützt werden. Ein Testfall gehört zur Matrix, wenn sein Name dem Muster `support[<Editor>|<Version>|<Feature>]` folgt. Ein Feature gilt als unterstützt, wenn alle Testfälle dieser Zelle bestanden haben. Übersprungene Testfälle erzeugen keinen Eintrag. Die Matrix ist eine Ableitung der Testergebnisse und wird nicht von Hand gepflegt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<EditorSupportMatrix.Entry> readJUnitReports(Path reportDir)` | Liest alle `*.xml`-Berichte eines Verzeichnisses (nicht rekursiv) und extrahiert die Matrixeinträge. | `reportDir`: Verzeichnis mit JUnit-XML-Berichten | Einträge in Dateinamen- und Dokumentreihenfolge | `IOException`: bei Lese- oder XML-Fehlern |
| `static String markdown(List<EditorSupportMatrix.Entry> entries)` | Erzeugt die Markdown-Matrix: je Editor eine Tabelle mit Features als Zeilen und Versionen als Spalten. | `entries`: Matrixeinträge | Markdown-Text; `ja` = unterstützt, `nein` = Test fehlgeschlagen, `–` = nicht geprüft | – |

## `EditorSupportMatrix.Entry`

```text
static final record EditorSupportMatrix.Entry
```

Ein Ergebnis einer Zelle aus einem Testfall.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `editor` | `String` | Editorname |
| `version` | `String` | Editor-Version |
| `feature` | `String` | Feature |
| `passed` | `boolean` | `true`, wenn der Testfall bestanden hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String editor, String version, String feature, boolean passed)` | – | `editor`<br>`version`<br>`feature`<br>`passed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String editor()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String feature()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |

## `EffectAnalyzer`

```text
final class EffectAnalyzer
```

Escape- und Effektanalyse (`#5339`): klassifiziert Funktionen nach Seiteneffekten und meldet `@pure`-Funktionen, die nicht rein sind. State sind die veränderlichen Modulvariablen (`var`) und jede Modulvariable, deren Felder irgendwo beschrieben werden. KIR selbst kennt keine Modulvariablen; die State-Analyse läuft deshalb auf dem Kernsprachen-AST (`analyzeSource`), `analyze(KagayakiIr.Module)` erkennt in KIR nur I/O über Host-Builtins. Effekte pflanzen sich über Aufrufe und als Wert weitergereichte Funktionen fort. Ein Feldschreiben ist nur dann effektfrei, wenn das Ziel nachweislich nicht entkommen ist, also eine in der Funktion per Konstruktor erzeugte lokale Variable. Nicht auflösbare Aufrufe (Importe, Funktionsparameter) sind `Effect#UNKNOWN`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Set<EffectAnalyzer.Effect>> analyze(KagayakiIr.Module module)` | Klassifiziert KIR-Funktionen; Host-Builtins außer den rein rechnenden gelten als I/O. | `module`: KIR-Modul | Effekte je Funktion | – |
| `static EffectAnalyzer.Report analyzeSource(String sourceFile, String source)` | Prüft Typen und analysiert eine Kernsprachen-Quelle. | `sourceFile`: Dateiname für Positionen<br>`source`: vJava-Quelltext | Effekte und Meldungen | `IllegalArgumentException`: bei Typfehlern |
| `static EffectAnalyzer.Report analyze(VJavaCoreAst.ModuleUnit unit)` | Analysiert ein geparstes Modul. | `unit`: Modul | Effekte und Meldungen | – |

## `EffectAnalyzer.Effect`

```text
static final enum EffectAnalyzer.Effect
```

Seiteneffekt; eine Funktion ohne Effekte ist rein.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READS_STATE` | Liest State. |
| `WRITES_STATE` | Schreibt State oder verändert ein von außen sichtbares Objekt. |
| `IO` | Ein-/Ausgabe, Kanäle, Tasks, Zeit. |
| `UNKNOWN` | Aufruf, dessen Ziel nicht bekannt ist. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EffectAnalyzer.Effect[] values()` | – | – | – | – |
| `static EffectAnalyzer.Effect valueOf(String name)` | – | `name` | – | – |

## `EffectAnalyzer.Report`

```text
static final record EffectAnalyzer.Report
```

Ergebnis der Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `effects` | `Map<String, Set<EffectAnalyzer.Effect>>` | Effekte je Funktion (leer = rein) |
| `violations` | `List<EffectAnalyzer.Violation>` | Meldungen zu `@pure`-Funktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(Map<String, Set<EffectAnalyzer.Effect>> effects, List<EffectAnalyzer.Violation> violations)` | – | `effects`<br>`violations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Set<EffectAnalyzer.Effect>> effects()` | – | – | – | – |
| `List<EffectAnalyzer.Violation> violations()` | – | – | – | – |

## `EffectAnalyzer.Violation`

```text
static final record EffectAnalyzer.Violation
```

Meldung zu einer als `@pure` annotierten, nicht reinen Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `String` | Funktionsname |
| `line` | `int` | 1-basierte Zeile der Deklaration |
| `column` | `int` | 1-basierte Spalte |
| `effects` | `Set<EffectAnalyzer.Effect>` | festgestellte Effekte |
| `message` | `String` | Meldungstext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String function, int line, int column, Set<EffectAnalyzer.Effect> effects, String message)` | – | `function`<br>`line`<br>`column`<br>`effects`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String function()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `Set<EffectAnalyzer.Effect> effects()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `EnergyProbe`

```text
final class EnergyProbe
```

Energie-Sonde (`#5585`), der prüfbare Rechenteil. Berechnet den Energieverbrauch einer Szene in mWh auf zwei Wegen: aus der Akkuentladung zwischen zwei `dumpsys battery`-Ständen und aus einer Leistungsreihe in mW per Trapezintegration. Das Auslesen am Gerät und die Anzeige im Studio sind nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EnergyProbe.BatterySnapshot parseBatteryDump(String dump)` | Liest Ladestand, Spannung und Ladungszähler aus der Ausgabe von `dumpsys battery`. | `dump`: Ausgabe des Befehls | gelesener Akkustand | `IllegalArgumentException`: wenn ein Feld fehlt oder keine Zahl ist |
| `static double dischargeMilliWattHours(EnergyProbe.BatterySnapshot start, EnergyProbe.BatterySnapshot end)` | Energie aus der Akkuentladung: Ladungsverlust mal mittlere Spannung. | `start`: Akkustand am Anfang<br>`end`: Akkustand am Ende | verbrauchte Energie in mWh | `IllegalArgumentException`: wenn der Akku während der Messung geladen wurde |
| `static double integrateMilliWattHours(List<EnergyProbe.PowerSample> samples)` | Energie aus einer Leistungsreihe per Trapezregel. | `samples`: mindestens zwei Messwerte mit streng aufsteigenden Zeitpunkten | verbrauchte Energie in mWh | `IllegalArgumentException`: wenn weniger als zwei Werte vorliegen oder die Zeit nicht aufsteigt |
| `static EnergyProbe.SceneEnergy measureScene(String scene, List<EnergyProbe.PowerSample> samples)` | Energieverbrauch einer benannten Szene aus einer Leistungsreihe. | `scene`: Szenenname<br>`samples`: Leistungsreihe der Szene | Ergebnis der Szene | – |

## `EnergyProbe.BatterySnapshot`

```text
static final record EnergyProbe.BatterySnapshot
```

Akkustand aus `dumpsys battery`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `levelPercent` | `int` | Ladestand in Prozent |
| `voltageMilliVolt` | `int` | Spannung in mV |
| `chargeCounterMicroAmpHour` | `long` | Ladungszähler in µAh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatterySnapshot(int levelPercent, int voltageMilliVolt, long chargeCounterMicroAmpHour)` | – | `levelPercent`<br>`voltageMilliVolt`<br>`chargeCounterMicroAmpHour` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int levelPercent()` | – | – | – | – |
| `int voltageMilliVolt()` | – | – | – | – |
| `long chargeCounterMicroAmpHour()` | – | – | – | – |

## `EnergyProbe.PowerSample`

```text
static final record EnergyProbe.PowerSample
```

Ein Leistungsmesswert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `millis` | `long` | Zeitpunkt in Millisekunden, streng aufsteigend in einer Reihe |
| `milliwatts` | `double` | Leistungsaufnahme in mW |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PowerSample(long millis, double milliwatts)` | – | `millis`<br>`milliwatts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long millis()` | – | – | – | – |
| `double milliwatts()` | – | – | – | – |

## `EnergyProbe.SceneEnergy`

```text
static final record EnergyProbe.SceneEnergy
```

Energieverbrauch einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scene` | `String` | Szenenname |
| `milliWattHours` | `double` | verbrauchte Energie in mWh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneEnergy(String scene, double milliWattHours)` | – | `scene`<br>`milliWattHours` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scene()` | – | – | – | – |
| `double milliWattHours()` | – | – | – | – |

## `ExperimentalSyntaxGate`

```text
final class ExperimentalSyntaxGate
```

Feature-Gate für experimentelle vJava-Syntax (`#5419`). Experimentelle Syntaxerweiterungen werden per Dateikopf aktiviert, etwa `#![feature(pipe)]`. Der Kopf ist der Bereich vor der ersten Anweisung; nur dort wird die Angabe gelesen. Verwendet eine Datei ein Experiment-Konstrukt, ohne das Feature zu aktivieren, meldet `check(String)` eine Diagnose mit Aktivierungshinweis. Strings und Zeilenkommentare werden beim Suchen übersprungen. Die Nutzung aktivierter Features zählt `usageCounts()` im Speicher mit. Die Klasse ist bewusst vom Parser entkoppelt: Aufrufer entscheiden, ob sie den Gate vor dem Parsen ausführen. Die Zählung lebt nur im Arbeitsspeicher, eine Persistenz ist nicht vorgesehen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_NOT_ENABLED` | `String` | `"EXPERIMENTAL_NOT_ENABLED"` | Diagnosecode: Konstrukt eines nicht aktivierten Features. |
| `CODE_UNKNOWN_FEATURE` | `String` | `"EXPERIMENTAL_UNKNOWN_FEATURE"` | Diagnosecode: unbekannter Feature-Name im Dateikopf. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExperimentalSyntaxGate()` | Erstellt einen Gate ohne gesammelte Nutzungsdaten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ExperimentalSyntaxGate.Result check(String source)` | Prüft einen Quelltext auf nicht aktivierte experimentelle Konstrukte. | `source`: Quelltext einer `.vjava`-Datei | Ergebnis mit Diagnosen und Nutzungszählung | – |
| `Map<String, Long> usageCounts()` | Liefert die über alle Prüfungen summierte Nutzung aktivierter Features. | – | Kopie der Zählung je Feature-Name | – |

## `ExperimentalSyntaxGate.Diagnostic`

```text
static final record ExperimentalSyntaxGate.Diagnostic
```

Eine Gate-Diagnose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | maschinenlesbarer Diagnosecode |
| `feature` | `String` | betroffenes Feature bzw. der unbekannte Name |
| `line` | `int` | 1-basierte Zeile |
| `message` | `String` | menschenlesbare Meldung mit Aktivierungshinweis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String feature, int line, String message)` | – | `code`<br>`feature`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String feature()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ExperimentalSyntaxGate.Feature`

```text
static final enum ExperimentalSyntaxGate.Feature
```

Bekannte experimentelle Features.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PIPE` | Pipe-Operator `\|>`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ExperimentalSyntaxGate.Feature[] values()` | – | – | – | – |
| `static ExperimentalSyntaxGate.Feature valueOf(String name)` | – | `name` | – | – |
| `String id()` | Liefert den Namen, unter dem das Feature im Dateikopf aktiviert wird. | – | Feature-Name, z. B. `pipe` | – |
| `Pattern marker()` | Liefert das Muster, das das Konstrukt im Quelltext erkennt. | – | Konstrukt-Muster | – |
| `String description()` | Liefert eine kurze Beschreibung für Diagnosen. | – | Beschreibung des Konstrukts | – |
| `static Optional<ExperimentalSyntaxGate.Feature> ofId(String id)` | Sucht ein Feature über seinen Namen. | `id`: Feature-Name | das Feature oder leer, wenn der Name unbekannt ist | – |

## `ExperimentalSyntaxGate.Result`

```text
static final record ExperimentalSyntaxGate.Result
```

Ergebnis einer Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `Set<String>` | im Dateikopf aktivierte, bekannte Features |
| `diagnostics` | `List<ExperimentalSyntaxGate.Diagnostic>` | gefundene Diagnosen in Zeilenreihenfolge |
| `usage` | `Map<String, Integer>` | Anzahl der Konstrukte je aktiviertem Feature |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Set<String> enabled, List<ExperimentalSyntaxGate.Diagnostic> diagnostics, Map<String, Integer> usage)` | Erstellt ein Ergebnis mit unveränderlichen Kopien der Listen und Mengen. | `enabled`: aktivierte Features<br>`diagnostics`: Diagnosen<br>`usage`: Nutzungszählung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Prüft, ob keine Diagnose anfiel. | – | `true`, wenn die Datei den Gate besteht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> enabled()` | – | – | – | – |
| `List<ExperimentalSyntaxGate.Diagnostic> diagnostics()` | – | – | – | – |
| `Map<String, Integer> usage()` | – | – | – | – |

## `ExportPreFlightChecker`

```text
final class ExportPreFlightChecker
```

Self-contained release readiness validator for KAGAYAKI projects prior to standalone export. Verifies project directory existence, `project.vjava.json` loading and metadata completeness (`title`, `version`, `entryLabel`), `VJavaLinter#lint(Path)`, non-empty `assets/`, and `tl/` translation presence (reported as `CheckStatus#WARN` when absent), producing a structured `PreFlightReport` with a Markdown checklist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExportPreFlightChecker()` | Creates a new `ExportPreFlightChecker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ExportPreFlightChecker.PreFlightReport check(Path projectRoot)` | Runs all release pre-flight checks against `projectRoot`. | `projectRoot`: root directory of the KAGAYAKI project (must not be `null`) | immutable `PreFlightReport` | – |

## `ExportPreFlightChecker.CheckItem`

```text
static final record ExportPreFlightChecker.CheckItem
```

Individual check item in a `PreFlightReport`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | concise check name |
| `status` | `ExportPreFlightChecker.CheckStatus` | resulting `CheckStatus` |
| `details` | `String` | human-readable explanation of the check result |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CheckItem(String name, ExportPreFlightChecker.CheckStatus status, String details)` | Validates check name and status, normalizing null details to empty string. | `name`<br>`status`<br>`details` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ExportPreFlightChecker.CheckStatus status()` | – | – | – | – |
| `String details()` | – | – | – | – |

## `ExportPreFlightChecker.CheckStatus`

```text
static final enum ExportPreFlightChecker.CheckStatus
```

Outcome status of a single pre-flight validation check.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PASS` | Check succeeded without issues. |
| `WARN` | Non-fatal warning that does not block release readiness. |
| `FAIL` | Critical failure that blocks release export. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ExportPreFlightChecker.CheckStatus[] values()` | – | – | – | – |
| `static ExportPreFlightChecker.CheckStatus valueOf(String name)` | – | `name` | – | – |

## `ExportPreFlightChecker.PreFlightReport`

```text
static final record ExportPreFlightChecker.PreFlightReport
```

Aggregated pre-flight validation report with release readiness flag and Markdown summary.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `readyForRelease` | `boolean` | `true` when no `CheckItem` has `CheckStatus#FAIL` |
| `checks` | `List<ExportPreFlightChecker.CheckItem>` | unmodifiable ordered list of evaluated `CheckItem` entries |
| `summaryMarkdown` | `String` | Markdown-formatted checklist summarizing all checks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreFlightReport(boolean readyForRelease, List<ExportPreFlightChecker.CheckItem> checks, String summaryMarkdown)` | Normalizes null check list and summary Markdown values. | `readyForRelease`<br>`checks`<br>`summaryMarkdown` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean readyForRelease()` | – | – | – | – |
| `List<ExportPreFlightChecker.CheckItem> checks()` | – | – | – | – |
| `String summaryMarkdown()` | – | – | – | – |

## `ExtensionWalkthrough`

```text
final class ExtensionWalkthrough
```

Onboarding-Rundgang für Editor-Erweiterungen (`#5378`): Projektanlage, Ausführen und Debuggen als Schrittfolge. Jeder Schritt nennt einen Befehl, der im Repository existieren muss. Der Rundgang ist als Daten modelliert. Ein VSCode-Walkthrough-Manifest oder ein IntelliJ-Tipp ist daraus noch nicht erzeugt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ExtensionWalkthrough.Step> steps()` | Liefert die Schritte in Reihenfolge. | – | unveränderliche Liste | – |
| `static List<String> unresolvedCommands(Set<String> gradleTasks, Set<String> cliFlags)` | Prüft, ob jeder Befehl im Repository auffindbar ist. | `gradleTasks`: Namen der Gradle-Tasks aus `build.gradle`<br>`cliFlags`: CLI-Flags aus `Main.java`, z. B. `--create-template` | Problemtexte je Schritt; leer, wenn der Rundgang vollständig durchlaufbar ist | – |

## `ExtensionWalkthrough.Step`

```text
static final record ExtensionWalkthrough.Step
```

Ein Schritt des Rundgangs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `title` | `String` | Überschrift |
| `instruction` | `String` | Anleitung in einem Satz |
| `command` | `String` | Befehl: `./gradlew <task>` oder ein CLI-Flag wie `--create-template` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String id, String title, String instruction, String command)` | Prüft, dass alle Felder gesetzt sind. | `id`: Kennung<br>`title`: Überschrift<br>`instruction`: Anleitung<br>`command`: Befehl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String instruction()` | – | – | – | – |
| `String command()` | – | – | – | – |

## `ExternalEditorHotReload`

```text
final class ExternalEditorHotReload implements AutoCloseable
```

Hot-Reload aus externen Editoren (`#5360`): pollt in einem Daemon-Thread den `HotReloadWatcher` eines Projekts und ruft bei jeder Änderung an `.vjava`-Skripten oder der Projektdatei den Callback auf, etwa `StudioBridge#onReload()`. Die Erkennung läuft unabhängig vom Editor: Speichern in VS Code oder IntelliJ ändert nur die Datei auf dem Datenträger. Ein Fehler im Callback oder beim Scan beendet den Poll-Thread nicht; der letzte Fehler bleibt über `lastError()` abfragbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExternalEditorHotReload(Path projectRoot, long pollIntervalMillis, Consumer<HotReloadWatcher.ReloadDelta> onChange)` | Erstellt einen Hot-Reload-Watcher für ein Projekt. Noch nicht gestartet, siehe `start()`. | `projectRoot`: vorhandenes KAGAYAKI-Projektverzeichnis<br>`pollIntervalMillis`: Abfrageintervall in Millisekunden, muss größer als 0 sein<br>`onChange`: Callback mit dem Änderungsdelta, nie `null` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn das Intervall nicht positiv ist oder das Verzeichnis fehlt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Startet den Hintergrund-Poll. Der aktuelle Dateistand dient als Ausgangsbasis, ohne Callback. Mehrfacher Aufruf ist wirkungslos. | – | – | `UncheckedIOException`: wenn das Projekt beim ersten Scan nicht gelesen werden kann |
| `RuntimeException lastError()` | Liefert den letzten Fehler aus Scan oder Callback, oder `null`, wenn seit dem Start keiner auftrat. | – | letzter Laufzeitfehler oder `null` | – |
| `void close()` | Stoppt den Hintergrund-Poll. Ein späterer Aufruf von `start()` ist nicht vorgesehen. | – | – | – |

## `FarmLifeSimStarter`

```text
final class FarmLifeSimStarter
```

Spielkern und Vorlagen-Generator des Starter-Templates `FARMING_LIFE_SIM` (`#3040`): ein Dorf-Grundstück mit 24 bewirtschaftbaren Bodenfeldern, drei Saatgutsorten, einer Gießkanne (Ausdauerkosten je Feld über `FarmSimClock`), einer Versandkiste (Verkaufserlöse über `Wallet`) und zwei NPC-Tagesplänen. Die Pflanzen-Zeiten stammen aus `FarmingTickSubsystem#CROPS`, die Wachstums- und Gießlogik aus `FarmSimClock`; Verkaufserlöse laufen über `Wallet`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLOT_COUNT` | `int` | `24` | Anzahl bewirtschaftbarer Bodenfelder. |
| `CURRENCY` | `String` | `"gold"` | Währung der Verkaufserlöse. |
| `SELL_PRICES` | `Map<String, Long>` | – | Verkaufspreis je Ernte-Einheit der drei Saatgutsorten. |
| `MAX_WATERINGS_PER_DAY` | `int` | `20` | Höchstzahl an Gießvorgängen je Tag (Ausdauer geteilt durch Gießkosten). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FarmLifeSimStarter()` | Erzeugt ein Grundstück am ersten Tag ohne Regen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> npcIds()` | Liefert die IDs der beiden Dorf-NPCs mit Tagesplan. | – | NPC-IDs (`mira`, `tomas`) | – |
| `static List<FarmLifeSimStarter.NpcScheduleEntry> npcSchedule(String npcId)` | Liefert den vollständigen Tagesplan eines Dorf-NPCs über alle vier Tageszeiten. | `npcId`: NPC-ID (`"mira"` oder `"tomas"`) | Tagesplaneinträge von Morgen bis Nacht | `IllegalArgumentException`: bei unbekannter NPC-ID |
| `FarmLifeSimStarter.NpcScheduleEntry currentNpcSchedule(String npcId)` | Liefert den aktuellen Tagesplaneintrag eines NPCs für das laufende `dayPart()`-Segment. | `npcId`: NPC-ID | aktueller Tagesplaneintrag | – |
| `String npcLocation(String npcId)` | Liefert den aktuellen Aufenthaltsort eines NPCs. | `npcId`: NPC-ID | Ortsname | – |
| `boolean plant(int plot, String seed)` | Pflanzt eine Saatgutsorte auf einem leeren Feld. | `plot`: Feldindex (`0..23`)<br>`seed`: Saatgutsorte aus `FarmingTickSubsystem#CROPS` | `true`, wenn gepflanzt | `IllegalArgumentException`: bei unbekannter Saatgutsorte oder ungültigem Feld |
| `boolean water(int plot)` | Gießt ein bepflanztes Feld mit der Gießkanne für den laufenden Tag. | `plot`: Feldindex | `true`, wenn bewässert | – |
| `FarmSimClock.DayPart advanceDayPart()` | Schaltet das Tageszeit-Segment eine Stufe weiter (`MORNING -> DAY -> EVENING -> NIGHT`). | – | neues Segment | – |
| `FarmSimClock.DayPart dayPart()` | Liefert das aktuelle Tageszeit-Segment. | – | Tageszeit-Segment | – |
| `int stamina()` | Liefert die verbleibende Tagesausdauer der Gießkanne. | – | Ausdauer | – |
| `void endDay()` | Beendet den Tag: Wachstum und Verdunstung laufen, der nächste Tag beginnt mit voller Ausdauer. | – | – | – |
| `int harvestRipe()` | Erntet alle reifen, noch nicht geernteten Felder in die Versandkiste. | – | Anzahl der neu geernteten Felder | – |
| `int shippingBoxCount()` | Liefert die Anzahl der aktuell in der Versandkiste liegenden Ernten. | – | Inhalt der Versandkiste | – |
| `long shipBox()` | Verkauft den Inhalt der Versandkiste zu `SELL_PRICES` und leert sie. | – | erzielter Erlös in `CURRENCY` | – |
| `int day()` | Liefert den aktuellen Spieltag (ab 1). | – | Spieltag | – |
| `int completedDays()` | Liefert die Anzahl abgeschlossener Tage. | – | beendete Tage | – |
| `boolean isRipe(int plot)` | Liefert, ob ein Feld reif ist. | `plot`: Feldindex | `true`, wenn reif | – |
| `int growth(int plot)` | Liefert den Wachstumsstand eines Feldes. | `plot`: Feldindex | Wachstumsstufe | – |
| `long balance()` | Liefert das Goldguthaben. | – | Guthaben in `CURRENCY` | – |

## `FarmLifeSimStarter.NpcScheduleEntry`

```text
static final record FarmLifeSimStarter.NpcScheduleEntry
```

Tagesplaneintrag eines Dorf-NPCs für ein `FarmSimClock.DayPart`-Segment.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `npcId` | `String` | technische NPC-ID |
| `displayName` | `String` | Anzeigename |
| `dayPart` | `FarmSimClock.DayPart` | Tageszeit-Segment |
| `location` | `String` | Aufenthaltsort im Dorf |
| `activity` | `String` | Tätigkeit in diesem Zeitfenster |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NpcScheduleEntry(String npcId, String displayName, FarmSimClock.DayPart dayPart, String location, String activity)` | – | `npcId`<br>`displayName`<br>`dayPart`<br>`location`<br>`activity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String npcId()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `FarmSimClock.DayPart dayPart()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `String activity()` | – | – | – | – |

## `FarmLifeSimStarter.Session`

```text
static final class FarmLifeSimStarter.Session
```

Schrittweise spielbare Sitzung des Farming-Templates für `@->{ ... }<<`-Skriptblöcke mit Save/Load-sicherem Aktionsprotokoll im `StateStore` (`#3040`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WATERED_PLOTS` | `int` | `20` | Anzahl Felder, die täglich gegossen werden (`{@value #MAX_WATERINGS_PER_DAY}`). |
| `TURNIP_PLOTS` | `int` | `10` | Anzahl Rüben-Felder in der Standard-Bepflanzung (Reifezeit 3 Tage). |
| `POTATO_WATERED_PLOTS` | `int` | `8` | Anzahl gegossener Kartoffel-Felder (Reifezeit 4 Tage). |
| `PUMPKIN_PLOTS` | `int` | `2` | Anzahl gegossener Kürbis-Felder (Reifezeit 6 Tage). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Session()` | Erzeugt eine neue Hof-Sitzung an Tag 1. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FarmLifeSimStarter.Session fromState(StateStore state)` | Stellt eine Sitzung aus dem `StateStore` wieder her oder beginnt eine leere Sitzung. | `state`: Spielzustand | wiederhergestellte oder neue Sitzung | – |
| `void plantStarterPlotLayout()` | Bepflanzt alle 24 Felder mit den drei Saatgutsorten (`turnip`, `potato`, `pumpkin`); die Felder 20 bis 23 dienen als ungegossene Kontrollgruppe. | – | – | – |
| `void waterManagedPlots()` | Gießt die 20 bewirtschafteten Felder mit der Gießkanne (verbraucht die Tagesausdauer). | – | – | – |
| `void advanceDayPart()` | Schaltet das Tageszeit-Segment eine Stufe weiter und aktualisiert damit die NPC-Tagespläne. | – | – | – |
| `void endDay()` | Beendet den Spieltag über `FarmLifeSimStarter#endDay()`. | – | – | – |
| `void harvestAndShip()` | Erntet alle reifen Felder in die Versandkiste und verkauft deren Inhalt für Gold. | – | – | – |
| `int ripeWateredCount()` | Liefert die Anzahl der reifen Felder innerhalb der gegossenen Felder `0..19`. | – | reife gegossene Felder | – |
| `int ripeUnwateredCount()` | Liefert die Anzahl der reifen Felder innerhalb der ungegossenen Kontrollfelder `20..23`. | – | reife ungegossene Felder | – |
| `void syncToStage(StateStore state, SceneController scene)` | Überträgt den gesamten Hofzustand samt NPC-Standorten in den `StateStore` und positioniert Sprites. | `state`: Spielzustand<br>`scene`: Bühnencontroller (optional `null`) | – | – |
| `FarmLifeSimStarter farm()` | Liefert den zugrunde liegenden Hof-Spielkern. | – | Hof-Spielkern | – |
| `int lastHarvested()` | Liefert die zuletzt geerntete Feldzahl. | – | geerntete Felder | – |
| `long lastShippedRevenue()` | Liefert den zuletzt erzielten Versandkisten-Erlös. | – | Erlös in Gold | – |

## `FastCdcChunker`

```text
final class FastCdcChunker
```

Content-Defined-Chunking nach FastCDC (Xia et al., USENIX ATC 2016) mit rollendem Gear-Hash (`#2827`). Je Byte gilt `fp = (fp << 1) + GEAR[b]`; ein Schnitt erfolgt, wenn die oberen Bits von `fp` unter der aktuellen Maske null sind. „Normalized Chunking“ (Stufe 2) nutzt bis zur Durchschnittsgröße eine strengere Maske (`log2(avg) + 2` Bits) und danach eine lockerere (`log2(avg) - 2` Bits); die ersten `min` Bytes eines Chunks werden übersprungen (Cut-Point-Skipping), bei `max` wird hart geschnitten. Weil die Grenzen nur vom Inhalt der letzten 64 Bytes abhängen, verschieben Einfügungen/Löschungen nur die Chunks in ihrer Nähe. Die Gear-Tabelle wird deterministisch aus SplitMix64 erzeugt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FastCdcChunker(int minSize, int avgSize, int maxSize)` | Erzeugt einen Chunker. | `minSize`: Mindestgröße (≥ 64)<br>`avgSize`: Zielgröße, Zweierpotenz zwischen `minSize` und `maxSize`<br>`maxSize`: Höchstgröße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FastCdcChunker forArchives()` | Standardparameter für `.vpak`-Deltas: 16 KiB / 64 KiB / 256 KiB. | – | Chunker | – |
| `int maxSize()` | Liefert die maximale Chunk-Größe. | – | Höchstgröße in Bytes | – |
| `int cut(byte[] data, int off, int len)` | Bestimmt die Länge des nächsten Chunks ab `off`. | `data`: Puffer<br>`off`: Startindex<br>`len`: verfügbare Bytes (am Stromende ggf. weniger als `maxSize`) | Chunk-Länge (`1 .. min(len, maxSize)`) | – |
| `long chunk(ReadableByteChannel source, FastCdcChunker.ChunkSink sink)` | Zerlegt einen Strom vollständig in Chunks. | `source`: Quelle (wird bis zum Ende gelesen, nicht geschlossen)<br>`sink`: Empfänger | Anzahl Bytes | `IOException`: bei Lesefehlern oder Fehlern des Empfängers |

## `FastCdcChunker.ChunkSink`

```text
static interface FastCdcChunker.ChunkSink
```

Empfänger für gefundene Chunks.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void accept(long streamOffset, byte[] data, int off, int len)` | Meldet einen Chunk. | `streamOffset`: Position des Chunks im Strom<br>`data`: Puffer mit dem Chunk<br>`off`: Startindex im Puffer<br>`len`: Chunk-Länge | – | `IOException`: wenn der Empfänger scheitert |

## `FileIconTheme`

```text
final class FileIconTheme
```

Datei-Icon-Theme für die Engine-Formate (`#5380`): `.vjava`, `.kagshader`, `.kagvfx`, `.kagrec`, `.vpak` und `.ksav`. Jede Endung erhält ein eigenes SVG-Icon mit eindeutiger ID. Erzeugt wird ein VSCode-Icon-Theme (JSON plus SVG-Dateien). Die Registrierung im IntelliJ-Plugin fehlt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENGINE_ICONS` | `List<FileIconTheme.Icon>` | – | Alle Engine-Dateiendungen mit Icon. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String svg(FileIconTheme.Icon icon)` | Erzeugt das SVG eines Icons: farbiges Rechteck mit weißer Beschriftung. | `icon`: Icon | SVG-Text | – |
| `static String toVsCodeIconTheme()` | Erzeugt das VSCode-Icon-Theme (`iconDefinitions` und `fileExtensions`). | – | JSON-Text; die Icon-Pfade zeigen auf `icons/<id>.svg` | – |
| `static Map<String, Path> write(Path dir)` | Schreibt das Icon-Theme: `icon-theme.json` und je Icon eine SVG-Datei unter `icons/`. | `dir`: Zielverzeichnis | Pfade je relativem Namen | `IOException`: wenn Dateien nicht geschrieben werden können |

## `FileIconTheme.Icon`

```text
static final record FileIconTheme.Icon
```

Icon einer Dateiendung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `extension` | `String` | Endung ohne Punkt |
| `label` | `String` | Zwei Buchstaben im Icon |
| `color` | `String` | Hintergrundfarbe als `#rrggbb`, mit weißer Schrift AA-lesbar |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Icon(String extension, String label, String color)` | Prüft, dass alle Felder gesetzt sind. | `extension`: Endung<br>`label`: Beschriftung<br>`color`: Farbe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Eindeutige Icon-ID, abgeleitet von der Endung. | – | ID der Form `kag-<endung>` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String extension()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String color()` | – | – | – | – |

## `FlowCoverageGraph`

```text
final class FlowCoverageGraph
```

Färbt den Story-Flow-Graphen nach Besuchsabdeckung aggregierter Playtests (`#1331`). Ein Playtest-Log ist die Folge der betretenen Labels. Eine Kante gilt nur dann als besucht, wenn beide Labels in einem Log unmittelbar aufeinander folgen; die Prozentzahl ist der Anteil der Logs. Grün = alle Logs, Bernstein = ein Teil, Rot = keiner (0 %). Mehrere Kanten zwischen denselben Labels teilen die Zahl.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void record(ScriptRuntime runtime, List<String> log)` | Schreibt jedes betretene Label der Laufzeit in `log`. Vor `ScriptRuntime#start()` aufrufen. | `runtime`: Laufzeit<br>`log`: Ziel | – | – |
| `static FlowCoverageGraph.Result analyze(ScriptFlowGraphExporter.FlowGraph graph, List<List<String>> logs)` | Berechnet die Abdeckung. | `graph`: Flow-Graph<br>`logs`: Playtest-Logs | gefärbter Graph | – |

## `FlowCoverageGraph.Coverage`

```text
static final record FlowCoverageGraph.Coverage
```

Abdeckung eines Elements.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `percent` | `double` | Anteil der Logs in Prozent |
| `shade` | `FlowCoverageGraph.Shade` | Farbstufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Coverage(double percent, FlowCoverageGraph.Shade shade)` | – | `percent`<br>`shade` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double percent()` | – | – | – | – |
| `FlowCoverageGraph.Shade shade()` | – | – | – | – |

## `FlowCoverageGraph.Result`

```text
static final record FlowCoverageGraph.Result
```

Gefärbter Graph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labels` | `Map<String, FlowCoverageGraph.Coverage>` | Abdeckung je Label |
| `edges` | `Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage>` | Abdeckung je Kante (ohne die synthetische Einstiegskante und Screen-Kanten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, FlowCoverageGraph.Coverage> labels, Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage> edges)` | – | `labels`<br>`edges` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toMermaid()` | Rendert den Graphen als Mermaid-Flowchart mit Farben. | – | Mermaid-Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, FlowCoverageGraph.Coverage> labels()` | – | – | – | – |
| `Map<ScriptFlowGraphExporter.FlowEdge, FlowCoverageGraph.Coverage> edges()` | – | – | – | – |

## `FlowCoverageGraph.Shade`

```text
static final enum FlowCoverageGraph.Shade
```

Farbstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GREEN` | In allen Logs. |
| `AMBER` | In einem Teil der Logs. |
| `RED` | Nie besucht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FlowCoverageGraph.Shade[] values()` | – | – | – | – |
| `static FlowCoverageGraph.Shade valueOf(String name)` | – | `name` | – | – |
| `String hex()` | Liefert die Farbe. | – | Hex-Farbe | – |

## `FontAtlasBenchmark`

```text
final class FontAtlasBenchmark
```

Font-Atlas-Glyph-Cache-Benchmark unter Multi-Script-Last (`#3255`). Misst Initial-Packzeit, Cache-Trefferrate und Atlas-Wachstum von `FontAtlas` mit gemischten lateinischen, deutschen, japanischen, kyrillischen und Emoji-Dialogtexten und prüft, dass die Trefferrate nach dem Warmup über `{@value #DEFAULT_MIN_HIT_RATE_PERCENT}` % ohne Atlas-Thrashing liegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MIN_HIT_RATE_PERCENT` | `double` | `98.0` | Geforderte Mindest-Cache-Trefferrate nach Warmup in Prozent. |
| `DEFAULT_STEADY_ITERATIONS` | `int` | `200` | Standard-Durchläufe nach dem Warmup. |
| `DEFAULT_FONT_SIZE` | `float` | `24.0` | Standard-Schriftgröße in Pixeln. |
| `DEFAULT_CORPUS` | `List<String>` | – | Repräsentativer Multi-Script-Dialogkorpus (Latein, Japanisch, Kyrillisch, Emoji). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FontAtlasBenchmark.Report runDefault()` | Führt den Multi-Script-Benchmark mit dem Standardkorpus aus. | – | `Report` | – |
| `static FontAtlasBenchmark.Report run(List<String> corpus, float fontSizePx, int steadyIterations, double minHitRatePercent)` | Führt den Multi-Script-Benchmark auf einem `FontAtlas` aus. | `corpus`: Dialogzeilen (nicht leer)<br>`fontSizePx`: Schriftgröße (`> 0`)<br>`steadyIterations`: Anzahl Steady-State-Durchläufe (`> 0`)<br>`minHitRatePercent`: geforderte Mindest-Trefferrate in Prozent (`[0, 100]`) | `Report` | – |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `[--min-hit-rate P] [--iterations N]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | `0` bestanden, `1` unter Schwelle oder Atlas-Thrashing, `2` falscher Aufruf | – |
| `static void main(String[] args)` | Startpunkt für den Gradle-Task `fontAtlasBenchmark`. | `args`: CLI-Argumente | – | – |

## `FontAtlasBenchmark.Report`

```text
static final record FontAtlasBenchmark.Report
```

Ergebnisbericht des Font-Atlas-Benchmarks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseSizePx` | `float` | Schriftgröße des Atlas in px |
| `warmupPackMs` | `double` | Initial-Packzeit im Warmup in ms |
| `warmupMisses` | `long` | neu gebackene Glyphen im Warmup |
| `warmupGrows` | `int` | Atlas-Vergrößerungen während des Warmups |
| `steadyIterations` | `int` | Anzahl Wiederholungen über den Korpus nach Warmup |
| `steadyHits` | `long` | Cache-Treffer nach Warmup |
| `steadyMisses` | `long` | Cache-Fehltreffer nach Warmup |
| `steadyGrows` | `int` | Atlas-Vergrößerungen nach Warmup (`0` = kein Thrashing) |
| `hitRatePercent` | `double` | Trefferrate nach Warmup in Prozent |
| `minHitRatePercent` | `double` | geforderte Mindest-Trefferrate in Prozent |
| `steadyElapsedMs` | `double` | Laufzeit der Steady-State-Phase in ms |
| `finalAtlasWidth` | `int` | endgültige Atlasbreite in px |
| `finalAtlasHeight` | `int` | endgültige Atlashöhe in px |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(float baseSizePx, double warmupPackMs, long warmupMisses, int warmupGrows, int steadyIterations, long steadyHits, long steadyMisses, int steadyGrows, double hitRatePercent, double minHitRatePercent, double steadyElapsedMs, int finalAtlasWidth, int finalAtlasHeight)` | – | `baseSizePx`<br>`warmupPackMs`<br>`warmupMisses`<br>`warmupGrows`<br>`steadyIterations`<br>`steadyHits`<br>`steadyMisses`<br>`steadyGrows`<br>`hitRatePercent`<br>`minHitRatePercent`<br>`steadyElapsedMs`<br>`finalAtlasWidth`<br>`finalAtlasHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Prüft, ob die Trefferrate über der Schwelle liegt und kein Atlas-Thrashing auftrat. | – | `true` bei bestandenem Benchmark | – |
| `String formatSummary()` | Formatiert eine kompakte Ergebniszeile. | – | lesbare Kennzahlenzeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float baseSizePx()` | – | – | – | – |
| `double warmupPackMs()` | – | – | – | – |
| `long warmupMisses()` | – | – | – | – |
| `int warmupGrows()` | – | – | – | – |
| `int steadyIterations()` | – | – | – | – |
| `long steadyHits()` | – | – | – | – |
| `long steadyMisses()` | – | – | – | – |
| `int steadyGrows()` | – | – | – | – |
| `double hitRatePercent()` | – | – | – | – |
| `double minHitRatePercent()` | – | – | – | – |
| `double steadyElapsedMs()` | – | – | – | – |
| `int finalAtlasWidth()` | – | – | – | – |
| `int finalAtlasHeight()` | – | – | – | – |

## `FontCoverage`

```text
final class FontCoverage
```

Glyphen-Abdeckung einer TTF/OTF-Schrift gegen die aktiven `tl/`-Sprachen (`#1281`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, SortedSet<Integer>> requiredByLanguage(Path projectRoot)` | Sammelt je Sprache alle in `tl/<sprache>/` verwendeten Zeichen; Deutsch verlangt zusätzlich die Umlaute. | `projectRoot`: Projekt | Sprache zu Codepoints | – |
| `static List<Integer> missing(OpenTypeFontFile font, SortedSet<Integer> required)` | Fehlende Glyphen. | `font`: Schrift<br>`required`: benötigte Codepoints | Codepoints ohne Glyphe | – |

## `FontLicenseAuditor`

```text
final class FontLicenseAuditor
```

Liest die Einbettungsrechte (`OS/2.fsType`) der Projektschriften (`#2742`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isRestricted(byte[] font)` | Prüft die Einbettungsrechte einer Schrift. | `font`: Inhalt einer `.ttf`/`.otf`/`.ttc` | `true`, wenn die (erste) Schrift „Restricted License Embedding“ setzt | – |
| `static List<String> restrictedFonts(Path project)` | Sucht Schriften mit gesperrter Einbettung. | `project`: Projektordner | Schriften unter `assets/`, die nicht eingebettet werden dürfen | `IOException`: bei Lesefehlern |

## `FontPackBaker`

```text
final class FontPackBaker
```

Build-Schritt für `assets/fonts/prebaked.msdfpack` (`#2721`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int bake(Path projectRoot)` | Backt alle Schriften eines Projekts. | `projectRoot`: Projektverzeichnis | Zahl der Atlanten, 0 ohne eigene Schriften | `IOException`: wenn Lesen oder Schreiben scheitert |
| `static void main(String[] args)` | Einstieg für `./gradlew bakeFontPack`. | `args`: Projektverzeichnis | – | `IOException`: wenn Lesen oder Schreiben scheitert |

## `FontPreviewView`

```text
final class FontPreviewView extends UiNode
```

Abdeckungstabelle je Sprache; fehlende Glyphen erscheinen als rote Lücken (`#1281`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CELL` | `float` | `24.0` | Zellgröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontPreviewView(OpenTypeFontFile font, Map<String, SortedSet<Integer>> required)` | Baut die Tabelle. | `font`: Schrift<br>`required`: Sprache zu Codepoints aus `FontCoverage#requiredByLanguage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `FontSubsetterService`

```text
final class FontSubsetterService
```

Deterministisches Font-Subsetting für `.vpak`-Release-Builds (`#2626`) in reinem Java (Ersatz für `hb_subset`). Ermittelt alle in `.vjava`-Skripten, `tl/`-Übersetzungen und Projekt-JSON verwendeten Codepoints zuzüglich eines dynamischen UI-Zeichensatzes (`DEFAULT_UI_CHARSET`) und entfernt alle übrigen Glyphen aus TrueType-Schriften (`glyf`-Umrisse): Glyph-IDs werden kompakt neu nummeriert (Komponenten zusammengesetzter Glyphen werden mitgenommen und umgeschrieben), `cmap`, `hmtx`, `loca`, `glyf`, `maxp`, `hhea`, `head` und `post` (Version 3) werden neu geschrieben, `OS/2`, `name` und Hinting-Tabellen bleiben erhalten. Bei TrueType glyph-ID-abhängige Layout- und Zusatztabellen (`GSUB`, `GPOS`, `GDEF`, `kern`, `vmtx` …) werden verworfen — das Subsetting ist daher für Dialog-/UI-Schriften (z. B. CJK) gedacht, nicht für Schriften, die komplexes Shaping benötigen. Bei CFF-basierten `.otf`-Dateien (auch CID-keyed) bleiben die Glyph-IDs und damit Metriken und Kerning erhalten; nur unbenutzte Umrisse und Unterprogramme werden geleert (`#1997`). Aus `.ttc`-Sammlungen wird die erste Schrift übernommen, denn nur diese lädt die Engine. CFF2 bleibt unverändert. Gleiche Eingaben ergeben bitidentische Ausgaben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_UI_CHARSET` | `String` | – | Dynamischer UI-Zeichensatz (druckbares ASCII, deutsche Sonderzeichen, typografische Zeichen). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FontSubsetterService()` | Erzeugt den Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SortedSet<Integer> collectProjectCodepoints(Path projectRoot)` | Sammelt alle Codepoints aus `.vjava`-, `.json`- und `.java`-Dateien eines Projekts (inklusive `tl/`), ohne `saves/`, `build/` und `dist/`. | `projectRoot`: Projektwurzel | sortierte Codepoints (ohne Steuerzeichen) | `IOException`: bei Lesefehlern |
| `List<FontSubsetterService.SubsetResult> subsetProjectFonts(Path projectRoot, Path outputRoot, String extraCharacters)` | Subsettet alle TrueType-Schriften (`.ttf`/`.otf`) unter `projectRoot/assets` auf die Projekt-Codepoints plus `DEFAULT_UI_CHARSET` und `extraCharacters`; die Ausgaben landen unter gleichem relativen Pfad in `outputRoot`. | `projectRoot`: Projektwurzel<br>`outputRoot`: Zielverzeichnis (z. B. Staging-Verzeichnis des `.vpak`-Builds)<br>`extraCharacters`: zusätzliche dynamische Zeichen (z. B. Namenseingabe), darf leer sein | Ergebnisse je Schrift in sortierter Pfadreihenfolge | `IOException`: bei Lese-/Schreibfehlern |
| `FontSubsetterService.SubsetFont subsetDelta(byte[] fontBytes, Set<Integer> base, Set<Integer> wanted)` | Ergänzungsschrift nur mit den Zeichen, die dem Basis-Subset fehlen (`#2743`). Im Spiel hängt man sie mit `FontManager.addFallbackFont` an. | `fontBytes`: volle Quellschrift<br>`base`: Codepoints, die das ausgelieferte Subset schon hat<br>`wanted`: Codepoints, die Patch oder Mod brauchen | Delta-Schrift und Kennzahlen | – |
| `FontSubsetterService.SubsetFont subset(byte[] fontBytes, Set<Integer> codepoints)` | Subsettet eine Schrift auf die angegebenen Codepoints. | `fontBytes`: Quellschrift<br>`codepoints`: benötigte Codepoints | Ausgabeschrift und Kennzahlen | `IllegalArgumentException`: bei ungültigen Schriftdaten |

## `FontSubsetterService.SubsetFont`

```text
static final record FontSubsetterService.SubsetFont
```

Subset-Ergebnis im Speicher.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fontBytes` | `byte[]` | Ausgabeschrift |
| `result` | `FontSubsetterService.SubsetResult` | Kennzahlen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsetFont(byte[] fontBytes, FontSubsetterService.SubsetResult result)` | Kopiert die Schriftbytes. | `fontBytes`: Ausgabeschrift<br>`result`: Kennzahlen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] fontBytes()` | Liefert eine Kopie der Schriftbytes. | – | Schriftbytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FontSubsetterService.SubsetResult result()` | – | – | – | – |

## `FontSubsetterService.SubsetResult`

```text
static final record FontSubsetterService.SubsetResult
```

Ergebnis des Subsettings einer Schrift.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `Path` | Quelldatei (oder `null` bei In-Memory-Subsetting) |
| `target` | `Path` | Zieldatei (oder `null`) |
| `originalBytes` | `long` | Größe der Quelldatei |
| `subsetBytes` | `long` | Größe der Ausgabe |
| `originalGlyphs` | `int` | Glyphen der Quelle |
| `subsetGlyphs` | `int` | Glyphen der Ausgabe |
| `covered` | `SortedSet<Integer>` | abgedeckte angeforderte Codepoints |
| `missing` | `SortedSet<Integer>` | angeforderte, in der Quelle nicht vorhandene Codepoints (ohne Steuerzeichen) |
| `subsetApplied` | `boolean` | `false`, wenn die Schrift unverändert übernommen wurde (z. B. CFF2) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsetResult(Path source, Path target, long originalBytes, long subsetBytes, int originalGlyphs, int subsetGlyphs, SortedSet<Integer> covered, SortedSet<Integer> missing, boolean subsetApplied)` | Kopiert die Mengen unveränderlich. | `source`: Quelle<br>`target`: Ziel<br>`originalBytes`: Quellgröße<br>`subsetBytes`: Zielgröße<br>`originalGlyphs`: Quellglyphen<br>`subsetGlyphs`: Zielglyphen<br>`covered`: abgedeckte Codepoints<br>`missing`: fehlende Codepoints<br>`subsetApplied`: Subsetting angewendet | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double reduction()` | Liefert die relative Größenreduktion. | – | `1 - subset/original` (0 bei leerer Quelle) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path source()` | – | – | – | – |
| `Path target()` | – | – | – | – |
| `long originalBytes()` | – | – | – | – |
| `long subsetBytes()` | – | – | – | – |
| `int originalGlyphs()` | – | – | – | – |
| `int subsetGlyphs()` | – | – | – | – |
| `SortedSet<Integer> covered()` | – | – | – | – |
| `SortedSet<Integer> missing()` | – | – | – | – |
| `boolean subsetApplied()` | – | – | – | – |

## `FormatterCli`

```text
final class FormatterCli
```

Kommandozeilen-Formatter `vjfmt` für `.vjava`-Dateien (`#5241`). Aufruf: `vjfmt [--check] [--diff] [--stdin] [--root <dir>] <pfad>...`. Verzeichnisse werden rekursiv nach `.vjava`-Dateien durchsucht. Dateien werden parallel auf einem begrenzten Pool formatiert; die Ausgabe erfolgt in sortierter Pfadreihenfolge. Exit-Codes: `0` ok, `1` unformatierte Dateien bei `--check`/`--diff`, `2` Nutzungs- oder Verarbeitungsfehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code: alles formatiert bzw. erfolgreich. |
| `EXIT_UNFORMATTED` | `int` | `1` | Exit-Code: unformatierte Dateien in `--check`- oder `--diff`-Modus. |
| `EXIT_ERROR` | `int` | `2` | Exit-Code: Nutzungs- oder Verarbeitungsfehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt der JVM; beendet den Prozess mit dem Exit-Code aus `run`. | `args`: Kommandozeilenargumente | – | – |
| `static int run(String[] args, InputStream in, PrintStream out, PrintStream err)` | Führt den Formatter mit den übergebenen Argumenten aus. | `args`: Argumente (Flags und Pfade)<br>`in`: Standardeingabe für `--stdin`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code (`EXIT_OK`, `EXIT_UNFORMATTED` oder `EXIT_ERROR`) | – |

## `FormatterConfig`

```text
final record FormatterConfig
```

Formatter-Einstellungen für `.vjava`-Dateien aus `.vjavafmt.toml` (`#5240`). Unterstützt wird eine kleine TOML-Teilmenge: Zeilen `schluessel = wert` mit ganzzahligen Werten, Booleans (`true`/`false`) und Zeichenketten in doppelten Anführungszeichen, dazu Kommentare ab `#` und Leerzeilen. Unbekannte Schlüssel, Tabellen und Syntaxfehler werden abgelehnt. Vererbung: `resolve(Path, Path)` liest alle `.vjavafmt.toml` vom Dateiverzeichnis bis zur Wurzel. Die nähere Datei gewinnt je Schlüssel; nicht gesetzte Schlüssel bleiben aus der übergeordneten Datei bzw. aus den Standardwerten erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | maximale Zeilenbreite in Zeichen (`40..240`) |
| `indent` | `int` | Leerzeichen je Einrückungsebene (`1..8`) |
| `braceStyle` | `String` | `same_line` oder `next_line` für die öffnende Klammer am Zeilenende |
| `dialogueWrap` | `boolean` | wenn `true`, werden Zeilen mit Dialogtext auch an Leerzeichen umgebrochen |
| `maxBlankLines` | `int` | maximale Anzahl aufeinanderfolgender Leerzeilen (`0..5`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `".vjavafmt.toml"` | Dateiname der Konfiguration. |
| `MAX_FILE_BYTES` | `int` | `16384` | Maximale Größe einer Konfigurationsdatei in Byte. |
| `BRACE_SAME_LINE` | `String` | `"same_line"` | Erlaubte Klammerstile. |
| `BRACE_NEXT_LINE` | `String` | `"next_line"` | Erlaubte Klammerstile. |
| `DEFAULTS` | `FormatterConfig` | – | Standardkonfiguration. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatterConfig(int width, int indent, String braceStyle, boolean dialogueWrap, int maxBlankLines)` | Validiert alle Werte. | `width`: Zeilenbreite<br>`indent`: Einrückung<br>`braceStyle`: Klammerstil<br>`dialogueWrap`: Dialogumbruch<br>`maxBlankLines`: Leerzeilen | `FormatterConfigException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FormatterConfig parse(String text, FormatterConfig base)` | Parst den Inhalt einer Konfigurationsdatei auf Basis der Standardwerte. | `text`: TOML-Teilmenge<br>`base`: Werte, die nicht gesetzt sind | neue Konfiguration | `FormatterConfigException`: bei Syntax- oder Wertefehlern |
| `static FormatterConfig resolve(Path file, Path root)` | Liefert die wirksame Konfiguration für eine Datei: alle `.vjavafmt.toml` vom Verzeichnis der Datei bis einschließlich `root` werden von der Wurzel zur Datei hin angewendet. | `file`: Quelldatei<br>`root`: Wurzelverzeichnis der Suche (Obergrenze) | wirksame Konfiguration | `IOException`: bei Lesefehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int indent()` | – | – | – | – |
| `String braceStyle()` | – | – | – | – |
| `boolean dialogueWrap()` | – | – | – | – |
| `int maxBlankLines()` | – | – | – | – |

## `FormatterConfig.FormatterConfigException`

```text
static final class FormatterConfig.FormatterConfigException extends RuntimeException
```

Fehler bei ungültiger Formatter-Konfiguration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatterConfigException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `FormatterPlayground`

```text
final class FormatterPlayground implements AutoCloseable
```

Lokale Webseite zum Ausprobieren der Formatter-Optionen mit Live-Ergebnis und Export als `{@value FormatterConfig#FILE_NAME}` (`#5389`); unter `/tour` läuft die Sprach-Tour `VJavaTour` (`#5393`). Die Seite formatiert nicht selbst, sondern ruft den Server, der denselben `VJavaFormatter` wie `FormatterCli` nutzt. Der Server lauscht nur auf `127.0.0.1` und lehnt fremde `Host`-Kopfzeilen ab; er schreibt keine Dateien.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FormatterPlayground start(int port)` | Startet den Server auf `127.0.0.1`. | `port`: Port; `0` wählt einen freien | laufender Playground | `IOException`: wenn der Port nicht geöffnet werden kann |
| `int port()` | Liefert den Port. | – | gebundener Port | – |
| `void close()` | – | – | – | – |
| `static String exportToml(FormatterConfig config)` | Schreibt die Optionen als Inhalt einer `{@value FormatterConfig#FILE_NAME}`; alle Schlüssel sind gesetzt, damit übergeordnete Dateien nichts überschreiben. | `config`: Optionen | Dateiinhalt | – |
| `static void main(String[] args)` | Startet den Playground und läuft bis zum Abbruch. | `args`: optional der Port (Standard 8765) | – | `IOException`: wenn der Port nicht geöffnet werden kann |

## `FountainExporter`

```text
final class FountainExporter
```

Fountain-Export des Drehbuchs (`#1364`): Szenen als Überschrift, Handlung als Aktionszeilen und Sprecher als Charakterzeile mit Dialog. Die Szenen werden in topologischer Reihenfolge der Sprungkanten geschrieben; Zyklen werden in Einfügereihenfolge angehängt. Die Ausgabe ist mit `FountainImporter` wieder einlesbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> topologicalOrder(List<FountainExporter.ScriptScene> scenes)` | Ordnet die Szenen topologisch nach ihren Sprungkanten. Kanten zu unbekannten Labels werden ignoriert; Szenen auf einem Zyklus behalten ihre Einfügereihenfolge am Ende. | `scenes`: Szenen in Einfügereihenfolge | Labels in topologischer Reihenfolge | – |
| `static String export(List<FountainExporter.ScriptScene> scenes)` | Schreibt das Drehbuch als Fountain-Text. | `scenes`: Szenen in Einfügereihenfolge | Fountain-Dokument mit Zeilenumbrüchen `\n` | – |

## `FountainExporter.Line`

```text
static final record FountainExporter.Line
```

Eine Zeile einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | Sprecher, `null` oder leer für Handlung |
| `text` | `String` | Text der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String speaker, String text)` | Prüft den Text. | `speaker`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `FountainExporter.ScriptScene`

```text
static final record FountainExporter.ScriptScene
```

Eine Szene des Drehbuchs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `heading` | `String` | Szenenüberschrift, z. B. `INT. KÜCHE - TAG` |
| `lines` | `List<FountainExporter.Line>` | Zeilen der Szene in Reihenfolge |
| `successors` | `List<String>` | Labels, zu denen die Szene springt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptScene(String label, String heading, List<FountainExporter.Line> lines, List<String> successors)` | Kopiert die Listen und prüft die Pflichtfelder. | `label`<br>`heading`<br>`lines`<br>`successors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String heading()` | – | – | – | – |
| `List<FountainExporter.Line> lines()` | – | – | – | – |
| `List<String> successors()` | – | – | – | – |

## `FountainImporter`

```text
final class FountainImporter
```

Fountain-Drehbuch-Import (`#5375`): Szenenüberschriften werden Labels, Dialoge Sprecherzeilen mit `define … = Character(…)`, Handlungstext wird Erzählzeile; die Szenen sind in Reihenfolge verkettet. Titelseite, Notizen, Kommentare, Abschnitte, Synopsen und Übergänge werden nicht gesprochen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FountainImporter.Result importScript(String source)` | Importiert ein Fountain-Drehbuch. | `source`: Dateiinhalt | Ergebnis | – |

## `FountainImporter.Result`

```text
static final record FountainImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vjava` | `String` | erzeugtes Skript |
| `scenes` | `Map<String, String>` | Szenenüberschrift (Original) je Labelname, in Reihenfolge |
| `characters` | `Map<String, String>` | Bezeichner auf Charaktername |
| `dialogues` | `int` | Zahl der Sprecherzeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String vjava, Map<String, String> scenes, Map<String, String> characters, int dialogues)` | Kopiert die Sammlungen. | `vjava`<br>`scenes`<br>`characters`<br>`dialogues` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void writeTo(Path target, String title)` | Schreibt ein lauffähiges Projekt. | `target`: Projektverzeichnis<br>`title`: Titel | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vjava()` | – | – | – | – |
| `Map<String, String> scenes()` | – | – | – | – |
| `Map<String, String> characters()` | – | – | – | – |
| `int dialogues()` | – | – | – | – |

## `FrameCapture`

```text
final class FrameCapture
```

Aufgezeichneter GPU-Frame (`#4645`): geordnete Liste aller Pässe mit ihren Draws und Dispatches sowie Ressourcen-Snapshots (Attachments am Pass-Ende, optional nach einzelnen Draws). Ein Capture ist unveränderlich und enthält die rohen Rücklesebytes der Attachments im jeweiligen `AttachmentFormat`; die Dekodierung zur Anzeige übernimmt `decode(Snapshot)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCapture(String label, List<FrameCapture.Pass> passes, long captureNanos)` | Erzeugt ein Capture. | `label`: Name des Frames<br>`passes`: Pässe in Reihenfolge<br>`captureNanos`: Dauer der Aufzeichnung inklusive Rücklesen in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String label()` | Liefert den Namen. | – | Name | – |
| `List<FrameCapture.Pass> passes()` | Liefert die Pässe. | – | Pässe | – |
| `long captureNanos()` | Liefert die Dauer der Aufzeichnung. | – | Nanosekunden | – |
| `int drawCount()` | Zählt alle Draws. | – | Draws | – |
| `int dispatchCount()` | Zählt alle Dispatches. | – | Dispatches | – |
| `List<FrameCapture.Command> commands()` | Liefert alle Befehle in Frame-Reihenfolge. | – | Befehle | – |
| `static FrameCapture.DecodedImage decode(FrameCapture.Snapshot snapshot)` | Dekodiert einen Snapshot für die Anzeige. | `snapshot`: Snapshot | dekodiertes Bild | – |

## `FrameCapture.AttachmentDesc`

```text
static final record FrameCapture.AttachmentDesc
```

Beschreibung eines Attachments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name im Pass (z. B. `albedo`) |
| `format` | `AttachmentFormat` | Pixelformat |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttachmentDesc(String name, AttachmentFormat format, int width, int height)` | Prüft die Angaben. | `name`<br>`format`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int byteSize()` | Liefert die erwartete Bytezahl eines Snapshots. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `AttachmentFormat format()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `FrameCapture.Command`

```text
static final record FrameCapture.Command
```

Ein Draw oder Dispatch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | laufende Nummer im Frame (über alle Pässe) |
| `kind` | `FrameCapture.CommandKind` | Art |
| `label` | `String` | Beschriftung |
| `count` | `long` | Vertexzahl (Draw) bzw. Gesamtzahl der Work-Groups (Dispatch) |
| `instances` | `int` | Instanzzahl (Draw) bzw. `1` |
| `boundResources` | `List<String>` | Namen der gebundenen Ressourcen |
| `snapshots` | `List<FrameCapture.Snapshot>` | Attachment-Snapshots direkt nach diesem Befehl (leer, wenn nicht aufgezeichnet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Command(int index, FrameCapture.CommandKind kind, String label, long count, int instances, List<String> boundResources, List<FrameCapture.Snapshot> snapshots)` | Kopiert die Listen. | `index`<br>`kind`<br>`label`<br>`count`<br>`instances`<br>`boundResources`<br>`snapshots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `FrameCapture.CommandKind kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `long count()` | – | – | – | – |
| `int instances()` | – | – | – | – |
| `List<String> boundResources()` | – | – | – | – |
| `List<FrameCapture.Snapshot> snapshots()` | – | – | – | – |

## `FrameCapture.CommandKind`

```text
static final enum FrameCapture.CommandKind
```

Art eines Befehls im Pass.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAW` | Zeichenaufruf. |
| `DISPATCH` | Compute-Dispatch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FrameCapture.CommandKind[] values()` | – | – | – | – |
| `static FrameCapture.CommandKind valueOf(String name)` | – | `name` | – | – |

## `FrameCapture.DecodedImage`

```text
static final record FrameCapture.DecodedImage
```

Dekodiertes Attachment für die Anzeige.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Attachmentname |
| `format` | `AttachmentFormat` | Quellformat |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `rgba8` | `byte[]` | Anzeigebild RGBA8 (Gamma-kodiert, Tiefe als Grauwert min..max) |
| `min` | `float[]` | kleinster dekodierter Wert je Kanal (R, G, B, A) |
| `max` | `float[]` | größter dekodierter Wert je Kanal |
| `values` | `float[]` | dekodierte lineare Werte `width·height·4` (R, G, B, A) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedImage(String name, AttachmentFormat format, int width, int height, byte[] rgba8, float[] min, float[] max, float[] values)` | – | `name`<br>`format`<br>`width`<br>`height`<br>`rgba8`<br>`min`<br>`max`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] pixel(int x, int y)` | Liest einen dekodierten Pixelwert. | `x`: Spalte<br>`y`: Zeile (0 = erste zurückgelesene Zeile) | vier Werte (R, G, B, A) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `AttachmentFormat format()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba8()` | – | – | – | – |
| `float[] min()` | – | – | – | – |
| `float[] max()` | – | – | – | – |
| `float[] values()` | – | – | – | – |

## `FrameCapture.Pass`

```text
static final record FrameCapture.Pass
```

Ein Render- oder Compute-Pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Nummer im Frame |
| `name` | `String` | Name |
| `attachments` | `List<FrameCapture.AttachmentDesc>` | Attachments (leer bei reinen Compute-Pässen) |
| `commands` | `List<FrameCapture.Command>` | Befehle in Aufzeichnungsreihenfolge |
| `endSnapshots` | `List<FrameCapture.Snapshot>` | Snapshots aller Attachments am Pass-Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(int index, String name, List<FrameCapture.AttachmentDesc> attachments, List<FrameCapture.Command> commands, List<FrameCapture.Snapshot> endSnapshots)` | Kopiert die Listen. | `index`<br>`name`<br>`attachments`<br>`commands`<br>`endSnapshots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `List<FrameCapture.AttachmentDesc> attachments()` | – | – | – | – |
| `List<FrameCapture.Command> commands()` | – | – | – | – |
| `List<FrameCapture.Snapshot> endSnapshots()` | – | – | – | – |

## `FrameCapture.Snapshot`

```text
static final record FrameCapture.Snapshot
```

Rohdaten eines Attachments zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `desc` | `FrameCapture.AttachmentDesc` | Beschreibung |
| `data` | `byte[]` | rohe Pixelbytes (Zeile 0 zuerst, wie zurückgelesen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(FrameCapture.AttachmentDesc desc, byte[] data)` | Prüft die Datenlänge und kopiert die Bytes. | `desc`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] data()` | Liefert eine Kopie der Pixelbytes. | – | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FrameCapture.AttachmentDesc desc()` | – | – | – | – |

## `FrameCaptureInspector`

```text
final class FrameCaptureInspector extends UiNode
```

Viewer für einen `FrameCapture` (`#4645`): links die Liste aller Pässe, Draws und Dispatches (virtualisiert, das Mausrad scrollt), rechts die Attachments des gewählten Eintrags. Ein Klick auf einen Eintrag wählt ihn, ein Klick auf ein Attachment dekodiert dessen Snapshot (`FrameCapture#decode`) und zeigt Format, Größe sowie Wertebereich; `probe(int, int)` liest einzelne Pixel. Bei einem Befehl mit eigenem Snapshot (Aufzeichnung mit `drawSnapshotInterval`) zeigt der Viewer dessen Zustand, sonst den Zustand am Pass-Ende. Das dekodierte Bild liegt als `selectedImage()` vor; eine Texturdarstellung im Studio-Fenster ist noch nicht verdrahtet, ebenso fehlt die Einbindung in das `StudioWindowController`-Layout.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROW_HEIGHT` | `float` | `26.0` | Höhe einer Listenzeile. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCaptureInspector(FrameCapture capture)` | Erzeugt den Viewer. | `capture`: aufgezeichneter Frame | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FrameCapture capture()` | Liefert den Frame. | – | Capture | – |
| `int entryCount()` | Liefert die Zahl der Listeneinträge (Pässe plus Befehle). | – | Einträge | – |
| `List<String> visibleRows()` | Liefert die Texte der aktuell sichtbaren Zeilen. | – | Texte | – |
| `int firstVisibleEntry()` | Liefert den ersten sichtbaren Eintrag. | – | Index | – |
| `List<TextButton> attachmentButtons()` | Liefert die Knöpfe der Attachments des gewählten Eintrags. | – | Knöpfe | – |
| `String infoText()` | Liefert den Text der Infozeile. | – | Text | – |
| `FrameCapture.DecodedImage selectedImage()` | Liefert das zuletzt per Klick dekodierte Attachment. | – | Bild oder `null` | – |
| `float[] probe(int x, int y)` | Liest einen Pixel des gewählten Attachments. | `x`: Spalte<br>`y`: Zeile | RGBA linear | `IllegalStateException`: wenn kein Attachment gewählt ist |
| `void selectEntry(int entryIndex)` | Wählt einen Eintrag (wie ein Klick auf die Zeile). | `entryIndex`: Index der Zeile in der Gesamtliste | – | – |
| `FrameCapture.DecodedImage selectAttachment(int attachmentIndex)` | Wählt ein Attachment des gewählten Eintrags (wie ein Klick auf den Knopf) und dekodiert es. | `attachmentIndex`: Index | dekodiertes Bild | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `FrameCaptureRecorder`

```text
final class FrameCaptureRecorder
```

Zeichnet einen Frame als `FrameCapture` auf (`#4645`): Pässe, Draws, Dispatches und Attachment-Snapshots über einen `AttachmentReader`. Aufrufreihenfolge: `beginFrame(String)`, je Pass `beginPass`, dazwischen `recordDraw`/`recordDispatch`, `endPass()`, am Ende `endFrame()`. Am Pass-Ende wird jedes Attachment zurückgelesen; mit `drawSnapshotInterval > 0` zusätzlich nach jedem n-ten Befehl. Der Recorder ist nicht thread-sicher und gehört zum Render-Thread (Rücklesen braucht dort den GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameCaptureRecorder(int drawSnapshotInterval)` | Erzeugt einen Recorder. | `drawSnapshotInterval`: `0`: Snapshots nur am Pass-Ende; `n > 0`: zusätzlich nach jedem n-ten Befehl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame(String label)` | Beginnt einen Frame. | `label`: Name | – | – |
| `void beginPass(String name, List<FrameCapture.AttachmentDesc> passAttachments, FrameCaptureRecorder.AttachmentReader attachmentReader)` | Beginnt einen Pass. | `name`: Name<br>`passAttachments`: Attachments (leer bei Compute-Pässen)<br>`attachmentReader`: Leser für die Attachments | – | – |
| `void recordDraw(String label, long vertexCount, int instanceCount, List<String> boundResources)` | Zeichnet einen Draw auf. | `label`: Beschriftung<br>`vertexCount`: Vertexzahl<br>`instanceCount`: Instanzzahl<br>`boundResources`: Namen der gebundenen Ressourcen | – | – |
| `void recordDispatch(String label, int groupsX, int groupsY, int groupsZ, List<String> boundResources)` | Zeichnet einen Dispatch auf. | `label`: Beschriftung<br>`groupsX`: Work-Groups in X<br>`groupsY`: Work-Groups in Y<br>`groupsZ`: Work-Groups in Z<br>`boundResources`: Namen der gebundenen Ressourcen | – | – |
| `void endPass()` | Beendet den Pass und liest alle Attachments zurück. | – | – | – |
| `FrameCapture endFrame()` | Beendet den Frame. | – | das fertige Capture | – |

## `FrameCaptureRecorder.AttachmentReader`

```text
static interface FrameCaptureRecorder.AttachmentReader
```

Liest den aktuellen Inhalt eines Attachments zurück.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(FrameCapture.AttachmentDesc desc)` | Liest ein Attachment. | `desc`: Beschreibung (Name, Format, Größe) | rohe Pixelbytes in `desc.format()`, Länge `desc.byteSize()` | – |

## `GameVfsAndModServices`

```text
final class GameVfsAndModServices
```

Chapter 10 unified Virtual File System (`GameVfs`), prioritized Mod/DLC layering with conflict &amp; cycle detection, bad-mod crash quarantine, starter mod generation, isolated plugin hot-reload classloading, path-traversal guards, and multi-module \`.vjava\` resolution (`#0771`–`#0773`, `#0781`, `#0798`, `#0817`, `#0823`, `#0827`, `#0838`, `#0847`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalizeSafeRelativePath(String relativePath)` | Normalized path sanitization guard shared by `GameVfs` (`#0798`, `#0817`). | `relativePath`: candidate virtual path | clean forward-slash relative path | `SecurityException`: if path escapes root or contains illegal segments |

## `GameVfsAndModServices.GameVfs`

```text
static final class GameVfsAndModServices.GameVfs
```

Unified read-only Virtual File System unifying prioritized Mods, mounted DLC `.vpak`s, base archive/directory, and classpath defaults (`#0771`, `#0773`, `#0781`, `#0798`, `#0817`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameVfs()` | Creates an empty `GameVfs`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void mountModDirectory(Path modDir)` | Registers an active mod directory at the end of the mod chain (later adds override earlier). | `modDir`: normalized root directory of mod | – | – |
| `void mountAdditionalVpak(VpakArchiver.VpakArchive archive)` | Mounts an additional DLC/episode `.vpak` archive transparently into the VFS tree (`#0773`). | `archive`: opened `VpakArchiver.VpakArchive` | – | – |
| `void mountBaseDirectory(Path baseDir)` | Registers a base project filesystem directory (normalized via `toAbsolutePath().normalize()`) (`#0817`). | `baseDir`: base project directory | – | – |
| `void registerClasspathDefault(String relativePath, byte[] bytes)` | Registers fallback classpath/in-memory bytes. | `relativePath`: virtual resource path<br>`bytes`: resource payload bytes | – | – |
| `Optional<byte[]> readBytes(String relativePath)` | Resolves and reads resource bytes respecting priority order: Mods (newest override) -&gt; DLC \`.vpak\`s -&gt; Base dirs -&gt; Classpath defaults (`#0781`). | `relativePath`: virtual asset path | resource bytes if found | `IOException`: if I/O read fails<br>`SecurityException`: if `relativePath` attempts traversal |

## `GameVfsAndModServices.ModManager`

```text
static final class GameVfsAndModServices.ModManager
```

Manages `mods.json` ordering, conflict reporting, dependency cycle rejection, crash quarantine disabling bad mods cleanly on next boot, and starter mod generation (`#0771`, `#0772`, `#0823`, `#0827`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModManager()` | Creates a `ModManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void markModCrashQuarantined(String modId)` | Marks a crashing mod as quarantined/disabled for the next boot (`#0827`). | `modId`: failing mod identifier | – | – |
| `boolean isQuarantined(String modId)` | Returns whether `modId` is currently quarantined due to a previous crash (`#0827`). | `modId`: mod identifier | `true` if quarantined | – |
| `List<GameVfsAndModServices.ModManager.ModDescriptor> resolveLoadOrder(List<GameVfsAndModServices.ModManager.ModDescriptor> mods)` | Validates dependencies and returns topological load order, rejecting cyclic dependencies with `IllegalStateException` (`#0772`). | `mods`: candidate mods | ordered list of enabled, non-quarantined mods ready to mount | – |
| `static List<GameVfsAndModServices.ModManager.ModConflictReport> detectFileConflicts(List<GameVfsAndModServices.ModManager.ModDescriptor> mods)` | Detects file-level override collisions across active mods (`#0772`). | `mods`: active ordered mods | list of `ModConflictReport` entries | – |
| `static Path createStarterModTemplate(Path projectRoot, String modId)` | Scaffolds a starter mod under `mods/<modId>/` with `plugin.json` and sample override script (`#0823`). | `projectRoot`: root project directory<br>`modId`: mod folder ID | created mod root directory | `IOException`: if writing scaffold files fails |

## `GameVfsAndModServices.ModManager.ModConflictReport`

```text
static final record GameVfsAndModServices.ModManager.ModConflictReport
```

Overlap conflict warning when two enabled mods modify the same file (`#0772`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filePath` | `String` | relative path modified by multiple mods |
| `modIds` | `List<String>` | conflicting mod IDs in load order (last wins) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModConflictReport(String filePath, List<String> modIds)` | – | `filePath`<br>`modIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String filePath()` | – | – | – | – |
| `List<String> modIds()` | – | – | – | – |

## `GameVfsAndModServices.ModManager.ModDescriptor`

```text
static final record GameVfsAndModServices.ModManager.ModDescriptor
```

Declared mod metadata entry in `mods.json`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | mod identifier |
| `enabled` | `boolean` | whether enabled by player |
| `dependencies` | `List<String>` | required mod IDs loaded beforehand |
| `touchedFiles` | `List<String>` | relative asset/script paths modified by this mod |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModDescriptor(String id, boolean enabled, List<String> dependencies, List<String> touchedFiles)` | Defensively copies lists. | `id`<br>`enabled`<br>`dependencies`<br>`touchedFiles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `List<String> dependencies()` | – | – | – | – |
| `List<String> touchedFiles()` | – | – | – | – |
