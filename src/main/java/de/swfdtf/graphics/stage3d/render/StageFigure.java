package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.stage3d.Object3D;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Die eingebaute Figur {@code @figure}: gut 1,75 m, Fuesse im Ursprung, Blick nach +Z (wie glTF), Animationen
 * {@code idle} und {@code walk}. Gelenke sind Knoten, die Koerperteile haengen als starre Quader daran.
 */
final class StageFigure {

    private static final float HIP = 0.9f;
    private static final boolean X = false;
    private static final boolean Z = true;
    private static final float[] SKIN = linear(0xe0b090);
    private static final float[] SHIRT = linear(0x3868b0);
    private static final float[] PANTS = linear(0x404450);
    private static final float[] SHOE = linear(0x281c14);
    private static final float[] HAIR = linear(0x503018);

    private final StageResources resources;
    private final List<GltfModel.Node> nodes = new ArrayList<>();
    private final List<List<Integer>> children = new ArrayList<>();
    private final List<StageModel.Part> parts = new ArrayList<>();

    private StageFigure(StageResources resources) {
        this.resources = resources;
    }

    static StageModel build(StageResources resources) {
        return new StageFigure(resources).model();
    }

    private StageModel model() {
        int hips = joint(-1, 0, HIP, 0);
        int torso = joint(hips, 0, 0, 0);
        box(torso, 0, 0, 0, 0.42f, 0.58f, 0.22f, SHIRT);
        int head = joint(torso, 0, 0.6f, 0);
        box(head, 0, 0, 0, 0.25f, 0.27f, 0.25f, SKIN);
        box(head, 0, 0.2f, -0.01f, 0.27f, 0.09f, 0.28f, HAIR);
        box(head, -0.055f, 0.13f, 0.128f, 0.04f, 0.04f, 0.01f, SHOE);
        box(head, 0.055f, 0.13f, 0.128f, 0.04f, 0.04f, 0.01f, SHOE);
        int[] arms = new int[2];
        int[] legs = new int[2];
        for (int side = 0; side < 2; side++) {
            float sign = side == 0 ? -1 : 1;
            arms[side] = joint(torso, sign * 0.27f, 0.54f, 0);
            box(arms[side], 0, -0.46f, 0, 0.11f, 0.5f, 0.13f, SHIRT);
            box(arms[side], 0, -0.6f, 0, 0.09f, 0.14f, 0.1f, SKIN);
            legs[side] = joint(hips, sign * 0.11f, 0, 0);
            box(legs[side], 0, -0.82f, 0, 0.17f, 0.84f, 0.18f, PANTS);
            box(legs[side], 0, -HIP, 0.04f, 0.17f, 0.09f, 0.27f, SHOE);
        }
        for (int i = 0; i < nodes.size(); i++) {
            GltfModel.Node n = nodes.get(i);
            int[] own = children.get(i).stream().mapToInt(Integer::intValue).toArray();
            nodes.set(i, new GltfModel.Node(n.name(), n.parent(), own, n.trs(), -1, -1, -1));
        }

        GltfModel.Animation walk = new GltfModel.Animation("walk", List.of(
                swing(legs[0], X, 1, 30, 0, -30, 0, 30),
                swing(legs[1], X, 1, -30, 0, 30, 0, -30),
                swing(arms[0], X, 1, -26, 0, 26, 0, -26),
                swing(arms[1], X, 1, 26, 0, -26, 0, 26),
                move(hips, 1, HIP - 0.04f, HIP, HIP - 0.04f, HIP, HIP - 0.04f)));
        GltfModel.Animation idle = new GltfModel.Animation("idle", List.of(
                swing(arms[0], Z, 2, -3, -5, -6, -5, -3),
                swing(arms[1], Z, 2, 3, 5, 6, 5, 3),
                move(torso, 2, 0, 0.008f, 0.014f, 0.008f, 0)));
        return new StageModel(nodes, Map.of("idle", idle, "walk", walk), parts);
    }

    private int joint(int parent, float x, float y, float z) {
        int index = nodes.size();
        nodes.add(new GltfModel.Node("figure" + index, parent, new int[0],
                new float[] {x, y, z, 0, 0, 0, 1, 1, 1, 1}, -1, -1, -1));
        children.add(new ArrayList<>());
        if (parent >= 0) {
            children.get(parent).add(index);
        }
        return index;
    }

    /** Quader mit Fusspunkt {@code (x, y, z)} relativ zum Gelenk. */
    private void box(int joint, float x, float y, float z, float width, float height, float depth, float[] color) {
        int node = joint(joint, x, y, z);
        parts.add(StageModel.Part.rigid(resources.shape(Object3D.Shape.BOX, width, height, depth), node, 0, color,
                0, false));
    }

    /** Drehung um X (vor und zurueck) oder Z ({@code sideways}, Arme abspreizen), Schluessel gleich verteilt. */
    private static GltfModel.Channel swing(int node, boolean sideways, float duration, float... degrees) {
        float[] values = new float[degrees.length * 4];
        for (int i = 0; i < degrees.length; i++) {
            float angle = (float) Math.toRadians(degrees[i]);
            Quaternionf q = sideways ? new Quaternionf().rotationZ(angle) : new Quaternionf().rotationX(angle);
            values[i * 4] = q.x;
            values[i * 4 + 1] = q.y;
            values[i * 4 + 2] = q.z;
            values[i * 4 + 3] = q.w;
        }
        return new GltfModel.Channel(node, "rotation", "LINEAR", times(duration, degrees.length), values);
    }

    /** Hoehe des Knotens; X und Z bleiben 0. */
    private static GltfModel.Channel move(int node, float duration, float... heights) {
        float[] values = new float[heights.length * 3];
        for (int i = 0; i < heights.length; i++) {
            values[i * 3 + 1] = heights[i];
        }
        return new GltfModel.Channel(node, "translation", "LINEAR", times(duration, heights.length), values);
    }

    private static float[] times(float duration, int keys) {
        float[] out = new float[keys];
        for (int i = 0; i < keys; i++) {
            out[i] = duration * i / (keys - 1);
        }
        return out;
    }

    private static float[] linear(int rgb) {
        return new float[] {
            (float) Math.pow((rgb >> 16) / 255.0, 2.2),
            (float) Math.pow((rgb >> 8 & 0xff) / 255.0, 2.2),
            (float) Math.pow((rgb & 0xff) / 255.0, 2.2)};
    }
}
