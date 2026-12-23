package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Boss-Lebensleiste mit Phasen-Kerben, Schildschicht und Namenstitel ({@code #1872}). Der Bildschirmrand (oben
 * oder unten) ergibt sich aus {@link #setAtBottom(boolean)}. Ein Phasenwechsel aktualisiert Badge und Aufblitzen im
 * selben Aufruf.
 */
public final class BossVitalBarWidget extends UiNode {

    private static final double FLASH_SECONDS = 0.6;

    private final String title;
    private final double maxHealth;
    private final double[] notches;
    private double health;
    private double shield;
    private double maxShield = 1.0;
    private double flash;
    private int phase = 1;
    private int flashedNotch = -1;
    private boolean atBottom;
    private IntConsumer phaseListener = p -> { };

    /**
     * Erzeugt die Leiste.
     *
     * @param title     Boss-Name
     * @param maxHealth Lebenspunkte
     * @param notches   Phasengrenzen als Anteile in {@code (0, 1)}
     */
    public BossVitalBarWidget(String title, double maxHealth, double... notches) {
        this.title = title;
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.notches = notches.clone();
        Arrays.sort(this.notches);
        setPreferredSize(900.0f, 60.0f);
    }

    /**
     * Setzt den Rand.
     *
     * @param bottom {@code true} = unterer Bildschirmrand
     */
    public void setAtBottom(boolean bottom) {
        this.atBottom = bottom;
    }

    /**
     * Beobachter für Phasenwechsel.
     *
     * @param listener erhält die neue Phase ab 1
     */
    public void setPhaseListener(IntConsumer listener) {
        this.phaseListener = listener;
    }

    /**
     * Setzt die Rüstungsschicht.
     *
     * @param value Schild
     * @param max   Höchstwert
     */
    public void setShield(double value, double max) {
        this.maxShield = Math.max(1.0e-9, max);
        this.shield = Math.clamp(value, 0.0, maxShield);
    }

    /**
     * Setzt die Lebenspunkte und löst bei Überschreiten einer Kerbe den Phasenwechsel aus.
     *
     * @param value Lebenspunkte
     */
    public void setHealth(double value) {
        health = Math.clamp(value, 0.0, maxHealth);
        double fraction = health / maxHealth;
        int next = 1;
        for (double notch : notches) {
            if (fraction <= notch) {
                next++;
            }
        }
        if (next != phase) {
            // Die überschrittene Kerbe; Index in der aufsteigend sortierten Liste.
            flashedNotch = next > phase ? notches.length - (next - 1) : notches.length - next;
            phase = next;
            flash = 1.0;
            phaseListener.accept(phase);
        }
    }

    /**
     * Aktuelle Phase ab 1.
     *
     * @return Phase
     */
    public int phase() {
        return phase;
    }

    /**
     * Badge-Text.
     *
     * @return z. B. {@code "Phase 2/3"}
     */
    public String badge() {
        return String.format(Locale.ROOT, "Phase %d/%d", phase, notches.length + 1);
    }

    /**
     * Stärke des Kerben-Aufblitzens.
     *
     * @return {@code [0, 1]}
     */
    public double flash() {
        return flash;
    }

    /**
     * Index der blitzenden Kerbe (aufsteigend sortiert).
     *
     * @return Index oder {@code -1}
     */
    public int flashedNotch() {
        return flashedNotch;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        flash = Math.max(0.0, flash - dt / FLASH_SECONDS);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        float barH = 20.0f;
        float y = atBottom ? b.y() + b.height() - barH - 8 : b.y() + 34;
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, title + "  [" + badge() + "]",
                new Rect2f(b.x(), y - 30, b.width(), 28), 22, ThemePalette.TEXT_PRIMARY, alpha);
        UiRenderSupport.drawRect(pipeline, b.x(), y, b.width(), barH, ThemePalette.PANEL_SURFACE, alpha);
        UiRenderSupport.drawRect(pipeline, b.x(), y, (float) (b.width() * health / maxHealth), barH,
                ThemePalette.ERROR, alpha);
        UiRenderSupport.drawRect(pipeline, b.x(), y, (float) (b.width() * shield / maxShield), barH * 0.4f,
                ThemePalette.ACCENT_IDLE, alpha * 0.8f);
        for (int i = 0; i < notches.length; i++) {
            float x = b.x() + (float) (b.width() * notches[i]);
            boolean lit = i == flashedNotch && flash > 0.0;
            float grow = lit ? (float) (6.0 * flash) : 0.0f;
            UiRenderSupport.drawRect(pipeline, x - 1.5f - grow / 2, y - 3 - grow, 3 + grow, barH + 6 + 2 * grow,
                    lit ? "#ffffff" : ThemePalette.TEXT_PRIMARY, alpha);
        }
    }
}
