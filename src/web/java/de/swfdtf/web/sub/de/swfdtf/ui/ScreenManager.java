package de.swfdtf.web.sub.de.swfdtf.ui;

import de.swfdtf.web.stage2d.ScreenBoard;

/**
 * Web-Ersatz für {@code de.swfdtf.ui.ScreenManager}: Java-Blöcke ({@code showScreen("welt_hud")}) wirken auf die
 * DOM-Screens des {@link ScreenBoard}; die Desktop-Oberfläche hängt an LWJGL.
 */
public final class ScreenManager {

    /** Wie im Original ohne Argumente. */
    public ScreenManager() {
    }

    /**
     * Zeigt einen Screen.
     *
     * @param name Screenname
     * @return ob es ihn gibt
     */
    public boolean showScreen(String name) {
        return ScreenBoard.current() != null && ScreenBoard.current().show(name);
    }

    /**
     * Schließt einen Screen.
     *
     * @param name Screenname
     * @return ob er offen war
     */
    public boolean hideScreen(String name) {
        return ScreenBoard.current() != null && ScreenBoard.current().hide(name);
    }

    /**
     * Wie {@link #hideScreen}; im Web ohne Ausblendung.
     *
     * @param name Screenname
     * @return ob er offen war
     */
    public boolean hideScreenImmediate(String name) {
        return hideScreen(name);
    }

    /**
     * Öffnet oder schließt einen Screen.
     *
     * @param name Screenname
     * @return ob sich etwas geändert hat
     */
    public boolean toggleScreen(String name) {
        return hideScreen(name) || showScreen(name);
    }
}
