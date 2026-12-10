package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Cinemachine-artiger Framing-Transposer mit Dead-Zone und Soft-Zone ({@code #1639}).
 *
 * <p>Der Transposer verschiebt eine {@link VirtualCamera} (nur die Position, die Orientierung bleibt) so, dass das
 * Ziel relativ zu zwei Bildschirmzonen liegt. Alle Zonen sind Halbausdehnungen in normierten Bildschirmkoordinaten
 * ({@code −1..1}, Bildmitte {@code 0}):</p>
 * <ul>
 *   <li><b>Dead-Zone:</b> Bewegt sich das Ziel innerhalb, bleibt die Kamera <em>bitgenau</em> unverändert (es wird
 *       dasselbe {@link VirtualCamera.State}-Objekt zurückgegeben).</li>
 *   <li><b>Soft-Zone:</b> Zwischen Dead- und Soft-Zonen-Rand wird die Kamera mit der Dämpfungskonstante
 *       ({@code 1 − e^(−dt/damping)}, bildratenunabhängig) nachgeführt, bis das Ziel wieder am Dead-Zone-Rand
 *       liegt.</li>
 *   <li><b>Außerhalb der Soft-Zone</b> wird hart abgeklemmt: Der Anteil jenseits des Soft-Zonen-Rands wird in
 *       demselben Tick ungedämpft nachgeholt, das Ziel liegt danach höchstens auf dem Soft-Zonen-Rand.</li>
 * </ul>
 *
 * <p>Die Look-Ahead-Prädiktion verschiebt den Zielpunkt um {@code geglättete Geschwindigkeit · lookAheadTime}
 * (Betrag auf {@link Settings#maxLookAhead()} geklemmt); die Geschwindigkeit wird aus aufeinanderfolgenden
 * Zielpositionen gewonnen und mit {@link Settings#lookAheadSmoothing()} (Sekunden) geglättet.</p>
 */
public final class FramingTransposer {

    /**
     * Parameter des Transposers.
     *
     * @param deadHalfWidth      Dead-Zone-Halbbreite {@code 0..1}
     * @param deadHalfHeight     Dead-Zone-Halbhöhe {@code 0..1}
     * @param softHalfWidth      Soft-Zone-Halbbreite ({@code ≥ deadHalfWidth}, {@code ≤ 1})
     * @param softHalfHeight     Soft-Zone-Halbhöhe ({@code ≥ deadHalfHeight}, {@code ≤ 1})
     * @param dampingX           Dämpfungskonstante horizontal in Sekunden ({@code 0} = sofort)
     * @param dampingY           Dämpfungskonstante vertikal in Sekunden ({@code 0} = sofort)
     * @param aspect             Seitenverhältnis des Bildes
     * @param lookAheadTime      Vorausschauzeit in Sekunden ({@code 0} = aus)
     * @param lookAheadSmoothing Glättungszeit der Geschwindigkeit in Sekunden ({@code 0} = ungeglättet)
     * @param maxLookAhead       größte Look-Ahead-Strecke in Metern
     */
    public record Settings(double deadHalfWidth, double deadHalfHeight, double softHalfWidth, double softHalfHeight,
                           double dampingX, double dampingY, double aspect, double lookAheadTime,
                           double lookAheadSmoothing, double maxLookAhead) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei Zonen außerhalb {@code [0, 1]}, Soft-Zone kleiner als Dead-Zone,
         *                                  negativen Zeiten oder nicht positivem Seitenverhältnis
         */
        public Settings {
            if (deadHalfWidth < 0.0 || deadHalfHeight < 0.0 || softHalfWidth < deadHalfWidth
                    || softHalfHeight < deadHalfHeight || softHalfWidth > 1.0 || softHalfHeight > 1.0
                    || dampingX < 0.0 || dampingY < 0.0 || !(aspect > 0.0) || lookAheadTime < 0.0
                    || lookAheadSmoothing < 0.0 || maxLookAhead < 0.0) {
                throw new IllegalArgumentException("Ungültige Framing-Parameter");
            }
        }
    }

    private final Settings settings;
    private VirtualCamera.State state;
    private Vec3 previousTarget;
    private Vec3 smoothedVelocity = Vec3.ZERO;

    /**
     * Erzeugt einen Transposer.
     *
     * @param settings Parameter
     * @param initial  Anfangszustand der Kamera (Orientierung, Sichtfeld und DoF bleiben erhalten)
     */
    public FramingTransposer(Settings settings, VirtualCamera.State initial) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.state = Objects.requireNonNull(initial, "initial");
    }

    /**
     * Liefert den aktuellen Kamerazustand.
     *
     * @return Zustand
     */
    public VirtualCamera.State state() {
        return state;
    }

    /**
     * Liefert die normierte Bildschirmposition eines Weltpunkts für den aktuellen Zustand.
     *
     * @param point Weltpunkt
     * @return {@code {x, y}} in {@code −1..1} oder {@code null}, wenn der Punkt hinter der Kamera liegt
     */
    public double[] screenPosition(Vec3 point) {
        Vec3 c = state.rotation().inverseRotate(point.sub(state.position()));
        double depth = -c.z();
        if (depth <= 1e-9) {
            return null;
        }
        double tanY = Math.tan(Math.toRadians(state.fovDegrees()) * 0.5);
        return new double[]{c.x() / (depth * tanY * settings.aspect()), c.y() / (depth * tanY)};
    }

    /**
     * Führt die Kamera um einen Zeitschritt nach.
     *
     * @param target Zielposition (Welt)
     * @param dt     Zeitschritt in Sekunden
     * @return neuer Kamerazustand; dasselbe Objekt wie zuvor, wenn die Kamera nicht bewegt wurde
     */
    public VirtualCamera.State update(Vec3 target, double dt) {
        Vec3 velocity = previousTarget != null && dt > 0.0 ? target.sub(previousTarget).scale(1.0 / dt) : Vec3.ZERO;
        previousTarget = target;
        double blend = settings.lookAheadSmoothing() <= 0.0 || dt <= 0.0 ? 1.0
                : 1.0 - Math.exp(-dt / settings.lookAheadSmoothing());
        smoothedVelocity = smoothedVelocity.lerp(velocity, blend);
        Vec3 look = smoothedVelocity.scale(settings.lookAheadTime());
        double lookLength = look.length();
        if (lookLength > settings.maxLookAhead() && lookLength > 0.0) {
            look = look.scale(settings.maxLookAhead() / lookLength);
        }
        Vec3 aim = target.add(look);

        Quat rotation = state.rotation();
        Vec3 c = rotation.inverseRotate(aim.sub(state.position()));
        double depth = -c.z();
        if (depth <= 1e-9) {
            return state;
        }
        double tanY = Math.tan(Math.toRadians(state.fovDegrees()) * 0.5);
        double tanX = tanY * settings.aspect();
        double shiftX = axisShift(c.x() / (depth * tanX), settings.deadHalfWidth(), settings.softHalfWidth(),
                settings.dampingX(), dt);
        double shiftY = axisShift(c.y() / (depth * tanY), settings.deadHalfHeight(), settings.softHalfHeight(),
                settings.dampingY(), dt);
        if (shiftX == 0.0 && shiftY == 0.0) {
            return state;
        }
        Vec3 move = rotation.rotate(new Vec3(shiftX * depth * tanX, shiftY * depth * tanY, 0.0));
        state = new VirtualCamera.State(state.position().add(move), rotation, state.fovDegrees(),
                state.focusDistance(), state.aperture());
        return state;
    }

    /**
     * Normierte Verschiebung einer Achse: {@code 0} in der Dead-Zone, gedämpfter Anteil in der Soft-Zone, voller
     * Anteil jenseits der Soft-Zone.
     */
    private static double axisShift(double n, double dead, double soft, double damping, double dt) {
        double a = Math.abs(n);
        if (a <= dead) {
            return 0.0;
        }
        double total = a - dead;
        double hard = Math.max(0.0, a - soft);
        double alpha = damping <= 0.0 || dt <= 0.0 ? (damping <= 0.0 ? 1.0 : 0.0) : 1.0 - Math.exp(-dt / damping);
        double applied = hard + (total - hard) * alpha;
        return Math.copySign(applied, n);
    }
}
