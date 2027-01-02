package de.swfdtf.ui;

import de.swfdtf.core.DwellClickController;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;

/**
 * Blick- und Verweil-Klick ({@code #1954}): nimmt Koordinaten eines Eye-Trackers oder einer Kopf-Maus, glättet das
 * Zittern, hält die Fixation in einem {@value #JITTER_RADIUS} px-Radius fest und klickt nach der Verweilzeit über den
 * {@link ScreenManager}. Ein Ring am Blickpunkt zeigt den Fortschritt. Nach einem Klick muss der Blick den Radius
 * verlassen, ehe erneut ausgelöst wird.
 */
public final class GazeDwellInputAdapter {

    /** Zitter-Radius in logischen Pixeln. */
    public static final float JITTER_RADIUS = 24.0f;
    /** Kürzeste Verweilzeit. */
    public static final double MIN_DWELL_SECONDS = 0.3;
    /** Längste Verweilzeit. */
    public static final double MAX_DWELL_SECONDS = 2.0;

    private static final double SMOOTHING_SECONDS = 0.12;
    private static final int DOTS = 16;

    private final ScreenManager screens;
    private final DwellClickController dwell;
    private final Screen indicator;
    private float x;
    private float y;
    private boolean tracking;

    /**
     * Erzeugt den Adapter.
     *
     * @param screens      Ziel der Klicks
     * @param dwellSeconds Verweilzeit von 0,3 bis 2,0 s
     */
    public GazeDwellInputAdapter(ScreenManager screens, double dwellSeconds) {
        this.screens = screens;
        this.dwell = new DwellClickController(clampDwell(dwellSeconds), JITTER_RADIUS, 0.3);
        this.indicator = new Screen("gaze_dwell", SceneLayer.Z_TOAST + 500, false).keepUnscaled();
        indicator.setRoot(new Ring());
    }

    private static double clampDwell(double seconds) {
        return Math.clamp(seconds, MIN_DWELL_SECONDS, MAX_DWELL_SECONDS);
    }

    /**
     * Ändert die Verweilzeit.
     *
     * @param seconds Sekunden
     */
    public void setDwellSeconds(double seconds) {
        dwell.setDwellSeconds(clampDwell(seconds));
    }

    /**
     * Fortschritt der laufenden Fixation.
     *
     * @return 0 bis 1
     */
    public double progress() {
        return dwell.dwellProgress();
    }

    /**
     * Fortschrittsanzeige; vom Aufrufer beim {@link ScreenManager} zu zeigen.
     *
     * @return Overlay
     */
    public Screen indicator() {
        return indicator;
    }

    /**
     * Verarbeitet eine Messung.
     *
     * @param gazeX Canvas-X
     * @param gazeY Canvas-Y
     * @param dt    Sekunden seit der letzten Messung
     * @return {@code true}, wenn jetzt geklickt wurde
     */
    public boolean sample(float gazeX, float gazeY, double dt) {
        // Ein großer Sprung ist eine Sakkade und wird nicht nachgezogen.
        if (!tracking || Math.hypot(gazeX - x, gazeY - y) > 2.0f * JITTER_RADIUS) {
            x = gazeX;
            y = gazeY;
            tracking = true;
        } else {
            float alpha = (float) (1.0 - Math.exp(-dt / SMOOTHING_SECONDS));
            x += (gazeX - x) * alpha;
            y += (gazeY - y) * alpha;
        }
        return dwell.update(x, y, dt).map(click -> {
            // Wer mit dem Blick klickt, kann nicht halten.
            if (screens.interactiveAt(click.x(), click.y()) instanceof HoldDeleteButton hold) {
                hold.click();
                return true;
            }
            screens.dispatchMouseDown(click.x(), click.y(), click.button());
            screens.dispatchMouseUp(click.x(), click.y(), click.button());
            return true;
        }).orElse(false);
    }

    /** Der Tracker hat den Blick verloren. */
    public void lost() {
        tracking = false;
        dwell.gazeLost();
    }

    private final class Ring extends UiNode {

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            int lit = (int) (dwell.dwellProgress() * DOTS);
            for (int i = 0; tracking && i < lit; i++) {
                double a = i * 2.0 * Math.PI / DOTS;
                UiRenderSupport.drawRoundedRect(pipeline, x + (float) Math.sin(a) * JITTER_RADIUS - 3.0f,
                        y - (float) Math.cos(a) * JITTER_RADIUS - 3.0f, 6.0f, 6.0f, 3.0f, ThemePalette.ACCENT_HOVER,
                        0.0f, null, 1.0f);
            }
        }
    }
}
