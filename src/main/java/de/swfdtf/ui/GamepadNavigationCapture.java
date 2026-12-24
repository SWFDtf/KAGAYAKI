package de.swfdtf.ui;

import de.swfdtf.core.GamepadNavigationRouter;

/** Fokussierte Widgets, die Gamepad-Navigation selbst verbrauchen (z. B. der Greifmodus, {@code #1864}). */
public interface GamepadNavigationCapture {

    /**
     * Behandelt ein Navigationsereignis.
     *
     * @param direction Richtung, Bestätigen oder Abbrechen
     * @return {@code true}, wenn verbraucht; sonst verschiebt der {@link ScreenManager} den Fokus
     */
    boolean navigate(GamepadNavigationRouter.NavigationDirection direction);
}
