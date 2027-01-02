package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Turn-in-Place-Controller für Standdrehungen über Schwellwerten mit Root-Rotation-Kurve ({@code #4913}).
 *
 * <p>Erkennt, wenn die Winkeldifferenz zwischen Blickziel ({@code targetYawDeg}) und Root-Ausrichtung
 * ({@code rootYawDeg}) die Auslöseschwelle überschreitet, wählt die passende Drehrichtung ({@link TurnDirection})
 * und führt die Wurzelrotation entlang einer stetigen Root-Rotation-Kurve (Standard: Smoothstep) aus.</p>
 */
public final class TurnInPlaceController {

    /**
     * Richtung einer aktiven Standdrehung.
     */
    public enum TurnDirection {
        /** Keine Drehung aktiv. */
        NONE,
        /** Drehung nach links (positiver Winkel). */
        LEFT,
        /** Drehung nach rechts (negativer Winkel). */
        RIGHT
    }

    /**
     * Monotone Kurve für die normierte Root-Rotation {@code [0, 1] -> [0, 1]}.
     */
    @FunctionalInterface
    public interface RootRotationCurve {
        /**
         * Wertet den Drehfortschritt bei normierter Clip-Zeit {@code t ∈ [0, 1]} aus.
         *
         * @param t normierte Zeit in {@code [0, 1]}
         * @return normierter Drehfortschritt in {@code [0, 1]}
         */
        float evaluate(float t);
    }

    private final float thresholdDeg;
    private final float turnDurationSeconds;
    private final RootRotationCurve curve;

    private float rootYawDeg;
    private float targetYawDeg;
    private boolean turning;
    private TurnDirection direction = TurnDirection.NONE;
    private float startYawDeg;
    private float deltaYawDeg;
    private float elapsedSeconds;

    /**
     * Erzeugt einen Controller mit 45°-Schwelle, 0,6 s Drehdauer und Smoothstep-Kurve.
     */
    public TurnInPlaceController() {
        this(45f, 0.6f, t -> t * t * (3f - 2f * t));
    }

    /**
     * Erzeugt einen Controller mit konfigurierbarer Schwelle und Drehdauer.
     *
     * @param thresholdDeg Auslöseschwelle in Grad (&gt; 0)
     * @param turnDurationSeconds Dauer einer vollen Standdrehung in Sekunden (&gt; 0)
     * @param curve monotone Root-Rotation-Kurve
     * @throws IllegalArgumentException bei ungültigen Grenzwerten
     */
    public TurnInPlaceController(float thresholdDeg, float turnDurationSeconds, RootRotationCurve curve) {
        if (!(thresholdDeg > 0f) || !(turnDurationSeconds > 0f)
                || !Float.isFinite(thresholdDeg) || !Float.isFinite(turnDurationSeconds)) {
            throw new IllegalArgumentException("thresholdDeg und turnDurationSeconds müssen > 0 sein");
        }
        this.thresholdDeg = thresholdDeg;
        this.turnDurationSeconds = turnDurationSeconds;
        this.curve = Objects.requireNonNull(curve, "curve");
    }

    /**
     * Setzt Root- und Zielwinkel synchron zurück und bricht eine laufende Drehung ab.
     *
     * @param yawDeg Ausgangswinkel in Grad
     */
    public void reset(float yawDeg) {
        float norm = normalizeAngleDeg(yawDeg);
        this.rootYawDeg = norm;
        this.targetYawDeg = norm;
        this.turning = false;
        this.direction = TurnDirection.NONE;
        this.startYawDeg = norm;
        this.deltaYawDeg = 0f;
        this.elapsedSeconds = 0f;
    }

    /**
     * Setzt das aktuelle Blickziel (Yaw in Grad).
     *
     * @param targetYawDeg Zielwinkel in Grad
     */
    public void setTargetYaw(float targetYawDeg) {
        this.targetYawDeg = normalizeAngleDeg(targetYawDeg);
    }

    /**
     * Schreitet die Turn-in-Place-Logik um {@code dt} fort.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     * @param isMoving {@code true}, wenn sich der Charakter bewegt (bricht Standdrehung ab)
     * @return aktive Drehrichtung
     */
    public TurnDirection update(float dt, boolean isMoving) {
        if (isMoving) {
            turning = false;
            direction = TurnDirection.NONE;
            rootYawDeg = targetYawDeg;
            deltaYawDeg = 0f;
            elapsedSeconds = 0f;
            return direction;
        }
        if (!turning) {
            float diff = normalizeAngleDeg(targetYawDeg - rootYawDeg);
            if (Math.abs(diff) >= thresholdDeg) {
                turning = true;
                startYawDeg = rootYawDeg;
                deltaYawDeg = diff;
                elapsedSeconds = 0f;
                direction = diff >= 0f ? TurnDirection.LEFT : TurnDirection.RIGHT;
            }
        }
        if (turning && dt > 0f) {
            elapsedSeconds = Math.min(turnDurationSeconds, elapsedSeconds + dt);
            float t = elapsedSeconds / turnDurationSeconds;
            float progress = curve.evaluate(Math.max(0f, Math.min(1f, t)));
            rootYawDeg = normalizeAngleDeg(startYawDeg + deltaYawDeg * progress);
            if (t >= 1f) {
                rootYawDeg = normalizeAngleDeg(startYawDeg + deltaYawDeg);
                turning = false;
                direction = TurnDirection.NONE;
                deltaYawDeg = 0f;
                elapsedSeconds = 0f;
            }
        }
        return direction;
    }

    /**
     * Liefert den aktuellen Root-Winkel in Grad ({@code (-180, 180]}).
     *
     * @return Root-Yaw
     */
    public float rootYawDeg() {
        return rootYawDeg;
    }

    /**
     * Liefert den Zielwinkel in Grad ({@code (-180, 180]}).
     *
     * @return Ziel-Yaw
     */
    public float targetYawDeg() {
        return targetYawDeg;
    }

    /**
     * Liefert den verbleibenden Winkelfehler zum Ziel in Grad.
     *
     * @return signierter Differenzwinkel {@code targetYaw - rootYaw}
     */
    public float remainingYawErrorDeg() {
        return normalizeAngleDeg(targetYawDeg - rootYawDeg);
    }

    /**
     * Prüft, ob gerade eine Standdrehung läuft.
     *
     * @return {@code true} während der Drehung
     */
    public boolean isTurning() {
        return turning;
    }

    /**
     * Liefert die aktuelle Drehrichtung.
     *
     * @return Drehrichtung
     */
    public TurnDirection direction() {
        return direction;
    }

    /**
     * Liefert den normierten Fortschritt {@code [0, 1]} der laufenden Drehung.
     *
     * @return Fortschritt oder {@code 0}, falls keine Drehung aktiv ist
     */
    public float turnProgress() {
        return turning ? Math.max(0f, Math.min(1f, elapsedSeconds / turnDurationSeconds)) : 0f;
    }

    /**
     * Normalisiert einen Winkel in Grad auf {@code (-180, 180]}.
     *
     * @param angleDeg Winkel in Grad
     * @return normierter Winkel
     */
    public static float normalizeAngleDeg(float angleDeg) {
        float a = angleDeg % 360f;
        if (a > 180f) {
            a -= 360f;
        } else if (a <= -180f) {
            a += 360f;
        }
        return a;
    }
}
