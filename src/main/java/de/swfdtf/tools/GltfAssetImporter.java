package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportContext;
import de.swfdtf.assets.ImportSettings;

import java.nio.charset.StandardCharsets;

/**
 * Importer {@code kagayaki.model.gltf} ({@code #5631}) für glTF-2.0-JSON-Dateien.
 *
 * <p>Der Importer validiert Version und Struktur und legt die Zusammenfassung {@value #ARTIFACT} ab. Er liest
 * ausschließlich die übergebenen Bytes (keine Dateizugriffe). GLB-Container werden abgelehnt. Jede Änderung am
 * Ausgabeformat erhöht {@link #VERSION}; dadurch werden nur glTF-Assets beim nächsten Import neu erzeugt.</p>
 */
public final class GltfAssetImporter implements AssetImporter {

    /** Stabile Importer-ID. */
    public static final String ID = "kagayaki.model.gltf";

    /** Artefaktname der Zusammenfassung. */
    public static final String ARTIFACT = "model.summary";

    /** Aktuelle Importer-Version. */
    public static final int VERSION = 1;

    private static final byte[] GLB_MAGIC = {'g', 'l', 'T', 'F'};

    /** Erzeugt den Importer. */
    public GltfAssetImporter() {
        // Zustandslos; alle Ausgaben laufen über den ImportContext.
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return VERSION;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        if (source.length >= GLB_MAGIC.length && source[0] == GLB_MAGIC[0] && source[1] == GLB_MAGIC[1]
                && source[2] == GLB_MAGIC[2] && source[3] == GLB_MAGIC[3]) {
            throw new IllegalArgumentException("GLB-Container werden nicht unterstützt, nur glTF-JSON");
        }
        JsonObject root = parse(source);
        JsonObject asset = root.has("asset") && root.get("asset").isJsonObject() ? root.getAsJsonObject("asset") : null;
        String version = asset != null && asset.has("version") ? asset.get("version").getAsString() : "";
        if (!version.startsWith("2.")) {
            throw new IllegalArgumentException("Nicht unterstützte glTF-Version: '" + version + "'");
        }
        String summary = "gltf=" + version + "\nmeshes=" + count(root, "meshes") + "\nnodes=" + count(root, "nodes")
                + "\n";
        context.writeArtifact(ARTIFACT, summary.getBytes(StandardCharsets.UTF_8));
    }

    private static JsonObject parse(byte[] source) {
        JsonElement element;
        try {
            element = JsonParser.parseString(new String(source, StandardCharsets.UTF_8));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Ungültiges glTF-JSON: " + ex.getMessage(), ex);
        }
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException("glTF-Wurzel ist kein JSON-Objekt");
        }
        return element.getAsJsonObject();
    }

    private static int count(JsonObject root, String key) {
        return root.has(key) && root.get(key).isJsonArray() ? root.getAsJsonArray(key).size() : 0;
    }
}
