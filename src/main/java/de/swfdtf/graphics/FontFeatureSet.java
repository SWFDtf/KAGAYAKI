package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Unveränderliche Menge von OpenType-Feature-Anweisungen ({@code #2649}), z. B. {@code smcp,onum,-liga}.
 *
 * <p>Jedes Feature ist ein vierbuchstabiges Tag (GSUB/GPOS). Ein Präfix {@code -} deaktiviert ein Feature,
 * das der Shaper standardmäßig anwendet (etwa {@code liga} oder {@code kern}); {@code tag=0} wirkt ebenso.
 * Die Menge wird per Stil oder über den Inline-Tag {@code {ot=smcp,onum}} (siehe
 * {@link TextTagParser.TextStyle#otFeatures()}) gesetzt.</p>
 */
public final class FontFeatureSet {

    /** Leere Menge: der Shaper verwendet seine Standard-Features. */
    public static final FontFeatureSet EMPTY = new FontFeatureSet(Map.of());

    private final Map<String, Boolean> features;

    private FontFeatureSet(Map<String, Boolean> features) {
        this.features = Collections.unmodifiableMap(new TreeMap<>(features));
    }

    /**
     * Parst eine kommagetrennte Feature-Liste.
     *
     * <p>Syntax je Eintrag: {@code tag}, {@code +tag}, {@code tag=1} (aktivieren), {@code -tag}, {@code tag=0}
     * (deaktivieren). Ungültige Tags (nicht genau vier ASCII-Zeichen) werden ignoriert.</p>
     *
     * @param spec Liste, z. B. {@code "smcp,onum,-liga"}; {@code null} oder leer ergibt {@link #EMPTY}
     * @return Feature-Menge
     */
    public static FontFeatureSet parse(String spec) {
        if (spec == null || spec.isBlank()) {
            return EMPTY;
        }
        Map<String, Boolean> map = new TreeMap<>();
        for (String raw : spec.split(",")) {
            String item = raw.trim();
            boolean enabled = true;
            if (item.startsWith("-")) {
                enabled = false;
                item = item.substring(1);
            } else if (item.startsWith("+")) {
                item = item.substring(1);
            }
            int eq = item.indexOf('=');
            if (eq >= 0) {
                enabled = enabled && !"0".equals(item.substring(eq + 1).trim());
                item = item.substring(0, eq);
            }
            String tag = item.trim();
            if (isValidTag(tag)) {
                map.put(tag, enabled);
            }
        }
        return map.isEmpty() ? EMPTY : new FontFeatureSet(map);
    }

    /**
     * Erzeugt eine Menge, die alle übergebenen Tags aktiviert.
     *
     * @param tags Feature-Tags
     * @return Feature-Menge
     */
    public static FontFeatureSet of(String... tags) {
        return parse(String.join(",", tags));
    }

    private static boolean isValidTag(String tag) {
        if (tag.length() != 4) {
            return false;
        }
        for (int i = 0; i < 4; i++) {
            char c = tag.charAt(i);
            if (c < 0x20 || c > 0x7E) {
                return false;
            }
        }
        return true;
    }

    /**
     * Liefert eine Kopie mit zusätzlich gesetztem Feature.
     *
     * @param tag     vierbuchstabiges Feature-Tag
     * @param enabled {@code true} aktiviert, {@code false} deaktiviert
     * @return neue Menge
     */
    public FontFeatureSet with(String tag, boolean enabled) {
        Objects.requireNonNull(tag, "tag");
        if (!isValidTag(tag)) {
            throw new IllegalArgumentException("Ungültiges Feature-Tag: " + tag);
        }
        Map<String, Boolean> copy = new TreeMap<>(features);
        copy.put(tag, enabled);
        return new FontFeatureSet(copy);
    }

    /**
     * Prüft, ob ein Feature ausdrücklich aktiviert wurde.
     *
     * @param tag Feature-Tag
     * @return {@code true}, wenn aktiviert
     */
    public boolean isEnabled(String tag) {
        return Boolean.TRUE.equals(features.get(tag));
    }

    /**
     * Prüft, ob ein Feature ausdrücklich deaktiviert wurde.
     *
     * @param tag Feature-Tag
     * @return {@code true}, wenn deaktiviert
     */
    public boolean isDisabled(String tag) {
        return Boolean.FALSE.equals(features.get(tag));
    }

    /**
     * Liefert alle ausdrücklich aktivierten Tags in alphabetischer Reihenfolge.
     *
     * @return Tags
     */
    public List<String> enabledTags() {
        List<String> out = new ArrayList<>();
        features.forEach((tag, on) -> {
            if (on) {
                out.add(tag);
            }
        });
        return out;
    }

    /**
     * Gibt an, ob keinerlei Anweisung gesetzt ist.
     *
     * @return {@code true} bei leerer Menge
     */
    public boolean isEmpty() {
        return features.isEmpty();
    }

    /**
     * Serialisiert die Menge in die Syntax von {@link #parse(String)}.
     *
     * @return Liste, z. B. {@code "onum,smcp,-liga"}
     */
    public String toSpec() {
        List<String> parts = new ArrayList<>();
        features.forEach((tag, on) -> parts.add(on ? tag : "-" + tag));
        return String.join(",", parts);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FontFeatureSet set && set.features.equals(features);
    }

    @Override
    public int hashCode() {
        return features.hashCode();
    }

    @Override
    public String toString() {
        return "FontFeatureSet[" + toSpec() + "]";
    }
}
