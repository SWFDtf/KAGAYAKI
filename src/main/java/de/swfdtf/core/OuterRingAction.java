package de.swfdtf.core;

/**
 * Löst eine Aktion aus, wenn der Stick den äußeren (oder invertiert: inneren) Ring erreicht, mit Hysterese
 * ({@code #2465}). Nicht thread-sicher.
 */
public final class OuterRingAction {

    /** Standardschwelle zum Auslösen. */
    public static final float DEFAULT_PRESS = 0.88f;

    /** Standardschwelle zum Loslassen. */
    public static final float DEFAULT_RELEASE = 0.85f;

    private final float press;
    private final float release;
    private final boolean inner;
    private boolean active;

    /** Äußerer Ring mit den Standardschwellen. */
    public OuterRingAction() {
        this(DEFAULT_PRESS, DEFAULT_RELEASE, false);
    }

    /**
     * Erstellt einen Ring.
     *
     * @param press   Auslöseschwelle des Betrags
     * @param release Loslass-Schwelle; beim äußeren Ring unter, beim inneren über {@code press}
     * @param inner   {@code true} für einen inneren Ring (aktiv bei kleinem, von null verschiedenem Ausschlag)
     */
    public OuterRingAction(float press, float release, boolean inner) {
        if (!(press > 0.0f && press < 1.0f && release > 0.0f && release < 1.0f)
                || (inner ? release < press : release > press)) {
            throw new IllegalArgumentException("Ungültige Ring-Schwellen: " + press + "/" + release);
        }
        this.press = press;
        this.release = release;
        this.inner = inner;
    }

    /**
     * Verarbeitet eine Stick-Stellung.
     *
     * @param x horizontale Achse
     * @param y vertikale Achse
     * @return {@code true}, solange die Aktion gehalten wird
     */
    public boolean update(float x, float y) {
        double magnitude = Math.hypot(x, y);
        if (inner) {
            double threshold = active ? release : press;
            active = magnitude > 0.05 && magnitude < threshold;
        } else {
            active = magnitude > (active ? release : press);
        }
        return active;
    }

    /**
     * Liefert den Zustand der letzten {@link #update}-Auswertung.
     *
     * @return {@code true}, wenn die Aktion gehalten wird
     */
    public boolean isActive() {
        return active;
    }
}
