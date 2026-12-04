package de.swfdtf.graphics;

/**
 * Analytischer Two-Bone-IK-Solver ({@code #1043}) für Ober-/Unterarm- oder Beinpaare per Kosinussatz.
 *
 * <p>Winkel sind Radiant im mathematischen Drehsinn ({@code atan2}). {@code bendSign = +1} legt das Gelenk links
 * der Linie Wurzel→Ziel ab (Kreuzprodukt positiv), {@code -1} rechts davon. Alternativ bestimmt ein Pole-Target die
 * Seite. Ziele außerhalb der Reichweite {@code l1 + l2} werden entlang der Sichtlinie auf gestreckte Haltung
 * geklemmt, Ziele innerhalb von {@code |l1 - l2|} auf die maximal eingeklappte Haltung.</p>
 */
public final class TwoBoneIk2D {

    /**
     * Lösung des Solvers.
     *
     * @param upperAngle Welt-Winkel des Oberknochens
     * @param lowerAngle Winkel des Unterknochens relativ zum Oberknochen
     * @param jointX     Welt-X des Gelenks (Knie/Ellbogen)
     * @param jointY     Welt-Y des Gelenks
     * @param endX       Welt-X des Endpunkts
     * @param endY       Welt-Y des Endpunkts
     * @param reached    {@code true}, wenn das Ziel ohne Klemmung erreicht wird
     */
    public record Solution(double upperAngle, double lowerAngle, double jointX, double jointY,
                           double endX, double endY, boolean reached) {
    }

    private TwoBoneIk2D() {
    }

    /**
     * Löst mit expliziter Beugerichtung.
     *
     * @param rootX    Wurzel-X (Schulter/Hüfte)
     * @param rootY    Wurzel-Y
     * @param upperLen Länge des Oberknochens (&gt; 0)
     * @param lowerLen Länge des Unterknochens (&gt; 0)
     * @param targetX  Ziel-X
     * @param targetY  Ziel-Y
     * @param bendSign {@code +1} oder {@code -1} (siehe Klassenbeschreibung)
     * @return Lösung
     * @throws IllegalArgumentException bei nicht positiven Längen
     */
    public static Solution solve(double rootX, double rootY, double upperLen, double lowerLen,
                                 double targetX, double targetY, int bendSign) {
        if (!(upperLen > 0.0) || !(lowerLen > 0.0)) {
            throw new IllegalArgumentException("Knochenlängen müssen positiv sein");
        }
        double sign = bendSign < 0 ? -1.0 : 1.0;
        double dx = targetX - rootX;
        double dy = targetY - rootY;
        double dist = Math.hypot(dx, dy);
        double base = dist == 0.0 ? 0.0 : Math.atan2(dy, dx);
        double minReach = Math.abs(upperLen - lowerLen);
        double maxReach = upperLen + lowerLen;
        double d = Math.min(Math.max(dist, minReach), maxReach);
        boolean reached = dist >= minReach && dist <= maxReach;
        double cosA = d == 0.0 ? 1.0 : (upperLen * upperLen + d * d - lowerLen * lowerLen) / (2.0 * upperLen * d);
        double cosB = (upperLen * upperLen + lowerLen * lowerLen - d * d) / (2.0 * upperLen * lowerLen);
        double angleA = Math.acos(clamp(cosA));
        double angleB = Math.acos(clamp(cosB));
        double upper = base + sign * angleA;
        double lower = sign * (angleB - Math.PI);
        double jx = rootX + upperLen * Math.cos(upper);
        double jy = rootY + upperLen * Math.sin(upper);
        double ex = jx + lowerLen * Math.cos(upper + lower);
        double ey = jy + lowerLen * Math.sin(upper + lower);
        return new Solution(upper, lower, jx, jy, ex, ey, reached);
    }

    /**
     * Löst mit Pole-Target: das Gelenk liegt auf der Seite der Linie Wurzel→Ziel, auf der der Pole liegt.
     *
     * @param rootX    Wurzel-X
     * @param rootY    Wurzel-Y
     * @param upperLen Länge des Oberknochens
     * @param lowerLen Länge des Unterknochens
     * @param targetX  Ziel-X
     * @param targetY  Ziel-Y
     * @param poleX    Pole-X (Knie-/Ellbogenzielrichtung)
     * @param poleY    Pole-Y
     * @return Lösung
     */
    public static Solution solveWithPole(double rootX, double rootY, double upperLen, double lowerLen,
                                         double targetX, double targetY, double poleX, double poleY) {
        double cross = (targetX - rootX) * (poleY - rootY) - (targetY - rootY) * (poleX - rootX);
        return solve(rootX, rootY, upperLen, lowerLen, targetX, targetY, cross < 0.0 ? -1 : 1);
    }

    private static double clamp(double v) {
        return Math.max(-1.0, Math.min(1.0, v));
    }
}
