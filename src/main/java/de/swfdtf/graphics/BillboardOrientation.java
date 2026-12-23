package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.Comparator;

/**
 * Billboard-Ausrichtung (voll sphärisch oder an der Y-Achse gesperrt) und Z-Sortierung mit Tie-Breaker für 2.5D
 * ({@code #1669}).
 */
public final class BillboardOrientation {

    /** Art der Ausrichtung. */
    public enum Mode {
        /** Normale zeigt voll zur Kamera. */
        SPHERICAL,
        /** Zylindrisch: Hochachse bleibt Welt-Y, die Normale bleibt horizontal. */
        CYLINDRICAL_Y
    }

    /**
     * Orthonormale Basis eines Billboards.
     *
     * @param right  Rechtsachse
     * @param up     Hochachse
     * @param normal Normale (zur Kamera)
     */
    public record Basis(Vec3 right, Vec3 up, Vec3 normal) {
    }

    /**
     * Sortiereintrag eines Billboards.
     *
     * @param viewDepth Tiefe entlang der Blickachse (größer = weiter weg)
     * @param zBias     Bias; größer zieht die Ebene nach vorn
     * @param id        eindeutige Kennung, entscheidet deckungsgleiche Ebenen
     */
    public record SortKey(double viewDepth, double zBias, long id) {
    }

    /** Zeichenreihenfolge von hinten nach vorn; bei gleicher Tiefe gewinnt (zuletzt) die größere Kennung. */
    public static final Comparator<SortKey> BACK_TO_FRONT = Comparator
            .<SortKey>comparingDouble(k -> k.zBias() - k.viewDepth())
            .thenComparingLong(SortKey::id);

    private BillboardOrientation() {
    }

    /**
     * Berechnet die Basis eines Billboards.
     *
     * @param mode             Ausrichtungsart
     * @param position         Mittelpunkt des Billboards
     * @param camera           Kameraposition
     * @param fallbackForward  Blickrichtung der Kamera; wird genutzt, wenn die Kamera genau darüber steht
     * @return Basis
     */
    public static Basis orient(Mode mode, Vec3 position, Vec3 camera, Vec3 fallbackForward) {
        Vec3 toCamera = camera.sub(position);
        if (mode == Mode.CYLINDRICAL_Y) {
            Vec3 flat = new Vec3(toCamera.x(), 0.0, toCamera.z());
            if (flat.lengthSquared() < 1e-12) {
                flat = new Vec3(-fallbackForward.x(), 0.0, -fallbackForward.z());
            }
            if (flat.lengthSquared() < 1e-12) {
                flat = Vec3.UNIT_Z;
            }
            Vec3 n = flat.normalize();
            return new Basis(Vec3.UNIT_Y.cross(n).normalize(), Vec3.UNIT_Y, n);
        }
        Vec3 n = toCamera.lengthSquared() < 1e-12 ? fallbackForward.negate().normalize() : toCamera.normalize();
        Vec3 ref = Math.abs(n.y()) > 0.999 ? Vec3.UNIT_Z.negate() : Vec3.UNIT_Y;
        Vec3 right = ref.cross(n).normalize();
        return new Basis(right, n.cross(right).normalize(), n);
    }
}
