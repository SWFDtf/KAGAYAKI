package de.swfdtf.graphics;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Unveränderliche Achsenwerte einer Variable-Font-Instanz ({@code #2637}), z. B. {@code wght:650,wdth:90}.
 *
 * <p>Die Werte liegen im Benutzerraum der {@code fvar}-Achsen (bei {@code wght} also 1–1000). Achsen ohne Eintrag
 * verwenden den Standardwert der Schrift. Die Syntax entspricht dem Inline-Tag {@code {axis=wght:650}}.</p>
 */
public final class VariationAxisSettings {

    /** Keine Achse gesetzt: alle Achsen stehen auf ihrem Standardwert. */
    public static final VariationAxisSettings EMPTY = new VariationAxisSettings(Map.of());

    private final Map<String, Float> values;

    private VariationAxisSettings(Map<String, Float> values) {
        this.values = Collections.unmodifiableMap(new TreeMap<>(values));
    }

    /**
     * Parst eine kommagetrennte Liste {@code tag:wert}.
     *
     * <p>Ungültige Einträge (Tag nicht vierstellig, Wert keine endliche Zahl) werden ignoriert.</p>
     *
     * @param spec Liste, z. B. {@code "wght:650,opsz:14"}; {@code null} ergibt {@link #EMPTY}
     * @return Achsenwerte
     */
    public static VariationAxisSettings parse(String spec) {
        if (spec == null || spec.isBlank()) {
            return EMPTY;
        }
        Map<String, Float> map = new TreeMap<>();
        for (String item : spec.split(",")) {
            int colon = item.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String tag = item.substring(0, colon).trim();
            if (tag.length() != 4) {
                continue;
            }
            try {
                float value = Float.parseFloat(item.substring(colon + 1).trim());
                if (Float.isFinite(value)) {
                    map.put(tag, value);
                }
            } catch (NumberFormatException ignored) {
                // Ungültiger Eintrag wird bewusst übersprungen.
            }
        }
        return map.isEmpty() ? EMPTY : new VariationAxisSettings(map);
    }

    /**
     * Erzeugt Achsenwerte für genau eine Achse.
     *
     * @param tag   Achsen-Tag (vier Zeichen)
     * @param value Wert im Benutzerraum
     * @return Achsenwerte
     */
    public static VariationAxisSettings of(String tag, float value) {
        return EMPTY.with(tag, value);
    }

    /**
     * Liefert eine Kopie mit gesetzter Achse.
     *
     * @param tag   Achsen-Tag (vier Zeichen)
     * @param value Wert im Benutzerraum
     * @return neue Achsenwerte
     */
    public VariationAxisSettings with(String tag, float value) {
        Objects.requireNonNull(tag, "tag");
        if (tag.length() != 4 || !Float.isFinite(value)) {
            throw new IllegalArgumentException("Ungültige Achse " + tag + ":" + value);
        }
        Map<String, Float> copy = new TreeMap<>(values);
        copy.put(tag, value);
        return new VariationAxisSettings(copy);
    }

    /**
     * Liefert den Wert einer Achse oder einen Ersatzwert.
     *
     * @param tag      Achsen-Tag
     * @param fallback Wert, falls die Achse nicht gesetzt ist
     * @return Achsenwert
     */
    public float get(String tag, float fallback) {
        Float value = values.get(tag);
        return value == null ? fallback : value;
    }

    /**
     * Liefert alle gesetzten Achsen.
     *
     * @return unveränderliche, nach Tag sortierte Karte
     */
    public Map<String, Float> values() {
        return values;
    }

    /**
     * Gibt an, ob keine Achse gesetzt ist.
     *
     * @return {@code true} bei leerer Menge
     */
    public boolean isEmpty() {
        return values.isEmpty();
    }

    /**
     * Interpoliert linear zwischen zwei Achsenwertmengen (für Animationen von z. B. {@code wght}).
     * Achsen, die nur in einer Menge vorkommen, werden unverändert übernommen.
     *
     * @param from Startwerte
     * @param to   Zielwerte
     * @param t    Anteil 0..1 (wird begrenzt)
     * @return interpolierte Werte
     */
    public static VariationAxisSettings lerp(VariationAxisSettings from, VariationAxisSettings to, float t) {
        float f = Math.max(0f, Math.min(1f, t));
        Map<String, Float> map = new TreeMap<>(from.values);
        to.values.forEach((tag, target) -> {
            Float start = from.values.get(tag);
            map.put(tag, start == null ? target : start + (target - start) * f);
        });
        return map.isEmpty() ? EMPTY : new VariationAxisSettings(map);
    }

    /**
     * Serialisiert in die Syntax von {@link #parse(String)}.
     *
     * @return Liste, z. B. {@code "wght:650.0"}
     */
    public String toSpec() {
        StringBuilder sb = new StringBuilder();
        values.forEach((tag, value) -> {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(tag).append(':').append(value);
        });
        return sb.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof VariationAxisSettings set && set.values.equals(values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    @Override
    public String toString() {
        return "VariationAxisSettings[" + toSpec() + "]";
    }
}
