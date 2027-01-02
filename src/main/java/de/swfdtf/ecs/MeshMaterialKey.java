package de.swfdtf.ecs;

/**
 * Unveränderliche Shared-Component für Mesh-/Material-Instancing-Gruppierung ({@code #3455}).
 *
 * @param meshId     Mesh-Kennung
 * @param materialId Material-Kennung
 */
public record MeshMaterialKey(int meshId, int materialId) implements Comparable<MeshMaterialKey> {

    @Override
    public int compareTo(MeshMaterialKey other) {
        int cmp = Integer.compare(meshId, other.meshId);
        return cmp != 0 ? cmp : Integer.compare(materialId, other.materialId);
    }
}
