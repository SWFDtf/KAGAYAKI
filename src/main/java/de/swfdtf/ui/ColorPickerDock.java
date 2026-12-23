package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Schwebendes Farb- und Gradient-Dock ({@code #1330}): OKLCH-/HSB-Farbrad, Harmonien, Abgleich mit Charakter-Paletten
 * und Kopieren der Gradient-Stops als Hex-Array, CSS oder Theme-Token.
 */
public class ColorPickerDock extends UiNode {

    /** Farbharmonie. */
    public enum Harmony {
        /** Komplementär. */
        COMPLEMENT(0, 180),
        /** Triade. */
        TRIAD(0, 120, 240),
        /** Analog. */
        ANALOGOUS(-30, 0, 30);

        private final int[] offsets;

        Harmony(int... offsets) {
            this.offsets = offsets;
        }
    }

    /** Kopierformat. */
    public enum Format {
        /** JSON-Array aus Hex-Werten. */
        HEX_ARRAY,
        /** CSS {@code linear-gradient}. */
        CSS,
        /** {@code --gradient-n}-Token für {@link UiThemeTokenSheet}. */
        THEME_TOKENS
    }

    /**
     * Nächste gespeicherte Charakterfarbe.
     *
     * @param character Charakter
     * @param hex       Farbe
     * @param distance  OKLab-Abstand
     */
    public record PaletteMatch(String character, String hex, double distance) {
    }

    private static final int WHEEL_STEPS = 72;
    private static final float WHEEL_RADIUS = 70.0f;

    private final Consumer<String> clipboard;
    private final Map<String, List<String>> palettes = new LinkedHashMap<>();
    private final List<String> stops = new ArrayList<>();
    private OklchColor color = new OklchColor(0.7, 0.15, 250);
    private Harmony harmony = Harmony.TRIAD;
    private final List<TextButton> buttons = new ArrayList<>();

    /**
     * Erzeugt das Dock.
     *
     * @param clipboard Ziel der Kopierfunktion, z. B. die GLFW-Zwischenablage
     */
    public ColorPickerDock(Consumer<String> clipboard) {
        this.clipboard = Objects.requireNonNull(clipboard, "clipboard");
        setBackgroundColorHex(ThemePalette.PANEL_SURFACE);
        for (Format format : Format.values()) {
            TextButton button = new TextButton(format == Format.HEX_ARRAY ? "Hex"
                    : format == Format.CSS ? "CSS" : "Theme", () -> copy(format));
            buttons.add(button);
            addChild(button);
        }
        generate();
    }

    /**
     * Wählt die Grundfarbe und erzeugt die Stops neu.
     *
     * @param value Farbe
     */
    public void setColor(OklchColor value) {
        color = Objects.requireNonNull(value, "value");
        generate();
    }

    /**
     * Wählt die Harmonie.
     *
     * @param value Harmonie
     */
    public void setHarmony(Harmony value) {
        harmony = Objects.requireNonNull(value, "value");
        generate();
    }

    private void generate() {
        stops.clear();
        for (int offset : harmony.offsets) {
            stops.add(new OklchColor(color.lightness(), color.chroma(), color.hue() + offset).toHex());
        }
    }

    /**
     * Liefert die Gradient-Stops.
     *
     * @return Hex-Farben
     */
    public List<String> stops() {
        return List.copyOf(stops);
    }

    /**
     * Hinterlegt die Palette eines Charakters.
     *
     * @param character Name
     * @param colors    Hex-Farben
     */
    public void addPalette(String character, List<String> colors) {
        palettes.put(character, List.copyOf(colors));
    }

    /**
     * Sucht die ähnlichste Charakterfarbe zur Grundfarbe.
     *
     * @return Treffer oder leer ohne Paletten
     */
    public Optional<PaletteMatch> nearestPaletteColor() {
        PaletteMatch best = null;
        for (Map.Entry<String, List<String>> entry : palettes.entrySet()) {
            for (String hex : entry.getValue()) {
                double distance = color.distance(OklchColor.fromHex(hex));
                if (best == null || distance < best.distance()) {
                    best = new PaletteMatch(entry.getKey(), hex, distance);
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Formatiert die Stops.
     *
     * @param format Format
     * @return Text
     */
    public String format(Format format) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < stops.size(); i++) {
            String hex = stops.get(i);
            switch (format) {
                case HEX_ARRAY -> out.append(i == 0 ? "[\"" : ", \"").append(hex).append('"');
                case CSS -> out.append(i == 0 ? "linear-gradient(90deg, " : ", ").append(hex).append(' ')
                        .append(Math.round(i * 100.0 / (stops.size() - 1))).append('%');
                case THEME_TOKENS -> out.append("--gradient-").append(i).append(": ").append(hex).append(";\n");
            }
        }
        if (format == Format.HEX_ARRAY) {
            out.append(']');
        } else if (format == Format.CSS) {
            out.append(')');
        }
        return out.toString();
    }

    /**
     * Kopiert die Stops.
     *
     * @param format Format
     */
    public void copy(Format format) {
        clipboard.accept(format(format));
    }

    /**
     * Liefert die Kopier-Schaltflächen in der Reihenfolge von {@link Format}.
     *
     * @return Schaltflächen
     */
    public List<TextButton> copyButtons() {
        return List.copyOf(buttons);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).layout(new Rect2f(resolvedBounds.x() + 8.0f + i * 84.0f,
                    resolvedBounds.y() + resolvedBounds.height() - 52.0f, 80.0f, 44.0f));
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        float dx = lx - centerX();
        float dy = ly - centerY();
        float radius = (float) Math.hypot(dx, dy);
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || radius > WHEEL_RADIUS) {
            return false;
        }
        setColor(new OklchColor(color.lightness(), radius / WHEEL_RADIUS * 0.3,
                Math.toDegrees(Math.atan2(dy, dx))));
        return true;
    }

    private float centerX() {
        return getBounds().x() + WHEEL_RADIUS + 12.0f;
    }

    private float centerY() {
        return getBounds().y() + WHEEL_RADIUS + 12.0f;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        for (int ring = 1; ring <= 6; ring++) {
            float radius = WHEEL_RADIUS * ring / 6.0f;
            for (int i = 0; i < WHEEL_STEPS; i++) {
                double angle = i * 360.0 / WHEEL_STEPS;
                UiRenderSupport.drawRect(pipeline,
                        centerX() + radius * (float) Math.cos(Math.toRadians(angle)) - 4.0f,
                        centerY() + radius * (float) Math.sin(Math.toRadians(angle)) - 4.0f, 8.0f, 8.0f,
                        new OklchColor(color.lightness(), 0.05 * ring, angle).toHex(), getAlpha());
            }
        }
        float y = getBounds().y() + 2 * WHEEL_RADIUS + 24.0f;
        float width = (getBounds().width() - 16.0f) / stops.size();
        for (int i = 0; i < stops.size(); i++) {
            UiRenderSupport.drawRect(pipeline, getBounds().x() + 8.0f + i * width, y, width, 24.0f, stops.get(i),
                    getAlpha());
        }
        nearestPaletteColor().ifPresent(match -> StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                match.character() + " " + match.hex(), getBounds().x() + 8.0f, y + 28.0f, 13.0f,
                ThemePalette.TEXT_PRIMARY, false));
    }

    /**
     * Erzeugt ein Dock, das in die System-Zwischenablage kopiert.
     *
     * @param window GLFW-Fenster
     * @return Dock
     */
    public static ColorPickerDock forWindow(long window) {
        return new ColorPickerDock(text -> GLFW.glfwSetClipboardString(window, text));
    }
}
