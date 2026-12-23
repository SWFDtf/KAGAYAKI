package de.swfdtf.git;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Gemeinsame Helfer für die Tests der Git-Ziele aus Kapitel 2: Aufbau kleiner Historien direkt im Objektspeicher,
 * ohne git-CLI.
 */
final class GitGoalTestSupport {

    /** Autor für Testcommits. */
    static final GitRepositoryService.PersonIdent AUTHOR =
            new GitRepositoryService.PersonIdent("Ada Tester", "ada@example.org", 1_700_000_000L, 0);

    private GitGoalTestSupport() {
    }

    /**
     * Schreibt einen Commit mit flachen Dateien (nur Wurzelverzeichnis).
     *
     * @param svc     Dienst
     * @param parents Eltern-IDs
     * @param files   Dateiname zu Inhalt, sortiert gespeichert
     * @param epoch   Zeitstempel in Sekunden
     * @return Commit-ID
     * @throws IOException bei Schreibfehlern
     */
    static String commit(GitRepositoryService svc, List<String> parents, Map<String, String> files, long epoch)
            throws IOException {
        List<GitRepositoryService.TreeEntry> entries = new ArrayList<>();
        for (Map.Entry<String, String> f : new TreeMap<>(files).entrySet()) {
            String blob = svc.writeObject(GitRepositoryService.ObjectType.BLOB,
                    f.getValue().getBytes(StandardCharsets.UTF_8));
            entries.add(new GitRepositoryService.TreeEntry(GitRepositoryService.MODE_FILE, f.getKey(), blob));
        }
        String tree = svc.writeTree(entries);
        GitRepositoryService.PersonIdent who =
                new GitRepositoryService.PersonIdent(AUTHOR.name(), AUTHOR.email(), epoch, 0);
        return svc.writeCommit(tree, parents, who, who, "Testcommit " + epoch + "\n");
    }
}
