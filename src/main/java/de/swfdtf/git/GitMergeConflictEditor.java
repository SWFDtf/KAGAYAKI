package de.swfdtf.git;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Datenmodell des integrierten 3-Wege-Merge-Konflikt-Editors ({@code #1236}): drei Spalten
 * (Ours / Base / Theirs), ein Resultat-Pane, Hunk-Aktionen {@code Accept Left} ({@link #acceptLeft(int)}),
 * {@code Right} ({@link #acceptRight(int)}) und {@code Both} ({@link #acceptBoth(int)}) sowie der
 * verbleibende Konflikt-Zähler ({@link #remainingConflicts()}).
 *
 * <p>Das Modell entsteht entweder aus den drei Fassungen ({@link #fromVersions(List, List, List)},
 * {@link #fromRevisions(GitRepositoryService, String, String, String, String)}) oder aus einer Datei mit
 * Konfliktmarkern ({@link #fromMarkers(byte[])}, auch diff3-Stil mit {@code |||||||}). Solange ein Konfliktblock
 * offen ist, zeigt das Resultat-Pane ihn mit Markern; nach dem Auflösen aller Blöcke enthält es keinen
 * Marker mehr und {@link #stageResolved(GitRepositoryService, String)} schreibt und stagt die Datei.</p>
 */
public final class GitMergeConflictEditor {

    /** Marker-Präfix der eigenen Seite. */
    private static final String MARK_OURS = "<<<<<<<";
    /** Marker-Präfix der Basis (diff3-Stil). */
    private static final String MARK_BASE = "|||||||";
    /** Trennzeile zwischen den Seiten. */
    private static final String MARK_SEP = "=======";
    /** Marker-Präfix der fremden Seite. */
    private static final String MARK_THEIRS = ">>>>>>>";

    /** Auflösungszustand eines Konfliktblocks. */
    public enum Resolution {
        /** Noch nicht entschieden, das Resultat zeigt Konfliktmarker. */
        UNRESOLVED,
        /** {@code Accept Left}: Ours übernommen. */
        OURS,
        /** {@code Accept Right}: Theirs übernommen. */
        THEIRS,
        /** {@code Accept Both}: Ours gefolgt von Theirs. */
        BOTH
    }

    /**
     * Ein zusammenhängender Abschnitt der Datei.
     *
     * @param base     Zeilen der gemeinsamen Basis
     * @param ours     Zeilen der eigenen Seite
     * @param theirs   Zeilen der fremden Seite
     * @param merged   automatisch zusammengeführte Zeilen (nur bei {@code conflict == false})
     * @param conflict {@code true}, wenn beide Seiten die Basis unterschiedlich geändert haben
     */
    public record Chunk(List<String> base, List<String> ours, List<String> theirs, List<String> merged,
                        boolean conflict) {

        /**
         * Kopiert alle Listen unveränderlich.
         */
        public Chunk {
            base = List.copyOf(base);
            ours = List.copyOf(ours);
            theirs = List.copyOf(theirs);
            merged = List.copyOf(merged);
        }
    }

    private final List<Chunk> chunks;
    private final Resolution[] resolutions;
    private final String oursLabel;
    private final String theirsLabel;

    private GitMergeConflictEditor(List<Chunk> chunks, String oursLabel, String theirsLabel) {
        this.chunks = List.copyOf(chunks);
        this.resolutions = new Resolution[chunks.size()];
        for (int i = 0; i < resolutions.length; i++) {
            resolutions[i] = Resolution.UNRESOLVED;
        }
        this.oursLabel = oursLabel;
        this.theirsLabel = theirsLabel;
    }

    /**
     * Baut das Modell aus den drei Fassungen (diff3-Verfahren, Zeilen mit Zeilenende wie
     * {@link GitLineDiff#splitLines(byte[])}).
     *
     * @param base   gemeinsame Basis
     * @param ours   eigene Seite
     * @param theirs fremde Seite
     * @return Editor-Modell, alle Konfliktblöcke offen
     */
    public static GitMergeConflictEditor fromVersions(List<String> base, List<String> ours, List<String> theirs) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(ours, "ours");
        Objects.requireNonNull(theirs, "theirs");
        int[] mo = GitLineDiff.matchLines(base, ours);
        int[] mt = GitLineDiff.matchLines(base, theirs);
        List<Chunk> out = new ArrayList<>();
        List<String> pb = new ArrayList<>();
        List<String> po = new ArrayList<>();
        List<String> pt = new ArrayList<>();
        List<String> pm = new ArrayList<>();
        int i = 0;
        int j = 0;
        int k = 0;
        int nb = base.size();
        while (i < nb || j < ours.size() || k < theirs.size()) {
            if (i < nb && mo[i] == j && mt[i] == k) {
                String line = base.get(i);
                pb.add(line);
                po.add(line);
                pt.add(line);
                pm.add(line);
                i++;
                j++;
                k++;
                continue;
            }
            int i2 = i;
            while (i2 < nb && (mo[i2] < 0 || mt[i2] < 0)) {
                i2++;
            }
            int j2 = i2 < nb ? mo[i2] : ours.size();
            int k2 = i2 < nb ? mt[i2] : theirs.size();
            List<String> b = base.subList(i, i2);
            List<String> o = ours.subList(j, j2);
            List<String> t = theirs.subList(k, k2);
            if (o.equals(b) || t.equals(b) || o.equals(t)) {
                List<String> merged = o.equals(b) ? t : o;
                pb.addAll(b);
                po.addAll(o);
                pt.addAll(t);
                pm.addAll(merged);
            } else {
                flush(out, pb, po, pt, pm);
                out.add(new Chunk(b, o, t, List.of(), true));
            }
            i = i2;
            j = j2;
            k = k2;
        }
        flush(out, pb, po, pt, pm);
        return new GitMergeConflictEditor(out, GitLineDiff.OURS_LABEL, GitLineDiff.THEIRS_LABEL);
    }

    /**
     * Baut das Modell aus drei Revisionen für eine Datei (z. B. Merge-Basis, {@code HEAD} und der fremde Branch).
     *
     * @param svc    Repository
     * @param base   Basis-Revision oder {@code null} (Datei auf beiden Seiten neu)
     * @param ours   eigene Revision
     * @param theirs fremde Revision
     * @param path   Repository-relativer Pfad
     * @return Editor-Modell
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException bei unsicherem Pfad oder Binärdateien
     */
    public static GitMergeConflictEditor fromRevisions(GitRepositoryService svc, String base, String ours,
                                                       String theirs, String path) throws IOException {
        String p = GitBlobs.checkPath(path);
        byte[] b = base == null ? new byte[0] : GitBlobs.atRevision(svc, base, p).orElse(new byte[0]);
        byte[] o = GitBlobs.atRevision(svc, ours, p).orElse(new byte[0]);
        byte[] t = GitBlobs.atRevision(svc, theirs, p).orElse(new byte[0]);
        for (byte[] data : List.of(b, o, t)) {
            for (byte x : data) {
                if (x == 0) {
                    throw new IllegalArgumentException("Binärdatei kann nicht zeilenweise gemergt werden: " + p);
                }
            }
        }
        return fromVersions(GitLineDiff.splitLines(b), GitLineDiff.splitLines(o), GitLineDiff.splitLines(t));
    }

    /**
     * Zerlegt eine Datei mit Konfliktmarkern (Standard- oder diff3-Stil) in Abschnitte.
     *
     * @param data Dateiinhalt
     * @return Editor-Modell, alle Konfliktblöcke offen
     * @throws IllegalArgumentException bei unvollständigen Markerblöcken
     */
    public static GitMergeConflictEditor fromMarkers(byte[] data) {
        List<String> lines = GitLineDiff.splitLines(data);
        List<Chunk> out = new ArrayList<>();
        List<String> plain = new ArrayList<>();
        List<String> ours = new ArrayList<>();
        List<String> base = new ArrayList<>();
        List<String> theirs = new ArrayList<>();
        String oursLabel = GitLineDiff.OURS_LABEL;
        String theirsLabel = GitLineDiff.THEIRS_LABEL;
        int state = 0;
        for (String line : lines) {
            String t = line.stripTrailing();
            if (state == 0 && t.startsWith(MARK_OURS)) {
                if (!plain.isEmpty()) {
                    out.add(new Chunk(plain, plain, plain, plain, false));
                    plain = new ArrayList<>();
                }
                oursLabel = label(t, MARK_OURS, oursLabel);
                state = 1;
            } else if (state == 1 && t.startsWith(MARK_BASE)) {
                state = 2;
            } else if ((state == 1 || state == 2) && t.equals(MARK_SEP)) {
                state = 3;
            } else if (state == 3 && t.startsWith(MARK_THEIRS)) {
                theirsLabel = label(t, MARK_THEIRS, theirsLabel);
                out.add(new Chunk(base, ours, theirs, List.of(), true));
                ours = new ArrayList<>();
                base = new ArrayList<>();
                theirs = new ArrayList<>();
                state = 0;
            } else if (state == 0) {
                plain.add(line);
            } else if (state == 1) {
                ours.add(line);
            } else if (state == 2) {
                base.add(line);
            } else {
                theirs.add(line);
            }
        }
        if (state != 0) {
            throw new IllegalArgumentException("Unvollständiger Konfliktblock (Marker nicht geschlossen)");
        }
        if (!plain.isEmpty()) {
            out.add(new Chunk(plain, plain, plain, plain, false));
        }
        return new GitMergeConflictEditor(out, oursLabel, theirsLabel);
    }

    private static String label(String markerLine, String prefix, String fallback) {
        String rest = markerLine.substring(prefix.length()).strip();
        return rest.isEmpty() ? fallback : rest;
    }

    private static void flush(List<Chunk> out, List<String> pb, List<String> po, List<String> pt,
                              List<String> pm) {
        if (!pb.isEmpty() || !po.isEmpty() || !pt.isEmpty() || !pm.isEmpty()) {
            out.add(new Chunk(pb, po, pt, pm, false));
            pb.clear();
            po.clear();
            pt.clear();
            pm.clear();
        }
    }

    /**
     * Liefert alle Abschnitte in Dateireihenfolge.
     *
     * @return unveränderliche Abschnittsliste
     */
    public List<Chunk> chunks() {
        return chunks;
    }

    /**
     * Liefert die Indizes aller Konfliktabschnitte in {@link #chunks()}.
     *
     * @return Indizes in aufsteigender Reihenfolge
     */
    public List<Integer> conflictIndices() {
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            if (chunks.get(i).conflict()) {
                idx.add(i);
            }
        }
        return Collections.unmodifiableList(idx);
    }

    /**
     * Liefert den Auflösungszustand eines Abschnitts.
     *
     * @param chunkIndex Index in {@link #chunks()}
     * @return Zustand ({@link Resolution#UNRESOLVED} bei Nicht-Konflikten nie gesetzt)
     */
    public Resolution resolution(int chunkIndex) {
        return resolutions[chunkIndex];
    }

    /**
     * {@code Accept Left}: übernimmt die eigene Seite (Ours) für einen Konfliktblock.
     *
     * @param chunkIndex Index eines Konfliktabschnitts
     */
    public void acceptLeft(int chunkIndex) {
        set(chunkIndex, Resolution.OURS);
    }

    /**
     * {@code Accept Right}: übernimmt die fremde Seite (Theirs) für einen Konfliktblock.
     *
     * @param chunkIndex Index eines Konfliktabschnitts
     */
    public void acceptRight(int chunkIndex) {
        set(chunkIndex, Resolution.THEIRS);
    }

    /**
     * {@code Accept Both}: übernimmt Ours gefolgt von Theirs für einen Konfliktblock.
     *
     * @param chunkIndex Index eines Konfliktabschnitts
     */
    public void acceptBoth(int chunkIndex) {
        set(chunkIndex, Resolution.BOTH);
    }

    /**
     * Macht eine Entscheidung rückgängig; der Block zeigt wieder Konfliktmarker.
     *
     * @param chunkIndex Index eines Konfliktabschnitts
     */
    public void reopen(int chunkIndex) {
        set(chunkIndex, Resolution.UNRESOLVED);
    }

    private void set(int chunkIndex, Resolution r) {
        if (chunkIndex < 0 || chunkIndex >= chunks.size() || !chunks.get(chunkIndex).conflict()) {
            throw new IllegalArgumentException("Kein Konfliktabschnitt: " + chunkIndex);
        }
        resolutions[chunkIndex] = r;
    }

    /**
     * Zählt die noch offenen Konfliktblöcke.
     *
     * @return verbleibende Konflikte
     */
    public int remainingConflicts() {
        int n = 0;
        for (int i = 0; i < chunks.size(); i++) {
            if (chunks.get(i).conflict() && resolutions[i] == Resolution.UNRESOLVED) {
                n++;
            }
        }
        return n;
    }

    /**
     * Gesamtzahl der Konfliktblöcke (aufgelöst oder offen).
     *
     * @return Anzahl Konfliktabschnitte
     */
    public int totalConflicts() {
        return conflictIndices().size();
    }

    /**
     * Liefert die Ours-Spalte (alle Abschnitte, eigene Fassung).
     *
     * @return Zeilen der eigenen Seite
     */
    public List<String> oursLines() {
        List<String> out = new ArrayList<>();
        chunks.forEach(c -> out.addAll(c.ours()));
        return out;
    }

    /**
     * Liefert die Base-Spalte (alle Abschnitte, gemeinsame Basis).
     *
     * @return Zeilen der Basis
     */
    public List<String> baseLines() {
        List<String> out = new ArrayList<>();
        chunks.forEach(c -> out.addAll(c.base()));
        return out;
    }

    /**
     * Liefert die Theirs-Spalte (alle Abschnitte, fremde Fassung).
     *
     * @return Zeilen der fremden Seite
     */
    public List<String> theirsLines() {
        List<String> out = new ArrayList<>();
        chunks.forEach(c -> out.addAll(c.theirs()));
        return out;
    }

    /**
     * Liefert das Resultat-Pane: automatisch Zusammengeführtes, aufgelöste Blöcke gemäß Entscheidung und offene
     * Blöcke mit Konfliktmarkern.
     *
     * @return Zeilen des Resultats
     */
    public List<String> resultLines() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            Chunk c = chunks.get(i);
            if (!c.conflict()) {
                out.addAll(c.merged());
                continue;
            }
            switch (resolutions[i]) {
                case OURS -> out.addAll(c.ours());
                case THEIRS -> out.addAll(c.theirs());
                case BOTH -> {
                    addTerminated(out, c.ours());
                    out.addAll(c.theirs());
                }
                case UNRESOLVED -> {
                    out.add(MARK_OURS + " " + oursLabel + "\n");
                    addTerminated(out, c.ours());
                    out.add(MARK_SEP + "\n");
                    addTerminated(out, c.theirs());
                    out.add(MARK_THEIRS + " " + theirsLabel + "\n");
                }
            }
        }
        return out;
    }

    /**
     * Liefert das Resultat als Bytes (bytegenau wie {@link GitLineDiff#join(List)}).
     *
     * @return Dateiinhalt
     */
    public byte[] resultBytes() {
        return GitLineDiff.join(resultLines());
    }

    /**
     * Schreibt das vollständig aufgelöste Resultat in den Arbeitsbaum und stagt es ({@code git add}). Index-Einträge
     * der Konfliktstufen 1 bis 3 dieser Datei werden dadurch durch Stufe 0 ersetzt; Konflikteinträge anderer Dateien
     * bleiben erhalten.
     *
     * @param svc  Repository
     * @param path Repository-relativer Pfad der Datei
     * @throws IOException           bei Schreibfehlern
     * @throws IllegalStateException wenn noch Konfliktblöcke offen sind
     */
    public void stageResolved(GitRepositoryService svc, String path) throws IOException {
        if (remainingConflicts() > 0) {
            throw new IllegalStateException("Noch " + remainingConflicts() + " offene Konflikte");
        }
        String p = GitBlobs.checkPath(path);
        Path file = svc.workTree().resolve(p).normalize();
        if (!file.startsWith(svc.workTree().normalize())) {
            throw new IllegalArgumentException("Pfad außerhalb des Arbeitsbaums: " + path);
        }
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        Files.write(file, resultBytes());
        List<GitRepositoryService.IndexEntry> otherConflicts = new ArrayList<>();
        for (GitRepositoryService.IndexEntry e : svc.readIndex()) {
            if (e.stage() != 0 && !e.path().equals(p)) {
                otherConflicts.add(e);
            }
        }
        svc.stage(List.of(p));
        if (!otherConflicts.isEmpty()) {
            List<GitRepositoryService.IndexEntry> all = new ArrayList<>(svc.readIndex());
            all.addAll(otherConflicts);
            svc.writeIndex(all);
        }
    }

    /**
     * Prüft, ob in der angegebenen Datei des Arbeitsbaums noch Konfliktmarker stehen.
     *
     * @param svc  Repository
     * @param path Repository-relativer Pfad
     * @return {@code true}, wenn eine Zeile mit {@code <<<<<<<}, {@code =======} oder {@code >>>>>>>} beginnt
     * @throws IOException bei Lesefehlern
     */
    public static boolean hasMarkers(GitRepositoryService svc, String path) throws IOException {
        Optional<byte[]> data = GitBlobs.inWorkTree(svc, GitBlobs.checkPath(path));
        if (data.isEmpty()) {
            return false;
        }
        for (String line : GitLineDiff.splitLines(data.get())) {
            String t = line.stripTrailing();
            if (t.startsWith(MARK_OURS) || t.equals(MARK_SEP) || t.startsWith(MARK_THEIRS)) {
                return true;
            }
        }
        return false;
    }

    private static void addTerminated(List<String> out, List<String> lines) {
        for (String line : lines) {
            out.add(line.endsWith("\n") ? line : line + "\n");
        }
    }
}
