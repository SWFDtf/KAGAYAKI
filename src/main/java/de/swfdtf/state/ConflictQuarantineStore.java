package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Quarantäne für unauflösbare Story-Divergenzen ({@code #2239}).
 *
 * <p>{@link #mergeOrQuarantine} führt zwei Timeline-Köpfe mit den Regeln der {@link FieldMergePolicyRegistry}
 * zusammen. Bleibt dabei ein {@link FieldMergePolicy#PROMPT_USER}-Konflikt offen, wird <em>kein</em> Merge-Knoten
 * geschrieben; stattdessen werden beide Spielstände unverändert als nebeneinander auswählbare Konflikt-Äste
 * (mit Gerät, Zeitstempel und Kapitelname) isoliert. Auch nach {@link #resolve} bleiben beide Äste im Archiv
 * erhalten; {@link #pinnedNodes()} liefert ihre Köpfe als Zusatzwurzeln für den
 * {@link TimelineGarbageCollector}, sodass kein Spielstand still verworfen wird. Alle Methoden sind
 * {@code synchronized}.</p>
 */
public final class ConflictQuarantineStore {

    /**
     * Ein konkurrierender Spielstand.
     *
     * @param deviceId    Gerät
     * @param head        Timeline-Kopf im DAG
     * @param clock       Vektoruhr
     * @param savedAt     Speicherzeitpunkt
     * @param chapterName Kapitelname zum Anzeigen
     */
    public record SaveVariant(String deviceId, ContentHash head, VectorClock clock, Instant savedAt,
                              String chapterName) {

        /**
         * Validiert die Variante.
         *
         * @param deviceId    Gerät
         * @param head        Kopf
         * @param clock       Uhr
         * @param savedAt     Zeitpunkt
         * @param chapterName Kapitel
         */
        public SaveVariant {
            Objects.requireNonNull(deviceId, "deviceId");
            Objects.requireNonNull(head, "head");
            Objects.requireNonNull(clock, "clock");
            Objects.requireNonNull(savedAt, "savedAt");
            Objects.requireNonNull(chapterName, "chapterName");
        }
    }

    /**
     * Auswählbarer Konflikt-Ast.
     *
     * @param branchId Ast-ID (Hex des Kopfes)
     * @param variant  Spielstand-Metadaten
     * @param state    vollständiger Zustand des Spielstands
     */
    public record ConflictBranch(String branchId, SaveVariant variant, Map<String, Object> state) {

        /**
         * Kopiert den Zustand.
         *
         * @param branchId Ast-ID
         * @param variant  Variante
         * @param state    Zustand
         */
        public ConflictBranch {
            state = Collections.unmodifiableMap(new LinkedHashMap<>(state));
        }

        /**
         * Anzeigetext für die Auswahl, z. B. {@code "Kapitel 3: Der Wald · 2026-12-01T10:00:00Z · handy"}.
         *
         * @return Beschriftung
         */
        public String label() {
            return variant.chapterName() + " · " + variant.savedAt() + " · " + variant.deviceId();
        }
    }

    /**
     * Eine isolierte Divergenz.
     *
     * @param conflictId     ID
     * @param base           gemeinsamer Vorfahr
     * @param fields         unaufgelöste Felder
     * @param branches       Konflikt-Äste, sortiert nach Zeitstempel
     * @param chosenBranchId gewählter Ast, solange offen leer
     */
    public record ConflictCase(String conflictId, Optional<ContentHash> base, List<String> fields,
                               List<ConflictBranch> branches, Optional<String> chosenBranchId) {

        /**
         * Kopiert die Listen.
         *
         * @param conflictId     ID
         * @param base           Basis
         * @param fields         Felder
         * @param branches       Äste
         * @param chosenBranchId gewählter Ast
         */
        public ConflictCase {
            fields = List.copyOf(fields);
            branches = List.copyOf(branches);
        }
    }

    /**
     * Ergebnis von {@link #mergeOrQuarantine}.
     *
     * @param head     neuer Kopf bei automatischem Merge, leer bei Quarantäne
     * @param merge    Policy-Merge-Ergebnis, leer bei Fast-Forward
     * @param conflict isolierte Divergenz, leer bei automatischem Merge
     */
    public record Outcome(Optional<ContentHash> head, Optional<FieldMergePolicyRegistry.PolicyMerge> merge,
                          Optional<ConflictCase> conflict) {

        /**
         * Ob die Divergenz isoliert wurde.
         *
         * @return {@code true} bei Quarantäne
         */
        public boolean quarantined() {
            return conflict.isPresent();
        }
    }

    private final MerkleTimelineDag dag;
    private final FieldMergePolicyRegistry policies;
    private final Map<String, ConflictCase> cases = new LinkedHashMap<>();

    /**
     * Erzeugt einen Store.
     *
     * @param dag      DAG mit beiden Historien
     * @param policies Konfliktregeln
     */
    public ConflictQuarantineStore(MerkleTimelineDag dag, FieldMergePolicyRegistry policies) {
        this.dag = Objects.requireNonNull(dag, "dag");
        this.policies = Objects.requireNonNull(policies, "policies");
    }

    /**
     * Führt zwei Spielstände zusammen oder isoliert sie bei {@code PROMPT_USER}-Konflikten.
     *
     * @param local  lokaler Spielstand
     * @param remote entfernter Spielstand
     * @return Ergebnis
     */
    public synchronized Outcome mergeOrQuarantine(SaveVariant local, SaveVariant remote) {
        ContentHash a = local.head();
        ContentHash b = remote.head();
        if (a.equals(b) || dag.ancestors(a).contains(b)) {
            return new Outcome(Optional.of(a), Optional.empty(), Optional.empty());
        }
        if (dag.ancestors(b).contains(a)) {
            return new Outcome(Optional.of(b), Optional.empty(), Optional.empty());
        }
        Optional<ContentHash> lca = dag.lowestCommonAncestor(a, b);
        Map<String, Object> base = lca.map(dag::state).orElse(Map.of());
        Map<String, Object> localState = dag.state(a);
        Map<String, Object> remoteState = dag.state(b);
        FieldMergePolicyRegistry.PolicyMerge merge = policies.merge(base,
                new FieldMergePolicyRegistry.Side(localState, local.clock(), local.savedAt().toEpochMilli()),
                new FieldMergePolicyRegistry.Side(remoteState, remote.clock(), remote.savedAt().toEpochMilli()));
        if (merge.needsUser()) {
            List<ConflictBranch> branches = new ArrayList<>(List.of(
                    new ConflictBranch(a.toHex(), local, localState),
                    new ConflictBranch(b.toHex(), remote, remoteState)));
            branches.sort(Comparator.comparing((ConflictBranch c) -> c.variant().savedAt())
                    .thenComparing(ConflictBranch::branchId));
            String id = conflictId(a, b);
            ConflictCase conflict = new ConflictCase(id, lca, merge.promptConflicts(), branches, Optional.empty());
            cases.putIfAbsent(id, conflict);
            return new Outcome(Optional.empty(), Optional.of(merge), Optional.of(cases.get(id)));
        }
        List<ContentHash> parents = new ArrayList<>(List.of(a, b));
        parents.sort(null);
        TimelineNode node = dag.commitState(merge.state(), parents, TimelineNode.ChoiceEdge.none("merge"));
        return new Outcome(Optional.of(node.id()), Optional.of(merge), Optional.empty());
    }

    /**
     * Offene Konflikte in Anlegereihenfolge.
     *
     * @return offene Fälle
     */
    public synchronized List<ConflictCase> pending() {
        return cases.values().stream().filter(c -> c.chosenBranchId().isEmpty()).toList();
    }

    /**
     * Alle Konflikte (offen und entschieden).
     *
     * @return Fälle
     */
    public synchronized List<ConflictCase> all() {
        return List.copyOf(cases.values());
    }

    /**
     * Nutzerentscheidung: wählt einen Ast als weiterzuspielenden Kopf. Der andere Ast bleibt archiviert.
     *
     * @param conflictId Konflikt
     * @param branchId   gewählter Ast
     * @return gewählter Ast
     */
    public synchronized ConflictBranch resolve(String conflictId, String branchId) {
        ConflictCase c = cases.get(conflictId);
        if (c == null) {
            throw new IllegalArgumentException("Unbekannter Konflikt: " + conflictId);
        }
        ConflictBranch chosen = c.branches().stream().filter(br -> br.branchId().equals(branchId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannter Ast: " + branchId));
        cases.put(conflictId, new ConflictCase(c.conflictId(), c.base(), c.fields(), c.branches(),
                Optional.of(branchId)));
        return chosen;
    }

    /**
     * Köpfe aller Konflikt-Äste (offen und archiviert) als GC-Wurzeln.
     *
     * @return Knoten-IDs
     */
    public synchronized Set<ContentHash> pinnedNodes() {
        Set<ContentHash> out = new HashSet<>();
        for (ConflictCase c : cases.values()) {
            for (ConflictBranch branch : c.branches()) {
                out.add(branch.variant().head());
            }
        }
        return out;
    }

    private static String conflictId(ContentHash a, ContentHash b) {
        String first = a.compareTo(b) <= 0 ? a.toHex() : b.toHex();
        String second = a.compareTo(b) <= 0 ? b.toHex() : a.toHex();
        return ContentHash.of((first + ":" + second).getBytes(StandardCharsets.UTF_8)).toHex().substring(0, 16);
    }
}
