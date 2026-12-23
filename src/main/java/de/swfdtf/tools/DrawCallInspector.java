package de.swfdtf.tools;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Draw-Call-Inspektor eines Einzel-Frames ({@code #1321}): listet die Draw-Calls mit gebundenem Ziel und Zustand
 * und hebt den gewählten im Vorschau-Framebuffer hervor.
 *
 * <p>Die Nummern beginnen bei 1. Zur Hervorhebung wird der Frame neu eingereicht, abgedunkelt und genau die
 * Geometrie des gewählten Draws unter seinem Viewport und Scissor in Magenta darübergezeichnet.</p>
 */
public final class DrawCallInspector {

    /** Anteil, auf den der übrige Frame abgedunkelt wird. */
    public static final float DIM = 0.25f;

    private final RenderDevice device;
    private final RenderCommandBuffer frame;
    private final RenderTarget target;

    /**
     * Ein Draw-Call.
     *
     * @param number    Nummer ab 1
     * @param triangles Anzahl Dreiecke
     * @param blend     aktiver Mischmodus
     * @param viewport  aktiver Viewport oder {@code null}
     * @param scissor   aktiver Scissor oder {@code null}
     */
    public record Draw(int number, int triangles, RenderBlendMode blend, RenderCommandBuffer.Viewport viewport,
                       RenderCommandBuffer.Scissor scissor) {
    }

    /**
     * Erzeugt den Inspektor.
     *
     * @param device Backend
     * @param frame  aufgezeichnete Befehle des Frames
     * @param target Vorschau-Framebuffer
     */
    public DrawCallInspector(RenderDevice device, RenderCommandBuffer frame, RenderTarget target) {
        this.device = Objects.requireNonNull(device, "device");
        this.frame = Objects.requireNonNull(frame, "frame");
        this.target = Objects.requireNonNull(target, "target");
    }

    /**
     * Liefert die Draw-Calls in Reihenfolge.
     *
     * @return Liste
     */
    public List<Draw> draws() {
        List<Draw> out = new ArrayList<>();
        RenderBlendMode blend = RenderBlendMode.REPLACE;
        RenderCommandBuffer.Viewport viewport = null;
        RenderCommandBuffer.Scissor scissor = null;
        for (RenderCommandBuffer.Command command : frame.commands()) {
            if (command instanceof RenderCommandBuffer.Blend b) {
                blend = b.mode();
            } else if (command instanceof RenderCommandBuffer.Viewport v) {
                viewport = v;
            } else if (command instanceof RenderCommandBuffer.Scissor s) {
                scissor = s;
            } else if (command instanceof RenderCommandBuffer.DrawTriangles d) {
                out.add(new Draw(out.size() + 1, d.triangleCount(), blend, viewport, scissor));
            }
        }
        return out;
    }

    /**
     * Rendert den Frame unverändert in das Ziel.
     */
    public void renderFrame() {
        device.submit(frame, target);
    }

    /**
     * Hebt einen Draw-Call hervor.
     *
     * @param number Nummer ab 1
     * @throws IllegalArgumentException bei unbekannter Nummer
     */
    public void highlight(int number) {
        List<Draw> draws = draws();
        if (number < 1 || number > draws.size()) {
            throw new IllegalArgumentException("Unbekannter Draw-Call #" + number);
        }
        Draw draw = draws.get(number - 1);
        float[] vertices = frame.commands().stream()
                .filter(RenderCommandBuffer.DrawTriangles.class::isInstance)
                .map(RenderCommandBuffer.DrawTriangles.class::cast)
                .skip(number - 1L).findFirst().orElseThrow().vertices();
        for (int i = 0; i < vertices.length; i += RenderCommandBuffer.FLOATS_PER_VERTEX) {
            vertices[i + 2] = 1.0f;
            vertices[i + 3] = 0.0f;
            vertices[i + 4] = 1.0f;
            vertices[i + 5] = 1.0f;
        }
        renderFrame();
        RenderCommandBuffer overlay = new RenderCommandBuffer();
        overlay.viewport(0, 0, target.width(), target.height()).disableScissor()
                .blend(RenderBlendMode.PREMULTIPLIED_ALPHA).drawTriangles(fullScreen(1.0f - DIM));
        if (draw.viewport() != null) {
            overlay.viewport(draw.viewport().x(), draw.viewport().y(), draw.viewport().width(),
                    draw.viewport().height());
        }
        if (draw.scissor() != null && draw.scissor().enabled()) {
            overlay.scissor(draw.scissor().x(), draw.scissor().y(), draw.scissor().width(), draw.scissor().height());
        }
        overlay.blend(RenderBlendMode.REPLACE).drawTriangles(vertices);
        device.submit(overlay, target);
    }

    private static float[] fullScreen(float alpha) {
        float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
        float[] out = new float[corners.length * RenderCommandBuffer.FLOATS_PER_VERTEX];
        for (int i = 0; i < corners.length; i++) {
            int at = i * RenderCommandBuffer.FLOATS_PER_VERTEX;
            out[at] = corners[i][0];
            out[at + 1] = corners[i][1];
            out[at + 5] = alpha;
        }
        return out;
    }
}
