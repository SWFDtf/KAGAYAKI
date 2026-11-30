package de.swfdtf.liveops;

import java.util.Objects;

/**
 * Eine ausgehende LiveOps-Anfrage, immer einer {@link ConsentCategory} zugeordnet ({@code #5822}).
 *
 * @param category Einwilligungskategorie, unter die die Anfrage fällt
 * @param path relativer Endpunkt-Pfad (z. B. {@code "telemetry"})
 * @param body Nutzdaten (leer für reine Abrufe)
 */
public record LiveOpsRequest(ConsentCategory category, String path, byte[] body) {

    /**
     * Validiert die Anfrage.
     *
     * @throws NullPointerException bei fehlenden Werten
     */
    public LiveOpsRequest {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(body, "body");
    }
}
