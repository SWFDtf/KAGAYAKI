package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfModel;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Posen: Animation abtasten, beim Wechsel ueberblenden, Knoten zusammensetzen. Eine lokale Pose sind je Knoten
 * 10 Werte (Verschiebung, Drehung xyzw, Skalierung). Animationen laufen in Schleife.
 */
final class StagePose {

    /** Dauer der Ueberblendung beim Wechsel der Animation. */
    static final float BLEND_SECONDS = 0.25f;

    private static final class State {
        private String name;
        private float since;
        private float[][] from;
        private float[][] shown;
    }

    private final Map<Object, State> states = new IdentityHashMap<>();

    /**
     * Pose eines Objekts. Gemischt wird von der zuletzt gezeigten Pose aus, Uhr ist die Animationszeit. Ohne
     * Animation steht die Zeit, deshalb wird dann nicht geblendet.
     */
    float[][] pose(Object key, StageModel model, String name, float seconds) {
        float[][] target = sample(model, name, seconds);
        State state = states.computeIfAbsent(key, k -> new State());
        if (state.shown != null && !name.equals(state.name)) {
            state.from = state.shown;
            state.since = seconds;
        }
        state.name = name;
        if (state.from != null) {
            float f = (seconds - state.since) / BLEND_SECONDS;
            if (name.isEmpty() || f < 0 || f >= 1 || state.from.length != target.length) {
                state.from = null;
            } else {
                blend(state.from, target, f);
            }
        }
        state.shown = target;
        return target;
    }

    /** Vergisst Objekte, die es nicht mehr gibt. */
    void retain(Collection<?> keys) {
        Map<Object, Boolean> alive = new IdentityHashMap<>();
        keys.forEach(k -> alive.put(k, true));
        states.keySet().removeIf(k -> !alive.containsKey(k));
    }

    void clear() {
        states.clear();
    }

    /** Lokale Pose; unbekannte oder leere Namen geben die Ruhelage. */
    static float[][] sample(StageModel model, String name, float seconds) {
        List<GltfModel.Node> nodes = model.nodes();
        float[][] out = new float[nodes.size()][];
        for (int i = 0; i < out.length; i++) {
            out[i] = nodes.get(i).trs().clone();
        }
        GltfModel.Animation animation = model.animations().get(name);
        if (animation == null) {
            return out;
        }
        float duration = animation.duration();
        float time = duration > 0 ? (seconds % duration + duration) % duration : 0;
        for (GltfModel.Channel channel : animation.channels()) {
            int offset = switch (channel.path()) {
                case "translation" -> 0;
                case "rotation" -> 3;
                case "scale" -> 7;
                default -> -1;
            };
            if (offset >= 0) {
                float[] value = channel.sample(time);
                System.arraycopy(value, 0, out[channel.node()], offset, value.length);
            }
        }
        return out;
    }

    /** Mischt {@code from} in {@code to}: {@code f} 0 ist {@code from}, 1 ist {@code to}. */
    private static void blend(float[][] from, float[][] to, float f) {
        for (int n = 0; n < to.length; n++) {
            float[] a = from[n];
            float[] b = to[n];
            Quaternionf q = new Quaternionf(a[3], a[4], a[5], a[6])
                    .slerp(new Quaternionf(b[3], b[4], b[5], b[6]), f);
            for (int i = 0; i < b.length; i++) {
                b[i] = a[i] + (b[i] - a[i]) * f;
            }
            b[3] = q.x;
            b[4] = q.y;
            b[5] = q.z;
            b[6] = q.w;
        }
    }

    /** Weltmatrix je Knoten. */
    static Matrix4f[] world(List<GltfModel.Node> nodes, float[][] local) {
        Matrix4f[] out = new Matrix4f[nodes.size()];
        for (int i = 0; i < out.length; i++) {
            if (nodes.get(i).parent() < 0) {
                compose(nodes, local, i, new Matrix4f(), out);
            }
        }
        return out;
    }

    private static void compose(List<GltfModel.Node> nodes, float[][] local, int node, Matrix4f parent,
                                Matrix4f[] out) {
        float[] t = local[node];
        out[node] = new Matrix4f(parent).translate(t[0], t[1], t[2])
                .rotate(new Quaternionf(t[3], t[4], t[5], t[6])).scale(t[7], t[8], t[9]);
        for (int child : nodes.get(node).children()) {
            compose(nodes, local, child, out[node], out);
        }
    }
}
