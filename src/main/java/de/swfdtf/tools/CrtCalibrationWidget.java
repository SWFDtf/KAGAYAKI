package de.swfdtf.tools;

import de.swfdtf.graphics.CrtFilterPass;
import de.swfdtf.graphics.CrtFilterPass.Mask;
import de.swfdtf.graphics.CrtFilterPass.Settings;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Slider;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Interaktive Kalibrierung des CRT-Filters mit Testbild ({@code #1542}): Phosphor-Layout, Scanline-Härte,
 * Konvergenz, Halation und Wölbung; Export als {@code .vjava}-Preset mit den exakten Uniform-Werten.
 *
 * <p>Die Vorschau ist ein vergrößerter Ausschnitt aus der CPU-Referenz von {@link CrtFilterPass}. Das Widget ist noch
 * nicht in das {@code StudioWindowController}-Layout eingehängt.</p>
 */
public final class CrtCalibrationWidget extends UiNode {

    /** Breite der Vorschau in Testbild-Ausgabepixeln. */
    public static final int PREVIEW_WIDTH = 96;
    /** Höhe der Vorschau in Testbild-Ausgabepixeln. */
    public static final int PREVIEW_HEIGHT = 54;

    private static final int PATTERN_WIDTH = 24;
    private static final int PATTERN_HEIGHT = 14;
    private static final float ROW = 36.0f;
    private static final float CONTROL_WIDTH = 320.0f;

    private final List<Slider> sliders = new ArrayList<>();
    private final List<TextWidget> labels = new ArrayList<>();
    private final TextButton maskButton;
    private Mask mask;
    private float[] preview;
    private Settings previewSettings;

    /** Erzeugt das Widget mit den Standardeinstellungen. */
    public CrtCalibrationWidget() {
        Settings d = Settings.defaults();
        mask = d.mask();
        maskButton = new TextButton("Maske: " + mask, this::cycleMask);
        addChild(maskButton);
        slider("Maskenstärke", d.maskStrength(), 0.0f, 1.0f);
        slider("Triaden", d.triadsAcross(), 80.0f, 1280.0f);
        slider("Scanline-Härte", d.scanlineStrength(), 0.0f, 1.0f);
        slider("Konvergenz", d.convergence(), 0.0f, 2.0f);
        slider("Halation", d.halation(), 0.0f, 1.0f);
        slider("Halation-Radius", d.halationRadius(), 0.0f, 8.0f);
        slider("Wölbung", d.curvature(), 0.0f, 0.3f);
    }

    private void slider(String name, float value, float min, float max) {
        TextWidget label = new TextWidget(name);
        label.setFontSize(14.0f);
        Slider slider = new Slider(value, min, max, null);
        labels.add(label);
        sliders.add(slider);
        addChild(label);
        addChild(slider);
    }

    private void cycleMask() {
        mask = Mask.values()[(mask.ordinal() + 1) % Mask.values().length];
        maskButton.setText("Maske: " + mask);
    }

    /**
     * Liefert die Regler in der Reihenfolge der {@link Settings}-Komponenten ab {@code maskStrength}.
     *
     * @return Regler
     */
    public List<Slider> sliders() {
        return List.copyOf(sliders);
    }

    /**
     * Liefert den Maskenknopf.
     *
     * @return Knopf
     */
    public TextButton maskButton() {
        return maskButton;
    }

    /**
     * Liefert die eingestellten Werte.
     *
     * @return Einstellungen
     */
    public Settings settings() {
        return new Settings(mask, sliders.get(0).getValue(), sliders.get(1).getValue(), sliders.get(2).getValue(),
                sliders.get(3).getValue(), sliders.get(4).getValue(), sliders.get(5).getValue(),
                sliders.get(6).getValue());
    }

    /**
     * Testbild: Graukeil, Primärfarbbalken und weißes Gitter.
     *
     * @param width  Breite
     * @param height Höhe
     * @return Bild, {@code 3·w·h}
     */
    public static float[] testPattern(int width, int height) {
        float[] rgb = new float[width * height * 3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int bar = x * 6 / width;
                for (int c = 0; c < 3; c++) {
                    float v;
                    if (x % 8 == 0 || y % 8 == 0) {
                        v = 1.0f;
                    } else if (y < height / 2) {
                        v = (float) x / (width - 1);
                    } else {
                        v = bar % 3 == c ? 1.0f : 0.0f;
                    }
                    rgb[(y * width + x) * 3 + c] = v;
                }
            }
        }
        return rgb;
    }

    /**
     * Gefiltertes Testbild der Vorschau.
     *
     * @return {@code 3 ·} {@link #PREVIEW_WIDTH} {@code ·} {@link #PREVIEW_HEIGHT} Werte
     */
    public float[] preview() {
        Settings s = settings();
        if (!s.equals(previewSettings)) {
            previewSettings = s;
            Settings zoomed = new Settings(s.mask(), s.maskStrength(),
                    Math.max(1.0f, s.triadsAcross() * PREVIEW_WIDTH / 1920.0f), s.scanlineStrength(), s.convergence(),
                    s.halation(), s.halationRadius(), s.curvature());
            preview = CrtFilterPass.apply(testPattern(PATTERN_WIDTH, PATTERN_HEIGHT), PATTERN_WIDTH, PATTERN_HEIGHT,
                    PREVIEW_WIDTH, PREVIEW_HEIGHT, zoomed);
        }
        return preview.clone();
    }

    /**
     * Erzeugt das Preset; jeder Wert heißt wie sein Shader-Uniform.
     *
     * @return {@code .vjava}-Quelltext
     */
    public String toVJava() {
        Settings s = settings();
        return "# CRT-Preset\n"
                + "# Maske: " + s.mask() + "\n"
                + "define crt_uMask = " + s.mask().ordinal() + "\n"
                + define("uMaskStrength", s.maskStrength())
                + define("uTriadsAcross", s.triadsAcross())
                + define("uScan", s.scanlineStrength())
                + define("uConvergence", s.convergence())
                + define("uHalation", s.halation())
                + define("uHalationRadius", s.halationRadius())
                + define("uCurvature", s.curvature());
    }

    private static String define(String uniform, float value) {
        return "define crt_" + uniform + " = " + new BigDecimal(Float.toString(value)).toPlainString() + "\n";
    }

    /**
     * Schreibt das Preset.
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void export(Path file) throws IOException {
        Files.writeString(file, toVJava(), StandardCharsets.UTF_8);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        float x = area.right() - CONTROL_WIDTH;
        maskButton.layout(new Rect2f(x, area.y(), CONTROL_WIDTH, ROW - 4.0f));
        for (int i = 0; i < sliders.size(); i++) {
            float y = area.y() + ROW * (i + 1);
            labels.get(i).layout(new Rect2f(x, y, 130.0f, ROW - 4.0f));
            sliders.get(i).layout(new Rect2f(x + 134.0f, y, CONTROL_WIDTH - 134.0f, ROW - 8.0f));
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        Rect2f area = getContentBounds();
        float size = Math.min((area.width() - CONTROL_WIDTH - 12.0f) / PREVIEW_WIDTH, area.height() / PREVIEW_HEIGHT);
        float[] image = preview();
        for (int y = 0; size > 0.0f && y < PREVIEW_HEIGHT; y++) {
            for (int x = 0; x < PREVIEW_WIDTH; x++) {
                int o = (y * PREVIEW_WIDTH + x) * 3;
                pipeline.drawRect(area.x() + x * size, area.y() + y * size, size, size, Math.min(1.0f, image[o]),
                        Math.min(1.0f, image[o + 1]), Math.min(1.0f, image[o + 2]), 1.0f);
            }
        }
    }
}
