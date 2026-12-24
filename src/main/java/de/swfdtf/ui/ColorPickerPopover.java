package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Farbwähler mit Sättigungs-/Helligkeitsfeld, Farbton-Regler, Pipette, Hex-, RGBA- und OKLCH-Eingabe sowie
 * WCAG-Kontrast-Plakette ({@code #1898}). Einzige Wahrheit sind OKLCH und Alpha; Hex und RGBA werden daraus
 * abgeleitet. Eine Eingabe, die der angezeigten Farbe entspricht, ändert den OKLCH-Wert nicht.
 */
public final class ColorPickerPopover extends UiNode {

    private static final float FIELD = 200.0f;
    private static final float HUE_HEIGHT = 16.0f;
    private static final float ROW = 30.0f;
    private static final int CELLS = 20;
    private static final double ACHROMATIC = 1.0e-4;

    private final TextInput hexInput = new TextInput("", this::submitHex);
    private final TextInput rgbaInput = new TextInput("", this::submitRgba);
    private final TextInput oklchInput = new TextInput("", this::submitOklch);
    private final TextButton pipette;
    private OklchColor color = OklchColor.fromHex("#ff0000");
    private int alpha = 255;
    private String background = "#000000";

    /**
     * Erzeugt den Wähler.
     *
     * @param sampler liefert die Farbe unter der Pipette als {@code #rrggbb} oder {@code null}
     */
    public ColorPickerPopover(Supplier<String> sampler) {
        Objects.requireNonNull(sampler, "sampler");
        pipette = new TextButton("Pipette", () -> {
            String picked = sampler.get();
            if (picked != null) {
                setHex(picked);
            }
        });
        for (UiNode child : List.of(hexInput, rgbaInput, oklchInput, pipette)) {
            addChild(child);
        }
        refresh();
    }

    /**
     * Aktuelle Farbe.
     *
     * @return OKLCH-Wert
     */
    public OklchColor color() {
        return color;
    }

    /**
     * Setzt den OKLCH-Wert.
     *
     * @param value Farbe
     */
    public void setColor(OklchColor value) {
        color = Objects.requireNonNull(value, "value");
        refresh();
    }

    /**
     * Setzt die Deckkraft.
     *
     * @param value {@code 0..255}
     */
    public void setAlpha255(int value) {
        alpha = Math.clamp(value, 0, 255);
        refresh();
    }

    /**
     * Hex-Darstellung.
     *
     * @return {@code #rrggbb}, bei Transparenz {@code #rrggbbaa}
     */
    public String hex() {
        return alpha == 255 ? color.toHex() : color.toHex() + String.format(Locale.ROOT, "%02x", alpha);
    }

    /**
     * RGBA-Darstellung.
     *
     * @return vier Werte {@code 0..255}
     */
    public int[] rgba() {
        String rgb = color.toHex();
        return new int[] {Integer.parseInt(rgb, 1, 3, 16), Integer.parseInt(rgb, 3, 5, 16),
            Integer.parseInt(rgb, 5, 7, 16), alpha};
    }

    /**
     * Übernimmt eine Hex-Eingabe.
     *
     * @param value {@code #rrggbb} oder {@code #rrggbbaa}
     * @return {@code false} bei ungültiger Eingabe
     */
    public boolean setHex(String value) {
        if (value == null || !value.trim().matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            return false;
        }
        String v = value.trim().toLowerCase(Locale.ROOT);
        alpha = v.length() == 9 ? Integer.parseInt(v, 7, 9, 16) : 255;
        String rgb = v.substring(0, 7);
        if (!rgb.equals(color.toHex())) {
            OklchColor next = OklchColor.fromHex(rgb);
            color = next.chroma() < ACHROMATIC ? new OklchColor(next.lightness(), 0.0, color.hue()) : next;
        }
        refresh();
        return true;
    }

    /**
     * Übernimmt eine RGBA-Eingabe.
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Alpha, jeweils {@code 0..255}
     */
    public void setRgba(int r, int g, int b, int a) {
        setHex(String.format(Locale.ROOT, "#%02x%02x%02x%02x", Math.clamp(r, 0, 255), Math.clamp(g, 0, 255),
                Math.clamp(b, 0, 255), Math.clamp(a, 0, 255)));
    }

    /**
     * Setzt Sättigung und Helligkeit beim aktuellen HSB-Farbton.
     *
     * @param hueDegrees HSB-Farbton
     * @param saturation {@code [0, 1]}
     * @param brightness {@code [0, 1]}
     */
    public void setHsb(double hueDegrees, double saturation, double brightness) {
        setColor(OklchColor.fromHsb(hueDegrees, saturation, brightness));
    }

    /**
     * Aktuelle HSB-Werte der angezeigten Farbe.
     *
     * @return Farbton in Grad, Sättigung, Helligkeit
     */
    public double[] hsb() {
        int[] c = rgba();
        double max = Math.max(c[0], Math.max(c[1], c[2])) / 255.0;
        double min = Math.min(c[0], Math.min(c[1], c[2])) / 255.0;
        double d = max - min;
        double h = 0.0;
        if (d > 0.0) {
            if (max == c[0] / 255.0) {
                h = ((c[1] - c[2]) / 255.0 / d + 6.0) % 6.0;
            } else if (max == c[1] / 255.0) {
                h = (c[2] - c[0]) / 255.0 / d + 2.0;
            } else {
                h = (c[0] - c[1]) / 255.0 / d + 4.0;
            }
        }
        return new double[] {h * 60.0, max == 0.0 ? 0.0 : d / max, max};
    }

    /**
     * Setzt die Hintergrundfarbe der Kontrastprüfung.
     *
     * @param hex {@code #rrggbb}
     */
    public void setContrastBackground(String hex) {
        background = OklchColor.fromHex(hex).toHex();
    }

    /**
     * Kontrast der (auf den Hintergrund komponierten) Farbe.
     *
     * @return Verhältnis
     */
    public double contrastRatio() {
        int[] c = rgba();
        double a = c[3] / 255.0;
        StringBuilder mixed = new StringBuilder("#");
        for (int i = 0; i < 3; i++) {
            int back = Integer.parseInt(background, 1 + 2 * i, 3 + 2 * i, 16);
            mixed.append(String.format(Locale.ROOT, "%02x", Math.round(c[i] * a + back * (1.0 - a))));
        }
        return ThemeContrastChecker.ratio(mixed.toString(), background);
    }

    /**
     * Text der Kontrast-Plakette.
     *
     * @return Verhältnis mit Stufe
     */
    public String contrastBadge() {
        double ratio = contrastRatio();
        String level = ratio >= 7.0 ? "AAA" : ratio >= ThemeContrastChecker.MINIMUM_RATIO ? "AA" : "unter AA";
        return String.format(Locale.ROOT, "%.2f:1 %s", Math.floor(ratio * 100.0) / 100.0, level);
    }

    /**
     * Hex-Eingabefeld.
     *
     * @return Feld
     */
    public TextInput hexInput() {
        return hexInput;
    }

    /**
     * RGBA-Eingabefeld ({@code r, g, b, a}).
     *
     * @return Feld
     */
    public TextInput rgbaInput() {
        return rgbaInput;
    }

    /**
     * OKLCH-Eingabefeld ({@code L C H}).
     *
     * @return Feld
     */
    public TextInput oklchInput() {
        return oklchInput;
    }

    private void refresh() {
        int[] c = rgba();
        hexInput.setText(hex());
        rgbaInput.setText(String.format(Locale.ROOT, "%d, %d, %d, %d", c[0], c[1], c[2], c[3]));
        oklchInput.setText(oklchText());
    }

    private String oklchText() {
        return String.format(Locale.ROOT, "%.4f %.4f %.2f", color.lightness(), color.chroma(), color.hue());
    }

    private void submitHex(String value) {
        if (!setHex(value)) {
            refresh();
        }
    }

    private void submitRgba(String value) {
        String[] p = value.trim().split("[,\\s]+");
        if (p.length == 4 && java.util.Arrays.stream(p).allMatch(s -> s.matches("[0-9]{1,3}"))) {
            setRgba(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
        } else {
            refresh();
        }
    }

    private void submitOklch(String value) {
        // Bestätigt der Nutzer nur den gerundet angezeigten Text, bleibt die Farbe exakt erhalten.
        String[] p = value.equals(oklchText()) ? new String[0] : value.trim().split("[,\\s]+");
        if (p.length == 3 && java.util.Arrays.stream(p).allMatch(s -> s.matches("-?[0-9]+(\\.[0-9]+)?"))) {
            setColor(new OklchColor(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2])));
        } else {
            refresh();
        }
    }

    /**
     * Sättigungs-/Helligkeitsfeld.
     *
     * @return Rechteck
     */
    public Rect2f fieldBounds() {
        Rect2f b = getContentBounds();
        return new Rect2f(b.x(), b.y(), FIELD, FIELD);
    }

    /**
     * Farbton-Regler.
     *
     * @return Rechteck
     */
    public Rect2f hueBounds() {
        Rect2f b = getContentBounds();
        return new Rect2f(b.x(), b.y() + FIELD + 8.0f, FIELD, HUE_HEIGHT);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f b = getContentBounds();
        float y = hueBounds().bottom() + 8.0f;
        for (UiNode child : List.of(hexInput, rgbaInput, oklchInput, pipette)) {
            child.layout(new Rect2f(b.x(), y, FIELD, ROW));
            y += ROW + 4.0f;
        }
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
        Rect2f field = fieldBounds();
        Rect2f hue = hueBounds();
        double[] hsb = hsb();
        if (field.contains(lx, ly)) {
            setHsb(hsb[0], (lx - field.x()) / field.width(), 1.0 - (ly - field.y()) / field.height());
            return true;
        }
        if (hue.contains(lx, ly)) {
            setHsb((lx - hue.x()) / hue.width() * 360.0, hsb[1], hsb[2]);
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        double[] hsb = hsb();
        Rect2f field = fieldBounds();
        float cell = FIELD / CELLS;
        for (int x = 0; x < CELLS; x++) {
            for (int y = 0; y < CELLS; y++) {
                String c = OklchColor.fromHsb(hsb[0], (x + 0.5) / CELLS, 1.0 - (y + 0.5) / CELLS).toHex();
                UiRenderSupport.drawRect(pipeline, field.x() + x * cell, field.y() + y * cell, cell, cell, c,
                        getAlpha());
            }
        }
        Rect2f hue = hueBounds();
        for (int x = 0; x < CELLS; x++) {
            UiRenderSupport.drawRect(pipeline, hue.x() + x * cell, hue.y(), cell, hue.height(),
                    OklchColor.fromHsb((x + 0.5) * 360.0 / CELLS, 1.0, 1.0).toHex(), getAlpha());
        }
        float y = getContentBounds().bottom() - ROW;
        UiRenderSupport.drawRect(pipeline, field.x(), y, FIELD, ROW, background, getAlpha());
        CodeTextPainter.draw(pipeline, fontManager, textureManager, contrastBadge(), field.x() + 8.0f, y + 6.0f,
                16.0f, color.toHex(), getAlpha());
    }
}
