package de.swfdtf.core;

/**
 * Meldung beim Anstecken eines weiteren Controllers ({@code #2573}), sichtbar für 2,5 s.
 */
public final class ControllerConnectToast {

    private static final double VISIBLE_SECONDS = 2.5;

    private String text = "";
    private double remaining;

    /** Erzeugt den Zustand ohne Meldung. */
    public ControllerConnectToast() {
    }

    /**
     * Zeigt die Meldung.
     *
     * @param slot    Spielerplatz ab 1
     * @param device  Gerätename
     * @param profile Name des Belegungsprofils
     */
    public void connected(int slot, String device, String profile) {
        text = "P" + slot + " " + device + " • Profil: " + profile;
        remaining = VISIBLE_SECONDS;
    }

    /**
     * Rechnet die Zeit weiter.
     *
     * @param dtSeconds Tick-Dauer
     */
    public void update(double dtSeconds) {
        remaining = Math.max(0.0, remaining - Math.max(0.0, dtSeconds));
    }

    /**
     * Liefert die sichtbare Meldung.
     *
     * @return Text oder leer
     */
    public String text() {
        return remaining > 0.0 ? text : "";
    }
}
