package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.IOException;
import java.io.StringReader;
import java.net.URLDecoder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Erkennt beim Import von glTF/GLB, Tiled (TMX/TMJ) und Live2D ({@code model3.json}) fehlende extern referenzierte
 * Dateien und meldet jede als {@link ImportWarning} mit Code {@value ImportWarning#MISSING_REF}, Pfad und Quellstelle
 * ({@code #5640}).
 *
 * <p>Quellstellen: bei glTF der Materialname ({@code material "Name"}, sonst {@code materials[i]}) je Material, das
 * die fehlende Textur verwendet, sowie {@code images[i]}/{@code buffers[i]} für nicht verwendete Bilder und Puffer;
 * bei Tiled Tileset-, Ebenen- und Objektnamen; bei Live2D der JSON-Pfad ({@code FileReferences.Textures[1]}).
 * Referenzen werden relativ zum Verzeichnis der Quelldatei aufgelöst; {@code data:}-URIs und URLs mit Schema sind
 * eingebettet bzw. extern und werden nicht geprüft. Pfade, die den Projektstamm verlassen, gelten als fehlend.</p>
 */
public final class MissingReferenceScanner {

    /** Dateizugriff relativ zum Projektstamm. */
    public interface FileAccess {

        /**
         * Prüft, ob eine Datei existiert.
         *
         * @param path Pfad relativ zum Projektstamm (Schrägstriche)
         * @return {@code true}, wenn vorhanden
         */
        boolean exists(String path);

        /**
         * Liest eine Datei.
         *
         * @param path Pfad relativ zum Projektstamm
         * @return Inhalt oder {@code null}, wenn nicht vorhanden
         */
        byte[] read(String path);

        /**
         * Dateizugriff auf ein Verzeichnis im Dateisystem.
         *
         * @param root Projektstamm
         * @return Zugriff
         */
        static FileAccess of(Path root) {
            Path base = root.toAbsolutePath().normalize();
            return new FileAccess() {
                @Override
                public boolean exists(String path) {
                    return resolve(path) != null;
                }

                @Override
                public byte[] read(String path) {
                    Path file = resolve(path);
                    try {
                        return file == null ? null : java.nio.file.Files.readAllBytes(file);
                    } catch (IOException e) {
                        return null;
                    }
                }

                private Path resolve(String path) {
                    try {
                        Path file = base.resolve(path).normalize();
                        return file.startsWith(base) && java.nio.file.Files.isRegularFile(file) ? file : null;
                    } catch (InvalidPathException e) {
                        return null;
                    }
                }
            };
        }
    }

    private final FileAccess files;
    private final String sourcePath;
    private final String baseDir;
    private final List<ImportWarning> warnings = new ArrayList<>();
    private final Set<String> seen = new LinkedHashSet<>();

    private MissingReferenceScanner(FileAccess files, String sourcePath) {
        this.files = Objects.requireNonNull(files, "files");
        this.sourcePath = sourcePath == null ? "" : sourcePath.replace('\\', '/');
        int slash = this.sourcePath.lastIndexOf('/');
        this.baseDir = slash < 0 ? "" : this.sourcePath.substring(0, slash + 1);
    }

    /**
     * Prüft eine glTF- oder GLB-Datei.
     *
     * @param source Dateiinhalt (JSON oder GLB)
     * @param sourcePath Pfad der Quelldatei relativ zum Projektstamm
     * @param files Dateizugriff
     * @return Warnungen in stabiler Reihenfolge
     * @throws IllegalArgumentException wenn die Datei kein gültiges glTF ist
     */
    public static List<ImportWarning> scanGltf(byte[] source, String sourcePath, FileAccess files) {
        MissingReferenceScanner scanner = new MissingReferenceScanner(files, sourcePath);
        scanner.gltf(source);
        return scanner.warnings;
    }

    /**
     * Prüft eine Tiled-Karte (TMX oder TMJ), einschließlich extern referenzierter Tilesets.
     *
     * @param source Dateiinhalt
     * @param sourcePath Pfad der Quelldatei relativ zum Projektstamm
     * @param files Dateizugriff
     * @return Warnungen in stabiler Reihenfolge
     * @throws IllegalArgumentException wenn die Datei nicht lesbar ist
     */
    public static List<ImportWarning> scanTiled(byte[] source, String sourcePath, FileAccess files) {
        MissingReferenceScanner scanner = new MissingReferenceScanner(files, sourcePath);
        scanner.tiled(source, scanner.baseDir);
        return scanner.warnings;
    }

    /**
     * Prüft eine Live2D-{@code model3.json}.
     *
     * @param source Dateiinhalt
     * @param sourcePath Pfad der Quelldatei relativ zum Projektstamm
     * @param files Dateizugriff
     * @return Warnungen in stabiler Reihenfolge
     * @throws IllegalArgumentException wenn die Datei kein gültiges JSON ist
     */
    public static List<ImportWarning> scanLive2d(byte[] source, String sourcePath, FileAccess files) {
        MissingReferenceScanner scanner = new MissingReferenceScanner(files, sourcePath);
        scanner.live2d(source);
        return scanner.warnings;
    }

    // ---- glTF ----

    private void gltf(byte[] source) {
        JsonObject root = parseObject(gltfJson(source), "glTF");
        JsonArray images = array(root, "images");
        JsonArray textures = array(root, "textures");
        JsonArray materials = array(root, "materials");
        Set<Integer> usedImages = new LinkedHashSet<>();
        for (int m = 0; m < materials.size(); m++) {
            JsonObject material = materials.get(m).getAsJsonObject();
            String label = material.has("name") ? "material \"" + material.get("name").getAsString() + "\""
                    : "materials[" + m + "]";
            for (int texIndex : materialTextures(material)) {
                int image = textureSource(textures, texIndex);
                if (image < 0 || image >= images.size()) {
                    continue;
                }
                usedImages.add(image);
                String uri = uriOf(images.get(image));
                if (uri != null) {
                    check(uri, label);
                }
            }
        }
        for (int i = 0; i < images.size(); i++) {
            String uri = uriOf(images.get(i));
            if (uri != null && !usedImages.contains(i)) {
                check(uri, "images[" + i + "]");
            }
        }
        JsonArray buffers = array(root, "buffers");
        for (int i = 0; i < buffers.size(); i++) {
            String uri = uriOf(buffers.get(i));
            if (uri != null) {
                check(uri, "buffers[" + i + "]");
            }
        }
    }

    private static String gltfJson(byte[] source) {
        if (source.length >= 20 && source[0] == 'g' && source[1] == 'l' && source[2] == 'T' && source[3] == 'F') {
            ByteBuffer buffer = ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN);
            long length = Integer.toUnsignedLong(buffer.getInt(12));
            if (length > source.length - 20L || buffer.getInt(16) != 0x4E4F534A) {
                throw new IllegalArgumentException("GLB: JSON-Chunk fehlt oder ist abgeschnitten");
            }
            int end = (int) length;
            while (end > 0 && (source[20 + end - 1] == 0 || source[20 + end - 1] == ' ')) {
                end--;
            }
            return new String(source, 20, end, StandardCharsets.UTF_8);
        }
        return new String(source, StandardCharsets.UTF_8);
    }

    private static List<Integer> materialTextures(JsonObject material) {
        List<Integer> indices = new ArrayList<>();
        JsonObject pbr = material.has("pbrMetallicRoughness") && material.get("pbrMetallicRoughness").isJsonObject()
                ? material.getAsJsonObject("pbrMetallicRoughness") : null;
        if (pbr != null) {
            addTexture(indices, pbr, "baseColorTexture");
            addTexture(indices, pbr, "metallicRoughnessTexture");
        }
        addTexture(indices, material, "normalTexture");
        addTexture(indices, material, "occlusionTexture");
        addTexture(indices, material, "emissiveTexture");
        return indices;
    }

    private static void addTexture(List<Integer> out, JsonObject owner, String key) {
        if (owner.has(key) && owner.get(key).isJsonObject() && owner.getAsJsonObject(key).has("index")) {
            out.add(owner.getAsJsonObject(key).get("index").getAsInt());
        }
    }

    private static int textureSource(JsonArray textures, int index) {
        if (index < 0 || index >= textures.size()) {
            return -1;
        }
        JsonObject texture = textures.get(index).getAsJsonObject();
        if (texture.has("source")) {
            return texture.get("source").getAsInt();
        }
        if (texture.has("extensions") && texture.get("extensions").isJsonObject()) {
            for (var extension : texture.getAsJsonObject("extensions").entrySet()) {
                if (extension.getValue().isJsonObject() && extension.getValue().getAsJsonObject().has("source")) {
                    return extension.getValue().getAsJsonObject().get("source").getAsInt();
                }
            }
        }
        return -1;
    }

    private static String uriOf(JsonElement element) {
        if (element.isJsonObject() && element.getAsJsonObject().has("uri")) {
            return URLDecoder.decode(element.getAsJsonObject().get("uri").getAsString().replace("+", "%2B"),
                    StandardCharsets.UTF_8);
        }
        return null;
    }

    // ---- Tiled ----

    private void tiled(byte[] source, String dir) {
        String text = new String(source, StandardCharsets.UTF_8);
        if (text.stripLeading().startsWith("{")) {
            tiledJson(parseObject(text, "Tiled-JSON"), dir);
        } else {
            tiledXml(text, dir);
        }
    }

    private void tiledJson(JsonObject map, String dir) {
        for (JsonElement element : array(map, "tilesets")) {
            JsonObject tileset = element.getAsJsonObject();
            String name = tileset.has("name") ? tileset.get("name").getAsString() : "?";
            String label = "tileset \"" + name + "\"";
            if (tileset.has("source")) {
                String ref = tileset.get("source").getAsString();
                checkTilesetFile(ref, dir, label);
            }
            if (tileset.has("image")) {
                checkIn(tileset.get("image").getAsString(), dir, label);
            }
            for (JsonElement tile : array(tileset, "tiles")) {
                JsonObject t = tile.getAsJsonObject();
                if (t.has("image")) {
                    checkIn(t.get("image").getAsString(), dir, label + " tile " + (t.has("id") ? t.get("id") : "?"));
                }
            }
        }
        layersJson(array(map, "layers"), dir);
    }

    private void layersJson(JsonArray layers, String dir) {
        for (JsonElement element : layers) {
            JsonObject layer = element.getAsJsonObject();
            String name = layer.has("name") ? layer.get("name").getAsString() : "?";
            if (layer.has("image") && !layer.get("image").getAsString().isEmpty()) {
                checkIn(layer.get("image").getAsString(), dir, "imagelayer \"" + name + "\"");
            }
            for (JsonElement object : array(layer, "objects")) {
                JsonObject o = object.getAsJsonObject();
                if (o.has("template")) {
                    checkIn(o.get("template").getAsString(), dir, "object " + (o.has("id") ? o.get("id") : "?")
                            + " in layer \"" + name + "\"");
                }
            }
            layersJson(array(layer, "layers"), dir);
        }
    }

    private void tiledXml(String text, String dir) {
        Element root = parseXml(text).getDocumentElement();
        for (Element tileset : descendants(root, "tileset")) {
            String name = tileset.hasAttribute("name") ? tileset.getAttribute("name") : "?";
            String label = "tileset \"" + name + "\"";
            if (tileset.hasAttribute("source")) {
                checkTilesetFile(tileset.getAttribute("source"), dir, label);
            }
            for (Element image : descendants(tileset, "image")) {
                if (image.hasAttribute("source")) {
                    checkIn(image.getAttribute("source"), dir, label);
                }
            }
        }
        for (Element layer : descendants(root, "imagelayer")) {
            String label = "imagelayer \"" + layer.getAttribute("name") + "\"";
            for (Element image : descendants(layer, "image")) {
                if (image.hasAttribute("source")) {
                    checkIn(image.getAttribute("source"), dir, label);
                }
            }
        }
        for (Element object : descendants(root, "object")) {
            if (object.hasAttribute("template")) {
                checkIn(object.getAttribute("template"), dir, "object " + object.getAttribute("id"));
            }
        }
    }

    private void checkTilesetFile(String ref, String dir, String label) {
        String resolved = checkIn(ref, dir, label);
        if (resolved == null) {
            return;
        }
        byte[] external = files.read(resolved);
        if (external == null) {
            return;
        }
        String nested = resolved.contains("/") ? resolved.substring(0, resolved.lastIndexOf('/') + 1) : "";
        String text = new String(external, StandardCharsets.UTF_8);
        if (text.stripLeading().startsWith("{")) {
            JsonObject tileset = parseObject(text, "Tiled-Tileset");
            if (tileset.has("image")) {
                checkIn(tileset.get("image").getAsString(), nested, label);
            }
            for (JsonElement tile : array(tileset, "tiles")) {
                JsonObject t = tile.getAsJsonObject();
                if (t.has("image")) {
                    checkIn(t.get("image").getAsString(), nested, label);
                }
            }
        } else {
            for (Element image : descendants(parseXml(text).getDocumentElement(), "image")) {
                if (image.hasAttribute("source")) {
                    checkIn(image.getAttribute("source"), nested, label);
                }
            }
        }
    }

    // ---- Live2D ----

    private void live2d(byte[] source) {
        JsonObject root = parseObject(new String(source, StandardCharsets.UTF_8), "model3.json");
        if (!root.has("FileReferences") || !root.get("FileReferences").isJsonObject()) {
            throw new IllegalArgumentException("model3.json: FileReferences fehlt");
        }
        JsonObject refs = root.getAsJsonObject("FileReferences");
        for (String key : List.of("Moc", "Physics", "Pose", "DisplayInfo", "UserData")) {
            if (refs.has(key) && refs.get(key).isJsonPrimitive()) {
                check(refs.get(key).getAsString(), "FileReferences." + key);
            }
        }
        JsonArray textures = array(refs, "Textures");
        for (int i = 0; i < textures.size(); i++) {
            check(textures.get(i).getAsString(), "FileReferences.Textures[" + i + "]");
        }
        JsonArray expressions = array(refs, "Expressions");
        for (int i = 0; i < expressions.size(); i++) {
            JsonObject expression = expressions.get(i).getAsJsonObject();
            if (expression.has("File")) {
                check(expression.get("File").getAsString(), "FileReferences.Expressions[" + i + "]");
            }
        }
        if (refs.has("Motions") && refs.get("Motions").isJsonObject()) {
            for (var group : refs.getAsJsonObject("Motions").entrySet()) {
                JsonArray motions = group.getValue().getAsJsonArray();
                for (int i = 0; i < motions.size(); i++) {
                    JsonObject motion = motions.get(i).getAsJsonObject();
                    String where = "FileReferences.Motions." + group.getKey() + "[" + i + "]";
                    if (motion.has("File")) {
                        check(motion.get("File").getAsString(), where);
                    }
                    if (motion.has("Sound")) {
                        check(motion.get("Sound").getAsString(), where + ".Sound");
                    }
                }
            }
        }
    }

    // ---- gemeinsame Hilfen ----

    private void check(String reference, String location) {
        checkIn(reference, baseDir, location);
    }

    /** Prüft eine Referenz relativ zu {@code dir}; liefert den aufgelösten Pfad, wenn die Datei existiert. */
    private String checkIn(String reference, String dir, String location) {
        if (reference == null || reference.isBlank() || reference.startsWith("data:")
                || reference.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")) {
            return null;
        }
        String resolved = normalize(dir + reference.replace('\\', '/'));
        if (resolved != null && files.exists(resolved)) {
            return resolved;
        }
        String shown = resolved != null ? resolved : reference;
        if (seen.add(shown + "\u0000" + location)) {
            warnings.add(new ImportWarning(ImportWarning.MISSING_REF, shown, location, sourcePath));
        }
        return null;
    }

    private static String normalize(String path) {
        try {
            Path normalized = Path.of(path).normalize();
            String text = normalized.toString().replace('\\', '/');
            return text.startsWith("..") || normalized.isAbsolute() ? null : text;
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private static JsonObject parseObject(String text, String what) {
        try {
            JsonElement element = JsonParser.parseString(text);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException(what + ": JSON-Objekt erwartet");
            }
            return element.getAsJsonObject();
        } catch (RuntimeException e) {
            if (e instanceof IllegalArgumentException) {
                throw e;
            }
            throw new IllegalArgumentException(what + " nicht lesbar: " + e.getMessage(), e);
        }
    }

    private static JsonArray array(JsonObject owner, String key) {
        return owner.has(key) && owner.get(key).isJsonArray() ? owner.getAsJsonArray(key) : new JsonArray();
    }

    private static Document parseXml(String text) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        } catch (Exception e) {
            throw new IllegalArgumentException("Tiled-XML nicht lesbar: " + e.getMessage(), e);
        }
    }

    private static List<Element> descendants(Element parent, String tag) {
        List<Element> out = new ArrayList<>();
        NodeList list = parent.getElementsByTagName(tag);
        for (int i = 0; i < list.getLength(); i++) {
            Node node = list.item(i);
            if (node instanceof Element element) {
                out.add(element);
            }
        }
        return out;
    }
}
