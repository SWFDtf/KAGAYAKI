package de.swfdtf.platform;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Merkt sich Position, Größe und Monitor der Studio-Fenster und korrigiert sie, wenn der Monitor fehlt
 * ({@code #5460}).
 *
 * <p>Die Datei ist JSON (Gson) und enthält eine Zuordnung von Fensterkennung zu {@link WindowPlacement}. Eine
 * unlesbare Datei gilt als leer, damit der Start nicht scheitert. {@link #resolve} liefert eine sichtbare Platzierung:
 * bleibt sie auf dem gespeicherten oder einem anderen Monitor sichtbar, bleibt sie unverändert, sonst wird sie auf dem
 * Hauptmonitor (Index 0) zentriert. Immer wird auf die Monitorgröße begrenzt.</p>
 */
public final class WindowPlacementStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, WindowPlacement>>() { }.getType();

    private final Path file;

    /**
     * Erzeugt den Speicher.
     *
     * @param file JSON-Datei der Platzierungen
     */
    public WindowPlacementStore(Path file) {
        this.file = Objects.requireNonNull(file, "file");
    }

    /**
     * Schreibt alle Platzierungen.
     *
     * @param placements Zuordnung von Fensterkennung zu Platzierung
     * @throws IOException wenn die Datei nicht geschrieben werden kann
     */
    public void save(Map<String, WindowPlacement> placements) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, GSON.toJson(placements, MAP_TYPE), StandardCharsets.UTF_8);
    }

    /**
     * Liest die Platzierungen. Fehlt die Datei oder ist sie unlesbar, wird eine leere Zuordnung geliefert.
     *
     * @return Zuordnung von Fensterkennung zu Platzierung
     * @throws IOException wenn die Datei existiert, aber nicht gelesen werden kann
     */
    public Map<String, WindowPlacement> load() throws IOException {
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        try {
            Map<String, WindowPlacement> loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                    MAP_TYPE);
            return loaded == null ? Map.of() : Map.copyOf(loaded);
        } catch (JsonParseException e) {
            return Map.of();
        }
    }

    /**
     * Liefert eine auf einem vorhandenen Monitor sichtbare Platzierung.
     *
     * @param stored   gespeicherte Platzierung
     * @param monitors aktuell angeschlossene Monitore; Index 0 ist der Hauptmonitor
     * @return Platzierung, die vollständig auf einem Monitor liegt
     * @throws IllegalArgumentException wenn keine Monitore übergeben werden
     */
    public static WindowPlacement resolve(WindowPlacement stored, List<DisplayBackend.Monitor> monitors) {
        if (monitors.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Monitor wird benötigt");
        }
        Optional<DisplayBackend.Monitor> target = monitors.stream()
                .filter(m -> m.name().equals(stored.monitorName()))
                .filter(m -> overlaps(stored, m))
                .findFirst();
        if (target.isEmpty()) {
            target = monitors.stream().filter(m -> overlaps(stored, m)).findFirst();
        }
        if (target.isPresent()) {
            return clampInto(stored, target.get());
        }
        DisplayBackend.Monitor primary = monitors.get(0);
        int width = Math.min(stored.width(), primary.width());
        int height = Math.min(stored.height(), primary.height());
        int x = primary.x() + (primary.width() - width) / 2;
        int y = primary.y() + (primary.height() - height) / 2;
        return new WindowPlacement(stored.windowId(), primary.name(), x, y, width, height);
    }

    /**
     * Löst alle gespeicherten Fensterplatzierungen gegen die aktuell angeschlossenen Monitore auf.
     *
     * @param stored   gespeicherte Platzierungen je Fensterkennung
     * @param monitors aktuell angeschlossene Monitore; Index 0 ist der Hauptmonitor
     * @return unveränderliche Zuordnung sichtbarer Platzierungen in Eingabereihenfolge
     * @throws IllegalArgumentException wenn keine Monitore übergeben werden
     */
    public static Map<String, WindowPlacement> resolveAll(
            Map<String, WindowPlacement> stored, List<DisplayBackend.Monitor> monitors) {
        Objects.requireNonNull(stored, "stored");
        Objects.requireNonNull(monitors, "monitors");
        if (monitors.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Monitor wird benötigt");
        }
        Map<String, WindowPlacement> resolved = new LinkedHashMap<>();
        for (Map.Entry<String, WindowPlacement> entry : stored.entrySet()) {
            resolved.put(entry.getKey(), resolve(entry.getValue(), monitors));
        }
        return Collections.unmodifiableMap(resolved);
    }

    private static boolean overlaps(WindowPlacement p, DisplayBackend.Monitor m) {
        return p.x() < m.x() + m.width() && p.x() + p.width() > m.x()
                && p.y() < m.y() + m.height() && p.y() + p.height() > m.y();
    }

    private static WindowPlacement clampInto(WindowPlacement p, DisplayBackend.Monitor m) {
        int width = Math.min(p.width(), m.width());
        int height = Math.min(p.height(), m.height());
        int x = Math.max(m.x(), Math.min(p.x(), m.x() + m.width() - width));
        int y = Math.max(m.y(), Math.min(p.y(), m.y() + m.height() - height));
        return new WindowPlacement(p.windowId(), m.name(), x, y, width, height);
    }
}
