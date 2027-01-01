package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stores only variables that differ from their declared {@code default} ({@code #2306}). Variables are addressed by
 * their position in the declaration order; supported values are {@code Boolean}, {@code Integer}, {@code Long},
 * {@code Double} and {@code String}.
 */
public final class DefaultValueOmissionEncoder {

    private DefaultValueOmissionEncoder() {
    }

    /**
     * Encodes the changed variables.
     *
     * @param defaults declared defaults in declaration order
     * @param current  current values
     * @return body: count, then index and value of each changed variable
     */
    public static byte[] encode(Map<String, Object> defaults, Map<String, Object> current) {
        List<int[]> changed = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        int index = 0;
        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            Object value = current.getOrDefault(entry.getKey(), entry.getValue());
            if (!Objects.equals(value, entry.getValue())) {
                changed.add(new int[] {index});
                values.add(value);
            }
            index++;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        VarInt.writeUnsigned(out, changed.size());
        for (int i = 0; i < changed.size(); i++) {
            VarInt.writeUnsigned(out, changed.get(i)[0]);
            write(out, values.get(i));
        }
        return out.toByteArray();
    }

    /**
     * Restores all variables.
     *
     * @param defaults declared defaults in the same order as when encoding
     * @param body     encoded changes
     * @return defaults overlaid with the changes
     */
    public static Map<String, Object> decode(Map<String, Object> defaults, byte[] body) {
        Map<String, Object> state = new LinkedHashMap<>(defaults);
        List<String> names = new ArrayList<>(defaults.keySet());
        ByteBuffer in = ByteBuffer.wrap(body);
        long count = VarInt.readUnsigned(in);
        for (long i = 0; i < count; i++) {
            String name = names.get(Math.toIntExact(VarInt.readUnsigned(in)));
            state.put(name, read(in));
        }
        return state;
    }

    private static void write(ByteArrayOutputStream out, Object value) {
        if (value == null) {
            out.write(0);
        } else if (value instanceof Boolean b) {
            out.write(b ? 2 : 1);
        } else if (value instanceof Integer n) {
            out.write(3);
            VarInt.writeUnsigned(out, VarInt.zigzag(n));
        } else if (value instanceof Long n) {
            out.write(4);
            VarInt.writeUnsigned(out, VarInt.zigzag(n));
        } else if (value instanceof Double d) {
            out.write(5);
            out.writeBytes(ByteBuffer.allocate(Double.BYTES).putDouble(d).array());
        } else if (value instanceof String s) {
            out.write(6);
            byte[] utf8 = s.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            VarInt.writeUnsigned(out, utf8.length);
            out.writeBytes(utf8);
        } else {
            throw new IllegalArgumentException("unsupported value type " + value.getClass().getName());
        }
    }

    private static Object read(ByteBuffer in) {
        int tag = in.get();
        return switch (tag) {
            case 0 -> null;
            case 1 -> Boolean.FALSE;
            case 2 -> Boolean.TRUE;
            case 3 -> (int) VarInt.unzigzag(VarInt.readUnsigned(in));
            case 4 -> VarInt.unzigzag(VarInt.readUnsigned(in));
            case 5 -> in.getDouble();
            case 6 -> {
                long length = VarInt.readUnsigned(in);
                if (length < 0 || length > in.remaining()) {
                    throw new IllegalArgumentException("string longer than the data: " + length);
                }
                byte[] utf8 = new byte[(int) length];
                in.get(utf8);
                yield new String(utf8, java.nio.charset.StandardCharsets.UTF_8);
            }
            default -> throw new IllegalArgumentException("unknown value tag " + tag);
        };
    }
}
