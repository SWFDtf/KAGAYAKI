package de.swfdtf.graphics;

/**
 * Rutsch- und Skidding-Vektorsteuerung für Eis-Rennen und Curling ({@code #1185}).
 *
 * <p>Die Quergeschwindigkeit zur Blickrichtung klingt mit geringem Seitenhalt exponentiell ab, die Längsgeschwindigkeit
 * bleibt erhalten. Der Driftwinkel ist der Winkel zwischen Geschwindigkeit und Blickrichtung. Stöße zwischen Scheiben
 * übertragen die Geschwindigkeitskomponenten entlang der Stoßnormalen nach dem elastischen Stoßgesetz; bei gleichen
 * Massen tauschen beide Partner diese Komponenten exakt.
 */
public final class SkidDynamics2D {

    private SkidDynamics2D() {
    }

    /**
     * Wendet den seitlichen Halt auf eine Geschwindigkeit an.
     *
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param headingX Blickrichtung X, Einheitsvektor
     * @param headingY Blickrichtung Y, Einheitsvektor
     * @param gripPerSecond Seitenhalt pro Sekunde, nicht negativ; größer bedeutet weniger Rutschen
     * @param dt Schrittweite in Sekunden, nicht negativ
     * @param out Ziel für {@code vx, vy}; wird neu angelegt, wenn null
     * @return neue Geschwindigkeit als Feld {@code vx, vy}
     */
    public static double[] applyLateralGrip(double vx, double vy, double headingX, double headingY,
                                            double gripPerSecond, double dt, double[] out) {
        double forward = vx * headingX + vy * headingY;
        double lateralX = vx - forward * headingX;
        double lateralY = vy - forward * headingY;
        double keep = Math.exp(-gripPerSecond * dt);
        double[] v = out == null ? new double[2] : out;
        v[0] = forward * headingX + lateralX * keep;
        v[1] = forward * headingY + lateralY * keep;
        return v;
    }

    /**
     * Liefert den Driftwinkel zwischen Geschwindigkeit und Blickrichtung.
     *
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param headingX Blickrichtung X, Einheitsvektor
     * @param headingY Blickrichtung Y, Einheitsvektor
     * @return Winkel in Radiant aus {@code [0, π]}; {@code 0} bei ruhender Geschwindigkeit
     */
    public static double driftAngle(double vx, double vy, double headingX, double headingY) {
        double forward = vx * headingX + vy * headingY;
        double lateral = vx * -headingY + vy * headingX;
        if (Math.hypot(forward, lateral) == 0.0) {
            return 0.0;
        }
        return Math.abs(Math.atan2(lateral, forward));
    }

    /**
     * Elastischer Stoß zweier Scheiben entlang einer Normalen; die Geschwindigkeiten werden in place verändert.
     *
     * @param va Geschwindigkeit der ersten Scheibe als {@code vx, vy}
     * @param vb Geschwindigkeit der zweiten Scheibe als {@code vx, vy}
     * @param massA Masse der ersten Scheibe, positiv
     * @param massB Masse der zweiten Scheibe, positiv
     * @param nx Stoßnormale X, von A nach B
     * @param ny Stoßnormale Y, von A nach B
     * @throws IllegalArgumentException bei nicht positiven Massen oder Nullnormale
     */
    public static void elasticCollision(double[] va, double[] vb, double massA, double massB, double nx, double ny) {
        if (massA <= 0.0 || massB <= 0.0) {
            throw new IllegalArgumentException("Massen müssen positiv sein");
        }
        double len = Math.hypot(nx, ny);
        if (len == 0.0) {
            throw new IllegalArgumentException("Stoßnormale darf nicht null sein");
        }
        double ux = nx / len;
        double uy = ny / len;
        double vaN = va[0] * ux + va[1] * uy;
        double vbN = vb[0] * ux + vb[1] * uy;
        double total = massA + massB;
        double newVaN = ((massA - massB) * vaN + 2.0 * massB * vbN) / total;
        double newVbN = ((massB - massA) * vbN + 2.0 * massA * vaN) / total;
        va[0] += (newVaN - vaN) * ux;
        va[1] += (newVaN - vaN) * uy;
        vb[0] += (newVbN - vbN) * ux;
        vb[1] += (newVbN - vbN) * uy;
    }
}
