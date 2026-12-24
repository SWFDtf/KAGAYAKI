package de.swfdtf.graphics.stage3d;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Veraenderlicher Zustand der 3D-Buehne. Skript, Steuerung und Physik schreiben ihn, der Renderer liest ihn.
 * Einheiten sind Meter, +Y ist oben, Gierwinkel 0 blickt nach -Z, Winkel in Grad. Kennt keine Grafikschnittstelle.
 */
public final class Stage3D {

    /** Ein platziertes Objekt ({@code spawn3d}). */
    public static final class Instance {
        private final String id;
        private final String object;
        private final Vector3f position = new Vector3f();
        private final Vector3f rotation = new Vector3f();
        private float scale = 1;
        private boolean visible = true;
        private String colorHex = "";
        private String animation = "";
        private float animationSeconds;

        private Instance(String id, String object) {
            this.id = id;
            this.object = object;
        }

        /**
         * Eindeutiger Name.
         *
         * @return id
         */
        public String id() {
            return id;
        }

        /**
         * Name der Vorlage.
         *
         * @return Vorlagenname
         */
        public String object() {
            return object;
        }

        /**
         * Fusspunkt (Mitte der Grundflaeche), veraenderlich.
         *
         * @return Position
         */
        public Vector3f position() {
            return position;
        }

        /**
         * Drehung um X, Y, Z in Grad, veraenderlich.
         *
         * @return Drehung
         */
        public Vector3f rotation() {
            return rotation;
        }

        /**
         * Zusaetzliche Skalierung zur Vorlage.
         *
         * @return Faktor
         */
        public float scale() {
            return scale;
        }

        /**
         * Setzt die Skalierung.
         *
         * @param value Faktor
         */
        public void setScale(float value) {
            scale = value;
        }

        /**
         * Sichtbarkeit; unsichtbare Objekte blockieren auch nicht.
         *
         * @return {@code true}, wenn sichtbar
         */
        public boolean visible() {
            return visible;
        }

        /**
         * Blendet ein oder aus.
         *
         * @param value sichtbar
         */
        public void setVisible(boolean value) {
            visible = value;
        }

        /**
         * Farbton, der die Vorlage ueberschreibt; leer ohne.
         *
         * @return {@code #rrggbb} oder leer
         */
        public String colorHex() {
            return colorHex;
        }

        /**
         * Setzt den Farbton.
         *
         * @param value {@code #rrggbb} oder leer
         */
        public void setColorHex(String value) {
            colorHex = value;
        }

        /**
         * Laufende Animation oder leer.
         *
         * @return Name
         */
        public String animation() {
            return animation;
        }

        /**
         * Zeit in der laufenden Animation.
         *
         * @return Sekunden
         */
        public float animationSeconds() {
            return animationSeconds;
        }

        /**
         * Wechselt oder stellt die Animation.
         *
         * @param name    Name oder leer
         * @param seconds Zeit darin
         */
        public void setAnimation(String name, float seconds) {
            animation = name;
            animationSeconds = seconds;
        }
    }

    /** Punktlicht; hoechstens {@link #MAX_POINT_LIGHTS} wirken.
     *
     * @param id       Name
     * @param x        Position X
     * @param y        Position Y
     * @param z        Position Z
     * @param colorHex Farbe
     * @param strength Helligkeit
     * @param range    Reichweite in Metern
     */
    public record PointLight(String id, float x, float y, float z, String colorHex, float strength, float range) {
    }

    /** Sonne mit Schattenwurf.
     *
     * @param dirX     Richtung, in die das Licht faellt, X
     * @param dirY     Y
     * @param dirZ     Z
     * @param colorHex Farbe
     * @param strength Helligkeit; 0 schaltet sie aus
     * @param shadows  Schatten werfen
     */
    public record Sun(float dirX, float dirY, float dirZ, String colorHex, float strength, boolean shadows) {
    }

    /** Achsenparalleler Kasten fuer die Debug-Ansicht.
     *
     * @param minX kleinstes X
     * @param minY kleinstes Y
     * @param minZ kleinstes Z
     * @param maxX groesstes X
     * @param maxY groesstes Y
     * @param maxZ groesstes Z
     */
    public record DebugBox(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
    }

    /** Hoechstzahl wirksamer Punktlichter. */
    public static final int MAX_POINT_LIGHTS = 8;

    private final Map<String, Object3D> objects = new LinkedHashMap<>();
    private final Map<String, Instance> instances = new LinkedHashMap<>();
    private final Map<String, PointLight> lights = new LinkedHashMap<>();
    private List<DebugBox> debugBoxes = List.of();
    private final Vector3f cameraPosition = new Vector3f(0, 1.7f, 5);
    private float cameraYaw;
    private float cameraPitch;
    private float fovDegrees = 70;
    private Sun sun = new Sun(-0.4f, -1, -0.3f, "#fff4e0", 1, true);
    private String ambientHex = "#505868";
    private String skyHex = "#87a8d0";
    private String skyTexture = "";
    private String fogHex = "#87a8d0";
    private float fogDensity;
    private boolean bloom;
    private boolean active;
    private long revision;

    /** Leere, ausgeblendete Buehne mit Sonne und Himmelsfarbe als Anfangswerten. */
    public Stage3D() {
    }

    /**
     * Registriert oder ersetzt eine Vorlage.
     *
     * @param object Vorlage
     */
    public void define(Object3D object) {
        objects.put(object.name(), object);
        revision++;
    }

    /**
     * Platziert ein Objekt; eine vorhandene id wird ersetzt. Die Buehne wird dadurch sichtbar.
     *
     * @param id     Name
     * @param object Vorlagenname
     * @param x      Position X
     * @param y      Position Y
     * @param z      Position Z
     * @return das neue Objekt
     */
    public Instance spawn(String id, String object, float x, float y, float z) {
        Instance instance = new Instance(id, object);
        instance.position.set(x, y, z);
        Object3D definition = objects.get(object);
        if (definition != null) {
            instance.animation = definition.animation();
        }
        instances.put(id, instance);
        active = true;
        revision++;
        return instance;
    }

    /**
     * Entfernt ein Objekt.
     *
     * @param id Name
     */
    public void remove(String id) {
        if (instances.remove(id) != null) {
            revision++;
        }
    }

    /** Leert Objekte und Lichter und blendet die Buehne aus; Vorlagen bleiben. */
    public void clear() {
        instances.clear();
        lights.clear();
        active = false;
        revision++;
    }

    /**
     * Vorlage.
     *
     * @param name Name
     * @return Vorlage oder {@code null}
     */
    public Object3D object(String name) {
        return objects.get(name);
    }

    /**
     * Platziertes Objekt.
     *
     * @param id Name
     * @return Objekt oder {@code null}
     */
    public Instance instance(String id) {
        return instances.get(id);
    }

    /**
     * Platzierte Objekte in Einfuegereihenfolge.
     *
     * @return Kopie der Liste
     */
    public List<Instance> instances() {
        return new ArrayList<>(instances.values());
    }

    /**
     * Setzt oder ersetzt ein Punktlicht.
     *
     * @param light Licht
     */
    public void setLight(PointLight light) {
        lights.put(light.id(), light);
    }

    /**
     * Entfernt ein Punktlicht.
     *
     * @param id Name
     * @return {@code true}, wenn es eines gab
     */
    public boolean removeLight(String id) {
        return lights.remove(id) != null;
    }

    /**
     * Punktlichter.
     *
     * @return Kopie der Liste
     */
    public List<PointLight> lights() {
        return new ArrayList<>(lights.values());
    }

    /**
     * Augenposition der Kamera, veraenderlich.
     *
     * @return Position
     */
    public Vector3f cameraPosition() {
        return cameraPosition;
    }

    /**
     * Gierwinkel.
     *
     * @return Grad
     */
    public float cameraYaw() {
        return cameraYaw;
    }

    /**
     * Nickwinkel, positiv blickt nach oben.
     *
     * @return Grad
     */
    public float cameraPitch() {
        return cameraPitch;
    }

    /**
     * Dreht die Kamera.
     *
     * @param yaw   Gierwinkel
     * @param pitch Nickwinkel
     */
    public void setCameraAngles(float yaw, float pitch) {
        cameraYaw = yaw;
        cameraPitch = pitch;
    }

    /**
     * Senkrechter Oeffnungswinkel.
     *
     * @return Grad
     */
    public float fovDegrees() {
        return fovDegrees;
    }

    /**
     * Setzt den Oeffnungswinkel.
     *
     * @param degrees Grad
     */
    public void setFovDegrees(float degrees) {
        fovDegrees = degrees;
    }

    /**
     * Sonne.
     *
     * @return Sonne
     */
    public Sun sun() {
        return sun;
    }

    /**
     * Setzt die Sonne.
     *
     * @param value Sonne
     */
    public void setSun(Sun value) {
        sun = value;
    }

    /**
     * Umgebungslicht.
     *
     * @return {@code #rrggbb}
     */
    public String ambientHex() {
        return ambientHex;
    }

    /**
     * Setzt das Umgebungslicht.
     *
     * @param hex {@code #rrggbb}
     */
    public void setAmbientHex(String hex) {
        ambientHex = hex;
    }

    /**
     * Himmelsfarbe.
     *
     * @return {@code #rrggbb}
     */
    public String skyHex() {
        return skyHex;
    }

    /**
     * Himmelsbild.
     *
     * @return Asset-Pfad oder leer
     */
    public String skyTexture() {
        return skyTexture;
    }

    /**
     * Setzt den Himmel.
     *
     * @param hex     Farbe
     * @param texture Panoramabild oder leer
     */
    public void setSky(String hex, String texture) {
        skyHex = hex;
        skyTexture = texture;
    }

    /**
     * Nebelfarbe.
     *
     * @return {@code #rrggbb}
     */
    public String fogHex() {
        return fogHex;
    }

    /**
     * Nebeldichte; 0 ist aus.
     *
     * @return Dichte
     */
    public float fogDensity() {
        return fogDensity;
    }

    /**
     * Setzt den Nebel.
     *
     * @param hex     Farbe
     * @param density Dichte
     */
    public void setFog(String hex, float density) {
        fogHex = hex;
        fogDensity = density;
    }

    /**
     * Ueberstrahlen heller Flaechen.
     *
     * @return an oder aus
     */
    public boolean bloom() {
        return bloom;
    }

    /**
     * Schaltet Bloom.
     *
     * @param value an oder aus
     */
    public void setBloom(boolean value) {
        bloom = value;
    }

    /**
     * Wo die Oberkante eines Objekts auf dem Bild liegt, z. B. fuer eine Sprechblase.
     *
     * @param id     Objekt
     * @param width  Breite der Flaeche
     * @param height Hoehe der Flaeche
     * @return x, y (0 oben links, auch ausserhalb der Flaeche) oder leer, wenn es fehlt, unsichtbar ist oder hinter
     *         der Kamera liegt
     */
    public float[] screenTop(String id, float width, float height) {
        Instance instance = instance(id);
        if (instance == null || !instance.visible()) {
            return new float[0];
        }
        Object3D object = object(instance.object());
        if (object == null && Stage3DBuiltins.FIGURE.equals(instance.object())) {
            object = Stage3DBuiltins.figure();
        }
        if (object == null) {
            return new float[0];
        }
        Vector3f rel = new Vector3f(instance.position()).add(0, object.sizeY() * object.scale() * instance.scale(), 0)
                .sub(cameraPosition())
                .rotateY((float) Math.toRadians(-cameraYaw()))
                .rotateX((float) Math.toRadians(-cameraPitch()));
        if (rel.z > -0.1f) {
            return new float[0];
        }
        float scale = -rel.z * (float) Math.tan(Math.toRadians(fovDegrees()) / 2);
        return new float[] {(rel.x / (scale * width / height) + 1) * width / 2, (1 - rel.y / scale) * height / 2};
    }

    /**
     * Ob die Buehne gezeichnet wird.
     *
     * @return {@code true}, wenn sichtbar
     */
    public boolean active() {
        return active;
    }

    /**
     * Blendet die Buehne ein oder aus.
     *
     * @param value sichtbar
     */
    public void setActive(boolean value) {
        active = value;
    }

    /**
     * Zaehler fuer Aenderungen an Vorlagen und Objektbestand, fuer Zwischenspeicher.
     *
     * @return Stand
     */
    public long revision() {
        return revision;
    }

    /**
     * Kollisionskaesten, die der Renderer als Linien zeigt; leer ohne Debug-Ansicht. Nicht Teil des Spielstands.
     *
     * @return Kaesten
     */
    public List<DebugBox> debugBoxes() {
        return debugBoxes;
    }

    /**
     * Setzt die angezeigten Kollisionskaesten.
     *
     * @param boxes Kaesten
     */
    public void setDebugBoxes(List<DebugBox> boxes) {
        debugBoxes = List.copyOf(boxes);
    }
}
