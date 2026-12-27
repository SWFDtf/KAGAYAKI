package de.swfdtf.ui;

import com.google.gson.GsonBuilder;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.state.SaveManager;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Fehlerbericht im Spiel ({@code #1986}): Bildschirmfoto mit Schwärzungs-Pinsel, Kommentar, aktuelle Dialogzeile und
 * Spielzustand als ZIP im Speicherordner. Es wird nichts verschickt.
 */
public final class InGameBugReportModal extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "bug_report";

    /** Radius des Pinsels in Bildpixeln. */
    public static final int BRUSH_RADIUS = 24;

    private static final Rect2f PREVIEW = new Rect2f(120.0f, 120.0f, 1200.0f, 675.0f);

    private final ScreenManager screens;
    private final Path directory;
    private final TextInput comment = new TextInput("", null);
    private final TextWidget status = UiMediaSupport.createMutedText("", 18.0f);
    private int width;
    private int height;
    private byte[] pixels;
    private String line = "";
    private Map<String, Object> state = Map.of();
    private Texture texture;
    private boolean textureStale;

    /**
     * Erzeugt das Modal.
     *
     * @param screens   Screen-Stapel
     * @param directory Zielordner der Berichte
     */
    public InGameBugReportModal(ScreenManager screens, Path directory) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.directory = Objects.requireNonNull(directory, "directory");
        comment.setMultiline(true);
        comment.setMaxLength(2000);
        comment.setPlaceholder("Was ist passiert?");
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(UiMediaSupport.createTitleText("Fehlerbericht: Privates mit der Maus schwärzen", 30.0f),
                120.0f, 60.0f, 1200.0f, 44.0f);
        root.addChildAt(new Preview(), PREVIEW.x(), PREVIEW.y(), PREVIEW.width(), PREVIEW.height());
        root.addChildAt(comment, 1360.0f, 120.0f, 440.0f, 400.0f);
        TextButton save = UiMediaSupport.createActionButton("Bericht speichern", 260.0f, 48.0f, this::saveReport);
        save.setId("bug-save");
        root.addChildAt(save, 1360.0f, 540.0f, 260.0f, 48.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Schließen", 160.0f, 48.0f,
                () -> screens.hideScreen(SCREEN_NAME)), 1640.0f, 540.0f, 160.0f, 48.0f);
        root.addChildAt(status, 120.0f, 820.0f, 1600.0f, 30.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    /**
     * Öffnet das Modal mit dem Stand im Moment des Aufrufs.
     *
     * @param shotWidth    Breite des Bildschirmfotos
     * @param shotHeight   Höhe
     * @param rgba         Pixel, oberste Zeile zuerst
     * @param dialogueLine aktuelle Dialogzeile
     * @param variables    Spielzustand
     */
    public void open(int shotWidth, int shotHeight, byte[] rgba, String dialogueLine, Map<String, ?> variables) {
        if (rgba.length != shotWidth * shotHeight * 4) {
            throw new IllegalArgumentException("rgba does not match " + shotWidth + "x" + shotHeight);
        }
        width = shotWidth;
        height = shotHeight;
        pixels = rgba.clone();
        textureStale = true;
        line = Objects.requireNonNull(dialogueLine, "dialogueLine");
        Map<String, Object> copy = new LinkedHashMap<>();
        variables.forEach((key, value) -> copy.put(key, plain(value)));
        state = copy;
        comment.setText("");
        status.setText("");
        screens.showScreen(this);
    }

    /**
     * Kommentarfeld.
     *
     * @return Feld
     */
    public TextInput comment() {
        return comment;
    }

    /**
     * Schwärzt entlang einer Strecke in Bildkoordinaten.
     *
     * @param from Anfang
     * @param to   Ende
     */
    public void redact(Vec2f from, Vec2f to) {
        int steps = Math.max(1, (int) (Math.hypot(to.x() - from.x(), to.y() - from.y()) / (BRUSH_RADIUS / 2.0)));
        for (int step = 0; step <= steps; step++) {
            float t = step / (float) steps;
            int cx = Math.round(from.x() + (to.x() - from.x()) * t);
            int cy = Math.round(from.y() + (to.y() - from.y()) * t);
            for (int y = Math.max(0, cy - BRUSH_RADIUS); y <= Math.min(height - 1, cy + BRUSH_RADIUS); y++) {
                for (int x = Math.max(0, cx - BRUSH_RADIUS); x <= Math.min(width - 1, cx + BRUSH_RADIUS); x++) {
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= BRUSH_RADIUS * BRUSH_RADIUS) {
                        int at = (y * width + x) * 4;
                        pixels[at] = 0;
                        pixels[at + 1] = 0;
                        pixels[at + 2] = 0;
                        pixels[at + 3] = (byte) 255;
                    }
                }
            }
        }
        textureStale = true;
    }

    /**
     * Schreibt den Bericht.
     *
     * @return ZIP-Datei
     * @throws UncheckedIOException wenn er nicht geschrieben werden kann
     */
    public Path saveReport() {
        try {
            Files.createDirectories(directory);
            int number = 1;
            while (Files.exists(directory.resolve("report_" + number + ".zip"))) {
                number++;
            }
            Path file = directory.resolve("report_" + number + ".zip");
            byte[] opaque = pixels.clone();
            for (int i = 3; i < opaque.length; i += 4) {
                opaque[i] = (byte) 255;
            }
            Map<String, Object> report = new LinkedHashMap<>();
            report.put("dialogue", line);
            report.put("comment", comment.getText());
            try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
                GsonBuilder json = new GsonBuilder().setPrettyPrinting().serializeNulls()
                        .serializeSpecialFloatingPointValues();
                entry(zip, "report.json", json.create().toJson(report).getBytes(StandardCharsets.UTF_8));
                entry(zip, "state.json", json.create().toJson(state).getBytes(StandardCharsets.UTF_8));
                entry(zip, "screenshot.png", SaveManager.encodeRgbaToPng(width, height, opaque));
            }
            status.setText("Gespeichert: " + file.getFileName());
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void onHide() {
        if (texture != null) {
            texture.dispose();
            texture = null;
            textureStale = true;
        }
    }

    private static void entry(ZipOutputStream zip, String name, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content);
        zip.closeEntry();
    }

    // Nur JSON-taugliche Werte; alles andere als Text.
    private static Object plain(Object value) {
        if (value == null || value instanceof Number || value instanceof Boolean || value instanceof String) {
            return value;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            map.forEach((k, v) -> out.put(String.valueOf(k), plain(v)));
            return out;
        }
        if (value instanceof Iterable<?> items) {
            List<Object> out = new ArrayList<>();
            items.forEach(item -> out.add(plain(item)));
            return out;
        }
        return String.valueOf(value);
    }

    private final class Preview extends UiNode {
        private Vec2f last;

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button != 0 || !getBounds().contains(lx, ly)) {
                return false;
            }
            last = image(lx, ly);
            redact(last, last);
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (last != null && inside) {
                Vec2f next = image(lx, ly);
                redact(last, next);
                last = next;
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            last = null;
            return false;
        }

        private Vec2f image(float lx, float ly) {
            Rect2f b = getBounds();
            return new Vec2f((lx - b.x()) / b.width() * width, (ly - b.y()) / b.height() * height);
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            if (pixels == null || !UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            if (textureStale) {
                if (texture != null) {
                    texture.dispose();
                }
                texture = Texture.createFromRgba(width, height, pixels, true, "bug_report");
                textureStale = false;
            }
            Rect2f b = getBounds();
            pipeline.drawTexturedQuad(texture.getTextureId(), b.x(), b.y(), b.width(), b.height());
        }
    }
}
