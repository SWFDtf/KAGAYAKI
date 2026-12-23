package de.swfdtf.graphics;

/**
 * Projektion von Quest-Zielen in das 2D-HUD ({@code #1777}, CPU): Ziele vor der Kamera werden an den Bildrand
 * elliptisch geklemmt. Ziele hinter der Kamera ({@code w < 0}) werden nicht gespiegelt in die Mitte projiziert,
 * sondern kleben am unteren Rand. Ein Höhen-Indikator zeigt {@code ↑} oder {@code ↓}.
 */
public final class WaypointEdgeClamp {

    /** Pfeil für ein Ziel oberhalb des Beobachters. */
    public static final String ARROW_UP = "\u2191";

    /** Pfeil für ein Ziel unterhalb des Beobachters. */
    public static final String ARROW_DOWN = "\u2193";

    private static final double EPSILON = 1e-9;

    private WaypointEdgeClamp() {
    }

    /**
     * Ergebnis einer Platzierung im HUD.
     *
     * @param x            Bildschirm-X in Pixeln (Ursprung oben links)
     * @param y            Bildschirm-Y in Pixeln
     * @param onScreen     {@code true}, wenn das Ziel direkt im sichtbaren Bereich liegt
     * @param behindCamera {@code true}, wenn das Ziel hinter der Kamera liegt
     * @param heightArrow  {@link #ARROW_UP}, {@link #ARROW_DOWN} oder leer bei gleicher Höhe
     */
    public record Placement(double x, double y, boolean onScreen, boolean behindCamera, String heightArrow) {
    }

    /**
     * Platziert ein Ziel anhand seiner Clip-Koordinaten im HUD.
     *
     * @param clipX        Clip-X des Ziels
     * @param clipY        Clip-Y des Ziels
     * @param clipW        Clip-W des Ziels (negativ oder null bedeutet hinter der Kamera)
     * @param screenWidth  Breite des HUD in Pixeln ({@code > 0})
     * @param screenHeight Höhe des HUD in Pixeln ({@code > 0})
     * @param margin       Randabstand in Pixeln ({@code >= 0}, kleiner als die halbe Ausdehnung)
     * @param heightDelta  Höhendifferenz Ziel minus Beobachter in Welteinheiten
     * @return Platzierung im HUD
     * @throws IllegalArgumentException wenn Größen oder Rand ungültig sind
     */
    public static Placement place(double clipX, double clipY, double clipW, double screenWidth,
            double screenHeight, double margin, double heightDelta) {
        if (!(screenWidth > 0.0) || !(screenHeight > 0.0) || !(margin >= 0.0)
                || margin * 2.0 >= Math.min(screenWidth, screenHeight)) {
            throw new IllegalArgumentException("ungültige HUD-Größe oder Rand");
        }
        String arrow = heightDelta > 0.0 ? ARROW_UP : heightDelta < 0.0 ? ARROW_DOWN : "";
        double cx = screenWidth / 2.0;
        double cy = screenHeight / 2.0;
        double left = margin;
        double right = screenWidth - margin;
        double top = margin;
        double bottom = screenHeight - margin;

        if (clipW <= 0.0) {
            double nx = clipX / Math.max(Math.abs(clipW), EPSILON);
            double x = Math.clamp((Math.clamp(nx, -1.0, 1.0) * 0.5 + 0.5) * screenWidth, left, right);
            return new Placement(x, bottom, false, true, arrow);
        }

        double sx = (clipX / clipW * 0.5 + 0.5) * screenWidth;
        double sy = (0.5 - clipY / clipW * 0.5) * screenHeight;
        if (sx >= left && sx <= right && sy >= top && sy <= bottom) {
            return new Placement(sx, sy, true, false, arrow);
        }

        double rx = cx - margin;
        double ry = cy - margin;
        double dx = sx - cx;
        double dy = sy - cy;
        double scale = 1.0 / Math.sqrt((dx / rx) * (dx / rx) + (dy / ry) * (dy / ry));
        return new Placement(cx + dx * scale, cy + dy * scale, false, false, arrow);
    }
}
