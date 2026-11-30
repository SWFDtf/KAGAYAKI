package de.swfdtf.xr;

import java.util.ArrayList;
import java.util.List;

/**
 * Headless Referenz für {@link StereoRenderBackend} ({@code #6024}).
 *
 * <p>Zählt Draw-Calls und Durchgänge und führt die Vertex-Stufe auf der CPU aus, wie es der jeweilige Pfad auf der
 * GPU täte: Multiview transformiert jeden Vertex einmal je Ansicht mit der Matrix {@code gl_ViewID_OVR},
 * Layered nutzt Instanz {@code i} für Ebene {@code i % 2}, Per-Eye die gerade aktive Ebene. Die normalisierten
 * Gerätekoordinaten je Ebene sind über {@link #layerVertices(int)} prüfbar.</p>
 */
public final class HeadlessStereoBackend implements StereoRenderBackend {

    private final boolean multiview;
    private final boolean layered;
    private final List<List<float[]>> layers = new ArrayList<>();
    private float[][] viewProjections = new float[0][];
    private StereoMode mode = StereoMode.MONO;
    private int viewCount;
    private int activeLayer;
    private long drawCalls;
    private long passes;
    private boolean inPass;

    /**
     * Erzeugt das Backend.
     *
     * @param multiview simulierte Unterstützung für {@code OVR_multiview2}
     * @param layered simulierte Unterstützung für Layered-Rendering
     */
    public HeadlessStereoBackend(boolean multiview, boolean layered) {
        this.multiview = multiview;
        this.layered = layered;
    }

    @Override
    public boolean supportsMultiview() {
        return multiview;
    }

    @Override
    public boolean supportsLayered() {
        return layered;
    }

    @Override
    public void beginPass(int layerCount, int views, StereoMode passMode) {
        if (inPass) {
            throw new IllegalStateException("Durchgang bereits offen");
        }
        if ((passMode == StereoMode.MULTIVIEW && !multiview) || (passMode == StereoMode.LAYERED && !layered)) {
            throw new IllegalStateException(passMode + " wird nicht unterstützt");
        }
        inPass = true;
        mode = passMode;
        viewCount = views;
        activeLayer = 0;
        layers.clear();
        for (int i = 0; i < layerCount; i++) {
            layers.add(new ArrayList<>());
        }
        passes++;
    }

    @Override
    public void setActiveLayer(int layer) {
        if (layer < 0 || layer >= layers.size()) {
            throw new IllegalArgumentException("Ebene " + layer);
        }
        activeLayer = layer;
    }

    @Override
    public void setViewProjections(float[][] matrices) {
        viewProjections = matrices.clone();
    }

    @Override
    public void draw(StereoMesh mesh, int instanceCount) {
        if (!inPass) {
            throw new IllegalStateException("draw außerhalb eines Durchgangs");
        }
        drawCalls++;
        switch (mode) {
            case MULTIVIEW -> {
                for (int view = 0; view < viewCount; view++) {
                    emit(mesh, viewProjections[view], view);
                }
            }
            case LAYERED -> {
                for (int instance = 0; instance < instanceCount; instance++) {
                    int layer = instance % viewCount;
                    emit(mesh, viewProjections[layer], layer);
                }
            }
            case PER_EYE -> emit(mesh, viewProjections[0], activeLayer);
            case MONO -> emit(mesh, viewProjections[0], 0);
            default -> throw new IllegalStateException(mode.name());
        }
    }

    @Override
    public void endPass() {
        inPass = false;
    }

    private void emit(StereoMesh mesh, float[] m, int layer) {
        float[] p = mesh.positions();
        List<float[]> out = layers.get(layer);
        for (int i = 0; i < p.length; i += 3) {
            float x = p[i];
            float y = p[i + 1];
            float z = p[i + 2];
            float cx = m[0] * x + m[4] * y + m[8] * z + m[12];
            float cy = m[1] * x + m[5] * y + m[9] * z + m[13];
            float cz = m[2] * x + m[6] * y + m[10] * z + m[14];
            float cw = m[3] * x + m[7] * y + m[11] * z + m[15];
            out.add(new float[] {cx / cw, cy / cw, cz / cw});
        }
    }

    /**
     * Normalisierte Gerätekoordinaten aller Vertices einer Ebene im letzten Durchgang.
     *
     * @param layer Ebene
     * @return NDC-Tripel
     */
    public List<float[]> layerVertices(int layer) {
        return List.copyOf(layers.get(layer));
    }

    /**
     * Gesamtzahl ausgelöster Draw-Calls.
     *
     * @return Zähler
     */
    public long drawCalls() {
        return drawCalls;
    }

    /**
     * Gesamtzahl Durchgänge.
     *
     * @return Zähler
     */
    public long passes() {
        return passes;
    }
}
