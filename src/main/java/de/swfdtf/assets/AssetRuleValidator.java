package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Konfigurierbare Validierungsregeln für Assets beim Import (z. B. Maximalgröße, Seitenverhältnis,
 * Namensschema) ({@code #5705}).
 *
 * <p>Jede Regel trägt eine stabile ID (z. B. {@code max-size}), ein Pfad-Glob-Muster (wie in
 * {@link ImportPresetRules}) und eine Prüfbedingung. Verstöße werden als {@link Violation} gesammelt.</p>
 */
public final class AssetRuleValidator {

    /**
     * Beschreibende Metadaten eines zu prüfenden Assets.
     *
     * @param relativePath relativer Asset-Pfad (Trenner {@code /} oder {@code \})
     * @param width Bildbreite in Pixeln (0 für Nicht-Bild-Assets)
     * @param height Bildhöhe in Pixeln (0 für Nicht-Bild-Assets)
     */
    public record AssetDescriptor(String relativePath, int width, int height) {

        /**
         * Prüft Pflichtfelder und nicht negative Abmessungen.
         *
         * @param relativePath Asset-Pfad
         * @param width Breite
         * @param height Höhe
         */
        public AssetDescriptor {
            Objects.requireNonNull(relativePath, "relativePath");
            if (width < 0 || height < 0) {
                throw new IllegalArgumentException("Abmessungen dürfen nicht negativ sein: " + width + "x" + height);
            }
        }
    }

    /**
     * Einzelner Regelverstoß.
     *
     * @param ruleId ID der verletzten Regel (z. B. {@code max-size})
     * @param assetPath normalisierter relativer Asset-Pfad
     * @param message verständliche Fehlerbeschreibung
     */
    public record Violation(String ruleId, String assetPath, String message) {
    }

    /**
     * Ergebnis eines Validierungslaufs.
     *
     * @param violations gefundene Verstöße in Prüfungsreihenfolge
     */
    public record ValidationReport(List<Violation> violations) {

        /**
         * Kopiert die Liste unveränderlich.
         *
         * @param violations Verstöße
         */
        public ValidationReport {
            violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
        }

        /**
         * Prüft, ob mindestens ein Fehler aufgetreten ist.
         *
         * @return {@code true} bei mindestens einem Verstoß
         */
        public boolean hasErrors() {
            return !violations.isEmpty();
        }
    }

    /** Prüfbedingung einer einzelnen {@link AssetRule}. */
    @FunctionalInterface
    public interface RuleCheck {

        /**
         * Prüft ein Asset und liefert eine Fehlermeldung oder {@code null} bei Erfolg.
         *
         * @param asset Asset-Beschreibung
         * @return Fehlermeldung oder {@code null}
         */
        String check(AssetDescriptor asset);
    }

    /**
     * Einzelne Asset-Validierungsregel.
     *
     * @param id Regel-ID (z. B. {@code max-size})
     * @param pathPattern kompiliertes Pfad-Muster
     * @param check Prüfbedingung
     */
    public record AssetRule(String id, Pattern pathPattern, RuleCheck check) {

        /**
         * Prüft Pflichtfelder.
         *
         * @param id Regel-ID
         * @param pathPattern Pfadmuster
         * @param check Prüfbedingung
         */
        public AssetRule {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(pathPattern, "pathPattern");
            Objects.requireNonNull(check, "check");
            if (id.isBlank()) {
                throw new IllegalArgumentException("Regel-ID darf nicht leer sein");
            }
        }

        /**
         * Erzeugt eine Maximalgrößen-Regel ({@code max-size}).
         *
         * @param glob Glob-Muster auf relativen Pfaden
         * @param maxWidth maximale Breite in Pixeln
         * @param maxHeight maximale Höhe in Pixeln
         * @return Regel
         */
        public static AssetRule maxSize(String glob, int maxWidth, int maxHeight) {
            return new AssetRule("max-size", Pattern.compile(ImportPresetRules.globToRegex(glob)), asset -> {
                if (asset.width() > maxWidth || asset.height() > maxHeight) {
                    return asset.width() + "x" + asset.height() + " überschreitet Maximum "
                            + maxWidth + "x" + maxHeight;
                }
                return null;
            });
        }

        /**
         * Erzeugt eine Seitenverhältnis-Regel ({@code aspect-ratio}).
         *
         * @param glob Glob-Muster auf relativen Pfaden
         * @param expectedRatio erwartetes Verhältnis {@code width / height}
         * @param tolerance erlaubte absolute Abweichung
         * @return Regel
         */
        public static AssetRule aspectRatio(String glob, double expectedRatio, double tolerance) {
            return new AssetRule("aspect-ratio", Pattern.compile(ImportPresetRules.globToRegex(glob)), asset -> {
                if (asset.width() == 0 || asset.height() == 0) {
                    return null;
                }
                double actual = (double) asset.width() / asset.height();
                if (Math.abs(actual - expectedRatio) > tolerance) {
                    return "Seitenverhältnis " + actual + " weicht von " + expectedRatio + " ab";
                }
                return null;
            });
        }

        /**
         * Erzeugt eine Namensschema-Regel ({@code naming}).
         *
         * @param glob Glob-Muster auf relativen Pfaden
         * @param fileNameRegex Muster für den reinen Dateinamen
         * @return Regel
         */
        public static AssetRule naming(String glob, Pattern fileNameRegex) {
            Objects.requireNonNull(fileNameRegex, "fileNameRegex");
            return new AssetRule("naming", Pattern.compile(ImportPresetRules.globToRegex(glob)), asset -> {
                String path = asset.relativePath().replace('\\', '/');
                int slash = path.lastIndexOf('/');
                String fileName = slash >= 0 ? path.substring(slash + 1) : path;
                if (!fileNameRegex.matcher(fileName).matches()) {
                    return "Dateiname '" + fileName + "' entspricht nicht " + fileNameRegex.pattern();
                }
                return null;
            });
        }
    }

    private final List<AssetRule> rules = new ArrayList<>();

    /** Erzeugt einen leeren Validator. */
    public AssetRuleValidator() {
    }

    /**
     * Fügt eine Validierungsregel hinzu.
     *
     * @param rule Regel
     * @return dieser Validator
     */
    public AssetRuleValidator addRule(AssetRule rule) {
        rules.add(Objects.requireNonNull(rule, "rule"));
        return this;
    }

    /**
     * Validiert ein einzelnes Asset gegen alle passenden Regeln.
     *
     * @param asset Asset-Beschreibung
     * @return Bericht
     */
    public ValidationReport validate(AssetDescriptor asset) {
        return validateAll(List.of(Objects.requireNonNull(asset, "asset")));
    }

    /**
     * Validiert mehrere Assets gegen alle passenden Regeln.
     *
     * @param assets Assets
     * @return Bericht
     */
    public ValidationReport validateAll(Collection<AssetDescriptor> assets) {
        Objects.requireNonNull(assets, "assets");
        List<Violation> violations = new ArrayList<>();
        for (AssetDescriptor asset : assets) {
            String normalized = asset.relativePath().replace('\\', '/');
            for (AssetRule rule : rules) {
                if (!rule.pathPattern().matcher(normalized).matches()) {
                    continue;
                }
                String error = rule.check().check(asset);
                if (error != null) {
                    violations.add(new Violation(rule.id(), normalized, error));
                }
            }
        }
        return new ValidationReport(violations);
    }
}
