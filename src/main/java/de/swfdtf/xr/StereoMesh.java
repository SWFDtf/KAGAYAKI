package de.swfdtf.xr;

import java.util.Objects;

/**
 * Zu rendernde Geometrie für den {@link StereoRenderer} ({@code #6024}).
 *
 * @param id Mesh-ID (z. B. VAO-Handle)
 * @param positions Weltpositionen als {@code x, y, z}-Tripel (wird nicht kopiert)
 */
public record StereoMesh(int id, float[] positions) {

    /**
     * Prüft die Komponenten.
     *
     * @param id Mesh-ID
     * @param positions Positionen
     */
    public StereoMesh {
        Objects.requireNonNull(positions, "positions");
        if (positions.length % 3 != 0) {
            throw new IllegalArgumentException("Positionen müssen xyz-Tripel sein");
        }
    }

    /**
     * Anzahl Vertices.
     *
     * @return Vertex-Anzahl
     */
    public int vertexCount() {
        return positions.length / 3;
    }
}
