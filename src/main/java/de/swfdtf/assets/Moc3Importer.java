package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Importer für Live2D-Cubism-Modelle ({@code #5636}): liest den {@code .moc3}-Header und die {@code model3.json},
 * prüft die Cubism-Version und extrahiert Parameter, Parts und Drawables.
 *
 * <p>Quelle ist entweder eine {@code .moc3}-Datei (Magic {@code MOC3}) oder eine {@code model3.json}, deren
 * {@code FileReferences.Moc} über den Resolver zu den moc3-Bytes aufgelöst wird. Artefakt {@value #ARTIFACT} ist
 * {@link Moc3Model#toSettings()} in kanonischer Textform; {@link Moc3Model#applyTo(AssetMeta)} übernimmt dieselben
 * Werte in die {@code .vmeta}.</p>
 *
 * <p>Layout nach der öffentlichen Beschreibung des Formats (OpenL2D/moc3ingbird {@code moc3.hexpat}): Header 64 Byte
 * (Magic, Versionsbyte 1–5, Big-Endian-Flag), Section-Offset-Tabelle bei {@code 0x40} aus {@code u32}-Offsets,
 * Count-Info-Tabelle mit Zählern (Parts, Deformer, Warp, Rotation, Art-Meshes, Parameter …), IDs als feste
 * 64-Byte-Felder. Da die Tabelle je nach Cubism-Version Platzhalter-Slots („runtime space“) vor den ID-Feldern
 * führt, werden beide bekannten Slot-Belegungen gegen die Dateiinhalte validiert (Offsets im Bereich, gültige
 * ID-Zeichen); passt keine, wird die Datei als beschädigt abgewiesen. Bekannte Einschränkung: es lag kein offiziell
 * exportiertes Cubism-Modell zur Verifikation vor.</p>
 */
public final class Moc3Importer implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.model.moc3";

    /** Name des Metadaten-Artefakts. */
    public static final String ARTIFACT = "model.meta";

    private static final int HEADER_LENGTH = 64;
    private static final int SECTION_TABLE = 0x40;
    private static final int ID_LENGTH = 64;
    private static final int MAX_COUNT = 1 << 20;
    private static final String[] CUBISM = {null, "3.0", "3.3", "4.0", "4.2", "5.0"};

    /** Slot-Indizes (Teile, Art-Meshes, Parameter-IDs) der beiden bekannten Tabellenbelegungen. */
    private static final int[][] LAYOUTS = {
        {3, 33, 50},
        {2, 27, 43},
    };

    private final Function<String, byte[]> resolver;

    /** Erzeugt einen Importer, der nur direkte {@code .moc3}-Quellen versteht. */
    public Moc3Importer() {
        this(null);
    }

    /**
     * Erzeugt einen Importer mit Auflösung der moc3-Datei einer {@code model3.json}.
     *
     * @param resolver liefert die Bytes zu einem {@code FileReferences.Moc}-Pfad oder {@code null}
     */
    public Moc3Importer(Function<String, byte[]> resolver) {
        this.resolver = resolver;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        context.writeArtifact(ARTIFACT, extract(source, resolver).toSettings().canonicalBytes());
    }

    /**
     * Extrahiert die Modellmetadaten aus einer moc3- oder model3.json-Quelle.
     *
     * @param source moc3- oder model3.json-Bytes
     * @param resolver Auflösung der moc3-Datei bei model3.json (darf {@code null} sein)
     * @return Metadaten
     * @throws IllegalArgumentException bei unbekannter Version, beschädigten oder unlesbaren Daten
     */
    public static Moc3Model extract(byte[] source, Function<String, byte[]> resolver) {
        if (source.length >= 4 && source[0] == 'M' && source[1] == 'O' && source[2] == 'C' && source[3] == '3') {
            return parseMoc3(source, "", List.of());
        }
        JsonObject root;
        try {
            root = JsonParser.parseString(new String(source, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Weder moc3 (Magic 'MOC3') noch model3.json: " + e.getMessage(), e);
        }
        if (!root.has("Version") || root.get("Version").getAsInt() != 3) {
            throw new IllegalArgumentException("model3.json: Version "
                    + (root.has("Version") ? root.get("Version").getAsString() : "fehlt") + " nicht unterstützt (3)");
        }
        JsonObject refs = root.has("FileReferences") ? root.getAsJsonObject("FileReferences") : null;
        if (refs == null || !refs.has("Moc")) {
            throw new IllegalArgumentException("model3.json: FileReferences.Moc fehlt");
        }
        String mocFile = refs.get("Moc").getAsString();
        byte[] moc = resolver == null ? null : resolver.apply(mocFile);
        if (moc == null) {
            throw new IllegalArgumentException("moc3-Datei nicht auflösbar: " + mocFile);
        }
        List<String> textures = new ArrayList<>();
        if (refs.has("Textures")) {
            JsonArray array = refs.getAsJsonArray("Textures");
            for (JsonElement texture : array) {
                textures.add(texture.getAsString());
            }
        }
        return parseMoc3(moc, mocFile, textures);
    }

    /**
     * Parst eine moc3-Datei.
     *
     * @param moc moc3-Bytes
     * @param mocFile Dateiname für die Metadaten
     * @param textures Texturen für die Metadaten
     * @return Metadaten
     * @throws IllegalArgumentException bei unbekannter Version oder beschädigter Datei
     */
    static Moc3Model parseMoc3(byte[] moc, String mocFile, List<String> textures) {
        if (moc.length < HEADER_LENGTH || moc[0] != 'M' || moc[1] != 'O' || moc[2] != 'C' || moc[3] != '3') {
            throw new IllegalArgumentException("Keine moc3-Datei (Magic 'MOC3' fehlt)");
        }
        int version = moc[4];
        if (version < 1 || version >= CUBISM.length) {
            throw new IllegalArgumentException("Unbekannte moc3-Version " + (version & 0xFF)
                    + " (unterstützt: 1-5 = Cubism 3.0-5.0)");
        }
        ByteBuffer buffer = ByteBuffer.wrap(moc).order(moc[5] != 0 ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
        long countOffset = unsigned(buffer, SECTION_TABLE);
        require(countOffset + 24 <= moc.length, "Count-Info-Tabelle außerhalb der Datei");
        int parts = count(buffer, countOffset, 0);
        int artMeshes = count(buffer, countOffset, 4);
        int parameters = count(buffer, countOffset, 5);
        for (int[] layout : LAYOUTS) {
            Moc3Model model = tryLayout(buffer, version, layout, parts, artMeshes, parameters, mocFile, textures);
            if (model != null) {
                return model;
            }
        }
        throw new IllegalArgumentException("moc3 beschädigt oder unbekanntes Tabellenlayout (Version "
                + CUBISM[version] + ")");
    }

    private static Moc3Model tryLayout(ByteBuffer buffer, int version, int[] layout, int parts, int artMeshes,
            int parameters, String mocFile, List<String> textures) {
        List<String> partIds = ids(buffer, layout[0], parts);
        List<String> meshIds = ids(buffer, layout[1], artMeshes);
        List<String> paramIds = ids(buffer, layout[2], parameters);
        long[] max = floats(buffer, layout[2] + 1, parameters);
        long[] min = floats(buffer, layout[2] + 2, parameters);
        long[] def = floats(buffer, layout[2] + 3, parameters);
        if (partIds == null || meshIds == null || paramIds == null || max == null || min == null || def == null) {
            return null;
        }
        List<Moc3Model.Parameter> list = new ArrayList<>();
        for (int i = 0; i < parameters; i++) {
            float lo = Float.intBitsToFloat((int) min[i]);
            float hi = Float.intBitsToFloat((int) max[i]);
            float df = Float.intBitsToFloat((int) def[i]);
            if (Float.isNaN(lo) || Float.isNaN(hi) || Float.isNaN(df) || lo > hi) {
                return null;
            }
            list.add(new Moc3Model.Parameter(paramIds.get(i), lo, hi, df));
        }
        return new Moc3Model(version, CUBISM[version], list, partIds, meshIds, mocFile, textures);
    }

    /** Liest {@code n} IDs der Slot-Tabelle oder {@code null}, wenn Offsets oder Zeichen nicht plausibel sind. */
    private static List<String> ids(ByteBuffer buffer, int slot, int n) {
        if (n == 0) {
            return List.of();
        }
        long offset = slotOffset(buffer, slot);
        if (offset < 0 || offset + (long) n * ID_LENGTH > buffer.limit()) {
            return null;
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int start = (int) offset + i * ID_LENGTH;
            int end = start;
            while (end < start + ID_LENGTH && buffer.get(end) != 0) {
                int c = buffer.get(end);
                if (c < 0x21 || c > 0x7E) {
                    return null;
                }
                end++;
            }
            if (end == start || end == start + ID_LENGTH) {
                return null;
            }
            result.add(new String(buffer.array(), start, end - start, StandardCharsets.US_ASCII));
        }
        return result;
    }

    /** Liest {@code n} 32-Bit-Rohwerte (als Bitmuster) oder {@code null} bei ungültigem Offset. */
    private static long[] floats(ByteBuffer buffer, int slot, int n) {
        if (n == 0) {
            return new long[0];
        }
        long offset = slotOffset(buffer, slot);
        if (offset < 0 || offset + 4L * n > buffer.limit()) {
            return null;
        }
        long[] values = new long[n];
        for (int i = 0; i < n; i++) {
            values[i] = buffer.getInt((int) offset + 4 * i);
        }
        return values;
    }

    private static long slotOffset(ByteBuffer buffer, int slot) {
        int position = SECTION_TABLE + 4 * slot;
        if (position + 4 > buffer.limit()) {
            return -1;
        }
        long offset = unsigned(buffer, position);
        return offset < HEADER_LENGTH || offset > buffer.limit() ? -1 : offset;
    }

    private static int count(ByteBuffer buffer, long base, int index) {
        long value = unsigned(buffer, (int) base + 4 * index);
        require(value <= MAX_COUNT, "Unplausibler Zähler " + value);
        return (int) value;
    }

    private static long unsigned(ByteBuffer buffer, int position) {
        return Integer.toUnsignedLong(buffer.getInt(position));
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException("moc3 beschädigt: " + message);
        }
    }
}
