package de.swfdtf.ecs;

import de.swfdtf.core.Xxh3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Delta-Snapshot-Diff-Engine mit Chunk-Versions-Überspringen und Byte-Level-XOR-Diffing ({@code #3453}) für
 * Rewind, Replay und Netzwerk-Replikation.
 *
 * <p>Beim Diffing zweier {@link WorldStateSnapshot}s werden unveränderte Spalten in O(1) über ihre
 * {@link ArchetypeChunk#columnVersion(ComponentType)}-Stempel übersprungen; für geänderte Spalten wird ein
 * Byte-Level-XOR ({@code base[i] ^ target[i]}) in dünnbesetzter Zero-Run-Kodierung (Varint-Null-Lauf +
 * Nicht-Null-Bytes) gebildet und das gesamte Delta per Zstd ({@link EcsZstdCodec}) komprimiert. Basis- und
 * Ziel-Prüfsummen (XXH3-64) im 32-Byte-Kopf ({@code KWD1}) sichern exakte Rekonstruktion ab.</p>
 */
public final class WorldDeltaEngine {

    /** Magic des Delta-Paket-Formats ({@code "KWD1"}). */
    public static final int DELTA_MAGIC = 0x3144574B;

    /** Aktuelle Delta-Formatversion. */
    public static final int DELTA_VERSION = 1;

    private static final int DELTA_HEADER_BYTES = 32;
    private static final byte CHUNK_UNCHANGED = 0;
    private static final byte CHUNK_XOR_DIFF = 1;
    private static final byte CHUNK_NEW = 2;

    /**
     * Statistiken eines Delta-Laufs (Diagnose für Chunk-Versions-Skipping und XOR-Dichte).
     *
     * @param chunksCompared          verglichene Chunks
     * @param chunksSkippedByVersion  vollständig per Versionsstempel übersprungene Chunks
     * @param columnsCompared         verglichene Komponentenspalten
     * @param columnsSkippedByVersion per Versionsstempel übersprungene Komponentenspalten
     * @param xorNonZeroBytes         Anzahl Nicht-Null-XOR-Bytes über alle geänderten Spalten
     * @param deltaBytes              Gesamtgröße des erzeugten Delta-Pakets in Bytes
     */
    public record DiffStats(int chunksCompared, int chunksSkippedByVersion, int columnsCompared,
                            int columnsSkippedByVersion, int xorNonZeroBytes, int deltaBytes) {
    }

    /**
     * Ergebnis eines Delta-Diffs inkl. Diagnosestatistiken.
     *
     * @param packet komprimiertes Delta-Paket ({@code KWD1})
     * @param stats  Diff-Statistiken
     */
    public record DeltaResult(byte[] packet, DiffStats stats) {

        /**
         * Erzeugt ein Delta-Ergebnis.
         *
         * @param packet Paketbytes
         * @param stats  Statistiken
         */
        public DeltaResult {
            Objects.requireNonNull(packet, "packet must not be null");
            Objects.requireNonNull(stats, "stats must not be null");
        }
    }

    /**
     * Unveränderlicher In-Memory-Welt-Snapshot inkl. Chunk-Versionsstempeln und kanonischer XXH3-64-Prüfsumme.
     */
    public static final class WorldStateSnapshot {
        private final int idSpace;
        private final long changeTick;
        private final int entityCapacity;
        private final int[] registryStates;
        private final List<ComponentDef> components;
        private final List<RelationDef> relations;
        private final List<SharedDef> sharedTypes;
        private final List<ArchetypeSnap> archetypes;
        private final Map<String, long[]> sparseTags;
        private final long stateChecksum;

        private WorldStateSnapshot(int idSpace, long changeTick, int entityCapacity, int[] registryStates,
                                   List<ComponentDef> components, List<RelationDef> relations,
                                   List<SharedDef> sharedTypes, List<ArchetypeSnap> archetypes,
                                   Map<String, long[]> sparseTags, long stateChecksum) {
            this.idSpace = idSpace;
            this.changeTick = changeTick;
            this.entityCapacity = entityCapacity;
            this.registryStates = registryStates;
            this.components = components;
            this.relations = relations;
            this.sharedTypes = sharedTypes;
            this.archetypes = archetypes;
            this.sparseTags = sparseTags;
            this.stateChecksum = stateChecksum;
        }

        /**
         * Liefert die kanonische XXH3-64-Prüfsumme dieses Weltzustands.
         *
         * @return 64-Bit-Prüfsumme
         */
        public long stateChecksum() {
            return stateChecksum;
        }

        /**
         * Liefert den Change-Tick dieses Zustands.
         *
         * @return Change-Tick
         */
        public long changeTick() {
            return changeTick;
        }

        /**
         * Liefert die Anzahl der Archetypes.
         *
         * @return Archetype-Anzahl
         */
        public int archetypeCount() {
            return archetypes.size();
        }

        /**
         * Exportiert diesen Zustand als vollständigen {@code KWS1}-Binär-Snapshot ({@link WorldBinarySerializer}).
         *
         * @return komprimierter Vollsnapshot
         */
        public byte[] toBinarySnapshot() {
            return WorldBinarySerializer.wrapCompressed(encodeSnapshotRaw(this));
        }

        /**
         * Baut aus diesem Zustand eine neue {@link EcsWorld}.
         *
         * @return neue Welt
         */
        public EcsWorld toWorld() {
            return WorldBinarySerializer.deserialize(toBinarySnapshot());
        }

        /**
         * Stellt diesen Zustand in-place in {@code target} wieder her.
         *
         * @param target Zielwelt
         */
        public void restoreInto(EcsWorld target) {
            WorldBinarySerializer.deserializeInto(toBinarySnapshot(), target);
        }
    }

    private record ComponentDef(int id, String name, int sizeBytes, boolean floatColumn) {
    }

    private record RelationDef(int id, String name) {
    }

    private record SharedDef(int id, String name, String className) {
    }

    private static final class ArchKey {
        private final long mask;
        private final long[] pairs;
        private final int[] sharedIds;
        private final Object[] sharedValues;
        private final int hash;

        private ArchKey(long mask, long[] pairs, int[] sharedIds, Object[] sharedValues) {
            this.mask = mask;
            this.pairs = pairs;
            this.sharedIds = sharedIds;
            this.sharedValues = sharedValues;
            int h = Long.hashCode(mask);
            h = 31 * h + Arrays.hashCode(pairs);
            h = 31 * h + Arrays.hashCode(sharedIds);
            h = 31 * h + Arrays.hashCode(sharedValues);
            this.hash = h;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ArchKey other && other.mask == mask
                    && Arrays.equals(other.pairs, pairs)
                    && Arrays.equals(other.sharedIds, sharedIds)
                    && Arrays.equals(other.sharedValues, sharedValues);
        }

        @Override
        public int hashCode() {
            return hash;
        }
    }

    private record ChunkSnap(int rows, long[] columnVersions, byte[] handleBytes, byte[][] columnBytes) {
    }

    private record ArchetypeSnap(ArchKey key, int[] componentIds, List<ChunkSnap> chunks) {
    }

    private WorldDeltaEngine() {
    }

    /**
     * Erfasst den aktuellen Zustand einer {@link EcsWorld} als {@link WorldStateSnapshot}.
     *
     * @param world Welt
     * @return Snapshot inkl. Spalten-Versionsstempeln und XXH3-64-Prüfsumme
     */
    public static WorldStateSnapshot capture(EcsWorld world) {
        Objects.requireNonNull(world, "world must not be null");
        byte[] raw = WorldBinarySerializer.encodeRaw(world);
        return decodeSnapshotRaw(raw);
    }

    /**
     * Erzeugt einen {@link WorldStateSnapshot} aus einem serialisierten {@code KWS1}-Binär-Snapshot.
     *
     * @param binarySnapshot Binär-Snapshot aus {@link WorldBinarySerializer#serialize(EcsWorld)}
     * @return Snapshot
     */
    public static WorldStateSnapshot fromBinarySnapshot(byte[] binarySnapshot) {
        return decodeSnapshotRaw(WorldBinarySerializer.unwrapAndVerify(binarySnapshot));
    }

    /**
     * Berechnet ein komprimiertes Delta-Paket von {@code base} nach {@code target}.
     *
     * @param base   Ausgangszustand
     * @param target Zielzustand
     * @return Delta-Paket ({@code KWD1})
     */
    public static byte[] diff(WorldStateSnapshot base, WorldStateSnapshot target) {
        return diffWithStats(base, target).packet();
    }

    /**
     * Berechnet ein Delta-Paket samt Diagnosestatistiken über Versions-Skipping und XOR-Bytes.
     *
     * @param base   Ausgangszustand
     * @param target Zielzustand
     * @return Delta-Ergebnis
     */
    public static DeltaResult diffWithStats(WorldStateSnapshot base, WorldStateSnapshot target) {
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(target, "target must not be null");

        ByteSink out = new ByteSink(4096);
        out.putIntLe(target.idSpace);
        out.putLongLe(target.changeTick);
        out.putIntLe(target.entityCapacity);

        writeDefinitionsDelta(out, base, target);

        byte[] baseRegBytes = intsToBytes(base.registryStates);
        byte[] targetRegBytes = intsToBytes(target.registryStates);
        out.putVarInt(target.registryStates.length);
        if (Arrays.equals(baseRegBytes, targetRegBytes)) {
            out.put(0);
        } else {
            out.put(1);
            writeXorDiff(out, baseRegBytes, targetRegBytes);
        }

        Map<ArchKey, ArchetypeSnap> baseByKey = new LinkedHashMap<>();
        for (int i = 0; i < base.archetypes.size(); i++) {
            ArchetypeSnap a = base.archetypes.get(i);
            baseByKey.put(a.key, a);
        }

        int chunksCompared = 0;
        int chunksSkipped = 0;
        int colsCompared = 0;
        int colsSkipped = 0;
        int nonZeroXorBytes = 0;

        out.putVarInt(target.archetypes.size());
        for (int a = 0; a < target.archetypes.size(); a++) {
            ArchetypeSnap tArch = target.archetypes.get(a);
            ArchetypeSnap bArch = baseByKey.get(tArch.key);
            boolean sameSlotKey = a < base.archetypes.size() && base.archetypes.get(a).key.equals(tArch.key);
            if (sameSlotKey) {
                out.put(1);
            } else {
                out.put(0);
                writeArchKey(out, tArch.key);
            }
            int tChunkCount = tArch.chunks.size();
            int bChunkCount = bArch == null ? 0 : bArch.chunks.size();
            out.putVarInt(tChunkCount);
            int typeCount = tArch.componentIds.length;
            for (int c = 0; c < tChunkCount; c++) {
                ChunkSnap tChunk = tArch.chunks.get(c);
                if (c < bChunkCount) {
                    chunksCompared++;
                    ChunkSnap bChunk = bArch.chunks.get(c);
                    boolean sameRows = tChunk.rows == bChunk.rows;
                    boolean handlesDirty = !sameRows || !Arrays.equals(bChunk.handleBytes, tChunk.handleBytes);
                    long dirtyCols = 0L;
                    long versionOnlyCols = 0L;
                    for (int t = 0; t < typeCount; t++) {
                        colsCompared++;
                        if (!handlesDirty && tChunk.columnVersions[t] == bChunk.columnVersions[t]) {
                            colsSkipped++;
                            continue;
                        }
                        if (sameRows && Arrays.equals(bChunk.columnBytes[t], tChunk.columnBytes[t])) {
                            if (tChunk.columnVersions[t] != bChunk.columnVersions[t]) {
                                versionOnlyCols |= (1L << t);
                            }
                        } else {
                            dirtyCols |= (1L << t);
                        }
                    }
                    if (!handlesDirty && dirtyCols == 0L && versionOnlyCols == 0L) {
                        chunksSkipped++;
                        out.put(CHUNK_UNCHANGED);
                    } else {
                        out.put(CHUNK_XOR_DIFF);
                        out.put(handlesDirty ? 1 : 0);
                        if (handlesDirty) {
                            out.putVarInt(tChunk.rows);
                            nonZeroXorBytes += writeXorDiff(out, bChunk.handleBytes, tChunk.handleBytes);
                        }
                        out.putLongLe(dirtyCols);
                        out.putLongLe(versionOnlyCols);
                        for (int t = 0; t < typeCount; t++) {
                            long bit = 1L << t;
                            if ((dirtyCols & bit) != 0L) {
                                out.putLongLe(tChunk.columnVersions[t]);
                                nonZeroXorBytes += writeXorDiff(out, bChunk.columnBytes[t], tChunk.columnBytes[t]);
                            } else if ((versionOnlyCols & bit) != 0L) {
                                out.putLongLe(tChunk.columnVersions[t]);
                            }
                        }
                    }
                } else {
                    out.put(CHUNK_NEW);
                    out.putVarInt(tChunk.rows);
                    for (int t = 0; t < typeCount; t++) {
                        out.putLongLe(tChunk.columnVersions[t]);
                    }
                    out.put(tChunk.handleBytes, 0, tChunk.handleBytes.length);
                    for (int t = 0; t < typeCount; t++) {
                        byte[] col = tChunk.columnBytes[t];
                        out.put(col, 0, col.length);
                    }
                }
            }
        }

        writeSparseTagsDelta(out, base.sparseTags, target.sparseTags);

        byte[] compressed = EcsZstdCodec.compress(out.data, 0, out.length);
        long payloadChecksum = Xxh3.hash64(compressed, 0, compressed.length, 0L);
        byte[] packet = new byte[DELTA_HEADER_BYTES + compressed.length];
        ByteBuffer header = ByteBuffer.wrap(packet, 0, DELTA_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(DELTA_MAGIC);
        header.putInt(DELTA_VERSION);
        header.putLong(base.stateChecksum);
        header.putLong(target.stateChecksum);
        header.putLong(payloadChecksum);
        System.arraycopy(compressed, 0, packet, DELTA_HEADER_BYTES, compressed.length);

        DiffStats stats = new DiffStats(chunksCompared, chunksSkipped, colsCompared, colsSkipped,
                nonZeroXorBytes, packet.length);
        return new DeltaResult(packet, stats);
    }

    /**
     * Berechnet ein Delta-Paket direkt zwischen zwei {@code KWS1}-Binär-Snapshots.
     *
     * @param baseBinarySnapshot   Ausgangs-Snapshot
     * @param targetBinarySnapshot Ziel-Snapshot
     * @return Delta-Paket ({@code KWD1})
     */
    public static byte[] diffSnapshots(byte[] baseBinarySnapshot, byte[] targetBinarySnapshot) {
        return diff(fromBinarySnapshot(baseBinarySnapshot), fromBinarySnapshot(targetBinarySnapshot));
    }

    /**
     * Wendet ein Delta-Paket auf {@code base} an und verifiziert per XXH3-64, dass der Zielzustand exakt
     * rekonstruiert wurde.
     *
     * @param base        Ausgangszustand
     * @param deltaPacket Delta-Paket ({@code KWD1})
     * @return exakt rekonstruierter Zielzustand
     * @throws IllegalArgumentException bei Prüfsummen-, Basis- oder Formatfehler
     */
    public static WorldStateSnapshot apply(WorldStateSnapshot base, byte[] deltaPacket) {
        Objects.requireNonNull(base, "base must not be null");
        Objects.requireNonNull(deltaPacket, "deltaPacket must not be null");
        if (deltaPacket.length < DELTA_HEADER_BYTES) {
            throw new IllegalArgumentException("delta packet truncated: " + deltaPacket.length + " bytes");
        }
        ByteBuffer header = ByteBuffer.wrap(deltaPacket, 0, DELTA_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        int magic = header.getInt();
        if (magic != DELTA_MAGIC) {
            throw new IllegalArgumentException("invalid delta magic: 0x" + Integer.toHexString(magic));
        }
        int version = header.getInt();
        if (version != DELTA_VERSION) {
            throw new IllegalArgumentException("unsupported delta version: " + version);
        }
        long expectedBase = header.getLong();
        long expectedTarget = header.getLong();
        long expectedPayload = header.getLong();
        if (expectedBase != base.stateChecksum) {
            throw new IllegalArgumentException("delta base checksum mismatch: expected=0x"
                    + Long.toHexString(expectedBase) + ", actual=0x" + Long.toHexString(base.stateChecksum));
        }
        long actualPayload = Xxh3.hash64(deltaPacket, DELTA_HEADER_BYTES, deltaPacket.length - DELTA_HEADER_BYTES, 0L);
        if (expectedPayload != actualPayload) {
            throw new IllegalArgumentException("delta payload checksum mismatch");
        }
        byte[] raw = EcsZstdCodec.decompress(deltaPacket, DELTA_HEADER_BYTES, deltaPacket.length - DELTA_HEADER_BYTES);
        ByteReader in = new ByteReader(raw);

        int idSpace = in.getIntLe();
        long changeTick = in.getLongLe();
        int capacity = in.getIntLe();

        List<ComponentDef> components = readComponentDefsDelta(in, base.components);
        List<RelationDef> relations = readRelationDefsDelta(in, base.relations);
        List<SharedDef> sharedTypes = readSharedDefsDelta(in, base.sharedTypes);
        ComponentDef[] compById = new ComponentDef[ComponentType.MAX_COMPONENT_TYPES];
        for (int i = 0; i < components.size(); i++) {
            ComponentDef c = components.get(i);
            compById[c.id] = c;
        }

        int regLen = in.getVarInt();
        int[] registryStates;
        if (in.getByte() == 0) {
            registryStates = base.registryStates.clone();
        } else {
            byte[] baseReg = intsToBytes(base.registryStates);
            byte[] targetReg = readAndApplyXorDiff(in, baseReg, regLen * Integer.BYTES);
            registryStates = bytesToInts(targetReg, regLen);
        }

        Map<ArchKey, ArchetypeSnap> baseByKey = new LinkedHashMap<>();
        for (int i = 0; i < base.archetypes.size(); i++) {
            ArchetypeSnap a = base.archetypes.get(i);
            baseByKey.put(a.key, a);
        }

        int archCount = in.getVarInt();
        List<ArchetypeSnap> archetypes = new ArrayList<>(archCount);
        for (int a = 0; a < archCount; a++) {
            ArchKey key = in.getByte() == 1 ? base.archetypes.get(a).key : readArchKey(in);
            ArchetypeSnap bArch = baseByKey.get(key);
            int[] compIds = componentIdsFromMask(key.mask);
            int chunkCount = in.getVarInt();
            List<ChunkSnap> chunks = new ArrayList<>(chunkCount);
            for (int c = 0; c < chunkCount; c++) {
                byte kind = in.getByte();
                if (kind == CHUNK_UNCHANGED) {
                    if (bArch == null || c >= bArch.chunks.size()) {
                        throw new IllegalArgumentException("delta references missing base chunk " + c);
                    }
                    chunks.add(bArch.chunks.get(c));
                } else if (kind == CHUNK_XOR_DIFF) {
                    if (bArch == null || c >= bArch.chunks.size()) {
                        throw new IllegalArgumentException("delta references missing base chunk " + c);
                    }
                    ChunkSnap bChunk = bArch.chunks.get(c);
                    boolean handlesDirty = in.getByte() != 0;
                    int rows = handlesDirty ? in.getVarInt() : bChunk.rows;
                    byte[] handles = handlesDirty
                            ? readAndApplyXorDiff(in, bChunk.handleBytes, rows * Long.BYTES)
                            : bChunk.handleBytes;
                    long dirtyCols = in.getLongLe();
                    long versionOnlyCols = in.getLongLe();
                    long[] versions = bChunk.columnVersions.clone();
                    byte[][] cols = new byte[compIds.length][];
                    for (int t = 0; t < compIds.length; t++) {
                        long bit = 1L << t;
                        if ((dirtyCols & bit) != 0L) {
                            versions[t] = in.getLongLe();
                            int expectedBytes = rows * compById[compIds[t]].sizeBytes;
                            cols[t] = readAndApplyXorDiff(in, bChunk.columnBytes[t], expectedBytes);
                        } else if ((versionOnlyCols & bit) != 0L) {
                            versions[t] = in.getLongLe();
                            cols[t] = bChunk.columnBytes[t];
                        } else {
                            cols[t] = bChunk.columnBytes[t];
                        }
                    }
                    chunks.add(new ChunkSnap(rows, versions, handles, cols));
                } else if (kind == CHUNK_NEW) {
                    int rows = in.getVarInt();
                    long[] versions = new long[compIds.length];
                    for (int t = 0; t < compIds.length; t++) {
                        versions[t] = in.getLongLe();
                    }
                    byte[] handles = in.getBytes(rows * Long.BYTES);
                    byte[][] cols = new byte[compIds.length][];
                    for (int t = 0; t < compIds.length; t++) {
                        cols[t] = in.getBytes(rows * compById[compIds[t]].sizeBytes);
                    }
                    chunks.add(new ChunkSnap(rows, versions, handles, cols));
                } else {
                    throw new IllegalArgumentException("unknown delta chunk tag: " + kind);
                }
            }
            archetypes.add(new ArchetypeSnap(key, compIds, chunks));
        }

        Map<String, long[]> sparseTags = readSparseTagsDelta(in, base.sparseTags);

        WorldStateSnapshot temp = new WorldStateSnapshot(idSpace, changeTick, capacity, registryStates,
                components, relations, sharedTypes, archetypes, sparseTags, 0L);
        byte[] canonicalRaw = encodeSnapshotRaw(temp);
        long actualTarget = Xxh3.hash64(canonicalRaw, 0, canonicalRaw.length, 0L);
        if (actualTarget != expectedTarget) {
            throw new IllegalArgumentException("reconstructed target checksum mismatch: expected=0x"
                    + Long.toHexString(expectedTarget) + ", actual=0x" + Long.toHexString(actualTarget));
        }
        return new WorldStateSnapshot(idSpace, changeTick, capacity, registryStates,
                components, relations, sharedTypes, archetypes, sparseTags, actualTarget);
    }

    /**
     * Wendet ein Delta-Paket direkt auf eine {@link EcsWorld} (im Ausgangszustand) an.
     *
     * @param world       Welt im Ausgangszustand (wird in-place in den Zielzustand überführt)
     * @param deltaPacket Delta-Paket ({@code KWD1})
     */
    public static void applyToWorld(EcsWorld world, byte[] deltaPacket) {
        WorldStateSnapshot base = capture(world);
        WorldStateSnapshot reconstructed = apply(base, deltaPacket);
        reconstructed.restoreInto(world);
    }

    /**
     * Wendet ein Delta-Paket auf einen {@code KWS1}-Binär-Snapshot an und liefert den rekonstruierten
     * {@code KWS1}-Ziel-Snapshot.
     *
     * @param baseBinarySnapshot Ausgangs-Snapshot
     * @param deltaPacket        Delta-Paket ({@code KWD1})
     * @return rekonstruierter {@code KWS1}-Ziel-Snapshot
     */
    public static byte[] applyToBinarySnapshot(byte[] baseBinarySnapshot, byte[] deltaPacket) {
        WorldStateSnapshot reconstructed = apply(fromBinarySnapshot(baseBinarySnapshot), deltaPacket);
        return reconstructed.toBinarySnapshot();
    }

    private static int writeXorDiff(ByteSink out, byte[] base, byte[] target) {
        int len = target.length;
        int overlap = Math.min(base.length, len);
        int pos = 0;
        int nonZeroTotal = 0;
        while (pos < len) {
            int zeroStart = pos;
            while (pos < overlap && (base[pos] ^ target[pos]) == 0) {
                pos++;
            }
            while (pos >= overlap && pos < len && target[pos] == 0) {
                pos++;
            }
            int zeroRun = pos - zeroStart;
            if (pos >= len) {
                break;
            }
            int nzStart = pos;
            while (pos < len) {
                byte x = pos < overlap ? (byte) (base[pos] ^ target[pos]) : target[pos];
                if (x == 0) {
                    // Kurze 1..2-Byte-Nullen im Nicht-Null-Lauf nur beenden, wenn >= 3 Nullen folgen.
                    int z = 1;
                    while (pos + z < len && z < 3) {
                        byte nx = (pos + z) < overlap
                                ? (byte) (base[pos + z] ^ target[pos + z]) : target[pos + z];
                        if (nx != 0) {
                            break;
                        }
                        z++;
                    }
                    if (z >= 3 || pos + z >= len) {
                        break;
                    }
                }
                pos++;
            }
            int nzLen = pos - nzStart;
            out.putVarInt(zeroRun);
            out.putVarInt(nzLen);
            for (int i = nzStart; i < pos; i++) {
                byte x = i < overlap ? (byte) (base[i] ^ target[i]) : target[i];
                out.put(x);
                if (x != 0) {
                    nonZeroTotal++;
                }
            }
        }
        out.putVarInt(0);
        out.putVarInt(0);
        return nonZeroTotal;
    }

    private static byte[] readAndApplyXorDiff(ByteReader in, byte[] base, int targetLen) {
        byte[] result = new byte[targetLen];
        int copyLen = Math.min(base.length, targetLen);
        System.arraycopy(base, 0, result, 0, copyLen);
        int pos = 0;
        while (true) {
            int zeroRun = in.getVarInt();
            int nzLen = in.getVarInt();
            if (nzLen == 0) {
                break;
            }
            pos += zeroRun;
            if (pos < 0 || pos + nzLen > targetLen) {
                throw new IllegalArgumentException("delta XOR diff exceeds column bounds");
            }
            for (int i = 0; i < nzLen; i++) {
                result[pos + i] = (byte) (result[pos + i] ^ in.getByte());
            }
            pos += nzLen;
        }
        return result;
    }

    private static void writeDefinitionsDelta(ByteSink out, WorldStateSnapshot base, WorldStateSnapshot target) {
        if (base.components.equals(target.components)) {
            out.put(0);
        } else {
            out.put(1);
            out.putVarInt(target.components.size());
            for (int i = 0; i < target.components.size(); i++) {
                ComponentDef c = target.components.get(i);
                out.putVarInt(c.id);
                out.putString(c.name);
                out.putVarInt(c.sizeBytes);
                out.put(c.floatColumn ? 1 : 0);
            }
        }
        if (base.relations.equals(target.relations)) {
            out.put(0);
        } else {
            out.put(1);
            out.putVarInt(target.relations.size());
            for (int i = 0; i < target.relations.size(); i++) {
                RelationDef r = target.relations.get(i);
                out.putVarInt(r.id);
                out.putString(r.name);
            }
        }
        if (base.sharedTypes.equals(target.sharedTypes)) {
            out.put(0);
        } else {
            out.put(1);
            out.putVarInt(target.sharedTypes.size());
            for (int i = 0; i < target.sharedTypes.size(); i++) {
                SharedDef s = target.sharedTypes.get(i);
                out.putVarInt(s.id);
                out.putString(s.name);
                out.putString(s.className);
            }
        }
    }

    private static List<ComponentDef> readComponentDefsDelta(ByteReader in, List<ComponentDef> base) {
        if (in.getByte() == 0) {
            return base;
        }
        int n = in.getVarInt();
        List<ComponentDef> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new ComponentDef(in.getVarInt(), in.getString(), in.getVarInt(), in.getByte() != 0));
        }
        return list;
    }

    private static List<RelationDef> readRelationDefsDelta(ByteReader in, List<RelationDef> base) {
        if (in.getByte() == 0) {
            return base;
        }
        int n = in.getVarInt();
        List<RelationDef> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new RelationDef(in.getVarInt(), in.getString()));
        }
        return list;
    }

    private static List<SharedDef> readSharedDefsDelta(ByteReader in, List<SharedDef> base) {
        if (in.getByte() == 0) {
            return base;
        }
        int n = in.getVarInt();
        List<SharedDef> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new SharedDef(in.getVarInt(), in.getString(), in.getString()));
        }
        return list;
    }

    private static void writeArchKey(ByteSink out, ArchKey key) {
        out.putLongLe(key.mask);
        out.putVarInt(key.pairs.length);
        for (int i = 0; i < key.pairs.length; i++) {
            out.putLongLe(key.pairs[i]);
        }
        out.putVarInt(key.sharedIds.length);
        for (int i = 0; i < key.sharedIds.length; i++) {
            out.putVarInt(key.sharedIds[i]);
            byte[] encoded = new byte[WorldBinarySerializer.sharedValueSize(key.sharedValues[i])];
            ByteBuffer tmp = ByteBuffer.wrap(encoded).order(ByteOrder.LITTLE_ENDIAN);
            WorldBinarySerializer.writeSharedValue(tmp, key.sharedValues[i]);
            out.put(encoded, 0, encoded.length);
        }
    }

    private static ArchKey readArchKey(ByteReader in) {
        long mask = in.getLongLe();
        int pairCount = in.getVarInt();
        long[] pairs = new long[pairCount];
        for (int i = 0; i < pairCount; i++) {
            pairs[i] = in.getLongLe();
        }
        int sharedCount = in.getVarInt();
        int[] sIds = new int[sharedCount];
        Object[] sVals = new Object[sharedCount];
        for (int i = 0; i < sharedCount; i++) {
            sIds[i] = in.getVarInt();
            sVals[i] = in.getSharedValue();
        }
        return new ArchKey(mask, pairs, sIds, sVals);
    }

    private static void writeSparseTagsDelta(ByteSink out, Map<String, long[]> base, Map<String, long[]> target) {
        if (sameSparseTags(base, target)) {
            out.put(0);
            return;
        }
        out.put(1);
        out.putVarInt(target.size());
        for (Map.Entry<String, long[]> e : target.entrySet()) {
            out.putString(e.getKey());
            long[] handles = e.getValue();
            out.putVarInt(handles.length);
            for (int i = 0; i < handles.length; i++) {
                out.putLongLe(handles[i]);
            }
        }
    }

    private static Map<String, long[]> readSparseTagsDelta(ByteReader in, Map<String, long[]> base) {
        if (in.getByte() == 0) {
            return base;
        }
        int n = in.getVarInt();
        Map<String, long[]> map = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            String name = in.getString();
            int len = in.getVarInt();
            long[] handles = new long[len];
            for (int j = 0; j < len; j++) {
                handles[j] = in.getLongLe();
            }
            map.put(name, handles);
        }
        return map;
    }

    private static boolean sameSparseTags(Map<String, long[]> a, Map<String, long[]> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (Map.Entry<String, long[]> e : a.entrySet()) {
            long[] other = b.get(e.getKey());
            if (other == null || !Arrays.equals(e.getValue(), other)) {
                return false;
            }
        }
        return true;
    }

    private static WorldStateSnapshot decodeSnapshotRaw(byte[] raw) {
        long checksum = Xxh3.hash64(raw, 0, raw.length, 0L);
        ByteBuffer buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        int idSpace = buf.getInt();
        long changeTick = buf.getLong();
        int capacity = buf.getInt();
        int highWater = buf.getInt();
        int[] states = new int[highWater];
        if (highWater > 0) {
            buf.asIntBuffer().get(states);
            buf.position(buf.position() + highWater * Integer.BYTES);
        }
        int compCount = buf.getInt();
        List<ComponentDef> components = new ArrayList<>(compCount);
        ComponentDef[] compById = new ComponentDef[ComponentType.MAX_COMPONENT_TYPES];
        for (int i = 0; i < compCount; i++) {
            ComponentDef def = new ComponentDef(buf.getInt(), WorldBinarySerializer.readString(buf),
                    buf.getInt(), buf.get() != 0);
            components.add(def);
            compById[def.id] = def;
        }
        int relCount = buf.getInt();
        List<RelationDef> relations = new ArrayList<>(relCount);
        for (int i = 0; i < relCount; i++) {
            relations.add(new RelationDef(buf.getInt(), WorldBinarySerializer.readString(buf)));
        }
        int sharedTypeCount = buf.getInt();
        List<SharedDef> sharedTypes = new ArrayList<>(sharedTypeCount);
        for (int i = 0; i < sharedTypeCount; i++) {
            sharedTypes.add(new SharedDef(buf.getInt(), WorldBinarySerializer.readString(buf),
                    WorldBinarySerializer.readString(buf)));
        }
        int archCount = buf.getInt();
        List<ArchetypeSnap> archetypes = new ArrayList<>(archCount);
        for (int a = 0; a < archCount; a++) {
            long mask = buf.getLong();
            int pairCount = buf.getInt();
            long[] pairs = new long[pairCount];
            for (int p = 0; p < pairCount; p++) {
                pairs[p] = buf.getLong();
            }
            int sCount = buf.getInt();
            int[] sIds = new int[sCount];
            Object[] sVals = new Object[sCount];
            for (int s = 0; s < sCount; s++) {
                sIds[s] = buf.getInt();
                sVals[s] = WorldBinarySerializer.readSharedValue(buf);
            }
            int[] compIds = componentIdsFromMask(mask);
            int chunkCount = buf.getInt();
            List<ChunkSnap> chunks = new ArrayList<>(chunkCount);
            for (int c = 0; c < chunkCount; c++) {
                int rows = buf.getInt();
                long[] versions = new long[compIds.length];
                for (int t = 0; t < compIds.length; t++) {
                    versions[t] = buf.getLong();
                }
                byte[] handles = new byte[rows * Long.BYTES];
                buf.get(handles);
                byte[][] cols = new byte[compIds.length][];
                for (int t = 0; t < compIds.length; t++) {
                    byte[] col = new byte[rows * compById[compIds[t]].sizeBytes];
                    buf.get(col);
                    cols[t] = col;
                }
                chunks.add(new ChunkSnap(rows, versions, handles, cols));
            }
            archetypes.add(new ArchetypeSnap(new ArchKey(mask, pairs, sIds, sVals), compIds, chunks));
        }
        int tagCount = buf.getInt();
        Map<String, long[]> sparseTags = new LinkedHashMap<>();
        for (int i = 0; i < tagCount; i++) {
            String name = WorldBinarySerializer.readString(buf);
            int len = buf.getInt();
            long[] handles = new long[len];
            for (int j = 0; j < len; j++) {
                handles[j] = buf.getLong();
            }
            sparseTags.put(name, handles);
        }
        return new WorldStateSnapshot(idSpace, changeTick, capacity, states, components, relations, sharedTypes,
                archetypes, sparseTags, checksum);
    }

    private static byte[] encodeSnapshotRaw(WorldStateSnapshot snap) {
        int size = 4 + 8 + 4 + 4 + snap.registryStates.length * Integer.BYTES;
        size += 4;
        for (int i = 0; i < snap.components.size(); i++) {
            size += 4 + WorldBinarySerializer.utf8EncodedSize(snap.components.get(i).name) + 4 + 1;
        }
        size += 4;
        for (int i = 0; i < snap.relations.size(); i++) {
            size += 4 + WorldBinarySerializer.utf8EncodedSize(snap.relations.get(i).name);
        }
        size += 4;
        for (int i = 0; i < snap.sharedTypes.size(); i++) {
            SharedDef s = snap.sharedTypes.get(i);
            size += 4 + WorldBinarySerializer.utf8EncodedSize(s.name)
                    + WorldBinarySerializer.utf8EncodedSize(s.className);
        }
        size += 4;
        for (int a = 0; a < snap.archetypes.size(); a++) {
            ArchetypeSnap arch = snap.archetypes.get(a);
            size += 8 + 4 + arch.key.pairs.length * Long.BYTES;
            size += 4;
            for (int s = 0; s < arch.key.sharedValues.length; s++) {
                size += 4 + WorldBinarySerializer.sharedValueSize(arch.key.sharedValues[s]);
            }
            size += 4;
            for (int c = 0; c < arch.chunks.size(); c++) {
                ChunkSnap ch = arch.chunks.get(c);
                size += 4 + ch.columnVersions.length * Long.BYTES + ch.handleBytes.length;
                for (int t = 0; t < ch.columnBytes.length; t++) {
                    size += ch.columnBytes[t].length;
                }
            }
        }
        size += 4;
        for (Map.Entry<String, long[]> e : snap.sparseTags.entrySet()) {
            size += WorldBinarySerializer.utf8EncodedSize(e.getKey()) + 4 + e.getValue().length * Long.BYTES;
        }

        byte[] raw = new byte[size];
        ByteBuffer buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(snap.idSpace);
        buf.putLong(snap.changeTick);
        buf.putInt(snap.entityCapacity);
        buf.putInt(snap.registryStates.length);
        if (snap.registryStates.length > 0) {
            buf.asIntBuffer().put(snap.registryStates);
            buf.position(buf.position() + snap.registryStates.length * Integer.BYTES);
        }
        buf.putInt(snap.components.size());
        for (int i = 0; i < snap.components.size(); i++) {
            ComponentDef c = snap.components.get(i);
            buf.putInt(c.id);
            WorldBinarySerializer.writeString(buf, c.name);
            buf.putInt(c.sizeBytes);
            buf.put((byte) (c.floatColumn ? 1 : 0));
        }
        buf.putInt(snap.relations.size());
        for (int i = 0; i < snap.relations.size(); i++) {
            RelationDef r = snap.relations.get(i);
            buf.putInt(r.id);
            WorldBinarySerializer.writeString(buf, r.name);
        }
        buf.putInt(snap.sharedTypes.size());
        for (int i = 0; i < snap.sharedTypes.size(); i++) {
            SharedDef s = snap.sharedTypes.get(i);
            buf.putInt(s.id);
            WorldBinarySerializer.writeString(buf, s.name);
            WorldBinarySerializer.writeString(buf, s.className);
        }
        buf.putInt(snap.archetypes.size());
        for (int a = 0; a < snap.archetypes.size(); a++) {
            ArchetypeSnap arch = snap.archetypes.get(a);
            buf.putLong(arch.key.mask);
            buf.putInt(arch.key.pairs.length);
            for (int p = 0; p < arch.key.pairs.length; p++) {
                buf.putLong(arch.key.pairs[p]);
            }
            buf.putInt(arch.key.sharedIds.length);
            for (int s = 0; s < arch.key.sharedIds.length; s++) {
                buf.putInt(arch.key.sharedIds[s]);
                WorldBinarySerializer.writeSharedValue(buf, arch.key.sharedValues[s]);
            }
            buf.putInt(arch.chunks.size());
            for (int c = 0; c < arch.chunks.size(); c++) {
                ChunkSnap ch = arch.chunks.get(c);
                buf.putInt(ch.rows);
                for (int t = 0; t < ch.columnVersions.length; t++) {
                    buf.putLong(ch.columnVersions[t]);
                }
                buf.put(ch.handleBytes);
                for (int t = 0; t < ch.columnBytes.length; t++) {
                    buf.put(ch.columnBytes[t]);
                }
            }
        }
        buf.putInt(snap.sparseTags.size());
        for (Map.Entry<String, long[]> e : snap.sparseTags.entrySet()) {
            WorldBinarySerializer.writeString(buf, e.getKey());
            long[] handles = e.getValue();
            buf.putInt(handles.length);
            for (int i = 0; i < handles.length; i++) {
                buf.putLong(handles[i]);
            }
        }
        return raw;
    }

    private static int[] componentIdsFromMask(long mask) {
        int[] ids = new int[Long.bitCount(mask)];
        int n = 0;
        long m = mask;
        while (m != 0L) {
            int id = Long.numberOfTrailingZeros(m);
            ids[n++] = id;
            m &= m - 1;
        }
        return ids;
    }

    private static byte[] intsToBytes(int[] values) {
        byte[] bytes = new byte[values.length * Integer.BYTES];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(values);
        return bytes;
    }

    private static int[] bytesToInts(byte[] bytes, int count) {
        int[] values = new int[count];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(values);
        return values;
    }

    private static final class ByteSink {
        private byte[] data;
        private int length;

        ByteSink(int capacity) {
            data = new byte[Math.max(16, capacity)];
        }

        void put(int b) {
            ensure(1);
            data[length++] = (byte) b;
        }

        void put(byte[] src, int off, int len) {
            ensure(len);
            System.arraycopy(src, off, data, length, len);
            length += len;
        }

        void putIntLe(int v) {
            ensure(4);
            data[length] = (byte) v;
            data[length + 1] = (byte) (v >>> 8);
            data[length + 2] = (byte) (v >>> 16);
            data[length + 3] = (byte) (v >>> 24);
            length += 4;
        }

        void putLongLe(long v) {
            ensure(8);
            for (int i = 0; i < 8; i++) {
                data[length + i] = (byte) (v >>> (8 * i));
            }
            length += 8;
        }

        void putVarInt(int v) {
            int x = v;
            while ((x & ~0x7F) != 0) {
                put((x & 0x7F) | 0x80);
                x >>>= 7;
            }
            put(x);
        }

        void putString(String s) {
            byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
            putVarInt(bytes.length);
            put(bytes, 0, bytes.length);
        }

        private void ensure(int extra) {
            if (length + extra > data.length) {
                data = Arrays.copyOf(data, Math.max(data.length * 2, length + extra));
            }
        }
    }

    private static final class ByteReader {
        private final byte[] data;
        private int pos;

        ByteReader(byte[] data) {
            this.data = data;
        }

        byte getByte() {
            if (pos >= data.length) {
                throw new IllegalArgumentException("unexpected end of delta stream");
            }
            return data[pos++];
        }

        int getIntLe() {
            if (pos + 4 > data.length) {
                throw new IllegalArgumentException("unexpected end of delta stream");
            }
            int v = (data[pos] & 0xFF) | (data[pos + 1] & 0xFF) << 8
                    | (data[pos + 2] & 0xFF) << 16 | (data[pos + 3] & 0xFF) << 24;
            pos += 4;
            return v;
        }

        long getLongLe() {
            if (pos + 8 > data.length) {
                throw new IllegalArgumentException("unexpected end of delta stream");
            }
            long v = 0L;
            for (int i = 0; i < 8; i++) {
                v |= (long) (data[pos + i] & 0xFF) << (8 * i);
            }
            pos += 8;
            return v;
        }

        int getVarInt() {
            int result = 0;
            int shift = 0;
            while (true) {
                int b = getByte() & 0xFF;
                result |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) {
                    return result;
                }
                shift += 7;
                if (shift > 35) {
                    throw new IllegalArgumentException("malformed varint in delta stream");
                }
            }
        }

        byte[] getBytes(int len) {
            if (len < 0 || pos + len > data.length) {
                throw new IllegalArgumentException("invalid byte slice in delta stream");
            }
            byte[] out = Arrays.copyOfRange(data, pos, pos + len);
            pos += len;
            return out;
        }

        String getString() {
            return new String(getBytes(getVarInt()), StandardCharsets.UTF_8);
        }

        Object getSharedValue() {
            ByteBuffer view = ByteBuffer.wrap(data, pos, data.length - pos).order(ByteOrder.LITTLE_ENDIAN);
            int before = view.position();
            Object val = WorldBinarySerializer.readSharedValue(view);
            pos += view.position() - before;
            return val;
        }
    }
}
