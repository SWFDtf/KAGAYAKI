package de.swfdtf.graphics.stage3d;

import java.util.List;

/**
 * Speicherbarer Stand der Buehne fuer Spielstand und Rollback; Vorlagen gehoeren zum Projekt und fehlen hier.
 *
 * @param nodes        platzierte Objekte
 * @param lights       Punktlichter
 * @param camera       Kamera
 * @param sun          Sonne
 * @param ambientHex   Umgebungslicht
 * @param skyHex       Himmelsfarbe
 * @param skyTexture   Himmelsbild oder leer
 * @param fogHex       Nebelfarbe
 * @param fogDensity   Nebeldichte
 * @param bloom        Bloom
 * @param active       Buehne sichtbar
 * @param transitions  laufende Uebergaenge
 */
public record Stage3DSnapshot(List<Node> nodes, List<Stage3D.PointLight> lights, Camera camera, Stage3D.Sun sun,
                              String ambientHex, String skyHex, String skyTexture, String fogHex, float fogDensity,
                              boolean bloom, boolean active, List<Transition> transitions) {

    /** Ein platziertes Objekt.
     *
     * @param id               Name
     * @param object           Vorlagenname
     * @param x                Position X
     * @param y                Position Y
     * @param z                Position Z
     * @param rx               Drehung X
     * @param ry               Drehung Y
     * @param rz               Drehung Z
     * @param scale            Skalierung
     * @param visible          sichtbar
     * @param colorHex         Farbton oder leer
     * @param animation        Animation oder leer
     * @param animationSeconds Zeit darin
     */
    public record Node(String id, String object, float x, float y, float z, float rx, float ry, float rz,
                       float scale, boolean visible, String colorHex, String animation, float animationSeconds) {
    }

    /** Kamerastand.
     *
     * @param x     Position X
     * @param y     Position Y
     * @param z     Position Z
     * @param yaw   Gierwinkel
     * @param pitch Nickwinkel
     * @param fov   Oeffnungswinkel
     */
    public record Camera(float x, float y, float z, float yaw, float pitch, float fov) {
    }

    /** Ein laufender Uebergang.
     *
     * @param target   Objekt-id, leer fuer die Kamera
     * @param property Eigenschaft
     * @param from     Ausgangswerte
     * @param to       Zielwerte
     * @param duration Dauer in Sekunden
     * @param elapsed  vergangene Sekunden
     */
    public record Transition(String target, String property, List<Float> from, List<Float> to, float duration,
                             float elapsed) {
        /** Kopiert die Werte. */
        public Transition {
            from = List.copyOf(from);
            to = List.copyOf(to);
        }
    }

    /** Kopiert die Listen; fehlende (beschaedigter Stand) werden leer. */
    public Stage3DSnapshot {
        nodes = nodes != null ? List.copyOf(nodes) : List.of();
        lights = lights != null ? List.copyOf(lights) : List.of();
        transitions = transitions != null ? List.copyOf(transitions) : List.of();
    }
}
