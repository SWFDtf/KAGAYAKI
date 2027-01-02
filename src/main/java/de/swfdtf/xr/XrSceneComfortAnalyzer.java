package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Analysiert Kamerafahrten und Effekte einer Szene auf Übelkeitsrisiken und bewertet den XR-Komfort
 * ({@code #6062}).
 */
public final class XrSceneComfortAnalyzer {

    /** Warnschwelle für Winkelgeschwindigkeit der Kamera in Grad/Sekunde. */
    public static final double ROTATION_WARN_DEG_PER_SEC = 45.0;

    /** Kritische Schwelle für Winkelgeschwindigkeit der Kamera in Grad/Sekunde. */
    public static final double ROTATION_CRITICAL_DEG_PER_SEC = 90.0;

    /** Warnschwelle für Horizontneigung (Roll) in Grad. */
    public static final double ROLL_WARN_DEGREES = 10.0;

    /** Warnschwelle für Linearbeschleunigung in m/s². */
    public static final double ACCEL_WARN_MPS2 = 4.0;

    /** Warnschwelle für Effektintensitäten wie Kamerawackeln oder Stroboskoplicht. */
    public static final float EFFECT_WARN_INTENSITY = 0.5f;

    /** Mindestpunktzahl für eine als komfortabel eingestufte Szene. */
    public static final int COMFORTABLE_MIN_SCORE = 70;

    private static final int PENALTY_INFO = 5;
    private static final int PENALTY_WARNING = 15;
    private static final int PENALTY_CRITICAL = 35;

    /** Erzeugt einen Analysator. */
    public XrSceneComfortAnalyzer() {
    }

    /** Schweregrad eines Komfortbefunds. */
    public enum Severity {
        /** Hinweis ohne akutes Risiko. */
        INFO,
        /** Spürbares Risiko, sollte entschärft werden. */
        WARNING,
        /** Hohes Übelkeitsrisiko. */
        CRITICAL
    }

    /**
     * Zeitgestempelter Kameraschlüsselpunkt.
     *
     * @param timeSeconds Zeitpunkt in Sekunden (&ge; 0)
     * @param pose        Kamerapose
     */
    public record CameraKeyframe(double timeSeconds, XrPose pose) {

        /**
         * Prüft Zeitpunkt und Pose.
         *
         * @param timeSeconds Zeitpunkt (&ge; 0)
         * @param pose        Kamerapose
         */
        public CameraKeyframe {
            if (!Double.isFinite(timeSeconds) || timeSeconds < 0.0) {
                throw new IllegalArgumentException("Ungültiger Zeitpunkt: " + timeSeconds);
            }
            Objects.requireNonNull(pose, "pose");
        }
    }

    /**
     * Effekt-Stichprobe (z. B. {@code "shake"}, {@code "strobe"}, {@code "flash"}).
     *
     * @param timeSeconds Zeitpunkt in Sekunden (&ge; 0)
     * @param kind        Effektart
     * @param intensity   normierte Intensität (&ge; 0)
     */
    public record EffectSample(double timeSeconds, String kind, float intensity) {

        /**
         * Prüft die Stichprobe.
         *
         * @param timeSeconds Zeitpunkt (&ge; 0)
         * @param kind        Effektart (nicht leer)
         * @param intensity   Intensität (&ge; 0)
         */
        public EffectSample {
            if (!Double.isFinite(timeSeconds) || timeSeconds < 0.0) {
                throw new IllegalArgumentException("Ungültiger Zeitpunkt: " + timeSeconds);
            }
            Objects.requireNonNull(kind, "kind");
            if (kind.isBlank()) {
                throw new IllegalArgumentException("Effektart darf nicht leer sein");
            }
            if (!Float.isFinite(intensity) || intensity < 0.0f) {
                throw new IllegalArgumentException("Ungültige Effektintensität: " + intensity);
            }
        }
    }

    /**
     * Einzelne Komfortwarnung mit Zeitspanne.
     *
     * @param severity     Schweregrad
     * @param code         maschinenlesbarer Diagnosecode
     * @param message      verständliche Beschreibung
     * @param startSeconds Beginn in Sekunden
     * @param endSeconds   Ende in Sekunden
     */
    public record ComfortWarning(Severity severity, String code, String message,
                                 double startSeconds, double endSeconds) {
    }

    /**
     * Gesamtbewertung einer Szene.
     *
     * @param score       Komfortpunktzahl im Bereich {@code 0..100}
     * @param warnings    gefundene Warnungen
     * @param comfortable {@code true}, wenn die Szene komfortabel ist
     */
    public record ComfortReport(int score, List<ComfortWarning> warnings, boolean comfortable) {

        /**
         * Kopiert die Warnungsliste unveränderlich.
         *
         * @param score       Komfortpunktzahl
         * @param warnings    Warnungen
         * @param comfortable Komforturteil
         */
        public ComfortReport {
            warnings = List.copyOf(warnings);
        }
    }

    /**
     * Bewertet Kamerafahrt und Effekte einer Szene.
     *
     * @param keyframes streng aufsteigend sortierte Kameraschlüsselpunkte
     * @param effects   Effekt-Stichproben der Szene
     * @return Komfortbericht
     * @throws IllegalArgumentException wenn Schlüsselpunkte nicht streng aufsteigend sortiert sind
     */
    public ComfortReport analyze(List<CameraKeyframe> keyframes, List<EffectSample> effects) {
        Objects.requireNonNull(keyframes, "keyframes");
        Objects.requireNonNull(effects, "effects");
        List<ComfortWarning> warnings = new ArrayList<>();

        Vector3f prevVel = null;
        double prevDt = 0.0;
        for (int i = 1; i < keyframes.size(); i++) {
            CameraKeyframe a = keyframes.get(i - 1);
            CameraKeyframe b = keyframes.get(i);
            double dt = b.timeSeconds() - a.timeSeconds();
            if (!(dt > 0.0)) {
                throw new IllegalArgumentException(
                        "Kameraschlüsselpunkte müssen streng aufsteigend sortiert sein");
            }
            double degPerSec = angleBetweenDegrees(a.pose(), b.pose()) / dt;
            if (degPerSec > ROTATION_CRITICAL_DEG_PER_SEC) {
                warnings.add(new ComfortWarning(Severity.CRITICAL, "FAST_ROTATION",
                        "Kritisch schnelle Kamerarotation (" + Math.round(degPerSec) + "°/s).",
                        a.timeSeconds(), b.timeSeconds()));
            } else if (degPerSec > ROTATION_WARN_DEG_PER_SEC) {
                warnings.add(new ComfortWarning(Severity.WARNING, "FAST_ROTATION",
                        "Schnelle Kamerarotation (" + Math.round(degPerSec) + "°/s).",
                        a.timeSeconds(), b.timeSeconds()));
            }

            double rollDeg = rollDegrees(b.pose());
            if (rollDeg > ROLL_WARN_DEGREES) {
                warnings.add(new ComfortWarning(Severity.WARNING, "HORIZON_ROLL",
                        "Gekippter Horizont (" + Math.round(rollDeg) + "°).",
                        b.timeSeconds(), b.timeSeconds()));
            }

            Vector3f vel = new Vector3f(
                    b.pose().px() - a.pose().px(),
                    b.pose().py() - a.pose().py(),
                    b.pose().pz() - a.pose().pz()).div((float) dt);
            if (prevVel != null) {
                double accel = vel.distance(prevVel) / (0.5 * (dt + prevDt));
                if (accel > ACCEL_WARN_MPS2) {
                    warnings.add(new ComfortWarning(Severity.WARNING, "HIGH_ACCELERATION",
                            "Hohe Kamerabeschleunigung (" + String.format(Locale.ROOT, "%.1f", accel)
                                    + " m/s²).",
                            a.timeSeconds(), b.timeSeconds()));
                }
            }
            prevVel = vel;
            prevDt = dt;
        }

        for (EffectSample effect : effects) {
            if (effect.intensity() >= EFFECT_WARN_INTENSITY) {
                Severity severity = effect.intensity() >= 0.85f ? Severity.CRITICAL : Severity.WARNING;
                warnings.add(new ComfortWarning(severity, "INTENSE_EFFECT",
                        "Starker Effekt '" + effect.kind() + "' (Intensität " + effect.intensity() + ").",
                        effect.timeSeconds(), effect.timeSeconds()));
            }
        }

        int penalty = 0;
        boolean hasCritical = false;
        for (ComfortWarning w : warnings) {
            penalty += switch (w.severity()) {
                case INFO -> PENALTY_INFO;
                case WARNING -> PENALTY_WARNING;
                case CRITICAL -> {
                    hasCritical = true;
                    yield PENALTY_CRITICAL;
                }
            };
        }
        int score = Math.max(0, 100 - penalty);
        boolean comfortable = score >= COMFORTABLE_MIN_SCORE && !hasCritical;
        return new ComfortReport(score, warnings, comfortable);
    }

    private static double angleBetweenDegrees(XrPose a, XrPose b) {
        double dot = Math.abs(a.qx() * b.qx() + a.qy() * b.qy() + a.qz() * b.qz() + a.qw() * b.qw());
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, dot)));
    }

    private static double rollDegrees(XrPose pose) {
        Quaternionf q = new Quaternionf(pose.qx(), pose.qy(), pose.qz(), pose.qw());
        Vector3f right = q.transform(new Vector3f(1.0f, 0.0f, 0.0f));
        Vector3f up = q.transform(new Vector3f(0.0f, 1.0f, 0.0f));
        return Math.abs(Math.toDegrees(Math.atan2(right.y, up.y)));
    }
}
