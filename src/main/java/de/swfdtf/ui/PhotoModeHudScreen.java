package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.PhotoModeController;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.TiltShiftDofPass;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.SaveManager;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Foto-Modus ({@code #1963}): Drittelregel-Gitter, Schärfentiefe, Farbfilter, Rahmen und Sticker. Der Schnappschuss
 * entsteht vor dem Zeichnen der Oberfläche und enthält deshalb nur die Szene, den gewählten Rahmen und die Sticker.
 * Schärfentiefe (waagerechtes Schärfeband) und Filter wirken auf die gespeicherte Datei, nicht auf die Vorschau.
 */
public final class PhotoModeHudScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "photo_mode";

    private static final int MAX_BLUR = 6;
    private static final float STICKER = 160.0f;

    /** Farbfilter. */
    public enum Filter {
        /** Unverändert. */
        NONE,
        /** Schwarzweiß. */
        MONO,
        /** Sepia. */
        SEPIA,
        /** Warm. */
        WARM;

        private ColorMatrix4f matrix() {
            return switch (this) {
                case NONE -> ColorMatrix4f.identity();
                case MONO -> ColorMatrix4f.saturation(0.0f);
                case SEPIA -> ColorMatrix4f.sepia();
                case WARM -> ColorMatrix4f.tint(1.08f, 1.0f, 0.86f);
            };
        }
    }

    /** Bildrahmen. */
    public enum Border {
        /** Keiner. */
        NONE,
        /** Weißes Passepartout. */
        PASSEPARTOUT,
        /** Kinobalken oben und unten. */
        CINEMA
    }

    private final PhotoModeController controller;
    private final ScreenManager screens;
    private final List<Rect2f> stickers = new ArrayList<>();
    private final UiNode decoration = new Decoration();
    private final Slider depth;
    private final TextButton filterButton;
    private final TextButton borderButton;
    private String stickerText = "KAGAYAKI";
    private Filter filter = Filter.NONE;
    private Border border = Border.NONE;
    private boolean grid = true;
    private boolean captureRequested;

    /**
     * Erzeugt den Foto-Modus.
     *
     * @param controller Zustand des Foto-Modus (Blende, Aktivität)
     * @param screens    Screen-Stapel
     */
    public PhotoModeHudScreen(PhotoModeController controller, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.controller = Objects.requireNonNull(controller, "controller");
        this.screens = Objects.requireNonNull(screens, "screens");
        keepUnscaled();
        controller.setFStop(PhotoModeController.MAX_F_STOP);

        Fixed root = new Fixed() {
            @Override
            protected boolean onMouseDown(float lx, float ly, int button) {
                if (button == 0) {
                    addSticker(lx, ly);
                }
                return true;
            }
        };
        root.addChildAt(decoration, 0.0f, 0.0f, 1920.0f, 1080.0f);
        root.addChildAt(new Grid3(), 0.0f, 0.0f, 1920.0f, 1080.0f);
        HBox bar = new HBox();
        bar.setSpacing(10.0f);
        this.depth = new Slider(0.0f, 0.0f, 1.0f, value -> controller.setFStop(PhotoModeController.MAX_F_STOP
                - value * (PhotoModeController.MAX_F_STOP - PhotoModeController.MIN_F_STOP)));
        depth.setPreferredSize(260.0f, 40.0f);
        depth.setTooltipText("Schärfentiefe");
        this.filterButton = UiMediaSupport.createActionButton("", 190.0f, 40.0f,
                () -> setFilter(Filter.values()[(filter.ordinal() + 1) % Filter.values().length]));
        this.borderButton = UiMediaSupport.createActionButton("", 260.0f, 40.0f,
                () -> setBorder(Border.values()[(border.ordinal() + 1) % Border.values().length]));
        bar.addChild(depth);
        bar.addChild(filterButton);
        bar.addChild(borderButton);
        bar.addChild(UiMediaSupport.createActionButton("Gitter", 120.0f, 40.0f, () -> grid = !grid));
        bar.addChild(UiMediaSupport.createActionButton("Sticker weg", 160.0f, 40.0f, stickers::clear));
        bar.addChild(UiMediaSupport.createActionButton("Aufnehmen", 160.0f, 40.0f, this::requestCapture));
        bar.addChild(UiMediaSupport.createActionButton("Zurück", 120.0f, 40.0f,
                () -> screens.hideScreen(SCREEN_NAME)));
        root.addChildAt(bar, 120.0f, 1000.0f, 1700.0f, 40.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_ENTER, this::requestCapture);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setFilter(Filter.NONE);
        setBorder(Border.NONE);
        setVisible(false);
    }

    @Override
    public void onShow() {
        controller.enter();
    }

    @Override
    public void onHide() {
        controller.exit();
        captureRequested = false;
    }

    /**
     * Wählt den Farbfilter.
     *
     * @param value Filter
     */
    public void setFilter(Filter value) {
        this.filter = Objects.requireNonNull(value, "filter");
        filterButton.setText("Filter: " + value);
    }

    /**
     * Wählt den Rahmen.
     *
     * @param value Rahmen
     */
    public void setBorder(Border value) {
        this.border = Objects.requireNonNull(value, "border");
        borderButton.setText("Rahmen: " + value);
    }

    /**
     * Beschriftung der Logo-Sticker.
     *
     * @param text Text
     */
    public void setStickerText(String text) {
        this.stickerText = Objects.requireNonNull(text, "text");
    }

    /**
     * Stempelt einen Logo-Sticker.
     *
     * @param x Mitte, Canvas-X
     * @param y Mitte, Canvas-Y
     */
    public void addSticker(float x, float y) {
        stickers.add(new Rect2f(x - STICKER / 2.0f, y - STICKER / 4.0f, STICKER, STICKER / 2.0f));
    }

    /** Bestellt einen Schnappschuss; er entsteht im nächsten {@link #captureIfRequested}. */
    public void requestCapture() {
        captureRequested = true;
    }

    /**
     * Im Render-Schritt nach der Szene und vor der Oberfläche aufzurufen.
     *
     * @param pipeline  Pipeline mit der fertigen Szene
     * @param fonts     Schriften
     * @param textures  Texturen
     * @param directory Zielordner
     * @return geschriebene Datei oder {@code null}, wenn nichts bestellt war
     * @throws IOException wenn die Datei nicht geschrieben werden kann
     */
    public Path captureIfRequested(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                   Path directory) throws IOException {
        if (!captureRequested) {
            return null;
        }
        captureRequested = false;
        int width = pipeline.getOffscreenFramebuffer().getWidth();
        int height = pipeline.getOffscreenFramebuffer().getHeight();
        byte[] scene = pipeline.getOffscreenFramebuffer().readPixelsRgba();
        decoration.render(pipeline, fonts, textures, 0.0);
        byte[] shot = pipeline.getOffscreenFramebuffer().readPixelsRgba();
        byte[] developed = develop(scene, width, height);
        for (int i = 0; i < shot.length; i += 4) {
            // Wo Rahmen und Sticker nichts geändert haben, steht die entwickelte Szene.
            if (shot[i] == scene[i] && shot[i + 1] == scene[i + 1] && shot[i + 2] == scene[i + 2]) {
                System.arraycopy(developed, i, shot, i, 3);
            }
            shot[i + 3] = (byte) 255;
        }
        Files.createDirectories(directory);
        int number = 1;
        while (Files.exists(directory.resolve("photo_" + number + ".png"))) {
            number++;
        }
        Path file = directory.resolve("photo_" + number + ".png");
        Files.write(file, SaveManager.encodeRgbaToPng(width, height, shot));
        return file;
    }

    // Schärfentiefe und Farbfilter auf den Szenenpixeln.
    private byte[] develop(byte[] rgba, int width, int height) {
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = 0xFF000000 | (rgba[i * 4] & 255) << 16 | (rgba[i * 4 + 1] & 255) << 8 | rgba[i * 4 + 2] & 255;
        }
        double open = (PhotoModeController.MAX_F_STOP - controller.fStop())
                / (PhotoModeController.MAX_F_STOP - PhotoModeController.MIN_F_STOP);
        int radius = (int) Math.round(open * MAX_BLUR);
        if (radius > 0) {
            pixels = new TiltShiftDofPass(width, height, radius).apply(pixels);
        }
        float[] m = filter.matrix().toFloatArray();
        byte[] out = rgba.clone();
        for (int i = 0; i < pixels.length; i++) {
            float r = (pixels[i] >> 16 & 255) / 255.0f;
            float g = (pixels[i] >> 8 & 255) / 255.0f;
            float b = (pixels[i] & 255) / 255.0f;
            for (int c = 0; c < 3; c++) {
                out[i * 4 + c] = (byte) Math.round(Math.clamp(m[c] * r + m[4 + c] * g + m[8 + c] * b + m[12 + c],
                        0.0f, 1.0f) * 255.0f);
            }
        }
        return out;
    }

    private final class Decoration extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            Rect2f b = getBounds();
            if (border == Border.PASSEPARTOUT) {
                float t = 40.0f;
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.y(), b.width(), t), "#ffffff", 1.0f);
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.bottom() - t, b.width(), t), "#ffffff", 1.0f);
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.y() + t, t, b.height() - 2 * t), "#ffffff", 1.0f);
                OverlayPaint.fill(pipeline, new Rect2f(b.right() - t, b.y() + t, t, b.height() - 2 * t),
                        "#ffffff", 1.0f);
            } else if (border == Border.CINEMA) {
                float t = b.height() * 0.11f;
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.y(), b.width(), t), "#000000", 1.0f);
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.bottom() - t, b.width(), t), "#000000", 1.0f);
            }
            for (Rect2f sticker : stickers) {
                OverlayPaint.fill(pipeline, sticker, ThemePalette.ACCENT_IDLE, 1.0f);
                HudPaint.text(pipeline, fonts, textures, elapsed, stickerText, new Rect2f(sticker.x() + 10.0f,
                        sticker.y() + 24.0f, sticker.width() - 20.0f, 32.0f), 26.0f, "#ffffff", 1.0f);
            }
        }
    }

    private final class Grid3 extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            if (!grid) {
                return;
            }
            Rect2f b = getBounds();
            double[] lines = PhotoModeController.thirdsGrid((int) b.width(), (int) b.height());
            for (int i = 0; i < 2; i++) {
                OverlayPaint.fill(pipeline, new Rect2f(b.x() + (float) lines[i], b.y(), 1.0f, b.height()),
                        "#ffffff", 0.6f);
                OverlayPaint.fill(pipeline, new Rect2f(b.x(), b.y() + (float) lines[2 + i], b.width(), 1.0f),
                        "#ffffff", 0.6f);
            }
        }
    }
}
