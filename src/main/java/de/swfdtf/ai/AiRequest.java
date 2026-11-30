package de.swfdtf.ai;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Anfrage an einen {@link AiProvider} ({@code #6022}).
 *
 * @param capability gewünschte Fähigkeit
 * @param input Eingabe (Prompt bzw. Text)
 * @param parameters zusätzliche Parameter (deterministisch sortiert)
 */
public record AiRequest(AiCapability capability, String input, Map<String, String> parameters) {

    /**
     * Prüft und kopiert die Komponenten.
     *
     * @param capability gewünschte Fähigkeit
     * @param input Eingabe (Prompt bzw. Text)
     * @param parameters zusätzliche Parameter
     */
    public AiRequest {
        Objects.requireNonNull(capability, "capability");
        Objects.requireNonNull(input, "input");
        parameters = Map.copyOf(new TreeMap<>(Objects.requireNonNull(parameters, "parameters")));
    }

    /**
     * Erzeugt eine Anfrage ohne Parameter.
     *
     * @param capability gewünschte Fähigkeit
     * @param input Eingabe
     * @return Anfrage
     */
    public static AiRequest of(AiCapability capability, String input) {
        return new AiRequest(capability, input, Map.of());
    }
}
