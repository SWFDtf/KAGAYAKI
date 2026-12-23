package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Bis zu vier unabhängige Kameras (Split-Screen, Überwachungskamera, Kristallkugel) in einem
 * {@link FrameGraph3D}-Frame: gemeinsames Farb-/Tiefenziel mit Viewports und ein einmal gerenderter
 * Schattenatlas, sodass der Texturspeicher nicht mit der Kamerazahl wächst ({@code #1736}).
 */
public final class MultiViewRenderer implements AutoCloseable {

    /** Höchstzahl Ansichten. */
    public static final int MAX_VIEWS = 4;

    /**
     * Bereich im gemeinsamen Ziel.
     *
     * @param x links
     * @param y unten
     * @param width Breite
     * @param height Höhe
     */
    public record Viewport(int x, int y, int width, int height) {
    }

    private final int width;
    private final int height;
    private final int shadowSize;
    private final int color;
    private final int depth;
    private final int shadowAtlas;
    private final int sceneFbo = GL30.glGenFramebuffers();
    private final int shadowFbo = GL30.glGenFramebuffers();

    /**
     * Legt die Ziele einmalig an.
     *
     * @param width Breite
     * @param height Höhe
     * @param shadowSize Kantenlänge des Schattenatlas
     */
    public MultiViewRenderer(int width, int height, int shadowSize) {
        this.width = width;
        this.height = height;
        this.shadowSize = shadowSize;
        color = texture(GL11.GL_RGBA8, width, height, GL11.GL_RGBA);
        depth = texture(GL30.GL_DEPTH_COMPONENT32F, width, height, GL11.GL_DEPTH_COMPONENT);
        shadowAtlas = texture(GL30.GL_DEPTH_COMPONENT32F, shadowSize, shadowSize, GL11.GL_DEPTH_COMPONENT);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, sceneFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color, 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depth, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, shadowFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, shadowAtlas, 0);
        GL11.glDrawBuffer(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    private static int texture(int internal, int w, int h, int format) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, w, h, 0, format,
                format == GL11.GL_DEPTH_COMPONENT ? GL11.GL_FLOAT : GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        return id;
    }

    /**
     * Bildschirmaufteilung: 1 voll, 2 nebeneinander, 3 bis 4 in Quadranten.
     *
     * @param views Zahl der Ansichten
     * @param width Zielbreite
     * @param height Zielhöhe
     * @return Viewports
     */
    public static List<Viewport> layout(int views, int width, int height) {
        if (views < 1 || views > MAX_VIEWS) {
            throw new IllegalArgumentException("1 bis " + MAX_VIEWS + " Ansichten");
        }
        int columns = views == 1 ? 1 : 2;
        int rows = views <= 2 ? 1 : 2;
        List<Viewport> out = new ArrayList<>();
        for (int i = 0; i < views; i++) {
            out.add(new Viewport(i % columns * (width / columns), (rows - 1 - i / columns) * (height / rows),
                    width / columns, height / rows));
        }
        return out;
    }

    /**
     * Rendert einen Frame.
     *
     * @param cameras 1 bis 4 Kameras
     * @param shadowPass zeichnet in den gebundenen Schattenatlas (genau einmal je Frame)
     * @param viewPass zeichnet eine Kamera in ihren Viewport
     * @param <C> Kameratyp
     * @return Namen der ausgeführten Pässe in Reihenfolge
     */
    public <C> List<String> render(List<C> cameras, Runnable shadowPass, BiConsumer<C, Viewport> viewPass) {
        List<Viewport> ports = layout(cameras.size(), width, height);
        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle shadow = graph.importTarget("shadowAtlas", shadowSize, shadowSize,
                GpuTextureFormat.DEPTH32F);
        graph.addPass("shadow", FrameGraph3D.PassKind.SHADOW, context -> {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, shadowFbo);
            GL11.glViewport(0, 0, shadowSize, shadowSize);
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            shadowPass.run();
        }).writes(shadow).sideEffect();
        for (int i = 0; i < cameras.size(); i++) {
            C camera = cameras.get(i);
            Viewport port = ports.get(i);
            // Jede Ansicht ist im Graphen ein eigener Ausschnitt derselben physischen Textur.
            FrameGraph2D.ResourceHandle region = graph.importTarget("sceneColor.view" + i, port.width(),
                    port.height(), GpuTextureFormat.RGBA8);
            graph.addPass("view" + i, FrameGraph3D.PassKind.FORWARD_PLUS, context -> {
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, sceneFbo);
                GL11.glViewport(port.x(), port.y(), port.width(), port.height());
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
                GL11.glScissor(port.x(), port.y(), port.width(), port.height());
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                viewPass.accept(camera, port);
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }).reads(shadow, GpuTextureFormat.DEPTH32F).writes(region).sideEffect();
        }
        FrameGraph3D.Compiled compiled = graph.compile(Set.of(GpuTextureFormat.values()));
        compiled.execute();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        return compiled.passOrder();
    }

    /** {@return gemeinsame Farbtextur} */
    public int colorTexture() {
        return color;
    }

    /** {@return gemeinsamer Schattenatlas} */
    public int shadowAtlas() {
        return shadowAtlas;
    }

    /** {@return Framebuffer mit allen Ansichten} */
    public int framebuffer() {
        return sceneFbo;
    }

    /** {@return belegter Texturspeicher in Bytes (4 Byte je Texel)} */
    public long textureBytes() {
        return 4L * (2L * width * height + (long) shadowSize * shadowSize);
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(sceneFbo);
        GL30.glDeleteFramebuffers(shadowFbo);
        GL11.glDeleteTextures(new int[] {color, depth, shadowAtlas});
    }
}
