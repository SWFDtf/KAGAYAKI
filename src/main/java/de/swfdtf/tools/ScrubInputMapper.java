package de.swfdtf.tools;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Abbildung von MIDI-CC- und Gamepad-Achsenwerten auf Timeline-Scrubbing ({@code #1365}). Eingehende Werte
 * überschreiben einen einzigen Zielwert ({@link #offer(double)}), damit sich bei schnellen Drehgebern keine
 * Ereignisschlange staut; der Renderthread holt den jeweils neuesten Wert über {@link #drain()} ab.
 * Die Geräteanbindung (javax.sound.midi, SDL-Gamepad) liegt außerhalb dieser Klasse.
 */
public final class ScrubInputMapper {

    private final AtomicReference<Double> latest = new AtomicReference<>();

    /** Erzeugt einen Mapper ohne ausstehenden Zielwert. */
    public ScrubInputMapper() {
    }

    /**
     * Normalisiert einen MIDI-Controller-Wert.
     *
     * @param cc Controller-Wert 0–127
     * @return Wert im Bereich 0 bis 1
     * @throws IllegalArgumentException wenn {@code cc} außerhalb von 0–127 liegt
     */
    public static double normalizeCc(int cc) {
        if (cc < 0 || cc > 127) {
            throw new IllegalArgumentException("MIDI-CC außerhalb 0–127: " + cc);
        }
        return cc / 127.0;
    }

    /**
     * Wendet eine Totzone auf eine Achse im Bereich −1 bis 1 an. Innerhalb der Totzone ist das Ergebnis 0,
     * außerhalb wird der Ausschlag auf −1 bis 1 gestreckt.
     *
     * @param axis Achsenwert −1 bis 1
     * @param dead Totzone 0 bis 1 (exklusiv)
     * @return bereinigter Achsenwert
     */
    public static double applyDeadZone(double axis, double dead) {
        if (dead < 0 || dead >= 1) {
            throw new IllegalArgumentException("Totzone muss in [0, 1) liegen");
        }
        double magnitude = Math.abs(axis);
        if (magnitude <= dead) {
            return 0.0;
        }
        double stretched = (magnitude - dead) / (1.0 - dead);
        return Math.copySign(Math.min(1.0, stretched), axis);
    }

    /**
     * Playhead-Position zu einem normalisierten Wert.
     *
     * @param normalized Wert 0 bis 1
     * @param durationMicros Länge der Timeline in Mikrosekunden
     * @return Position in Mikrosekunden
     */
    public static long playheadMicros(double normalized, long durationMicros) {
        return Math.round(Math.max(0.0, Math.min(1.0, normalized)) * durationMicros);
    }

    /**
     * Übernimmt den neuesten Zielwert; ältere, noch nicht abgeholte Werte werden verworfen.
     *
     * @param normalized Wert 0 bis 1, wird auf den Bereich geklemmt
     */
    public void offer(double normalized) {
        latest.set(Math.max(0.0, Math.min(1.0, normalized)));
    }

    /**
     * Holt den neuesten Zielwert seit dem letzten Abholen.
     *
     * @return Zielwert, oder leer wenn seit dem letzten Abholen keiner eingegangen ist
     */
    public Optional<Double> drain() {
        return Optional.ofNullable(latest.getAndSet(null));
    }
}
