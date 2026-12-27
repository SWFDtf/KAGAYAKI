package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Pause bei Fokusverlust ({@code #2000}), Einstellung „Pause ohne Fokus“. Während sie steht, hält die Laufzeit
 * Auto-Read, Timer und Minispiele an. Zurück im Fenster geht es je nach Einstellung erst nach Klick bzw. Enter oder
 * sofort weiter.
 */
public final class FocusLossPauseOverlay extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "focus_pause";

    private final PreferencesState preferences;
    private final TextWidget banner = new TextWidget("");
    private boolean paused;

    /**
     * Erzeugt das Overlay.
     *
     * @param preferences Einstellungen
     */
    public FocusLossPauseOverlay(PreferencesState preferences) {
        super(SCREEN_NAME, SceneLayer.Z_TOAST + 20, true);
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        banner.setFontSize(26.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        banner.setPreferredSize(900.0f, 60.0f);
        ClickSurface surface = new ClickSurface(this::resumeFromClick);
        surface.addChildAt(banner, 510.0f, 40.0f, 900.0f, 60.0f);
        setRoot(surface);
        addKeyBinding(GLFW.GLFW_KEY_ENTER, this::resumeFromClick);
        setVisible(false);
    }

    /**
     * Meldet den Fensterfokus, einmal je Frame.
     *
     * @param focused ob das Fenster den Fokus hat
     * @return ob das Spiel gerade angehalten ist
     */
    public boolean observe(boolean focused) {
        if (!focused && preferences.isPauseOnFocusLoss()) {
            paused = true;
            banner.setText("Pausiert – Fenster ohne Fokus");
        } else if (paused && focused) {
            if (preferences.isResumeOnClick()) {
                banner.setText("Pausiert – klicken oder Enter zum Fortsetzen");
            } else {
                paused = false;
            }
        }
        setVisible(paused);
        return paused;
    }

    /**
     * Aufschrift des Banners.
     *
     * @return Text
     */
    public String bannerText() {
        return banner.getText();
    }

    private void resumeFromClick() {
        paused = false;
        setVisible(false);
    }

    private static final class ClickSurface extends Fixed {
        private final Runnable onClick;

        private ClickSurface(Runnable onClick) {
            this.onClick = onClick;
            setBackgroundColorHex(ThemePalette.PANEL_GLASS);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            onClick.run();
            return true;
        }
    }
}
