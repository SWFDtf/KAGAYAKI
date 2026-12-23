package de.swfdtf.git;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lokale Review-Datenbank ({@code #1337}) als Notes-Ref {@value #NOTES_REF}: Review-Threads hängen an
 * Commit-IDs und speichern Zeilenbereiche. Der Arbeitsbaum und {@code .vjava}-Dateien bleiben unberührt.
 * Das Layout ist ein flacher Notes-Baum (Name = Commit-ID, Inhalt = Blob), also kompatibel zu {@code git notes}.
 */
public final class GitReviewNotes {

    /** Ref, in dem die Review-Threads liegen. */
    public static final String NOTES_REF = "refs/notes/kagreview";

    /**
     * Ein Review-Thread an einem Zeilenbereich eines Pfads.
     *
     * @param path     Pfad relativ zum Repository-Wurzelverzeichnis
     * @param fromLine erste Zeile (1-basiert)
     * @param toLine   letzte Zeile (1-basiert, nicht kleiner als {@code fromLine})
     * @param resolved true, wenn der Thread als erledigt markiert ist
     * @param text     Kommentartext ohne Tabulatoren und Zeilenumbrüche
     */
    public record ReviewThread(String path, int fromLine, int toLine, boolean resolved, String text) {

        /**
         * Prüft die Eingaben.
         *
         * @throws IllegalArgumentException bei leerem Pfad, ungültigem Zeilenbereich oder Steuerzeichen im Text
         */
        public ReviewThread {
            if (path == null || path.isEmpty() || path.indexOf('\t') >= 0 || path.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("Ungültiger Pfad");
            }
            if (fromLine < 1 || toLine < fromLine) {
                throw new IllegalArgumentException("Ungültiger Zeilenbereich");
            }
            if (text == null || text.indexOf('\t') >= 0 || text.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("Text darf keine Tabulatoren oder Zeilenumbrüche enthalten");
            }
        }
    }

    private final GitRepositoryService svc;
    private final GitRepositoryService.PersonIdent ident;

    /**
     * Erstellt den Zugriff auf die Review-Notizen.
     *
     * @param svc   Repository-Dienst
     * @param ident Autor und Committer der Notes-Commits
     */
    public GitReviewNotes(GitRepositoryService svc, GitRepositoryService.PersonIdent ident) {
        this.svc = svc;
        this.ident = ident;
    }

    /**
     * Liefert alle Threads, die an einem Commit verankert sind.
     *
     * @param commitId Commit-ID
     * @return Threads in Speicherreihenfolge; leer, wenn keine vorhanden sind
     * @throws IOException bei Lesefehlern
     */
    public List<ReviewThread> threadsFor(String commitId) throws IOException {
        Optional<String> blob = noteBlob(commitId);
        if (blob.isEmpty()) {
            return List.of();
        }
        String data = new String(svc.readObject(blob.get()).data(), StandardCharsets.UTF_8);
        List<ReviewThread> out = new ArrayList<>();
        for (String line : data.split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            String[] f = line.split("\t", -1);
            out.add(new ReviewThread(f[0], Integer.parseInt(f[1]), Integer.parseInt(f[2]), "1".equals(f[3]),
                    f[4]));
        }
        return out;
    }

    /**
     * Hängt einen Thread an einen Commit und aktualisiert den Notes-Ref.
     *
     * @param commitId Commit-ID
     * @param thread   neuer Thread
     * @throws IOException bei Schreibfehlern
     */
    public void addThread(String commitId, ReviewThread thread) throws IOException {
        List<ReviewThread> all = new ArrayList<>(threadsFor(commitId));
        all.add(thread);
        StringBuilder sb = new StringBuilder();
        for (ReviewThread t : all) {
            sb.append(t.path()).append('\t').append(t.fromLine()).append('\t').append(t.toLine()).append('\t')
                    .append(t.resolved() ? '1' : '0').append('\t').append(t.text()).append('\n');
        }
        String blob = svc.writeObject(GitRepositoryService.ObjectType.BLOB,
                sb.toString().getBytes(StandardCharsets.UTF_8));
        Optional<String> head = svc.resolve(NOTES_REF);
        List<GitRepositoryService.TreeEntry> entries = new ArrayList<>();
        if (head.isPresent()) {
            for (GitRepositoryService.TreeEntry e : svc.readTree(svc.readCommit(head.get()).tree())) {
                if (!e.name().equals(commitId)) {
                    entries.add(e);
                }
            }
        }
        entries.add(new GitRepositoryService.TreeEntry(GitRepositoryService.MODE_FILE, commitId, blob));
        String tree = svc.writeTree(entries);
        String commit = svc.writeCommit(tree, head.map(List::of).orElse(List.of()), ident, ident,
                "Review-Thread an " + commitId + "\n");
        svc.updateRef(NOTES_REF, commit);
    }

    private Optional<String> noteBlob(String commitId) throws IOException {
        Optional<String> head = svc.resolve(NOTES_REF);
        if (head.isEmpty()) {
            return Optional.empty();
        }
        for (GitRepositoryService.TreeEntry e : svc.readTree(svc.readCommit(head.get()).tree())) {
            if (e.name().equals(commitId)) {
                return Optional.of(e.id());
            }
        }
        return Optional.empty();
    }
}
