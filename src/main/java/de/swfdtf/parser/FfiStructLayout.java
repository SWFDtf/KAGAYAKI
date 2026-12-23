package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Berechnet das C-Speicherlayout von Structs nach den LP64-Regeln (natürliche Ausrichtung, Padding am Ende) und
 * liest dafür eine kleine Teilmenge von C-Struct-Deklarationen (Ziel {@code #1175}).
 *
 * <p>Unterstützt sind {@code int8_t}, {@code int16_t}, {@code int32_t}, {@code int64_t}, {@code float}, {@code double}
 * und Zeiger ({@code void*}) sowie einfache Felder mit fester Länge ({@code double pos[2];}). Die Ausgabe ist ein
 * Layoutmodell; Panama-Wrapper werden daraus nicht erzeugt.
 */
final class FfiStructLayout {

    private static final Pattern STRUCT = Pattern.compile("struct\\s+(\\w+)\\s*\\{([^}]*)\\}\\s*;");
    private static final Pattern FIELD =
            Pattern.compile("^\\s*(\\w+)\\s*(\\*?)\\s*(\\w+)\\s*(?:\\[(\\d+)\\])?\\s*;\\s*$");

    private FfiStructLayout() {
    }

    /**
     * Unterstützte C-Grundtypen mit Größe und Ausrichtung (beide in Byte).
     */
    enum CType {
        INT8("int8_t", 1),
        INT16("int16_t", 2),
        INT32("int32_t", 4),
        INT64("int64_t", 8),
        FLOAT("float", 4),
        DOUBLE("double", 8),
        POINTER("void*", 8);

        private final String cName;
        private final int size;

        CType(String cName, int size) {
            this.cName = cName;
            this.size = size;
        }

        /**
         * Liefert den C-Namen des Typs.
         *
         * @return C-Typname
         */
        String cName() {
            return cName;
        }

        /**
         * Liefert Größe und Ausrichtung des Typs.
         *
         * @return Byte
         */
        int size() {
            return size;
        }

        /**
         * Sucht den Typ zu einem C-Namen.
         *
         * @param cName C-Typname, etwa {@code int32_t}
         * @return Typ
         * @throws IllegalArgumentException bei nicht unterstütztem Typ
         */
        static CType of(String cName) {
            for (CType type : values()) {
                if (type.cName.equals(cName)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Nicht unterstützter C-Typ: " + cName);
        }
    }

    /**
     * Feld eines Structs.
     *
     * @param name Feldname
     * @param type Grundtyp
     * @param count Anzahl Elemente (1 für Skalare)
     */
    record Field(String name, CType type, int count) {
        /**
         * Prüft die Elementanzahl.
         */
        Field {
            if (count < 1) {
                throw new IllegalArgumentException("Feldlänge muss mindestens 1 sein: " + name);
            }
        }
    }

    /**
     * Berechnetes Layout eines Structs.
     *
     * @param name Structname
     * @param size Gesamtgröße inklusive Endpadding
     * @param alignment Ausrichtung des Structs
     * @param offsets Feldname auf Byte-Offset in Deklarationsreihenfolge
     */
    record Layout(String name, int size, int alignment, Map<String, Integer> offsets) {
        /**
         * Kopiert die Offsettabelle.
         */
        Layout {
            offsets = Map.copyOf(new LinkedHashMap<>(offsets));
        }
    }

    /**
     * Berechnet das Layout nach C-Regeln: jedes Feld wird auf seine Ausrichtung gehoben, die Struct-Größe wird auf
     * die größte Ausrichtung aufgerundet.
     *
     * @param name Structname
     * @param fields Felder in Deklarationsreihenfolge
     * @return Layout
     */
    static Layout layout(String name, List<Field> fields) {
        Map<String, Integer> offsets = new LinkedHashMap<>();
        int offset = 0;
        int alignment = 1;
        for (Field field : fields) {
            int align = field.type().size();
            offset = roundUp(offset, align);
            if (offsets.put(field.name(), offset) != null) {
                throw new IllegalArgumentException("Doppeltes Feld " + field.name() + " in " + name);
            }
            offset += field.type().size() * field.count();
            alignment = Math.max(alignment, align);
        }
        return new Layout(name, roundUp(offset, alignment), alignment, offsets);
    }

    /**
     * Liest alle {@code struct}-Deklarationen eines Textes und berechnet deren Layout.
     *
     * @param header C-Quelltext mit Struct-Deklarationen
     * @return Layouts in Quelltextreihenfolge
     * @throws IllegalArgumentException bei nicht erkannter Feldzeile oder nicht unterstütztem Typ
     */
    static List<Layout> parse(String header) {
        List<Layout> result = new ArrayList<>();
        Matcher struct = STRUCT.matcher(header);
        while (struct.find()) {
            List<Field> fields = new ArrayList<>();
            for (String line : struct.group(2).split(";")) {
                if (line.isBlank()) {
                    continue;
                }
                Matcher field = FIELD.matcher(line + ";");
                if (!field.matches()) {
                    throw new IllegalArgumentException("Feldzeile nicht erkannt: " + line.trim());
                }
                String cType = field.group(2).isEmpty() ? field.group(1) : field.group(1) + "*";
                int count = field.group(4) == null ? 1 : Integer.parseInt(field.group(4));
                fields.add(new Field(field.group(3), CType.of(cType), count));
            }
            result.add(layout(struct.group(1), fields));
        }
        return List.copyOf(result);
    }

    private static int roundUp(int value, int alignment) {
        return (value + alignment - 1) / alignment * alignment;
    }
}
