# Package `de.swfdtf.git` — AGENT_CONTEXT

## Zweck des Pakets
Nicht-interaktive Git-CLI-Steuerung für das KAGAYAKI-Projekt und Studio-Automatisierung mit erzwungener Commit-Nachrichten-Policy (`<type>(<module>): <summary>`), Timeout-Überwachung und deadlock-freiem Auslesen von `stdout`/`stderr`; seit P0-Welle 23 (`#1226`) zusätzlich ein nativer Pure-Java-Git-Kern (`GitRepositoryService`, `GitLineDiff`) ohne `git`-CLI und ohne JGit.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (nutzt ausschließlich Java Standard Library; `GitController` ruft die System-`git`-CLI über `ProcessBuilder` auf, `GitRepositoryService` arbeitet rein in Java mit `java.util.zip` und `java.security.MessageDigest`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `GitController` | `final class` | Kapselt `git init`, `status`, `add`, policy-konformes `commit`, `push` und `log` für ein Ziel-Repository mit konfigurierbarem Timeout (`DEFAULT_TIMEOUT = 30s`). |
| `GitController.CommandResult` | `record` | Unveränderliches Ergebnis einer Git-CLI-Ausführung mit `exitCode`, `stdout`, `stderr` und `success`-Flag. |
| `GitRepositoryService` (+ `HashAlgorithm`, `ObjectType`, `GitObject`, `TreeEntry`, `IndexEntry`, `PersonIdent`, `CommitInfo`, `ChangeType`, `TreeChange`, `MergeOutcome`) | `final class` / `enum`s / `record`s | P0-Welle 23 (`#1226`): Pure-Java-Git-Kern: Repository-Erkennung (`.git`-Verzeichnis/-Datei), SHA-1/SHA-256-Objektformat, lose Objekte + Pack-Dateien (Index v2, `OFS_DELTA`/`REF_DELTA`), lose/gepackte Refs, Index DIRC v2/v3 lesen bzw. v2 schreiben, `stage`, `writeTreeFromIndex`, `commit`, `checkout`, `diffTrees`/`diffBlobs`, `mergeBase`, `mergeTrees` (3-Wege), `merge` (Fast-Forward oder Merge-Commit). Beleg: `GitRepositoryServiceTest` (Gegenprobe mit git-CLI). |
| `GitLineDiff` (+ `Edit`, `MergeText`) | `final class` / `record`s | P0-Welle 23 (`#1226`): Myers-Zeilendiff (`diff`, `unified`), diff3-Drei-Wege-Merge mit Konfliktmarkern, bytegenaues `splitLines`/`join` (ISO-8859-1). |
| `GitBlobs` | package-private `final class` | P1-Welle 56: gemeinsamer Leser für Dateiinhalte aus Arbeitsbaum, Index und Commits (`inWorkTree`, `inIndex`, `atRevision`) mit Pfadprüfung `checkPath` (keine absoluten Pfade, kein `..`, kein `.git`). |
| `GitMergeConflictEditor` (+ `Chunk`, `Resolution`) | `final class` / `record` / `enum` | P1-Welle 56 (`#1236`): Modell des 3-Wege-Merge-Konflikt-Editors: Ours/Base/Theirs-Spalten, Resultat-Pane, `acceptLeft`/`acceptRight`/`acceptBoth`, `remainingConflicts`, `fromVersions`/`fromRevisions`/`fromMarkers` (Standard- und diff3-Marker), `stageResolved` (schreibt und stagt, ersetzt Konfliktstufen 1–3). Beleg: `GitMergeConflictEditorTest`. |
| `GitDiffViewer` (+ `Source`, `SourceKind`, `RowKind`, `Range`, `DiffRow`, `Item`, `ItemKind`, `UnifiedKind`, `UnifiedLine`, `DiffModel`) | `final class` / `record`s / `enum`s | P1-Welle 56 (`#1237`): Side-by-Side- und Unified-Diff für Arbeitsbaum, Index und Commits; Wort-Highlighting innerhalb von Zeilen, einklappbare Kontextblöcke (`CONTEXT_LINES = 3`), asynchron per `compareAsync(Executor, …)`; Myers nach Abschneiden von Präfix/Suffix. Beleg: `GitDiffViewerTest`. |
| `GitSyntaxHighlighter` (+ `Language`, `TokenType`, `Token`) | `final class` / `enum`s / `record` | P1-Welle 56 (`#1237`): zustandsbehaftetes Token-Highlighting (Schlüsselwörter, Strings, Kommentare inkl. Blockkommentare, Zahlen) für Java/vJava/GLSL und JSON. |
| `GitHunkStager` (+ `Area`, `LineKind`, `HunkLine`, `Hunk`) | `final class` / `enum`s / `record`s | P1-Welle 56 (`#1238`): Hunk- und Zeilen-Staging direkt im Index (`stageHunk`/`stageLines`, `unstageHunk`/`unstageLines`, `discardHunk`/`discardLines`); Hunks aus `unstagedHunks`/`stagedHunks`, veraltete Hunks werden per Hash abgelehnt. Beleg: `GitHunkStagerTest`. |
| `CommitMessageValidator` | `final class` | Conventional-Commits-Prüfung mit Bereichsvorschlägen aus geänderten Pfaden (`#1395`). |
| `GitBisector` (+ `Result`)` | `final class` / `record` | Binäre Suche nach dem ersten fehlerhaften Commit einer linearen Historie (`#1368`). |
| `GitBlame` (+ `BlameLine`)` | `final class` / `record` | Zeilenweise Herkunft einer Datei entlang der First-Parent-Kette, auch asynchron (`#1272`). |
| `GitBranchComparison` (+ `Divergence`, `MergePreview`)` | `final class` / `record`s | Ahead/Behind und rein lesender Trockenlauf-Merge (`#1277`). |
| `GitGraphLayout` (+ `Commit`, `Row`)` | `final class` / `record`s | Topologische Reihenfolge und Spurzuordnung des Commit-Graphen (`#1273`). |
| `GitReviewNotes` (+ `ReviewThread`)` | `final class` / `record` | Review-Threads im Notes-Ref `refs/notes/kagreview` (`#1337`). |
| `GitStagingGuard` (+ `Reason`, `Finding`)` | `final class` / `enum` / `record` | Wächter gegen Stagen von Build-Ausgaben, `.trash/` und großen Binärdateien (`#1304`). |

## Öffentliche API-Signaturen

### `GitController` & `GitController.CommandResult`
```java
public final class GitController
public static final Set<String> ALLOWED_COMMIT_TYPES = Set.of(
        "feat", "fix", "arch", "render", "parser", "audio", "ui", "docs", "test", "build"
)
public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30)

public record CommandResult(int exitCode, String stdout, String stderr, boolean success)

public GitController(Path repoRoot)
public GitController(Path repoRoot, Duration commandTimeout)
public Path getRepoRoot()
public boolean isGitRepository()
public CommandResult init()
public CommandResult status()
public CommandResult add(List<Path> files)
public CommandResult commit(String type, String module, String summary, List<String> bulletPoints)
public static String formatCommitMessage(String type, String module, String summary, List<String> bulletPoints)
public CommandResult push(String remote, String branch)
public CommandResult log(int limit)
```

### P0-Welle 23: `GitRepositoryService`, `GitLineDiff` (#1226)
```java
public final class GitRepositoryService {     // MODE_FILE/MODE_EXECUTABLE/MODE_SYMLINK/MODE_TREE/MODE_GITLINK
    public enum HashAlgorithm { SHA1, SHA256; int length(); MessageDigest newDigest() }
    public enum ObjectType { COMMIT, TREE, BLOB, TAG; String label() }
    public enum ChangeType { ADDED, DELETED, MODIFIED }
    public record GitObject(ObjectType type, byte[] data)
    public record TreeEntry(int mode, String name, String id) { boolean isTree() }
    public record IndexEntry(String path, int mode, String id, int stage, int ctimeSec, int ctimeNano, int mtimeSec,
                             int mtimeNano, int dev, int ino, int uid, int gid, int size)
    public record PersonIdent(String name, String email, long epochSeconds, int tzOffsetMinutes) { String format() }
    public record CommitInfo(String id, String tree, List<String> parents, PersonIdent author, PersonIdent committer,
                             String message)
    public record TreeChange(ChangeType type, String path, int oldMode, int newMode, String oldId, String newId)
    public record MergeOutcome(String treeId, List<String> conflicts) { boolean clean() }
    public static GitRepositoryService open(Path workTree, Path gitDir)
    public static Optional<GitRepositoryService> discover(Path start)
    public static GitRepositoryService init(Path workTree, HashAlgorithm algorithm)
    public Path workTree(); Path gitDir(); HashAlgorithm hashAlgorithm()
    public String hashObject(ObjectType type, byte[] data); String writeObject(ObjectType type, byte[] data)
    public boolean hasObject(String id); GitObject readObject(String id)
    public List<TreeEntry> readTree(String id); String writeTree(List<TreeEntry> entries); byte[] encodeTree(...)
    public CommitInfo readCommit(String id)
    public String writeCommit(String tree, List<String> parents, PersonIdent author, PersonIdent committer, String msg)
    public Optional<String> resolve(String rev); Optional<String> currentBranch(); void updateRef(String ref, String id)
    public List<IndexEntry> readIndex(); void writeIndex(List<IndexEntry> entries); void stage(List<String> paths)
    public String writeTreeFromIndex(); String commit(String message, PersonIdent author, PersonIdent committer)
    public void checkout(String rev)
    public List<TreeChange> diffTrees(String oldTree, String newTree); String diffBlobs(String oldBlob, String newBlob)
    public Optional<String> mergeBase(String a, String b)
    public MergeOutcome mergeTrees(String baseTree, String oursTree, String theirsTree)
    public MergeOutcome merge(String rev, String message, PersonIdent author, PersonIdent committer)
}
public final class GitLineDiff {                                   // OURS_LABEL = "ours", THEIRS_LABEL = "theirs"
    public record Edit(int aStart, int aEnd, int bStart, int bEnd)
    public record MergeText(List<String> lines, int conflicts) { byte[] toBytes() }
    public static List<String> splitLines(byte[] data); static byte[] join(List<String> lines)
    public static List<Edit> diff(List<String> a, List<String> b); static String unified(List<String> a, List<String> b)
    public static MergeText merge3(List<String> base, List<String> ours, List<String> theirs)
    public static MergeText merge3(List<String> base, List<String> ours, List<String> theirs, String oursLabel,
                                   String theirsLabel)
}
```
- Nicht unterstützt: Index v4, Sparse-Index, Linked-Worktrees (`commondir`), Alternates, Pack-Schreiben, Hooks,
  Rename-Erkennung; `checkout` überschreibt lokale Änderungen verfolgter Dateien.

### P1-Welle 56: Git-Panel (#1236, #1237, #1238)
```java
public final class GitMergeConflictEditor {
    public enum Resolution { UNRESOLVED, OURS, THEIRS, BOTH }
    public record Chunk(List<String> base, List<String> ours, List<String> theirs, List<String> merged, boolean conflict)
    public static GitMergeConflictEditor fromVersions(List<String> base, List<String> ours, List<String> theirs)
    public static GitMergeConflictEditor fromRevisions(GitRepositoryService svc, String base, String ours, String theirs, String path)
    public static GitMergeConflictEditor fromMarkers(byte[] data)
    public List<Chunk> chunks(); List<Integer> conflictIndices(); Resolution resolution(int i)
    public void acceptLeft(int i); void acceptRight(int i); void acceptBoth(int i); void reopen(int i)
    public int remainingConflicts(); int totalConflicts()
    public List<String> oursLines(); List<String> baseLines(); List<String> theirsLines(); List<String> resultLines()
    public byte[] resultBytes(); void stageResolved(GitRepositoryService svc, String path)
    public static boolean hasMarkers(GitRepositoryService svc, String path)
}
public final class GitDiffViewer {                      // CONTEXT_LINES = 3
    public record Source(SourceKind kind, String rev) { static Source workTree(); static Source index(); static Source revision(String rev) }
    public record DiffRow(RowKind kind, int oldNo, int newNo, String oldText, String newText, List<Range> oldChanges, List<Range> newChanges)
    public GitDiffViewer(GitRepositoryService svc)
    public DiffModel compare(Source oldSource, Source newSource, String path)
    public CompletableFuture<DiffModel> compareAsync(Executor executor, Source oldSource, Source newSource, String path)
    public static DiffModel compareLines(List<String> oldLines, List<String> newLines, GitSyntaxHighlighter.Language language)
    // DiffModel: rows(), changedRows(), collapsibleBlocks(), toggle(i), setAllExpanded(b), visibleItems(), unifiedLines(), oldTokens(), newTokens()
}
public final class GitSyntaxHighlighter { public static List<List<Token>> highlight(List<String> lines, Language language) }
public final class GitHunkStager {
    public GitHunkStager(GitRepositoryService svc)
    public List<Hunk> unstagedHunks(String path); List<Hunk> stagedHunks(String path)
    public void stageHunk(Hunk h); void stageLines(Hunk h, Set<Integer> ordinals)
    public void unstageHunk(Hunk h); void unstageLines(Hunk h, Set<Integer> ordinals)
    public void discardHunk(Hunk h); void discardLines(Hunk h, Set<Integer> ordinals)
}
```
- Stand: reine Modell-/Logikschicht mit Tests; ein Studio-Widget (dreispaltiger Editor, Diff-Ansicht, Hunk-Buttons) ist noch nicht ins `StudioWindowController`-Layout eingebaut.

## Kapitel 2 (Paket git, Ziele #1272, #1273, #1277, #1304, #1337, #1368, #1395)

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `GitBisector` (+ `Result`) | `final class` / `record` | `#1368`: binäre Suche nach dem ersten fehlerhaften Commit einer linearen Historie (16 Commits: höchstens 4 Prüfungen); `firstParentHistory` liefert die Kette. |
| `GitBranchComparison` (+ `Divergence`, `MergePreview`) | `final class` / `record`s | `#1277`: Ahead/Behind-Zahlen und Trockenlauf-Merge, rein lesend; Konfliktentscheidung wie `mergeTrees`, ohne Objekt- oder Ref-Schreiben. |
| `GitReviewNotes` (+ `ReviewThread`) | `final class` / `record` | `#1337`: Review-Threads als flacher Notes-Baum unter `refs/notes/kagreview`, verankert an Commit-IDs und Zeilenbereichen. |
| `GitStagingGuard` (+ `Reason`, `Finding`) | `final class` / `enum` / `record` | `#1304`: Warnung vor `build/`, `.trash/` und ungetrackten Binärdateien über 50 MB; `addGitignoreEntry` als Ein-Klick-Option. |
| `CommitMessageValidator` | `final class` | `#1395`: Prüfung der Kopfzeile `typ(bereich): kurzbeschreibung` und Bereichsvorschläge aus Verzeichnissen. |
| `GitBlame` (+ `BlameLine`) | `final class` / `record` | `#1272`: zeilenweise Herkunft über die First-Parent-Kette, synchron und asynchron (`blameAsync`). |
| `GitGraphLayout` (+ `Commit`, `Row`) | `final class` / `record`s | `#1273`: topologische Reihenfolge (Kinder vor Eltern) und Spurzuordnung, ohne Zeichnung. |
