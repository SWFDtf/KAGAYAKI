package de.swfdtf.graphics.stage3d;

/**
 * Lesende Sicht auf ein platziertes Objekt fuer Skriptausdruecke ({@code s1.y}, {@code s1.position.y}).
 */
public final class Stage3DViews {

    private Stage3DViews() {
    }

    /** Drei Komponenten.
     *
     * @param x X
     * @param y Y
     * @param z Z
     */
    public record Vec(double x, double y, double z) {
    }

    /** Stand eines Objekts zum Lesezeitpunkt.
     *
     * @param x         Position X
     * @param y         Position Y
     * @param z         Position Z
     * @param position  Position
     * @param rotation  Drehung in Grad
     * @param scale     Skalierung
     * @param visible   Sichtbarkeit
     * @param color     Farbton oder leer
     * @param animation laufende Animation oder leer
     */
    public record Node(double x, double y, double z, Vec position, Vec rotation, double scale, boolean visible,
                       String color, String animation) {
    }

    /**
     * Sicht auf ein Objekt.
     *
     * @param instance Objekt
     * @return unveraenderliche Sicht
     */
    public static Node of(Stage3D.Instance instance) {
        Vec position = new Vec(exact(instance.position().x), exact(instance.position().y),
                exact(instance.position().z));
        Vec rotation = new Vec(exact(instance.rotation().x), exact(instance.rotation().y),
                exact(instance.rotation().z));
        return new Node(position.x(), position.y(), position.z(), position, rotation, exact(instance.scale()),
                instance.visible(), instance.colorHex(), instance.animation());
    }

    /** Dezimaldarstellung erhalten, damit {@code s1.scale == 1.2} zutrifft. */
    private static double exact(float value) {
        return Double.parseDouble(Float.toString(value));
    }
}
