package de.swfdtf.ui;

import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

/**
 * Onion-Skinning beim Scrubben ({@code #1270}): Geisterposen der Keyframes vor und nach der Abspielposition.
 * Die Geister entstehen in einer eigenen Ebene; der Spiel-Framebuffer wird nie beschrieben.
 */
public final class OnionSkin {

    /**
     * Geisterpose.
     *
     * @param time   Keyframe-Zeit in Sekunden
     * @param offset Abstand in Schritten, negativ = vor der Abspielposition
     * @param pose   ausgewertete Pose
     * @param rgba   Tönung mit Deckkraft
     */
    public record Ghost(double time, int offset, Transform2D pose, float[] rgba) {
    }

    /** Zeichnet die Silhouette einer Geisterpose in die gebundene Ebene. */
    @FunctionalInterface
    public interface Silhouette {
        /**
         * Zeichnet eine Silhouette.
         *
         * @param pipeline initialisierte Pipeline
         * @param ghost    Pose und Tönung
         */
        void paint(RenderPipeline2D pipeline, Ghost ghost);
    }

    private static final double EPSILON = 1e-6;

    private boolean enabled;
    private int before = 2;
    private int after = 2;
    private int stride = 1;
    private float opacity = 0.5f;
    private float[] beforeTint = {0.97f, 0.32f, 0.29f};
    private float[] afterTint = {0.25f, 0.73f, 0.31f};

    /** Erzeugt ein deaktiviertes Onion-Skinning mit ±2 Keys. */
    public OnionSkin() {
    }

    /**
     * Schaltet Onion-Skinning ein oder aus.
     *
     * @param on neuer Zustand
     */
    public void setEnabled(boolean on) {
        enabled = on;
    }

    /**
     * Prüft, ob Onion-Skinning aktiv ist.
     *
     * @return Zustand
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Setzt Anzahl und Schrittweite der Geister.
     *
     * @param keysBefore Geister davor
     * @param keysAfter  Geister danach
     * @param keyStride  jeder wievielte Key (mindestens 1)
     */
    public void setRange(int keysBefore, int keysAfter, int keyStride) {
        if (keysBefore < 0 || keysAfter < 0 || keyStride < 1) {
            throw new IllegalArgumentException("ungültiger Bereich");
        }
        before = keysBefore;
        after = keysAfter;
        stride = keyStride;
    }

    /**
     * Setzt die Farbtönung.
     *
     * @param previousHex Farbe der Vorgänger
     * @param nextHex     Farbe der Nachfolger
     * @param alpha       Deckkraft des nächstliegenden Geists in {@code [0, 1]}
     */
    public void setTint(String previousHex, String nextHex, float alpha) {
        beforeTint = ThemePalette.straightRgba(previousHex);
        afterTint = ThemePalette.straightRgba(nextHex);
        opacity = Math.clamp(alpha, 0.0f, 1.0f);
    }

    /**
     * Berechnet die Geisterposen eines Ziels.
     *
     * @param timeline Zeitleiste
     * @param target   Zielobjekt
     * @param now      Abspielposition in Sekunden
     * @return Geister, fernste Vorgänger zuerst; leer, falls deaktiviert
     */
    public List<Ghost> ghosts(SceneTimeline timeline, String target, double now) {
        if (!enabled) {
            return List.of();
        }
        TreeSet<Double> times = new TreeSet<>();
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.property() != null && track.target().equals(target)) {
                track.keys().forEach(key -> times.add(key.time()));
            }
        }
        List<Double> previous = new ArrayList<>(times.headSet(now - EPSILON));
        List<Double> next = new ArrayList<>(times.tailSet(now + EPSILON));
        SceneTimelineEvaluator evaluator = new SceneTimelineEvaluator(timeline);
        List<Ghost> ghosts = new ArrayList<>();
        for (int i = before; i >= 1; i--) {
            int index = previous.size() - 1 - (i - 1) * stride;
            if (index >= 0) {
                ghosts.add(ghost(evaluator, target, previous.get(index), -i, beforeTint));
            }
        }
        for (int i = 1; i <= after; i++) {
            int index = (i - 1) * stride;
            if (index < next.size()) {
                ghosts.add(ghost(evaluator, target, next.get(index), i, afterTint));
            }
        }
        return ghosts;
    }

    private Ghost ghost(SceneTimelineEvaluator evaluator, String target, double time, int offset, float[] tint) {
        Transform2D pose = new Transform2D();
        evaluator.apply(target, time, pose);
        float alpha = opacity / Math.abs(offset);
        return new Ghost(time, offset, pose, new float[]{tint[0], tint[1], tint[2], alpha});
    }

    /**
     * Liefert eine rechteckige Silhouette der angegebenen Größe an der Pose.
     *
     * @param width  Breite in logischen Pixeln
     * @param height Höhe in logischen Pixeln
     * @return Zeichner
     */
    public static Silhouette box(float width, float height) {
        return (pipeline, ghost) -> pipeline.drawRect(ghost.pose().getXpos(), ghost.pose().getYpos(),
                width * ghost.pose().getZoom(), height * ghost.pose().getZoom(), ghost.rgba());
    }

    /**
     * Zeichnet die Geister in eine eigene, zuvor geleerte Ebene und stellt die vorige Bindung wieder her.
     *
     * @param pipeline   initialisierte Pipeline, deren Frame abgeschlossen ist
     * @param layer      Geister-Ebene, niemals der Spiel-Framebuffer
     * @param ghosts     Posen
     * @param silhouette Zeichner
     */
    public void renderLayer(RenderPipeline2D pipeline, Framebuffer layer, List<Ghost> ghosts, Silhouette silhouette) {
        RenderPipeline2D.flushPendingQuads();
        if (Objects.requireNonNull(layer, "layer") == pipeline.getOffscreenFramebuffer()) {
            throw new IllegalArgumentException("Geister gehören nicht in den Spiel-Framebuffer");
        }
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        layer.bind();
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        ghosts.forEach(ghost -> silhouette.paint(pipeline, ghost));
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
    }

    /**
     * Blendet die Geister-Ebene über das fertige Bild im Fenster-Framebuffer von Window B.
     *
     * @param pipeline Pipeline nach {@code endFrame()}
     * @param layer    gefüllte Geister-Ebene
     */
    public void composite(RenderPipeline2D pipeline, Framebuffer layer) {
        RenderPipeline2D.flushPendingQuads();
        Rect2f view = pipeline.getLastLetterboxViewport();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL11.glViewport((int) view.x(), (int) view.y(), (int) view.width(), (int) view.height());
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        pipeline.drawTexturedQuad(layer.getTextureId(), 0.0f, 0.0f, layer.getWidth(), layer.getHeight(),
                new Rect2f(0.0f, 1.0f, 1.0f, -1.0f), 1.0f);
    }
}
