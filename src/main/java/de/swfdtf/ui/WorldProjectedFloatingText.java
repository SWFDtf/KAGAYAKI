package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Schwebetexte an 3D-/2D-Weltpositionen ({@code #1873}), per JOML-ViewProjection in die Widget-Fläche projiziert
 * und an den Rand geklemmt. Punkte hinter der Kamera ({@code w <= 0}) werden je nach {@link Behind} verworfen oder
 * an den unteren Rand gepinnt. 2D-Welten übergeben eine orthografische Matrix und {@code z = 0}.
 */
public final class WorldProjectedFloatingText extends UiNode {

    /** Verhalten für Punkte hinter der Kamera. */
    public enum Behind {
        /** Nicht zeigen. */
        DISCARD,
        /** An den unteren Rand pinnen. */
        PIN_BOTTOM
    }

    /**
     * Ergebnis einer Projektion.
     *
     * @param x       Bildschirm-x
     * @param y       Bildschirm-y
     * @param clamped an den Rand geklemmt
     * @param behind  hinter der Kamera
     */
    public record Projected(float x, float y, boolean clamped, boolean behind) {
    }

    private static final class Floating {
        private float x;
        private float y;
        private float z;
        private String text;
        private String colorHex;
        private Behind behind;
        private double remaining;
        private double lifetime;
        private float rise;
    }

    private static final float MARGIN = 24.0f;

    private final Matrix4f viewProjection = new Matrix4f();
    private final List<Floating> texts = new ArrayList<>();

    /** Erzeugt das Widget ohne Inhalt. */
    public WorldProjectedFloatingText() {
    }

    /**
     * Übernimmt die aktuelle Kamera.
     *
     * @param matrix Projektion mal View
     */
    public void setViewProjection(Matrix4f matrix) {
        viewProjection.set(Objects.requireNonNull(matrix, "matrix"));
    }

    /**
     * Fügt einen Text hinzu.
     *
     * @param worldX   Welt-x
     * @param worldY   Welt-y
     * @param worldZ   Welt-z
     * @param text     Zahl, Pin oder Hinweis
     * @param colorHex Farbe
     * @param seconds  Lebensdauer
     * @param rise     Aufstieg in Pixeln über die Lebensdauer
     * @param behind   Verhalten hinter der Kamera
     */
    public void add(float worldX, float worldY, float worldZ, String text, String colorHex, double seconds,
                    float rise, Behind behind) {
        Floating f = new Floating();
        f.x = worldX;
        f.y = worldY;
        f.z = worldZ;
        f.text = text;
        f.colorHex = colorHex;
        f.remaining = seconds;
        f.lifetime = seconds;
        f.rise = rise;
        f.behind = behind;
        texts.add(f);
    }

    /**
     * Anzahl lebender Texte.
     *
     * @return Anzahl
     */
    public int size() {
        return texts.size();
    }

    /**
     * Projiziert einen Weltpunkt in die Widget-Fläche.
     *
     * @param worldX Welt-x
     * @param worldY Welt-y
     * @param worldZ Welt-z
     * @param behind Verhalten hinter der Kamera
     * @return Position oder leer, wenn verworfen
     */
    public Optional<Projected> project(float worldX, float worldY, float worldZ, Behind behind) {
        Vector4f clip = viewProjection.transform(new Vector4f(worldX, worldY, worldZ, 1.0f));
        Rect2f b = getBounds();
        float minX = b.x() + MARGIN;
        float maxX = b.x() + b.width() - MARGIN;
        float minY = b.y() + MARGIN;
        float maxY = b.y() + b.height() - MARGIN;
        if (!(clip.w > 1.0e-6f)) {
            if (behind == Behind.DISCARD) {
                return Optional.empty();
            }
            // Nicht durch w teilen (spiegelt): das Vorzeichen von clip.x gibt die Seite an.
            float side = Math.clamp(clip.x, -1.0f, 1.0f);
            float x = Math.clamp(b.x() + b.width() * 0.5f * (1.0f + side), minX, maxX);
            return Optional.of(new Projected(x, maxY, true, true));
        }
        float x = b.x() + (clip.x / clip.w + 1.0f) * 0.5f * b.width();
        float y = b.y() + (1.0f - clip.y / clip.w) * 0.5f * b.height();
        float cx = Math.clamp(x, minX, maxX);
        float cy = Math.clamp(y, minY, maxY);
        return Optional.of(new Projected(cx, cy, cx != x || cy != y, false));
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        texts.removeIf(f -> (f.remaining -= dt) <= 0.0);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        for (Floating f : texts) {
            double age = 1.0 - f.remaining / f.lifetime;
            project(f.x, f.y, f.z, f.behind).ifPresent(p -> HudPaint.text(pipeline, fontManager, textureManager,
                    elapsedSeconds, f.text, new Rect2f(p.x() - MARGIN, p.y() - 12 - (float) (f.rise * age), 240, 28),
                    20, f.colorHex, getAlpha() * (float) Math.min(1.0, f.remaining * 3.0)));
        }
    }
}
