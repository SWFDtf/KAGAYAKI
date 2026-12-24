package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfModel;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Map;

/**
 * Hochgeladenes Modell mit Knotenbaum und Animationen.
 *
 * @param nodes      Knoten in Ruhelage
 * @param animations Animationen nach Name
 * @param parts      zu zeichnende Teile
 */
record StageModel(List<GltfModel.Node> nodes, Map<String, GltfModel.Animation> animations, List<Part> parts) {

    /**
     * Teil eines Modells. Farbe linear, {@code texture} 0 heisst ohne.
     *
     * @param node        Knoten, dessen Lage gilt, oder -1
     * @param joints      Gelenk-Knoten je Platz im Shader oder {@code null} bei starren Teilen
     * @param inverseBind inverse Bindematrix je Gelenk
     * @param jointBounds Huellquader (min, max) je Gelenk der von ihm bewegten Vertices in Netzkoordinaten
     */
    record Part(StageResources.Mesh mesh, int node, int[] joints, Matrix4f[] inverseBind, float[][] jointBounds,
                int texture, float[] color, float cutoff, boolean doubleSided) {

        static Part rigid(StageResources.Mesh mesh, int node, int texture, float[] color, float cutoff,
                          boolean doubleSided) {
            return new Part(mesh, node, null, null, null, texture, color, cutoff, doubleSided);
        }
    }

    /** Modell ohne Knoten: OBJ und Ersatzwuerfel. */
    static StageModel still(List<Part> parts) {
        return new StageModel(List.of(), Map.of(), parts);
    }
}
