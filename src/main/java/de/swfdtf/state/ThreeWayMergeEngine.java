package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Deterministischer Drei-Wege-Merge-Resolver für Save-DAGs zweier Geräte ({@code #2225}).
 *
 * <p>Die Basis ist der niedrigste gemeinsame Vorfahr ({@code LCA}) beider Köpfe im
 * {@link MerkleTimelineDag}. Je Feld gilt: nur eine Seite geändert → diese Seite; beide identisch geändert →
 * dieser Wert; echter Konflikt → die kausal neuere Seite laut {@link VectorClock}; sind die Uhren nebenläufig,
 * wird verlustarm und symmetrisch kombiniert (Boolean-ODER, numerisches Maximum, sonst größerer Wert in
 * natürlicher/lexikografischer Ordnung, vorhandener Wert schlägt Löschung). Das Ergebnis ist unabhängig davon,
 * welches Gerät den Merge ausführt.</p>
 */
public final class ThreeWayMergeEngine {

    private static final Object ABSENT = new Object();

    /** Wie ein einzelnes Feld aufgelöst wurde. */
    public enum Resolution {
        /** Nur lokal geändert. */
        LOCAL,
        /** Nur remote geändert. */
        REMOTE,
        /** Beide Seiten identisch geändert oder unverändert. */
        SAME,
        /** Konflikt, lokale Uhr ist kausal neuer. */
        CLOCK_LOCAL,
        /** Konflikt, Remote-Uhr ist kausal neuer. */
        CLOCK_REMOTE,
        /** Konflikt bei nebenläufigen Uhren, deterministisch kombiniert. */
        COMBINED
    }

    /**
     * Entscheidung für ein konfliktbehaftetes Feld.
     *
     * @param key        Feldname
     * @param resolution Auflösungsregel
     * @param value      Ergebniswert ({@code null}, wenn das Feld entfällt)
     */
    public record FieldDecision(String key, Resolution resolution, Object value) {
    }

    /**
     * Ergebnis eines feldweisen Merges.
     *
     * @param state     zusammengeführter Zustand (sortiert)
     * @param conflicts echte Konflikte samt Auflösung
     */
    public record FieldMerge(Map<String, Object> state, List<FieldDecision> conflicts) {
    }

    /**
     * Ergebnis eines DAG-Merges.
     *
     * @param head      neuer Kopf (Merge-Knoten oder Fast-Forward-Ziel)
     * @param base      verwendete LCA-Basis, falls vorhanden
     * @param state     zusammengeführter Zustand
     * @param clock     zusammengeführte Vektoruhr
     * @param conflicts echte Konflikte samt Auflösung
     */
    public record MergeResult(ContentHash head, Optional<ContentHash> base, Map<String, Object> state,
                              VectorClock clock, List<FieldDecision> conflicts) {
    }

    /** Erzeugt einen zustandslosen Merge-Resolver. */
    public ThreeWayMergeEngine() {
    }

    /**
     * Führt zwei Köpfe desselben (ggf. per {@link MerkleTimelineDag#importFrom} vereinigten) DAGs zusammen
     * und speichert bei echter Divergenz einen Merge-Knoten mit beiden Eltern.
     *
     * @param dag           DAG mit beiden Historien
     * @param localHead     lokaler Kopf
     * @param localClock    lokale Vektoruhr
     * @param remoteHead    entfernter Kopf
     * @param remoteClock   entfernte Vektoruhr
     * @param mergingDevice Gerät, das den Merge ausführt (Uhr wird dafür erhöht)
     * @return Merge-Ergebnis
     */
    public MergeResult merge(MerkleTimelineDag dag, ContentHash localHead, VectorClock localClock,
                             ContentHash remoteHead, VectorClock remoteClock, String mergingDevice) {
        VectorClock joined = localClock.merge(remoteClock);
        if (localHead.equals(remoteHead) || dag.ancestors(localHead).contains(remoteHead)) {
            return new MergeResult(localHead, Optional.of(remoteHead), dag.state(localHead), joined, List.of());
        }
        if (dag.ancestors(remoteHead).contains(localHead)) {
            return new MergeResult(remoteHead, Optional.of(localHead), dag.state(remoteHead), joined, List.of());
        }
        Optional<ContentHash> lca = dag.lowestCommonAncestor(localHead, remoteHead);
        Map<String, Object> base = lca.map(dag::state).orElse(Map.of());
        FieldMerge fields = mergeFields(base, dag.state(localHead), dag.state(remoteHead), localClock, remoteClock);
        List<ContentHash> parents = new ArrayList<>(List.of(localHead, remoteHead));
        parents.sort(null);
        TimelineNode node = dag.commitState(fields.state(), parents, TimelineNode.ChoiceEdge.none("merge"));
        return new MergeResult(node.id(), lca, fields.state(), joined.increment(mergingDevice), fields.conflicts());
    }

    /**
     * Feldweiser Drei-Wege-Merge zweier Zustände gegen eine gemeinsame Basis.
     *
     * @param base        LCA-Zustand
     * @param local       lokaler Zustand
     * @param remote      entfernter Zustand
     * @param localClock  lokale Vektoruhr
     * @param remoteClock entfernte Vektoruhr
     * @return zusammengeführter Zustand und Konfliktprotokoll
     */
    public FieldMerge mergeFields(Map<String, ?> base, Map<String, ?> local, Map<String, ?> remote,
                                  VectorClock localClock, VectorClock remoteClock) {
        Set<String> keys = new TreeSet<>(base.keySet());
        keys.addAll(local.keySet());
        keys.addAll(remote.keySet());
        VectorClock.Order order = localClock.compare(remoteClock);
        Map<String, Object> merged = new TreeMap<>();
        List<FieldDecision> conflicts = new ArrayList<>();
        for (String key : keys) {
            Object b = lookup(base, key);
            Object l = lookup(local, key);
            Object r = lookup(remote, key);
            Object result;
            if (same(l, r)) {
                result = l;
            } else if (same(l, b)) {
                result = r;
            } else if (same(r, b)) {
                result = l;
            } else {
                Resolution resolution;
                if (order == VectorClock.Order.AFTER) {
                    result = l;
                    resolution = Resolution.CLOCK_LOCAL;
                } else if (order == VectorClock.Order.BEFORE) {
                    result = r;
                    resolution = Resolution.CLOCK_REMOTE;
                } else {
                    result = combine(l, r);
                    resolution = Resolution.COMBINED;
                }
                conflicts.add(new FieldDecision(key, resolution, result == ABSENT ? null : result));
            }
            if (result != ABSENT) {
                merged.put(key, result);
            }
        }
        return new FieldMerge(merged, List.copyOf(conflicts));
    }

    /**
     * Führt die {@link PersistentAccess}-Daten zweier Geräte verlustfrei in {@code target} zusammen:
     * Freischaltungen (CGs, Tracks, Endings, Achievements) und gelesene Zeilen werden vereinigt, Variablen
     * feldweise per {@link #mergeFields} gegen {@code base} gemergt. Variablen und gelesene Zeilen lassen sich
     * nur für {@link PersistentState} und {@link SimplePersistentAccess} aufzählen; für andere
     * Implementierungen werden nur die Freischalt-Mengen übernommen.
     *
     * @param base        gemeinsamer Vorgängerstand (oder {@code null})
     * @param local       lokale Daten
     * @param remote      entfernte Daten
     * @param localClock  lokale Vektoruhr
     * @param remoteClock entfernte Vektoruhr
     * @param target      Ziel (darf {@code local} sein)
     * @return Konfliktprotokoll der Variablen
     */
    public List<FieldDecision> mergePersistent(PersistentAccess base, PersistentAccess local, PersistentAccess remote,
                                               VectorClock localClock, VectorClock remoteClock,
                                               PersistentAccess target) {
        Map<String, Object> baseVars = base == null ? Map.of() : variables(base);
        FieldMerge vars = mergeFields(baseVars, variables(local), variables(remote), localClock, remoteClock);
        Set<String> lines = new TreeSet<>(readLines(local));
        lines.addAll(readLines(remote));
        Set<String> cgs = union(local.getUnlockedCgs(), remote.getUnlockedCgs());
        Set<String> tracks = union(local.getUnlockedTracks(), remote.getUnlockedTracks());
        Set<String> endings = union(local.getUnlockedEndings(), remote.getUnlockedEndings());
        Set<String> achievements = union(local.getUnlockedAchievements(), remote.getUnlockedAchievements());
        vars.state().forEach(target::set);
        lines.forEach(target::markLineRead);
        cgs.forEach(target::unlockCg);
        tracks.forEach(target::unlockTrack);
        endings.forEach(target::unlockEnding);
        achievements.forEach(target::unlockAchievement);
        return vars.conflicts();
    }

    private static Map<String, Object> variables(PersistentAccess access) {
        if (access instanceof PersistentState state) {
            return state.getDataSnapshot();
        }
        if (access instanceof SimplePersistentAccess simple) {
            return simple.getDataSnapshot();
        }
        return Map.of();
    }

    private static Set<String> readLines(PersistentAccess access) {
        if (access instanceof PersistentState state) {
            return state.getReadLines();
        }
        if (access instanceof SimplePersistentAccess simple) {
            return simple.getReadLines();
        }
        return Set.of();
    }

    private static Set<String> union(Set<String> a, Set<String> b) {
        Set<String> out = new TreeSet<>(a);
        out.addAll(b);
        return out;
    }

    private static Object lookup(Map<String, ?> map, String key) {
        return map.containsKey(key) ? map.get(key) : ABSENT;
    }

    private static boolean same(Object a, Object b) {
        return Objects.deepEquals(a, b);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object combine(Object l, Object r) {
        if (l == ABSENT || l == null) {
            return r;
        }
        if (r == ABSENT || r == null) {
            return l;
        }
        if (l instanceof Boolean lb && r instanceof Boolean rb) {
            return lb || rb;
        }
        if (l instanceof Number ln && r instanceof Number rn) {
            boolean integral = isIntegral(ln) && isIntegral(rn);
            int cmp = integral ? Long.compare(ln.longValue(), rn.longValue())
                    : Double.compare(ln.doubleValue(), rn.doubleValue());
            if (cmp == 0) {
                cmp = l.getClass().getName().compareTo(r.getClass().getName());
            }
            return cmp >= 0 ? l : r;
        }
        if (l instanceof byte[] lbytes && r instanceof byte[] rbytes) {
            return Arrays.compareUnsigned(lbytes, rbytes) >= 0 ? l : r;
        }
        if (l.getClass() == r.getClass() && l instanceof Comparable comparable) {
            return comparable.compareTo(r) >= 0 ? l : r;
        }
        return String.valueOf(l).compareTo(String.valueOf(r)) >= 0 ? l : r;
    }

    private static boolean isIntegral(Number n) {
        return n instanceof Integer || n instanceof Long || n instanceof Short || n instanceof Byte;
    }
}
