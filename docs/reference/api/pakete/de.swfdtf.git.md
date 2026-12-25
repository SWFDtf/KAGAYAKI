# `de.swfdtf.git`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `CommitMessageValidator`

```text
final class CommitMessageValidator
```

Conventional-Commits-Prüfung (`#1395`): erzwingt `typ(bereich): kurzbeschreibung` und schlägt Bereichsnamen aus den geänderten Pfaden vor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SUMMARY` | `int` | `72` | Maximale Länge der Kurzbeschreibung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> validate(String message)` | Prüft die Kopfzeile einer Commit-Nachricht. | `message`: vollständige Nachricht; nur die erste Zeile wird geprüft | Hilfetext bei Verstoß, sonst leer | – |
| `static List<String> suggestScopes(List<String> changedPaths)` | Schlägt Bereichsnamen vor: das übergeordnete Verzeichnis jedes geänderten Pfads in Kleinschreibung. | `changedPaths`: geänderte Pfade relativ zur Wurzel | sortierte, eindeutige Bereichsnamen | – |

## `GitBisector`

```text
final class GitBisector
```

Geführte Regressionssuche (`#1368`): binäre Suche nach dem ersten fehlerhaften Commit einer linearen Historie zwischen einem bekannt guten und einem bekannt fehlerhaften Endpunkt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitBisector.Result find(List<String> oldestFirst, Predicate<String> isBad)` | Sucht den ersten fehlerhaften Commit. | `oldestFirst`: lineare Historie, ältester Commit zuerst; der erste Eintrag gilt als gut, der letzte als fehlerhaft<br>`isBad`: Prüfung eines Commits (true = fehlerhaft) | schuldiger Commit und Anzahl der Prüfungen | `IllegalArgumentException`: wenn die Historie weniger als zwei Commits enthält |
| `static List<String> firstParentHistory(GitRepositoryService svc, String tip)` | Liefert die First-Parent-Kette ab `tip`, ältester Commit zuerst. | `svc`: Repository-Dienst<br>`tip`: Commit-ID der Spitze | lineare Historie | `IOException`: bei Lesefehlern |

## `GitBisector.Result`

```text
static final record GitBisector.Result
```

Ergebnis einer Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `culprit` | `String` | erster fehlerhafter Commit |
| `testRuns` | `int` | Anzahl der ausgeführten Prüfungen (ohne die beiden Endpunkte) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String culprit, int testRuns)` | – | `culprit`<br>`testRuns` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String culprit()` | – | – | – | – |
| `int testRuns()` | – | – | – | – |

## `GitBlame`

```text
final class GitBlame
```

Zeilenweise Herkunft einer Datei (`#1272`, Berechnungskern des Blame-Gutters). Jede Zeile wird dem ältesten Commit der First-Parent-Kette zugeordnet, der sie eingeführt hat.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GitBlame.BlameLine> blame(GitRepositoryService svc, String tipCommit, String path)` | Berechnet die Herkunft aller Zeilen einer Datei am Spitzen-Commit. | `svc`: Repository-Dienst<br>`tipCommit`: Commit, an dem die Datei betrachtet wird<br>`path`: Pfad relativ zur Wurzel | Herkunft je Zeile; leer, wenn die Datei am Spitzen-Commit fehlt | `IOException`: bei Lesefehlern |
| `static CompletableFuture<List<GitBlame.BlameLine>> blameAsync(Executor executor, GitRepositoryService svc, String tipCommit, String path)` | Wie `blame`, aber asynchron auf dem übergebenen Executor. | `executor`: Ausführungsort<br>`svc`: Repository-Dienst<br>`tipCommit`: Commit der Betrachtung<br>`path`: Pfad relativ zur Wurzel | Zukunft mit der Herkunft je Zeile | – |

## `GitBlame.BlameLine`

```text
static final record GitBlame.BlameLine
```

Herkunft einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineNo` | `int` | Zeilennummer (1-basiert) |
| `commitId` | `String` | Commit, der die Zeile eingeführt hat |
| `author` | `String` | Autorname dieses Commits |
| `epochSeconds` | `long` | Autorzeitpunkt in Sekunden |
| `text` | `String` | Zeileninhalt ohne Zeilenende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlameLine(int lineNo, String commitId, String author, long epochSeconds, String text)` | – | `lineNo`<br>`commitId`<br>`author`<br>`epochSeconds`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineNo()` | – | – | – | – |
| `String commitId()` | – | – | – | – |
| `String author()` | – | – | – | – |
| `long epochSeconds()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `GitBranchComparison`

```text
final class GitBranchComparison
```

Branch-Vergleich und Trockenlauf-Merge (`#1277`). Ahead/Behind-Zahlen und erwartete Dateikonflikte werden rein lesend berechnet; es wird kein Objekt, keine Ref und kein Arbeitsbaum geschrieben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitBranchComparison.Divergence aheadBehind(GitRepositoryService svc, String branchTip, String otherTip)` | Berechnet die Ahead/Behind-Zahlen zweier Commits. | `svc`: Repository-Dienst<br>`branchTip`: Spitze des betrachteten Branches<br>`otherTip`: Spitze des Vergleichsbranches | Divergenz aus Sicht von `branchTip` | `IOException`: bei Lesefehlern |
| `static GitBranchComparison.MergePreview dryRunMerge(GitRepositoryService svc, String sourceTip, String targetTip)` | Simuliert einen Merge von `sourceTip` in `targetTip` ohne jede Schreiboperation. | `svc`: Repository-Dienst<br>`sourceTip`: Quell-Commit<br>`targetTip`: Ziel-Commit | Konfliktpfade des Trockenlaufs | `IOException`: bei Lesefehlern |

## `GitBranchComparison.Divergence`

```text
static final record GitBranchComparison.Divergence
```

Anzahl Commits, die ein Branch gegenüber dem anderen voraus- bzw. hinterherhinkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ahead` | `int` | Commits, die nur im ersten Branch liegen |
| `behind` | `int` | Commits, die nur im zweiten Branch liegen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Divergence(int ahead, int behind)` | – | `ahead`<br>`behind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ahead()` | – | – | – | – |
| `int behind()` | – | – | – | – |

## `GitBranchComparison.MergePreview`

```text
static final record GitBranchComparison.MergePreview
```

Ergebnis eines Trockenlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `conflictingPaths` | `List<String>` | exakt die Pfade mit Konflikt, sortiert; leer bei konfliktfreiem Merge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergePreview(List<String> conflictingPaths)` | – | `conflictingPaths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean clean()` | Prüft, ob der Merge konfliktfrei wäre. | – | true bei keinem Konflikt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> conflictingPaths()` | – | – | – | – |

## `GitController`

```text
final class GitController
```

Manages Git CLI operations in a target repository root directory. All Git commands are executed via `ProcessBuilder` with non-interactive terminal prompts disabled and concurrent stream draining to prevent process deadlocks.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALLOWED_COMMIT_TYPES` | `Set<String>` | – | Allowed Conventional-style commit types enforced by KAGAYAKI's Git policy. |
| `DEFAULT_TIMEOUT` | `Duration` | – | Default timeout applied to Git subprocess invocations. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GitController(Path repoRoot)` | Creates a Git controller targeting the specified repository root using the default timeout. | `repoRoot`: target repository directory | – |
| `GitController(Path repoRoot, Duration commandTimeout)` | Creates a Git controller targeting the specified repository root and timeout. | `repoRoot`: target repository directory<br>`commandTimeout`: maximum time to wait for each Git CLI invocation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path getRepoRoot()` | Returns the normalized absolute repository root path. | – | repository root path | – |
| `boolean isGitRepository()` | Checks whether `repoRoot` is the root of a valid Git repository work tree. | – | `true` if `repoRoot/.git` exists and Git confirms it is inside a work tree | – |
| `GitController.CommandResult init()` | Initializes a Git repository at `repoRoot`, creating the directory if it does not yet exist. | – | command execution result | – |
| `GitController.CommandResult status()` | Returns the working tree status via `git status`. | – | command execution result | – |
| `GitController.CommandResult add(List<Path> files)` | Stages the specified files using `git add -- <files...>`. | `files`: non-empty list of file paths (relative to `repoRoot` or absolute) | command execution result | – |
| `GitController.CommandResult commit(String type, String module, String summary, List<String> bulletPoints)` | Formats a commit message according to the KAGAYAKI commit specification and creates a commit. Allowed types: `feat`, `fix`, `arch`, `render`, `parser`, `audio`, `ui`, `docs`, `test`, `build`. | `type`: commit category type (must be one of `ALLOWED_COMMIT_TYPES`)<br>`module`: target module name<br>`summary`: concise one-line summary<br>`bulletPoints`: optional detail bullet lines appended after a blank line | command execution result | – |
| `static String formatCommitMessage(String type, String module, String summary, List<String> bulletPoints)` | Validates commit metadata and formats the exact commit message string: `<type>(<module>): <summary>\n\n- <bullet1>...`. | `type`: commit type<br>`module`: target module name<br>`summary`: one-line commit summary<br>`bulletPoints`: optional bullet points | formatted commit message | – |
| `GitController.CommandResult push(String remote, String branch)` | Pushes commits to the given remote and branch via `git push <remote> <branch>`. | `remote`: remote name (e.g. `origin`)<br>`branch`: branch name (e.g. `main`) | command execution result | – |
| `GitController.CommandResult log(int limit)` | Retrieves recent commit history entries via `git log -n <limit>`. | `limit`: maximum number of commits to show (must be `> 0`) | command execution result | – |

## `GitController.CommandResult`

```text
static final record GitController.CommandResult
```

Result of executing a Git CLI command.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | process exit code (`-1` if the process failed to launch or timed out) |
| `stdout` | `String` | captured standard output text (UTF-8) |
| `stderr` | `String` | captured standard error text (UTF-8) |
| `success` | `boolean` | `true` when `exitCode == 0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommandResult(int exitCode, String stdout, String stderr, boolean success)` | – | `exitCode`<br>`stdout`<br>`stderr`<br>`success` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String stdout()` | – | – | – | – |
| `String stderr()` | – | – | – | – |
| `boolean success()` | – | – | – | – |

## `GitDiffViewer`

```text
final class GitDiffViewer
```

Side-by-Side- und Unified-Diff-Viewer (`#1237`) für Arbeitsbaum, Index und beliebige Commits mit Intra-Line-Wort-Highlighting, einklappbaren unveränderten Kontextblöcken und Syntax-Highlighting (`GitSyntaxHighlighter`). Der Zeilenvergleich nutzt den Myers-Diff aus `GitLineDiff`, nachdem gemeinsamer Anfang und gemeinsames Ende abgeschnitten wurden. `compareAsync(Executor, Source, Source, String)` rechnet vollständig auf dem übergebenen Executor, damit der UI-Thread nicht blockiert; das Syntax-Highlighting entsteht erst beim ersten Zugriff auf `DiffModel#oldTokens()` bzw. `DiffModel#newTokens()`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONTEXT_LINES` | `int` | `3` | Anzahl unveränderter Zeilen, die um Änderungen herum sichtbar bleiben. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GitDiffViewer(GitRepositoryService svc)` | Erzeugt einen Viewer für ein Repository. | `svc`: Pure-Java-Git-Kern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GitDiffViewer.DiffModel compare(GitDiffViewer.Source oldSource, GitDiffViewer.Source newSource, String path)` | Vergleicht zwei Quellen einer Datei (blockiert den aufrufenden Thread, siehe `compareAsync(Executor, Source, Source, String)`). | `oldSource`: linke Seite<br>`newSource`: rechte Seite<br>`path`: Repository-relativer Pfad | Diff-Modell | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: bei unsicherem Pfad oder Binärdatei |
| `CompletableFuture<GitDiffViewer.DiffModel> compareAsync(Executor executor, GitDiffViewer.Source oldSource, GitDiffViewer.Source newSource, String path)` | Wie `compare(Source, Source, String)`, rechnet aber vollständig auf `executor`; der Aufruf kehrt sofort zurück. | `executor`: Hintergrund-Executor (nicht der UI-Thread)<br>`oldSource`: linke Seite<br>`newSource`: rechte Seite<br>`path`: Repository-relativer Pfad | Future mit dem Diff-Modell | – |
| `static GitDiffViewer.DiffModel compareLines(List<String> oldLines, List<String> newLines, GitSyntaxHighlighter.Language language)` | Vergleicht zwei Zeilenlisten (aus `GitLineDiff#splitLines(byte[])`). | `oldLines`: alte Zeilen<br>`newLines`: neue Zeilen<br>`language`: Sprache für das Syntax-Highlighting | Diff-Modell | – |

## `GitDiffViewer.DiffModel`

```text
static final class GitDiffViewer.DiffModel
```

Ergebnis eines Vergleichs mit Zeilen, einklappbaren Kontextblöcken und Syntax-Highlighting.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GitDiffViewer.DiffRow> rows()` | Liefert alle Zeilen (ungefaltet). | – | Side-by-Side-Zeilen | – |
| `int changedRows()` | Zählt die geänderten Zeilen (alles außer `RowKind#UNCHANGED`). | – | Anzahl | – |
| `int collapsibleBlocks()` | Anzahl der einklappbaren Kontextblöcke. | – | Blockanzahl | – |
| `boolean isExpanded(int blockIndex)` | Liefert, ob ein Kontextblock aufgeklappt ist. | `blockIndex`: Blockindex | `true`, wenn aufgeklappt | – |
| `void toggle(int blockIndex)` | Klappt einen Kontextblock auf oder zu. | `blockIndex`: Blockindex | – | – |
| `void setAllExpanded(boolean open)` | Klappt alle Kontextblöcke auf oder zu. | `open`: `true` = aufklappen | – | – |
| `List<GitDiffViewer.Item> visibleItems()` | Liefert die aktuell sichtbare Side-by-Side-Liste mit Platzhaltern für eingeklappte Blöcke. | – | sichtbare Einträge | – |
| `List<GitDiffViewer.UnifiedLine> unifiedLines()` | Liefert die Unified-Ansicht: je Änderungsgruppe zuerst alle entfernten, dann alle hinzugefügten Zeilen; eingeklappte Kontextblöcke erscheinen als Platzhalter. | – | Unified-Zeilen | – |
| `List<List<GitSyntaxHighlighter.Token>> oldTokens()` | Syntax-Token der alten Fassung je Zeile (lazy berechnet, Index = Zeilennummer - 1). | – | Token je Zeile | – |
| `List<List<GitSyntaxHighlighter.Token>> newTokens()` | Syntax-Token der neuen Fassung je Zeile (lazy berechnet, Index = Zeilennummer - 1). | – | Token je Zeile | – |

## `GitDiffViewer.DiffRow`

```text
static final record GitDiffViewer.DiffRow
```

Eine Side-by-Side-Zeile; fehlende Seiten haben Nummer 0 und leeren Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GitDiffViewer.RowKind` | Zeilenstatus |
| `oldNo` | `int` | 1-basierte Zeilennummer links (0 = keine) |
| `newNo` | `int` | 1-basierte Zeilennummer rechts (0 = keine) |
| `oldText` | `String` | Text links ohne Zeilenende |
| `newText` | `String` | Text rechts ohne Zeilenende |
| `oldChanges` | `List<GitDiffViewer.Range>` | geänderte Wortbereiche links |
| `newChanges` | `List<GitDiffViewer.Range>` | geänderte Wortbereiche rechts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffRow(GitDiffViewer.RowKind kind, int oldNo, int newNo, String oldText, String newText, List<GitDiffViewer.Range> oldChanges, List<GitDiffViewer.Range> newChanges)` | – | `kind`<br>`oldNo`<br>`newNo`<br>`oldText`<br>`newText`<br>`oldChanges`<br>`newChanges` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitDiffViewer.RowKind kind()` | – | – | – | – |
| `int oldNo()` | – | – | – | – |
| `int newNo()` | – | – | – | – |
| `String oldText()` | – | – | – | – |
| `String newText()` | – | – | – | – |
| `List<GitDiffViewer.Range> oldChanges()` | – | – | – | – |
| `List<GitDiffViewer.Range> newChanges()` | – | – | – | – |

## `GitDiffViewer.Item`

```text
static final record GitDiffViewer.Item
```

Eintrag der sichtbaren Side-by-Side-Liste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GitDiffViewer.ItemKind` | Zeile oder eingeklappter Block |
| `row` | `GitDiffViewer.DiffRow` | Zeile (nur bei `ItemKind#ROW`) |
| `blockIndex` | `int` | Index des Kontextblocks (nur bei `ItemKind#COLLAPSED`) |
| `hidden` | `int` | Anzahl verborgener Zeilen (nur bei `ItemKind#COLLAPSED`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(GitDiffViewer.ItemKind kind, GitDiffViewer.DiffRow row, int blockIndex, int hidden)` | – | `kind`<br>`row`<br>`blockIndex`<br>`hidden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitDiffViewer.ItemKind kind()` | – | – | – | – |
| `GitDiffViewer.DiffRow row()` | – | – | – | – |
| `int blockIndex()` | – | – | – | – |
| `int hidden()` | – | – | – | – |

## `GitDiffViewer.ItemKind`

```text
static final enum GitDiffViewer.ItemKind
```

Art eines Eintrags der sichtbaren Liste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ROW` | Normale Diff-Zeile. |
| `COLLAPSED` | Eingeklappter Kontextblock. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitDiffViewer.ItemKind[] values()` | – | – | – | – |
| `static GitDiffViewer.ItemKind valueOf(String name)` | – | `name` | – | – |

## `GitDiffViewer.Range`

```text
static final record GitDiffViewer.Range
```

Zeichenbereich `[start, end)` eines Anzeigetexts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | erstes Zeichen |
| `end` | `int` | exklusives Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Range(int start, int end)` | – | `start`<br>`end` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |

## `GitDiffViewer.RowKind`

```text
static final enum GitDiffViewer.RowKind
```

Zeilenstatus einer Side-by-Side-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCHANGED` | Links und rechts identisch. |
| `CHANGED` | Links und rechts unterschiedlich (Wort-Highlighting). |
| `REMOVED` | Nur links vorhanden. |
| `ADDED` | Nur rechts vorhanden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitDiffViewer.RowKind[] values()` | – | – | – | – |
| `static GitDiffViewer.RowKind valueOf(String name)` | – | `name` | – | – |

## `GitDiffViewer.Source`

```text
static final record GitDiffViewer.Source
```

Eine Vergleichsseite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GitDiffViewer.SourceKind` | Quellenart |
| `rev` | `String` | Revision (nur bei `SourceKind#REVISION`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Source(GitDiffViewer.SourceKind kind, String rev)` | – | `kind`<br>`rev` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitDiffViewer.Source workTree()` | Arbeitsbaum als Quelle. | – | Quelle | – |
| `static GitDiffViewer.Source index()` | Index als Quelle. | – | Quelle | – |
| `static GitDiffViewer.Source revision(String rev)` | Commit (oder Branch/Tag) als Quelle. | `rev`: Revision | Quelle | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitDiffViewer.SourceKind kind()` | – | – | – | – |
| `String rev()` | – | – | – | – |

## `GitDiffViewer.SourceKind`

```text
static final enum GitDiffViewer.SourceKind
```

Art einer vergleichbaren Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORK_TREE` | Datei im Arbeitsbaum. |
| `INDEX` | Stufe-0-Fassung im Index. |
| `REVISION` | Datei in einem Commit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitDiffViewer.SourceKind[] values()` | – | – | – | – |
| `static GitDiffViewer.SourceKind valueOf(String name)` | – | `name` | – | – |

## `GitDiffViewer.UnifiedKind`

```text
static final enum GitDiffViewer.UnifiedKind
```

Art einer Unified-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONTEXT` | Unveränderte Kontextzeile. |
| `REMOVED` | Entfernte Zeile (`-`). |
| `ADDED` | Hinzugefügte Zeile (`+`). |
| `COLLAPSED` | Eingeklappter Kontextblock. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitDiffViewer.UnifiedKind[] values()` | – | – | – | – |
| `static GitDiffViewer.UnifiedKind valueOf(String name)` | – | `name` | – | – |

## `GitDiffViewer.UnifiedLine`

```text
static final record GitDiffViewer.UnifiedLine
```

Zeile der Unified-Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GitDiffViewer.UnifiedKind` | Zeilenart |
| `oldNo` | `int` | Nummer in der alten Fassung (0 = keine) |
| `newNo` | `int` | Nummer in der neuen Fassung (0 = keine) |
| `text` | `String` | Text ohne Zeilenende (bei `UnifiedKind#COLLAPSED` leer) |
| `changes` | `List<GitDiffViewer.Range>` | geänderte Wortbereiche |
| `hidden` | `int` | verborgene Zeilen (nur bei `UnifiedKind#COLLAPSED`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnifiedLine(GitDiffViewer.UnifiedKind kind, int oldNo, int newNo, String text, List<GitDiffViewer.Range> changes, int hidden)` | – | `kind`<br>`oldNo`<br>`newNo`<br>`text`<br>`changes`<br>`hidden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitDiffViewer.UnifiedKind kind()` | – | – | – | – |
| `int oldNo()` | – | – | – | – |
| `int newNo()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<GitDiffViewer.Range> changes()` | – | – | – | – |
| `int hidden()` | – | – | – | – |

## `GitGraphLayout`

```text
final class GitGraphLayout
```

Layout-Kern des Commit-Graphen (`#1273`): topologische Reihenfolge (Kinder vor Eltern, neueste zuerst) und Spurzuordnung je Commit. Zeichnen und Badges gehören zur Oberfläche und sind hier nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GitGraphLayout.Row> layout(List<GitGraphLayout.Commit> commits)` | Berechnet das Layout. | `commits`: alle Commits; Eltern außerhalb der Liste werden ignoriert | Zeilen in topologischer Reihenfolge | – |

## `GitGraphLayout.Commit`

```text
static final record GitGraphLayout.Commit
```

Ein Commit mit Eltern und Zeitstempel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Commit-ID |
| `parents` | `List<String>` | Eltern-IDs |
| `epochSeconds` | `long` | Zeitstempel für die Reihenfolge gleichrangiger Commits |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Commit(String id, List<String> parents, long epochSeconds)` | – | `id`<br>`parents`<br>`epochSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> parents()` | – | – | – | – |
| `long epochSeconds()` | – | – | – | – |

## `GitGraphLayout.Row`

```text
static final record GitGraphLayout.Row
```

Eine Zeile des Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Commit-ID |
| `lane` | `int` | Spur, in der der Commit steht |
| `width` | `int` | Anzahl gleichzeitig belegter Spuren nach diesem Commit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String id, int lane, int width)` | – | `id`<br>`lane`<br>`width` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `int lane()` | – | – | – | – |
| `int width()` | – | – | – | – |

## `GitHunkStager`

```text
final class GitHunkStager
```

Interaktives Hunk- und Zeilen-Staging des Git-Panels (`#1238`): einzelne Diff-Hunks oder markierte Teilzeilen werden direkt in den Git-Index gestagt, aus ihm entfernt (Unstage) oder im Arbeitsbaum verworfen. Ein `Hunk` gehört zu einem Bereich (`Area#UNSTAGED`: Index → Arbeitsbaum, `Area#STAGED`: `HEAD` → Index) und merkt sich den Hash der Ausgangsfassung. Hat sich die Datei seit der Berechnung geändert, lehnt jede Aktion mit `IOException` ab, statt falsche Zeilen zu verändern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GitHunkStager(GitRepositoryService svc)` | Erzeugt einen Stager für ein Repository. | `svc`: Pure-Java-Git-Kern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GitHunkStager.Hunk> unstagedHunks(String path)` | Berechnet die ungestagten Hunks (Index → Arbeitsbaum) einer Datei. | `path`: Repository-relativer Pfad | Hunks in Dateireihenfolge | `IOException`: bei Lesefehlern |
| `List<GitHunkStager.Hunk> stagedHunks(String path)` | Berechnet die gestagten Hunks (`HEAD` → Index) einer Datei. | `path`: Repository-relativer Pfad | Hunks in Dateireihenfolge | `IOException`: bei Lesefehlern |
| `void stageHunk(GitHunkStager.Hunk hunk)` | Stagt einen ganzen ungestagten Hunk. | `hunk`: Hunk aus `unstagedHunks(String)` | – | `IOException`: bei Fehlern oder veraltetem Hunk |
| `void stageLines(GitHunkStager.Hunk hunk, Set<Integer> selection)` | Stagt nur markierte Zeilen eines ungestagten Hunks. | `hunk`: Hunk aus `unstagedHunks(String)`<br>`selection`: Ordinalzahlen (`HunkLine#ordinal()`) der zu stagenden Zeilen; `null` = alle | – | `IOException`: bei Fehlern oder veraltetem Hunk |
| `void unstageHunk(GitHunkStager.Hunk hunk)` | Nimmt einen ganzen gestagten Hunk aus dem Index zurück (Arbeitsbaum bleibt unverändert). | `hunk`: Hunk aus `stagedHunks(String)` | – | `IOException`: bei Fehlern oder veraltetem Hunk |
| `void unstageLines(GitHunkStager.Hunk hunk, Set<Integer> selection)` | Nimmt nur markierte Zeilen eines gestagten Hunks aus dem Index zurück. | `hunk`: Hunk aus `stagedHunks(String)`<br>`selection`: Ordinalzahlen der zurückzunehmenden Zeilen; `null` = alle | – | `IOException`: bei Fehlern oder veraltetem Hunk |
| `void discardHunk(GitHunkStager.Hunk hunk)` | Verwirft einen ganzen ungestagten Hunk im Arbeitsbaum (Index bleibt unverändert). | `hunk`: Hunk aus `unstagedHunks(String)` | – | `IOException`: bei Fehlern oder veraltetem Hunk |
| `void discardLines(GitHunkStager.Hunk hunk, Set<Integer> selection)` | Verwirft nur markierte Zeilen eines ungestagten Hunks im Arbeitsbaum. | `hunk`: Hunk aus `unstagedHunks(String)`<br>`selection`: Ordinalzahlen der zu verwerfenden Zeilen; `null` = alle | – | `IOException`: bei Fehlern oder veraltetem Hunk |

## `GitHunkStager.Area`

```text
static final enum GitHunkStager.Area
```

Bereich, in dem ein Hunk berechnet wurde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNSTAGED` | Änderungen zwischen Index und Arbeitsbaum. |
| `STAGED` | Änderungen zwischen `HEAD` und Index. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitHunkStager.Area[] values()` | – | – | – | – |
| `static GitHunkStager.Area valueOf(String name)` | – | `name` | – | – |

## `GitHunkStager.Hunk`

```text
static final record GitHunkStager.Hunk
```

Ein Diff-Hunk samt der Edits, die er umfasst.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Repository-relativer Pfad |
| `area` | `GitHunkStager.Area` | Bereich |
| `oldStart` | `int` | 1-basierter Start in der linken Fassung |
| `oldCount` | `int` | Zeilenzahl links |
| `newStart` | `int` | 1-basierter Start in der rechten Fassung |
| `newCount` | `int` | Zeilenzahl rechts |
| `lines` | `List<GitHunkStager.HunkLine>` | Kontext- und Änderungszeilen |
| `edits` | `List<GitLineDiff.Edit>` | Edits (linke → rechte Fassung) des Hunks |
| `sourceHash` | `String` | Objekt-Hash der linken Fassung zur Erkennung veralteter Hunks |
| `targetHash` | `String` | Objekt-Hash der rechten Fassung zur Erkennung veralteter Hunks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hunk(String path, GitHunkStager.Area area, int oldStart, int oldCount, int newStart, int newCount, List<GitHunkStager.HunkLine> lines, List<GitLineDiff.Edit> edits, String sourceHash, String targetHash)` | Kopiert die Listen unveränderlich. | `path`<br>`area`<br>`oldStart`<br>`oldCount`<br>`newStart`<br>`newCount`<br>`lines`<br>`edits`<br>`sourceHash`<br>`targetHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int changeCount()` | Zählt die einzeln markierbaren Zeilen (entfernt und hinzugefügt). | – | Anzahl änderbarer Zeilen | – |
| `String toUnified()` | Formatiert den Hunk als Unified-Diff-Block. | – | Text ab `@@` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `GitHunkStager.Area area()` | – | – | – | – |
| `int oldStart()` | – | – | – | – |
| `int oldCount()` | – | – | – | – |
| `int newStart()` | – | – | – | – |
| `int newCount()` | – | – | – | – |
| `List<GitHunkStager.HunkLine> lines()` | – | – | – | – |
| `List<GitLineDiff.Edit> edits()` | – | – | – | – |
| `String sourceHash()` | – | – | – | – |
| `String targetHash()` | – | – | – | – |

## `GitHunkStager.HunkLine`

```text
static final record GitHunkStager.HunkLine
```

Eine Zeile eines Hunks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GitHunkStager.LineKind` | Zeilenart |
| `text` | `String` | Zeilentext ohne Zeilenende |
| `ordinal` | `int` | fortlaufende Nummer unter den änderbaren Zeilen des Hunks (-1 bei Kontext) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HunkLine(GitHunkStager.LineKind kind, String text, int ordinal)` | – | `kind`<br>`text`<br>`ordinal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitHunkStager.LineKind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `int ordinal()` | – | – | – | – |

## `GitHunkStager.LineKind`

```text
static final enum GitHunkStager.LineKind
```

Art einer Hunk-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONTEXT` | Unveränderter Kontext. |
| `REMOVED` | Zeile der linken Seite, die entfällt. |
| `ADDED` | Zeile der rechten Seite, die hinzukommt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitHunkStager.LineKind[] values()` | – | – | – | – |
| `static GitHunkStager.LineKind valueOf(String name)` | – | `name` | – | – |

## `GitLineDiff`

```text
final class GitLineDiff
```

Zeilenbasierter Myers-Diff (O(ND)) und diff3-Drei-Wege-Merge für Blob-Inhalte des Pure-Java-Git-Kerns (`#1226`). Zeilen werden inklusive Zeilenende geführt und byteerhaltend über ISO-8859-1 dekodiert, so dass `join(List)` den Originalinhalt bytegenau wiederherstellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OURS_LABEL` | `String` | `"ours"` | Standard-Konfliktmarker-Beschriftung der eigenen Seite. |
| `THEIRS_LABEL` | `String` | `"theirs"` | Standard-Konfliktmarker-Beschriftung der fremden Seite. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> splitLines(byte[] data)` | Zerlegt Bytes in Zeilen inklusive `'\n'`-Terminator (letzte Zeile ggf. ohne). | `data`: Bytes | Zeilenliste | – |
| `static byte[] join(List<String> lines)` | Fügt Zeilen bytegenau wieder zusammen. | `lines`: Zeilen aus `splitLines(byte[])` | Bytes | – |
| `static List<GitLineDiff.Edit> diff(List<String> a, List<String> b)` | Berechnet ein minimales Edit-Skript nach Myers. | `a`: alte Zeilen<br>`b`: neue Zeilen | Änderungsbereiche in aufsteigender Reihenfolge | – |
| `static String unified(List<String> a, List<String> b)` | Formatiert einen Unified-Diff (3 Kontextzeilen) ohne Dateikopf. | `a`: alte Zeilen<br>`b`: neue Zeilen | Unified-Diff-Hunks | – |
| `static GitLineDiff.MergeText merge3(List<String> base, List<String> ours, List<String> theirs)` | Drei-Wege-Merge nach dem diff3-Verfahren mit Standard-Beschriftungen. | `base`: gemeinsame Basis<br>`ours`: eigene Seite<br>`theirs`: fremde Seite | Merge-Ergebnis | – |
| `static GitLineDiff.MergeText merge3(List<String> base, List<String> ours, List<String> theirs, String oursLabel, String theirsLabel)` | Drei-Wege-Merge nach dem diff3-Verfahren: unverändert-stabile Zeilen werden übernommen, einseitige Änderungen gewinnen, beidseitig unterschiedliche Änderungen erzeugen Konfliktmarker. | `base`: gemeinsame Basis<br>`ours`: eigene Seite<br>`theirs`: fremde Seite<br>`oursLabel`: Beschriftung hinter `<<<<<<<`<br>`theirsLabel`: Beschriftung hinter `>>>>>>>` | Merge-Ergebnis | – |

## `GitLineDiff.Edit`

```text
static final record GitLineDiff.Edit
```

Ein zusammenhängender Änderungsbereich `a[aStart, aEnd) → b[bStart, bEnd)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `aStart` | `int` | erster betroffener Index in der alten Folge |
| `aEnd` | `int` | exklusives Ende in der alten Folge |
| `bStart` | `int` | erster betroffener Index in der neuen Folge |
| `bEnd` | `int` | exklusives Ende in der neuen Folge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edit(int aStart, int aEnd, int bStart, int bEnd)` | – | `aStart`<br>`aEnd`<br>`bStart`<br>`bEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int aStart()` | – | – | – | – |
| `int aEnd()` | – | – | – | – |
| `int bStart()` | – | – | – | – |
| `int bEnd()` | – | – | – | – |

## `GitLineDiff.MergeText`

```text
static final record GitLineDiff.MergeText
```

Ergebnis eines Drei-Wege-Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lines` | `List<String>` | zusammengeführte Zeilen (bei Konflikten inklusive Konfliktmarkern) |
| `conflicts` | `int` | Anzahl der Konfliktbereiche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergeText(List<String> lines, int conflicts)` | Kopiert die Zeilenliste unveränderlich. | `lines`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Liefert das zusammengeführte Ergebnis als Bytes. | – | zusammengeführter Inhalt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> lines()` | – | – | – | – |
| `int conflicts()` | – | – | – | – |

## `GitMergeConflictEditor`

```text
final class GitMergeConflictEditor
```

Datenmodell des integrierten 3-Wege-Merge-Konflikt-Editors (`#1236`): drei Spalten (Ours / Base / Theirs), ein Resultat-Pane, Hunk-Aktionen `Accept Left` (`acceptLeft(int)`), `Right` (`acceptRight(int)`) und `Both` (`acceptBoth(int)`) sowie der verbleibende Konflikt-Zähler (`remainingConflicts()`). Das Modell entsteht entweder aus den drei Fassungen (`fromVersions(List, List, List)`, `fromRevisions(GitRepositoryService, String, String, String, String)`) oder aus einer Datei mit Konfliktmarkern (`fromMarkers(byte[])`, auch diff3-Stil mit `|||||||`). Solange ein Konfliktblock offen ist, zeigt das Resultat-Pane ihn mit Markern; nach dem Auflösen aller Blöcke enthält es keinen Marker mehr und `stageResolved(GitRepositoryService, String)` schreibt und stagt die Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitMergeConflictEditor fromVersions(List<String> base, List<String> ours, List<String> theirs)` | Baut das Modell aus den drei Fassungen (diff3-Verfahren, Zeilen mit Zeilenende wie `GitLineDiff#splitLines(byte[])`). | `base`: gemeinsame Basis<br>`ours`: eigene Seite<br>`theirs`: fremde Seite | Editor-Modell, alle Konfliktblöcke offen | – |
| `static GitMergeConflictEditor fromRevisions(GitRepositoryService svc, String base, String ours, String theirs, String path)` | Baut das Modell aus drei Revisionen für eine Datei (z. B. Merge-Basis, `HEAD` und der fremde Branch). | `svc`: Repository<br>`base`: Basis-Revision oder `null` (Datei auf beiden Seiten neu)<br>`ours`: eigene Revision<br>`theirs`: fremde Revision<br>`path`: Repository-relativer Pfad | Editor-Modell | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: bei unsicherem Pfad oder Binärdateien |
| `static GitMergeConflictEditor fromMarkers(byte[] data)` | Zerlegt eine Datei mit Konfliktmarkern (Standard- oder diff3-Stil) in Abschnitte. | `data`: Dateiinhalt | Editor-Modell, alle Konfliktblöcke offen | `IllegalArgumentException`: bei unvollständigen Markerblöcken |
| `List<GitMergeConflictEditor.Chunk> chunks()` | Liefert alle Abschnitte in Dateireihenfolge. | – | unveränderliche Abschnittsliste | – |
| `List<Integer> conflictIndices()` | Liefert die Indizes aller Konfliktabschnitte in `chunks()`. | – | Indizes in aufsteigender Reihenfolge | – |
| `GitMergeConflictEditor.Resolution resolution(int chunkIndex)` | Liefert den Auflösungszustand eines Abschnitts. | `chunkIndex`: Index in `chunks()` | Zustand (`Resolution#UNRESOLVED` bei Nicht-Konflikten nie gesetzt) | – |
| `void acceptLeft(int chunkIndex)` | `Accept Left`: übernimmt die eigene Seite (Ours) für einen Konfliktblock. | `chunkIndex`: Index eines Konfliktabschnitts | – | – |
| `void acceptRight(int chunkIndex)` | `Accept Right`: übernimmt die fremde Seite (Theirs) für einen Konfliktblock. | `chunkIndex`: Index eines Konfliktabschnitts | – | – |
| `void acceptBoth(int chunkIndex)` | `Accept Both`: übernimmt Ours gefolgt von Theirs für einen Konfliktblock. | `chunkIndex`: Index eines Konfliktabschnitts | – | – |
| `void reopen(int chunkIndex)` | Macht eine Entscheidung rückgängig; der Block zeigt wieder Konfliktmarker. | `chunkIndex`: Index eines Konfliktabschnitts | – | – |
| `int remainingConflicts()` | Zählt die noch offenen Konfliktblöcke. | – | verbleibende Konflikte | – |
| `int totalConflicts()` | Gesamtzahl der Konfliktblöcke (aufgelöst oder offen). | – | Anzahl Konfliktabschnitte | – |
| `List<String> oursLines()` | Liefert die Ours-Spalte (alle Abschnitte, eigene Fassung). | – | Zeilen der eigenen Seite | – |
| `List<String> baseLines()` | Liefert die Base-Spalte (alle Abschnitte, gemeinsame Basis). | – | Zeilen der Basis | – |
| `List<String> theirsLines()` | Liefert die Theirs-Spalte (alle Abschnitte, fremde Fassung). | – | Zeilen der fremden Seite | – |
| `List<String> resultLines()` | Liefert das Resultat-Pane: automatisch Zusammengeführtes, aufgelöste Blöcke gemäß Entscheidung und offene Blöcke mit Konfliktmarkern. | – | Zeilen des Resultats | – |
| `byte[] resultBytes()` | Liefert das Resultat als Bytes (bytegenau wie `GitLineDiff#join(List)`). | – | Dateiinhalt | – |
| `void stageResolved(GitRepositoryService svc, String path)` | Schreibt das vollständig aufgelöste Resultat in den Arbeitsbaum und stagt es (`git add`). Index-Einträge der Konfliktstufen 1 bis 3 dieser Datei werden dadurch durch Stufe 0 ersetzt; Konflikteinträge anderer Dateien bleiben erhalten. | `svc`: Repository<br>`path`: Repository-relativer Pfad der Datei | – | `IOException`: bei Schreibfehlern<br>`IllegalStateException`: wenn noch Konfliktblöcke offen sind |
| `static boolean hasMarkers(GitRepositoryService svc, String path)` | Prüft, ob in der angegebenen Datei des Arbeitsbaums noch Konfliktmarker stehen. | `svc`: Repository<br>`path`: Repository-relativer Pfad | `true`, wenn eine Zeile mit `<<<<<<<`, `=======` oder `>>>>>>>` beginnt | `IOException`: bei Lesefehlern |

## `GitMergeConflictEditor.Chunk`

```text
static final record GitMergeConflictEditor.Chunk
```

Ein zusammenhängender Abschnitt der Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `base` | `List<String>` | Zeilen der gemeinsamen Basis |
| `ours` | `List<String>` | Zeilen der eigenen Seite |
| `theirs` | `List<String>` | Zeilen der fremden Seite |
| `merged` | `List<String>` | automatisch zusammengeführte Zeilen (nur bei `conflict == false`) |
| `conflict` | `boolean` | `true`, wenn beide Seiten die Basis unterschiedlich geändert haben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chunk(List<String> base, List<String> ours, List<String> theirs, List<String> merged, boolean conflict)` | Kopiert alle Listen unveränderlich. | `base`<br>`ours`<br>`theirs`<br>`merged`<br>`conflict` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> base()` | – | – | – | – |
| `List<String> ours()` | – | – | – | – |
| `List<String> theirs()` | – | – | – | – |
| `List<String> merged()` | – | – | – | – |
| `boolean conflict()` | – | – | – | – |

## `GitMergeConflictEditor.Resolution`

```text
static final enum GitMergeConflictEditor.Resolution
```

Auflösungszustand eines Konfliktblocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNRESOLVED` | Noch nicht entschieden, das Resultat zeigt Konfliktmarker. |
| `OURS` | `Accept Left`: Ours übernommen. |
| `THEIRS` | `Accept Right`: Theirs übernommen. |
| `BOTH` | `Accept Both`: Ours gefolgt von Theirs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitMergeConflictEditor.Resolution[] values()` | – | – | – | – |
| `static GitMergeConflictEditor.Resolution valueOf(String name)` | – | `name` | – | – |

## `GitRepositoryService`

```text
final class GitRepositoryService
```

Nativer Pure-Java-Git-Kern (`#1226`) ohne Abhängigkeit zur externen `git`-CLI. Unterstützt Repository-Erkennung (inkl. `.git`-Datei mit `gitdir:`), SHA-1- und SHA-256- Objektformate, lose Objekte und Pack-Dateien (Index v2, `OFS_DELTA`/`REF_DELTA`), lose und gepackte Refs, Index-Dateien (DIRC v2/v3), `stage`, Baum-Erzeugung aus dem Index, `commit`, `checkout`, Baum-/Blob-Diffing sowie 3-Wege-Merge (diff3) samt Merge-Commit. Nicht unterstützt: Index v4 (Pfadkompression), Sparse-Index, Submodule-Inhalte, Alternates, Pack-Schreiben, Hooks. Die Instanz ist nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MODE_FILE` | `int` | `33188` | Dateimodus regulärer Dateien. |
| `MODE_EXECUTABLE` | `int` | `33261` | Dateimodus ausführbarer Dateien. |
| `MODE_SYMLINK` | `int` | `40960` | Dateimodus symbolischer Links. |
| `MODE_TREE` | `int` | `16384` | Dateimodus von Unterbäumen. |
| `MODE_GITLINK` | `int` | `57344` | Dateimodus von Gitlinks (Submodulen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitRepositoryService open(Path workTree, Path gitDir)` | Öffnet ein bestehendes Repository mit Arbeitsbaum `workTree` und Git-Verzeichnis `gitDir`. | `workTree`: Arbeitsbaum<br>`gitDir`: Git-Verzeichnis | Dienst | `IOException`: bei Lesefehlern der Konfiguration |
| `static Optional<GitRepositoryService> discover(Path start)` | Sucht ausgehend von `start` aufwärts nach einem Repository (`.git`-Verzeichnis oder `.git`-Datei mit `gitdir:`-Verweis auf ein vollständiges Git-Verzeichnis, z. B. bei Submodulen; Linked-Worktrees mit `commondir` werden nicht unterstützt). | `start`: Startverzeichnis oder -datei | Dienst oder leer, falls kein Repository gefunden wurde | `IOException`: bei Lesefehlern |
| `static GitRepositoryService init(Path workTree, GitRepositoryService.HashAlgorithm algorithm)` | Legt ein neues, leeres Repository mit Branch `main` an. | `workTree`: Arbeitsbaum<br>`algorithm`: Objektformat | Dienst | `IOException`: bei Schreibfehlern |
| `Path workTree()` | Liefert den Arbeitsbaum. | – | Arbeitsbaum | – |
| `Path gitDir()` | Liefert das Git-Verzeichnis. | – | Git-Verzeichnis | – |
| `GitRepositoryService.HashAlgorithm hashAlgorithm()` | Liefert das Objektformat. | – | Hash-Algorithmus | – |
| `String hashObject(GitRepositoryService.ObjectType type, byte[] data)` | Berechnet die Objekt-ID von `data` ohne zu schreiben (wie `git hash-object`). | `type`: Objekttyp<br>`data`: Inhalt | hexadezimale ID | – |
| `String writeObject(GitRepositoryService.ObjectType type, byte[] data)` | Schreibt ein Objekt als loses, zlib-komprimiertes Objekt (idempotent). | `type`: Objekttyp<br>`data`: Inhalt | hexadezimale ID | `IOException`: bei Schreibfehlern |
| `boolean hasObject(String id)` | Prüft, ob ein Objekt lose oder gepackt vorhanden ist. | `id`: hexadezimale ID | `true`, falls vorhanden | `IOException`: bei Lesefehlern |
| `GitRepositoryService.GitObject readObject(String id)` | Liest ein Objekt (lose oder aus Pack-Dateien, Deltas werden aufgelöst). | `id`: hexadezimale ID | Objekt | `IOException`: bei Lese-/Formatfehlern oder fehlendem Objekt |
| `List<GitRepositoryService.TreeEntry> readTree(String id)` | Liest einen Baum. | `id`: Baum-ID | Einträge in gespeicherter Reihenfolge | `IOException`: bei Fehlern |
| `String writeTree(List<GitRepositoryService.TreeEntry> entries)` | Serialisiert und schreibt einen Baum; die Einträge werden git-konform sortiert (Verzeichnisse wie `name + "/"`). | `entries`: Einträge | Baum-ID | `IOException`: bei Schreibfehlern |
| `byte[] encodeTree(List<GitRepositoryService.TreeEntry> entries)` | Serialisiert einen Baum git-konform (sortiert) ohne zu schreiben. | `entries`: Einträge | Bytes des Baum-Objekts | – |
| `GitRepositoryService.CommitInfo readCommit(String id)` | Liest einen Commit. | `id`: Commit-ID | dekodierter Commit | `IOException`: bei Fehlern |
| `String writeCommit(String tree, List<String> parents, GitRepositoryService.PersonIdent author, GitRepositoryService.PersonIdent committer, String message)` | Schreibt ein Commit-Objekt (ohne Ref-Aktualisierung). Die Nachricht erhält wie bei `git commit-tree -m` ein abschließendes `'\n'`, falls es fehlt. | `tree`: Baum-ID<br>`parents`: Eltern-IDs<br>`author`: Autor<br>`committer`: Committer<br>`message`: Nachricht | Commit-ID | `IOException`: bei Schreibfehlern |
| `Optional<String> resolve(String rev)` | Löst eine Revision auf: `HEAD`, Branch-/Tag-Name, voller Ref-Name oder volle Objekt-ID. | `rev`: Revision | Objekt-ID oder leer (z. B. ungeborener Branch) | `IOException`: bei Lesefehlern |
| `Optional<String> currentBranch()` | Liefert den aktuellen Branch-Namen (ohne `refs/heads/`) oder leer bei abgelöstem HEAD. | – | Branch | `IOException`: bei Lesefehlern |
| `void updateRef(String refName, String id)` | Setzt einen Ref (lose Ref-Datei) auf eine Objekt-ID. | `refName`: voller Ref-Name, z. B. `refs/heads/main`<br>`id`: Objekt-ID | – | `IOException`: bei Schreibfehlern |
| `List<GitRepositoryService.IndexEntry> readIndex()` | Liest die Index-Datei (Version 2 oder 3; Erweiterungen werden übersprungen). | – | Einträge (leer, falls kein Index existiert) | `IOException`: bei Lese-/Formatfehlern oder ungültiger Prüfsumme |
| `void writeIndex(List<GitRepositoryService.IndexEntry> entries)` | Schreibt die Index-Datei (Version 2, ohne Erweiterungen) atomar; Einträge werden nach Pfad-Bytes sortiert. | `entries`: Einträge | – | `IOException`: bei Schreibfehlern |
| `void stage(List<String> paths)` | Übernimmt Pfade des Arbeitsbaums in den Index (`git add`); fehlende Dateien werden aus dem Index entfernt (`git add -A`-Semantik für die angegebenen Pfade). Verzeichnisse werden rekursiv erfasst (`.git` ausgenommen). | `paths`: Pfade relativ zum Arbeitsbaum (leer = gesamter Arbeitsbaum) | – | `IOException`: bei Lese-/Schreibfehlern |
| `String writeTreeFromIndex()` | Erzeugt aus dem Index (Stufe 0) rekursiv alle Baum-Objekte (`git write-tree`). | – | ID des Wurzelbaums | `IOException`: bei Fehlern |
| `String commit(String message, GitRepositoryService.PersonIdent author, GitRepositoryService.PersonIdent committer)` | Committet den aktuellen Index auf den aktuellen Branch (bzw. abgelösten HEAD). | `message`: Nachricht<br>`author`: Autor<br>`committer`: Committer | Commit-ID | `IOException`: bei Fehlern |
| `void checkout(String rev)` | Checkt eine Revision aus: Arbeitsbaum und Index werden auf den Zielbaum gesetzt, im alten Index verfolgte, im Ziel fehlende Dateien gelöscht. Branch-Namen setzen HEAD symbolisch, IDs lösen HEAD ab. Lokale, nicht committete Änderungen an verfolgten Dateien werden überschrieben. | `rev`: Branch-Name oder Commit-ID | – | `IOException`: bei Fehlern oder unbekannter Revision |
| `List<GitRepositoryService.TreeChange> diffTrees(String oldTree, String newTree)` | Rekursiver Baumvergleich (`git diff-tree -r`); `null` steht für den leeren Baum. | `oldTree`: alte Baum-ID oder `null`<br>`newTree`: neue Baum-ID oder `null` | Änderungen sortiert nach Pfad | `IOException`: bei Lesefehlern |
| `String diffBlobs(String oldBlob, String newBlob)` | Unified-Diff zweier Blobs (`null` = leer). | `oldBlob`: alte Blob-ID oder `null`<br>`newBlob`: neue Blob-ID oder `null` | Unified-Diff-Hunks | `IOException`: bei Lesefehlern |
| `Optional<String> mergeBase(String a, String b)` | Bestimmt die beste gemeinsame Vorfahren-Commit-ID (Merge-Basis). | `a`: Commit-ID<br>`b`: Commit-ID | Merge-Basis oder leer bei unverbundener Historie | `IOException`: bei Lesefehlern |
| `GitRepositoryService.MergeOutcome mergeTrees(String baseTree, String oursTree, String theirsTree)` | 3-Wege-Merge dreier Bäume auf Dateiebene mit diff3 für beidseitig geänderte Text-Blobs. | `baseTree`: Basis-Baum (`null` = leer)<br>`oursTree`: eigener Baum<br>`theirsTree`: fremder Baum | zusammengeführter Baum und Konfliktpfade | `IOException`: bei Fehlern |
| `GitRepositoryService.MergeOutcome merge(String rev, String message, GitRepositoryService.PersonIdent author, GitRepositoryService.PersonIdent committer)` | Führt `rev` in den aktuellen HEAD zusammen: Fast-Forward, falls möglich, sonst 3-Wege-Merge mit Merge-Commit (zwei Eltern). Bei Konflikten wird nichts committet; Arbeitsbaum und Index bleiben unverändert und das Ergebnis enthält die Konfliktpfade. | `rev`: zu mergende Revision<br>`message`: Merge-Nachricht<br>`author`: Autor<br>`committer`: Committer | Merge-Ergebnis (bei Erfolg ist HEAD aktualisiert und ausgecheckt) | `IOException`: bei Fehlern |

## `GitRepositoryService.ChangeType`

```text
static final enum GitRepositoryService.ChangeType
```

Art einer Baum-Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Pfad neu. |
| `DELETED` | Pfad entfernt. |
| `MODIFIED` | Inhalt oder Modus geändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitRepositoryService.ChangeType[] values()` | – | – | – | – |
| `static GitRepositoryService.ChangeType valueOf(String name)` | – | `name` | – | – |

## `GitRepositoryService.CommitInfo`

```text
static final record GitRepositoryService.CommitInfo
```

Dekodierter Commit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Commit-ID |
| `tree` | `String` | Baum-ID |
| `parents` | `List<String>` | Eltern-IDs |
| `author` | `GitRepositoryService.PersonIdent` | Autor |
| `committer` | `GitRepositoryService.PersonIdent` | Committer |
| `message` | `String` | Nachricht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommitInfo(String id, String tree, List<String> parents, GitRepositoryService.PersonIdent author, GitRepositoryService.PersonIdent committer, String message)` | – | `id`<br>`tree`<br>`parents`<br>`author`<br>`committer`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String tree()` | – | – | – | – |
| `List<String> parents()` | – | – | – | – |
| `GitRepositoryService.PersonIdent author()` | – | – | – | – |
| `GitRepositoryService.PersonIdent committer()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `GitRepositoryService.GitObject`

```text
static final record GitRepositoryService.GitObject
```

Ein dekodiertes Git-Objekt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `GitRepositoryService.ObjectType` | Objekttyp |
| `data` | `byte[]` | Rohinhalt ohne Kopf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GitObject(GitRepositoryService.ObjectType type, byte[] data)` | – | `type`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitRepositoryService.ObjectType type()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `GitRepositoryService.HashAlgorithm`

```text
static final enum GitRepositoryService.HashAlgorithm
```

Hash-Algorithmus des Objektformats.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHA1` | Klassisches SHA-1-Objektformat (20 Byte). |
| `SHA256` | SHA-256-Objektformat (32 Byte, `extensions.objectFormat = sha256`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitRepositoryService.HashAlgorithm[] values()` | – | – | – | – |
| `static GitRepositoryService.HashAlgorithm valueOf(String name)` | – | `name` | – | – |
| `int length()` | Liefert die Hash-Länge in Byte. | – | Länge in Byte | – |
| `MessageDigest newDigest()` | Erzeugt einen neuen Message-Digest dieses Algorithmus. | – | Digest | – |

## `GitRepositoryService.IndexEntry`

```text
static final record GitRepositoryService.IndexEntry
```

Ein Eintrag der Index-Datei (`.git/index`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Pfad relativ zum Arbeitsbaum (mit `/`) |
| `mode` | `int` | Dateimodus |
| `id` | `String` | hexadezimale Blob-ID |
| `stage` | `int` | Merge-Stufe (0 = normal) |
| `ctimeSec` | `int` | ctime Sekunden |
| `ctimeNano` | `int` | ctime Nanosekunden |
| `mtimeSec` | `int` | mtime Sekunden |
| `mtimeNano` | `int` | mtime Nanosekunden |
| `dev` | `int` | Gerätenummer (32 Bit) |
| `ino` | `int` | Inode (32 Bit) |
| `uid` | `int` | Benutzer-ID |
| `gid` | `int` | Gruppen-ID |
| `size` | `int` | Dateigröße (32 Bit) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IndexEntry(String path, int mode, String id, int stage, int ctimeSec, int ctimeNano, int mtimeSec, int mtimeNano, int dev, int ino, int uid, int gid, int size)` | – | `path`<br>`mode`<br>`id`<br>`stage`<br>`ctimeSec`<br>`ctimeNano`<br>`mtimeSec`<br>`mtimeNano`<br>`dev`<br>`ino`<br>`uid`<br>`gid`<br>`size` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int mode()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `int stage()` | – | – | – | – |
| `int ctimeSec()` | – | – | – | – |
| `int ctimeNano()` | – | – | – | – |
| `int mtimeSec()` | – | – | – | – |
| `int mtimeNano()` | – | – | – | – |
| `int dev()` | – | – | – | – |
| `int ino()` | – | – | – | – |
| `int uid()` | – | – | – | – |
| `int gid()` | – | – | – | – |
| `int size()` | – | – | – | – |

## `GitRepositoryService.MergeOutcome`

```text
static final record GitRepositoryService.MergeOutcome
```

Ergebnis eines 3-Wege-Baum-Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `treeId` | `String` | ID des zusammengeführten Baums (Konfliktdateien mit Markern) |
| `conflicts` | `List<String>` | Pfade mit Konflikten (sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MergeOutcome(String treeId, List<String> conflicts)` | Kopiert die Konfliktliste unveränderlich. | `treeId`<br>`conflicts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean clean()` | Prüft, ob der Merge konfliktfrei ist. | – | `true` ohne Konflikte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String treeId()` | – | – | – | – |
| `List<String> conflicts()` | – | – | – | – |

## `GitRepositoryService.ObjectType`

```text
static final enum GitRepositoryService.ObjectType
```

Git-Objekttyp mit Pack-Typcode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMMIT` | Commit-Objekt. |
| `TREE` | Baum-Objekt. |
| `BLOB` | Blob-Objekt. |
| `TAG` | Annotiertes Tag. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitRepositoryService.ObjectType[] values()` | – | – | – | – |
| `static GitRepositoryService.ObjectType valueOf(String name)` | – | `name` | – | – |
| `String label()` | Liefert den Typnamen im Objektkopf. | – | z. B. `"blob"` | – |

## `GitRepositoryService.PersonIdent`

```text
static final record GitRepositoryService.PersonIdent
```

Autor-/Committer-Identität mit Zeitstempel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `email` | `String` | E-Mail |
| `epochSeconds` | `long` | Sekunden seit 1970 |
| `tzOffsetMinutes` | `int` | Zeitzonen-Versatz in Minuten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersonIdent(String name, String email, long epochSeconds, int tzOffsetMinutes)` | – | `name`<br>`email`<br>`epochSeconds`<br>`tzOffsetMinutes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Formatiert die Identität wie im Commit-Objekt. | – | z. B. `"Ann <a@b> 1700000000 +0100"` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String email()` | – | – | – | – |
| `long epochSeconds()` | – | – | – | – |
| `int tzOffsetMinutes()` | – | – | – | – |

## `GitRepositoryService.TreeChange`

```text
static final record GitRepositoryService.TreeChange
```

Eine Änderung zwischen zwei Bäumen (rekursiv, nur Blätter).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `GitRepositoryService.ChangeType` | Änderungsart |
| `path` | `String` | Pfad |
| `oldMode` | `int` | alter Modus (0 falls neu) |
| `newMode` | `int` | neuer Modus (0 falls entfernt) |
| `oldId` | `String` | alte ID (`null` falls neu) |
| `newId` | `String` | neue ID (`null` falls entfernt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TreeChange(GitRepositoryService.ChangeType type, String path, int oldMode, int newMode, String oldId, String newId)` | – | `type`<br>`path`<br>`oldMode`<br>`newMode`<br>`oldId`<br>`newId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GitRepositoryService.ChangeType type()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `int oldMode()` | – | – | – | – |
| `int newMode()` | – | – | – | – |
| `String oldId()` | – | – | – | – |
| `String newId()` | – | – | – | – |

## `GitRepositoryService.TreeEntry`

```text
static final record GitRepositoryService.TreeEntry
```

Ein Eintrag eines Baum-Objekts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `int` | Dateimodus (z. B. `MODE_FILE`) |
| `name` | `String` | Name ohne Pfad |
| `id` | `String` | hexadezimale Objekt-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TreeEntry(int mode, String name, String id)` | – | `mode`<br>`name`<br>`id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isTree()` | Prüft, ob der Eintrag einen Unterbaum bezeichnet. | – | `true` für Bäume | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int mode()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String id()` | – | – | – | – |

## `GitReviewNotes`

```text
final class GitReviewNotes
```

Lokale Review-Datenbank (`#1337`) als Notes-Ref `{@value #NOTES_REF}`: Review-Threads hängen an Commit-IDs und speichern Zeilenbereiche. Der Arbeitsbaum und `.vjava`-Dateien bleiben unberührt. Das Layout ist ein flacher Notes-Baum (Name = Commit-ID, Inhalt = Blob), also kompatibel zu `git notes`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NOTES_REF` | `String` | `"refs/notes/kagreview"` | Ref, in dem die Review-Threads liegen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GitReviewNotes(GitRepositoryService svc, GitRepositoryService.PersonIdent ident)` | Erstellt den Zugriff auf die Review-Notizen. | `svc`: Repository-Dienst<br>`ident`: Autor und Committer der Notes-Commits | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GitReviewNotes.ReviewThread> threadsFor(String commitId)` | Liefert alle Threads, die an einem Commit verankert sind. | `commitId`: Commit-ID | Threads in Speicherreihenfolge; leer, wenn keine vorhanden sind | `IOException`: bei Lesefehlern |
| `void addThread(String commitId, GitReviewNotes.ReviewThread thread)` | Hängt einen Thread an einen Commit und aktualisiert den Notes-Ref. | `commitId`: Commit-ID<br>`thread`: neuer Thread | – | `IOException`: bei Schreibfehlern |

## `GitReviewNotes.ReviewThread`

```text
static final record GitReviewNotes.ReviewThread
```

Ein Review-Thread an einem Zeilenbereich eines Pfads.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Pfad relativ zum Repository-Wurzelverzeichnis |
| `fromLine` | `int` | erste Zeile (1-basiert) |
| `toLine` | `int` | letzte Zeile (1-basiert, nicht kleiner als `fromLine`) |
| `resolved` | `boolean` | true, wenn der Thread als erledigt markiert ist |
| `text` | `String` | Kommentartext ohne Tabulatoren und Zeilenumbrüche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReviewThread(String path, int fromLine, int toLine, boolean resolved, String text)` | Prüft die Eingaben. | `path`<br>`fromLine`<br>`toLine`<br>`resolved`<br>`text` | `IllegalArgumentException`: bei leerem Pfad, ungültigem Zeilenbereich oder Steuerzeichen im Text |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int fromLine()` | – | – | – | – |
| `int toLine()` | – | – | – | – |
| `boolean resolved()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `GitStagingGuard`

```text
final class GitStagingGuard
```

Wächter gegen unerwünschtes Stagen (`#1304`): erkennt Build-Ausgaben, `.trash/`-Inhalte und ungetrackte Binärdateien über 50 MB und bietet den Eintrag in `.gitignore` an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LARGE_FILE_BYTES` | `long` | `52428800` | Schwelle für große Binärdateien in Byte (50 MB). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GitStagingGuard.Finding> check(Path workTree, List<String> relativePaths)` | Prüft Pfade vor dem Stagen. Der Aufrufer übergibt nur ungetrackte Pfade. | `workTree`: Arbeitsbaum-Wurzel<br>`relativePaths`: zu stagende Pfade relativ zur Wurzel | Warnungen; leer, wenn nichts zu beanstanden ist | `IOException`: bei Lesefehlern |
| `static void addGitignoreEntry(Path workTree, String entry)` | Ergänzt den Eintrag am Ende von `.gitignore`, sofern er dort noch nicht steht. | `workTree`: Arbeitsbaum-Wurzel<br>`entry`: Muster, z. B. `build/` | – | `IOException`: bei Schreibfehlern |

## `GitStagingGuard.Finding`

```text
static final record GitStagingGuard.Finding
```

Eine Warnung zu einem Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Pfad relativ zum Arbeitsbaum |
| `reason` | `GitStagingGuard.Reason` | Grund der Warnung |
| `sizeBytes` | `long` | Dateigröße in Byte (0 bei nicht vorhandenen Dateien) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String path, GitStagingGuard.Reason reason, long sizeBytes)` | – | `path`<br>`reason`<br>`sizeBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String gitignoreEntry()` | Liefert die Zeile, die der Ein-Klick-Eintrag in `.gitignore` ergänzt. | – | Muster für `.gitignore` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `GitStagingGuard.Reason reason()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |

## `GitStagingGuard.Reason`

```text
static final enum GitStagingGuard.Reason
```

Grund für eine Warnung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BUILD_OUTPUT` | Pfad liegt unter `build/`. |
| `TRASH_DIRECTORY` | Pfad liegt unter `.trash/`. |
| `LARGE_BINARY` | Ungetrackte Binärdatei über `LARGE_FILE_BYTES`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitStagingGuard.Reason[] values()` | – | – | – | – |
| `static GitStagingGuard.Reason valueOf(String name)` | – | `name` | – | – |

## `GitSyntaxHighlighter`

```text
final class GitSyntaxHighlighter
```

Leichtgewichtiges, zustandsbehaftetes Syntax-Highlighting für den Git-Diff-Viewer (`#1237`): Schlüsselwörter, Zeichenketten, Kommentare (auch mehrzeilig) und Zahlen für Java/vJava-artige Quelltexte und JSON. Die Token-Bereiche beziehen sich auf den Anzeigetext der Zeile ohne Zeilenende.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<List<GitSyntaxHighlighter.Token>> highlight(List<String> lines, GitSyntaxHighlighter.Language language)` | Hebt eine Zeilenfolge hervor; der Blockkommentar-Zustand wird über Zeilengrenzen getragen. | `lines`: Zeilen (mit oder ohne Zeilenende)<br>`language`: Sprache | je Zeile die Token (ohne einfachen Text) | – |

## `GitSyntaxHighlighter.Language`

```text
static final enum GitSyntaxHighlighter.Language
```

Unterstützte Sprachen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JAVA` | Java, vJava, GLSL und ähnliche C-artige Syntax. |
| `JSON` | JSON. |
| `PLAIN` | Kein Highlighting. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitSyntaxHighlighter.Language[] values()` | – | – | – | – |
| `static GitSyntaxHighlighter.Language valueOf(String name)` | – | `name` | – | – |
| `static GitSyntaxHighlighter.Language forPath(String path)` | Wählt die Sprache anhand der Dateiendung. | `path`: Dateipfad | passende Sprache | – |

## `GitSyntaxHighlighter.Token`

```text
static final record GitSyntaxHighlighter.Token
```

Ein hervorgehobener Bereich `[start, end)` einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | erstes Zeichen |
| `end` | `int` | exklusives Ende |
| `type` | `GitSyntaxHighlighter.TokenType` | Token-Klasse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(int start, int end, GitSyntaxHighlighter.TokenType type)` | – | `start`<br>`end`<br>`type` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `GitSyntaxHighlighter.TokenType type()` | – | – | – | – |

## `GitSyntaxHighlighter.TokenType`

```text
static final enum GitSyntaxHighlighter.TokenType
```

Token-Klassen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYWORD` | Schlüsselwort. |
| `STRING` | Zeichenkette oder Zeichenliteral. |
| `COMMENT` | Kommentar. |
| `NUMBER` | Zahlenliteral. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GitSyntaxHighlighter.TokenType[] values()` | – | – | – | – |
| `static GitSyntaxHighlighter.TokenType valueOf(String name)` | – | `name` | – | – |
