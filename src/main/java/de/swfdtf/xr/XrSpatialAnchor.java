package de.swfdtf.xr;

import java.time.Instant;
import java.util.Objects;

/**
 * Persistenter räumlicher Anker einer Mixed-Reality-Bühne ({@code #6063}).
 *
 * @param id      eindeutige Ankerkennung
 * @param pose    gespeicherte Weltpose der Bühne
 * @param roomId  Kennung des zugehörigen physischen Raums
 * @param savedAt Speicherzeitpunkt
 */
public record XrSpatialAnchor(String id, XrPose pose, String roomId, Instant savedAt) {

    /**
     * Prüft die Ankerdaten.
     *
     * @param id      Ankerkennung (nicht leer)
     * @param pose    Weltpose (nicht {@code null})
     * @param roomId  Raumkennung (nicht leer)
     * @param savedAt Zeitstempel (nicht {@code null})
     * @throws IllegalArgumentException bei leerer Kennung
     */
    public XrSpatialAnchor {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Ankerkennung darf nicht leer sein");
        }
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(roomId, "roomId");
        if (roomId.isBlank()) {
            throw new IllegalArgumentException("Raumkennung darf nicht leer sein");
        }
        Objects.requireNonNull(savedAt, "savedAt");
    }
}
