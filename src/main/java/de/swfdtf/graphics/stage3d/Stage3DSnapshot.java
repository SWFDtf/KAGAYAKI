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
 * @param world        Stand des Begehens, {@code null} in Staenden ohne
 */
public record Stage3DSnapshot(List<Node> nodes, List<Stage3D.PointLight> lights, Camera camera, Stage3D.Sun sun,
                              String ambientHex, String skyHex, String skyTexture, String fogHex, float fogDensity,
                              boolean bloom, boolean active, List<Transition> transitions, World world) {

    /** Eine Ausloesezone ({@code zone3d}).
     *
     * @param id    Name
     * @param x     Mitte der Grundflaeche X
     * @param y     Unterkante
     * @param z     Mitte Z
     * @param width Breite (X)
     * @param height Hoehe
     * @param depth Tiefe (Z)
     * @param label Sprungziel
     */
    public record Zone(String id, float x, float y, float z, float width, float height, float depth, String label) {
    }

    /** Ein Physikkoerper in Bewegung.
     *
     * @param id Objekt-id
     * @param vx Geschwindigkeit X
     * @param vy Y
     * @param vz Z
     * @param x  Lage nach dem letzten Schritt, X
     * @param y  Y
     * @param z  Z
     */
    public record Body(String id, float vx, float vy, float vz, float x, float y, float z) {
    }

    /** Stand des Begehens.
     *
     * @param exploring     Steuerung aktiv
     * @param camera        {@code first}, {@code third} oder leer (Projekteinstellung)
     * @param yaw           Blick: Gierwinkel
     * @param pitch         Blick: Nickwinkel
     * @param verticalSpeed Fallgeschwindigkeit der Figur
     * @param accumulator   noch nicht gerechnete Zeit
     * @param zones         Ausloesezonen
     * @param inside        Zonen, in denen die Figur steht (loesen nicht erneut aus)
     * @param path          Wegpunkte beim Hinlaufen, abwechselnd x und z
     * @param stuck         Schritte ohne Fortschritt beim Hinlaufen
     * @param home          Startpunkt der Figur (x, y, z) oder leer
     * @param bodies        Physikkoerper
     * @param room          id des Raummodells oder leer
     */
    public record World(boolean exploring, String camera, float yaw, float pitch, float verticalSpeed,
                        double accumulator, List<Zone> zones, List<String> inside, List<Float> path, int stuck,
                        List<Float> home, List<Body> bodies, String room) {
        /** Kopiert die Listen; fehlende werden leer. */
        public World {
            camera = camera != null ? camera : "";
            room = room != null ? room : "";
            zones = zones != null ? List.copyOf(zones) : List.of();
            inside = inside != null ? List.copyOf(inside) : List.of();
            path = path != null ? List.copyOf(path) : List.of();
            home = home != null ? List.copyOf(home) : List.of();
            bodies = bodies != null ? List.copyOf(bodies) : List.of();
        }
    }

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

    /**
     * Kopie mit anderem Kamerastand und Begeh-Stand.
     *
     * @param view  Kamera
     * @param state Stand des Begehens
     * @return neuer Stand
     */
    public Stage3DSnapshot with(Camera view, World state) {
        return new Stage3DSnapshot(nodes, lights, view, sun, ambientHex, skyHex, skyTexture, fogHex, fogDensity,
                bloom, active, transitions, state);
    }
}
