package de.swfdtf.ecs;

import de.swfdtf.core.Xxh3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Schneller binärer World-Snapshot-Serializer mit Bulk-Chunk-Reads, Zstd-Kompression und XXH3-64-Prüfsumme
 * ({@code #3452}).
 *
 * <p>Format {@code KWS1} (Little Endian):</p>
 * <ul>
 *   <li>24-Byte-Kopf: {@code int magic ('KWS1')}, {@code int version (1)}, {@code int flags (bit 0 = Zstd)},
 *       {@code int uncompressedLength}, {@code long xxh3Checksum} (über die Nutzlast).</li>
 *   <li>Nutzlast (Zstd-Frame nach RFC 8878): ID-Raum, Change-Tick, Entity-Registry-Zustandswörter,
 *       Komponenten-, Relations- und Shared-Component-Definitionen, alle Archetypes samt Chunks (Zeilenanzahl,
 *       Spalten-Versionsstempel, Bulk-Handles und Bulk-Komponentenspalten) sowie Sparse-Tags.</li>
 * </ul>
 *
 * <p>Java 21 führt {@code MemorySegment} als Preview-API; Bulk-Reads/-Writes laufen daher direkt über
 * {@link ByteBuffer#get(int, byte[], int, int)}/{@link ByteBuffer#put(int, byte[], int, int)} auf den
 * Off-Heap-Chunks sowie Bulk-{@code FloatBuffer}-Kopien auf Heap-Float-Spalten.</p>
 */
public final class WorldBinarySerializer {

    /** Magic des Binär-Snapshot-Formats ({@code "KWS1"}). */
    public static final int FORMAT_MAGIC = 0x3153574B;

    /** Aktuelle Formatversion. */
    public static final int FORMAT_VERSION = 1;

    private static final int HEADER_BYTES = 24;
    private static final int FLAG_ZSTD = 1;

    private static final byte SHARED_MESH_MATERIAL = 1;
    private static final byte SHARED_RENDER_LAYER = 2;
    private static final byte SHARED_STRING = 3;
    private static final byte SHARED_INT = 4;
    private static final byte SHARED_LONG = 5;
    private static final byte SHARED_FLOAT = 6;
    private static final byte SHARED_DOUBLE = 7;
    private static final byte SHARED_BOOLEAN = 8;

    private WorldBinarySerializer() {
    }

    /**
     * Serialisiert eine {@link EcsWorld} verlustfrei als Zstd-komprimierten {@code KWS1}-Snapshot inkl.
     * XXH3-64-Prüfsumme.
     *
     * @param world zu serialisierende Welt
     * @return Binär-Snapshot
     */
    public static byte[] serialize(EcsWorld world) {
        Objects.requireNonNull(world, "world must not be null");
        byte[] raw = encodeRaw(world);
        return wrapCompressed(raw);
    }

    /**
     * Prüft Header und XXH3-64-Prüfsumme, dekomprimiert den Snapshot und baut daraus eine neue {@link EcsWorld}.
     *
     * @param data Binär-Snapshot
     * @return wiederhergestellte Welt
     * @throws IllegalArgumentException bei beschädigtem Header, Prüfsummen- oder Formatfehler
     */
    public static EcsWorld deserialize(byte[] data) {
        byte[] raw = unwrapAndVerify(data);
        ByteBuffer buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        int idSpace = buf.getInt();
        long changeTick = buf.getLong();
        int capacity = buf.getInt();
        if (capacity < 1 || idSpace < 0 || idSpace > EcsWorld.MAX_ID_SPACE) {
            throw new IllegalArgumentException("invalid world header in snapshot");
        }
        EcsWorld world = new EcsWorld(capacity, idSpace);
        try {
            decodeRawInto(buf, changeTick, world);
            return world;
        } catch (RuntimeException e) {
            world.close();
            throw e;
        }
    }

    /**
     * Prüft Header und XXH3-64-Prüfsumme und stellt den Zustand in-place in {@code target} wieder her.
     *
     * @param data   Binär-Snapshot
     * @param target Zielwelt (muss passenden ID-Raum und ausreichende Kapazität besitzen)
     * @throws IllegalArgumentException bei Prüfsummen-, Format- oder Kapazitätsfehler
     */
    public static void deserializeInto(byte[] data, EcsWorld target) {
        Objects.requireNonNull(target, "target must not be null");
        byte[] raw = unwrapAndVerify(data);
        ByteBuffer buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        int idSpace = buf.getInt();
        long changeTick = buf.getLong();
        int capacity = buf.getInt();
        if (idSpace != target.idSpace()) {
            throw new IllegalArgumentException("idSpace mismatch: snapshot=" + idSpace + ", target="
                    + target.idSpace());
        }
        if (capacity > target.registry().capacity()) {
            throw new IllegalArgumentException("snapshot capacity " + capacity + " exceeds target capacity "
                    + target.registry().capacity());
        }
        decodeRawInto(buf, changeTick, target);
    }

    /**
     * Verifiziert Header und XXH3-64-Prüfsumme eines Snapshots ohne Dekompression und liefert die Prüfsumme.
     *
     * @param data Binär-Snapshot
     * @return geprüfte XXH3-64-Prüfsumme
     * @throws IllegalArgumentException bei ungültigem Header oder Prüfsummenfehler
     */
    public static long verifyChecksum(byte[] data) {
        Objects.requireNonNull(data, "data must not be null");
        if (data.length < HEADER_BYTES) {
            throw new IllegalArgumentException("snapshot truncated: " + data.length + " bytes");
        }
        ByteBuffer header = ByteBuffer.wrap(data, 0, HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        int magic = header.getInt();
        if (magic != FORMAT_MAGIC) {
            throw new IllegalArgumentException("invalid snapshot magic: 0x" + Integer.toHexString(magic));
        }
        int version = header.getInt();
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("unsupported snapshot version: " + version);
        }
        header.getInt(); // flags
        int uncompressedLen = header.getInt();
        if (uncompressedLen < 0) {
            throw new IllegalArgumentException("invalid uncompressed length: " + uncompressedLen);
        }
        long expected = header.getLong();
        long actual = Xxh3.hash64(data, HEADER_BYTES, data.length - HEADER_BYTES, 0L);
        if (expected != actual) {
            throw new IllegalArgumentException("snapshot checksum mismatch: expected=0x"
                    + Long.toHexString(expected) + ", actual=0x" + Long.toHexString(actual));
        }
        return actual;
    }

    static byte[] wrapCompressed(byte[] raw) {
        byte[] payload = EcsZstdCodec.compress(raw);
        long checksum = Xxh3.hash64(payload, 0, payload.length, 0L);
        byte[] out = new byte[HEADER_BYTES + payload.length];
        ByteBuffer header = ByteBuffer.wrap(out, 0, HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        header.putInt(FORMAT_MAGIC);
        header.putInt(FORMAT_VERSION);
        header.putInt(FLAG_ZSTD);
        header.putInt(raw.length);
        header.putLong(checksum);
        System.arraycopy(payload, 0, out, HEADER_BYTES, payload.length);
        return out;
    }

    static byte[] unwrapAndVerify(byte[] data) {
        verifyChecksum(data);
        ByteBuffer header = ByteBuffer.wrap(data, 0, HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN);
        header.position(8);
        int flags = header.getInt();
        int uncompressedLen = header.getInt();
        byte[] raw;
        if ((flags & FLAG_ZSTD) != 0) {
            raw = EcsZstdCodec.decompress(data, HEADER_BYTES, data.length - HEADER_BYTES);
        } else {
            raw = new byte[data.length - HEADER_BYTES];
            System.arraycopy(data, HEADER_BYTES, raw, 0, raw.length);
        }
        if (raw.length != uncompressedLen) {
            throw new IllegalArgumentException("uncompressed length mismatch: expected=" + uncompressedLen
                    + ", actual=" + raw.length);
        }
        return raw;
    }

    static byte[] encodeRaw(EcsWorld world) {
        List<ComponentType> components = world.registeredComponents();
        List<RelationType> relations = world.registeredRelations();
        List<SharedComponentType<?>> sharedTypes = world.registeredSharedComponents();
        List<Archetype> archetypes = world.archetypes();
        Map<String, SparseTagStorage> sparseTags = world.sparseTagMap();
        int[] states = world.registry().copyStates();

        int exactSize = computeRawSize(states.length, components, relations, sharedTypes, archetypes, sparseTags);
        byte[] raw = new byte[exactSize];
        ByteBuffer buf = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);

        buf.putInt(world.idSpace());
        buf.putLong(world.changeTick());
        buf.putInt(world.registry().capacity());

        buf.putInt(states.length);
        if (states.length > 0) {
            buf.asIntBuffer().put(states);
            buf.position(buf.position() + states.length * Integer.BYTES);
        }

        buf.putInt(components.size());
        for (int i = 0; i < components.size(); i++) {
            ComponentType c = components.get(i);
            buf.putInt(c.id());
            writeString(buf, c.name());
            buf.putInt(c.sizeBytes());
            buf.put((byte) (c.floatColumn() ? 1 : 0));
        }

        buf.putInt(relations.size());
        for (int i = 0; i < relations.size(); i++) {
            RelationType r = relations.get(i);
            buf.putInt(r.id());
            writeString(buf, r.name());
        }

        buf.putInt(sharedTypes.size());
        for (int i = 0; i < sharedTypes.size(); i++) {
            SharedComponentType<?> st = sharedTypes.get(i);
            buf.putInt(st.id());
            writeString(buf, st.name());
            writeString(buf, st.valueType().getName());
        }

        buf.putInt(archetypes.size());
        for (int a = 0; a < archetypes.size(); a++) {
            Archetype arch = archetypes.get(a);
            buf.putLong(arch.mask());
            long[] pairs = arch.pairArray();
            buf.putInt(pairs.length);
            for (int p = 0; p < pairs.length; p++) {
                buf.putLong(pairs[p]);
            }
            SharedComponentType<?>[] sTypes = arch.sharedTypeArray();
            Object[] sVals = arch.sharedValueArray();
            buf.putInt(sTypes.length);
            for (int s = 0; s < sTypes.length; s++) {
                buf.putInt(sTypes[s].id());
                writeSharedValue(buf, sVals[s]);
            }
            ComponentType[] types = arch.typeArray();
            int chunkCount = arch.chunkCount();
            ArchetypeChunk[] chunks = arch.chunkArray();
            buf.putInt(chunkCount);
            for (int c = 0; c < chunkCount; c++) {
                ArchetypeChunk chunk = chunks[c];
                int rows = chunk.size();
                buf.putInt(rows);
                for (int t = 0; t < types.length; t++) {
                    buf.putLong(chunk.columnVersion(types[t]));
                }
                int handlesPos = buf.position();
                chunk.readHandlesBytes(rows, raw, handlesPos);
                buf.position(handlesPos + rows * Long.BYTES);
                for (int t = 0; t < types.length; t++) {
                    ComponentType type = types[t];
                    int colPos = buf.position();
                    chunk.readColumnBytes(type, rows, raw, colPos);
                    buf.position(colPos + rows * type.sizeBytes());
                }
            }
        }

        buf.putInt(sparseTags.size());
        for (Map.Entry<String, SparseTagStorage> entry : sparseTags.entrySet()) {
            writeString(buf, entry.getKey());
            SparseTagStorage storage = entry.getValue();
            int size = storage.size();
            buf.putInt(size);
            for (int i = 0; i < size; i++) {
                buf.putLong(storage.entity(i));
            }
        }
        return raw;
    }

    private static void decodeRawInto(ByteBuffer buf, long changeTick, EcsWorld world) {
        byte[] raw = buf.array();
        int highWater = buf.getInt();
        if (highWater < 0 || highWater > world.registry().capacity()) {
            throw new IllegalArgumentException("invalid highWater in snapshot: " + highWater);
        }
        int[] states = new int[highWater];
        if (highWater > 0) {
            buf.asIntBuffer().get(states);
            buf.position(buf.position() + highWater * Integer.BYTES);
        }

        int componentCount = buf.getInt();
        for (int i = 0; i < componentCount; i++) {
            int id = buf.getInt();
            String name = readString(buf);
            int sizeBytes = buf.getInt();
            boolean floatCol = buf.get() != 0;
            ComponentType type = floatCol
                    ? world.floatComponent(name, sizeBytes / Float.BYTES)
                    : world.component(name, sizeBytes);
            if (type.id() != id) {
                throw new IllegalArgumentException("component id mismatch for " + name + ": expected "
                        + id + ", got " + type.id());
            }
        }

        int relationCount = buf.getInt();
        for (int i = 0; i < relationCount; i++) {
            int id = buf.getInt();
            String name = readString(buf);
            RelationType rel = world.relation(name);
            if (rel.id() != id) {
                throw new IllegalArgumentException("relation id mismatch for " + name);
            }
        }

        int sharedTypeCount = buf.getInt();
        for (int i = 0; i < sharedTypeCount; i++) {
            int id = buf.getInt();
            String name = readString(buf);
            String className = readString(buf);
            SharedComponentType<?> st = registerSharedByClassName(world, name, className);
            if (st.id() != id) {
                throw new IllegalArgumentException("shared component id mismatch for " + name);
            }
        }

        world.clearChunksAndLocationsForRestore();
        world.registry().restoreStates(states);

        int archetypeCount = buf.getInt();
        for (int a = 0; a < archetypeCount; a++) {
            long mask = buf.getLong();
            int pairCount = buf.getInt();
            long[] pairs = new long[pairCount];
            for (int p = 0; p < pairCount; p++) {
                pairs[p] = buf.getLong();
            }
            int sharedCount = buf.getInt();
            SharedComponentType<?>[] sTypes = new SharedComponentType<?>[sharedCount];
            Object[] sVals = new Object[sharedCount];
            for (int s = 0; s < sharedCount; s++) {
                int sId = buf.getInt();
                sTypes[s] = world.sharedComponentType(sId);
                sVals[s] = readSharedValue(buf);
            }
            Archetype arch = world.archetype(mask, pairs, sTypes, sVals);
            ComponentType[] types = arch.typeArray();
            int chunkCount = buf.getInt();
            for (int c = 0; c < chunkCount; c++) {
                int rows = buf.getInt();
                ArchetypeChunk chunk = arch.appendChunkFromPool(rows);
                for (int t = 0; t < types.length; t++) {
                    chunk.setColumnVersion(types[t].id(), buf.getLong());
                }
                int handlesPos = buf.position();
                chunk.writeHandlesBytes(rows, raw, handlesPos);
                buf.position(handlesPos + rows * Long.BYTES);
                for (int r = 0; r < rows; r++) {
                    world.indexRestoredEntity(chunk.rawEntity(r), arch, Archetype.packSlot(c, r));
                }
                for (int t = 0; t < types.length; t++) {
                    ComponentType type = types[t];
                    int colPos = buf.position();
                    chunk.writeColumnBytes(type, rows, raw, colPos);
                    buf.position(colPos + rows * type.sizeBytes());
                }
            }
        }

        int sparseTagCount = buf.getInt();
        for (int i = 0; i < sparseTagCount; i++) {
            String name = readString(buf);
            int size = buf.getInt();
            SparseTagStorage storage = world.sparseTag(name);
            for (int j = 0; j < size; j++) {
                storage.add(buf.getLong());
            }
        }
        world.setChangeTickRaw(changeTick);
    }

    private static int computeRawSize(int stateCount, List<ComponentType> components, List<RelationType> relations,
                                      List<SharedComponentType<?>> sharedTypes, List<Archetype> archetypes,
                                      Map<String, SparseTagStorage> sparseTags) {
        int size = 4 + 8 + 4 + 4 + stateCount * Integer.BYTES;
        size += 4;
        for (int i = 0; i < components.size(); i++) {
            ComponentType c = components.get(i);
            size += 4 + utf8EncodedSize(c.name()) + 4 + 1;
        }
        size += 4;
        for (int i = 0; i < relations.size(); i++) {
            size += 4 + utf8EncodedSize(relations.get(i).name());
        }
        size += 4;
        for (int i = 0; i < sharedTypes.size(); i++) {
            SharedComponentType<?> st = sharedTypes.get(i);
            size += 4 + utf8EncodedSize(st.name()) + utf8EncodedSize(st.valueType().getName());
        }
        size += 4;
        for (int a = 0; a < archetypes.size(); a++) {
            Archetype arch = archetypes.get(a);
            size += 8 + 4 + arch.pairCount() * Long.BYTES;
            Object[] sVals = arch.sharedValueArray();
            size += 4;
            for (int s = 0; s < sVals.length; s++) {
                size += 4 + sharedValueSize(sVals[s]);
            }
            ComponentType[] types = arch.typeArray();
            int perRow = Long.BYTES;
            for (int t = 0; t < types.length; t++) {
                perRow += types[t].sizeBytes();
            }
            int chunkCount = arch.chunkCount();
            ArchetypeChunk[] chunks = arch.chunkArray();
            size += 4;
            for (int c = 0; c < chunkCount; c++) {
                int rows = chunks[c].size();
                size += 4 + types.length * Long.BYTES + rows * perRow;
            }
        }
        size += 4;
        for (Map.Entry<String, SparseTagStorage> entry : sparseTags.entrySet()) {
            size += utf8EncodedSize(entry.getKey()) + 4 + entry.getValue().size() * Long.BYTES;
        }
        return size;
    }

    static int utf8EncodedSize(String s) {
        return 4 + s.getBytes(StandardCharsets.UTF_8).length;
    }

    static void writeString(ByteBuffer buf, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        buf.putInt(bytes.length);
        buf.put(bytes);
    }

    static String readString(ByteBuffer buf) {
        int len = buf.getInt();
        if (len < 0 || len > buf.remaining()) {
            throw new IllegalArgumentException("invalid string length: " + len);
        }
        byte[] bytes = new byte[len];
        buf.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    static int sharedValueSize(Object val) {
        if (val instanceof MeshMaterialKey || val instanceof RenderLayer || val instanceof Long
                || val instanceof Double) {
            return 1 + 8;
        }
        if (val instanceof Integer || val instanceof Float) {
            return 1 + 4;
        }
        if (val instanceof Boolean) {
            return 1 + 1;
        }
        if (val instanceof String s) {
            return 1 + utf8EncodedSize(s);
        }
        throw new IllegalArgumentException("unsupported shared component value for binary serialization: "
                + val.getClass().getName());
    }

    static void writeSharedValue(ByteBuffer buf, Object val) {
        if (val instanceof MeshMaterialKey mm) {
            buf.put(SHARED_MESH_MATERIAL);
            buf.putInt(mm.meshId());
            buf.putInt(mm.materialId());
        } else if (val instanceof RenderLayer rl) {
            buf.put(SHARED_RENDER_LAYER);
            buf.putInt(rl.layer());
            buf.putInt(rl.sortOrder());
        } else if (val instanceof String s) {
            buf.put(SHARED_STRING);
            writeString(buf, s);
        } else if (val instanceof Integer v) {
            buf.put(SHARED_INT);
            buf.putInt(v);
        } else if (val instanceof Long v) {
            buf.put(SHARED_LONG);
            buf.putLong(v);
        } else if (val instanceof Float v) {
            buf.put(SHARED_FLOAT);
            buf.putFloat(v);
        } else if (val instanceof Double v) {
            buf.put(SHARED_DOUBLE);
            buf.putDouble(v);
        } else if (val instanceof Boolean v) {
            buf.put(SHARED_BOOLEAN);
            buf.put((byte) (v ? 1 : 0));
        } else {
            throw new IllegalArgumentException("unsupported shared component value: " + val.getClass().getName());
        }
    }

    static Object readSharedValue(ByteBuffer buf) {
        byte tag = buf.get();
        return switch (tag) {
            case SHARED_MESH_MATERIAL -> new MeshMaterialKey(buf.getInt(), buf.getInt());
            case SHARED_RENDER_LAYER -> new RenderLayer(buf.getInt(), buf.getInt());
            case SHARED_STRING -> readString(buf);
            case SHARED_INT -> buf.getInt();
            case SHARED_LONG -> buf.getLong();
            case SHARED_FLOAT -> buf.getFloat();
            case SHARED_DOUBLE -> buf.getDouble();
            case SHARED_BOOLEAN -> buf.get() != 0;
            default -> throw new IllegalArgumentException("unknown shared value tag: " + tag);
        };
    }

    static SharedComponentType<?> registerSharedByClassName(EcsWorld world, String name, String className) {
        Class<?> clazz = switch (className) {
            case "de.swfdtf.ecs.MeshMaterialKey" -> MeshMaterialKey.class;
            case "de.swfdtf.ecs.RenderLayer" -> RenderLayer.class;
            case "java.lang.String" -> String.class;
            case "java.lang.Integer" -> Integer.class;
            case "java.lang.Long" -> Long.class;
            case "java.lang.Float" -> Float.class;
            case "java.lang.Double" -> Double.class;
            case "java.lang.Boolean" -> Boolean.class;
            default -> throw new IllegalArgumentException("unsupported shared component class: " + className);
        };
        return world.sharedComponent(name, clazz);
    }
}
