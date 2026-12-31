package de.swfdtf.ui;

import de.swfdtf.audio.AmbisonicDecoder;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

/**
 * Azimut-Regler im Audio-Inspector ({@code #2177}): Ziehen dreht den virtuellen Kopf des laufenden Decoders.
 */
public final class HeadRotationKnob extends UiNode {

    private final AmbisonicDecoder decoder;
    private double azimuth;
    private boolean dragging;

    /**
     * Erzeugt den Regler.
     *
     * @param decoder laufender Ambisonics-Decoder
     */
    public HeadRotationKnob(AmbisonicDecoder decoder) {
        this.decoder = decoder;
        setPreferredSize(96.0f, 96.0f);
    }

    /**
     * Blickrichtung.
     *
     * @return Grad nach links, {@code -180..180}
     */
    public double azimuthDegrees() {
        return azimuth;
    }

    private void turn(float lx, float ly) {
        Rect2f b = getBounds();
        azimuth = Math.toDegrees(Math.atan2(b.x() + b.width() / 2 - lx, b.y() + b.height() / 2 - ly));
        decoder.setHeadRotation(Math.toRadians(azimuth), 0, 0);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        dragging = true;
        turn(lx, ly);
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging) {
            turn(lx, ly);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragging;
        dragging = false;
        return was;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        float cx = b.x() + b.width() / 2;
        float cy = b.y() + b.height() / 2;
        float radius = Math.min(b.width(), b.height()) / 2;
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#21262d", alpha);
        for (int i = 2; i <= 8; i++) {
            float x = cx - (float) Math.sin(Math.toRadians(azimuth)) * radius * i / 9;
            float y = cy - (float) Math.cos(Math.toRadians(azimuth)) * radius * i / 9;
            UiRenderSupport.drawRect(pipeline, x - 2, y - 2, 4, 4, "#58a6ff", alpha);
        }
    }
}
