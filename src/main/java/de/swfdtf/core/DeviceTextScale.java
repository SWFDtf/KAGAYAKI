package de.swfdtf.core;

/**
 * Gerätebedingter Schriftfaktor als Engine-Dienst ({@code #5553}); wirkt zusätzlich zur Spielereinstellung.
 *
 * <p>Vor {@link EngineApplication#run()} per {@link EngineAPI#registerService(Class, Object)} registrieren.</p>
 *
 * @param factor Faktor größer 0 (1,0 = unverändert)
 */
public record DeviceTextScale(float factor) {

    /** Prüft den Faktor. */
    public DeviceTextScale {
        if (!Float.isFinite(factor) || factor <= 0.0f) {
            throw new IllegalArgumentException("factor muss endlich und > 0 sein: " + factor);
        }
    }
}
