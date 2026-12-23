package de.swfdtf.platform;

import java.util.Map;
import java.util.Optional;

/**
 * Anpassungen für Kachel-Fenstermanager (i3, Sway) mit Mindestgrößen und Fokusverhalten ({@code #5590}).
 *
 * <p>Der Manager wird über die Umgebungsvariablen {@code SWAYSOCK} bzw. {@code I3SOCK} erkannt. Die Werte sind
 * Startwerte; sie sind nicht gegen eine laufende Sway- oder i3-Sitzung gemessen. Nicht belegt: der Abnahmefall
 * (zwei Studio-Fenster unter Sway) braucht eine echte Sway-Sitzung.</p>
 */
public final class TilingWindowManagerProfile {

    /**
     * Anpassungen für einen Fenstermanager.
     *
     * @param name              Name des Managers
     * @param minWindowWidth    kleinste Fensterbreite in Pixeln
     * @param minWindowHeight   kleinste Fensterhöhe in Pixeln
     * @param focusFollowsMouse {@code true}, wenn der Fokus dem Mauszeiger folgt
     */
    public record Profile(String name, int minWindowWidth, int minWindowHeight, boolean focusFollowsMouse) {

        /**
         * Begrenzt eine gewünschte Breite auf die Mindestbreite.
         *
         * @param width gewünschte Breite
         * @return Breite, mindestens {@link #minWindowWidth()}
         */
        public int clampWidth(int width) {
            return Math.max(width, minWindowWidth);
        }

        /**
         * Begrenzt eine gewünschte Höhe auf die Mindesthöhe.
         *
         * @param height gewünschte Höhe
         * @return Höhe, mindestens {@link #minWindowHeight()}
         */
        public int clampHeight(int height) {
            return Math.max(height, minWindowHeight);
        }
    }

    /** Profil für Sway. */
    public static final Profile SWAY = new Profile("sway", 800, 600, false);

    /** Profil für i3. */
    public static final Profile I3 = new Profile("i3", 800, 600, true);

    private TilingWindowManagerProfile() {
    }

    /**
     * Erkennt den laufenden Kachel-Fenstermanager anhand der Umgebung.
     *
     * @param env Umgebungsvariablen, z. B. {@code System.getenv()}
     * @return passendes Profil oder leer bei anderen Umgebungen
     */
    public static Optional<Profile> detect(Map<String, String> env) {
        if (env.containsKey("SWAYSOCK")) {
            return Optional.of(SWAY);
        }
        if (env.containsKey("I3SOCK")) {
            return Optional.of(I3);
        }
        return Optional.empty();
    }
}
