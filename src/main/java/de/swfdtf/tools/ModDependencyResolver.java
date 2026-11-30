package de.swfdtf.tools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * PubGrub-Abhängigkeits-Resolver für Mods und Plugins mit SemVer-2.0.0-Bereichen sowie {@code conflicts}- und
 * {@code provides}-Regeln ({@code #2825}).
 *
 * <p>Implementiert den PubGrub-Algorithmus (Weizenbaum, 2018): Inkompatibilitäten, Unit-Propagation über eine
 * partielle Lösung mit Entscheidungsebenen, konfliktgetriebenes Lernen mit Rücksprung (Backjumping) und eine
 * Erklärung aus dem Ableitungsbaum. Der Suchraum ist endlich (alle bekannten Releases); ein Term ist daher eine
 * Bitmenge über „nicht ausgewählt“ ({@code Bit 0}) und die Versionen eines Pakets — positive Terme schließen
 * „nicht ausgewählt“ aus, negative ein. Ergebnisse sind deterministisch (feste Iterationsreihenfolgen, Paketwahl
 * nach wenigsten Kandidaten und Name, höchste passende Version zuerst) und zyklusfest (Zyklen im
 * Abhängigkeitsgraphen sind bloße Inkompatibilitäten, es gibt keine Rekursion über Abhängigkeiten).</p>
 *
 * <p>{@code provides}: Stellt Mod {@code X 2.0.0} das virtuelle Paket {@code api 1.1.0} bereit, wird
 * {@code api 1.1.0 (via X 2.0.0)} eine eigene Kandidatenversion von {@code api}, die {@code X 2.0.0} erfordert.
 * Gibt es einen echten Mod gleichen Namens, konkurrieren beide Kandidatenarten.</p>
 */
public final class ModDependencyResolver {

    /**
     * Ein verfügbares Release eines Mods.
     *
     * @param id        Mod-Kennung
     * @param version   Version
     * @param depends   Abhängigkeiten: Mod-Kennung → SemVer-Bereich
     * @param conflicts Konflikte: Mod-Kennung → SemVer-Bereich der unverträglichen Versionen
     * @param provides  bereitgestellte virtuelle Pakete: Kennung → Version
     */
    public record ModRelease(
            String id,
            SemVer.Version version,
            Map<String, String> depends,
            Map<String, String> conflicts,
            Map<String, String> provides
    ) {

        /**
         * Validiert und kopiert die Felder (sortiert für deterministische Iteration).
         *
         * @param id        Mod-Kennung
         * @param version   Version
         * @param depends   Abhängigkeiten
         * @param conflicts Konflikte
         * @param provides  virtuelle Pakete
         */
        public ModRelease {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(version, "version");
            if (id.isBlank() || id.equals(ROOT_NAME)) {
                throw new IllegalArgumentException("Ungültige Mod-Kennung: " + id);
            }
            depends = Collections.unmodifiableMap(new TreeMap<>(depends));
            conflicts = Collections.unmodifiableMap(new TreeMap<>(conflicts));
            provides = Collections.unmodifiableMap(new TreeMap<>(provides));
        }

        /**
         * Kurzform ohne Konflikte und virtuelle Pakete.
         *
         * @param id      Mod-Kennung
         * @param version Versionstext
         * @param depends Abhängigkeiten
         * @return Release
         */
        public static ModRelease of(String id, String version, Map<String, String> depends) {
            return new ModRelease(id, SemVer.Version.parse(version), depends, Map.of(), Map.of());
        }
    }

    /** Ergebnis einer Auflösung. */
    public sealed interface Result permits Solved, Unsolvable {
    }

    /**
     * Erfolgreiche Auflösung.
     *
     * @param selection gewählte Version je Mod (sortiert, ohne virtuelle Pakete)
     * @param decisions Anzahl Entscheidungen
     * @param conflicts Anzahl gelöster Konflikte (gelernte Inkompatibilitäten)
     */
    public record Solved(Map<String, SemVer.Version> selection, int decisions, int conflicts) implements Result {
    }

    /**
     * Unlösbare Anforderungen mit menschenlesbarer Erklärungskette.
     *
     * @param explanation nummerierte Begründungszeilen; die letzte endet mit „version solving failed“
     */
    public record Unsolvable(List<String> explanation) implements Result {

        /**
         * Liefert die Erklärung als mehrzeiligen Text.
         *
         * @return Erklärung
         */
        public String message() {
            return String.join("\n", explanation);
        }
    }

    private static final String ROOT_NAME = "$root";

    private final Map<String, List<ModRelease>> releases = new TreeMap<>();
    private final Map<String, List<ModRelease>> providers = new TreeMap<>();

    /**
     * Erzeugt einen Resolver über die verfügbaren Releases.
     *
     * @param available alle bekannten Releases (doppelte {@code id@version} sind unzulässig)
     */
    public ModDependencyResolver(Collection<ModRelease> available) {
        Set<String> seen = new HashSet<>();
        for (ModRelease release : available) {
            if (!seen.add(release.id() + "@" + release.version())) {
                throw new IllegalArgumentException("Doppeltes Release: " + release.id() + "@" + release.version());
            }
            releases.computeIfAbsent(release.id(), k -> new ArrayList<>()).add(release);
            for (String virtual : release.provides().keySet()) {
                providers.computeIfAbsent(virtual, k -> new ArrayList<>()).add(release);
            }
        }
    }

    /**
     * Löst die angeforderten Mods auf.
     *
     * @param requirements Mod-Kennung → SemVer-Bereich
     * @return {@link Solved} oder {@link Unsolvable}
     */
    public Result resolve(Map<String, String> requirements) {
        return new Solver(new TreeMap<>(requirements)).run();
    }

    // ------------------------------------------------------------------------------------------------------------

    /** Eine Kandidatenversion eines Pakets. */
    private record Candidate(SemVer.Version version, ModRelease release, ModRelease provider) {

        String label() {
            return provider == null ? version.toString()
                    : version + " (via " + provider.id() + " " + provider.version() + ")";
        }
    }

    private static final class Pkg {
        final String name;
        final int index;
        final List<Candidate> candidates = new ArrayList<>();
        final BitSet versionsMask = new BitSet();

        Pkg(String name, int index) {
            this.name = name;
            this.index = index;
        }

        int domainSize() {
            return candidates.size() + 1;
        }
    }

    private record Term(int pkg, BitSet set) {

        boolean positive() {
            return !set.get(0);
        }
    }

    private static final class Incompat {
        final List<Term> terms;
        final String description;
        final Incompat cause1;
        final Incompat cause2;

        Incompat(List<Term> terms, String description, Incompat cause1, Incompat cause2) {
            this.terms = terms;
            this.description = description;
            this.cause1 = cause1;
            this.cause2 = cause2;
        }

        boolean derived() {
            return cause1 != null;
        }
    }

    private static final class Assignment {
        final Term term;
        final int level;
        final Incompat cause;
        final int index;

        Assignment(Term term, int level, Incompat cause, int index) {
            this.term = term;
            this.level = level;
            this.cause = cause;
            this.index = index;
        }
    }

    private enum Relation { SATISFIED, CONTRADICTED, INCONCLUSIVE }

    private final class Solver {
        private final Map<String, String> requirements;
        private final List<Pkg> pkgs = new ArrayList<>();
        private final Map<String, Pkg> byName = new HashMap<>();
        private final Map<Integer, List<Incompat>> incompatsByPkg = new HashMap<>();
        private final Set<Long> expanded = new HashSet<>();
        private final List<Assignment> assignments = new ArrayList<>();
        private BitSet[] accumulated;
        private int[] decided;
        private int level;
        private int decisions;
        private int learned;

        Solver(Map<String, String> requirements) {
            this.requirements = requirements;
        }

        Result run() {
            Pkg root = pkg(ROOT_NAME);
            root.candidates.add(new Candidate(SemVer.Version.parse("0.0.0"), null, null));
            root.versionsMask.set(1);
            for (String id : releases.keySet()) {
                pkg(id);
            }
            for (String id : providers.keySet()) {
                pkg(id);
            }
            for (Pkg p : List.copyOf(pkgs)) {
                if (p.index == 0) {
                    continue;
                }
                for (ModRelease r : releases.getOrDefault(p.name, List.of())) {
                    p.candidates.add(new Candidate(r.version(), r, null));
                    r.depends().keySet().forEach(this::pkg);
                    r.conflicts().keySet().forEach(this::pkg);
                }
                for (ModRelease r : providers.getOrDefault(p.name, List.of())) {
                    p.candidates.add(new Candidate(SemVer.Version.parse(r.provides().get(p.name)), null, r));
                }
                p.candidates.sort((a, b) -> {
                    int c = a.version().compareTo(b.version());
                    if (c != 0) {
                        return c;
                    }
                    String pa = a.provider() == null ? "" : a.provider().id();
                    String pb = b.provider() == null ? "" : b.provider().id();
                    return pa.compareTo(pb);
                });
                p.versionsMask.set(1, p.candidates.size() + 1);
            }
            requirements.keySet().forEach(this::pkg);
            accumulated = new BitSet[pkgs.size()];
            decided = new int[pkgs.size()];
            java.util.Arrays.fill(decided, -1);

            BitSet notRoot = full(root);
            notRoot.clear(1);
            addIncompat(new Incompat(List.of(new Term(0, notRoot)), "the requested mod set is required", null, null));
            int next = 0;
            try {
                while (next >= 0) {
                    propagate(next);
                    next = choosePackageVersion();
                }
            } catch (SolveFailure failure) {
                return new Unsolvable(explain(failure.incompat));
            }
            Map<String, SemVer.Version> selection = new TreeMap<>();
            for (Pkg p : pkgs) {
                if (p.index != 0 && decided[p.index] > 0) {
                    Candidate c = p.candidates.get(decided[p.index] - 1);
                    if (c.provider() == null) {
                        selection.put(p.name, c.version());
                    }
                }
            }
            return new Solved(Collections.unmodifiableMap(selection), decisions, learned);
        }

        private Pkg pkg(String name) {
            Pkg existing = byName.get(name);
            if (existing != null) {
                return existing;
            }
            Pkg created = new Pkg(name, pkgs.size());
            pkgs.add(created);
            byName.put(name, created);
            if (accumulated != null) {
                throw new IllegalStateException("Paketliste nach Start verändert");
            }
            return created;
        }

        private BitSet full(Pkg p) {
            BitSet b = new BitSet();
            b.set(0, p.domainSize());
            return b;
        }

        private BitSet rangeSet(Pkg p, SemVer.Range range) {
            BitSet b = new BitSet();
            for (int i = 0; i < p.candidates.size(); i++) {
                if (range.contains(p.candidates.get(i).version())) {
                    b.set(i + 1);
                }
            }
            return b;
        }

        private BitSet complement(Term t) {
            BitSet b = full(pkgs.get(t.pkg()));
            b.andNot(t.set());
            return b;
        }

        // ---- Inkompatibilitäten --------------------------------------------------------------------------------

        /** Baut eine Inkompatibilität; immer erfüllte Terme entfallen, nie erfüllbare verwerfen sie ganz. */
        private Incompat incompat(List<Term> raw, String description, Incompat c1, Incompat c2) {
            Map<Integer, BitSet> merged = new LinkedHashMap<>();
            for (Term t : raw) {
                merged.merge(t.pkg(), (BitSet) t.set().clone(), (a, b) -> {
                    a.and(b);
                    return a;
                });
            }
            List<Term> terms = new ArrayList<>();
            for (Map.Entry<Integer, BitSet> e : merged.entrySet()) {
                BitSet set = e.getValue();
                if (set.isEmpty()) {
                    return null;
                }
                if (set.cardinality() < pkgs.get(e.getKey()).domainSize()) {
                    terms.add(new Term(e.getKey(), set));
                }
            }
            return new Incompat(List.copyOf(terms), description, c1, c2);
        }

        private void addIncompat(Incompat inc) {
            if (inc == null) {
                return;
            }
            for (Term t : inc.terms) {
                incompatsByPkg.computeIfAbsent(t.pkg(), k -> new ArrayList<>()).add(inc);
            }
        }

        private List<Incompat> releaseIncompats(Pkg p, int bit) {
            List<Incompat> out = new ArrayList<>();
            BitSet self = new BitSet();
            self.set(bit);
            Term selfTerm = new Term(p.index, self);
            String who = p.index == 0 ? "the requested mod set" : p.name + " " + p.candidates.get(bit - 1).label();
            Map<String, String> depends;
            Map<String, String> conflicts = Map.of();
            if (p.index == 0) {
                depends = requirements;
            } else {
                Candidate c = p.candidates.get(bit - 1);
                if (c.provider() != null) {
                    BitSet providerBits = new BitSet();
                    Pkg provider = byName.get(c.provider().id());
                    for (int i = 0; i < provider.candidates.size(); i++) {
                        if (provider.candidates.get(i).release() == c.provider()) {
                            providerBits.set(i + 1);
                        }
                    }
                    Term need = new Term(provider.index, providerBits);
                    out.add(incompat(List.of(selfTerm, new Term(provider.index, complement(need))),
                            who + " is provided by " + provider.name + " " + c.provider().version(), null, null));
                    return out;
                }
                depends = c.release().depends();
                conflicts = c.release().conflicts();
            }
            for (Map.Entry<String, String> dep : depends.entrySet()) {
                Pkg target = byName.get(dep.getKey());
                SemVer.Range range = SemVer.Range.parse(dep.getValue());
                Term wanted = new Term(target.index, rangeSet(target, range));
                String text = who + (p.index == 0 ? " requires " : " depends on ") + target.name + " " + range
                        + (wanted.set().isEmpty() ? ", which is not available" : "");
                Incompat inc = incompat(List.of(selfTerm, new Term(target.index, complement(wanted))), text,
                        null, null);
                out.add(inc);
            }
            for (Map.Entry<String, String> conflict : conflicts.entrySet()) {
                Pkg target = byName.get(conflict.getKey());
                SemVer.Range range = SemVer.Range.parse(conflict.getValue());
                out.add(incompat(List.of(selfTerm, new Term(target.index, rangeSet(target, range))),
                        who + " conflicts with " + target.name + " " + range, null, null));
            }
            out.removeIf(Objects::isNull);
            return out;
        }

        // ---- Partielle Lösung ----------------------------------------------------------------------------------

        private BitSet acc(int pkg) {
            BitSet a = accumulated[pkg];
            return a != null ? a : full(pkgs.get(pkg));
        }

        private Relation relation(Term t) {
            BitSet a = acc(t.pkg());
            BitSet inter = (BitSet) a.clone();
            inter.and(t.set());
            if (inter.isEmpty()) {
                return Relation.CONTRADICTED;
            }
            return inter.equals(a) ? Relation.SATISFIED : Relation.INCONCLUSIVE;
        }

        private void assign(Term t, Incompat cause) {
            assignments.add(new Assignment(t, level, cause, assignments.size()));
            BitSet a = (BitSet) acc(t.pkg()).clone();
            a.and(t.set());
            accumulated[t.pkg()] = a;
            if (cause == null) {
                decided[t.pkg()] = t.set().nextSetBit(0);
            }
        }

        private Assignment satisfier(Term t) {
            BitSet running = full(pkgs.get(t.pkg()));
            for (Assignment a : assignments) {
                if (a.term.pkg() != t.pkg()) {
                    continue;
                }
                running.and(a.term.set());
                BitSet outside = (BitSet) running.clone();
                outside.andNot(t.set());
                if (outside.isEmpty()) {
                    return a;
                }
            }
            throw new IllegalStateException("Term nicht erfüllt: " + render(t));
        }

        private void backtrack(int toLevel) {
            while (!assignments.isEmpty() && assignments.get(assignments.size() - 1).level > toLevel) {
                assignments.remove(assignments.size() - 1);
            }
            java.util.Arrays.fill(accumulated, null);
            java.util.Arrays.fill(decided, -1);
            for (Assignment a : assignments) {
                BitSet acc = (BitSet) acc(a.term.pkg()).clone();
                acc.and(a.term.set());
                accumulated[a.term.pkg()] = acc;
                if (a.cause == null) {
                    decided[a.term.pkg()] = a.term.set().nextSetBit(0);
                }
            }
            level = toLevel;
        }

        // ---- PubGrub-Kern --------------------------------------------------------------------------------------

        private void propagate(int start) {
            Deque<Integer> changed = new ArrayDeque<>();
            changed.add(start);
            while (!changed.isEmpty()) {
                int pkg = changed.poll();
                List<Incompat> list = incompatsByPkg.getOrDefault(pkg, List.of());
                for (int i = list.size() - 1; i >= 0; i--) {
                    Incompat inc = list.get(i);
                    int result = propagateIncompat(inc);
                    if (result == -2) {
                        Incompat rootCause = resolveConflict(inc);
                        changed.clear();
                        int derived = propagateIncompat(rootCause);
                        if (derived < 0) {
                            throw new IllegalStateException("Gelernte Inkompatibilität propagiert nicht");
                        }
                        changed.add(derived);
                        break;
                    } else if (result >= 0 && !changed.contains(result)) {
                        changed.add(result);
                    }
                }
            }
        }

        /** Liefert -1 (nichts), -2 (Konflikt) oder das Paket der abgeleiteten Zuweisung. */
        private int propagateIncompat(Incompat inc) {
            Term unsatisfied = null;
            for (Term t : inc.terms) {
                Relation r = relation(t);
                if (r == Relation.CONTRADICTED) {
                    return -1;
                }
                if (r == Relation.INCONCLUSIVE) {
                    if (unsatisfied != null) {
                        return -1;
                    }
                    unsatisfied = t;
                }
            }
            if (unsatisfied == null) {
                return -2;
            }
            assign(new Term(unsatisfied.pkg(), complement(unsatisfied)), inc);
            return unsatisfied.pkg();
        }

        private boolean isFailure(Incompat inc) {
            return inc.terms.isEmpty() || (inc.terms.size() == 1 && inc.terms.get(0).pkg() == 0
                    && inc.terms.get(0).positive());
        }

        private Incompat resolveConflict(Incompat conflict) {
            Incompat inc = conflict;
            boolean created = false;
            while (!isFailure(inc)) {
                Term mostRecentTerm = null;
                Assignment mostRecent = null;
                BitSet difference = null;
                int previousLevel = 1;
                for (Term t : inc.terms) {
                    Assignment s = satisfier(t);
                    if (mostRecent == null) {
                        mostRecentTerm = t;
                        mostRecent = s;
                    } else if (mostRecent.index < s.index) {
                        previousLevel = Math.max(previousLevel, mostRecent.level);
                        mostRecentTerm = t;
                        mostRecent = s;
                        difference = null;
                    } else {
                        previousLevel = Math.max(previousLevel, s.level);
                    }
                    if (mostRecentTerm == t) {
                        BitSet diff = (BitSet) mostRecent.term.set().clone();
                        diff.andNot(t.set());
                        difference = diff.isEmpty() ? null : diff;
                        if (difference != null) {
                            Term inverse = new Term(t.pkg(), complement(new Term(t.pkg(), difference)));
                            previousLevel = Math.max(previousLevel, satisfier(inverse).level);
                        }
                    }
                }
                if (previousLevel < mostRecent.level || mostRecent.cause == null) {
                    backtrack(previousLevel);
                    if (created) {
                        addIncompat(inc);
                    }
                    return inc;
                }
                List<Term> terms = new ArrayList<>();
                for (Term t : inc.terms) {
                    if (t != mostRecentTerm) {
                        terms.add(t);
                    }
                }
                for (Term t : mostRecent.cause.terms) {
                    if (t.pkg() != mostRecent.term.pkg()) {
                        terms.add(t);
                    }
                }
                if (difference != null) {
                    int pkg = mostRecent.term.pkg();
                    terms.add(new Term(pkg, complement(new Term(pkg, difference))));
                }
                Incompat next = incompat(terms, null, inc, mostRecent.cause);
                if (next == null) {
                    throw new IllegalStateException("Abgeleitete Inkompatibilität ist leer erfüllbar");
                }
                inc = next;
                created = true;
                learned++;
            }
            throw new SolveFailure(inc);
        }

        /** Liefert das nächste Paket zur Propagation oder -1, wenn die Lösung vollständig ist. */
        private int choosePackageVersion() {
            Pkg best = null;
            int bestCount = Integer.MAX_VALUE;
            for (Pkg p : pkgs) {
                BitSet a = accumulated[p.index];
                if (a == null || a.get(0) || decided[p.index] >= 0) {
                    continue;
                }
                int count = a.cardinality();
                if (count < bestCount || (count == bestCount && p.name.compareTo(best.name) < 0)) {
                    best = p;
                    bestCount = count;
                }
            }
            if (best == null) {
                return -1;
            }
            BitSet allowed = accumulated[best.index];
            int bit = allowed.previousSetBit(best.domainSize() - 1);
            if (bit <= 0) {
                throw new IllegalStateException("Positiver Term ohne Kandidaten: " + best.name);
            }
            List<Incompat> deps = releaseIncompats(best, bit);
            boolean conflict = false;
            long key = ((long) best.index << 32) | bit;
            boolean first = expanded.add(key);
            for (Incompat inc : deps) {
                if (first) {
                    addIncompat(inc);
                }
                boolean othersSatisfied = true;
                for (Term t : inc.terms) {
                    if (t.pkg() != best.index && relation(t) != Relation.SATISFIED) {
                        othersSatisfied = false;
                        break;
                    }
                }
                conflict |= othersSatisfied;
            }
            if (!conflict) {
                level++;
                decisions++;
                BitSet single = new BitSet();
                single.set(bit);
                assign(new Term(best.index, single), null);
            }
            return best.index;
        }

        // ---- Erklärung -----------------------------------------------------------------------------------------

        private List<String> explain(Incompat failure) {
            List<String> lines = new ArrayList<>();
            Map<Incompat, Integer> numbers = new IdentityHashMap<>();
            if (!failure.derived()) {
                lines.add("Because " + describe(failure) + ", version solving failed.");
                return lines;
            }
            visit(failure, lines, numbers, true);
            return List.copyOf(lines);
        }

        private void visit(Incompat inc, List<String> lines, Map<Incompat, Integer> numbers, boolean last) {
            for (Incompat cause : List.of(inc.cause1, inc.cause2)) {
                if (cause.derived() && !numbers.containsKey(cause)) {
                    visit(cause, lines, numbers, false);
                }
            }
            String conclusion = last ? "version solving failed" : describe(inc);
            int number = lines.size() + 1;
            lines.add(number + ". Because " + reference(inc.cause1, numbers) + " and "
                    + reference(inc.cause2, numbers) + ", " + conclusion + ".");
            numbers.put(inc, number);
        }

        private String reference(Incompat inc, Map<Incompat, Integer> numbers) {
            Integer n = numbers.get(inc);
            return n == null ? describe(inc) : describe(inc) + " (" + n + ")";
        }

        private String describe(Incompat inc) {
            if (inc.description != null) {
                return inc.description;
            }
            if (isFailure(inc)) {
                return "version solving failed";
            }
            List<String> positives = new ArrayList<>();
            List<String> negatives = new ArrayList<>();
            for (Term t : inc.terms) {
                if (t.positive()) {
                    positives.add(render(t));
                } else {
                    negatives.add(render(new Term(t.pkg(), complement(t))));
                }
            }
            if (positives.isEmpty()) {
                return String.join(" or ", negatives) + " is required";
            }
            if (negatives.isEmpty()) {
                return positives.size() == 1 ? positives.get(0) + " is forbidden"
                        : String.join(" and ", positives) + " are incompatible";
            }
            return String.join(" and ", positives) + (positives.size() == 1 ? " requires " : " require ")
                    + String.join(" or ", negatives);
        }

        private String render(Term t) {
            Pkg p = pkgs.get(t.pkg());
            if (p.index == 0) {
                return "the requested mod set";
            }
            BitSet versions = (BitSet) t.set().clone();
            versions.clear(0);
            if (versions.equals(p.versionsMask)) {
                return p.name + " (any version)";
            }
            List<String> parts = new ArrayList<>();
            int i = versions.nextSetBit(1);
            while (i >= 0) {
                int end = versions.nextClearBit(i) - 1;
                String from = p.candidates.get(i - 1).label();
                parts.add(end == i ? from : from + " - " + p.candidates.get(end - 1).label());
                i = versions.nextSetBit(end + 1);
            }
            return p.name + " " + (parts.isEmpty() ? "(no version)" : String.join(", ", parts));
        }
    }

    private static final class SolveFailure extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient Incompat incompat;

        SolveFailure(Incompat incompat) {
            super("version solving failed", null, false, false);
            this.incompat = incompat;
        }
    }
}
