package de.swfdtf.git;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Branch-Vergleich und Trockenlauf-Merge ({@code #1277}). Ahead/Behind-Zahlen und erwartete Dateikonflikte werden
 * rein lesend berechnet; es wird kein Objekt, keine Ref und kein Arbeitsbaum geschrieben.
 */
public final class GitBranchComparison {

    private GitBranchComparison() {
    }

    /**
     * Anzahl Commits, die ein Branch gegenüber dem anderen voraus- bzw. hinterherhinkt.
     *
     * @param ahead  Commits, die nur im ersten Branch liegen
     * @param behind Commits, die nur im zweiten Branch liegen
     */
    public record Divergence(int ahead, int behind) {
    }

    /**
     * Ergebnis eines Trockenlaufs.
     *
     * @param conflictingPaths exakt die Pfade mit Konflikt, sortiert; leer bei konfliktfreiem Merge
     */
    public record MergePreview(List<String> conflictingPaths) {

        /**
         * Prüft, ob der Merge konfliktfrei wäre.
         *
         * @return true bei keinem Konflikt
         */
        public boolean clean() {
            return conflictingPaths.isEmpty();
        }
    }

    /** Eintrag eines flachen Baums: Modus und Objekt-ID. */
    private record Entry(int mode, String id) {
    }

    /**
     * Berechnet die Ahead/Behind-Zahlen zweier Commits.
     *
     * @param svc         Repository-Dienst
     * @param branchTip   Spitze des betrachteten Branches
     * @param otherTip    Spitze des Vergleichsbranches
     * @return Divergenz aus Sicht von {@code branchTip}
     * @throws IOException bei Lesefehlern
     */
    public static Divergence aheadBehind(GitRepositoryService svc, String branchTip, String otherTip)
            throws IOException {
        Set<String> mine = ancestors(svc, branchTip);
        Set<String> theirs = ancestors(svc, otherTip);
        int ahead = 0;
        for (String id : mine) {
            if (!theirs.contains(id)) {
                ahead++;
            }
        }
        int behind = 0;
        for (String id : theirs) {
            if (!mine.contains(id)) {
                behind++;
            }
        }
        return new Divergence(ahead, behind);
    }

    /**
     * Simuliert einen Merge von {@code sourceTip} in {@code targetTip} ohne jede Schreiboperation.
     *
     * @param svc       Repository-Dienst
     * @param sourceTip Quell-Commit
     * @param targetTip Ziel-Commit
     * @return Konfliktpfade des Trockenlaufs
     * @throws IOException bei Lesefehlern
     */
    public static MergePreview dryRunMerge(GitRepositoryService svc, String sourceTip, String targetTip)
            throws IOException {
        Optional<String> base = svc.mergeBase(sourceTip, targetTip);
        Map<String, Entry> baseFiles = base.isPresent()
                ? flatten(svc, svc.readCommit(base.get()).tree(), "") : Map.of();
        Map<String, Entry> ours = flatten(svc, svc.readCommit(targetTip).tree(), "");
        Map<String, Entry> theirs = flatten(svc, svc.readCommit(sourceTip).tree(), "");
        TreeSet<String> paths = new TreeSet<>(baseFiles.keySet());
        paths.addAll(ours.keySet());
        paths.addAll(theirs.keySet());
        List<String> conflicts = new ArrayList<>();
        for (String p : paths) {
            if (conflicts(svc, baseFiles.get(p), ours.get(p), theirs.get(p))) {
                conflicts.add(p);
            }
        }
        return new MergePreview(List.copyOf(conflicts));
    }

    /**
     * Entscheidet pro Pfad wie {@link GitRepositoryService#mergeTrees}, aber ohne Schreibzugriff.
     */
    private static boolean conflicts(GitRepositoryService svc, Entry b, Entry o, Entry t) throws IOException {
        if (Objects.equals(o, t) || Objects.equals(o, b) || Objects.equals(t, b)) {
            return false;
        }
        if (o == null || t == null || o.mode() == GitRepositoryService.MODE_GITLINK
                || t.mode() == GitRepositoryService.MODE_GITLINK) {
            return true;
        }
        byte[] bd = b == null ? new byte[0] : svc.readObject(b.id()).data();
        byte[] od = svc.readObject(o.id()).data();
        byte[] td = svc.readObject(t.id()).data();
        GitLineDiff.MergeText text = GitLineDiff.merge3(GitLineDiff.splitLines(bd),
                GitLineDiff.splitLines(od), GitLineDiff.splitLines(td));
        return text.conflicts() > 0 || isBinary(od) || isBinary(td);
    }

    private static boolean isBinary(byte[] data) {
        for (byte x : data) {
            if (x == 0) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, Entry> flatten(GitRepositoryService svc, String treeId, String prefix)
            throws IOException {
        Map<String, Entry> out = new TreeMap<>();
        for (GitRepositoryService.TreeEntry e : svc.readTree(treeId)) {
            if (e.isTree()) {
                out.putAll(flatten(svc, e.id(), prefix + e.name() + "/"));
            } else {
                out.put(prefix + e.name(), new Entry(e.mode(), e.id()));
            }
        }
        return out;
    }

    private static Set<String> ancestors(GitRepositoryService svc, String tip) throws IOException {
        Set<String> seen = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(tip);
        while (!queue.isEmpty()) {
            String id = queue.poll();
            if (seen.add(id)) {
                queue.addAll(svc.readCommit(id).parents());
            }
        }
        return seen;
    }
}
