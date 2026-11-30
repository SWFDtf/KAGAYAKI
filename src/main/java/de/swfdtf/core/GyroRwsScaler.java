package de.swfdtf.core;

/**
 * Real-World-Sensitivity (RWS) für Gyro-Aiming ({@code #2431}).
 *
 * <p>Die Empfindlichkeit wird in physischen Umdrehungen angegeben: {@code 1.0x RWS} bedeutet 360° Kameradrehung
 * pro 360° Controller-Drehung. Optional beschleunigt eine Schwellenwertkurve: Unterhalb von
 * {@code slowThreshold} (°/s) gilt {@code slowRws}, oberhalb von {@code fastThreshold} {@code fastRws}, dazwischen
 * linear interpoliert. Da die Empfindlichkeit nur von der Winkelgeschwindigkeit (nicht von der Frame-Dauer)
 * abhängt und die Drehung als {@code Rate × Δt × RWS} integriert wird, ist das Ergebnis bei gleicher
 * Bewegung unabhängig von der Framerate.</p>
 */
@Deterministic
public final class GyroRwsScaler {

    private final double slowRws;
    private final double fastRws;
    private final double slowThreshold;
    private final double fastThreshold;

    /**
     * Konstante Empfindlichkeit ohne Beschleunigung.
     *
     * @param rws Real-World-Sensitivity ({@code > 0})
     */
    public GyroRwsScaler(double rws) {
        this(rws, rws, 0.0, 0.0);
    }

    /**
     * Empfindlichkeit mit Schwellenwert-Beschleunigungskurve.
     *
     * @param slowRws       RWS bei langsamer Drehung
     * @param fastRws       RWS bei schneller Drehung
     * @param slowThreshold Geschwindigkeit in °/s, bis zu der {@code slowRws} gilt
     * @param fastThreshold Geschwindigkeit in °/s, ab der {@code fastRws} gilt ({@code >= slowThreshold})
     */
    public GyroRwsScaler(double slowRws, double fastRws, double slowThreshold, double fastThreshold) {
        if (!(slowRws > 0.0) || !(fastRws > 0.0) || !(slowThreshold >= 0.0) || !(fastThreshold >= slowThreshold)) {
            throw new IllegalArgumentException("Ungültige RWS-Kurve");
        }
        this.slowRws = slowRws;
        this.fastRws = fastRws;
        this.slowThreshold = slowThreshold;
        this.fastThreshold = fastThreshold;
    }

    /**
     * Effektive RWS bei einer Controller-Winkelgeschwindigkeit.
     *
     * @param degreesPerSecond Betrag der Winkelgeschwindigkeit in °/s
     * @return RWS-Faktor
     */
    public double sensitivityAt(double degreesPerSecond) {
        double speed = Math.abs(degreesPerSecond);
        if (speed <= slowThreshold) {
            return slowRws;
        }
        if (speed >= fastThreshold) {
            return fastRws;
        }
        double t = (speed - slowThreshold) / (fastThreshold - slowThreshold);
        return slowRws + (fastRws - slowRws) * t;
    }

    /**
     * Kameradrehung eines Frames.
     *
     * @param degreesPerSecond Controller-Winkelgeschwindigkeit der Achse in °/s (vorzeichenbehaftet)
     * @param deltaSeconds     Frame-Dauer in Sekunden
     * @return Kameradrehung in Grad
     */
    public double cameraDegrees(double degreesPerSecond, double deltaSeconds) {
        return degreesPerSecond * deltaSeconds * sensitivityAt(degreesPerSecond);
    }

    /**
     * Kameradrehung für Gier und Nick; die Beschleunigung nutzt den Betrag der Gesamtgeschwindigkeit.
     *
     * @param yawDegreesPerSecond   Gier-Rate in °/s
     * @param pitchDegreesPerSecond Nick-Rate in °/s
     * @param deltaSeconds          Frame-Dauer in Sekunden
     * @return {@code {yaw, pitch}} in Grad
     */
    public double[] cameraDegrees(double yawDegreesPerSecond, double pitchDegreesPerSecond, double deltaSeconds) {
        double rws = sensitivityAt(DeterministicMath.hypot(yawDegreesPerSecond, pitchDegreesPerSecond));
        return new double[] {yawDegreesPerSecond * deltaSeconds * rws, pitchDegreesPerSecond * deltaSeconds * rws};
    }
}
