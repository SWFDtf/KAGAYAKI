package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableSet;
import java.util.Objects;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Gewichteter, gerichteter Property-Graph über {@link CharacterId}-Paare mit getrennten Achsen
 * ({@link RelationAxis}) und atomarem Delta-Log ({@code #4223}).
 *
 * <p>Werte sind Festkomma-{@code long}s ({@link #UNITS_PER_POINT} Einheiten pro Punkt) und werden auf
 * {@code [minUnits, maxUnits]} begrenzt. Jede {@link #apply(long, List)}-Transaktion wird vollständig validiert,
 * bevor sie wirkt, und mit den <em>tatsächlich</em> angewandten (ggf. begrenzten) Deltas protokolliert. Ein Rollback
 * subtrahiert genau diese ganzzahligen Deltas in umgekehrter Reihenfolge und stellt damit jeden früheren Zustand
 * bitgenau wieder her — ohne Rundung und ohne Drift.</p>
 */
public final class RelationshipGraph {

    /** Festkomma-Einheiten pro Beziehungspunkt. */
    public static final long UNITS_PER_POINT = 1_000_000L;
    /** Standard-Untergrenze ({@code -100} Punkte). */
    public static final long DEFAULT_MIN_UNITS = -100 * UNITS_PER_POINT;
    /** Standard-Obergrenze ({@code +100} Punkte). */
    public static final long DEFAULT_MAX_UNITS = 100 * UNITS_PER_POINT;

    /**
     * Gerichtetes Charakterpaar.
     *
     * @param from Quellcharakter
     * @param to   Zielcharakter
     */
    public record Edge(CharacterId from, CharacterId to) implements Comparable<Edge> {
        /** Prüft die Komponenten. */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }

        @Override
        public int compareTo(Edge o) {
            int c = from.compareTo(o.from);
            return c != 0 ? c : to.compareTo(o.to);
        }
    }

    /**
     * Unveränderliche Achsenwerte einer Kante in Festkomma-Einheiten.
     *
     * @param affection Zuneigung
     * @param trust     Vertrauen
     * @param rivalry   Rivalität
     * @param fear      Furcht
     */
    public record Weights(long affection, long trust, long rivalry, long fear) {
        /**
         * Liefert den Wert einer Achse.
         *
         * @param axis Achse
         * @return Wert in Festkomma-Einheiten
         */
        public long get(RelationAxis axis) {
            return switch (axis) {
                case AFFECTION -> affection;
                case TRUST -> trust;
                case RIVALRY -> rivalry;
                case FEAR -> fear;
            };
        }
    }

    /**
     * Protokollierte, atomar angewandte Transaktion.
     *
     * @param tick    Simulations-Tick
     * @param applied tatsächlich angewandte Deltas (nach Begrenzung)
     */
    public record Batch(long tick, List<RelationDelta> applied) {
        /** Kopiert die Deltaliste. */
        public Batch {
            applied = List.copyOf(applied);
        }
    }

    /**
     * Unveränderlicher Zustand (nur Kanten mit mindestens einem Wert ungleich 0, sortiert).
     *
     * @param tick    Tick des letzten angewandten Batches bzw. Save-Ticks
     * @param weights Kantengewichte
     */
    public record Snapshot(long tick, Map<Edge, Weights> weights) {
        /** Kopiert die Gewichte. */
        public Snapshot {
            weights = Collections.unmodifiableMap(new LinkedHashMap<>(weights));
        }
    }

    /**
     * Beobachter von Zustandsänderungen ({@code #4241}, {@code #4248}); Aufruf nach der Änderung in
     * Registrierungsreihenfolge.
     */
    public interface ChangeListener {
        /**
         * Eine Transaktion wurde angewandt.
         *
         * @param batch protokollierter Batch
         */
        void onApplied(Batch batch);

        /**
         * Mindestens ein Batch wurde zurückgenommen.
         *
         * @param tick Ziel-Tick des Rollbacks
         */
        void onRolledBack(long tick);
    }

    private final List<ChangeListener> listeners = new ArrayList<>();
    private final long minUnits;
    private final long maxUnits;
    private final TreeMap<Edge, long[]> values = new TreeMap<>();
    private final List<Batch> log = new ArrayList<>();
    private final NavigableSet<Long> saveTicks = new TreeSet<>();
    private long currentTick = Long.MIN_VALUE;

    /** Erzeugt einen leeren Graphen mit den Standardgrenzen ±100 Punkte. */
    public RelationshipGraph() {
        this(DEFAULT_MIN_UNITS, DEFAULT_MAX_UNITS);
    }

    /**
     * Erzeugt einen leeren Graphen mit eigenen Grenzen.
     *
     * @param minUnits Untergrenze in Festkomma-Einheiten (≤ 0)
     * @param maxUnits Obergrenze in Festkomma-Einheiten (≥ 0)
     */
    public RelationshipGraph(long minUnits, long maxUnits) {
        if (minUnits > 0 || maxUnits < 0) {
            throw new IllegalArgumentException("Grenzen müssen 0 einschließen");
        }
        this.minUnits = minUnits;
        this.maxUnits = maxUnits;
    }

    /**
     * Registriert einen Beobachter.
     *
     * @param listener Beobachter
     */
    public void addChangeListener(ChangeListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Wendet eine Transaktion atomar an: entweder alle Deltas oder keines.
     *
     * @param tick   Simulations-Tick (monoton nicht fallend)
     * @param deltas Deltas in Anwendungsreihenfolge
     * @return protokollierter Batch mit den tatsächlich angewandten Deltas
     * @throws IllegalArgumentException bei rückläufigem Tick oder ungültigen Deltas (Zustand unverändert)
     */
    public Batch apply(long tick, List<RelationDelta> deltas) {
        Objects.requireNonNull(deltas, "deltas");
        if (tick < currentTick) {
            throw new IllegalArgumentException("Tick " + tick + " liegt vor dem aktuellen Tick " + currentTick);
        }
        Map<Edge, long[]> staged = new TreeMap<>();
        List<RelationDelta> applied = new ArrayList<>(deltas.size());
        for (RelationDelta d : deltas) {
            if (d == null) {
                throw new IllegalArgumentException("null-Delta in Transaktion");
            }
            Edge edge = new Edge(d.from(), d.to());
            long[] row = staged.computeIfAbsent(edge, e -> {
                long[] existing = values.get(e);
                return existing == null ? new long[RelationAxis.values().length] : existing.clone();
            });
            int axis = d.axis().ordinal();
            long before = row[axis];
            long after = clamp(saturatingAdd(before, d.amount()));
            row[axis] = after;
            applied.add(new RelationDelta(d.from(), d.to(), d.axis(), after - before));
        }
        for (Map.Entry<Edge, long[]> e : staged.entrySet()) {
            store(e.getKey(), e.getValue());
        }
        Batch batch = new Batch(tick, applied);
        log.add(batch);
        currentTick = tick;
        for (ChangeListener listener : List.copyOf(listeners)) {
            listener.onApplied(batch);
        }
        return batch;
    }

    /**
     * Markiert den aktuellen Zustand als Spielstand-Tick.
     *
     * @param tick Save-Tick (≥ Tick des letzten Batches)
     */
    public void markSaveTick(long tick) {
        if (tick < currentTick) {
            throw new IllegalArgumentException("Save-Tick " + tick + " liegt vor " + currentTick);
        }
        saveTicks.add(tick);
        currentTick = tick;
    }

    /**
     * Setzt den Graphen auf den Zustand am Ende von {@code tick} zurück (alle Batches mit größerem Tick werden
     * exakt invertiert und aus dem Log entfernt; spätere Save-Ticks verfallen).
     *
     * @param tick Ziel-Tick
     * @return Anzahl rückgängig gemachter Batches
     */
    public int rollbackTo(long tick) {
        int undone = 0;
        while (!log.isEmpty() && log.get(log.size() - 1).tick() > tick) {
            Batch batch = log.remove(log.size() - 1);
            List<RelationDelta> applied = batch.applied();
            for (int i = applied.size() - 1; i >= 0; i--) {
                RelationDelta d = applied.get(i);
                Edge edge = new Edge(d.from(), d.to());
                long[] row = values.get(edge);
                long[] copy = row == null ? new long[RelationAxis.values().length] : row.clone();
                copy[d.axis().ordinal()] = Math.subtractExact(copy[d.axis().ordinal()], d.amount());
                store(edge, copy);
            }
            undone++;
        }
        saveTicks.tailSet(tick, false).clear();
        currentTick = Math.min(currentTick, tick);
        if (undone > 0) {
            for (ChangeListener listener : List.copyOf(listeners)) {
                listener.onRolledBack(tick);
            }
        }
        return undone;
    }

    /**
     * Setzt auf einen markierten Spielstand-Tick zurück.
     *
     * @param saveTick zuvor mit {@link #markSaveTick(long)} markierter Tick
     * @return Anzahl rückgängig gemachter Batches
     * @throws IllegalArgumentException wenn der Tick kein Save-Tick ist
     */
    public int rollbackToSave(long saveTick) {
        if (!saveTicks.contains(saveTick)) {
            throw new IllegalArgumentException("kein Save-Tick: " + saveTick);
        }
        return rollbackTo(saveTick);
    }

    /**
     * Liefert einen Achsenwert in Festkomma-Einheiten (0 für unbekannte Kanten).
     *
     * @param from Quellcharakter
     * @param to   Zielcharakter
     * @param axis Achse
     * @return Wert
     */
    public long value(CharacterId from, CharacterId to, RelationAxis axis) {
        long[] row = values.get(new Edge(from, to));
        return row == null ? 0L : row[axis.ordinal()];
    }

    /**
     * Liefert einen Achsenwert in Punkten.
     *
     * @param from Quellcharakter
     * @param to   Zielcharakter
     * @param axis Achse
     * @return Wert in Punkten
     */
    public double points(CharacterId from, CharacterId to, RelationAxis axis) {
        return value(from, to, axis) / (double) UNITS_PER_POINT;
    }

    /**
     * Liefert alle ausgehenden Kanten eines Charakters.
     *
     * @param from Quellcharakter
     * @return Zielcharakter → Gewichte (sortiert)
     */
    public Map<CharacterId, Weights> outgoing(CharacterId from) {
        Map<CharacterId, Weights> result = new LinkedHashMap<>();
        for (Map.Entry<Edge, long[]> e : values.entrySet()) {
            if (e.getKey().from().equals(from)) {
                result.put(e.getKey().to(), weights(e.getValue()));
            }
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Liefert den aktuellen Zustand.
     *
     * @return Schnappschuss
     */
    public Snapshot snapshot() {
        Map<Edge, Weights> map = new LinkedHashMap<>();
        values.forEach((edge, row) -> map.put(edge, weights(row)));
        return new Snapshot(currentTick, map);
    }

    /**
     * Liefert das Delta-Log.
     *
     * @return unveränderliche Batch-Liste
     */
    public List<Batch> log() {
        return List.copyOf(log);
    }

    /**
     * Liefert die markierten Save-Ticks.
     *
     * @return aufsteigend sortierte Save-Ticks
     */
    public List<Long> saveTicks() {
        return List.copyOf(saveTicks);
    }

    /**
     * Liefert den aktuellen Tick.
     *
     * @return Tick oder {@link Long#MIN_VALUE} vor der ersten Transaktion
     */
    public long currentTick() {
        return currentTick;
    }

    private void store(Edge edge, long[] row) {
        for (long v : row) {
            if (v != 0L) {
                values.put(edge, row);
                return;
            }
        }
        values.remove(edge);
    }

    private long clamp(long v) {
        return Math.max(minUnits, Math.min(maxUnits, v));
    }

    private static long saturatingAdd(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return r;
    }

    private static Weights weights(long[] row) {
        return new Weights(row[0], row[1], row[2], row[3]);
    }
}
