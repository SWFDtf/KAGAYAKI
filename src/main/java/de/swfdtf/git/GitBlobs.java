package de.swfdtf.git;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Liest Dateiinhalte aus Arbeitsbaum, Index oder beliebigen Commits des Pure-Java-Git-Kerns
 * (gemeinsamer Helfer für Diff-Viewer, Merge-Editor und Hunk-Staging).
 *
 * <p>Pfade stammen aus der Oberfläche und gelten als nicht vertrauenswürdig: absolute Pfade, {@code ..}-Segmente
 * und Pfade in {@code .git} werden abgelehnt.</p>
 */
final class GitBlobs {

    private GitBlobs() {
    }

    /**
     * Normalisiert einen Repository-relativen Pfad und lehnt unsichere Pfade ab.
     *
     * @param raw Pfad mit {@code /} oder {@code \} als Trenner
     * @return normalisierter Pfad mit {@code /}
     * @throws IllegalArgumentException bei leeren, absoluten oder traversierenden Pfaden
     */
    static String checkPath(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Pfad fehlt");
        }
        String p = raw.replace('\\', '/');
        if (p.startsWith("/") || p.indexOf('\0') >= 0 || p.matches("^[A-Za-z]:.*")) {
            throw new IllegalArgumentException("Absoluter oder ungültiger Pfad: " + raw);
        }
        StringBuilder sb = new StringBuilder();
        for (String seg : p.split("/")) {
            if (seg.isEmpty() || ".".equals(seg)) {
                continue;
            }
            if ("..".equals(seg) || ".git".equalsIgnoreCase(seg)) {
                throw new IllegalArgumentException("Unzulässiges Pfadsegment in: " + raw);
            }
            if (sb.length() > 0) {
                sb.append('/');
            }
            sb.append(seg);
        }
        if (sb.length() == 0) {
            throw new IllegalArgumentException("Pfad fehlt: " + raw);
        }
        return sb.toString();
    }

    /**
     * Liest eine Datei des Arbeitsbaums.
     *
     * @param svc  Repository
     * @param path geprüfter Pfad
     * @return Inhalt oder leer, falls die Datei fehlt
     * @throws IOException bei Lesefehlern
     */
    static Optional<byte[]> inWorkTree(GitRepositoryService svc, String path) throws IOException {
        Path file = svc.workTree().resolve(path).normalize();
        if (!file.startsWith(svc.workTree().normalize())) {
            throw new IllegalArgumentException("Pfad außerhalb des Arbeitsbaums: " + path);
        }
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }
        return Optional.of(Files.readAllBytes(file));
    }

    /**
     * Liest die Stufe-0-Fassung einer Datei aus dem Index.
     *
     * @param svc  Repository
     * @param path geprüfter Pfad
     * @return Inhalt oder leer, falls nicht im Index
     * @throws IOException bei Lesefehlern
     */
    static Optional<byte[]> inIndex(GitRepositoryService svc, String path) throws IOException {
        for (GitRepositoryService.IndexEntry e : svc.readIndex()) {
            if (e.stage() == 0 && e.path().equals(path)) {
                return Optional.of(svc.readObject(e.id()).data());
            }
        }
        return Optional.empty();
    }

    /**
     * Liest eine Datei aus dem Baum eines Commits (oder eines Baum-Objekts).
     *
     * @param svc  Repository
     * @param rev  Revision ({@code HEAD}, Branch, Tag oder Objekt-ID)
     * @param path geprüfter Pfad
     * @return Inhalt oder leer, falls Revision oder Datei fehlen
     * @throws IOException bei Lesefehlern
     */
    static Optional<byte[]> atRevision(GitRepositoryService svc, String rev, String path) throws IOException {
        Optional<String> id = svc.resolve(rev);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        String tree = svc.readObject(id.get()).type() == GitRepositoryService.ObjectType.COMMIT
                ? svc.readCommit(id.get()).tree() : id.get();
        List<String> parts = List.of(path.split("/"));
        for (int i = 0; i < parts.size(); i++) {
            GitRepositoryService.TreeEntry hit = null;
            for (GitRepositoryService.TreeEntry e : svc.readTree(tree)) {
                if (e.name().equals(parts.get(i))) {
                    hit = e;
                    break;
                }
            }
            if (hit == null) {
                return Optional.empty();
            }
            if (i == parts.size() - 1) {
                return hit.isTree() ? Optional.empty() : Optional.of(svc.readObject(hit.id()).data());
            }
            if (!hit.isTree()) {
                return Optional.empty();
            }
            tree = hit.id();
        }
        return Optional.empty();
    }
}
