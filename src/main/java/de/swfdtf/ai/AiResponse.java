package de.swfdtf.ai;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Antwort eines {@link AiProvider} inklusive der für die Herkunftskennzeichnung nötigen Modelldaten
 * ({@code #6022}, {@code #6025}).
 *
 * @param providerId ID des Anbieters
 * @param model Modellname
 * @param modelVersion Modellversion
 * @param capability erfüllte Fähigkeit
 * @param contentType MIME-Typ der Nutzdaten
 * @param data Nutzdaten (wird nicht kopiert)
 */
public record AiResponse(String providerId, String model, String modelVersion, AiCapability capability,
                         String contentType, byte[] data) {

    /**
     * Prüft die Komponenten.
     *
     * @param providerId ID des Anbieters
     * @param model Modellname
     * @param modelVersion Modellversion
     * @param capability erfüllte Fähigkeit
     * @param contentType MIME-Typ der Nutzdaten
     * @param data Nutzdaten
     */
    public AiResponse {
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(modelVersion, "modelVersion");
        Objects.requireNonNull(capability, "capability");
        Objects.requireNonNull(contentType, "contentType");
        Objects.requireNonNull(data, "data");
    }

    /**
     * Liefert die Nutzdaten als UTF-8-Text.
     *
     * @return Text
     */
    public String text() {
        return new String(data, StandardCharsets.UTF_8);
    }
}
