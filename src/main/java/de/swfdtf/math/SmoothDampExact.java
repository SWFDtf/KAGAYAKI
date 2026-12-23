package de.swfdtf.math;

/**
 * Exakt integrierter, kritisch gedämpfter Feder-Dämpfer für Skalare, {@link Vec3} und {@link Quat} ({@code #1701}).
 *
 * <p>Anders als die Polynomnäherung in {@link SmoothDamp} verwendet diese Klasse die geschlossene Lösung der
 * kritisch gedämpften Feder mit {@code ω = 2 / smoothTime}: {@code e = exp(−ω·dt)} wird ausgewertet, nicht
 * angenähert. Dadurch ist der Schritt eine Halbgruppe, und die Trajektorie hängt nur von der verstrichenen Zeit ab,
 * nicht von der Aufteilung in Frames.</p>
 *
 * <p>Ohne Anfangsgeschwindigkeit ist die Lösung ohnehin monoton. Mit Anfangsgeschwindigkeit würde die physikalische
 * Feder über das Ziel hinausschwingen; deshalb wird der Wert auf das Ziel geklemmt, sobald er es passiert, und die
 * Geschwindigkeit danach null gesetzt.</p>
 *
 * <p>Quaternionen werden über den Rotationsvektor des Fehlers {@code log(target · q*)} geglättet. Die Abweichung
 * wird entlang des kürzesten Bogens gemessen, Winkelgeschwindigkeiten liegen im Weltraum.</p>
 */
public final class SmoothDampExact {

    private SmoothDampExact() {
    }

    /**
     * Zustand eines skalaren Integrators.
     *
     * @param value    aktueller Wert
     * @param velocity aktuelle Geschwindigkeit
     */
    public record Scalar(double value, double velocity) {
    }

    /**
     * Zustand eines Vektor-Integrators.
     *
     * @param value    aktuelle Position
     * @param velocity aktuelle Geschwindigkeit
     */
    public record Vector(Vec3 value, Vec3 velocity) {
    }

    /**
     * Zustand eines Orientierungs-Integrators.
     *
     * @param orientation aktuelle Orientierung (Einheitsquaternion)
     * @param angularVelocity Winkelgeschwindigkeit im Weltraum in rad/s
     */
    public record Rotation(Quat orientation, Vec3 angularVelocity) {
    }

    /**
     * Ein Schritt einer skalaren, kritisch gedämpften Feder zum Ziel.
     *
     * @param state      aktueller Zustand
     * @param target     Zielwert
     * @param smoothTime Zeitkonstante in Sekunden, positiv
     * @param dt         Zeitschritt in Sekunden, nicht negativ
     * @return neuer Zustand
     */
    public static Scalar step(Scalar state, double target, double smoothTime, double dt) {
        checkArgs(smoothTime, dt);
        double omega = 2.0 / smoothTime;
        double e = StrictMath.exp(-omega * dt);
        double change = state.value() - target;
        double temp = (state.velocity() + omega * change) * dt;
        double velocity = (state.velocity() - omega * temp) * e;
        double value = target + (change + temp) * e;
        if (change * (value - target) < 0.0) {
            return new Scalar(target, 0.0);
        }
        return new Scalar(value, velocity);
    }

    /**
     * Ein Schritt einer kritisch gedämpften Feder für eine 3D-Position.
     *
     * @param state      aktueller Zustand
     * @param target     Zielposition
     * @param smoothTime Zeitkonstante in Sekunden, positiv
     * @param dt         Zeitschritt in Sekunden, nicht negativ
     * @return neuer Zustand
     */
    public static Vector step(Vector state, Vec3 target, double smoothTime, double dt) {
        checkArgs(smoothTime, dt);
        double omega = 2.0 / smoothTime;
        double e = StrictMath.exp(-omega * dt);
        Vec3 change = state.value().sub(target);
        Vec3 temp = state.velocity().addScaled(change, omega).scale(dt);
        Vec3 velocity = state.velocity().addScaled(temp, -omega).scale(e);
        Vec3 value = target.add(change.add(temp).scale(e));
        if (value.sub(target).dot(change) < 0.0) {
            return new Vector(target, Vec3.ZERO);
        }
        return new Vector(value, velocity);
    }

    /**
     * Ein Schritt einer kritisch gedämpften Feder für die Orientierung.
     *
     * <p>Die Abweichung {@code d = target · q*} wird als Rotationsvektor {@code r = log(d)} geglättet; die neue
     * Orientierung ist {@code exp(r')* · target}.</p>
     *
     * @param state      aktueller Zustand
     * @param target     Zielorientierung (Einheitsquaternion)
     * @param smoothTime Zeitkonstante in Sekunden, positiv
     * @param dt         Zeitschritt in Sekunden, nicht negativ
     * @return neuer Zustand
     */
    public static Rotation step(Rotation state, Quat target, double smoothTime, double dt) {
        checkArgs(smoothTime, dt);
        Quat current = state.orientation();
        Quat error = target.mul(current.conjugate()).normalize();
        Vec3 errorVector = log(error);
        Vector spring = step(new Vector(errorVector, state.angularVelocity().negate()), Vec3.ZERO, smoothTime, dt);
        Quat newError = Quat.exp(spring.value());
        Quat newOrientation = newError.conjugate().mul(target).normalize();
        return new Rotation(newOrientation, spring.velocity().negate());
    }

    /**
     * Rotationsvektor (Achse mal Winkel im Bereich {@code [0, π]}) eines Einheitsquaternions auf dem kürzesten Bogen.
     *
     * @param q Einheitsquaternion
     * @return Rotationsvektor
     */
    public static Vec3 log(Quat q) {
        double sign = q.w() < 0.0 ? -1.0 : 1.0;
        double vx = q.x() * sign;
        double vy = q.y() * sign;
        double vz = q.z() * sign;
        double sinHalf = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (sinHalf < 1e-12) {
            return new Vec3(2.0 * vx, 2.0 * vy, 2.0 * vz);
        }
        double angle = 2.0 * Math.atan2(sinHalf, q.w() * sign);
        double k = angle / sinHalf;
        return new Vec3(vx * k, vy * k, vz * k);
    }

    private static void checkArgs(double smoothTime, double dt) {
        if (!(smoothTime > 0.0)) {
            throw new IllegalArgumentException("smoothTime muss positiv sein: " + smoothTime);
        }
        if (dt < 0.0) {
            throw new IllegalArgumentException("dt darf nicht negativ sein: " + dt);
        }
    }
}
