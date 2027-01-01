package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;

import java.util.Arrays;
import java.util.List;

/**
 * Allokationsfreier Ausführungsplan eines DSP-Graphen ({@code #2022}).
 *
 * <p>Alle Puffer ({@code float[knoten][blockFrames]}) werden beim Kompilieren angelegt;
 * {@link #renderBlock(float[])} und {@link #applyParameter(int, int, float)} allokieren nicht.</p>
 */
public final class CompiledAudioGraph {

    private final DspNode[] nodes;
    private final String[] names;
    private final int[] order;
    private final int[][] inputs;
    private final int outputNode;
    private final int blockFrames;
    private final float[][] outputs;
    private final float[] scratch;
    private final boolean[] tripped;
    private EngineLogger logger = new EngineLogger();

    /** Ab diesem Betrag (+6 dBFS) wird hart abgeschnitten. */
    public static final float SAFETY_CEILING = 1.9952623f;

    CompiledAudioGraph(DspNode[] nodes, String[] names, int[] order, int[][] inputs, int outputNode,
            int blockFrames) {
        this.nodes = nodes;
        this.names = names;
        this.order = order;
        this.inputs = inputs;
        this.outputNode = outputNode;
        this.blockFrames = blockFrames;
        this.outputs = new float[nodes.length][blockFrames];
        this.scratch = new float[blockFrames];
        this.tripped = new boolean[nodes.length];
    }

    /**
     * Rendert einen Block in topologischer Reihenfolge.
     *
     * @param destination Zielpuffer mit mindestens {@link #blockFrames()} Elementen
     */
    public void renderBlock(float[] destination) {
        final int frames = blockFrames;
        final float[] in = scratch;
        for (int oi = 0; oi < order.length; oi++) {
            int node = order[oi];
            int[] preds = inputs[node];
            if (preds.length == 0) {
                Arrays.fill(in, 0, frames, 0f);
            } else {
                System.arraycopy(outputs[preds[0]], 0, in, 0, frames);
                for (int p = 1; p < preds.length; p++) {
                    float[] src = outputs[preds[p]];
                    for (int i = 0; i < frames; i++) {
                        in[i] += src[i];
                    }
                }
            }
            nodes[node].process(in, outputs[node], frames);
            breakRunaway(node, frames);
        }
        System.arraycopy(outputs[outputNode], 0, destination, 0, frames);
    }

    // Sicherung gegen selbsterregende Schleifen (#2149); meldet jeden Knoten nur einmal.
    private void breakRunaway(int node, int frames) {
        float[] out = outputs[node];
        boolean runaway = false;
        for (int i = 0; i < frames; i++) {
            float x = out[i];
            if (!(x >= -SAFETY_CEILING && x <= SAFETY_CEILING)) {
                out[i] = Float.isNaN(x) ? 0f : Math.copySign(SAFETY_CEILING, x);
                runaway = true;
            }
        }
        if (runaway && !tripped[node]) {
            tripped[node] = true;
            logger.warn("AudioLogger", "DSP-Knoten '" + names[node] + "' über +6 dBFS, hart begrenzt");
        }
    }

    /**
     * Setzt das Ziel der Warnungen.
     *
     * @param target Logger
     */
    public void setLogger(EngineLogger target) {
        this.logger = java.util.Objects.requireNonNull(target, "target must not be null");
    }

    /**
     * Setzt einen Knotenparameter (vom Render-Thread aus dem SPSC-Ring aufgerufen).
     *
     * @param node    Knotenindex
     * @param paramId Parameter-ID
     * @param value   neuer Wert
     */
    public void applyParameter(int node, int paramId, float value) {
        if (node >= 0 && node < nodes.length) {
            nodes[node].setParameter(paramId, value);
        }
    }

    /**
     * Liefert den DSP-Knoten mit dem gegebenen Index.
     *
     * @param index Knotenindex
     * @return Knoten
     */
    public DspNode node(int index) {
        return nodes[index];
    }

    /**
     * Ausführungsreihenfolge als Knotennamen (Topologiesortierung).
     *
     * @return unveränderliche Namensliste
     */
    public List<String> executionOrder() {
        String[] out = new String[order.length];
        for (int i = 0; i < order.length; i++) {
            out[i] = names[order[i]];
        }
        return List.of(out);
    }

    /**
     * Anzahl der Knoten im Plan.
     *
     * @return Knotenzahl
     */
    public int nodeCount() {
        return nodes.length;
    }

    /**
     * Blockgröße in Frames.
     *
     * @return Frames pro Block
     */
    public int blockFrames() {
        return blockFrames;
    }
}
