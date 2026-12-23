package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Bedingte Asset-Varianten ({@code #1351}): Override-Regeln je Zielprofil. Ein Profil ({@code mobile}, {@code 4k},
 * {@code streamer}, {@code seasonal}) ersetzt einen Basispfad durch eine Variante, ohne Dateien zu kopieren.
 * Die Auflösung ist deterministisch: unbekannte Profile werden abgelehnt, ohne Regel bleibt der Basispfad.
 */
public final class AssetVariantResolver {

    /** Erlaubte Zielprofile. */
    public static final Set<String> PROFILES = Set.of("mobile", "4k", "streamer", "seasonal");

    /**
     * Eine Override-Regel.
     *
     * @param basePath    Basispfad des Assets
     * @param profile     Zielprofil
     * @param variantPath Pfad der Variante
     */
    public record Rule(String basePath, String profile, String variantPath) {
        /** Prüft Pfade und Profil. */
        public Rule {
            Objects.requireNonNull(basePath, "basePath");
            Objects.requireNonNull(variantPath, "variantPath");
            requireProfile(profile);
        }
    }

    private final Map<String, Map<String, String>> rules = new LinkedHashMap<>();

    /** Erzeugt einen Resolver ohne Regeln. */
    public AssetVariantResolver() {
    }

    /**
     * Fügt eine Regel hinzu; eine spätere Regel für denselben Basispfad und dasselbe Profil ersetzt die frühere.
     *
     * @param rule Regel
     */
    public void addRule(Rule rule) {
        Objects.requireNonNull(rule, "rule");
        rules.computeIfAbsent(rule.basePath(), key -> new LinkedHashMap<>()).put(rule.profile(), rule.variantPath());
    }

    /**
     * Wählt den Pfad für ein Asset im aktiven Profil.
     *
     * @param profile  aktives Zielprofil
     * @param basePath Basispfad des Assets
     * @return Variantenpfad oder {@code basePath}, wenn keine Regel greift
     * @throws IllegalArgumentException wenn das Profil unbekannt ist
     */
    public String resolve(String profile, String basePath) {
        requireProfile(profile);
        Map<String, String> byProfile = rules.get(Objects.requireNonNull(basePath, "basePath"));
        return byProfile == null ? basePath : byProfile.getOrDefault(profile, basePath);
    }

    /**
     * Liefert alle Regeln in Einfügereihenfolge, zum Anzeigen in der Live-Vorschau.
     *
     * @return unveränderliche Regelliste
     */
    public List<Rule> rules() {
        List<Rule> all = new ArrayList<>();
        rules.forEach((base, byProfile) -> byProfile.forEach((profile, variant) ->
                all.add(new Rule(base, profile, variant))));
        return List.copyOf(all);
    }

    private static void requireProfile(String profile) {
        if (!PROFILES.contains(Objects.requireNonNull(profile, "profile"))) {
            throw new IllegalArgumentException("Unbekanntes Zielprofil: " + profile);
        }
    }
}
