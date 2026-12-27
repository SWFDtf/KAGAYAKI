package de.swfdtf.ui;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Schriftfaktor je Sprache ({@code #1980}). CJK-Zeichen füllen das Geviert und wirken größer als lateinische
 * Buchstaben gleicher Punktgröße, arabische kleiner. Die Werte sind Schätzungen, nicht an mitgelieferten Schriften
 * gemessen; Projekte überschreiben sie mit {@link #set(String, float)}.
 */
public final class LocaleOpticalScaleTable {

    private final Map<String, Float> factors = new HashMap<>();

    /** Erzeugt die Tabelle mit den Vorgaben. */
    public LocaleOpticalScaleTable() {
        for (String name : new String[] {"japanese", "ja", "chinese", "zh"}) {
            factors.put(name, 0.9f);
        }
        for (String name : new String[] {"korean", "ko"}) {
            factors.put(name, 0.95f);
        }
        for (String name : new String[] {"arabic", "ar"}) {
            factors.put(name, 1.15f);
        }
    }

    /**
     * Setzt den Faktor einer Sprache.
     *
     * @param language Sprachname oder Kürzel
     * @param factor   Faktor ({@code > 0})
     */
    public void set(String language, float factor) {
        if (!(factor > 0.0f)) {
            throw new IllegalArgumentException("factor must be > 0");
        }
        factors.put(key(language), factor);
    }

    /**
     * Faktor einer Sprache.
     *
     * @param language Sprachname oder Kürzel
     * @return Faktor, {@code 1} für nicht genannte Sprachen
     */
    public float factorFor(String language) {
        return language == null ? 1.0f : factors.getOrDefault(key(language), 1.0f);
    }

    private static String key(String language) {
        return Objects.requireNonNull(language, "language").strip().toLowerCase(Locale.ROOT);
    }
}
