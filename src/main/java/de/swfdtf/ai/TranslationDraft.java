package de.swfdtf.ai;

/**
 * Unbestätigter Übersetzungsentwurf ({@code #6039}).
 *
 * @param source Quelltext
 * @param translation Entwurfstext
 * @param language Zielsprache
 * @param providerId Anbieter
 * @param model Modell
 */
public record TranslationDraft(String source, String translation, String language, String providerId, String model) {

    /** Kennzeichnung jedes Entwurfs. */
    public static final String MARKER = "[ENTWURF]";

    /**
     * Darstellung mit Entwurfskennzeichnung.
     *
     * @return markierter Text
     */
    public String marked() {
        return MARKER + " " + translation;
    }
}
