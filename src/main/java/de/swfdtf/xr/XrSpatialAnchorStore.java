package de.swfdtf.xr;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Speichert räumliche Anker dauerhaft als JSON-Datei, damit die Bühne im Mixed-Reality-Modus nach einem
 * Neustart wieder am selben realen Ort erscheint ({@code #6063}).
 *
 * <p>Schreibvorgänge erfolgen atomar über eine temporäre Datei. Thread-sicher innerhalb einer Instanz.</p>
 */
public final class XrSpatialAnchorStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Map<String, XrSpatialAnchor> anchors = new LinkedHashMap<>();

    /**
     * Öffnet den Ankerspeicher und lädt bereits vorhandene Anker von der Platte.
     *
     * @param file Zieldatei für die JSON-Speicherung
     * @throws IOException wenn eine vorhandene Datei nicht gelesen werden kann
     */
    public XrSpatialAnchorStore(Path file) throws IOException {
        this.file = Objects.requireNonNull(file, "file");
        reload();
    }

    /**
     * Speichert oder aktualisiert einen Anker und schreibt den Bestand atomar auf die Platte.
     *
     * @param anchor zu speichernder Anker
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void save(XrSpatialAnchor anchor) throws IOException {
        Objects.requireNonNull(anchor, "anchor");
        anchors.put(anchor.id(), anchor);
        persist();
    }

    /**
     * Sucht einen Anker nach seiner Kennung.
     *
     * @param id Ankerkennung
     * @return Anker oder leer
     */
    public synchronized Optional<XrSpatialAnchor> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(anchors.get(id));
    }

    /**
     * Entfernt einen Anker und persistiert die Änderung.
     *
     * @param id Ankerkennung
     * @return {@code true}, wenn ein Eintrag entfernt wurde
     * @throws IOException bei Schreibfehlern
     */
    public synchronized boolean remove(String id) throws IOException {
        Objects.requireNonNull(id, "id");
        if (anchors.remove(id) == null) {
            return false;
        }
        persist();
        return true;
    }

    /**
     * Liefert alle gespeicherten Anker in Einfügereihenfolge.
     *
     * @return unveränderliche Ankerliste
     */
    public synchronized List<XrSpatialAnchor> list() {
        return List.copyOf(anchors.values());
    }

    /**
     * Lädt den Bestand neu aus der JSON-Datei.
     *
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public synchronized void reload() throws IOException {
        anchors.clear();
        if (!Files.exists(file)) {
            return;
        }
        String json = Files.readString(file, StandardCharsets.UTF_8);
        if (json.isBlank()) {
            return;
        }
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonArray list = root.getAsJsonArray("anchors");
        if (list == null) {
            return;
        }
        for (JsonElement element : list) {
            JsonObject obj = element.getAsJsonObject();
            String id = obj.get("id").getAsString();
            String roomId = obj.get("roomId").getAsString();
            Instant savedAt = Instant.parse(obj.get("savedAt").getAsString());
            XrPose pose = new XrPose(
                    obj.get("px").getAsFloat(),
                    obj.get("py").getAsFloat(),
                    obj.get("pz").getAsFloat(),
                    obj.get("qx").getAsFloat(),
                    obj.get("qy").getAsFloat(),
                    obj.get("qz").getAsFloat(),
                    obj.get("qw").getAsFloat());
            anchors.put(id, new XrSpatialAnchor(id, pose, roomId, savedAt));
        }
    }

    private void persist() throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        JsonArray list = new JsonArray();
        for (XrSpatialAnchor anchor : anchors.values()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("id", anchor.id());
            obj.addProperty("roomId", anchor.roomId());
            obj.addProperty("savedAt", anchor.savedAt().toString());
            XrPose p = anchor.pose();
            obj.addProperty("px", p.px());
            obj.addProperty("py", p.py());
            obj.addProperty("pz", p.pz());
            obj.addProperty("qx", p.qx());
            obj.addProperty("qy", p.qy());
            obj.addProperty("qz", p.qz());
            obj.addProperty("qw", p.qw());
            list.add(obj);
        }
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", 1);
        root.add("anchors", list);

        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
