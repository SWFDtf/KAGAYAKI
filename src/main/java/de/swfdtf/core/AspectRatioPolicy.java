package de.swfdtf.core;

import de.swfdtf.math.Rect2f;

import java.util.Locale;
import java.util.Objects;

/**
 * Plattformneutrale Seitenverhältnis-Richtlinie ({@code #5511}).
 *
 * <p>Berechnet für ein beliebiges Fenster (4:3 bis 32:9 sowie Hochformat) einheitlich über alle Ziele, wie der
 * logische Canvas dargestellt wird. Die Richtlinie ist eine reine Funktion von Fenstergröße und Konfiguration; sie
 * greift weder auf GLFW noch auf eine Plattform-API zu. Der <em>sichere Bühnenbereich</em> ({@code safeStage},
 * logische Koordinaten, Standard {@code 1920×1080}) bleibt in jedem Modus vollständig sichtbar, weil der
 * Skalierungsfaktor immer so gewählt wird, dass er in den Viewport passt.</p>
 *
 * <p>Der Viewport erhält ein Seitenverhältnis aus dem Intervall {@code [minAspect, maxAspect]}, das dem des
 * Fensters am nächsten liegt. Liegt das Fenster außerhalb, entstehen Balken: {@link Bars#LETTERBOX} oben/unten
 * (Fenster höher als der Viewport) bzw. {@link Bars#PILLARBOX} links/rechts (Fenster breiter). Innerhalb des
 * Intervalls füllt der Viewport das Fenster, und das Sichtfeld wird über die Bühne hinaus erweitert.</p>
 */
public final class AspectRatioPolicy {

    /** Art der Balken um den Viewport. */
    public enum Bars {
        /** Keine Balken: Viewport füllt das Fenster. */
        NONE,
        /** Balken oben und unten (Fenster ist höher als der Viewport). */
        LETTERBOX,
        /** Balken links und rechts (Fenster ist breiter als der Viewport). */
        PILLARBOX
    }

    /**
     * Ergebnis der Layout-Berechnung für eine Fenstergröße.
     *
     * @param viewportPx     Zeichenbereich im Fenster in Pixeln
     * @param visibleLogical sichtbarer Ausschnitt des logischen Canvas (kann über die Bühne hinausreichen)
     * @param safeStagePx    sicherer Bühnenbereich in Fensterpixeln
     * @param scale          Pixel pro logischer Einheit
     * @param bars           Balkenart
     */
    public record Layout(Rect2f viewportPx, Rect2f visibleLogical, Rect2f safeStagePx, float scale, Bars bars) {

        /**
         * Bildet einen logischen Punkt in Fensterpixel ab.
         *
         * @param logicalX logische x-Koordinate
         * @param logicalY logische y-Koordinate
         * @return {@code {x, y}} in Pixeln
         */
        public float[] toPixel(float logicalX, float logicalY) {
            return new float[] {
                viewportPx.x() + (logicalX - visibleLogical.x()) * scale,
                viewportPx.y() + (logicalY - visibleLogical.y()) * scale
            };
        }

        /**
         * Stabile Textdarstellung für Layout-Snapshot-Tests ({@link Locale#ROOT}).
         *
         * @return eine Zeile mit allen Werten
         */
        public String snapshot() {
            return String.format(Locale.ROOT, "viewport=%s visible=%s safeStage=%s scale=%.4f bars=%s",
                    rect(viewportPx), rect(visibleLogical), rect(safeStagePx), scale, bars);
        }

        private static String rect(Rect2f r) {
            // "+ 0.0f" normalisiert negative Null zu positiver Null.
            return String.format(Locale.ROOT, "[%.2f,%.2f,%.2f,%.2f]", r.x() + 0.0f, r.y() + 0.0f, r.width(),
                    r.height());
        }
    }

    /** Standard-Bühne {@code 1920×1080}. */
    public static final Rect2f DEFAULT_STAGE = new Rect2f(0.0f, 0.0f, 1920.0f, 1080.0f);

    private static final float EPS = 1.0e-4f;

    private final Rect2f safeStage;
    private final float minAspect;
    private final float maxAspect;

    private AspectRatioPolicy(Rect2f safeStage, float minAspect, float maxAspect) {
        this.safeStage = Objects.requireNonNull(safeStage, "safeStage");
        if (safeStage.width() <= 0 || safeStage.height() <= 0) {
            throw new IllegalArgumentException("Bühne muss positive Größe haben");
        }
        if (!(minAspect > 0) || !(maxAspect >= minAspect)) {
            throw new IllegalArgumentException("Ungültiges Seitenverhältnis-Intervall");
        }
        this.minAspect = minAspect;
        this.maxAspect = maxAspect;
    }

    /**
     * Festes Seitenverhältnis der Bühne: Letterbox oder Pillarbox, nie erweitertes Sichtfeld.
     *
     * @param safeStage sicherer Bühnenbereich in logischen Koordinaten
     * @return Richtlinie
     */
    public static AspectRatioPolicy fit(Rect2f safeStage) {
        float a = safeStage.width() / safeStage.height();
        return new AspectRatioPolicy(safeStage, a, a);
    }

    /**
     * Erweitertes Sichtfeld ohne Balken für jedes Fenster.
     *
     * @param safeStage sicherer Bühnenbereich in logischen Koordinaten
     * @return Richtlinie
     */
    public static AspectRatioPolicy extended(Rect2f safeStage) {
        return new AspectRatioPolicy(safeStage, Float.MIN_NORMAL, Float.MAX_VALUE);
    }

    /**
     * Erweitertes Sichtfeld innerhalb eines Seitenverhältnis-Intervalls; außerhalb Balken.
     *
     * @param safeStage   sicherer Bühnenbereich in logischen Koordinaten
     * @param minAspect   kleinstes Breite/Höhe-Verhältnis ohne Balken (z. B. {@code 4/3})
     * @param maxAspect   größtes Breite/Höhe-Verhältnis ohne Balken (z. B. {@code 21/9})
     * @return Richtlinie
     */
    public static AspectRatioPolicy extendedBetween(Rect2f safeStage, float minAspect, float maxAspect) {
        return new AspectRatioPolicy(safeStage, minAspect, maxAspect);
    }

    /**
     * Berechnet das Layout für ein Fenster.
     *
     * @param windowWidth  Fensterbreite in Pixeln ({@code > 0})
     * @param windowHeight Fensterhöhe in Pixeln ({@code > 0})
     * @return Layout
     */
    public Layout layout(int windowWidth, int windowHeight) {
        if (windowWidth <= 0 || windowHeight <= 0) {
            throw new IllegalArgumentException("Fenstergröße muss positiv sein");
        }
        float windowAspect = (float) windowWidth / windowHeight;
        float aspect = Math.max(minAspect, Math.min(maxAspect, windowAspect));
        float vpW = windowWidth;
        float vpH = windowHeight;
        Bars bars = Bars.NONE;
        if (windowAspect > aspect + EPS) {
            vpW = windowHeight * aspect;
            bars = Bars.PILLARBOX;
        } else if (windowAspect < aspect - EPS) {
            vpH = windowWidth / aspect;
            bars = Bars.LETTERBOX;
        }
        float vpX = (windowWidth - vpW) * 0.5f;
        float vpY = (windowHeight - vpH) * 0.5f;
        float scale = Math.min(vpW / safeStage.width(), vpH / safeStage.height());
        float visW = vpW / scale;
        float visH = vpH / scale;
        Rect2f visible = new Rect2f(safeStage.centerX() - visW * 0.5f, safeStage.centerY() - visH * 0.5f, visW, visH);
        Rect2f viewport = new Rect2f(vpX, vpY, vpW, vpH);
        Rect2f stagePx = new Rect2f(vpX + (safeStage.x() - visible.x()) * scale,
                vpY + (safeStage.y() - visible.y()) * scale, safeStage.width() * scale, safeStage.height() * scale);
        return new Layout(viewport, visible, stagePx, scale, bars);
    }
}
