package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Inkrementeller GI-Rebake-Tracker auf Lightmap-Chart-Ebene ({@code #4687}).
 *
 * <p>Berechnet für jeden Lightmap-Chart einen deterministischen SHA-256-Abhängigkeits-Hash über dessen Geometrie,
 * Materialzustand sowie sämtliche Lichtquellen, deren Einflusskugel die AABB des Charts schneidet. Beim
 * Verschieben oder Ändern einer Lampe werden ausschließlich die Charts als ungültig markiert und neu gebacken,
 * die im alten oder neuen Einflussradius der geänderten Lampe liegen.</p>
 */
public final class IncrementalBakeTracker {

    /**
     * Beschreibung eines Lightmap-Charts mit Welt-AABB sowie Geometrie- und Material-Fingerabdruck.
     *
     * @param id           eindeutige Chart-ID
     * @param minX         AABB-Minimum X
     * @param minY         AABB-Minimum Y
     * @param minZ         AABB-Minimum Z
     * @param maxX         AABB-Maximum X
     * @param maxY         AABB-Maximum Y
     * @param maxZ         AABB-Maximum Z
     * @param geometryHash Fingerabdruck der Chart-Geometrie
     * @param materialHash Fingerabdruck des Chart-Materials
     */
    public record ChartSpec(
            String id,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            String geometryHash,
            String materialHash
    ) {
        /** Prüft Pflichtfelder und AABB-Grenzen. */
        public ChartSpec {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(geometryHash, "geometryHash");
            Objects.requireNonNull(materialHash, "materialHash");
            if (id.isBlank()) {
                throw new IllegalArgumentException("Chart-ID darf nicht leer sein");
            }
            if (minX > maxX || minY > maxY || minZ > maxZ) {
                throw new IllegalArgumentException("Ungültige AABB für Chart " + id);
            }
        }
    }

    /**
     * Lichtquelle mit Position, Einflussradius, Intensität und Farbe.
     *
     * @param id        eindeutige Licht-ID
     * @param x         Position X
     * @param y         Position Y
     * @param z         Position Z
     * @param radius    Einflussradius in Metern ({@code >= 0})
     * @param intensity Lichtstärke ({@code >= 0})
     * @param r         Farbkanal Rot
     * @param g         Farbkanal Grün
     * @param b         Farbkanal Blau
     */
    public record LightSpec(
            String id,
            float x, float y, float z,
            float radius,
            float intensity,
            float r, float g, float b
    ) {
        /** Prüft Pflichtfelder und nicht-negative Parameter. */
        public LightSpec {
            Objects.requireNonNull(id, "id");
            if (id.isBlank()) {
                throw new IllegalArgumentException("Licht-ID darf nicht leer sein");
            }
            if (!Float.isFinite(radius) || radius < 0.0f || !Float.isFinite(intensity) || intensity < 0.0f) {
                throw new IllegalArgumentException("Ungültiger Radius oder Intensität für Licht " + id);
            }
        }
    }

    /**
     * Ergebnis einer inkrementellen Rebake-Planung.
     *
     * @param dirtyCharts neu zu backende Chart-IDs in stabiler Reihenfolge
     * @param cleanCharts unveränderte, aus dem Cache wiederverwendbare Chart-IDs
     * @param chartHashes neu berechnete Abhängigkeits-Hashes je Chart-ID
     */
    public record RebakePlan(
            List<String> dirtyCharts,
            List<String> cleanCharts,
            Map<String, String> chartHashes
    ) {
        /** Kopiert Listen und Map defensiv. */
        public RebakePlan {
            dirtyCharts = List.copyOf(Objects.requireNonNull(dirtyCharts, "dirtyCharts"));
            cleanCharts = List.copyOf(Objects.requireNonNull(cleanCharts, "cleanCharts"));
            chartHashes = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(chartHashes, "chartHashes")));
        }
    }

    private final Map<String, String> committedHashes = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren Tracker ohne bisher gebackene Charts.
     */
    public IncrementalBakeTracker() {
    }

    /**
     * Prüft, ob die Einflusskugel einer Lichtquelle die AABB eines Charts berührt oder schneidet.
     *
     * @param chart Lightmap-Chart
     * @param light Lichtquelle
     * @return {@code true}, wenn das Licht den Chart beeinflusst
     */
    public static boolean affectsChart(ChartSpec chart, LightSpec light) {
        Objects.requireNonNull(chart, "chart");
        Objects.requireNonNull(light, "light");
        double cx = clamp(light.x(), chart.minX(), chart.maxX());
        double cy = clamp(light.y(), chart.minY(), chart.maxY());
        double cz = clamp(light.z(), chart.minZ(), chart.maxZ());
        double dx = light.x() - cx;
        double dy = light.y() - cy;
        double dz = light.z() - cz;
        double distSq = dx * dx + dy * dy + dz * dz;
        double rad = light.radius();
        return distSq <= rad * rad;
    }

    /**
     * Berechnet den deterministischen SHA-256-Abhängigkeits-Hash eines Charts inklusive aller
     * beeinflussenden Lichtquellen.
     *
     * @param chart  Lightmap-Chart
     * @param lights alle Lichtquellen der Szene
     * @return hexadezimaler SHA-256-Hash
     */
    public static String computeChartHash(ChartSpec chart, Collection<LightSpec> lights) {
        Objects.requireNonNull(chart, "chart");
        Objects.requireNonNull(lights, "lights");
        List<LightSpec> affecting = new ArrayList<>();
        for (LightSpec light : lights) {
            if (affectsChart(chart, light)) {
                affecting.add(light);
            }
        }
        affecting.sort(Comparator.comparing(LightSpec::id));

        StringBuilder sb = new StringBuilder(256);
        sb.append("chart=").append(chart.id())
                .append("|aabb=").append(fmt(chart.minX())).append(',').append(fmt(chart.minY()))
                .append(',').append(fmt(chart.minZ())).append(',').append(fmt(chart.maxX()))
                .append(',').append(fmt(chart.maxY())).append(',').append(fmt(chart.maxZ()))
                .append("|geo=").append(chart.geometryHash())
                .append("|mat=").append(chart.materialHash());
        for (LightSpec l : affecting) {
            sb.append("|L:").append(l.id())
                    .append('@').append(fmt(l.x())).append(',').append(fmt(l.y())).append(',').append(fmt(l.z()))
                    .append(",r=").append(fmt(l.radius()))
                    .append(",i=").append(fmt(l.intensity()))
                    .append(",c=").append(fmt(l.r())).append(',').append(fmt(l.g())).append(',').append(fmt(l.b()));
        }
        return sha256Hex(sb.toString());
    }

    /**
     * Ermittelt ohne Zustandsänderung, welche Charts seit dem letzten Commit neu gebacken werden müssen.
     *
     * @param charts alle Charts der Szene
     * @param lights alle Lichtquellen der Szene
     * @return Rebake-Plan mit geänderten und unveränderten Charts
     */
    public RebakePlan planRebake(List<ChartSpec> charts, List<LightSpec> lights) {
        Objects.requireNonNull(charts, "charts");
        Objects.requireNonNull(lights, "lights");
        List<String> dirty = new ArrayList<>();
        List<String> clean = new ArrayList<>();
        Map<String, String> hashes = new LinkedHashMap<>();

        for (ChartSpec chart : charts) {
            String hash = computeChartHash(chart, lights);
            hashes.put(chart.id(), hash);
            String previous = committedHashes.get(chart.id());
            if (!hash.equals(previous)) {
                dirty.add(chart.id());
            } else {
                clean.add(chart.id());
            }
        }
        return new RebakePlan(dirty, clean, hashes);
    }

    /**
     * Führt einen inkrementellen Rebake-Commit durch, speichert die neuen Chart-Hashes und liefert den ausgeführten
     * {@link RebakePlan}.
     *
     * @param charts alle Charts der Szene
     * @param lights alle Lichtquellen der Szene
     * @return ausgeführter Plan ({@link RebakePlan#dirtyCharts()} enthält die tatsächlich neu gebackenen Charts)
     */
    public RebakePlan commitBake(List<ChartSpec> charts, List<LightSpec> lights) {
        RebakePlan plan = planRebake(charts, lights);
        committedHashes.clear();
        committedHashes.putAll(plan.chartHashes());
        return plan;
    }

    /**
     * Liefert die gespeicherten Chart-Hashes aus dem letzten Bake.
     *
     * @return unveränderliche Hash-Map
     */
    public Map<String, String> committedHashes() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(committedHashes));
    }

    /**
     * Serialisiert die gespeicherten Chart-Hashes als JSON für persistente Bake-Caches.
     *
     * @return JSON-Zeichenkette
     */
    public String toJson() {
        StringBuilder sb = new StringBuilder(256);
        sb.append("{\n");
        boolean first = true;
        for (Map.Entry<String, String> entry : committedHashes.entrySet()) {
            sb.append(first ? "  \"" : ",\n  \"")
                    .append(escapeJson(entry.getKey())).append("\": \"")
                    .append(escapeJson(entry.getValue())).append('"');
            first = false;
        }
        sb.append(first ? "}\n" : "\n}\n");
        return sb.toString();
    }

    /**
     * Lädt einen gespeicherten Hash-Stand aus JSON.
     *
     * @param json JSON-Zeichenkette
     * @return wiederhergestellter Tracker
     */
    public static IncrementalBakeTracker fromJson(String json) {
        Objects.requireNonNull(json, "json");
        JsonElement el = JsonParser.parseString(json);
        if (!el.isJsonObject()) {
            throw new IllegalArgumentException("Tracker-JSON muss ein Objekt sein");
        }
        JsonObject obj = el.getAsJsonObject();
        IncrementalBakeTracker tracker = new IncrementalBakeTracker();
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            tracker.committedHashes.put(entry.getKey(), entry.getValue().getAsString());
        }
        return tracker;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String fmt(float value) {
        return String.format(Locale.ROOT, "%.5f", value);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
        }
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
