package de.swfdtf.lsp;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Mehrsprachige Diagnosetexte des Language-Servers (Deutsch, Englisch, Japanisch) nach Client-Locale ({@code #5381}).
 *
 * <p>Deutsch ist die Ausgangssprache und zugleich der Rückfall für nicht unterstützte Sprachen. Übersetzt sind
 * bisher die Diagnosen mit stabilem Code {@code ASSET_MISSING}; weitere Diagnosen und UI-Texte bleiben vorerst
 * deutsch.</p>
 */
final class LspMessageBundle {

    private static final Map<String, Map<Locale, String>> MESSAGES = Map.of(
            "ASSET_MISSING", Map.of(
                    Locale.GERMAN, "Asset nicht gefunden: %s",
                    Locale.ENGLISH, "Asset not found: %s",
                    Locale.JAPANESE, "アセットが見つかりません: %s"));

    private LspMessageBundle() {
    }

    /**
     * Wählt die Server-Sprache aus der Client-Locale (z. B. {@code ja}, {@code ja-JP}, {@code en_US}).
     *
     * @param clientLocale Locale aus {@code initialize} oder {@code null}
     * @return {@link Locale#JAPANESE}, {@link Locale#ENGLISH} oder {@link Locale#GERMAN} (Rückfall)
     */
    static Locale negotiate(String clientLocale) {
        if (clientLocale == null || clientLocale.isBlank()) {
            return Locale.GERMAN;
        }
        String language = clientLocale.strip().replace('_', '-').split("-")[0].toLowerCase(Locale.ROOT);
        return switch (language) {
            case "ja" -> Locale.JAPANESE;
            case "en" -> Locale.ENGLISH;
            default -> Locale.GERMAN;
        };
    }

    /**
     * Formatiert den Text eines Schlüssels in der gewünschten Sprache; fehlt die Übersetzung, gilt Deutsch.
     *
     * @param key    Nachrichtenschlüssel (z. B. {@code ASSET_MISSING})
     * @param locale Zielsprache
     * @param args   Platzhalterwerte des Musters
     * @return formatierte Nachricht
     * @throws IllegalArgumentException wenn der Schlüssel unbekannt ist
     */
    static String message(String key, Locale locale, Object... args) {
        Objects.requireNonNull(key, "key must not be null");
        Map<Locale, String> byLocale = MESSAGES.get(key);
        if (byLocale == null) {
            throw new IllegalArgumentException("Unbekannter Nachrichtenschlüssel: " + key);
        }
        String pattern = byLocale.getOrDefault(locale, byLocale.get(Locale.GERMAN));
        return String.format(Locale.ROOT, pattern, args);
    }
}
