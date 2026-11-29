package de.swfdtf.core;

import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

/**
 * 6-DoF-IMU-Sensorfusion ({@code #2426}): Madgwick-Gradientenabstiegsfilter (IMU-Variante, Madgwick 2010) auf
 * JOML-{@link Quaternionf} mit zwei Erweiterungen.
 *
 * <ul>
 *   <li><b>Driftkompensation:</b> erkennt Stillstand (Beschleunigungsbetrag ≈ 1 g, kleine Drehrate über
 *       {@link Config#stationarySamples()} Samples) und schätzt den Gyro-Bias aller drei Achsen per exponentiellem
 *       Mittel (zunächst schnell mit {@link Config#biasTauFast()}, nach einer Sekunde Stillstand langsam mit
 *       {@link Config#biasTauSlow()}). Damit bleibt auch die per Beschleunigung nicht beobachtbare Gierachse
 *       stabil.</li>
 *   <li><b>Adaptive Korrekturverstärkung:</b> liegt die gemessene Schwerkraftrichtung im Stillstand mehr als
 *       {@link Config#fastThresholdDeg()} von der Schätzung entfernt (z. B. nach Neuinitialisierung oder Stoß),
 *       wird {@code beta} stetig um {@link Config#fastGain()} · (Fehler − Schwelle) in rad erhöht; bei Bewegung
 *       und kleinem Fehler gilt {@link Config#beta()}.</li>
 * </ul>
 *
 * <p>Konventionen: Gyroskop in rad/s, Beschleunigung in g, beides im Sensorrahmen; die Orientierung {@code q}
 * bildet Sensor- auf Weltkoordinaten ab (Welt-Z = oben). {@link #playerOrientation(Quaternionf)} liefert die
 * Orientierung relativ zur per {@link #recenter()} festgelegten Blickrichtung (Gier-Referenz).</p>
 */
public final class ImuFusionEstimator {

    /**
     * Filterparameter.
     *
     * @param beta               Basis-Verstärkung des Gradientenschritts
     * @param fastGain           proportionale Zusatzverstärkung oberhalb der Fehlerschwelle (pro rad)
     * @param fastThresholdDeg   Fehlerschwelle in Grad, ab der die adaptive Verstärkung greift
     * @param stationaryGyro     maximale Drehrate (rad/s) für Stillstand
     * @param stationaryAccel    maximale Abweichung des Beschleunigungsbetrags von 1 g für Stillstand
     * @param stationarySamples  aufeinanderfolgende Samples bis zur Stillstandserkennung
     * @param biasTauFast        Zeitkonstante (s) der Bias-Schätzung in der ersten Sekunde Stillstand
     * @param biasTauSlow        Zeitkonstante (s) der Bias-Schätzung danach
     */
    public record Config(float beta, float fastGain, float fastThresholdDeg, float stationaryGyro,
                         float stationaryAccel, int stationarySamples, float biasTauFast, float biasTauSlow) {

        /**
         * Standardwerte für Consumer-MEMS-IMUs mit 100–1000 Hz.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(0.033f, 25.0f, 0.25f, 0.1f, 0.05f, 5, 0.05f, 1.0f);
        }
    }

    private static final Vector3f WORLD_UP = new Vector3f(0.0f, 0.0f, 1.0f);

    private final Config config;
    private final Quaternionf q = new Quaternionf();
    private final Quaternionf yawReference = new Quaternionf();
    private final Vector3f bias = new Vector3f();
    private final Vector3f predicted = new Vector3f();
    private boolean initialized;
    private int stillCount;
    private float stationarySeconds;
    private float lastErrorDeg;

    /** Erzeugt einen Schätzer mit {@link Config#defaults()}. */
    public ImuFusionEstimator() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Schätzer.
     *
     * @param config Parameter
     */
    public ImuFusionEstimator(Config config) {
        this.config = config;
    }

    /**
     * Setzt den Schätzer zurück; die erste Messung initialisiert die Neigung aus der Beschleunigung.
     */
    public void reset() {
        q.identity();
        yawReference.identity();
        bias.zero();
        initialized = false;
        stillCount = 0;
        stationarySeconds = 0.0f;
    }

    /**
     * Setzt die Orientierung explizit (z. B. aus einem gespeicherten Zustand); Bias bleibt erhalten.
     *
     * @param orientation Sensor→Welt-Orientierung
     */
    public void reset(Quaternionfc orientation) {
        q.set(orientation).normalize();
        initialized = true;
    }

    /**
     * Verarbeitet ein Sample.
     *
     * @param gx Drehrate X (rad/s)
     * @param gy Drehrate Y (rad/s)
     * @param gz Drehrate Z (rad/s)
     * @param ax Beschleunigung X (g)
     * @param ay Beschleunigung Y (g)
     * @param az Beschleunigung Z (g)
     * @param dt Zeitschritt (s, {@code > 0})
     */
    public void update(float gx, float gy, float gz, float ax, float ay, float az, float dt) {
        if (!(dt > 0.0f) || !Float.isFinite(dt)) {
            throw new IllegalArgumentException("dt muss > 0 sein: " + dt);
        }
        float aNorm = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        boolean accelValid = aNorm > 1e-6f && Float.isFinite(aNorm);
        if (!initialized && accelValid) {
            initializeFromAccel(ax / aNorm, ay / aNorm, az / aNorm);
        }
        updateBias(gx, gy, gz, aNorm, dt);
        float wx = gx - bias.x;
        float wy = gy - bias.y;
        float wz = gz - bias.z;

        float q0 = q.w;
        float q1 = q.x;
        float q2 = q.y;
        float q3 = q.z;
        float qDot1 = 0.5f * (-q1 * wx - q2 * wy - q3 * wz);
        float qDot2 = 0.5f * (q0 * wx + q2 * wz - q3 * wy);
        float qDot3 = 0.5f * (q0 * wy - q1 * wz + q3 * wx);
        float qDot4 = 0.5f * (q0 * wz + q1 * wy - q2 * wx);

        if (accelValid) {
            float nx = ax / aNorm;
            float ny = ay / aNorm;
            float nz = az / aNorm;
            q.transformInverse(WORLD_UP, predicted);
            float dot = Math.max(-1.0f, Math.min(1.0f, predicted.x * nx + predicted.y * ny + predicted.z * nz));
            lastErrorDeg = (float) Math.toDegrees(Math.acos(dot));
            float beta = config.beta();
            if (stillCount >= config.stationarySamples() && lastErrorDeg > config.fastThresholdDeg()) {
                beta += config.fastGain() * (float) Math.toRadians(lastErrorDeg - config.fastThresholdDeg());
            }
            float f1 = 2.0f * q0;
            float f2 = 2.0f * q1;
            float f3 = 2.0f * q2;
            float f4 = 2.0f * q3;
            float t0 = 4.0f * q0;
            float t1 = 4.0f * q1;
            float t2 = 4.0f * q2;
            float e1 = 8.0f * q1;
            float e2 = 8.0f * q2;
            float q0q0 = q0 * q0;
            float q1q1 = q1 * q1;
            float q2q2 = q2 * q2;
            float q3q3 = q3 * q3;
            float s0 = t0 * q2q2 + f3 * nx + t0 * q1q1 - f2 * ny;
            float s1 = t1 * q3q3 - f4 * nx + 4.0f * q0q0 * q1 - f1 * ny - t1 + e1 * q1q1 + e1 * q2q2 + t1 * nz;
            float s2 = 4.0f * q0q0 * q2 + f1 * nx + t2 * q3q3 - f4 * ny - t2 + e2 * q1q1 + e2 * q2q2 + t2 * nz;
            float s3 = 4.0f * q1q1 * q3 - f2 * nx + 4.0f * q2q2 * q3 - f3 * ny;
            float sNorm = (float) Math.sqrt(s0 * s0 + s1 * s1 + s2 * s2 + s3 * s3);
            if (sNorm > 1e-9f) {
                qDot1 -= beta * s0 / sNorm;
                qDot2 -= beta * s1 / sNorm;
                qDot3 -= beta * s2 / sNorm;
                qDot4 -= beta * s3 / sNorm;
            }
        }
        q.set(q1 + qDot2 * dt, q2 + qDot3 * dt, q3 + qDot4 * dt, q0 + qDot1 * dt).normalize();
    }

    private void initializeFromAccel(float nx, float ny, float nz) {
        // Kürzeste Drehung, die die gemessene Sensor-Oben-Richtung auf Welt-Z abbildet (Gier = 0).
        q.rotationTo(nx, ny, nz, 0.0f, 0.0f, 1.0f);
        initialized = true;
    }

    private void updateBias(float gx, float gy, float gz, float aNorm, float dt) {
        float rate = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
        boolean still = Math.abs(aNorm - 1.0f) < config.stationaryAccel() && rate < config.stationaryGyro();
        if (!still) {
            stillCount = 0;
            return;
        }
        stillCount++;
        if (stillCount < config.stationarySamples()) {
            return;
        }
        stationarySeconds += dt;
        float tau = stationarySeconds < 1.0f ? config.biasTauFast() : config.biasTauSlow();
        float alpha = Math.min(1.0f, dt / tau);
        bias.x += alpha * (gx - bias.x);
        bias.y += alpha * (gy - bias.y);
        bias.z += alpha * (gz - bias.z);
    }

    /**
     * Legt die aktuelle Gier-Richtung als Player-Vorwärtsrichtung fest.
     */
    public void recenter() {
        float yaw = yawRadians();
        yawReference.rotationZ(yaw);
    }

    /**
     * Gierwinkel der Welt-Orientierung (um Welt-Z).
     *
     * @return Gier in rad
     */
    public float yawRadians() {
        return (float) Math.atan2(2.0 * (q.w * q.z + q.x * q.y), 1.0 - 2.0 * (q.y * q.y + q.z * q.z));
    }

    /**
     * Welt-Orientierung (Sensor → Welt).
     *
     * @param dest Ziel
     * @return {@code dest}
     */
    public Quaternionf worldOrientation(Quaternionf dest) {
        return dest.set(q);
    }

    /**
     * Player-Space-Orientierung relativ zur {@link #recenter()}-Referenz.
     *
     * @param dest Ziel
     * @return {@code dest}
     */
    public Quaternionf playerOrientation(Quaternionf dest) {
        return yawReference.conjugate(dest).mul(q);
    }

    /**
     * Geschätzter Gyro-Bias.
     *
     * @param dest Ziel
     * @return {@code dest} in rad/s
     */
    public Vector3f gyroBias(Vector3f dest) {
        return dest.set(bias);
    }

    /**
     * Ob aktuell Stillstand erkannt ist.
     *
     * @return {@code true} bei Stillstand
     */
    public boolean isStationary() {
        return stillCount >= config.stationarySamples();
    }

    /**
     * Winkel zwischen gemessener und geschätzter Schwerkraftrichtung beim letzten Sample.
     *
     * @return Grad
     */
    public float gravityErrorDeg() {
        return lastErrorDeg;
    }

    /**
     * Ob die Orientierung initialisiert ist.
     *
     * @return {@code true}, sobald eine gültige Beschleunigung verarbeitet oder {@link #reset(Quaternionfc)}
     *         aufgerufen wurde
     */
    public boolean isInitialized() {
        return initialized;
    }

    /**
     * Winkelabstand zweier Orientierungen.
     *
     * @param a erste Orientierung
     * @param b zweite Orientierung
     * @return Winkel in Grad ({@code 0..180})
     */
    public static float angleBetweenDeg(Quaternionfc a, Quaternionfc b) {
        double aw = a.w();
        double ax = -a.x();
        double ay = -a.y();
        double az = -a.z();
        double w = aw * b.w() - ax * b.x() - ay * b.y() - az * b.z();
        double x = aw * b.x() + ax * b.w() + ay * b.z() - az * b.y();
        double y = aw * b.y() - ax * b.z() + ay * b.w() + az * b.x();
        double z = aw * b.z() + ax * b.y() - ay * b.x() + az * b.w();
        return (float) Math.toDegrees(2.0 * Math.atan2(Math.sqrt(x * x + y * y + z * z), Math.abs(w)));
    }
}
