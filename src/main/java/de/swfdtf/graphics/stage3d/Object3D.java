package de.swfdtf.graphics.stage3d;

/**
 * Vorlage aus {@code object3d <name>:}; beliebig oft platzierbar.
 *
 * @param name           Name
 * @param shape          Grundform
 * @param meshPath       Asset-Pfad zu {@code .gltf}/{@code .glb}, leer ausser bei {@link Shape#MESH}
 * @param sizeX          Breite (Grundformen); Durchmesser bei Kugel und Zylinder
 * @param sizeY          Hoehe
 * @param sizeZ          Tiefe
 * @param texture        Asset-Pfad oder leer
 * @param colorHex       Grundfarbe {@code #rrggbb}
 * @param textureRepeat  Wiederholungen der Textur je Welteinheit
 * @param scale          Skalierung
 * @param solid          blockiert beim Begehen
 * @param dynamic        von der Physik bewegt
 * @param mass           Masse fuer die Physik
 * @param onClickLabel   Sprungziel beim Anklicken oder leer
 * @param animation      beim Platzieren laufende Animation oder leer
 */
public record Object3D(String name, Shape shape, String meshPath, float sizeX, float sizeY, float sizeZ,
                       String texture, String colorHex, float textureRepeat, float scale, boolean solid,
                       boolean dynamic, float mass, String onClickLabel, String animation) {

    /** Grundform einer Vorlage. */
    public enum Shape {
        /** glTF-Modell. */
        MESH,
        /** Quader. */
        BOX,
        /** Kugel. */
        SPHERE,
        /** Zylinder. */
        CYLINDER,
        /** Waagerechte Flaeche. */
        PLANE,
        /** Aufrechtes Bild, das sich um die Hochachse zur Kamera dreht. */
        BILLBOARD
    }

    /**
     * Quader mit Standardwerten.
     *
     * @param name Name
     * @return Vorlage, 1 x 1 x 1, weiss, fest
     */
    public static Object3D box(String name) {
        return new Object3D(name, Shape.BOX, "", 1, 1, 1, "", "#ffffff", 1, 1, true, false, 1, "", "");
    }
}
