package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import javax.lang.model.element.TypeElement;

/**
 * SHA-256 over field id, type and nullability of a {@link SaveRecord}, independent of layout, comments, methods and
 * declaration order ({@code #2347}). For annotation processors, because {@link FieldId} is gone at run time.
 * Primitive components are not nullable, all others are.
 */
public final class SchemaCanonicalFingerprint {

    private SchemaCanonicalFingerprint() {
    }

    /**
     * Fingerprint of a record as seen by the compiler.
     *
     * @param record annotated record
     * @return 64 hex digits
     * @throws IllegalArgumentException if a component has no or a duplicate field id
     */
    public static String of(TypeElement record) {
        SortedMap<Integer, String> fields = new TreeMap<>();
        for (var component : record.getRecordComponents()) {
            FieldId id = component.getAnnotation(FieldId.class);
            var type = component.asType();
            String line = type.toString().replaceAll("@[\\w.]+(\\([^)]*\\))?\\s*", "")
                    + (type.getKind().isPrimitive() ? " required" : " nullable");
            if (id == null || fields.put(id.value(), line) != null) {
                throw new IllegalArgumentException("missing or duplicate @FieldId: " + component.getSimpleName());
            }
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            List<String> lines = fields.entrySet().stream().map(e -> e.getKey() + " " + e.getValue() + "\n").toList();
            lines.forEach(line -> digest.update(line.getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
