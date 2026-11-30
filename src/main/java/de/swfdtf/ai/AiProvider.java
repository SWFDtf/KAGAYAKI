package de.swfdtf.ai;

import java.io.IOException;
import java.util.Set;

/**
 * SPI für lokale und entfernte Sprach-, Bild- und Sprachmodelle ({@code #6022}).
 *
 * <p>Aufrufer sprechen Anbieter nie direkt an, sondern über {@link AiProviderRegistry}, die entfernte Anbieter
 * ({@link #remote()}) nur nach ausdrücklicher Projektfreigabe ({@link AiProjectPolicy}) durchlässt.</p>
 */
public interface AiProvider {

    /**
     * Eindeutige Anbieter-ID.
     *
     * @return ID
     */
    String id();

    /**
     * Gibt an, ob Anfragen das Gerät verlassen (Cloud-Anbieter).
     *
     * @return {@code true} für entfernte Anbieter
     */
    boolean remote();

    /**
     * Fähigkeitsabfrage.
     *
     * @return angebotene Fähigkeiten
     */
    Set<AiCapability> capabilities();

    /**
     * Prüft eine einzelne Fähigkeit.
     *
     * @param capability Fähigkeit
     * @return {@code true}, wenn angeboten
     */
    default boolean supports(AiCapability capability) {
        return capabilities().contains(capability);
    }

    /**
     * Führt eine Anfrage aus.
     *
     * @param request Anfrage
     * @return Antwort
     * @throws IOException bei Transport- oder Modellfehlern
     * @throws IllegalArgumentException wenn die Fähigkeit nicht angeboten wird
     */
    AiResponse generate(AiRequest request) throws IOException;
}
