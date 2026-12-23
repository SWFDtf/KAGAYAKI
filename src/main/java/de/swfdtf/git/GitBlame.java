package de.swfdtf.git;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

/**
 * Zeilenweise Herkunft einer Datei ({@code #1272}, Berechnungskern des Blame-Gutters). Jede Zeile wird dem
 * ältesten Commit der First-Parent-Kette zugeordnet, der sie eingeführt hat.
 */
public final class GitBlame {

    private GitBlame() {
    }

    /**
     * Herkunft einer Zeile.
     *
     * @param lineNo      Zeilennummer (1-basiert)
     * @param commitId    Commit, der die Zeile eingeführt hat
     * @param author      Autorname dieses Commits
     * @param epochSeconds Autorzeitpunkt in Sekunden
     * @param text        Zeileninhalt ohne Zeilenende
     */
    public record BlameLine(int lineNo, String commitId, String author, long epochSeconds, String text) {
    }

    /**
     * Berechnet die Herkunft aller Zeilen einer Datei am Spitzen-Commit.
     *
     * @param svc       Repository-Dienst
     * @param tipCommit Commit, an dem die Datei betrachtet wird
     * @param path      Pfad relativ zur Wurzel
     * @return Herkunft je Zeile; leer, wenn die Datei am Spitzen-Commit fehlt
     * @throws IOException bei Lesefehlern
     */
    public static List<BlameLine> blame(GitRepositoryService svc, String tipCommit, String path) throws IOException {
        List<String> lines = fileLines(svc, tipCommit, path);
        if (lines == null) {
            return List.of();
        }
        int n = lines.size();
        String[] origin = new String[n];
        int[] map = new int[n];
        for (int k = 0; k < n; k++) {
            map[k] = k;
        }
        String commit = tipCommit;
        List<String> current = lines;
        while (true) {
            String parent = firstParent(svc, commit);
            List<String> parentLines = parent == null ? null : fileLines(svc, parent, path);
            if (parentLines == null) {
                for (int k = 0; k < n; k++) {
                    if (map[k] >= 0) {
                        origin[k] = commit;
                        map[k] = -1;
                    }
                }
                break;
            }
            int[] toParent = unchangedMap(GitLineDiff.diff(parentLines, current), current.size(), parentLines.size());
            boolean open = false;
            for (int k = 0; k < n; k++) {
                if (map[k] < 0) {
                    continue;
                }
                int pIdx = toParent[map[k]];
                if (pIdx < 0) {
                    origin[k] = commit;
                    map[k] = -1;
                } else {
                    map[k] = pIdx;
                    open = true;
                }
            }
            if (!open) {
                break;
            }
            current = parentLines;
            commit = parent;
        }
        Map<String, GitRepositoryService.CommitInfo> infos = new HashMap<>();
        List<BlameLine> out = new ArrayList<>(n);
        for (int k = 0; k < n; k++) {
            String id = origin[k] == null ? tipCommit : origin[k];
            GitRepositoryService.CommitInfo info = infos.computeIfAbsent(id, i -> {
                try {
                    return svc.readCommit(i);
                } catch (IOException e) {
                    throw new CompletionException(e);
                }
            });
            out.add(new BlameLine(k + 1, id, info.author().name(), info.author().epochSeconds(),
                    stripEol(lines.get(k))));
        }
        return out;
    }

    /**
     * Wie {@link #blame}, aber asynchron auf dem übergebenen Executor.
     *
     * @param executor  Ausführungsort
     * @param svc       Repository-Dienst
     * @param tipCommit Commit der Betrachtung
     * @param path      Pfad relativ zur Wurzel
     * @return Zukunft mit der Herkunft je Zeile
     */
    public static CompletableFuture<List<BlameLine>> blameAsync(Executor executor, GitRepositoryService svc,
                                                                String tipCommit, String path) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return blame(svc, tipCommit, path);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, executor);
    }

    /**
     * Ordnet jeder Zeile der neuen Version ihre Position in der alten Version zu oder {@code -1}, wenn sie
     * geändert wurde.
     */
    private static int[] unchangedMap(List<GitLineDiff.Edit> edits, int nNew, int nOld) {
        int[] map = new int[nNew];
        int oldIdx = 0;
        int newIdx = 0;
        for (GitLineDiff.Edit e : edits) {
            while (newIdx < e.bStart()) {
                map[newIdx++] = oldIdx++;
            }
            for (; newIdx < e.bEnd(); newIdx++) {
                map[newIdx] = -1;
            }
            oldIdx = e.aEnd();
        }
        while (newIdx < nNew) {
            map[newIdx++] = oldIdx++;
        }
        return map;
    }

    private static String firstParent(GitRepositoryService svc, String commit) throws IOException {
        List<String> parents = svc.readCommit(commit).parents();
        return parents.isEmpty() ? null : parents.get(0);
    }

    private static List<String> fileLines(GitRepositoryService svc, String commit, String path) throws IOException {
        String[] parts = path.split("/");
        String tree = svc.readCommit(commit).tree();
        for (int i = 0; i < parts.length - 1; i++) {
            tree = childId(svc, tree, parts[i], true);
            if (tree == null) {
                return null;
            }
        }
        String blob = childId(svc, tree, parts[parts.length - 1], false);
        if (blob == null) {
            return null;
        }
        return GitLineDiff.splitLines(svc.readObject(blob).data());
    }

    private static String childId(GitRepositoryService svc, String treeId, String name, boolean directory)
            throws IOException {
        for (GitRepositoryService.TreeEntry e : svc.readTree(treeId)) {
            if (e.name().equals(name) && e.isTree() == directory) {
                return e.id();
            }
        }
        return null;
    }

    private static String stripEol(String line) {
        String s = line;
        if (s.endsWith("\n")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.endsWith("\r")) {
            s = s.substring(0, s.length() - 1);
        }
        return new String(s.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }
}
