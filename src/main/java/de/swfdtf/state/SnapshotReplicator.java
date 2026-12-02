package de.swfdtf.state;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Zustands-Replikation mit Delta-Kompression ({@code #5034}): Der {@link Server} sendet Snapshots als Delta
 * gegen den zuletzt vom jeweiligen Client bestätigten Snapshot, je Entität mit einer Feld-Dirty-Maske; der
 * {@link Client} rekonstruiert daraus den Zustand. Fehlt eine Bestätigung (oder liegt sie nicht mehr im
 * Verlauf), fällt der Server auf einen Vollsnapshot zurück. Felder mit {@link Replicated#ownerOnly()}
 * ({@code #5035}) werden ausschließlich an den besitzenden Client übertragen.
 *
 * <p>Wire-Format (Little Endian): {@code int tick, int baselineTick (-1 = voll), varint Entitätsanzahl,}
 * je Entität {@code varint id, varint Maske, Werte der gesetzten Bits in Feldbreite}, dann
 * {@code varint Anzahl entfernter Entitäten, varint ids}. Nicht thread-sicher; die Klassen gehören dem
 * jeweiligen Netzwerk-/Simulations-Thread.</p>
 */
public final class SnapshotReplicator {

    /** Anzahl der vorgehaltenen Snapshots je Seite. */
    public static final int HISTORY = 64;

    private SnapshotReplicator() {
    }

    private record Snapshot(Map<Integer, long[]> values, Map<Integer, Integer> owners) {
    }

    /**
     * Server-Seite: hält einen Snapshot-Verlauf und kodiert Deltas je Client.
     *
     * @param <T> replizierte Entitätsklasse
     */
    public static final class Server<T> {

        private final ReplicaAdapter<T> adapter;
        private final long allMask;
        private final long ownerOnlyMask;
        private final TreeMap<Integer, Snapshot> history = new TreeMap<>();
        private final Map<Integer, Integer> acked = new HashMap<>();
        private int lastTick;

        /**
         * Erzeugt den Server für einen Entitätstyp.
         *
         * @param adapter erzeugter {@link ReplicaAdapter}
         */
        public Server(ReplicaAdapter<T> adapter) {
            this.adapter = Objects.requireNonNull(adapter, "adapter");
            int count = adapter.fieldCount();
            this.allMask = count == 64 ? -1L : (1L << count) - 1;
            long ownerOnly = 0L;
            for (int i = 0; i < count; i++) {
                if (adapter.ownerOnly(i)) {
                    ownerOnly |= 1L << i;
                }
            }
            this.ownerOnlyMask = ownerOnly;
        }

        /**
         * Hält den aktuellen Weltzustand als neuen Snapshot fest.
         *
         * @param entities Entitäten nach ID
         * @param owners   besitzender Client je Entität (fehlende Einträge = kein Besitzer)
         * @return Tick-Nummer des Snapshots (streng aufsteigend ab 1)
         */
        public int record(Map<Integer, T> entities, Map<Integer, Integer> owners) {
            Map<Integer, long[]> values = new TreeMap<>();
            for (Map.Entry<Integer, T> e : entities.entrySet()) {
                long[] raw = new long[adapter.fieldCount()];
                adapter.extract(e.getValue(), raw);
                values.put(e.getKey(), raw);
            }
            lastTick++;
            history.put(lastTick, new Snapshot(values, Map.copyOf(owners)));
            while (history.size() > HISTORY) {
                history.pollFirstEntry();
            }
            return lastTick;
        }

        /**
         * Vermerkt die Bestätigung eines Snapshots durch einen Client (nur Fortschritt zählt).
         *
         * @param clientId Client
         * @param tick     bestätigte Tick-Nummer
         */
        public void ack(int clientId, int tick) {
            acked.merge(clientId, tick, Math::max);
        }

        /**
         * Kodiert den neuesten Snapshot als Delta gegen den letzten bestätigten (sonst voll).
         *
         * @param clientId Empfänger
         * @return Paket
         */
        public byte[] encode(int clientId) {
            int baseline = acked.getOrDefault(clientId, -1);
            return encodeAgainst(clientId, history.containsKey(baseline) ? baseline : -1);
        }

        /**
         * Kodiert den neuesten Snapshot vollständig (ohne Baseline).
         *
         * @param clientId Empfänger
         * @return Paket
         */
        public byte[] encodeFull(int clientId) {
            return encodeAgainst(clientId, -1);
        }

        private long visibleMask(Snapshot snapshot, int entityId, int clientId) {
            Integer owner = snapshot.owners().get(entityId);
            return owner != null && owner == clientId ? allMask : allMask & ~ownerOnlyMask;
        }

        private byte[] encodeAgainst(int clientId, int baselineTick) {
            Snapshot current = history.get(lastTick);
            if (current == null) {
                throw new IllegalStateException("no snapshot recorded");
            }
            Snapshot base = baselineTick < 0 ? null : history.get(baselineTick);
            Out out = new Out();
            out.writeInt(lastTick);
            out.writeInt(baselineTick);
            Out body = new Out();
            int changed = 0;
            for (Map.Entry<Integer, long[]> e : current.values().entrySet()) {
                int id = e.getKey();
                long[] now = e.getValue();
                long visible = visibleMask(current, id, clientId);
                long[] before = base == null ? null : base.values().get(id);
                long mask = visible;
                if (before != null) {
                    long beforeVisible = visibleMask(base, id, clientId);
                    mask = 0L;
                    for (int i = 0; i < now.length; i++) {
                        long had = (beforeVisible >>> i & 1L) != 0 ? before[i] : 0L;
                        if ((visible >>> i & 1L) != 0 && had != now[i]) {
                            mask |= 1L << i;
                        }
                    }
                    if (mask == 0L) {
                        continue;
                    }
                }
                changed++;
                body.writeVarLong(id);
                body.writeVarLong(mask);
                for (int i = 0; i < now.length; i++) {
                    if ((mask >>> i & 1L) != 0) {
                        body.writeFixed(now[i], adapter.fieldType(i).width());
                    }
                }
            }
            out.writeVarLong(changed);
            out.append(body);
            int removed = 0;
            Out removedIds = new Out();
            if (base != null) {
                for (Integer id : base.values().keySet()) {
                    if (!current.values().containsKey(id)) {
                        removed++;
                        removedIds.writeVarLong(id);
                    }
                }
            }
            out.writeVarLong(removed);
            out.append(removedIds);
            return out.toByteArray();
        }
    }

    /**
     * Client-Seite: wendet Pakete an und hält den bestätigten Zustandsverlauf.
     *
     * @param <T> replizierte Entitätsklasse
     */
    public static final class Client<T> {

        private final ReplicaAdapter<T> adapter;
        private final TreeMap<Integer, Map<Integer, long[]>> history = new TreeMap<>();
        private int latestTick = -1;

        /**
         * Erzeugt den Client für einen Entitätstyp.
         *
         * @param adapter erzeugter {@link ReplicaAdapter}
         */
        public Client(ReplicaAdapter<T> adapter) {
            this.adapter = Objects.requireNonNull(adapter, "adapter");
        }

        /**
         * Wendet ein Paket an. Veraltete Pakete (Tick &le; letzter angewandter) und Deltas gegen eine unbekannte
         * Baseline werden verworfen.
         *
         * @param packet Paket des Servers
         * @return angewandter Tick (zum Bestätigen) oder {@code -1}, wenn das Paket verworfen wurde
         * @throws IllegalArgumentException bei abgeschnittenem oder ungültigem Paket
         */
        public int apply(byte[] packet) {
            In in = new In(packet);
            int tick = in.readInt();
            int baselineTick = in.readInt();
            if (tick <= latestTick) {
                return -1;
            }
            Map<Integer, long[]> base = baselineTick < 0 ? Map.of() : history.get(baselineTick);
            if (base == null) {
                return -1;
            }
            Map<Integer, long[]> state = new TreeMap<>();
            for (Map.Entry<Integer, long[]> e : base.entrySet()) {
                state.put(e.getKey(), e.getValue().clone());
            }
            int count = adapter.fieldCount();
            long changed = in.readVarLong();
            for (long n = 0; n < changed; n++) {
                int id = (int) in.readVarLong();
                long mask = in.readVarLong();
                long[] values = state.computeIfAbsent(id, k -> new long[count]);
                for (int i = 0; i < count; i++) {
                    if ((mask >>> i & 1L) != 0) {
                        values[i] = in.readFixed(adapter.fieldType(i).width());
                    }
                }
            }
            long removed = in.readVarLong();
            for (long n = 0; n < removed; n++) {
                state.remove((int) in.readVarLong());
            }
            history.put(tick, state);
            while (history.size() > HISTORY) {
                history.pollFirstEntry();
            }
            latestTick = tick;
            return tick;
        }

        /**
         * Zuletzt angewandter Tick.
         *
         * @return Tick oder {@code -1}
         */
        public int latestTick() {
            return latestTick;
        }

        /**
         * Ids aller Entitäten des neuesten Zustands.
         *
         * @return aufsteigend sortierte IDs
         */
        public Set<Integer> entityIds() {
            Map<Integer, long[]> state = history.get(latestTick);
            return state == null ? Set.of() : new TreeSet<>(state.keySet());
        }

        /**
         * Schreibt den neuesten Zustand einer Entität in ein Objekt.
         *
         * @param entityId Entität
         * @param target   Zielobjekt
         * @return {@code true} wenn die Entität existiert
         */
        public boolean read(int entityId, T target) {
            Map<Integer, long[]> state = history.get(latestTick);
            long[] values = state == null ? null : state.get(entityId);
            if (values == null) {
                return false;
            }
            adapter.apply(values, target);
            return true;
        }
    }

    /** Wachsender Byte-Puffer (Little Endian). */
    private static final class Out {
        private byte[] buffer = new byte[64];
        private int length;

        private void ensure(int extra) {
            if (length + extra > buffer.length) {
                buffer = Arrays.copyOf(buffer, Math.max(buffer.length * 2, length + extra));
            }
        }

        void writeInt(int value) {
            writeFixed(value & 0xFFFFFFFFL, 4);
        }

        void writeFixed(long value, int width) {
            ensure(width);
            for (int i = 0; i < width; i++) {
                buffer[length++] = (byte) (value >>> 8 * i);
            }
        }

        void writeVarLong(long value) {
            ensure(10);
            long v = value;
            while ((v & ~0x7FL) != 0) {
                buffer[length++] = (byte) (v & 0x7F | 0x80);
                v >>>= 7;
            }
            buffer[length++] = (byte) v;
        }

        void append(Out other) {
            ensure(other.length);
            System.arraycopy(other.buffer, 0, buffer, length, other.length);
            length += other.length;
        }

        byte[] toByteArray() {
            return Arrays.copyOf(buffer, length);
        }
    }

    /** Lesepuffer passend zu {@link Out}. */
    private static final class In {
        private final byte[] data;
        private int position;

        In(byte[] data) {
            this.data = data;
        }

        int readInt() {
            return (int) readFixed(4);
        }

        long readFixed(int width) {
            if (position + width > data.length) {
                throw new IllegalArgumentException("truncated replication packet");
            }
            long value = 0L;
            for (int i = 0; i < width; i++) {
                value |= (data[position++] & 0xFFL) << 8 * i;
            }
            return value;
        }

        long readVarLong() {
            long value = 0L;
            for (int shift = 0; shift < 70; shift += 7) {
                if (position >= data.length) {
                    throw new IllegalArgumentException("truncated replication packet");
                }
                byte b = data[position++];
                value |= (long) (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    return value;
                }
            }
            throw new IllegalArgumentException("invalid varint in replication packet");
        }
    }
}
