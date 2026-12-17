package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Verschachtelte gewichtete Loot-Tabellen mit Garantie-, Bedingungs- und Pity-Logik ({@code #4046}).
 *
 * <p>Ein {@link #roll} ist eine Ziehung. Ein Eintrag mit {@link Kind#TABLE} zieht rekursiv aus einer Unter-Tabelle.
 * {@code guaranteed}-Einträge fallen bei jeder Ziehung aus. Einträge mit {@code requiredFlag} erscheinen nur, wenn
 * das Flag gesetzt ist (z. B. Quest aktiv). Ein Pity-Limit {@code n} garantiert den Drop spätestens bei der n-ten
 * Ziehung ohne vorherigen Drop; danach startet der Zähler neu.
 */
public final class LootRoller {

    /** Maximale Verschachtelungstiefe, schützt vor zyklischen Tabellen. */
    public static final int MAX_DEPTH = 16;

    /** Art eines Eintrags. */
    public enum Kind {
        /** Direkter Item-Drop. */
        ITEM,
        /** Verweis auf eine andere Tabelle. */
        TABLE
    }

    /**
     * Gewichteter Eintrag einer Tabelle.
     *
     * @param kind         Art des Eintrags
     * @param target       Item-ID oder Tabellen-ID
     * @param weight       Gewicht ({@code >= 1})
     * @param guaranteed   {@code true}: fällt bei jeder Ziehung aus, ohne Gewichtung
     * @param requiredFlag Flag, das gesetzt sein muss; {@code null} für immer aktiv
     * @param pityLimit    Pity-Limit ({@code 0} = kein Pity; nur für {@link Kind#ITEM})
     */
    public record Node(Kind kind, String target, int weight, boolean guaranteed, String requiredFlag,
                       int pityLimit) {
        /** Prüft die Komponenten. */
        public Node {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(target, "target");
            if (weight < 1 || pityLimit < 0 || pityLimit > 0 && kind != Kind.ITEM) {
                throw new IllegalArgumentException("Ungültiger Loot-Eintrag " + target);
            }
        }
    }

    private final Map<String, List<Node>> tables = new HashMap<>();
    private final Map<String, Integer> misses = new HashMap<>();

    /** Erzeugt eine leere Loot-Umgebung. */
    public LootRoller() {
        // Leerer Startzustand.
    }

    /**
     * Registriert eine Tabelle.
     *
     * @param tableId Tabellen-ID
     * @param nodes   Einträge
     */
    public void register(String tableId, List<Node> nodes) {
        Objects.requireNonNull(tableId, "tableId");
        if (tables.putIfAbsent(tableId, List.copyOf(nodes)) != null) {
            throw new IllegalArgumentException("Tabelle bereits registriert: " + tableId);
        }
    }

    /**
     * Führt eine Ziehung aus.
     *
     * @param tableId Tabelle
     * @param flags   aktive Bedingungsflags
     * @param random  Zufallsquelle
     * @return gezogene Item-IDs (leer, wenn nichts fällt)
     */
    public List<String> roll(String tableId, Set<String> flags, SeededRandom random) {
        List<String> out = new ArrayList<>();
        rollInto(tableId, flags, random, 0, out);
        return List.copyOf(out);
    }

    private void rollInto(String tableId, Set<String> flags, SeededRandom random, int depth, List<String> out) {
        if (depth > MAX_DEPTH) {
            throw new IllegalStateException("Loot-Tabellen zu tief verschachtelt (Zyklus?): " + tableId);
        }
        List<Node> table = tables.get(tableId);
        if (table == null) {
            throw new IllegalArgumentException("Unbekannte Loot-Tabelle: " + tableId);
        }
        List<Node> active = new ArrayList<>();
        for (Node node : table) {
            if (node.requiredFlag() == null || flags.contains(node.requiredFlag())) {
                active.add(node);
            }
        }
        List<Node> weighted = new ArrayList<>();
        for (Node node : active) {
            if (node.guaranteed()) {
                out.add(node.target());
                if (node.kind() == Kind.TABLE) {
                    rollInto(node.target(), flags, random, depth + 1, out);
                }
            } else {
                weighted.add(node);
            }
        }
        Node chosen = pickWeighted(tableId, weighted, random);
        for (Node node : weighted) {
            if (node.pityLimit() > 0) {
                updatePity(tableId, node, node == chosen);
            }
        }
        if (chosen == null) {
            return;
        }
        if (chosen.kind() == Kind.ITEM) {
            out.add(chosen.target());
        } else {
            rollInto(chosen.target(), flags, random, depth + 1, out);
        }
    }

    private Node pickWeighted(String tableId, List<Node> candidates, SeededRandom random) {
        for (Node node : candidates) {
            if (node.pityLimit() > 0 && misses.getOrDefault(pityKey(tableId, node), 0) + 1 >= node.pityLimit()) {
                return node;
            }
        }
        long total = 0;
        for (Node node : candidates) {
            total += node.weight();
        }
        if (total == 0) {
            return null;
        }
        long pick = Math.floorMod(random.nextLong(), total);
        for (Node node : candidates) {
            pick -= node.weight();
            if (pick < 0) {
                return node;
            }
        }
        return null;
    }

    private void updatePity(String tableId, Node node, boolean dropped) {
        String key = pityKey(tableId, node);
        if (dropped) {
            misses.put(key, 0);
        } else {
            misses.merge(key, 1, Integer::sum);
        }
    }

    private static String pityKey(String tableId, Node node) {
        return tableId + '/' + node.target();
    }
}
