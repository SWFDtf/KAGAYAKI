package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.vfx.BezierCurve;
import de.swfdtf.vfx.ColorGradient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Projektweite Ablage für speicherbare VFX-Kurven- und Farbverlaufsvorlagen ({@code #4908}).
 *
 * <p>Serialisiert benannte {@link BezierCurve}- und {@link ColorGradient}-Presets als menschenlesbares JSON, sodass
 * Vorlagen nach einem Studio-Neustart exakt wiederhergestellt werden.</p>
 */
public final class CurvePresetShelf {

    private static final int FORMAT_VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, BezierCurve> curves = new LinkedHashMap<>();
    private final Map<String, ColorGradient> gradients = new LinkedHashMap<>();

    /**
     * Erzeugt eine leere Preset-Ablage.
     */
    public CurvePresetShelf() {
    }

    /**
     * Speichert oder aktualisiert ein Kurven-Preset unter dem angegebenen Namen.
     *
     * @param name eindeutiger Preset-Name
     * @param curve Bezier-Kurve
     * @throws IllegalArgumentException bei leerem Namen
     */
    public void saveCurvePreset(String name, BezierCurve curve) {
        requireName(name);
        curves.put(name, Objects.requireNonNull(curve, "curve"));
    }

    /**
     * Liefert ein gespeichertes Kurven-Preset.
     *
     * @param name Preset-Name
     * @return Kurve oder {@code null}, falls nicht vorhanden
     */
    public BezierCurve curvePreset(String name) {
        return curves.get(name);
    }

    /**
     * Entfernt ein Kurven-Preset.
     *
     * @param name Preset-Name
     * @return {@code true}, wenn ein Eintrag entfernt wurde
     */
    public boolean removeCurvePreset(String name) {
        return curves.remove(name) != null;
    }

    /**
     * Liefert die Namen aller gespeicherten Kurven-Presets in Einfügereihenfolge.
     *
     * @return unveränderliche Namensmenge
     */
    public Set<String> curveNames() {
        return Collections.unmodifiableSet(curves.keySet());
    }

    /**
     * Speichert oder aktualisiert ein Farbverlaufs-Preset unter dem angegebenen Namen.
     *
     * @param name eindeutiger Preset-Name
     * @param gradient Farbverlauf
     * @throws IllegalArgumentException bei leerem Namen
     */
    public void saveGradientPreset(String name, ColorGradient gradient) {
        requireName(name);
        gradients.put(name, Objects.requireNonNull(gradient, "gradient"));
    }

    /**
     * Liefert ein gespeichertes Farbverlaufs-Preset.
     *
     * @param name Preset-Name
     * @return Farbverlauf oder {@code null}, falls nicht vorhanden
     */
    public ColorGradient gradientPreset(String name) {
        return gradients.get(name);
    }

    /**
     * Entfernt ein Farbverlaufs-Preset.
     *
     * @param name Preset-Name
     * @return {@code true}, wenn ein Eintrag entfernt wurde
     */
    public boolean removeGradientPreset(String name) {
        return gradients.remove(name) != null;
    }

    /**
     * Liefert die Namen aller gespeicherten Farbverlaufs-Presets in Einfügereihenfolge.
     *
     * @return unveränderliche Namensmenge
     */
    public Set<String> gradientNames() {
        return Collections.unmodifiableSet(gradients.keySet());
    }

    /**
     * Serialisiert die gesamte Preset-Ablage als JSON-Text.
     *
     * @return JSON-String
     */
    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("version", FORMAT_VERSION);

        JsonObject curvesObj = new JsonObject();
        for (Map.Entry<String, BezierCurve> entry : curves.entrySet()) {
            JsonArray segs = new JsonArray();
            for (BezierCurve.Segment seg : entry.getValue().segments()) {
                JsonArray arr = new JsonArray();
                arr.add(seg.p0());
                arr.add(seg.p1());
                arr.add(seg.p2());
                arr.add(seg.p3());
                segs.add(arr);
            }
            curvesObj.add(entry.getKey(), segs);
        }
        root.add("curves", curvesObj);

        JsonObject gradientsObj = new JsonObject();
        for (Map.Entry<String, ColorGradient> entry : gradients.entrySet()) {
            JsonArray stops = new JsonArray();
            for (ColorGradient.Stop stop : entry.getValue().stops()) {
                JsonObject s = new JsonObject();
                s.addProperty("time", stop.time());
                s.addProperty("r", stop.r());
                s.addProperty("g", stop.g());
                s.addProperty("b", stop.b());
                s.addProperty("a", stop.a());
                stops.add(s);
            }
            gradientsObj.add(entry.getKey(), stops);
        }
        root.add("gradients", gradientsObj);
        return GSON.toJson(root);
    }

    /**
     * Speichert die Preset-Ablage atomar in die angegebene JSON-Datei.
     *
     * @param path Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = path.resolveSibling(path.getFileName().toString() + ".tmp");
        Files.writeString(tmp, toJson(), StandardCharsets.UTF_8);
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Lädt eine Preset-Ablage aus einem JSON-Text.
     *
     * @param json JSON-String
     * @return geladene Preset-Ablage
     * @throws IllegalArgumentException bei ungültiger Formatversion oder fehlenden Feldern
     */
    public static CurvePresetShelf fromJson(String json) {
        Objects.requireNonNull(json, "json");
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        int version = root.has("version") ? root.get("version").getAsInt() : -1;
        if (version != FORMAT_VERSION) {
            throw new IllegalArgumentException("Nicht unterstützte Preset-Version: " + version);
        }
        CurvePresetShelf shelf = new CurvePresetShelf();
        if (root.has("curves")) {
            JsonObject curvesObj = root.getAsJsonObject("curves");
            for (Map.Entry<String, JsonElement> entry : curvesObj.entrySet()) {
                List<BezierCurve.Segment> segments = new ArrayList<>();
                for (JsonElement el : entry.getValue().getAsJsonArray()) {
                    JsonArray arr = el.getAsJsonArray();
                    segments.add(new BezierCurve.Segment(
                            arr.get(0).getAsFloat(),
                            arr.get(1).getAsFloat(),
                            arr.get(2).getAsFloat(),
                            arr.get(3).getAsFloat()));
                }
                shelf.saveCurvePreset(entry.getKey(), new BezierCurve(segments));
            }
        }
        if (root.has("gradients")) {
            JsonObject gradientsObj = root.getAsJsonObject("gradients");
            for (Map.Entry<String, JsonElement> entry : gradientsObj.entrySet()) {
                List<ColorGradient.Stop> stops = new ArrayList<>();
                for (JsonElement el : entry.getValue().getAsJsonArray()) {
                    JsonObject s = el.getAsJsonObject();
                    stops.add(new ColorGradient.Stop(
                            s.get("time").getAsFloat(),
                            s.get("r").getAsFloat(),
                            s.get("g").getAsFloat(),
                            s.get("b").getAsFloat(),
                            s.get("a").getAsFloat()));
                }
                shelf.saveGradientPreset(entry.getKey(), new ColorGradient(stops));
            }
        }
        return shelf;
    }

    /**
     * Lädt eine Preset-Ablage von Disk.
     *
     * @param path Quelldatei
     * @return geladene Preset-Ablage
     * @throws IOException bei Lesefehlern
     */
    public static CurvePresetShelf load(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        return fromJson(Files.readString(path, StandardCharsets.UTF_8));
    }

    private static void requireName(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Preset-Name darf nicht leer sein");
        }
    }
}
