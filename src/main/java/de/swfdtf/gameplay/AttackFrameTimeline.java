package de.swfdtf.gameplay;

/**
 * Zeitliche Gliederung eines Angriffs ({@code #4038}) in {@link Phase#STARTUP}, {@link Phase#ACTIVE} und
 * {@link Phase#RECOVERY} Frames. Frame {@code 0} ist der erste Frame des Angriffs.
 *
 * @param startup  Anzahl der Startup-Frames ({@code >= 0})
 * @param active   Anzahl der Active-Frames ({@code >= 0})
 * @param recovery Anzahl der Recovery-Frames ({@code >= 0})
 */
public record AttackFrameTimeline(int startup, int active, int recovery) {

    /** Phase eines Frames. */
    public enum Phase {
        /** Vorlauf: keine Treffer möglich. */
        STARTUP,
        /** Aktive Phase: Treffer möglich. */
        ACTIVE,
        /** Nachlauf: keine Treffer möglich. */
        RECOVERY,
        /** Nach dem Angriff. */
        FINISHED
    }

    /**
     * Validiert die Frame-Anzahlen.
     *
     * @throws IllegalArgumentException bei negativen Werten
     */
    public AttackFrameTimeline {
        if (startup < 0 || active < 0 || recovery < 0) {
            throw new IllegalArgumentException("Frame-Anzahlen dürfen nicht negativ sein");
        }
    }

    /**
     * Liefert die Gesamtdauer in Frames.
     *
     * @return Startup + Active + Recovery
     */
    public int totalFrames() {
        return startup + active + recovery;
    }

    /**
     * Liefert die Phase eines Frames.
     *
     * @param frame Frame-Index ({@code >= 0})
     * @return Phase
     * @throws IllegalArgumentException bei negativem Frame
     */
    public Phase phaseAt(int frame) {
        if (frame < 0) {
            throw new IllegalArgumentException("frame darf nicht negativ sein");
        }
        if (frame < startup) {
            return Phase.STARTUP;
        }
        if (frame < startup + active) {
            return Phase.ACTIVE;
        }
        if (frame < totalFrames()) {
            return Phase.RECOVERY;
        }
        return Phase.FINISHED;
    }
}
