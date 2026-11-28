package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Unveränderliche, kanonisch sortierte Importeinstellungen eines Assets ({@code #5623}, {@code #5624}).
 *
 * <p>Die Byte-Form ({@link #canonicalBytes()}) ist unabhängig von Einfügereihenfolge, Locale und Plattform und
 * dient als Grundlage des Einstellungs-Hashes in der {@link ImportDatabase}.</p>
 */
public final class ImportSettings {

    /** Leere Einstellungen. */
    public static final ImportSettings EMPTY = new ImportSettings(new TreeMap<>());

    private final SortedMap<String, String> values;

    private ImportSettings(TreeMap<String, String> values) {
        this.values = Collections.unmodifiableSortedMap(values);
    }

    /**
     * Erzeugt Einstellungen aus einer beliebigen Map.
     *
     * @param values Schlüssel/Wert-Paare (Schlüssel ohne {@code =}, Zeilenumbrüche und Leerraum am Rand)
     * @return Einstellungen
     * @throws IllegalArgumentException bei ungültigen Schlüsseln oder Werten
     */
    public static ImportSettings of(Map<String, String> values) {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "key");
            String value = Objects.requireNonNull(entry.getValue(), "value");
            validate(key, value);
            sorted.put(key, value);
        }
        return new ImportSettings(sorted);
    }

    private static void validate(String key, String value) {
        if (key.isEmpty() || !key.strip().equals(key) || key.indexOf('=') >= 0 || hasLineBreak(key)) {
            throw new IllegalArgumentException("Ungültiger Einstellungsschlüssel: '" + key + "'");
        }
        if (hasLineBreak(value)) {
            throw new IllegalArgumentException("Einstellungswert darf keinen Zeilenumbruch enthalten: " + key);
        }
    }

    private static boolean hasLineBreak(String text) {
        return text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0;
    }

    /**
     * Liefert eine Kopie mit gesetztem Wert.
     *
     * @param key Schlüssel
     * @param value Wert
     * @return neue Einstellungen
     */
    public ImportSettings with(String key, String value) {
        validate(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
        TreeMap<String, String> copy = new TreeMap<>(values);
        copy.put(key, value);
        return new ImportSettings(copy);
    }

    /**
     * Liest einen Wert.
     *
     * @param key Schlüssel
     * @param defaultValue Rückfallwert
     * @return Wert oder Rückfallwert
     */
    public String get(String key, String defaultValue) {
        return values.getOrDefault(key, defaultValue);
    }

    /**
     * Liest einen ganzzahligen Wert.
     *
     * @param key Schlüssel
     * @param defaultValue Rückfallwert
     * @return Wert oder Rückfallwert
     * @throws NumberFormatException wenn der gespeicherte Wert keine Zahl ist
     */
    public int getInt(String key, int defaultValue) {
        String value = values.get(key);
        return value == null ? defaultValue : Integer.parseInt(value.trim());
    }

    /**
     * Liest einen booleschen Wert ({@code true}/{@code false}, Groß-/Kleinschreibung egal).
     *
     * @param key Schlüssel
     * @param defaultValue Rückfallwert
     * @return Wert oder Rückfallwert
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = values.get(key);
        return value == null ? defaultValue : "true".equalsIgnoreCase(value.trim());
    }

    /**
     * Liefert alle Einträge sortiert und unveränderlich.
     *
     * @return sortierte Map
     */
    public SortedMap<String, String> asMap() {
        return values;
    }

    /**
     * Liefert die kanonische UTF-8-Form ({@code key=value\n} je Eintrag, nach Schlüssel sortiert).
     *
     * @return kanonische Bytes
     */
    public byte[] canonicalBytes() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            sb.append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Liefert den BLAKE3-Hash der kanonischen Form.
     *
     * @return Einstellungs-Hash
     */
    public ContentHash hash() {
        return ContentHash.of(canonicalBytes());
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ImportSettings other && values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
