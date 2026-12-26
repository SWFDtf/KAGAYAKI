package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.SplitMix64;

import java.util.List;
import java.util.Objects;

/**
 * Würfelprobe mit Modifikator-Chips, rollenden Würfeln und Schwellenbalken ({@code #1969}). Das Ergebnis steht beim
 * Öffnen aus dem Startwert fest; die Animation zeigt es nur. Jede Taste oder ein Klick springt ans Ende,
 * danach schließt
 * die nächste Eingabe.
 */
public final class DiceRollCheckOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "dice_check";

    private static final double ROLL_SECONDS = 1.6;

    /**
     * Ein Aufschlag oder Abzug.
     *
     * @param label Anlass
     * @param value Wert
     */
    public record Modifier(String label, int value) {
    }

    private final ScreenManager screens;
    private final int sides;
    private final int[] faces;
    private final List<Modifier> modifiers;
    private final int threshold;
    private double elapsed;

    /**
     * Erzeugt die Probe.
     *
     * @param screens   Screen-Stapel
     * @param dice      Zahl der Würfel
     * @param sides     Augen je Würfel
     * @param modifiers Aufschläge
     * @param threshold nötige Summe
     * @param seed      Startwert, etwa aus dem Spielzustand
     */
    public DiceRollCheckOverlay(ScreenManager screens, int dice, int sides, List<Modifier> modifiers,
                                int threshold, long seed) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        if (dice < 1 || sides < 2) {
            throw new IllegalArgumentException("Mindestens ein Würfel mit zwei Seiten: " + dice + "w" + sides);
        }
        this.screens = Objects.requireNonNull(screens, "screens");
        this.sides = sides;
        this.modifiers = List.copyOf(modifiers);
        this.threshold = threshold;
        this.faces = new int[dice];
        SplitMix64 random = new SplitMix64(seed);
        for (int i = 0; i < dice; i++) {
            faces[i] = 1 + (int) Math.floorMod(random.nextLong(), (long) sides);
        }
        setRoot(new Table());
    }

    /**
     * Gewürfelte Augen.
     *
     * @return Kopie
     */
    public int[] faces() {
        return faces.clone();
    }

    /**
     * Augen plus Modifikatoren.
     *
     * @return Summe
     */
    public int total() {
        int sum = 0;
        for (int face : faces) {
            sum += face;
        }
        for (Modifier modifier : modifiers) {
            sum += modifier.value();
        }
        return sum;
    }

    /**
     * Ob die Probe gelingt.
     *
     * @return {@code total() >= threshold}
     */
    public boolean success() {
        return total() >= threshold;
    }

    /**
     * Ob die Würfel noch rollen.
     *
     * @return läuft
     */
    public boolean rolling() {
        return elapsed < ROLL_SECONDS;
    }

    /**
     * Gezeigte Augen eines Würfels.
     *
     * @param die Index
     * @return während des Rollens wechselnd, danach das Ergebnis
     */
    public int shownFace(int die) {
        return rolling() ? 1 + (int) ((elapsed * 20.0 + die * 7) % sides) : faces[die];
    }

    @Override
    public boolean triggerKeyBindings(int key, int mods) {
        advance();
        return true;
    }

    private void advance() {
        if (rolling()) {
            elapsed = ROLL_SECONDS;
        } else {
            screens.hideScreen(SCREEN_NAME);
        }
    }

    @Override
    public void update(double dt) {
        elapsed = Math.min(ROLL_SECONDS, elapsed + Math.max(0.0, dt));
        super.update(dt);
    }

    private final class Table extends UiNode {
        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            advance();
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double time) {
            Rect2f b = getBounds();
            float x = b.x() + b.width() * 0.5f - 320.0f;
            float y = b.y() + b.height() * 0.5f - 160.0f;
            OverlayPaint.fill(pipeline, new Rect2f(x, y, 640.0f, 320.0f), ThemePalette.PANEL_SURFACE, 0.96f);
            for (int i = 0; i < faces.length; i++) {
                Rect2f die = new Rect2f(x + 24.0f + i * 84.0f, y + 24.0f, 72.0f, 72.0f);
                OverlayPaint.fill(pipeline, die, ThemePalette.ELEVATED, 1.0f);
                HudPaint.text(pipeline, fonts, textures, time, Integer.toString(shownFace(i)),
                        new Rect2f(die.x() + 20.0f, die.y() + 16.0f, 48.0f, 40.0f), 32.0f,
                        ThemePalette.TEXT_PRIMARY, 1.0f);
            }
            for (int i = 0; i < modifiers.size(); i++) {
                Modifier m = modifiers.get(i);
                HudPaint.text(pipeline, fonts, textures, time,
                        m.label() + " " + (m.value() >= 0 ? "+" : "") + m.value(),
                        new Rect2f(x + 24.0f, y + 112.0f + i * 28.0f, 590.0f, 26.0f), 18.0f,
                        m.value() >= 0 ? ThemePalette.SUCCESS : ThemePalette.ERROR, 1.0f);
            }
            // Balken bis zur Summe, Marke an der Schwelle.
            float scale = 590.0f / Math.max(1, Math.max(threshold, faces.length * sides
                    + modifiers.stream().mapToInt(v -> Math.max(0, v.value())).sum()));
            float bar = rolling() ? 0.0f : Math.max(0, total()) * scale;
            OverlayPaint.fill(pipeline, new Rect2f(x + 24.0f, y + 240.0f, 590.0f, 18.0f), ThemePalette.ELEVATED, 1.0f);
            OverlayPaint.fill(pipeline, new Rect2f(x + 24.0f, y + 240.0f, bar, 18.0f),
                    success() ? ThemePalette.SUCCESS : ThemePalette.ERROR, 1.0f);
            OverlayPaint.fill(pipeline, new Rect2f(x + 24.0f + threshold * scale, y + 232.0f, 3.0f, 34.0f),
                    ThemePalette.TEXT_PRIMARY, 1.0f);
            if (!rolling()) {
                HudPaint.text(pipeline, fonts, textures, time,
                        total() + " gegen " + threshold + (success() ? " — Erfolg" : " — Fehlschlag"),
                        new Rect2f(x + 24.0f, y + 274.0f, 590.0f, 30.0f), 22.0f, ThemePalette.TEXT_PRIMARY, 1.0f);
            }
        }
    }
}
