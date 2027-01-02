package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Streaming-Manifest {@code .vpak.stream.json} ({@code #2851}): Chunk-Gruppen ({@code bootstrap},
 * {@code episodic_N}) mit CDN-URL, Größe, SHA-256, Asset-Bytes und enthaltenen Labels.
 *
 * @param groups Gruppen in Ladereihenfolge; die erste ist {@link #BOOTSTRAP}
 */
public record VpakStreamManifest(List<Group> groups) {

    /** Schema-Kennung des Manifests. */
    public static final String SCHEMA = "kagayaki.vpak.stream/v1";
    /** Dateiendung des Manifests. */
    public static final String FILE_SUFFIX = ".vpak.stream.json";
    /** Name der Gruppe für die Erstinstallation. */
    public static final String BOOTSTRAP = "bootstrap";
    /** Obergrenze für eingelesene Manifeste in Bytes. */
    public static final int MAX_JSON_BYTES = 1 << 20;
    private static final int MAX_JSON_DEPTH = 32;

    private static final Pattern ID = Pattern.compile("bootstrap|episodic_[0-9]{1,4}");
    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

    /**
     * Eine nachladbare Chunk-Gruppe.
     *
     * @param id         {@code bootstrap} oder {@code episodic_N}
     * @param url        Download-Adresse auf dem CDN
     * @param size       Größe der {@code .vpak}-Datei in Bytes
     * @param sha256     Prüfsumme der {@code .vpak}-Datei (hexadezimal)
     * @param assetBytes unkomprimierte Bytes der enthaltenen Dateien unter {@code assets/}
     * @param labels     in den Skripten der Gruppe definierte Labels
     */
    public record Group(String id, String url, long size, String sha256, long assetBytes, List<String> labels) {

        /** Prüft die Felder und kopiert die Labels. */
        public Group {
            if (id == null || !ID.matcher(id).matches() || url == null || url.isBlank() || size <= 0
                    || assetBytes < 0 || sha256 == null || !SHA256.matcher(sha256).matches()) {
                throw new IllegalArgumentException("Ungültige Chunk-Gruppe: " + id);
            }
            labels = List.copyOf(labels);
        }
    }

    /** Kopiert die Gruppen und verlangt eine führende Bootstrap-Gruppe. */
    public VpakStreamManifest {
        groups = List.copyOf(groups);
        if (groups.isEmpty() || !BOOTSTRAP.equals(groups.get(0).id())) {
            throw new IllegalArgumentException("Manifest ohne führende Bootstrap-Gruppe");
        }
    }

    /**
     * Anteil der Bootstrap-Assets an allen Assets.
     *
     * @return Wert zwischen 0 und 1 (0 ohne Assets)
     */
    public double bootstrapAssetShare() {
        long total = groups.stream().mapToLong(Group::assetBytes).sum();
        return total == 0 ? 0.0 : (double) groups.get(0).assetBytes() / total;
    }

    /**
     * Serialisiert das Manifest als JSON.
     *
     * @return JSON-Text
     */
    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("schema", SCHEMA);
        JsonArray array = new JsonArray();
        for (Group g : groups) {
            JsonObject o = new JsonObject();
            o.addProperty("id", g.id());
            o.addProperty("url", g.url());
            o.addProperty("size", g.size());
            o.addProperty("sha256", g.sha256());
            o.addProperty("assetBytes", g.assetBytes());
            JsonArray labels = new JsonArray();
            g.labels().forEach(labels::add);
            o.add("labels", labels);
            array.add(o);
        }
        root.add("groups", array);
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root) + "\n";
    }

    /**
     * Liest ein Manifest; der Inhalt gilt als nicht vertrauenswürdig.
     *
     * @param json JSON-Text
     * @return geprüftes Manifest
     * @throws IllegalArgumentException bei unbekanntem Schema oder ungültigen Feldern
     */
    public static VpakStreamManifest parse(String json) {
        if (json == null || json.length() > MAX_JSON_BYTES) {
            throw new IllegalArgumentException("Streaming-Manifest überschreitet Größenlimit");
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                if (++depth > MAX_JSON_DEPTH) {
                    throw new IllegalArgumentException("Streaming-Manifest zu tief verschachtelt");
                }
            } else if ((c == '}' || c == ']') && depth > 0) {
                depth--;
            }
        }
        try {
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (!SCHEMA.equals(root.get("schema").getAsString())) {
                throw new IllegalArgumentException("Unbekanntes Schema");
            }
            List<Group> groups = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("groups")) {
                JsonObject o = element.getAsJsonObject();
                List<String> labels = new ArrayList<>();
                o.getAsJsonArray("labels").forEach(l -> labels.add(l.getAsString()));
                groups.add(new Group(o.get("id").getAsString(), o.get("url").getAsString(), o.get("size").getAsLong(),
                        o.get("sha256").getAsString(), o.get("assetBytes").getAsLong(), labels));
            }
            return new VpakStreamManifest(groups);
        } catch (IllegalStateException | NullPointerException | ClassCastException
                 | com.google.gson.JsonParseException ex) {
            throw new IllegalArgumentException("Beschädigtes Streaming-Manifest", ex);
        }
    }
}
