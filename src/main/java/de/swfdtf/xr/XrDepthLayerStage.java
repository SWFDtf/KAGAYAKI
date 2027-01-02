package de.swfdtf.xr;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Verwaltet tiefengestaffelte 2D-Ebenen (Hintergrund, Figuren, Vordergrund) und berechnet deren
 * perspektivische Projektion sowie die bei Kopfbewegung entstehende Parallaxe ({@code #6052}).
 */
public final class XrDepthLayerStage {

    private final XrPose stageOrigin;
    private final List<XrDepthLayer> layers = new ArrayList<>();

    /**
     * Erzeugt eine Bühne mit tiefengestaffelten Ebenen.
     *
     * @param stageOrigin Bühnenursprung (Blickrichtung −Z)
     */
    public XrDepthLayerStage(XrPose stageOrigin) {
        this.stageOrigin = Objects.requireNonNull(stageOrigin, "stageOrigin");
    }

    /**
     * Fügt eine Ebene hinzu.
     *
     * @param layer Ebene
     * @throws IllegalArgumentException bei doppelter Kennung
     */
    public void addLayer(XrDepthLayer layer) {
        Objects.requireNonNull(layer, "layer");
        for (XrDepthLayer existing : layers) {
            if (existing.id().equals(layer.id())) {
                throw new IllegalArgumentException("Ebene bereits vorhanden: " + layer.id());
            }
        }
        layers.add(layer);
    }

    /**
     * Liefert die Ebenen in Zeichenreihenfolge von hinten (größter Tiefenabstand) nach vorne.
     *
     * @return unveränderliche, tiefensortierte Liste
     */
    public List<XrDepthLayer> layersBackToFront() {
        List<XrDepthLayer> sorted = new ArrayList<>(layers);
        sorted.sort(Comparator.comparingDouble(XrDepthLayer::depthMeters).reversed());
        return List.copyOf(sorted);
    }

    /**
     * Liefert den Bühnenursprung.
     *
     * @return Bühnenursprung
     */
    public XrPose stageOrigin() {
        return stageOrigin;
    }

    /**
     * Projiziert den Mittelpunkt einer Ebene für eine Augen-Ansicht in normalisierte Gerätekoordinaten (NDC).
     *
     * @param layer Ebene
     * @param view  Augen-Ansicht
     * @param near  nahe Clip-Ebene (&gt; 0)
     * @param far   ferne Clip-Ebene (&gt; near)
     * @return {@code {ndcX, ndcY, ndcZ}}
     */
    public float[] projectCenterNdc(XrDepthLayer layer, XrView view, float near, float far) {
        Objects.requireNonNull(layer, "layer");
        Objects.requireNonNull(view, "view");
        XrPose world = layer.worldPose(stageOrigin);
        float[] vp = StereoRenderer.multiply(
                StereoRenderer.projectionFromFov(view.fov(), near, far),
                StereoRenderer.viewFromPose(view.pose()));
        float x = world.px();
        float y = world.py();
        float z = world.pz();
        float cx = vp[0] * x + vp[4] * y + vp[8] * z + vp[12];
        float cy = vp[1] * x + vp[5] * y + vp[9] * z + vp[13];
        float cz = vp[2] * x + vp[6] * y + vp[10] * z + vp[14];
        float cw = vp[3] * x + vp[7] * y + vp[11] * z + vp[15];
        if (Math.abs(cw) < 1e-6f) {
            throw new IllegalStateException("Ebene liegt auf der Augenkante: " + layer.id());
        }
        return new float[] {cx / cw, cy / cw, cz / cw};
    }

    /**
     * Berechnet die relative horizontale Parallaxe in NDC zwischen einer vorderen und einer hinteren Ebene
     * beim Wechsel zwischen zwei Kopf-/Augen-Ansichten.
     *
     * @param foreground vordere Ebene (z. B. Figur)
     * @param background hintere Ebene (z. B. Hintergrund)
     * @param viewA      erste Ansicht
     * @param viewB      zweite Ansicht
     * @param near       nahe Clip-Ebene (&gt; 0)
     * @param far        ferne Clip-Ebene (&gt; near)
     * @return absolute Differenz der horizontalen Bildverschiebungen in NDC
     */
    public float lateralParallaxNdc(XrDepthLayer foreground, XrDepthLayer background,
                                    XrView viewA, XrView viewB, float near, float far) {
        float[] fgA = projectCenterNdc(foreground, viewA, near, far);
        float[] fgB = projectCenterNdc(foreground, viewB, near, far);
        float[] bgA = projectCenterNdc(background, viewA, near, far);
        float[] bgB = projectCenterNdc(background, viewB, near, far);
        float fgShift = fgB[0] - fgA[0];
        float bgShift = bgB[0] - bgA[0];
        return Math.abs(fgShift - bgShift);
    }
}
