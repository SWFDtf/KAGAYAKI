package de.swfdtf.state;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ansichtszustand der Oberfläche je Spielerprofil ({@code #1925}): Rollpositionen, offene Baumknoten, Sortierspalten,
 * Splitter und Filter. Er liegt in {@code ui-viewstate.json} neben, aber getrennt von den Spielständen und wird nach
 * jeder Änderung beim {@link #flush()} geschrieben.
 */
public final class UiViewStateSerializer {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Map<String, String> values = new LinkedHashMap<>();
    private boolean dirty;

    /**
     * Lädt den Zustand eines Profils; eine fehlende oder beschädigte Datei ergibt einen leeren Zustand.
     *
     * @param savesDir Speicherordner
     * @param profile  Profilname, leer oder {@code null} für das Standardprofil
     */
    public UiViewStateSerializer(Path savesDir, String profile) {
        Objects.requireNonNull(savesDir, "savesDir");
        String suffix = profile == null || profile.isBlank() ? ""
                : "-" + profile.replaceAll("[^A-Za-z0-9_-]", "_");
        this.file = savesDir.resolve("ui-viewstate" + suffix + ".json");
        if (Files.isRegularFile(file)) {
            try {
                Map<String, String> loaded = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8),
                        new TypeToken<LinkedHashMap<String, String>>() { }.getType());
                if (loaded != null) {
                    values.putAll(loaded);
                }
            } catch (IOException | JsonParseException ex) {
                values.clear();
            }
        }
    }

    /**
     * Merkt einen Wert, etwa den gewählten Filter.
     *
     * @param key   Schlüssel, z. B. {@code codex.filter}
     * @param value Wert, {@code null} entfernt
     */
    public void put(String key, String value) {
        Objects.requireNonNull(key, "key");
        String old = value == null ? values.remove(key) : values.put(key, value);
        dirty |= !Objects.equals(old, value);
    }

    /**
     * Liest einen Wert.
     *
     * @param key      Schlüssel
     * @param fallback Ersatz
     * @return Wert oder Ersatz
     */
    public String get(String key, String fallback) {
        return values.getOrDefault(key, fallback);
    }

    /**
     * Merkt eine Zahl (Rollposition, Splitter-Anteil).
     *
     * @param key   Schlüssel
     * @param value Wert
     */
    public void putNumber(String key, float value) {
        put(key, Float.toString(value));
    }

    /**
     * Liest eine Zahl.
     *
     * @param key      Schlüssel
     * @param fallback Ersatz
     * @return Wert oder Ersatz
     */
    public float getNumber(String key, float fallback) {
        try {
            return Float.parseFloat(values.getOrDefault(key, Float.toString(fallback)));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    /**
     * Merkt eine Menge, etwa die offenen Baumknoten.
     *
     * @param key     Schlüssel
     * @param entries Einträge ohne Zeilenumbruch
     */
    public void putSet(String key, Collection<String> entries) {
        put(key, String.join("\n", entries));
    }

    /**
     * Liest eine Menge.
     *
     * @param key Schlüssel
     * @return Einträge in gespeicherter Reihenfolge
     */
    public List<String> getSet(String key) {
        String raw = values.getOrDefault(key, "");
        return raw.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(raw.split("\n")));
    }

    /**
     * Schreibt Änderungen atomar auf die Platte.
     *
     * @throws IOException bei Schreibfehlern
     */
    public void flush() throws IOException {
        if (!dirty) {
            return;
        }
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(values), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        dirty = false;
    }
}
