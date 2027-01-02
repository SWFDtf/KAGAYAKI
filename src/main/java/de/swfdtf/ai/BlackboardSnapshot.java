package de.swfdtf.ai;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Binäre Sicherung von {@code ENTITY}- und {@code GLOBAL}-Tafeln mit Typangabe ({@code #4455}), etwa als Segment eines
 * {@link de.swfdtf.state.SegmentDirectoryContainer}. Unterstützt Boolean, Integer, Long, Float, Double, String und
 * UUID.
 */
public final class BlackboardSnapshot {

    private static final int MAGIC = 0x4B414242; // "KABB"
    private static final Class<?>[] TYPES = {
        Boolean.class, Integer.class, Long.class, Float.class, Double.class, String.class, UUID.class};

    private BlackboardSnapshot() {
    }

    /**
     * Sichert die eigenen Werte jeder Tafel.
     *
     * @param registry Schlüssel
     * @param boards   {@code ENTITY}- oder {@code GLOBAL}-Tafeln
     * @return Bytes
     */
    public static byte[] write(BlackboardRegistry registry, Blackboard... boards) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(boards.length);
            for (Blackboard board : boards) {
                checkScope(board);
                var set = registry.keys().stream()
                        .filter(k -> k.scope() == board.scope() && board.contains(k)).toList();
                out.writeByte(board.scope().ordinal());
                out.writeInt(set.size());
                for (BlackboardKey<?> key : set) {
                    out.writeUTF(key.name());
                    writeValue(out, key, board.get(key));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Stellt die Tafeln wieder her; nicht gesicherte Schlüssel ihres Scopes werden gelöscht.
     *
     * @param data     Bytes von {@link #write}
     * @param registry Schlüssel
     * @param boards   Tafeln in derselben Reihenfolge wie beim Sichern
     * @throws IOException wenn Daten, Reihenfolge oder Typen nicht passen
     */
    public static void read(byte[] data, BlackboardRegistry registry, Blackboard... boards) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC || in.readInt() != boards.length) {
                throw new IOException("not a blackboard snapshot for " + boards.length + " boards");
            }
            for (Blackboard board : boards) {
                checkScope(board);
                if (in.readByte() != board.scope().ordinal()) {
                    throw new IOException("board scope does not match the snapshot");
                }
                Set<String> restored = new HashSet<>();
                for (int i = in.readInt(); i > 0; i--) {
                    String name = in.readUTF();
                    BlackboardKey<?> key = registry.find(name);
                    int tag = in.readByte();
                    if (key == null || key.scope() != board.scope() || tag < 0 || tag >= TYPES.length
                            || key.type() != TYPES[tag]) {
                        throw new IOException("unknown or retyped key " + name);
                    }
                    restore(board, key, readValue(in, tag));
                    restored.add(name);
                }
                for (BlackboardKey<?> key : registry.keys()) {
                    if (key.scope() == board.scope() && !restored.contains(key.name())) {
                        board.remove(key);
                    }
                }
            }
        }
    }

    private static void checkScope(Blackboard board) {
        if (board.scope() != BlackboardScope.ENTITY && board.scope() != BlackboardScope.GLOBAL) {
            throw new IllegalArgumentException("only ENTITY and GLOBAL boards are saved");
        }
    }

    private static <T> void restore(Blackboard board, BlackboardKey<T> key, Object value) {
        board.set(key, key.type().cast(value));
    }

    private static void writeValue(DataOutputStream out, BlackboardKey<?> key, Object value) throws IOException {
        int tag = 0;
        while (tag < TYPES.length && TYPES[tag] != key.type()) {
            tag++;
        }
        if (tag == TYPES.length) {
            throw new IllegalStateException("cannot save key " + key.name() + " of type " + key.type().getName());
        }
        out.writeByte(tag);
        switch (value) {
            case Boolean b -> out.writeBoolean(b);
            case Integer i -> out.writeInt(i);
            case Long l -> out.writeLong(l);
            case Float f -> out.writeFloat(f);
            case Double d -> out.writeDouble(d);
            case String s -> out.writeUTF(s);
            case UUID u -> {
                out.writeLong(u.getMostSignificantBits());
                out.writeLong(u.getLeastSignificantBits());
            }
            default -> throw new IllegalStateException("unsupported value " + value);
        }
    }

    private static Object readValue(DataInputStream in, int tag) throws IOException {
        return switch (tag) {
            case 0 -> in.readBoolean();
            case 1 -> in.readInt();
            case 2 -> in.readLong();
            case 3 -> in.readFloat();
            case 4 -> in.readDouble();
            case 5 -> in.readUTF();
            default -> new UUID(in.readLong(), in.readLong());
        };
    }
}
