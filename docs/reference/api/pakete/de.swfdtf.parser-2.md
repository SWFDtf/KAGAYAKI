# `de.swfdtf.parser`: PrecompiledGame bis VJavaAst.HitboxStatement

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PrecompiledGame`

```text
final record PrecompiledGame
```

Die beim Export uebersetzten eigenen Klassen samt `@->{ ... }<<`-Bloecken eines Projekts, so wie sie in `game.vpak` und `game.jar` liegen. Damit laeuft ein exportiertes Spiel ohne JDK und ohne Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `GameBytecode` | eigene Klassen |
| `libraries` | `List<String>` | Dateinamen aus `lib/`, die neben dem Spiel liegen (nur mit `fullAccess`) |
| `blocks` | `JavaBlockCompiler.CompiledBytecodePackage` | Java-Bloecke oder `null`, wenn das Archiv sie selbst mitbringt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ENTRY` | `String` | `"bytecode/kagayaki-java.bin"` | Eintrag im Archiv. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrecompiledGame(GameBytecode code, List<String> libraries, JavaBlockCompiler.CompiledBytecodePackage blocks)` | Kopiert die Liste. | `code`<br>`libraries`<br>`blocks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<PrecompiledGame> compile(Path project)` | Uebersetzt ein Projekt fuer den Export. | `project`: Projektordner | leer, wenn kein Skript `@Java import` benutzt | `VJavaCompileException`: bei Fehlern in den Dateien oder verbotenen Aufrufen |
| `static boolean developmentOnly(String path)` | Ob eine Datei des Projektordners nur dem Entwickeln dient und in kein exportiertes Spiel gehoert: Quelltext (auch die Tests in `test/`) und die Gradle-Dateien, die `setupIde` im Projektordner anlegt. | `path`: Pfad relativ zum Projektordner, mit `/` | ob ausschliessen | – |
| `void copyLibraries(Path project, Path output)` | Legt die Bibliotheken neben das exportierte Spiel. | `project`: Projektordner<br>`output`: Exportordner | – | `IOException`: bei Kopierfehlern |
| `static void install(ScriptRuntime runtime, ResourceProvider archive)` | Setzt Klassen und Bloecke aus dem Archiv, falls es welche enthaelt. Ohne Archiv (vom Streaming-Installer ausgepackter Ordner) zaehlt die Datei `ENTRY` im Spielordner. | `runtime`: Laufzeit<br>`archive`: Archiv des exportierten Spiels oder `null` | – | `VJavaCompileException`: bei verbotenen oder unladbaren Klassen |
| `GameCode load(VJavaAst.ProjectAst project, Path root)` | Laedt die eigenen Klassen. | `project`: Projekt (`@Java import` und Freischaltung)<br>`root`: Ordner, unter dem `lib/` liegt | Klassen fuer `ScriptRuntime#setGameCode` | `VJavaCompileException`: bei verbotenen oder unladbaren Klassen |
| `byte[] write()` | Zum Speichern im Archiv. | – | Bytes | – |
| `static PrecompiledGame read(byte[] data)` | Gegenstueck zu `write`. | `data`: Bytes | gelesener Stand | `IOException`: bei beschaedigten Daten |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GameBytecode code()` | – | – | – | – |
| `List<String> libraries()` | – | – | – | – |
| `JavaBlockCompiler.CompiledBytecodePackage blocks()` | – | – | – | – |

## `ProjectionalEditorModel`

```text
final class ProjectionalEditorModel
```

Projektionale Ansicht eines `.vjava`-Skripts (`#5411`): Dialogzeilen als Formulare (`Dialogue`), Anweisungen mit eingerücktem Rumpf als Blöcke (`Logic`) und alles Übrige als unveränderter Text (`Text`). Jedes Zeichen der Quelle steckt in genau einem Block; ohne Bearbeitung liefert `toText()` die Quelle zeichengenau zurück. Dialoge werden am CST (`VJavaCstParser`) erkannt, gespeichert wird nur, wenn `VJavaParser` das Ergebnis annimmt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectionalEditorModel of(String source)` | Baut die projektionale Ansicht einer Quelle. | `source`: Skripttext, auch fehlerhaft | Ansicht | – |
| `List<ProjectionalEditorModel.Block> blocks()` | Liefert die obersten Blöcke. | – | veränderbare Liste | – |
| `List<ProjectionalEditorModel.Dialogue> dialogues()` | Liefert alle Dialogformulare in Dokumentreihenfolge. | – | Dialoge | – |
| `String toText()` | Schreibt die Ansicht als Text. | – | `.vjava`-Quelle | – |
| `void save(Path file)` | Speichert die Ansicht als UTF-8-Datei, sofern der Parser das Ergebnis annimmt. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern<br>`VJavaParseException`: wenn die Bearbeitung ungültigen Code erzeugt hat |

## `ProjectionalEditorModel.Block`

```text
abstract static sealed class ProjectionalEditorModel.Block
```

Ein Block der Ansicht.

## `ProjectionalEditorModel.Dialogue`

```text
static final class ProjectionalEditorModel.Dialogue extends ProjectionalEditorModel.Block
```

Dialogzeile als Formular mit den Feldern Sprecher und Text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String speaker()` | Liefert den Sprecher. | – | Sprecherkürzel, leer für Erzählzeilen | – |
| `String text()` | Liefert den Dialogtext ohne Anführungszeichen und Escapes. | – | Text | – |
| `void setSpeaker(String newSpeaker)` | Setzt den Sprecher. | `newSpeaker`: Kürzel oder leer | – | `IllegalArgumentException`: wenn das Kürzel kein Bezeichner ist |
| `void setText(String newText)` | Setzt den Dialogtext; Anführungszeichen und Backslashes werden maskiert. | `newText`: Text ohne Zeilenumbruch | – | `IllegalArgumentException`: bei Zeilenumbrüchen |

## `ProjectionalEditorModel.Logic`

```text
static final class ProjectionalEditorModel.Logic extends ProjectionalEditorModel.Block
```

Anweisung mit eingerücktem Rumpf (Label, Bedingung, Menü, Auswahl).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String header()` | Liefert die Kopfzeile ohne Einrückung und Zeilenende. | – | Kopfzeile | – |
| `void setHeader(String newHeader)` | Ersetzt die Kopfzeile; Einrückung und Zeilenende bleiben. | `newHeader`: neue Anweisung ohne Zeilenumbruch | – | `IllegalArgumentException`: bei Zeilenumbrüchen |
| `List<ProjectionalEditorModel.Block> children()` | Liefert die Unterblöcke; die Liste darf umgeordnet werden. | – | veränderbare Liste | – |
| `ProjectionalEditorModel.Dialogue insertDialogue(int index, String speaker, String text)` | Fügt eine Dialogzeile mit der Einrückung der vorhandenen Geschwister ein. | `index`: Position in `children()`<br>`speaker`: Sprecherkürzel oder leer<br>`text`: Dialogtext | neue Dialogzeile | – |

## `ProjectionalEditorModel.Text`

```text
static final class ProjectionalEditorModel.Text extends ProjectionalEditorModel.Block
```

Unveränderter Quelltext (Leerzeile, Kommentar, Befehl, Java-Block).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String raw()` | Liefert den Quelltext. | – | Text samt Zeilenende | – |

## `ProjectScanner`

```text
final class ProjectScanner
```

Recursively discovers and compiles all `.vjava` scripts, project metadata, and `assets/` resources under a KAGAYAKI project root into a unified `ProjectAst`. Script files may live at any nesting depth within the project directory (excluding build and runtime directories `.git`, `build`, `.gradle`, `saves`, `out`, and `dist`). Files are processed in deterministic lexicographical relative-path order. Duplicate definitions (labels, characters, screens, images, layered images, transforms) emit non-fatal warnings and apply deterministic last-wins override semantics.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIPPED_DIRECTORIES` | `Set<String>` | – | Directory names excluded during recursive `*.vjava` script discovery. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaAst.ProjectAst scan(Path projectRoot)` | Scans a KAGAYAKI project directory, loads `project.vjava.json` (or creates defaults), parses all discovered `*.vjava` files, indexes `assets/`, and merges everything into a unified `ProjectAst`. | `projectRoot`: root directory of the KAGAYAKI project | merged project AST | `IllegalArgumentException`: if `projectRoot` does not exist or is not a directory<br>`UncheckedIOException`: if filesystem traversal or reading fails<br>`VJavaParseException`: if any `.vjava` file contains lexical or syntax errors |
| `static VJavaAst.ProjectAst scan(Path virtualRoot, ResourceProvider provider)` | Scans a packed project backed by `ResourceProvider` (e.g., `game.vpak`) without requiring loose files on disk. | `virtualRoot`: virtual project root path associated with the AST<br>`provider`: resource provider serving `project.vjava.json`, scripts, and assets | merged project AST | – |
| `static List<VJavaAst.ScriptFileAst> parseScripts(Path projectRoot)` | Parses every `.vjava` file of a project without merging, in the order `scan(Path)` merges them. | `projectRoot`: root directory of the KAGAYAKI project | one AST per script file | – |
| `static VJavaAst.ProjectAst assemble(Path projectRoot, ProjectDescriptor descriptor, List<VJavaAst.ScriptFileAst> scripts, List<String> assets)` | Merges already parsed script files exactly like `scan(Path)` (used by compiled exports). | `projectRoot`: project root<br>`descriptor`: project descriptor<br>`scripts`: script ASTs in merge order<br>`assets`: sorted project-relative asset paths | merged project AST | – |

## `ReactiveSignals`

```text
final class ReactiveSignals
```

Abgeleitete Werte `signal $hpRatio = $hp / $maxHp` mit Abhängigkeits-DAG (`#1118`). Änderungen laufen über `set(String, Object)` und werden in einem Durchlauf topologisch weitergereicht; jedes betroffene Signal wird genau einmal berechnet. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReactiveSignals(List<String> declarations, StateStore state, PersistentAccess persistent)` | Liest die Deklarationen, prüft den Graphen und berechnet alle Signale einmal. | `declarations`: Zeilen `signal $name = ausdruck`<br>`state`: Zustand mit den Quellvariablen; Signalwerte werden dort abgelegt<br>`persistent`: persistenter Speicher für die Auswertung (darf `null` sein) | `SignalException`: bei Zyklen, Duplikaten oder Syntaxfehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String variable, Object value)` | Schreibt eine Quellvariable und aktualisiert alle davon abhängigen Signale. | `variable`: Name ohne `$`<br>`value`: neuer Wert | – | `SignalException`: wenn `variable` selbst ein Signal ist |
| `List<String> evaluations()` | Protokoll aller Neuberechnungen in Ausführungsreihenfolge (Diagnose). | – | unveränderliche Kopie | – |

## `ReactiveSignals.SignalException`

```text
static final class ReactiveSignals.SignalException extends IllegalArgumentException
```

Fehler im Signalgraphen mit stabilem Code.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String code()` | Liefert den Fehlercode (`CYCLIC_SIGNAL_GRAPH`, `DUPLICATE_SIGNAL`, `INVALID_SIGNAL`, `READONLY_SIGNAL`). | – | Code | – |

## `RecoveryStrategy`

```text
final class RecoveryStrategy
```

Fehlerwiederherstellung mit Synchronisationsmengen für `.vjava`-Quelltext (`#5247`). Die Strategie arbeitet auf dem verlustfreien Token-Strom von `VJavaCstParser#tokenize(String)` und liefert je Ursache genau eine `Diagnostic` sowie einen reparierten Quelltext, den der `VJavaCstParser` ohne Folgefehler parst: • Token-Einfügung: Eine fehlende schließende Klammer (`)`, `]`, `&#125;`) wird am Zeilenende eingefügt (vor einem abschließenden Blockdoppelpunkt); ein fehlender Doppelpunkt hinter `label`, `menu`, `if`, `elif`, `else` und `enum` wird ergänzt. Schließt eine Klammer eine tiefer liegende Öffnung, werden die dazwischen offenen Klammern zuerst geschlossen. • Panic-Mode: Eine überzählige schließende Klammer wird verworfen. Ein nicht geschlossener String oder Java-Block macht den Rest seiner Anweisung unzuverlässig; die Strategie überspringt ihn bis zur Synchronisationsmenge `SYNC_AT_STATEMENT_END` und meldet dafür nur die eine Ursache. • Grenzen: Anweisung = logische Zeile, Block = eingerückte Folgezeilen. Der Klammerzustand wird an jedem Zeilenende zurückgesetzt, ein Fehler kann daher nie in Folgeanweisungen oder in umgebende Blöcke „durchbluten“.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SYNC_AT_STATEMENT_END` | `Set<VJavaSyntaxKind>` | – | Synchronisationsmenge der Panic-Mode-Wiederherstellung: das Anweisungsende (Zeilenumbruch). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RecoveryStrategy.Result recover(String source)` | Analysiert und repariert einen Quelltext. | `source`: `.vjava`-Quelltext | reparierter Text samt Diagnosen | – |

## `RecoveryStrategy.Diagnostic`

```text
static final record RecoveryStrategy.Diagnostic
```

Diagnose mit Position im Originaltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `RecoveryStrategy.Kind` | Ursache |
| `offset` | `int` | UTF-16-Offset (Einfügestelle bzw. Beginn des betroffenen Tokens) |
| `length` | `int` | Länge des betroffenen Tokens (0 bei Einfügungen) |
| `line` | `int` | 0-basierte Zeile |
| `column` | `int` | 0-basierte UTF-16-Spalte |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(RecoveryStrategy.Kind kind, int offset, int length, int line, int column, String message)` | – | `kind`<br>`offset`<br>`length`<br>`line`<br>`column`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RecoveryStrategy.Kind kind()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `RecoveryStrategy.Edit`

```text
static final record RecoveryStrategy.Edit
```

Textänderung der Reparatur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `offset` | `int` | Beginn im Originaltext |
| `deleteLength` | `int` | Anzahl entfernter Zeichen |
| `insert` | `String` | eingefügter Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edit(int offset, int deleteLength, String insert)` | – | `offset`<br>`deleteLength`<br>`insert` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int offset()` | – | – | – | – |
| `int deleteLength()` | – | – | – | – |
| `String insert()` | – | – | – | – |

## `RecoveryStrategy.Kind`

```text
static final enum RecoveryStrategy.Kind
```

Ursache einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_CLOSING_DELIMITER` | Eine geöffnete Klammer wurde nicht geschlossen. |
| `UNEXPECTED_CLOSING_DELIMITER` | Eine schließende Klammer hat keine passende Öffnung. |
| `MISSING_COLON` | Hinter einem Blockkopf fehlt der Doppelpunkt. |
| `UNTERMINATED_STRING` | Ein String ist nicht geschlossen. |
| `UNTERMINATED_JAVA_BLOCK` | Ein Java-Block `@->{ … }<<` ist nicht geschlossen. |
| `INVALID_CHARACTER` | Ein Zeichen gehört nicht zur Sprache. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RecoveryStrategy.Kind[] values()` | – | – | – | – |
| `static RecoveryStrategy.Kind valueOf(String name)` | – | `name` | – | – |

## `RecoveryStrategy.Result`

```text
static final record RecoveryStrategy.Result
```

Ergebnis der Wiederherstellung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `repaired` | `String` | reparierter Quelltext |
| `diagnostics` | `List<RecoveryStrategy.Diagnostic>` | Diagnosen in Quellreihenfolge, eine je Ursache |
| `edits` | `List<RecoveryStrategy.Edit>` | angewendete Änderungen in Quellreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String repaired, List<RecoveryStrategy.Diagnostic> diagnostics, List<RecoveryStrategy.Edit> edits)` | Kopiert die Listen unveränderlich. | `repaired`<br>`diagnostics`<br>`edits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean clean()` | Prüft, ob nichts zu reparieren war. | – | `true` ohne Diagnosen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String repaired()` | – | – | – | – |
| `List<RecoveryStrategy.Diagnostic> diagnostics()` | – | – | – | – |
| `List<RecoveryStrategy.Edit> edits()` | – | – | – | – |

## `ScriptCoverageTracker`

```text
final class ScriptCoverageTracker
```

Tracks executed statements and branch arms across `ScriptRuntime` runs to produce per-file and project-wide statement and branch QA coverage reports.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptCoverageTracker()` | Creates an empty `ScriptCoverageTracker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordStatement(VJavaAst.Statement stmt)` | Records execution of `stmt`. | `stmt`: executed statement | – | – |
| `void recordBranch(String sourceFile, int lineNumber, int armIndex)` | Records execution of a conditional, match, or menu choice branch arm. | `sourceFile`: source file path<br>`lineNumber`: 1-based branch line number<br>`armIndex`: 0-based branch index within parent construct | – | – |
| `void reset()` | Clears all recorded statement and branch execution hits. | – | – | – |
| `ScriptCoverageTracker.CoverageReport buildReport(VJavaAst.ProjectAst project)` | Computes a `CoverageReport` comparing recorded hits against all statements and branches defined in `project`. | `project`: compiled project AST | immutable coverage report | – |

## `ScriptCoverageTracker.CoverageReport`

```text
static final record ScriptCoverageTracker.CoverageReport
```

Project-wide coverage summary across all scanned `.vjava` files.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalStatements` | `int` | total project statements |
| `coveredStatements` | `int` | executed project statements |
| `totalBranches` | `int` | total branch arms |
| `coveredBranches` | `int` | executed branch arms |
| `perFile` | `Map<String, ScriptCoverageTracker.FileCoverage>` | unmodifiable per-file breakdown keyed by relative path |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoverageReport(int totalStatements, int coveredStatements, int totalBranches, int coveredBranches, Map<String, ScriptCoverageTracker.FileCoverage> perFile)` | Defensively copies per-file breakdown. | `totalStatements`<br>`coveredStatements`<br>`totalBranches`<br>`coveredBranches`<br>`perFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double statementPercentage()` | Returns overall statement coverage percentage in `[0.0, 100.0]`. | – | statement coverage percentage | – |
| `double branchPercentage()` | Returns overall branch coverage percentage in `[0.0, 100.0]`. | – | branch coverage percentage | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalStatements()` | – | – | – | – |
| `int coveredStatements()` | – | – | – | – |
| `int totalBranches()` | – | – | – | – |
| `int coveredBranches()` | – | – | – | – |
| `Map<String, ScriptCoverageTracker.FileCoverage> perFile()` | – | – | – | – |

## `ScriptCoverageTracker.FileCoverage`

```text
static final record ScriptCoverageTracker.FileCoverage
```

Per-file statement and branch coverage metrics.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | relative script path |
| `totalStatements` | `int` | total parsed statements in file |
| `coveredStatements` | `int` | executed statements in file |
| `totalBranches` | `int` | total branch arms (`if`/`match`/`menu`) |
| `coveredBranches` | `int` | executed branch arms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileCoverage(String sourceFile, int totalStatements, int coveredStatements, int totalBranches, int coveredBranches)` | – | `sourceFile`<br>`totalStatements`<br>`coveredStatements`<br>`totalBranches`<br>`coveredBranches` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double statementPercentage()` | Returns statement coverage percentage in `[0.0, 100.0]`. | – | statement coverage percentage | – |
| `double branchPercentage()` | Returns branch coverage percentage in `[0.0, 100.0]`. | – | branch coverage percentage | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int totalStatements()` | – | – | – | – |
| `int coveredStatements()` | – | – | – | – |
| `int totalBranches()` | – | – | – | – |
| `int coveredBranches()` | – | – | – | – |

## `ScriptDebugger`

```text
final class ScriptDebugger
```

Interactive AST-statement script debugger supporting breakpoints, `Step Into`, `Step Over`, `Continue`, and call-stack inspection on `ScriptRuntime`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptDebugger()` | Creates a `ScriptDebugger` in `DebugMode#RUNNING`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptDebugger.Breakpoint addBreakpoint(String label, int statementIndex)` | Registers a breakpoint at `(label, statementIndex)`. | `label`: target script label<br>`statementIndex`: zero-based statement index (`>= 0`) | registered `Breakpoint` | – |
| `boolean removeBreakpoint(String label, int statementIndex)` | Removes a previously registered breakpoint if present. | `label`: target script label<br>`statementIndex`: statement index | `true` if removed | – |
| `void clearBreakpoints()` | Removes all registered breakpoints. | – | – | – |
| `ScriptDebugger.Breakpoint addBreakpoint(String label, int statementIndex, String predicate, ScriptDebugger.HitCondition hitCondition)` | Setzt einen bedingten Breakpoint (`#1240`). Nur Durchläufe mit zutreffendem Prädikat zählen als Treffer. Wirkt, sobald der Debugger mit `attach(ScriptRuntime)` verbunden ist. | `label`: Label<br>`statementIndex`: Anweisungsindex im Label<br>`predicate`: boolescher vJava-Ausdruck oder `null`<br>`hitCondition`: Trefferfilter oder `null` | Breakpoint | – |
| `Optional<String> getPredicate(ScriptDebugger.Breakpoint breakpoint)` | Liefert die Bedingung eines Breakpoints. | `breakpoint`: Breakpoint | vJava-Ausdruck oder leer | – |
| `Optional<ScriptDebugger.HitCondition> getHitCondition(ScriptDebugger.Breakpoint breakpoint)` | Liefert den Trefferfilter eines Breakpoints. | `breakpoint`: Breakpoint | Filter oder leer | – |
| `int getHitCount(ScriptDebugger.Breakpoint breakpoint)` | Liefert die gezählten Treffer eines Breakpoints. | `breakpoint`: Breakpoint | Anzahl zutreffender Durchläufe | – |
| `Optional<String> getLastDiagnostic()` | Liefert die letzte Fehlermeldung eines Breakpoint-Prädikats. | – | Diagnose, falls ein Prädikat nicht auswertbar war | – |
| `void addPauseListener(Consumer<ScriptRuntime> listener)` | Registriert einen Beobachter für jedes Pause- und Step-Ereignis (z. B. Watch-Auswertung, `#1241`). | `listener`: Beobachter | – | – |
| `void addStopListener(Runnable listener)` | Registriert einen Beobachter, der aufgerufen wird, sobald die Ausführung an einem Breakpoint oder nach einem Schritt anhält (`#5279`). Anders als `addPauseListener(Consumer)` feuert er auch dann, wenn die Laufzeit von der Engine selbst vorangetrieben wird (Aufruf auf dem Laufzeit-Thread, direkt beim Anhalten). | `listener`: Beobachter | – | – |
| `void attach(ScriptRuntime runtime)` | Verbindet den Debugger mit einem Laufzeitsystem: Breakpoints halten dann vor der Anweisung an (auch mitten in Schleifen) und jeder Anweisungsschritt wird für `stepBack()` aufgezeichnet. | `runtime`: Laufzeit | – | – |
| `boolean stepBack()` | Macht den letzten Anweisungsschritt rückgängig: Variablen, Position und Bühne (`#1242`). | – | `false`, wenn keine Historie vorhanden ist | – |
| `boolean reverseContinue()` | Läuft rückwärts bis zum vorherigen aktiven Breakpoint bzw. bis zum Anfang der Historie (`#1242`). | – | `true`, wenn an einem Breakpoint angehalten wurde | – |
| `boolean hasBreakpoint(String label, int statementIndex)` | Checks whether a breakpoint is set at `(label, statementIndex)`. | `label`: script label<br>`statementIndex`: statement index | `true` if active | – |
| `Set<ScriptDebugger.Breakpoint> getBreakpoints()` | Returns an unmodifiable snapshot of registered breakpoints. | – | set of active breakpoints | – |
| `boolean checkBreakpointHit(ScriptRuntime runtime)` | Checks whether `runtime` is currently positioned right on a registered breakpoint, pausing execution if matched. | `runtime`: active script runtime (must not be `null`) | `true` if paused at a breakpoint | – |
| `void stepInto(ScriptRuntime runtime)` | Performs a single `Step Into` advance step and pauses at the resulting state. | `runtime`: active script runtime | – | – |
| `void stepOver(ScriptRuntime runtime)` | Advances `runtime` across nested calls until execution returns to the same or shallower call stack depth or waits on user input/breakpoint. | `runtime`: active script runtime | – | – |
| `void continueExecution(ScriptRuntime runtime)` | Resumes execution from `DebugMode#PAUSED` until the next breakpoint or end of script. | `runtime`: active script runtime | – | – |
| `boolean isPaused()` | Returns whether execution is currently paused in the debugger. | – | `true` when `DebugMode#PAUSED` | – |
| `Optional<VJavaAst.Statement> getPausedStatement()` | Liefert die Anweisung, vor der die Ausführung gerade anhält (`#5279`). | – | Anweisung oder leer, solange nicht angehalten wurde | – |
| `ScriptDebugger.DebugMode getMode()` | Returns the current `DebugMode`. | – | active debug mode | – |
| `Optional<ScriptDebugger.Breakpoint> getLastHitBreakpoint()` | Returns the most recently triggered breakpoint, if any. | – | optional last hit breakpoint | – |
| `List<String> captureCallStackSummary(ScriptRuntime runtime)` | Captures a human-readable call stack summary for `runtime`. | `runtime`: active script runtime | immutable list of stack frame labels with active frame last | – |
| `void addLogpoint(String label, int statementIndex, String template)` | Setzt einen Logpoint (`#1262`): protokolliert beim Durchlauf, ohne anzuhalten. | `label`: Label<br>`statementIndex`: Anweisungsindex<br>`template`: Meldung mit `{$var}` oder `$var` | – | – |
| `void setLogSink(Consumer<String> sink)` | Ziel der Logpoint-Meldungen (Live-Konsole). | `sink`: Empfänger | – | – |
| `void watchData(String glob)` | Beobachtet alle State-Keys, die auf das Muster passen (`#1263`). | `glob`: Muster mit `*` und `?`, z. B. `quest_*` | – | – |
| `void watchData(Pattern regex)` | Beobachtet alle State-Keys, die vollständig auf den regulären Ausdruck passen. | `regex`: Ausdruck | – | – |
| `void setBreakOnScriptError(boolean enabled)` | Schaltet „Break on ScriptError“ (`#1264`). | `enabled`: `true` hält auf der fehlerhaften Anweisung an | – | – |
| `void setBreakOnMissingAsset(Predicate<String> exists)` | Schaltet „Break on MissingAsset“ (`#1264`). | `exists`: prüft, ob ein Asset-Pfad auflösbar ist; `null` schaltet ab | – | – |
| `Optional<ScriptDebugger.BreakInfo> getLastBreak()` | Letzter Sonderhalt. | – | Beschreibung, leer solange keiner auftrat oder nach dem Weiterlaufen | – |

## `ScriptDebugger.BreakInfo`

```text
static final record ScriptDebugger.BreakInfo
```

Beschreibung des letzten Sonderhalts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ScriptDebugger.BreakKind` | Grund |
| `detail` | `String` | State-Key, Fehlermeldung oder Asset-Pfad |
| `sourceFile` | `String` | Skriptdatei |
| `line` | `int` | Zeile (bei Java-Blöcken die Zeile der schreibenden Java-Anweisung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BreakInfo(ScriptDebugger.BreakKind kind, String detail, String sourceFile, int line)` | – | `kind`<br>`detail`<br>`sourceFile`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ScriptDebugger.BreakKind kind()` | – | – | – | – |
| `String detail()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `ScriptDebugger.BreakKind`

```text
static final enum ScriptDebugger.BreakKind
```

Grund eines Halts, der nicht von einem normalen Breakpoint stammt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DATA_WATCH` | Schreibzugriff oder Löschung eines beobachteten State-Keys. |
| `SCRIPT_ERROR` | Die Anweisung würde eine Skriptausnahme auslösen. |
| `MISSING_ASSET` | Die Anweisung würde auf ein fehlendes Asset zurückfallen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptDebugger.BreakKind[] values()` | – | – | – | – |
| `static ScriptDebugger.BreakKind valueOf(String name)` | – | `name` | – | – |

## `ScriptDebugger.Breakpoint`

```text
static final record ScriptDebugger.Breakpoint
```

Immutable AST breakpoint target.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | target script label name |
| `statementIndex` | `int` | zero-based statement index inside `label` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Breakpoint(String label, int statementIndex)` | Validates breakpoint label and non-negative statement index. | `label`<br>`statementIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |

## `ScriptDebugger.DebugMode`

```text
static final enum ScriptDebugger.DebugMode
```

Debugger execution state.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RUNNING` | Free execution until breakpoint hit or prompt pause. |
| `PAUSED` | Suspended at an instruction or breakpoint. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptDebugger.DebugMode[] values()` | – | – | – | – |
| `static ScriptDebugger.DebugMode valueOf(String name)` | – | `name` | – | – |

## `ScriptDebugger.HitCondition`

```text
static final record ScriptDebugger.HitCondition
```

Trefferzähler-Filter eines bedingten Breakpoints (`#1240`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `operator` | `String` | `==`, `>=` oder `%` |
| `operand` | `int` | Vergleichswert bzw. Modulus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HitCondition(String operator, int operand)` | Prüft Operator und Operand. | `operator`<br>`operand` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptDebugger.HitCondition parse(String text)` | Liest `"== 3"`, `">= 3"` oder `"% 3 == 0"`. | `text`: Filtertext | Filter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String operator()` | – | – | – | – |
| `int operand()` | – | – | – | – |

## `ScriptExecutionException`

```text
class ScriptExecutionException extends RuntimeException
```

Unchecked runtime exception thrown when a `.vjava` script violates an execution guard (such as `while` loop iteration limits or recursive call depth bounds).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptExecutionException(String message)` | Constructs a new `ScriptExecutionException` with the given message. | `message`: descriptive runtime error message | – |
| `ScriptExecutionException(String message, Throwable cause)` | Constructs a new `ScriptExecutionException` with message and cause. | `message`: descriptive runtime error message<br>`cause`: underlying exception cause | – |

## `ScriptProfiler`

```text
final class ScriptProfiler
```

Lightweight execution profiler for `.vjava` script labels and statements. Accumulates hit counts, total duration, average duration, and peak duration in nanoseconds per script label, supporting timed execution wrappers, hotspot queries, and formatted diagnostic reporting.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptProfiler()` | Creates an empty `ScriptProfiler`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordExecution(String label, int statementIndex, long durationNanos)` | Records a single measured statement execution under `label`. | `label`: script label name (must not be `null` or blank)<br>`statementIndex`: 0-based statement index within the label or block<br>`durationNanos`: measured execution duration in nanoseconds (must be `>= 0`) | – | – |
| `void recordTimed(String label, int statementIndex, Runnable task)` | Executes `task` and records its elapsed wall-clock nanoseconds under `label`. Timing is recorded in a `finally` block so exceptions thrown by `task` still contribute their elapsed duration. | `label`: script label name<br>`statementIndex`: 0-based statement index within the label or block<br>`task`: executable unit to measure | – | – |
| `Optional<ScriptProfiler.LabelProfile> findLabelProfile(String label)` | Looks up the aggregated profile for `label`, if any executions were recorded. | `label`: script label name | optional `LabelProfile` | – |
| `Optional<ScriptProfiler.LabelProfile> hottestLabel()` | Returns the label with the highest cumulative execution time. | – | optional hottest `LabelProfile`, or empty if no executions were recorded | – |
| `List<ScriptProfiler.LabelProfile> topLabels(int limit)` | Returns up to `limit` label profiles sorted descending by `totalNanos`. | `limit`: maximum number of entries to return (must be `>= 0`) | unmodifiable list of top `LabelProfile` records | – |
| `String formatReport()` | Formats a deterministic multi-line diagnostic report sorted by total time descending. | – | formatted profiler summary | – |
| `void reset()` | Clears all recorded label execution statistics. | – | – | – |

## `ScriptProfiler.LabelProfile`

```text
static final record ScriptProfiler.LabelProfile
```

Aggregated execution profile for a single script label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | script label name |
| `hitCount` | `long` | number of recorded executions |
| `totalNanos` | `long` | cumulative execution time in nanoseconds |
| `maxNanos` | `long` | maximum single execution time in nanoseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelProfile(String label, long hitCount, long totalNanos, long maxNanos)` | Validates profile metrics. | `label`<br>`hitCount`<br>`totalNanos`<br>`maxNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double averageNanos()` | Returns the mean execution duration per hit in nanoseconds. | – | average duration in nanoseconds, or `0.0` if `hitCount == 0` | – |
| `double averageMillis()` | Returns the mean execution duration per hit in milliseconds. | – | average duration in milliseconds, or `0.0` if `hitCount == 0` | – |
| `double totalMillis()` | Returns the cumulative execution duration in milliseconds. | – | total duration in milliseconds | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `long hitCount()` | – | – | – | – |
| `long totalNanos()` | – | – | – | – |
| `long maxNanos()` | – | – | – | – |

## `ScriptRuntime`

```text
final class ScriptRuntime
```

Non-blocking state-machine interpreter executing a compiled `VJavaAst.ProjectAst`. Drives visual novel progression frame-by-frame on the engine update loop without blocking the render thread. Coordinates `StateStore`, `PersistentAccess`, `EngineAPI`, `SceneController`, `JavaBlockCompiler`, `ConditionEvaluator`, and optional `AudioBridge` and checkpoint hooks for deterministic rollback (M4).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CALL_STACK_DEPTH` | `int` | `128` | Maximum supported nested `call` stack depth before aborting infinite recursion (`#0960`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptRuntime(VJavaAst.ProjectAst project)` | Creates a headless-capable `ScriptRuntime` with default in-memory subsystems. | `project`: parsed project AST | – |
| `ScriptRuntime(VJavaAst.ProjectAst project, EngineAPI engineApi)` | Creates a `ScriptRuntime` wired to an existing `EngineAPI` with default state/scene subsystems. | `project`: parsed project AST<br>`engineApi`: active engine API | – |
| `ScriptRuntime(VJavaAst.ProjectAst project, EngineAPI engineApi, StateStore stateStore, PersistentAccess persistentAccess, SceneController sceneController)` | Creates a fully configured `ScriptRuntime`. | `project`: unified project AST<br>`engineApi`: public engine facade<br>`stateStore`: mutable state store<br>`persistentAccess`: persistent storage<br>`sceneController`: stage/sprite controller | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPrecompiledBlocks(JavaBlockCompiler.CompiledProjectBlocks precompiled)` | Supplies precompiled JVM bytecode blocks (e.g. loaded from a `.vpak` release bundle) so `start()` boots immediately without runtime `javac` (`#0080`). | `precompiled`: precompiled block registry (must not be `null`) | – | – |
| `void setGameCode(GameCode code)` | Setzt vorkompilierte Projektklassen; dann wird kein `javac` gebraucht (Export, Android, Web). | `code`: Projektklassen | – | – |
| `void ensureGameCode()` | Uebersetzt die `.java`-Dateien, falls ein Skript welche importiert und noch keine gesetzt sind. | – | – | `VJavaCompileException`: bei Fehlern in den Dateien |
| `GameCode compileGameCodeFor(VJavaAst.ProjectAst project)` | Uebersetzt die Klassen eines neuen Projektstands, ohne etwas zu aendern; fuer das Neuladen, damit ein Fehler die laufende Sitzung nicht beruehrt. | `project`: neuer Stand | Klassen fuer `setGameCode` oder `null` ohne `@Java import` | `VJavaCompileException`: bei Fehlern in den Dateien |
| `ClassLoader saveClassLoader(ClassLoader parent)` | Klassenlader zum Laden von Spielstaenden, der auch Objekte der Projektklassen wiederherstellt. | `parent`: Klassenlader fuer alles andere | Klassenlader | – |
| `void prepareSave()` | Vor dem Speichern: `@OnSave` ausfuehren und die `@Save`-Werte in die Variablen schreiben. | – | – | – |
| `void setGameErrorListener(Consumer<String> listener)` | Meldet Fehler aus Java-Klassen zusaetzlich an die Oberflaeche. | `listener`: Empfaenger der Meldung mit Datei:Zeile | – | – |
| `boolean hasGameCode()` | Ob Projektklassen geladen sind. | – | ob eigene Java-Klassen aktiv sind | – |
| `List<ScriptRuntime.Drawer> gameDrawers()` | Zeichner aller `@Draw`-Methoden. | – | Zeichner | – |
| `void drawGame(String name, GameCanvas canvas)` | Laesst alle Zeichner dieses Namens auf eine Flaeche zeichnen. | `name`: Name aus `@Draw`; leer = ueber dem Spiel<br>`canvas`: Flaeche | – | – |
| `boolean clickSprite(float x, float y, float width, float height)` | Klick auf die 2D-Buehne: das oberste sichtbare Sprite an der Stelle, dessen Tag ein `@OnClick` hat. | `x`: logische Koordinate<br>`y`: logische Koordinate<br>`width`: logische Breite der Buehne<br>`height`: logische Hoehe der Buehne | ob ein Objekt getroffen wurde | – |
| `void clickObject(String id)` | Ein Objekt wurde angeklickt oder benutzt (`@OnClick`). | `id`: Objekt-Id | – | – |
| `Object textValue(String key)` | Wert eines `[schluessel]` im Text, auch `[Klasse.methode()]`. | `key`: Schluessel | Wert oder `null` | – |
| `void runExpression(String expression)` | Fuehrt einen Ausdruck als Anweisung aus, etwa eine Screen-Aktion `Kampf.angriff(1)`. | `expression`: Ausdruck | – | – |
| `ScriptRuntime.HotSwapResult hotSwapProject(VJavaAst.ProjectAst updatedProject)` | Hot-swaps changed/added labels from `updatedProject` into this running interpreter without clearing untouched variables in `StateStore` (`#0079`). If execution is currently paused on `Status#WAITING_DIALOGUE` inside an updated label, the displayed `DialoguePrompt` text and speaker metadata are re-evaluated live against the preserved `StateStore`. | `updatedProject`: updated project AST (must not be `null`) | summary of label changes and live dialogue refresh | – |
| `JavaBlockCompiler.CompiledProjectBlocks compile()` | Compiles all embedded `@->{ ... }<<` Java blocks across the project in memory. | – | compiled project block registry | `VJavaCompileException`: if compilation fails |
| `void start()` | Starts script execution at the project's configured entry label (default `"start"`). Compiles Java blocks if needed, registers images and transforms, initializes `default` variables, executes top-level Java blocks, and advances to the first interaction point. | – | – | – |
| `void start(String entryLabel)` | Starts script execution at `entryLabel` and advances to the first interaction point. | `entryLabel`: target starting label name | – | – |
| `void advance()` | Advances execution past the current dialogue line or pause until the next interaction point or script termination. | – | – | – |
| `void choose(int optionIndex)` | Selects a choice option while in `Status#WAITING_MENU` and advances to the next interaction point. | `optionIndex`: 0-based index into `MenuPrompt#options()` | – | – |
| `void submitInput(String text)` | Submits player text while in `Status#WAITING_INPUT`, validates against character whitelist and maximum length, stores it in `StateStore`, and advances execution. | `text`: submitted player input (falls back to prompt default if `null`) | – | – |
| `ScriptRuntime setCoverageTracker(ScriptCoverageTracker tracker)` | Binds an optional `ScriptCoverageTracker` to record executed statements and branch arms. | `tracker`: coverage tracker (nullable to disable) | `this` for fluent chaining | – |
| `ScriptRuntime setMaxLoopIterations(int maxLoopIterations)` | Sets the maximum iterations allowed per `repeat`/`while` loop before raising `ScriptExecutionException`. | `maxLoopIterations`: positive iteration cap | `this` for fluent chaining | – |
| `ScriptRuntime setRandomSeed(long seed)` | Seeds the internal PRNG used by `random:` DSL blocks for deterministic replay/testing. | `seed`: PRNG seed | `this` for fluent chaining | – |
| `ScriptRuntime bindEventBus(EngineEventBus eventBus)` | Subscribes this runtime to an `EngineEventBus` so `on_event` hooks dispatch deterministically when matching events are published. | `eventBus`: event bus to listen on (nullable unbinds) | `this` for fluent chaining | – |
| `void executeReplStatements(List<VJavaAst.Statement> statements)` | Evaluates standalone `.vjava` statements (e.g. from `VJavaReplEvaluator`) immediately without disrupting the current script label or call stack. | `statements`: parsed single-line or block statements to run | – | – |
| `void update(double dt)` | Advances timed `Status#PAUSING` countdowns, `Status#WAITING_MENU` timeouts, scheduled `after` timers, and background `spawn_cutscene` coroutines without blocking the render thread. | `dt`: frame delta time in seconds | – | – |
| `void jumpToLabel(String label)` | Immediately warps execution to `label`, clearing active prompts and call stack, and advances to the first interaction point in `label`. | `label`: target label name | – | – |
| `ScriptRuntime.ExecutionSnapshot snapshotExecution()` | Captures a deterministic `ExecutionSnapshot` of the current script position, call stack, active prompt, NVL buffer, and `SceneController` stage state. | – | immutable execution snapshot | – |
| `void restoreExecution(ScriptRuntime.ExecutionSnapshot snapshot)` | Restores the interpreter and stage state cleanly from a previously captured `ExecutionSnapshot`. | `snapshot`: snapshot to restore | – | – |
| `boolean relocateExecution(String label, int index, List<ScriptRuntime.StackFrame> frames, ScriptRuntime.MenuPrompt menu)` | Setzt die Ausführungsposition nach einem Hot-Reload auf umgeschriebene Blöcke (`#4246`). Bühne, Audio, Status und Variablen bleiben unverändert; eine sichtbare Dialogzeile wird neu ausgewertet. | `label`: aktuelles Label<br>`index`: Anweisungsindex im innersten Block<br>`frames`: Aufrufstapel passend zum neuen Projektstand<br>`menu`: offenes Menü zum neuen Stand oder `null` | `true`, wenn die Dialogzeile neu ausgewertet wurde | – |
| `SaveSlotData.SavedScriptPosition toSavedPosition()` | Converts the current execution state into a disk-serializable `SaveSlotData.SavedScriptPosition`. | – | serializable script position snapshot | – |
| `void restoreSavedPosition(SaveSlotData.SavedScriptPosition pos)` | Restores the interpreter and stage from a disk-loaded `SaveSlotData.SavedScriptPosition`. | `pos`: deserialized saved script position | – | – |
| `void setExecutionObserver(Consumer<VJavaAst.Statement> observer)` | Setzt einen Beobachter, der nach jeder ausgeführten Anweisung aufgerufen wird (`#5418`). | `observer`: Beobachter oder `null` | – | – |
| `void setStage3dInput(Stage3DInput input, boolean menuOpen)` | Eingaben fuer das Begehen der 3D-Welt, gueltig fuer das naechste `update`. | `input`: Eingaben<br>`menuOpen`: ein Menue liegt darueber: Figur und Physik stehen | – | – |
| `Stage3DSimulation getStage3dSimulation()` | Begeh-Simulation (Debug-Ansicht, Stick, Modus). | – | Simulation | – |
| `Stage3D getStage3d()` | 3D-Buehne dieses Laufs; Skript, Steuerung und Physik schreiben sie, der Renderer liest sie. | – | Buehne | – |
| `void reapplyRooms3d(ScriptRuntime previous)` | Nach dem Neuladen: baut gezeigte `room3d`-Raeume, deren Definition sich geaendert hat, neu auf. Kamera und Objekte ausserhalb des Raums bleiben. | `previous`: Laufzeit vor dem Neuladen | – | – |
| `ScriptRuntime.Status getStatus()` | Returns the current interpreter status. | – | current interpreter status | – |
| `ScriptRuntime.DialoguePrompt getActiveDialogue()` | Returns the active dialogue prompt. | – | active dialogue prompt during `Status#WAITING_DIALOGUE`, or `null` | – |
| `ScriptRuntime.MenuPrompt getActiveMenu()` | Returns the active menu prompt. | – | active menu prompt during `Status#WAITING_MENU`, or `null` | – |
| `ScriptRuntime.InputPrompt getActiveInput()` | Returns the active input prompt. | – | active input prompt during `Status#WAITING_INPUT`, or `null` | – |
| `StateStore getStateStore()` | Returns the bound mutable state store. | – | bound mutable state store | – |
| `PersistentAccess getPersistentAccess()` | Returns the bound cross-save persistent access. | – | bound cross-save persistent access | – |
| `SceneController getSceneController()` | Returns the bound visual stage controller. | – | bound visual stage controller | – |
| `EngineAPI getEngineApi()` | Returns the bound engine API facade. | – | bound engine API facade | – |
| `VJavaAst.ProjectAst getProjectAst()` | Returns the project AST executed by this runtime. | – | project AST executed by this runtime | – |
| `List<ScriptRuntime.AudioEvent> getAudioEvents()` | Returns an immutable view of recorded audio events. | – | immutable view of recorded audio events emitted during execution | – |
| `void setPreloadHandler(ScriptRuntime.PreloadHandler preloadHandler)` | Attaches the `PreloadHandler` that serves `preload` statements; without one they are no-ops. | `preloadHandler`: preload handler (nullable) | – | – |
| `void setHostCommandHandler(String namespace, ScriptRuntime.HostCommandHandler handler)` | Registriert den Empfänger für `<namespace>.<command>(...)`-Anweisungen (`#4848`). | `namespace`: Namensraum, z. B. `vfx`<br>`handler`: Empfänger | – | – |
| `void setAudioBridge(ScriptRuntime.AudioBridge audioBridge)` | Attaches an `AudioBridge` callback for live audio playback integration. | `audioBridge`: audio bridge implementation (nullable) | – | – |
| `ScriptRuntime.AudioBridge getAudioBridge()` | Returns the currently attached `AudioBridge`, or `null`. | – | attached `AudioBridge`, or `null` | – |
| `void setLocalizationManager(LocalizationManager localizationManager)` | Attaches a `LocalizationManager` for live dialogue and choice text translation. | `localizationManager`: localization manager (nullable) | – | – |
| `LocalizationManager getLocalizationManager()` | Returns the attached or service-registered `LocalizationManager`. | – | attached `LocalizationManager` or service-registered fallback, if any | – |
| `String dialogueTextIn(String language, ScriptRuntime.DialoguePrompt prompt)` | The line of a dialogue prompt in another language, for dual subtitles (`#2080`). | `language`: language name, or `original` for the script text<br>`prompt`: active prompt | interpolated text; the script text if no translation exists | – |
| `void setLabelListener(Consumer<String> labelListener)` | Setzt einen Beobachter, der jedes betretene Label meldet, auch solche ohne Interaktionspunkt. | `labelListener`: Beobachter oder `null` | – | – |
| `void addLabelListener(Consumer<String> listener)` | Registriert einen zusätzlichen Beobachter für betretene Labels (`#5836`). | `listener`: Beobachter (nicht `null`) | – | – |
| `void addEndListener(Runnable listener)` | Registriert einen Beobachter, der beim regulären Skriptende (`Status#ENDED`) ausgelöst wird (`#5836`). | `listener`: Beobachter (nicht `null`) | – | – |
| `void setCheckpointListener(Runnable checkpointListener)` | Sets a listener invoked immediately upon entering each interaction point (`WAITING_DIALOGUE`, `WAITING_MENU`, `WAITING_INPUT`) so M4 `RevertableStateStore` can record deterministic rollback checkpoints. | `checkpointListener`: checkpoint callback (nullable) | – | – |
| `JavaBlockCompiler.CompiledProjectBlocks getCompiledBlocks()` | Returns the compiled block registry. | – | compiled block registry, or `null` if `compile()` has not run yet | – |
| `String getCurrentLabel()` | Returns the current active label name. | – | current active label name, or `null` prior to `start()` | – |
| `int getStatementIndex()` | Returns the current statement index within the active block. | – | current statement index within active block | – |
| `int getCallStackDepth()` | Returns the current call/block stack depth. | – | call stack frame count | – |
| `List<String> getCallStackLabels()` | Returns an ordered snapshot of active call-stack labels (bottom to top). | – | immutable list of label names on the call stack | – |
| `List<String> getScriptCallStack()` | Liefert den aktuellen vJava-Aufrufstapel von oben nach unten mit Dateiname, Zeilennummer und Label (z. B. `ch02.vjava:118 chapter2_intro`, `#5830`). | – | unveränderliche Liste der aktiven Skript-Frames (oberster Frame zuerst) | – |
| `boolean isNvlMode()` | Returns whether NVL cumulative mode is active. | – | `true` if NVL cumulative mode is active | – |
| `List<String> getNvlLines()` | Returns an immutable list of accumulated NVL lines. | – | immutable list of accumulated NVL lines | – |
| `String getActiveVoicePath()` | Returns the currently queued or active voice path. | – | currently queued/active voice path, or `null` | – |
| `double getPauseRemainingSeconds()` | Returns the remaining timed pause duration in seconds. | – | remaining timed pause duration in seconds (`-1.0` if click-waiting) | – |
| `String getWindowAction()` | Returns the current dialogue window action. | – | current dialogue window action (`"auto"`, `"show"`, `"hide"`) | – |

## `ScriptRuntime.AudioBridge`

```text
static interface ScriptRuntime.AudioBridge
```

Decoupled audio hook invoked when `play`, `queue`, `stop`, or `voice` statements execute.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(String ch, String path, boolean loop, double fadeIn, double vol)` | Starts playback on an audio channel. | `ch`: channel name<br>`path`: audio asset path<br>`loop`: whether playback loops<br>`fadeIn`: fade-in duration in seconds<br>`vol`: target volume multiplier | – | – |
| `void queue(String ch, List<String> paths)` | Appends audio asset paths to a channel queue. | `ch`: channel name<br>`paths`: ordered asset paths | – | – |
| `void stop(String ch, double fadeOut)` | Stops playback on an audio channel. | `ch`: channel name<br>`fadeOut`: fade-out duration in seconds | – | – |
| `void voice(String path)` | Triggers voice playback for the next dialogue line. | `path`: voice audio asset path | – | – |
| `void play(String ch, String path, boolean loop, double fadeIn, double vol, double loopStartSeconds)` | Starts playback on an audio channel with a seamless `loop_start_sec` offset. | `ch`: channel name<br>`path`: audio asset path<br>`loop`: whether playback loops<br>`fadeIn`: fade-in duration in seconds<br>`vol`: target volume multiplier<br>`loopStartSeconds`: loop restart offset in seconds | – | – |
| `void playShaped(String ch, String path, boolean loop, double fadeIn, double vol, double loopStartSeconds, double pitch, double lowPassHz)` | Starts playback with a pitch factor and a low-pass filter (`#2197`). | `ch`: channel name<br>`path`: audio asset path<br>`loop`: whether playback loops<br>`fadeIn`: fade-in duration in seconds<br>`vol`: target volume multiplier<br>`loopStartSeconds`: loop restart offset in seconds<br>`pitch`: pitch factor<br>`lowPassHz`: cutoff in Hz, `0` for none | – | – |
| `String getActiveVoiceAssetPath()` | Returns the active voice track asset path if voice playback is currently active. | – | active voice asset path, or `null` | – |
| `double getActiveVoicePlaybackSeconds()` | Returns the active voice track playback position in seconds. | – | active voice playback offset in seconds | – |
| `void resumeVoiceAt(String assetPath, double offsetSeconds)` | Resumes voice playback at `offsetSeconds` after loading a saved bookmark. | `assetPath`: voice asset path<br>`offsetSeconds`: target playback position in seconds | – | – |
| `Object captureAudioSnapshot()` | Captures an opaque snapshot of active audio channels for deterministic rollback. | – | opaque channel snapshot object, or `null` | – |
| `void restoreAudioSnapshot(Object snapshot)` | Restores previously captured audio channel state after a rollback or snapshot restore. | `snapshot`: opaque channel snapshot produced by `captureAudioSnapshot()` | – | – |
| `void applySnapshot(Map<String, Double> gainsDb, double seconds)` | Blendet die Bus-Lautstärken eines `audio_snapshot` ein (`#2105`). Busse, die nicht genannt sind, kehren auf 0 dB zurück. | `gainsDb`: Bus (Kanalname oder `master`) → Pegel in dB<br>`seconds`: Überblendzeit | – | – |

## `ScriptRuntime.AudioEvent`

```text
static final record ScriptRuntime.AudioEvent
```

Recorded audio command emitted during script execution (useful for diagnostics and testing).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | command name (`"play"`, `"queue"`, `"stop"`, `"voice"`) |
| `channel` | `String` | audio channel (e.g., `"music"`, `"sound"`, `"voice"`) |
| `assetPath` | `String` | primary asset path (nullable for `stop`/`queue`) |
| `queuedPaths` | `List<String>` | queued asset paths (for `queue`) |
| `loop` | `boolean` | loop flag (for `play`) |
| `fadeSeconds` | `double` | fade-in or fade-out duration in seconds |
| `volume` | `double` | playback volume multiplier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioEvent(String action, String channel, String assetPath, List<String> queuedPaths, boolean loop, double fadeSeconds, double volume)` | Normalizes null queued path lists to an empty immutable list. | `action`<br>`channel`<br>`assetPath`<br>`queuedPaths`<br>`loop`<br>`fadeSeconds`<br>`volume` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String channel()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `List<String> queuedPaths()` | – | – | – | – |
| `boolean loop()` | – | – | – | – |
| `double fadeSeconds()` | – | – | – | – |
| `double volume()` | – | – | – | – |

## `ScriptRuntime.ChoiceOption`

```text
static final record ScriptRuntime.ChoiceOption
```

Evaluated menu choice option presented during `Status#WAITING_MENU`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | 0-based option index passed to `choose(int)` |
| `text` | `String` | interpolated choice label |
| `enabled` | `boolean` | whether the option can be selected |
| `visible` | `boolean` | whether the option should be rendered in the choice list |
| `astChoice` | `VJavaAst.MenuChoice` | underlying AST choice node |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceOption(int index, String text, boolean enabled, boolean visible, VJavaAst.MenuChoice astChoice)` | – | `index`<br>`text`<br>`enabled`<br>`visible`<br>`astChoice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `VJavaAst.MenuChoice astChoice()` | – | – | – | – |

## `ScriptRuntime.DialoguePrompt`

```text
static final record ScriptRuntime.DialoguePrompt
```

Active dialogue line presented by the runtime during `Status#WAITING_DIALOGUE`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineId` | `String` | canonical deterministic line identifier for read-tracking |
| `speakerId` | `String` | character ID (nullable for narrator lines) |
| `speakerName` | `String` | resolved speaker display name (nullable for narrator lines) |
| `speakerColorHex` | `String` | optional speaker hex color (nullable) |
| `rawText` | `String` | uninterpolated raw VN text |
| `interpolatedText` | `String` | text after `[variable]` interpolation |
| `voicePath` | `String` | optional voice file path queued right before this line |
| `transitionExpr` | `String` | optional inline `with <transition>` expression |
| `alreadyRead` | `boolean` | whether `persistent.isLineRead(lineId)` was already `true` prior to display |
| `nvlMode` | `boolean` | whether NVL cumulative mode is active |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialoguePrompt(String lineId, String speakerId, String speakerName, String speakerColorHex, String rawText, String interpolatedText, String voicePath, String transitionExpr, boolean alreadyRead, boolean nvlMode)` | – | `lineId`<br>`speakerId`<br>`speakerName`<br>`speakerColorHex`<br>`rawText`<br>`interpolatedText`<br>`voicePath`<br>`transitionExpr`<br>`alreadyRead`<br>`nvlMode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String lineId()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String speakerName()` | – | – | – | – |
| `String speakerColorHex()` | – | – | – | – |
| `String rawText()` | – | – | – | – |
| `String interpolatedText()` | – | – | – | – |
| `String voicePath()` | – | – | – | – |
| `String transitionExpr()` | – | – | – | – |
| `boolean alreadyRead()` | – | – | – | – |
| `boolean nvlMode()` | – | – | – | – |

## `ScriptRuntime.Drawer`

```text
static final record ScriptRuntime.Drawer
```

Zeichner aus `@Draw`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name fuer das Einbetten in Screens; leer = ueber dem Spiel |
| `draw` | `Consumer<GameCanvas>` | zeichnet ein Bild; Fehler werden gemeldet, nicht geworfen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Drawer(String name, Consumer<GameCanvas> draw)` | – | `name`<br>`draw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Consumer<GameCanvas> draw()` | – | – | – | – |

## `ScriptRuntime.ExecutionSnapshot`

```text
static final record ScriptRuntime.ExecutionSnapshot
```

Immutable execution state snapshot used for deterministic M4 rollback and save/load restoration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `currentLabel` | `String` | currently active label name |
| `statementIndex` | `int` | current statement index within active block |
| `callStack` | `List<ScriptRuntime.StackFrame>` | immutable copy of active stack frames |
| `status` | `ScriptRuntime.Status` | runtime status at snapshot time |
| `activeDialogue` | `ScriptRuntime.DialoguePrompt` | active dialogue prompt (nullable) |
| `activeMenu` | `ScriptRuntime.MenuPrompt` | active menu prompt (nullable) |
| `activeInput` | `ScriptRuntime.InputPrompt` | active input prompt (nullable) |
| `nvlMode` | `boolean` | whether NVL mode is enabled |
| `nvlLines` | `List<String>` | immutable list of accumulated NVL lines |
| `activeVoicePath` | `String` | pending or active voice path (nullable) |
| `stageSnapshot` | `SceneController.StageSnapshot` | captured `SceneController` stage snapshot |
| `audioSnapshot` | `Object` | optional captured audio channels snapshot (nullable) |
| `loops` | `Map<Integer, ScriptRuntime.LoopState>` | laufende Schleifen je Stapeltiefe |
| `stage3d` | `Stage3DSnapshot` | 3D stage state (nullable) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExecutionSnapshot(String currentLabel, int statementIndex, List<ScriptRuntime.StackFrame> callStack, ScriptRuntime.Status status, ScriptRuntime.DialoguePrompt activeDialogue, ScriptRuntime.MenuPrompt activeMenu, ScriptRuntime.InputPrompt activeInput, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot, Object audioSnapshot, Map<Integer, ScriptRuntime.LoopState> loops)` | Backwards-compatible constructor without 3D stage state (restoring leaves the stage as it is). | `currentLabel`: see record component<br>`statementIndex`: see record component<br>`callStack`: see record component<br>`status`: see record component<br>`activeDialogue`: see record component<br>`activeMenu`: see record component<br>`activeInput`: see record component<br>`nvlMode`: see record component<br>`nvlLines`: see record component<br>`activeVoicePath`: see record component<br>`stageSnapshot`: see record component<br>`audioSnapshot`: see record component<br>`loops`: see record component | – |
| `ExecutionSnapshot(String currentLabel, int statementIndex, List<ScriptRuntime.StackFrame> callStack, ScriptRuntime.Status status, ScriptRuntime.DialoguePrompt activeDialogue, ScriptRuntime.MenuPrompt activeMenu, ScriptRuntime.InputPrompt activeInput, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot, Object audioSnapshot, Map<Integer, ScriptRuntime.LoopState> loops, Stage3DSnapshot stage3d)` | Normalizes null call stack and NVL line lists to empty immutable lists. | `currentLabel`<br>`statementIndex`<br>`callStack`<br>`status`<br>`activeDialogue`<br>`activeMenu`<br>`activeInput`<br>`nvlMode`<br>`nvlLines`<br>`activeVoicePath`<br>`stageSnapshot`<br>`audioSnapshot`<br>`loops`<br>`stage3d` | – |
| `ExecutionSnapshot(String currentLabel, int statementIndex, List<ScriptRuntime.StackFrame> callStack, ScriptRuntime.Status status, ScriptRuntime.DialoguePrompt activeDialogue, ScriptRuntime.MenuPrompt activeMenu, ScriptRuntime.InputPrompt activeInput, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot, Object audioSnapshot)` | Konstruktor ohne Schleifenstand. | `currentLabel`: currently active label name<br>`statementIndex`: current statement index within active block<br>`callStack`: immutable copy of active stack frames<br>`status`: runtime status at snapshot time<br>`activeDialogue`: active dialogue prompt (nullable)<br>`activeMenu`: active menu prompt (nullable)<br>`activeInput`: active input prompt (nullable)<br>`nvlMode`: whether NVL mode is enabled<br>`nvlLines`: immutable list of accumulated NVL lines<br>`activeVoicePath`: pending or active voice path (nullable)<br>`stageSnapshot`: captured `SceneController` stage snapshot<br>`audioSnapshot`: optional captured audio channels snapshot (nullable) | – |
| `ExecutionSnapshot(String currentLabel, int statementIndex, List<ScriptRuntime.StackFrame> callStack, ScriptRuntime.Status status, ScriptRuntime.DialoguePrompt activeDialogue, ScriptRuntime.MenuPrompt activeMenu, ScriptRuntime.InputPrompt activeInput, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot)` | Backwards-compatible constructor omitting `audioSnapshot`. | `currentLabel`: currently active label name<br>`statementIndex`: current statement index within active block<br>`callStack`: immutable copy of active stack frames<br>`status`: runtime status at snapshot time<br>`activeDialogue`: active dialogue prompt (nullable)<br>`activeMenu`: active menu prompt (nullable)<br>`activeInput`: active input prompt (nullable)<br>`nvlMode`: whether NVL mode is enabled<br>`nvlLines`: immutable list of accumulated NVL lines<br>`activeVoicePath`: pending or active voice path (nullable)<br>`stageSnapshot`: captured `SceneController` stage snapshot | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String currentLabel()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `List<ScriptRuntime.StackFrame> callStack()` | – | – | – | – |
| `ScriptRuntime.Status status()` | – | – | – | – |
| `ScriptRuntime.DialoguePrompt activeDialogue()` | – | – | – | – |
| `ScriptRuntime.MenuPrompt activeMenu()` | – | – | – | – |
| `ScriptRuntime.InputPrompt activeInput()` | – | – | – | – |
| `boolean nvlMode()` | – | – | – | – |
| `List<String> nvlLines()` | – | – | – | – |
| `String activeVoicePath()` | – | – | – | – |
| `SceneController.StageSnapshot stageSnapshot()` | – | – | – | – |
| `Object audioSnapshot()` | – | – | – | – |
| `Map<Integer, ScriptRuntime.LoopState> loops()` | – | – | – | – |
| `Stage3DSnapshot stage3d()` | – | – | – | – |

## `ScriptRuntime.HostCommandHandler`

```text
static interface ScriptRuntime.HostCommandHandler
```

Empfänger für Host-Befehle eines Namensraums (`#4848`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void execute(String command, List<String> arguments, Function<String, Object> evaluator)` | Führt einen Befehl aus. | `command`: Befehlsname ohne Namensraum<br>`arguments`: unausgewertete Argumenttexte<br>`evaluator`: wertet einen Ausdruck gegen den Skript-State aus | – | – |

## `ScriptRuntime.HotSwapResult`

```text
static final record ScriptRuntime.HotSwapResult
```

Summary returned after hot-swapping updated labels without resetting untouched variables (`#0079`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `updatedLabels` | `Set<String>` | existing labels whose statements changed |
| `addedLabels` | `Set<String>` | newly added label names |
| `removedLabels` | `Set<String>` | removed label names |
| `activeDialogueRefreshed` | `boolean` | `true` if the currently visible dialogue line was updated live |
| `javaBlocksRecompiled` | `boolean` | `true` if embedded Java blocks required recompilation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotSwapResult(Set<String> updatedLabels, Set<String> addedLabels, Set<String> removedLabels, boolean activeDialogueRefreshed, boolean javaBlocksRecompiled)` | Enforces immutable sets. | `updatedLabels`<br>`addedLabels`<br>`removedLabels`<br>`activeDialogueRefreshed`<br>`javaBlocksRecompiled` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> updatedLabels()` | – | – | – | – |
| `Set<String> addedLabels()` | – | – | – | – |
| `Set<String> removedLabels()` | – | – | – | – |
| `boolean activeDialogueRefreshed()` | – | – | – | – |
| `boolean javaBlocksRecompiled()` | – | – | – | – |

## `ScriptRuntime.InputPrompt`

```text
static final record ScriptRuntime.InputPrompt
```

Active text input prompt presented during `Status#WAITING_INPUT`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetVar` | `String` | target `StateStore` variable key |
| `prompt` | `String` | interpolated user prompt text |
| `defaultValue` | `String` | interpolated default input text |
| `allowChars` | `String` | optional whitelist of allowed characters (nullable/empty allows all) |
| `maxLength` | `int` | maximum allowed string length (`<= 0` means unlimited) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputPrompt(String targetVar, String prompt, String defaultValue, String allowChars, int maxLength)` | – | `targetVar`<br>`prompt`<br>`defaultValue`<br>`allowChars`<br>`maxLength` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetVar()` | – | – | – | – |
| `String prompt()` | – | – | – | – |
| `String defaultValue()` | – | – | – | – |
| `String allowChars()` | – | – | – | – |
| `int maxLength()` | – | – | – | – |

## `ScriptRuntime.LoopState`

```text
static final record ScriptRuntime.LoopState
```

Stand einer laufenden `repeat`- oder `while`-Schleife.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `String` | Bedingung der `while`-Schleife, `null` bei `repeat` |
| `remaining` | `int` | restliche `repeat`-Durchläufe |
| `iterations` | `int` | bisherige Durchläufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoopState(String condition, int remaining, int iterations)` | – | `condition`<br>`remaining`<br>`iterations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String condition()` | – | – | – | – |
| `int remaining()` | – | – | – | – |
| `int iterations()` | – | – | – | – |

## `ScriptRuntime.MenuPrompt`

```text
static final record ScriptRuntime.MenuPrompt
```

Active menu prompt presented during `Status#WAITING_MENU`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `caption` | `String` | optional interpolated menu caption |
| `timeoutSeconds` | `Double` | configured timeout duration in seconds (nullable) |
| `remainingSeconds` | `double` | remaining seconds before timeout auto-jump |
| `options` | `List<ScriptRuntime.ChoiceOption>` | evaluated choice options |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuPrompt(String caption, Double timeoutSeconds, double remainingSeconds, List<ScriptRuntime.ChoiceOption> options)` | Normalizes null option list to an empty immutable list. | `caption`<br>`timeoutSeconds`<br>`remainingSeconds`<br>`options` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String caption()` | – | – | – | – |
| `Double timeoutSeconds()` | – | – | – | – |
| `double remainingSeconds()` | – | – | – | – |
| `List<ScriptRuntime.ChoiceOption> options()` | – | – | – | – |

## `ScriptRuntime.PreloadHandler`

```text
static interface ScriptRuntime.PreloadHandler
```

Decoupled hook invoked by `preload chapter "..."` and `preload asset "..."`; implementations load the named assets into the cache in the background and must return without blocking.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void preloadChapter(String chapter)` | Starts background loading of all assets a chapter (label) needs. | `chapter`: chapter label name | – | – |
| `void preloadAsset(String assetPath)` | Starts background loading of a single asset. | `assetPath`: asset path or key | – | – |

## `ScriptRuntime.ScriptNamedEvent`

```text
static final record ScriptRuntime.ScriptNamedEvent implements EngineEvent
```

Named custom event dispatched through `EngineEventBus` for `on_event` script hooks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | event identifier matched against `on_event "<name>"` |
| `payload` | `Map<String, Object>` | optional event payload map |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptNamedEvent(String name, Map<String, Object> payload)` | Normalizes null payload maps to an empty immutable map. | `name`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, Object> payload()` | – | – | – | – |

## `ScriptRuntime.StackFrame`

```text
static final record ScriptRuntime.StackFrame
```

Call or nested block stack frame captured for subroutine returns and M4 deterministic rollback.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labelName` | `String` | enclosing label name |
| `statementIndex` | `int` | next statement index to resume within `statements` |
| `statements` | `List<VJavaAst.Statement>` | statement list of the enclosing context |
| `childStatements` | `List<VJavaAst.Statement>` | nested block statements entered from this frame (for `if`/`menu`) |
| `isCallBoundary` | `boolean` | `true` for `call` frames, `false` for nested block frames |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StackFrame(String labelName, int statementIndex, List<VJavaAst.Statement> statements, List<VJavaAst.Statement> childStatements, boolean isCallBoundary)` | Normalizes null statement lists to empty immutable lists. | `labelName`<br>`statementIndex`<br>`statements`<br>`childStatements`<br>`isCallBoundary` | – |
| `StackFrame(String labelName, int statementIndex)` | Convenience constructor for subroutine call frames. | `labelName`: caller label name<br>`statementIndex`: resume statement index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String labelName()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `List<VJavaAst.Statement> statements()` | – | – | – | – |
| `List<VJavaAst.Statement> childStatements()` | – | – | – | – |
| `boolean isCallBoundary()` | – | – | – | – |

## `ScriptRuntime.Status`

```text
static final enum ScriptRuntime.Status
```

Execution states of the `ScriptRuntime` state machine.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READY` | Runtime initialized or ready to advance to the next statement. |
| `WAITING_DIALOGUE` | Paused on a dialogue line awaiting `advance()`. |
| `WAITING_MENU` | Paused on a choice menu awaiting `choose(int)` or timeout. |
| `WAITING_INPUT` | Paused on a text input prompt awaiting `submitInput(String)`. |
| `PAUSING` | Paused on a timed or click-skipped `pause` statement. |
| `ENDED` | Script execution reached top-level `return` or end of entry label. |
| `EXPLORING` | Waiting while the player walks the 3D stage (`explore3d`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptRuntime.Status[] values()` | – | – | – | – |
| `static ScriptRuntime.Status valueOf(String name)` | – | `name` | – | – |

## `ScriptSession`

```text
final class ScriptSession
```

High-level runtime session coordinator binding `ScriptRuntime` to the full 4-tier persistence architecture (`SessionState`, `RevertableStateStore`, `PersistentState`, `PreferencesState`), `HistoryLog`, `SaveManager`, `LocalizationManager`, and meta-game managers (`AchievementManager`, `GalleryManager`, `EndingsManager`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi)` | Creates a headless-ready `ScriptSession` storing saves under `project.projectRoot()/saves`. | `project`: unified project AST<br>`engineApi`: active engine API | `IOException`: if loading persistent state or preferences fails |
| `ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi, SceneGraph sceneGraph, TextureManager textureManager, boolean glTextures, Path savesDir)` | Creates a full `ScriptSession` with an explicit `SceneGraph`, `TextureManager`, and saves directory. | `project`: unified project AST<br>`engineApi`: active engine API<br>`sceneGraph`: target scene graph<br>`textureManager`: optional texture manager (nullable in headless tests)<br>`glTextures`: whether textures should be uploaded to OpenGL immediately<br>`savesDir`: directory for saves, `persistent.dat`, and `preferences.json` | `IOException`: if loading persistent state or preferences fails |
| `ScriptSession(VJavaAst.ProjectAst project, EngineAPI engineApi, SceneController sceneController, Path savesDir)` | Creates a fully wired `ScriptSession` around an explicit `SceneController` and saves directory. | `project`: unified project AST<br>`engineApi`: active engine API<br>`sceneController`: stage controller<br>`savesDir`: saves directory path | `IOException`: if loading persistent state or preferences fails |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Compiles and starts script execution at the project's configured entry label. | – | – | – |
| `ScriptRuntime.HotSwapResult hotSwapProject(VJavaAst.ProjectAst updatedProject)` | Hot-swaps updated labels from `updatedProject` during an active session while preserving `RevertableStateStore` variables and re-indexing localization entries (`#0079`). | `updatedProject`: updated project AST (must not be `null`) | hot-swap summary reported by `ScriptRuntime#hotSwapProject` | – |
| `void start(String entryLabel)` | Compiles and starts script execution at `entryLabel`. | `entryLabel`: starting label name | – | – |
| `void advance()` | Advances dialogue or pauses to the next interaction point. | – | – | – |
| `void choose(int optionIndex)` | Selects a menu choice option by 0-based index. | `optionIndex`: 0-based option index | – | – |
| `boolean passSeenMenu()` | Fast-forward to the next new decision (`#2264`): takes the last pick at a menu whose options have all been chosen before. | – | `true` if the menu was passed, `false` at a menu with an untried option or without a menu | – |
| `void submitInput(String text)` | Submits player text for an active input prompt. | `text`: player input | – | – |
| `void update(double dt)` | Updates session playtime and runtime timers/timeouts. | `dt`: delta time in seconds | – | – |
| `boolean rollback()` | Rolls back one interaction step (MouseWheel Up / `PageUp`), respecting `block_rollback`. | – | `true` if rollback succeeded | – |
| `boolean rollForward()` | Rolls forward one interaction step along an intact trail (MouseWheel Down / `PageDown`). | – | `true` if roll-forward succeeded | – |
| `boolean jumpToHistoryEntry(HistoryLog.HistoryEntry entry)` | Jumps directly back to the checkpoint associated with `entry` from `HistoryLog`, respecting `block_rollback` barriers. | `entry`: history log entry to jump to | `true` if jump succeeded | – |
| `SaveSlotData createSaveSlotData(String slotId, String customName, int thumbWidth, int thumbHeight, byte[] thumbRgba)` | Captures the complete current session into a serializable `SaveSlotData`. | `slotId`: target slot ID<br>`customName`: optional custom save name<br>`thumbWidth`: thumbnail width (`<= 0` omits thumbnail)<br>`thumbHeight`: thumbnail height (`<= 0` omits thumbnail)<br>`thumbRgba`: optional straight RGBA8 thumbnail pixels (nullable) | serializable save slot payload | – |
| `void setActiveModsSupplier(Supplier<List<SaveSlotData.SavedMod>> supplier)` | Hinterlegt die Quelle der aktuell aktiven Mods, die in jedem Spielstand gesichert werden (`#5850`). | `supplier`: Lieferant der aktiven Mods (`null` setzt auf leer zurück) | – | – |
| `List<SaveSlotData.SavedMod> getActiveMods()` | Liefert die aktuell aktiven Mods im Spielstand-Format (`#5850`). | – | unveränderliche Mod-Liste | – |
| `String getJournal()` | Notizblock des Spielers (`#1972`); er wandert mit jedem Spielstand mit und liegt nicht im Rollback. | – | JSON, leer wenn keiner | – |
| `void setJournal(String value)` | Ersetzt den Notizblock. | `value`: JSON oder `null` | – | – |
| `void saveToSlot(String slotId, String customName, int thumbWidth, int thumbHeight, byte[] thumbRgba)` | Saves the live game state to `slotId` on disk and updates persistent storage. | `slotId`: slot identifier<br>`customName`: optional user save title<br>`thumbWidth`: thumbnail width (`0` if none)<br>`thumbHeight`: thumbnail height (`0` if none)<br>`thumbRgba`: RGBA8 pixels (nullable) | – | `IOException`: if writing fails |
| `void quickSave()` | Performs Quick-Save (`S`) into `SaveManager#QUICK_SAVE_SLOT`. | – | – | `IOException`: if writing fails |
| `void quickLoad()` | Performs Quick-Load (`L`) from `SaveManager#QUICK_SAVE_SLOT`. | – | – | `IOException`: if reading fails |
| `String autoSave()` | Performs rotating Auto-Save into `auto_1..auto_3`. | – | chosen auto-save slot ID | `IOException`: if writing fails |
| `void loadFromSlot(String slotId)` | Loads a saved slot from disk, restoring custom `@->{ ... }<<` Java objects, `RevertableStateStore`, `HistoryLog`, `ScriptRuntime`, and `SceneController`. | `slotId`: target slot ID | – | `IOException`: if reading or deserializing fails |
| `void saveMetaState()` | Persists both `PersistentState` and `PreferencesState` to disk. | – | – | `IOException`: if file I/O fails |
| `ScriptRuntime getRuntime()` | Returns the script execution runtime. | – | script runtime | – |
| `RevertableStateStore getStateStore()` | Returns the revertable state store. | – | revertable state store | – |
| `PersistentState getPersistentState()` | Returns the persistent state storage. | – | persistent state storage | – |
| `PreferencesState getPreferencesState()` | Returns the user preferences state. | – | user preferences state | – |
| `SessionState getSessionState()` | Returns the session state. | – | session state | – |
| `HistoryLog getHistoryLog()` | Returns the dialogue history log. | – | dialogue history log | – |
| `SaveManager getSaveManager()` | Returns the save slot manager. | – | save slot manager | – |
| `SaveMigrationService getSaveMigrationService()` | Returns the save schema migration service applied on live slot loads. | – | save migration service | – |
| `LocalizationManager getLocalizationManager()` | Returns the localization manager. | – | localization manager | – |
| `AchievementManager getAchievementManager()` | Returns the achievement manager. | – | achievement manager | – |
| `GalleryManager getGalleryManager()` | Returns the gallery manager. | – | gallery manager | – |
| `EndingsManager getEndingsManager()` | Returns the endings manager. | – | endings manager | – |
| `SceneController getSceneController()` | Returns the stage scene controller. | – | stage scene controller | – |
| `EngineAPI getEngineApi()` | Returns the engine API facade. | – | engine API facade | – |

## `ScriptSessionHandoff`

```text
final class ScriptSessionHandoff
```

Spielzustand einer laufenden `ScriptSession` für die Geräteübergabe (`#5603`): nutzt das normale `.ksav`-Format mit Position, Variablen, Verlauf, Bühne und Voice-Lesezeichen. Nur auf Daten eines per `SessionHandoff` authentifizierten Geräts anwenden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] capture(ScriptSession session)` | Liest den aktuellen Zustand aus. | `session`: Quellsitzung | Inhalt des Spielstands | `IOException`: wenn das Speichern scheitert |
| `static void apply(ScriptSession session, byte[] state)` | Stellt den Zustand in der Zielsitzung desselben Projekts her. | `session`: Zielsitzung<br>`state`: Ergebnis von `capture(ScriptSession)` | – | `IOException`: wenn der Spielstand nicht gelesen werden kann |

## `ScriptStackInspector`

```text
final class ScriptStackInspector
```

Callstack der `call`/`return`-Frames samt Variablenstand je Scope (`#1265`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ScriptStackInspector.Frame> frames(ScriptRuntime runtime)` | Baut den Stack, äußerster Frame zuerst. | `runtime`: angehaltene Laufzeit | Frames | – |

## `ScriptStackInspector.Frame`

```text
static final record ScriptStackInspector.Frame
```

Ein Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label |
| `statementIndex` | `int` | aktive Anweisung; bei älteren Frames die Rücksprungstelle |
| `sourceFile` | `String` | Skriptdatei für die Editor-Hervorhebung |
| `line` | `int` | hervorzuhebende Zeile (bei älteren Frames die `call`-Zeile) |
| `variables` | `Map<String, Object>` | Variablenstand aus Sicht dieses Scopes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(String label, int statementIndex, String sourceFile, int line, Map<String, Object> variables)` | – | `label`<br>`statementIndex`<br>`sourceFile`<br>`line`<br>`variables` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `Map<String, Object> variables()` | – | – | – | – |

## `SourceDecoder`

```text
final class SourceDecoder
```

Erkennt die Kodierung von Skriptquellen und liefert den Text als Java-Zeichenkette (`#5400`). Erkannt werden UTF-8 mit und ohne BOM, UTF-16 mit BOM (Big- und Little-Endian) sowie Shift\_JIS für Skripte aus japanischen Projekten. Ohne BOM gilt UTF-8 vor Shift\_JIS, weil Shift\_JIS-Text in der Regel keine gültige UTF-8-Sequenz ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SourceDecoder.Decoded decode(byte[] raw)` | Dekodiert die Rohbytes einer Skriptdatei. | `raw`: Rohbytes der Quelldatei (nicht `null`) | dekodierter Text und erkannte Kodierung | `CharacterCodingException`: wenn weder UTF-8 noch Shift\_JIS die Bytes vollständig dekodiert |

## `SourceDecoder.Decoded`

```text
static final record SourceDecoder.Decoded
```

Ergebnis einer Dekodierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | dekodierter Quelltext ohne BOM |
| `charset` | `Charset` | erkannte Kodierung der Quelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decoded(String text, Charset charset)` | – | `text`<br>`charset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `Charset charset()` | – | – | – | – |

## `Stage3DMeshLoader`

```text
final class Stage3DMeshLoader implements Stage3DMeshes
```

Liest Modelldreiecke fuer Kollision und Anklicken, ohne Grafikschnittstelle. Die Plattform registriert ihn als Dienst `Stage3DMeshes`; die Laufzeit kennt ihn nicht, damit der Web-Build den Modellimport nicht mitzieht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stage3DMeshLoader(EngineAPI api)` | Lader fuer das Projekt der Engine (Ordner oder Archiv). | `api`: Engine | – |
| `Stage3DMeshLoader(GltfImporter.Resolver source, Consumer<String> warnings)` | Lader mit eigener Dateiquelle (Web). | `source`: Inhalt eines Asset-Pfads<br>`warnings`: Empfaenger fuer Meldungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] triangles(String path)` | – | `path` | – | – |

## `StaticGameClass`

```text
abstract class StaticGameClass implements GameClass
```

`GameClass` ohne Reflexion, fuer den Web-Build: eine zur Build-Zeit erzeugte Unterklasse meldet im Konstruktor jeden Konstruktor, jede Methode und jedes Feld mit einem direkten Zugriff an. Auswahl der Ueberladung, Umwandlung und Speichern verhalten sich wie beim Weg ueber Reflexion.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `String binaryName()` | – | – | – | – |
| `Class<?> type()` | – | – | – | – |
| `boolean hasEmptyConstructor()` | – | – | – | – |
| `Object create(List<Object> args, Game game)` | – | `args`<br>`game` | – | – |
| `boolean isStatic(String method)` | – | `method` | – | – |
| `Object call(Object target, String method, List<Object> args, Game game)` | – | `target`<br>`method`<br>`args`<br>`game` | – | – |
| `Object member(Object target, String member, Game game)` | – | `target`<br>`member`<br>`game` | – | – |
| `List<GameClass.Hook> hooks()` | – | – | – | – |
| `void fire(Object target, GameClass.Hook hook, Object argument, Game game)` | – | `target`<br>`hook`<br>`argument`<br>`game` | – | – |
| `boolean hasSaveFields()` | – | – | – | – |
| `Map<String, Object> state(Object target, boolean allFields)` | – | `target`<br>`allFields` | – | – |
| `void apply(Object target, Map<String, Object> state)` | – | `target`<br>`state` | – | – |
| `Object restore(Map<String, Object> state)` | – | `state` | – | – |

## `SyntaxElement`

```text
sealed interface SyntaxElement
```

Red-Fassade eines Green-Elements mit absoluter Position und Elternzeiger (`#5224`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaSyntaxKind kind()` | Liefert die Art. | – | Art | – |
| `SyntaxNode parent()` | Liefert den Elternknoten. | – | Elternknoten oder `null` für die Wurzel | – |
| `int offset()` | Liefert den Startoffset (UTF-16) im Dokument. | – | Startoffset | – |
| `int endOffset()` | Liefert den Endoffset (exklusiv). | – | Endoffset | – |
| `String text()` | Liefert den exakten Quelltext. | – | Text | – |
| `GreenElement green()` | Liefert das zugrunde liegende Green-Element. | – | Green-Element | – |

## `SyntaxExtensionRegistry`

```text
final class SyntaxExtensionRegistry
```

Syntax-Erweiterungen per Plugin (`#5333`). Ein Projekt registriert eine Statement-Form als deklaratives Grammatikfragment, etwa `quest start {name:string}`: zwei Literale (Namensraum und Befehl), danach weitere Literale oder Platzhalter `{name:typ}` mit den Typen `string`, `ident`, `number`. `VJavaParser` erzeugt daraus ein `VJavaAst.HostCommandStatement` (Argumente = Platzhalterwerte), das `ScriptRuntime` an den Host-Handler des Namensraums übergibt. Highlighter und Formatter fragen dasselbe Register ab. Die Instanz `global()` gilt für Parser und Werkzeuge; Zugriffe sind synchronisiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyntaxExtensionRegistry()` | Erzeugt ein leeres Register. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SyntaxExtensionRegistry global()` | Das von Parser, Highlighter und Formatter genutzte Register. | – | globale Instanz | – |
| `void register(String grammar)` | Registriert ein Grammatikfragment. | `grammar`: Fragment, z. B. `quest start {name:string}` | – | `IllegalArgumentException`: bei ungültigem Fragment, reserviertem Kopfwort oder doppelter Registrierung |
| `boolean unregister(String namespace, String command)` | Entfernt ein Fragment. | `namespace`: erstes Literal<br>`command`: zweites Literal | `true`, wenn es registriert war | – |
| `Optional<SyntaxExtensionRegistry.Match> match(String line)` | Prüft eine Zeile ohne Einrückung. | `line`: Zeile | Treffer oder leer | – |

## `SyntaxExtensionRegistry.Match`

```text
static final record SyntaxExtensionRegistry.Match
```

Treffer einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `namespace` | `String` | erstes Literal |
| `command` | `String` | zweites Literal |
| `arguments` | `List<String>` | Platzhalterwerte im Quelltext (Strings mit Anführungszeichen) |
| `canonical` | `String` | Zeile mit genau einem Leerzeichen zwischen den Teilen (Zeilenkommentar bleibt erhalten) |
| `keywords` | `List<Integer>` | Spaltenoffsets der Literale innerhalb der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Match(String namespace, String command, List<String> arguments, String canonical, List<Integer> keywords)` | – | `namespace`<br>`command`<br>`arguments`<br>`canonical`<br>`keywords` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String namespace()` | – | – | – | – |
| `String command()` | – | – | – | – |
| `List<String> arguments()` | – | – | – | – |
| `String canonical()` | – | – | – | – |
| `List<Integer> keywords()` | – | – | – | – |

## `SyntaxNode`

```text
final class SyntaxNode implements SyntaxElement
```

Red-Fassade eines `GreenNode`: absolute Position und Elternzeiger, Kinder werden bei Bedarf erzeugt (`#5224`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SyntaxNode root(GreenNode green)` | Erzeugt die Red-Wurzel über einem Green-Baum. | `green`: Green-Wurzel | Red-Wurzel mit Offset 0 | – |
| `VJavaSyntaxKind kind()` | – | – | – | – |
| `SyntaxNode parent()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int endOffset()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `GreenNode green()` | – | – | – | – |
| `List<SyntaxElement> children()` | Liefert alle Kinder (Knoten und Token) in Quellreihenfolge. | – | unveränderliche Kinderliste | – |
| `List<SyntaxNode> childNodes()` | Liefert nur die Kindknoten. | – | Kindknoten | – |
| `List<SyntaxNode> descendants()` | Liefert diesen Knoten und alle Nachfahren-Knoten in Präordnung. | – | Knoten | – |
| `List<SyntaxToken> tokens()` | Liefert alle Token des Teilbaums in Quellreihenfolge. | – | Token | – |
| `SyntaxToken tokenAt(int position)` | Liefert das Token, das den Offset überdeckt. | `position`: Offset im Dokument | Token oder `null`, wenn der Offset außerhalb liegt | – |
| `List<SyntaxNode> ancestors()` | Liefert die Vorfahren vom Elternknoten bis zur Wurzel. | – | Vorfahren | – |
| `String dump()` | Liefert eine eingerückte Debug-Darstellung des Teilbaums (Arten, Bereiche, Token-Texte). | – | Darstellung | – |
| `String toString()` | – | – | – | – |

## `SyntaxToken`

```text
final class SyntaxToken implements SyntaxElement
```

Red-Fassade eines `GreenToken` (`#5224`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaSyntaxKind kind()` | – | – | – | – |
| `SyntaxNode parent()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int endOffset()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `GreenToken green()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `TextMateGrammarEmitter`

```text
final class TextMateGrammarEmitter
```

Erzeugt die TextMate-Grammatik `vjava.tmLanguage.json` aus der vJava-Grammatik (`#5298`). Schlüsselwörter, Deklarationen, Operatoren, Zahlen und Kommentare stammen aus `vjava.ungram` (`VJavaGrammarCodegen`); dieser Emitter ergänzt die eingebetteten Sprachen, die sich nicht aus der Wortgrammatik ergeben: • Strings: Escape-Sequenzen, \[\[ / \{\{ , Interpolation \[ausdruck\] mit beliebig verschachtelten Klammern und Strings sowie Inline-Tags \{b\} , \{color=#f00\} , \{w=0.5\} ; • Java: Blöcke @-&gt;\{ … \}&lt;&lt; binden `source.java` ein; • GLSL: ein String oder Textblock nach /\*glsl\*&#47; bzw. ein String, der mit `#version` beginnt, bindet `source.glsl` ein. Die Muster nutzen nur Konstrukte, die Oniguruma (VS Code, TextMate, GitHub) und `java.util.regex` gleich auswerten (`\b`, `\p{L}`, Lookahead, nicht gierige Quantoren).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JAVA_SCOPE` | `String` | `"source.java"` | Szenenname für eingebettetes Java. |
| `GLSL_SCOPE` | `String` | `"source.glsl"` | Szenenname für eingebettetes GLSL. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String emit(String grammarText)` | Erzeugt `vjava.tmLanguage.json` aus dem Text von `vjava.ungram`. | `grammarText`: Inhalt von `vjava.ungram` | JSON-Dokument der TextMate-Grammatik | `IllegalArgumentException`: bei Fehlern in der Grammatik |

## `TextMateGrammarGenerator`

```text
final class TextMateGrammarGenerator
```

Generates an official TextMate syntax-highlighting grammar (`.tmLanguage.json`) for KAGAYAKI `.vjava` hybrid scripts, covering all narrative, control-flow, stage motion, physics, collision, and embedded Java keywords.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VJAVA_KEYWORDS` | `List<String>` | – | Canonical keyword list recognized in `.vjava` scripts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generateTmLanguageJson()` | Builds the complete `vjava.tmLanguage.json` document as a formatted JSON string. | – | valid TextMate grammar JSON string | – |

## `TypeSafeStateView`

```text
final class TypeSafeStateView
```

Read-only, type-safe `Optional`-based view over a `StateStore`. Holds an immutable reference to the underlying `StateStore` and eliminates `null` ambiguity or silent default-value masking by returning `Optional#empty()` when keys are missing or cannot be converted cleanly to the requested type.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypeSafeStateView(StateStore stateStore)` | Wraps `stateStore` in a read-only type-safe view. | `stateStore`: backing state store (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<String> getString(String key)` | Reads a variable as a `String` using `String#valueOf(Object)` when present. | `key`: variable key | optional string value, or `Optional#empty()` if unset | – |
| `Optional<Integer> getInt(String key)` | Reads a variable as an `Integer`, converting `Number` or numeric `String` values. | `key`: variable key | optional integer value, or `Optional#empty()` if unset or unparseable | – |
| `Optional<Long> getLong(String key)` | Reads a variable as a `Long`, converting `Number` or numeric `String` values. | `key`: variable key | optional long value, or `Optional#empty()` if unset or unparseable | – |
| `Optional<Double> getDouble(String key)` | Reads a variable as a `Double`, converting `Number` or numeric `String` values. | `key`: variable key | optional double value, or `Optional#empty()` if unset or unparseable | – |
| `Optional<Boolean> getBoolean(String key)` | Reads a variable as a `Boolean`, accepting `Boolean`, `Number` (non-zero is `true`), or `"true"`/`"false"` strings. | `key`: variable key | optional boolean value, or `Optional#empty()` if unset or not boolean-convertible | – |
| `Optional<BigDecimal> getDecimal(String key)` | Reads a variable as a `BigDecimal`, converting `BigDecimal`, `Number`, or numeric `String` values cleanly. | `key`: variable key | optional `BigDecimal` value, or `Optional#empty()` if unset, non-finite, or unparseable | – |
| `<T> Optional<T> getAs(String key, Class<T> type)` | Reads a variable only if its runtime value is an instance of `type`. | `key`: variable key<br>`type`: expected runtime class | optional cast value, or `Optional#empty()` if unset or incompatible | – |
| `boolean has(String key)` | Checks whether `key` is present in the underlying `StateStore`. | `key`: variable key | `true` if the key exists | – |
| `Set<String> keys()` | Returns an unmodifiable snapshot of all keys currently defined in the underlying store. | – | unmodifiable set of variable keys | – |

## `VariableWatchpointManager`

```text
final class VariableWatchpointManager
```

Observes variable changes on a `StateStore` and dispatches `WatchpointEvent` notifications to registered key or conditional watchpoints. Designed for non-blocking polling at script step boundaries or frame updates without wrapping or mutating `StateStore` implementations.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_HISTORY_SIZE` | `int` | `256` | Default maximum number of recent `WatchpointEvent` records retained in history. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariableWatchpointManager()` | Creates a watchpoint manager retaining up to `{@value #DEFAULT_MAX_HISTORY_SIZE}` recent events. | – | – |
| `VariableWatchpointManager(int maxHistorySize)` | Creates a watchpoint manager with a configurable bounded event history size. | `maxHistorySize`: maximum number of retained events (must be `>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String watchKey(String key, Consumer<WatchpointEvent> listener)` | Registers a watchpoint that fires whenever `key` changes value. | `key`: variable key in `StateStore` (must not be `null` or blank)<br>`listener`: callback invoked on value change | unique watchpoint identifier for `unwatch(String)` | – |
| `String watchWhen(String key, Predicate<Object> condition, Consumer<WatchpointEvent> listener)` | Registers a conditional watchpoint that fires when `key` changes value and `condition.test(newValue)` evaluates to `true`. | `key`: variable key in `StateStore` (must not be `null` or blank)<br>`condition`: predicate evaluated against the new variable value<br>`listener`: callback invoked when the change satisfies `condition` | unique watchpoint identifier for `unwatch(String)` | – |
| `boolean unwatch(String watchId)` | Removes a previously registered watchpoint. | `watchId`: identifier returned by `watchKey` or `watchWhen` | `true` if the watchpoint was found and removed | – |
| `int checkAll(StateStore stateStore, String sourceContext)` | Polls all registered watchpoints against `stateStore` and dispatches events for changed values (matching conditions when present). | `stateStore`: state store to inspect<br>`sourceContext`: diagnostic context label attached to emitted events | number of events fired during this check | – |
| `List<WatchpointEvent> getRecentHistory()` | Returns an unmodifiable snapshot of recently fired watchpoint events in chronological order. | – | unmodifiable list of recent `WatchpointEvent` instances | – |
| `void clear()` | Removes all registered watchpoints and clears recorded event history. | – | – | – |

## `VJavaAdtValue`

```text
final class VJavaAdtValue
```

Laufzeitwert eines algebraischen Datentyps der vJava-Kernsprache (`#1023`): unveränderlicher `record`, veränderlicher `struct` oder Variante eines (parametrisierten) Summen-`enum`. `equals(Object)` und `hashCode()` sind strukturell (Typ, Konstruktor und rekursiv alle Felder), sodass verschachtelte Werte wie `Some(Circle(Point(1, 2), 3.0))` als Map-Schlüssel und in `==` vergleichbar sind. Structs vergleichen ebenfalls strukturell; als Hash-Schlüssel sollten sie daher nach dem Einfügen nicht mehr verändert werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaAdtValue(VJavaAdtValue.Descriptor descriptor, Object... fields)` | Erzeugt einen Wert. | `descriptor`: Konstruktor-Beschreibung<br>`fields`: Feldwerte (werden kopiert) | `IllegalArgumentException`: bei falscher Feldanzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VJavaAdtValue.Descriptor descriptor()` | Liefert die Konstruktor-Beschreibung. | – | Beschreibung | – |
| `String ctorName()` | Liefert den Konstruktor- bzw. Variantennamen. | – | Name | – |
| `int arity()` | Liefert die Anzahl der Felder. | – | Feldanzahl | – |
| `Object get(int index)` | Liefert ein Feld per Index. | `index`: Index | Feldwert | – |
| `Object get(String field)` | Liefert ein Feld per Name. | `field`: Feldname | Feldwert | `IllegalArgumentException`: bei unbekanntem Feld |
| `void set(String field, Object value)` | Setzt ein Feld eines Structs. | `field`: Feldname<br>`value`: neuer Wert | – | `UnsupportedOperationException`: bei Records und Enum-Varianten<br>`IllegalArgumentException`: bei unbekanntem Feld |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `VJavaAdtValue.Descriptor`

```text
static final record VJavaAdtValue.Descriptor
```

Konstruktor-Beschreibung (pro Record/Variante genau eine Instanz je Programm).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `VJavaAdtValue.Kind` | Art |
| `typeName` | `String` | qualifizierter Typname (`modul.Typ`) |
| `ctorName` | `String` | Konstruktor- bzw. Variantenname |
| `fieldNames` | `List<String>` | Feldnamen in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Descriptor(VJavaAdtValue.Kind kind, String typeName, String ctorName, List<String> fieldNames)` | Kopiert die Feldnamen. | `kind`: Art<br>`typeName`: Typname<br>`ctorName`: Konstruktorname<br>`fieldNames`: Feldnamen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int indexOf(String field)` | Liefert den Index eines Felds. | `field`: Feldname | Index oder `-1` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaAdtValue.Kind kind()` | – | – | – | – |
| `String typeName()` | – | – | – | – |
| `String ctorName()` | – | – | – | – |
| `List<String> fieldNames()` | – | – | – | – |

## `VJavaAdtValue.Kind`

```text
static final enum VJavaAdtValue.Kind
```

Art des Werts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECORD` | Unveränderlicher Value-Record. |
| `STRUCT` | Veränderlicher Struct. |
| `ENUM_VARIANT` | Enum-Variante. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaAdtValue.Kind[] values()` | – | – | – | – |
| `static VJavaAdtValue.Kind valueOf(String name)` | – | `name` | – | – |

## `VJavaAotConfig`

```text
final class VJavaAotConfig
```

Erzeugt eine `reflect-config.json` für GraalVM Native Image aus dem emittierten Bytecode (`#1125`): die Klassen selbst, alle in ihrem Konstantenpool referenzierten Klassen und die Fassaden der Java-Bridges.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String reflectConfig(Collection<byte[]> classFiles)` | Baut die Konfiguration. | `classFiles`: Class-File-Bytes aller emittierten Klassen | JSON-Array nach dem Format der `reflect-config.json` | – |

## `VJavaAst`

```text
final class VJavaAst
```

Immutable Abstract Syntax Tree (AST) model for KAGAYAKI `.vjava` visual novel scripts. Covers indentation-based VN declarations (`define`, `image`, `layeredimage`, `transform`, `label`, `screen`, `translate`), statements (dialogue, scenes, sprites, audio, menus, conditionals, jumps, calls, inputs), and embedded native Java blocks (`:: Kode für VN ... @->{ ... }<<`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JAVA_CALL_NAMESPACE` | `String` | `"@java"` | Namespace of the `HostCommandStatement` that stands for a bare call into project Java code. |

## `VJavaAst.AfterTimerStatement`

```text
static final record VJavaAst.AfterTimerStatement implements VJavaAst.Statement
```

Delayed timer jump/call statement (`after <sec> jump|call <label>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `delaySeconds` | `double` | timer delay in seconds |
| `action` | `String` | `"jump"` or `"call"` |
| `targetLabel` | `String` | target label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AfterTimerStatement(double delaySeconds, String action, String targetLabel, String sourceFile, int lineNumber)` | – | `delaySeconds`<br>`action`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double delaySeconds()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.AlwaysLayerEntry`

```text
static final record VJavaAst.AlwaysLayerEntry implements VJavaAst.LayeredEntry
```

Unconditional base layer inside `layeredimage`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetOrExpr` | `String` | asset path or expression |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlwaysLayerEntry(String assetOrExpr)` | – | `assetOrExpr` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetOrExpr()` | – | – | – | – |

## `VJavaAst.AnimStateStatement`

```text
static final record VJavaAst.AnimStateStatement implements VJavaAst.Statement
```

Maps `idle`/`walk`/`jump` attribute states onto a stage sprite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `idleAttr` | `String` | attribute for idle state |
| `walkAttr` | `String` | attribute for walking state |
| `jumpAttr` | `String` | attribute for airborne state |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimStateStatement(String tag, String idleAttr, String walkAttr, String jumpAttr, String sourceFile, int lineNumber)` | – | `tag`<br>`idleAttr`<br>`walkAttr`<br>`jumpAttr`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String idleAttr()` | – | – | – | – |
| `String walkAttr()` | – | – | – | – |
| `String jumpAttr()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ApplySnapshotStatement`

```text
static final record VJavaAst.ApplySnapshotStatement implements VJavaAst.Statement
```

Blendet auf einen `audio_snapshot` über (`#2105`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Snapshot-Name |
| `overSeconds` | `double` | Überblendzeit in Sekunden |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ApplySnapshotStatement(String name, double overSeconds, String sourceFile, int lineNumber)` | – | `name`<br>`overSeconds`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double overSeconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.AtlStep`

```text
static final record VJavaAst.AtlStep
```

Step inside an ATL `transform` block or inline sprite animation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | step kind (`"set"`, `"interpolate"`, `"parallel"`, etc.) |
| `durationSeconds` | `float` | duration in seconds |
| `easeName` | `String` | easing curve name |
| `properties` | `Map<String, String>` | ATL property map |
| `children` | `List<VJavaAst.AtlStep>` | nested child steps |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtlStep(String kind, float durationSeconds, String easeName, Map<String, String> properties, List<VJavaAst.AtlStep> children)` | Normalizes null kind and defensively copies properties and children. | `kind`<br>`durationSeconds`<br>`easeName`<br>`properties`<br>`children` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `float durationSeconds()` | – | – | – | – |
| `String easeName()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |
| `List<VJavaAst.AtlStep> children()` | – | – | – | – |

## `VJavaAst.AttachStatement`

```text
static final record VJavaAst.AttachStatement implements VJavaAst.Statement
```

Attaches a child sprite to track parent position and rotation (`attach <child> to <parent>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `childTag` | `String` | child sprite tag |
| `parentTag` | `String` | parent sprite tag |
| `offsetX` | `double` | local X offset |
| `offsetY` | `double` | local Y offset |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttachStatement(String childTag, String parentTag, double offsetX, double offsetY, String sourceFile, int lineNumber)` | – | `childTag`<br>`parentTag`<br>`offsetX`<br>`offsetY`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String childTag()` | – | – | – | – |
| `String parentTag()` | – | – | – | – |
| `double offsetX()` | – | – | – | – |
| `double offsetY()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.AttractStatement`

```text
static final record VJavaAst.AttractStatement implements VJavaAst.Statement
```

Magnetic pickup pull toward a target sprite (`attract <tag> target <player> radius <r>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | pickup sprite tag |
| `targetTag` | `String` | magnet target tag |
| `radiusPx` | `double` | activation radius |
| `speedPxPerSec` | `double` | pull speed |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttractStatement(String tag, String targetTag, double radiusPx, double speedPxPerSec, String sourceFile, int lineNumber)` | – | `tag`<br>`targetTag`<br>`radiusPx`<br>`speedPxPerSec`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String targetTag()` | – | – | – | – |
| `double radiusPx()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.AttributeEntry`

```text
static final record VJavaAst.AttributeEntry
```

Attribute option inside a mutually exclusive `group`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | attribute name |
| `isDefault` | `boolean` | whether this attribute is selected by default |
| `assetOrExpr` | `String` | asset path or expression |
| `conditionExpr` | `String` | optional condition expression |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AttributeEntry(String name, boolean isDefault, String assetOrExpr, String conditionExpr)` | – | `name`<br>`isDefault`<br>`assetOrExpr`<br>`conditionExpr` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean isDefault()` | – | – | – | – |
| `String assetOrExpr()` | – | – | – | – |
| `String conditionExpr()` | – | – | – | – |

## `VJavaAst.BlockRollbackStatement`

```text
static final record VJavaAst.BlockRollbackStatement implements VJavaAst.Statement
```

Places a one-way rollback barrier (`block_rollback`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlockRollbackStatement(String sourceFile, int lineNumber)` | – | `sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Bloom3DStatement`

```text
static final record VJavaAst.Bloom3DStatement implements VJavaAst.Statement
```

Switches bloom (`bloom3d on|off`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | on or off |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bloom3DStatement(boolean enabled, String sourceFile, int lineNumber)` | – | `enabled`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.CallStatement`

```text
static final record VJavaAst.CallStatement implements VJavaAst.Statement
```

Subroutine call to another label (`call <target>(...)`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetLabel` | `String` | target label name |
| `args` | `List<String>` | call argument expressions |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CallStatement(String targetLabel, List<String> args, String sourceFile, int lineNumber)` | Copies argument list defensively. | `targetLabel`<br>`args`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetLabel()` | – | – | – | – |
| `List<String> args()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Camera3DStatement`

```text
static final record VJavaAst.Camera3DStatement implements VJavaAst.Statement
```

Moves or points the 3D camera (`camera3d move|look_at <x> <y> <z> [duration <d>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `String` | subcommand (`move` or `look_at`) |
| `x` | `String` | target X expression |
| `y` | `String` | target Y expression |
| `z` | `String` | target Z expression |
| `duration` | `String` | interpolation duration expression in seconds |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera3DStatement(String mode, String x, String y, String z, String duration, String sourceFile, int lineNumber)` | – | `mode`<br>`x`<br>`y`<br>`z`<br>`duration`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String mode()` | – | – | – | – |
| `String x()` | – | – | – | – |
| `String y()` | – | – | – | – |
| `String z()` | – | – | – | – |
| `String duration()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.CameraClampStatement`

```text
static final record VJavaAst.CameraClampStatement implements VJavaAst.Statement
```

Clamps camera follow offset within a rectangular region (`camera clamp x1 y1 x2 y2`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | minimum X offset |
| `minY` | `double` | minimum Y offset |
| `maxX` | `double` | maximum X offset |
| `maxY` | `double` | maximum Y offset |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraClampStatement(double minX, double minY, double maxX, double maxY, String sourceFile, int lineNumber)` | – | `minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.CameraFollowStatement`

```text
static final record VJavaAst.CameraFollowStatement implements VJavaAst.Statement
```

Enables or disables smooth camera follow tracking on the stage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetTag` | `String` | sprite tag to follow, or `null` to stop following |
| `smoothFactor` | `double` | smoothing rate (`>= 0`) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraFollowStatement(String targetTag, double smoothFactor, String sourceFile, int lineNumber)` | – | `targetTag`<br>`smoothFactor`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetTag()` | – | – | – | – |
| `double smoothFactor()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.CharacterDef`

```text
static final record VJavaAst.CharacterDef
```

Character speaker definition (`define lena = Character("Lena", ...)`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | character identifier |
| `displayName` | `String` | display name shown in dialogue boxes |
| `colorHex` | `String` | optional speaker name hex color |
| `outlineColorHex` | `String` | optional outline hex color |
| `imageTag` | `String` | associated sprite/layeredimage tag |
| `voiceTag` | `String` | associated voice folder/tag |
| `textboxSkin` | `String` | optional custom textbox skin asset path |
| `voiceBleepSound` | `String` | optional voice bleep sound asset path |
| `properties` | `Map<String, String>` | additional character properties |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterDef(String id, String displayName, String colorHex, String outlineColorHex, String imageTag, String voiceTag, String textboxSkin, String voiceBleepSound, Map<String, String> properties, String sourceFile, int lineNumber)` | Validates ID and normalizes display name and properties map. | `id`<br>`displayName`<br>`colorHex`<br>`outlineColorHex`<br>`imageTag`<br>`voiceTag`<br>`textboxSkin`<br>`voiceBleepSound`<br>`properties`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `String outlineColorHex()` | – | – | – | – |
| `String imageTag()` | – | – | – | – |
| `String voiceTag()` | – | – | – | – |
| `String textboxSkin()` | – | – | – | – |
| `String voiceBleepSound()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ClimbZoneStatement`

```text
static final record VJavaAst.ClimbZoneStatement implements VJavaAst.Statement
```

Ladder/climbable gravity-free zone (`climb_zone <id> rect <x> <y> <w> <h>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | zone identifier |
| `x` | `double` | left X |
| `y` | `double` | top Y |
| `width` | `double` | width |
| `height` | `double` | height |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClimbZoneStatement(String id, double x, double y, double width, double height, String sourceFile, int lineNumber)` | – | `id`<br>`x`<br>`y`<br>`width`<br>`height`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ColliderBox`

```text
static final record VJavaAst.ColliderBox
```

Rectangle definition used by compound wall colliders.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | left X |
| `y` | `double` | top Y |
| `width` | `double` | width |
| `height` | `double` | height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColliderBox(double x, double y, double width, double height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |

## `VJavaAst.ColliderWallStatement`

```text
static final record VJavaAst.ColliderWallStatement implements VJavaAst.Statement
```

Solid blocking wall or compound multi-box collider (`collider wall/compound ...`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | collider ID |
| `boxes` | `List<VJavaAst.ColliderBox>` | blocking collider boxes |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColliderWallStatement(String id, List<VJavaAst.ColliderBox> boxes, String sourceFile, int lineNumber)` | Copies collider boxes defensively. | `id`<br>`boxes`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<VJavaAst.ColliderBox> boxes()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.CollisionMaskStatement`

```text
static final record VJavaAst.CollisionMaskStatement implements VJavaAst.Statement
```

Assigns a collision layer and accepted target layers to a sprite tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `layer` | `String` | layer name this sprite belongs to |
| `collidesWith` | `List<String>` | list of layer names this sprite collides with |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CollisionMaskStatement(String tag, String layer, List<String> collidesWith, String sourceFile, int lineNumber)` | Copies mask target layers defensively. | `tag`<br>`layer`<br>`collidesWith`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String layer()` | – | – | – | – |
| `List<String> collidesWith()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ConditionalLayerEntry`

```text
static final record VJavaAst.ConditionalLayerEntry implements VJavaAst.LayeredEntry
```

Conditional overlay layer inside `layeredimage`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `conditionExpr` | `String` | condition expression |
| `assetOrExpr` | `String` | asset path or expression |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConditionalLayerEntry(String conditionExpr, String assetOrExpr)` | – | `conditionExpr`<br>`assetOrExpr` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String conditionExpr()` | – | – | – | – |
| `String assetOrExpr()` | – | – | – | – |

## `VJavaAst.CoreDeclaration`

```text
static final record VJavaAst.CoreDeclaration
```

Typed vJava core declaration (`module`, `import`, `from`, `export`, `pub`, `def`, `async def`, `record`, `struct`, `enum`, `sealed enum`, `let`, `var`) captured verbatim from a `.vjava` file and parsed by `VJavaCoreParser` (`#1022`–`#1026`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `keyword` | `String` | leading keyword of the declaration |
| `source` | `String` | reconstructed source text including its indented body |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number of the first line |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoreDeclaration(String keyword, String source, String sourceFile, int lineNumber)` | – | `keyword`<br>`source`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String keyword()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Declaration3D`

```text
static sealed interface VJavaAst.Declaration3D
```

Top-level 3D declaration (`object3d` or `room3d`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Declared name. | – | name | – |
| `String sourceFile()` | Source script. | – | path | – |
| `int lineNumber()` | Line of the header. | – | 1-based line number | – |

## `VJavaAst.Despawn3DStatement`

```text
static final record VJavaAst.Despawn3DStatement implements VJavaAst.Statement
```

Removes an object from the 3D stage (`despawn3d <id>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | node identifier |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Despawn3DStatement(String id, String sourceFile, int lineNumber)` | – | `id`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.DespawnStatement`

```text
static final record VJavaAst.DespawnStatement implements VJavaAst.Statement
```

Removes a spawned sprite and purges all motion bindings (`despawn <tag>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DespawnStatement(String tag, String sourceFile, int lineNumber)` | – | `tag`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Explore3DStatement`

```text
static final record VJavaAst.Explore3DStatement implements VJavaAst.Statement
```

Hands control to the player (`explore3d [first|third]`) or takes it back (`explore3d off`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `String` | `first`, `third`, `off` or empty for the project setting |
| `sourceFile` | `String` | source file |
| `lineNumber` | `int` | source line |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Explore3DStatement(String mode, String sourceFile, int lineNumber)` | – | `mode`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String mode()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Fog3DStatement`

```text
static final record VJavaAst.Fog3DStatement implements VJavaAst.Statement
```

Configures 3D exponential distance &amp; height fog (`fog3d <hexColor> density <d> [falloff <f>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colorHex` | `String` | fog colour (`#rrggbb` or expression) |
| `density` | `String` | fog density expression |
| `heightFalloff` | `double` | vertical falloff |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fog3DStatement(String colorHex, String density, double heightFalloff, String sourceFile, int lineNumber)` | – | `colorHex`<br>`density`<br>`heightFalloff`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String colorHex()` | – | – | – | – |
| `String density()` | – | – | – | – |
| `double heightFalloff()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.FollowStatement`

```text
static final record VJavaAst.FollowStatement implements VJavaAst.Statement
```

Pursuit AI statement (`follow <tag> target <targetTag> [speed <s>] [stop_radius <r>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | follower sprite tag |
| `targetTag` | `String` | target sprite tag |
| `speedPxPerSec` | `double` | chase speed in pixels/sec |
| `stopRadius` | `double` | halt distance radius |
| `resumeRadius` | `double` | resume pursuit distance radius |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FollowStatement(String tag, String targetTag, double speedPxPerSec, double stopRadius, double resumeRadius, String sourceFile, int lineNumber)` | – | `tag`<br>`targetTag`<br>`speedPxPerSec`<br>`stopRadius`<br>`resumeRadius`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String targetTag()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `double stopRadius()` | – | – | – | – |
| `double resumeRadius()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.GroupLayerEntry`

```text
static final record VJavaAst.GroupLayerEntry implements VJavaAst.LayeredEntry
```

Mutually exclusive attribute group inside `layeredimage`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `groupName` | `String` | group name |
| `attributes` | `List<VJavaAst.AttributeEntry>` | attribute entries in declaration order |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GroupLayerEntry(String groupName, List<VJavaAst.AttributeEntry> attributes)` | Copies attributes list defensively. | `groupName`<br>`attributes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String groupName()` | – | – | – | – |
| `List<VJavaAst.AttributeEntry> attributes()` | – | – | – | – |

## `VJavaAst.Hide3DStatement`

```text
static final record VJavaAst.Hide3DStatement implements VJavaAst.Statement
```

Hides the 3D stage without clearing it (`hide3d`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hide3DStatement(String sourceFile, int lineNumber)` | – | `sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.HideStatement`

```text
static final record VJavaAst.HideStatement implements VJavaAst.Statement
```

Hides a displayed sprite from the stage (`hide <tag> [with <transition>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `transitionExpr` | `String` | optional transition expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HideStatement(String tag, String transitionExpr, String sourceFile, int lineNumber)` | – | `tag`<br>`transitionExpr`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String transitionExpr()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.HitboxStatement`

```text
static final record VJavaAst.HitboxStatement implements VJavaAst.Statement
```

Configures an explicit circular or rectangular collision hitbox for a sprite tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `shape` | `String` | hitbox shape (`"circle"` or `"rect"`) |
| `param1` | `double` | radius for circle or width for rect |
| `param2` | `double` | unused for circle (`0.0`) or height for rect |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HitboxStatement(String tag, String shape, double param1, double param2, String sourceFile, int lineNumber)` | – | `tag`<br>`shape`<br>`param1`<br>`param2`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String shape()` | – | – | – | – |
| `double param1()` | – | – | – | – |
| `double param2()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
