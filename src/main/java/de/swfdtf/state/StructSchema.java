package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Versioniertes Schema eines {@code .vjava}-Structs oder -Enums ({@code #1039}).
 *
 * <p>Der {@link #fingerprint()} ist ein deterministischer FNV-1a-64-Hash über die kanonische Form
 * ({@code KIND Name{feld:Typ;...}}) und hängt nur von Art, Name, Feldnamen, Feldtypen und deren Reihenfolge ab —
 * nicht von der Versionsnummer. Damit fällt eine Strukturänderung ohne Versionssprung beim Laden auf.
 * Für Enums sind die {@link #fields()} die Varianten (Typ = Payload-Beschreibung, z. B. {@code ""}).</p>
 *
 * @param kind    Art
 * @param name    Typname
 * @param version Schema-Version ({@code >= 1})
 * @param fields  Felder bzw. Varianten in Deklarationsreihenfolge (Namen eindeutig)
 */
public record StructSchema(Kind kind, String name, int version, List<Field> fields) {

    private static final long FNV_OFFSET = 0xCBF2_9CE4_8422_2325L;
    private static final long FNV_PRIME = 0x0000_0100_0000_01B3L;

    /** Art des Schemas. */
    public enum Kind {
        /** Struct/Record mit benannten Feldern. */
        STRUCT,
        /** Enum mit Varianten. */
        ENUM
    }

    /**
     * Feld (bzw. Enum-Variante).
     *
     * @param name Name
     * @param type Typbeschreibung (z. B. {@code Int}, {@code String})
     */
    public record Field(String name, String type) {

        /**
         * Validiert das Feld.
         *
         * @param name Name
         * @param type Typbeschreibung
         */
        public Field {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
        }
    }

    /**
     * Validiert das Schema.
     *
     * @param kind    Art
     * @param name    Typname
     * @param version Version
     * @param fields  Felder
     * @throws IllegalArgumentException bei Version {@code < 1} oder doppelten Feldnamen
     */
    public StructSchema {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(name, "name");
        if (version < 1) {
            throw new IllegalArgumentException("schema version must be >= 1");
        }
        fields = List.copyOf(fields);
        Set<String> names = new HashSet<>();
        for (Field field : fields) {
            if (!names.add(field.name())) {
                throw new IllegalArgumentException("duplicate field " + field.name() + " in " + name);
            }
        }
    }

    /**
     * Kurzform für ein Struct-Schema aus {@code name, typ, name, typ, ...}.
     *
     * @param name          Typname
     * @param version       Version
     * @param namesAndTypes abwechselnd Feldname und Typ
     * @return Schema
     * @throws IllegalArgumentException bei ungerader Argumentzahl
     */
    public static StructSchema struct(String name, int version, String... namesAndTypes) {
        if (namesAndTypes.length % 2 != 0) {
            throw new IllegalArgumentException("expected name/type pairs");
        }
        List<Field> fields = new ArrayList<>();
        for (int i = 0; i < namesAndTypes.length; i += 2) {
            fields.add(new Field(namesAndTypes[i], namesAndTypes[i + 1]));
        }
        return new StructSchema(Kind.STRUCT, name, version, fields);
    }

    /**
     * Kurzform für ein Enum-Schema.
     *
     * @param name     Typname
     * @param version  Version
     * @param variants Variantennamen
     * @return Schema
     */
    public static StructSchema enumeration(String name, int version, String... variants) {
        List<Field> fields = new ArrayList<>();
        for (String variant : variants) {
            fields.add(new Field(variant, ""));
        }
        return new StructSchema(Kind.ENUM, name, version, fields);
    }

    /**
     * Liefert die Feldnamen in Deklarationsreihenfolge.
     *
     * @return Namen
     */
    public List<String> fieldNames() {
        List<String> names = new ArrayList<>(fields.size());
        for (Field field : fields) {
            names.add(field.name());
        }
        return names;
    }

    /**
     * Liefert die kanonische Form, über die der Fingerprint gebildet wird.
     *
     * @return z. B. {@code STRUCT Player{name:String;hp:Int;}}
     */
    public String canonicalForm() {
        StringBuilder sb = new StringBuilder().append(kind).append(' ').append(name).append('{');
        for (Field field : fields) {
            sb.append(field.name()).append(':').append(field.type()).append(';');
        }
        return sb.append('}').toString();
    }

    /**
     * Liefert den deterministischen Schema-Fingerprint (FNV-1a 64 über {@link #canonicalForm()}).
     *
     * @return 16-stelliger Hex-String
     */
    public String fingerprint() {
        long hash = FNV_OFFSET;
        for (byte b : canonicalForm().getBytes(StandardCharsets.UTF_8)) {
            hash ^= b & 0xFF;
            hash *= FNV_PRIME;
        }
        return String.format(Locale.ROOT, "%016x", hash);
    }
}
