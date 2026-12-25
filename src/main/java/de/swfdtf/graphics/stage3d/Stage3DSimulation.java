package de.swfdtf.graphics.stage3d;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Macht die {@link Stage3D} begehbar: Figur, beide Kameras, Kollision, Physik, Ausloesezonen, Anklicken,
 * Hinlaufen, Touch und Debug-Flugkamera. Rechnet in festen Zeitschritten und ist damit deterministisch.
 */
public final class Stage3DSimulation {

    /** Fester Zeitschritt in Sekunden. */
    public static final float STEP = 1f / 60;
    /** id der Spielfigur. */
    public static final String PLAYER = "player";
    /** Vorlage der eingebauten Figur, die der Renderer erzeugt. */
    public static final String FIGURE = "@figure";

    static final float RADIUS = 0.3f;
    static final float HEIGHT = 1.8f;
    static final float STEP_HEIGHT = 0.35f;
    private static final float EYE = 1.65f;
    private static final float PIVOT = 1.5f;
    private static final float REACH = 2;
    /** Absprung fuer gut 1 m Hoehe. */
    private static final float JUMP_SPEED = (float) Math.sqrt(2 * Stage3DPhysics.GRAVITY);
    private static final float SPRINT = 1.7f;
    private static final int MAX_STEPS = 8;
    private static final float FALL_LIMIT = -30;
    private static final float MAX_PITCH = 80;
    private static final float TAP_SECONDS = 0.3f;
    private static final float DRAG_PIXELS = 10;

    /** Ein aufliegender Finger. */
    private static final class Touch {
        private float startX;
        private float startY;
        private float x;
        private float y;
        private double since;
        private boolean stick;
        private boolean dragged;
    }

    private final Stage3D stage;
    private final Stage3DColliders colliders = new Stage3DColliders();
    private final Stage3DPhysics physics = new Stage3DPhysics();
    private final java.util.Set<String> extraClickable = new java.util.HashSet<>();
    private final List<String> clicked = new java.util.ArrayList<>();
    private final List<String> enteredZones = new java.util.ArrayList<>();
    private final Map<String, Stage3DSnapshot.Zone> zones = new LinkedHashMap<>();
    private final Set<String> inside = new LinkedHashSet<>();
    private final List<Float> path = new ArrayList<>();
    private final Map<Long, Touch> touches = new LinkedHashMap<>();
    private final Vector3f home = new Vector3f();
    private boolean homeSet;
    private Stage3DSettings settings = Stage3DSettings.defaults();
    private boolean exploring;
    private String camera = "";
    private float yaw;
    private float pitch;
    private float verticalSpeed;
    private double accumulator;
    private int stuck;
    private double clock;
    private float speedOverride;
    private boolean sprinting;
    private boolean jumpQueued;
    /** id des Modells, das den Raum bildet ({@code scene3d} mit Modell); es zaehlt immer nach Dreiecken. */
    private String room = "";
    private boolean debug;
    private boolean ownsBoxes;
    private final Vector3f flyPosition = new Vector3f();
    private float flyYaw;
    private float flyPitch;
    private Stage3DSnapshot.Camera gameCamera;

    /**
     * Simulation fuer eine Buehne.
     *
     * @param stage Buehne
     */
    public Stage3DSimulation(Stage3D stage) {
        this.stage = stage;
    }

    /**
     * Projektschalter.
     *
     * @param value Schalter
     */
    public void configure(Stage3DSettings value) {
        settings = value;
    }

    /**
     * Projektschalter.
     *
     * @return Schalter
     */
    public Stage3DSettings settings() {
        return settings;
    }

    /**
     * Quelle der Modelldreiecke; ohne sie zaehlt die Kastengroesse der Vorlage.
     *
     * @param source Quelle
     */
    public void setMeshes(Stage3DMeshes source) {
        colliders.setMeshes(source);
    }

    /**
     * Laufgeschwindigkeit aus {@code wasd3d_init speed}; 0 nimmt die Projekteinstellung.
     *
     * @param value m/s
     */
    public void setSpeed(float value) {
        speedOverride = value;
    }

    /**
     * Ob die Steuerung an die Buehne uebergeben ist.
     *
     * @return {@code true} waehrend des Erkundens
     */
    public boolean exploring() {
        return exploring;
    }

    /**
     * Wirksamer Kameramodus.
     *
     * @return {@code first} oder {@code third}
     */
    public String cameraMode() {
        return camera.isEmpty() ? settings.camera() : camera;
    }

    /**
     * Beginnt das Erkunden; die Blickrichtung kommt von der aktuellen Kamera.
     *
     * @param mode {@code first}, {@code third} oder leer: die zuletzt gewaehlte, sonst die Projekteinstellung
     */
    public void explore(String mode) {
        if (!mode.isEmpty()) {
            camera = mode;
        }
        if (!exploring) {
            path.clear();
            touches.clear();
        }
        exploring = true;
        if (!debug) {
            // camera3d vor explore3d bestimmt die Blickrichtung.
            yaw = stage.cameraYaw();
            pitch = clamp(stage.cameraPitch(), -MAX_PITCH, MAX_PITCH);
        }
        stage.setActive(true);
        ensurePlayer();
        follow(shapes());
    }

    /** Wechselt beim Erkunden zwischen Ich- und Third-Person. */
    public void toggleCamera() {
        if (exploring) {
            camera = "third".equals(cameraMode()) ? "first" : "third";
            follow(shapes());
        }
    }

    /** Beendet das Erkunden; Figur und Kamera bleiben stehen. */
    public void stop() {
        exploring = false;
        path.clear();
        touches.clear();
        animatePlayer("idle");
    }

    /**
     * Setzt oder ersetzt eine Ausloesezone.
     *
     * @param zone Zone
     */
    public void zone(Stage3DSnapshot.Zone zone) {
        zones.put(zone.id(), zone);
        inside.remove(zone.id());
    }

    /**
     * Entfernt eine Zone.
     *
     * @param id Name
     * @return {@code true}, wenn es sie gab
     */
    public boolean removeZone(String id) {
        inside.remove(id);
        return zones.remove(id) != null;
    }

    /**
     * Zonen in Anlegereihenfolge.
     *
     * @return Kopie
     */
    public List<Stage3DSnapshot.Zone> zones() {
        return List.copyOf(zones.values());
    }

    /**
     * Neuer Raum: Zonen, Koerper und Wege verfallen; das Erkunden laeuft weiter.
     *
     * @param modelId id des Modells, das den ganzen Raum bildet, oder leer
     */
    public void roomChanged(String modelId) {
        room = modelId;
        zones.clear();
        inside.clear();
        path.clear();
        touches.clear();
        physics.clear();
        homeSet = false;
        verticalSpeed = 0;
        accumulator = 0;
        stuck = 0;
    }

    /** Vergisst aufliegende Zeiger, etwa solange ein Menue offen ist. */
    public void releasePointers() {
        touches.clear();
    }

    /** Alles auf Anfang (neues Spiel). */
    public void reset() {
        roomChanged("");
        exploring = false;
        camera = "";
        yaw = 0;
        pitch = 0;
    }

    /**
     * Ein Bild: Eingaben sofort, Bewegung und Physik in festen Schritten.
     *
     * @param seconds vergangene Zeit
     * @param walking ob die Figur gerade gesteuert werden darf
     * @param input   Eingaben
     * @return Sprungziel aus Klick oder Zone, sonst {@code null}
     */
    public String update(float seconds, boolean walking, Stage3DInput input) {
        if (!stage.active()) {
            clearBoxes();
            return null;
        }
        boolean steer = exploring && walking;
        if (exploring) {
            ensurePlayer();
        }
        clock += seconds;
        String label = null;
        float forward = 0;
        float right = 0;
        if (debug) {
            fly(seconds, input);
            touches.clear();
        } else if (steer) {
            look(input.lookYaw(), input.lookPitch());
            label = pointers(input);
            if (label == null && input.interact()) {
                label = interact();
            }
            forward = input.forward();
            right = input.right();
            sprinting = input.sprint();
            jumpQueued |= input.jump();
            for (Touch touch : touches.values()) {
                if (touch.stick) {
                    float reach = input.viewHeight() * 0.1f;
                    forward -= clamp((touch.y - touch.startY) / reach, -1, 1);
                    right += clamp((touch.x - touch.startX) / reach, -1, 1);
                }
            }
        } else {
            touches.clear();
            jumpQueued = false;
        }
        accumulator += Math.max(0, seconds);
        int steps = 0;
        // Ein Hauch Toleranz, damit 60 Bilder genau 60 Schritte sind.
        while (label == null && accumulator >= STEP - 1e-6 && steps++ < MAX_STEPS) {
            accumulator -= STEP;
            label = step(steer && !debug, clamp(forward, -1, 1), clamp(right, -1, 1));
        }
        if (steps > MAX_STEPS) {
            accumulator = 0;
        }
        present(steer);
        return label;
    }

    private List<Stage3DColliders.Shape> shapes() {
        List<Stage3DColliders.Shape> shapes =
                colliders.collect(stage, settings.mesh(), PLAYER, room, extraClickable);
        if (!settings.physics()) {
            shapes.forEach(s -> s.dynamic = false);
        }
        return shapes;
    }

    private void ensurePlayer() {
        if (stage.instance(PLAYER) != null) {
            return;
        }
        Vector3f eye = stage.cameraPosition();
        float floor = Stage3DColliders.ground(shapes(), eye.x, eye.z, RADIUS, eye.y);
        Stage3D.Instance player = stage.spawn(PLAYER, stage.object(PLAYER) != null ? PLAYER : FIGURE, eye.x,
                floor == Float.NEGATIVE_INFINITY ? 0 : floor, eye.z);
        player.rotation().y = yaw + 180;
        player.setAnimation("idle", 0);
    }

    private String step(boolean steer, float forward, float right) {
        if (!steer && !settings.physics()) {
            // Reine Kulisse: nichts zu rechnen.
            return null;
        }
        List<Stage3DColliders.Shape> shapes = shapes();
        List<Stage3DColliders.Shape> moving = new ArrayList<>();
        List<Stage3DColliders.Shape> statics = new ArrayList<>();
        for (Stage3DColliders.Shape shape : shapes) {
            if (shape.solid) {
                (shape.dynamic ? moving : statics).add(shape);
            }
        }
        if (!moving.isEmpty()) {
            physics.step(stage, statics, moving, STEP);
        }
        Stage3D.Instance player = stage.instance(PLAYER);
        if (!steer || player == null) {
            return null;
        }
        // Nach der Physik neu erfassen: die Koerper stehen jetzt anderswo.
        if (!moving.isEmpty()) {
            shapes = shapes();
        }
        walk(player, shapes, forward, right);
        return enteredZone(player.position());
    }

    private void walk(Stage3D.Instance player, List<Stage3DColliders.Shape> shapes, float forward, float right) {
        Vector3f pos = player.position();
        float speed = (speedOverride > 0 ? speedOverride : settings.speed()) * (sprinting ? SPRINT : 1);
        double radians = Math.toRadians(yaw);
        float sin = (float) StrictMath.sin(radians);
        float cos = (float) StrictMath.cos(radians);
        float dx = -sin * forward + cos * right;
        float dz = -cos * forward - sin * right;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        if (length > 0.05f) {
            path.clear();
            if (length > 1) {
                dx /= length;
                dz /= length;
            }
        } else if (!path.isEmpty()) {
            float tx = path.get(0) - pos.x;
            float tz = path.get(1) - pos.z;
            float rest = (float) Math.sqrt(tx * tx + tz * tz);
            float scale = Math.min(1, rest / (speed * STEP)) / Math.max(rest, 1e-5f);
            dx = tx * scale;
            dz = tz * scale;
        } else {
            dx = 0;
            dz = 0;
        }
        float x = pos.x;
        float z = pos.z;
        pos.x += dx * speed * STEP;
        pos.z += dz * speed * STEP;
        boolean wants = dx != 0 || dz != 0;
        Stage3DColliders.pushOut(shapes, pos, RADIUS, pos.y + STEP_HEIGHT, pos.y + HEIGHT);
        if (settings.physics()) {
            physics.push(shapes.stream().filter(s -> s.dynamic).toList(), pos, RADIUS, STEP_HEIGHT, HEIGHT, speed);
            Stage3DColliders.pushOut(shapes, pos, RADIUS, pos.y + STEP_HEIGHT, pos.y + HEIGHT);
        }
        fall(pos, shapes);
        if (!path.isEmpty()) {
            double moved = Math.hypot(pos.x - x, pos.z - z);
            stuck = moved < speed * STEP * 0.2 && Math.hypot(path.get(0) - pos.x, path.get(1) - pos.z) > 0.1
                    ? stuck + 1 : 0;
            if (Math.hypot(path.get(0) - pos.x, path.get(1) - pos.z) < 0.1) {
                path.subList(0, 2).clear();
            } else if (stuck > 60) {
                path.clear();
                stuck = 0;
            }
        }
        if (wants) {
            player.rotation().y = (float) Math.toDegrees(StrictMath.atan2(dx, dz));
        }
        animatePlayer(wants ? "walk" : "idle");
    }

    private void fall(Vector3f pos, List<Stage3DColliders.Shape> shapes) {
        if (!homeSet) {
            home.set(pos);
            homeSet = true;
        }
        float ground = shapes.stream().noneMatch(s -> s.solid) ? 0
                : Stage3DColliders.ground(shapes, pos.x, pos.z, RADIUS * 0.7f, pos.y + STEP_HEIGHT);
        boolean grounded = verticalSpeed == 0;
        if (jumpQueued && grounded && ground != Float.NEGATIVE_INFINITY && pos.y - ground < 0.01f) {
            verticalSpeed = JUMP_SPEED;
            grounded = false;
        }
        // Erst ein fester Schritt verbraucht den Druck; ein Bild kann ohne Schritt bleiben.
        jumpQueued = false;
        verticalSpeed -= Stage3DPhysics.GRAVITY * STEP;
        float next = pos.y + verticalSpeed * STEP;
        if (ground != Float.NEGATIVE_INFINITY && (next <= ground || grounded && pos.y - ground <= STEP_HEIGHT)) {
            pos.y = ground;
            verticalSpeed = 0;
        } else {
            pos.y = next;
        }
        if (pos.y < FALL_LIMIT) {
            pos.set(home);
            verticalSpeed = 0;
        }
    }

    private String enteredZone(Vector3f feet) {
        String label = null;
        for (Stage3DSnapshot.Zone zone : zones.values()) {
            boolean in = Math.abs(feet.x - zone.x()) <= zone.width() / 2
                    && Math.abs(feet.z - zone.z()) <= zone.depth() / 2
                    && feet.y + HEIGHT > zone.y() && feet.y < zone.y() + zone.height();
            if (!in) {
                inside.remove(zone.id());
            } else if (label == null && inside.add(zone.id())) {
                label = zone.label();
                enteredZones.add(zone.id());
            }
        }
        return label;
    }

    private void animatePlayer(String name) {
        Stage3D.Instance player = stage.instance(PLAYER);
        if (player != null && !name.equals(player.animation())
                && (player.animation().isEmpty() || "idle".equals(player.animation())
                || "walk".equals(player.animation()))) {
            player.setAnimation(name, 0);
        }
    }

    /** Kamera, Sichtbarkeit und Debug-Kaesten nach den Schritten. */
    private void present(boolean steer) {
        List<Stage3DColliders.Shape> shapes = exploring || debug ? shapes() : List.of();
        if (exploring) {
            if (!steer) {
                animatePlayer("idle");
            }
            follow(shapes);
        }
        if (debug) {
            if (exploring) {
                gameCamera = camera();
            }
            stage.cameraPosition().set(flyPosition);
            stage.setCameraAngles(flyYaw, flyPitch);
            boxes(shapes);
        }
    }

    private void follow(List<Stage3DColliders.Shape> shapes) {
        Stage3D.Instance player = stage.instance(PLAYER);
        if (player == null) {
            return;
        }
        Vector3f feet = player.position();
        stage.setCameraAngles(yaw, pitch);
        boolean third = "third".equals(cameraMode());
        player.setVisible(third);
        if (!third) {
            stage.cameraPosition().set(feet.x, feet.y + EYE, feet.z);
            return;
        }
        Vector3f pivot = new Vector3f(feet.x, feet.y + PIVOT, feet.z);
        Vector3f back = direction(yaw, pitch).negate();
        float distance = settings.distance();
        for (Stage3DColliders.Shape shape : shapes) {
            if (shape.solid && !shape.dynamic) {
                distance = Math.min(distance, Stage3DColliders.ray(shape, pivot, back) - 0.2f);
            }
        }
        stage.cameraPosition().set(pivot).fma(Math.max(0.1f, distance), back);
    }

    private static Vector3f direction(float yaw, float pitch) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        return new Vector3f((float) (-StrictMath.sin(y) * StrictMath.cos(p)), (float) StrictMath.sin(p),
                (float) (-StrictMath.cos(y) * StrictMath.cos(p)));
    }

    private void look(float deltaYaw, float deltaPitch) {
        yaw = (yaw + deltaYaw) % 360;
        pitch = clamp(pitch + deltaPitch, -MAX_PITCH, MAX_PITCH);
    }

    private String pointers(Stage3DInput input) {
        String label = null;
        float degrees = 120 / input.viewHeight();
        for (Stage3DInput.Pointer p : input.pointers()) {
            if (p.phase() == Stage3DInput.Phase.DOWN) {
                Touch touch = new Touch();
                touch.startX = p.x();
                touch.startY = p.y();
                touch.x = p.x();
                touch.y = p.y();
                touch.since = clock;
                touch.stick = !"tap".equals(settings.touch()) && p.x() < input.viewWidth() * 0.4f
                        && p.y() > input.viewHeight() * 0.5f && touches.values().stream().noneMatch(t -> t.stick);
                touches.put(p.id(), touch);
                continue;
            }
            Touch touch = touches.get(p.id());
            if (touch == null) {
                continue;
            }
            float dx = p.x() - touch.x;
            float dy = p.y() - touch.y;
            touch.x = p.x();
            touch.y = p.y();
            boolean wasDragged = touch.dragged;
            touch.dragged |= Math.hypot(p.x() - touch.startX, p.y() - touch.startY) > DRAG_PIXELS;
            if (touch.dragged && !touch.stick) {
                // Die ersten Pixel bis zur Schwelle zaehlen mit.
                look(-(wasDragged ? dx : p.x() - touch.startX) * degrees,
                        -(wasDragged ? dy : p.y() - touch.startY) * degrees);
            }
            if (p.phase() == Stage3DInput.Phase.UP) {
                touches.remove(p.id());
                // Ausserhalb der Flaeche (schwarze Balken) gibt es nichts anzutippen.
                if (!touch.dragged && clock - touch.since <= TAP_SECONDS && label == null
                        && p.x() >= 0 && p.x() <= input.viewWidth()) {
                    label = tap(p.x(), p.y(), input.viewWidth(), input.viewHeight());
                }
            }
        }
        return label;
    }

    private String tap(float x, float y, float width, float height) {
        float tan = (float) StrictMath.tan(Math.toRadians(stage.fovDegrees()) / 2);
        Vector3f ray = new Vector3f((2 * x / width - 1) * tan * width / height, (1 - 2 * y / height) * tan, -1)
                .normalize()
                .rotateX((float) Math.toRadians(stage.cameraPitch()))
                .rotateY((float) Math.toRadians(stage.cameraYaw()));
        Vector3f eye = stage.cameraPosition();
        List<Stage3DColliders.Shape> shapes = shapes();
        float best = Float.POSITIVE_INFINITY;
        Stage3DColliders.Shape hit = null;
        for (Stage3DColliders.Shape shape : shapes) {
            float distance = Stage3DColliders.ray(shape, eye, ray);
            if (distance < best) {
                best = distance;
                hit = shape;
            }
        }
        if (hit != null && hit.clickable) {
            path.clear();
            return clickLabel(hit.id);
        }
        Stage3D.Instance player = stage.instance(PLAYER);
        if ("stick".equals(settings.touch()) || player == null) {
            return null;
        }
        if (hit == null) {
            // Ohne Boden: die Ebene y = 0 treffen.
            if (ray.y >= -1e-3f) {
                return null;
            }
            best = -eye.y / ray.y;
        }
        Vector3f goal = new Vector3f(eye).fma(best, ray);
        walkTo(goal.x, goal.z);
        return null;
    }

    private String clickLabel(String id) {
        clicked.add(id);
        String label = stage.object(stage.instance(id).object()).onClickLabel();
        return label.isEmpty() ? null : label;
    }

    /**
     * Ids, die auch ohne {@code onclick}-Label anklickbar sind.
     *
     * @param ids Instanz-Ids
     */
    public void setExtraClickable(java.util.Set<String> ids) {
        extraClickable.clear();
        extraClickable.addAll(ids);
    }

    /**
     * Seit dem letzten Aufruf angeklickte oder benutzte Instanzen.
     *
     * @return Ids
     */
    public List<String> takeClicked() {
        return take(clicked);
    }

    /**
     * Seit dem letzten Aufruf betretene Zonen.
     *
     * @return Zonen-Ids
     */
    public List<String> takeEnteredZones() {
        return take(enteredZones);
    }

    private static List<String> take(List<String> events) {
        if (events.isEmpty()) {
            return List.of();
        }
        List<String> out = List.copyOf(events);
        events.clear();
        return out;
    }

    /**
     * Laeuft um Hindernisse zum Punkt (auch durch Antippen ausgeloest).
     *
     * @param x Ziel X
     * @param z Ziel Z
     */
    public void walkTo(float x, float z) {
        Stage3D.Instance player = stage.instance(PLAYER);
        path.clear();
        stuck = 0;
        if (player != null) {
            List<Stage3DColliders.Shape> statics = shapes().stream().filter(s -> s.solid && !s.dynamic).toList();
            path.addAll(new Stage3DPath(statics, RADIUS).find(player.position(), x, z));
        }
    }

    private String interact() {
        String found = target();
        return found.isEmpty() ? null : clickLabel(found);
    }

    /**
     * Anklickbares Objekt, das {@code E} jetzt ausloesen wuerde.
     *
     * @return id oder leer (auch ausserhalb des Erkundens)
     */
    public String target() {
        Stage3D.Instance player = stage.instance(PLAYER);
        if (player == null || !exploring || !stage.active()) {
            return "";
        }
        Vector3f feet = player.position();
        List<Stage3DColliders.Shape> shapes = shapes();
        Stage3DColliders.Shape aimed = underCrosshair(shapes);
        if (aimed != null && aimed.clickable && reachOf(aimed, feet) <= REACH) {
            return aimed.id;
        }
        Vector3f forward = direction(yaw, 0);
        float best = REACH;
        String found = "";
        for (Stage3DColliders.Shape shape : shapes) {
            if (!shape.clickable) {
                continue;
            }
            float distance = reachOf(shape, feet);
            float cx = (shape.minX + shape.maxX) / 2 - feet.x;
            float cz = (shape.minZ + shape.maxZ) / 2 - feet.z;
            boolean ahead = cx * forward.x + cz * forward.z >= 0.3f * (float) Math.sqrt(cx * cx + cz * cz);
            if (ahead && distance <= best) {
                best = distance;
                found = shape.id;
            }
        }
        return found;
    }

    // Erstes Objekt unter der Bildmitte.
    private Stage3DColliders.Shape underCrosshair(List<Stage3DColliders.Shape> shapes) {
        Vector3f eye = stage.cameraPosition();
        Vector3f ray = direction(stage.cameraYaw(), stage.cameraPitch());
        float best = Float.POSITIVE_INFINITY;
        Stage3DColliders.Shape hit = null;
        for (Stage3DColliders.Shape shape : shapes) {
            float distance = Stage3DColliders.ray(shape, eye, ray);
            if (distance < best) {
                best = distance;
                hit = shape;
            }
        }
        return hit;
    }

    private static float reachOf(Stage3DColliders.Shape shape, Vector3f feet) {
        float dx = Math.max(shape.minX, Math.min(shape.maxX, feet.x)) - feet.x;
        float dz = Math.max(shape.minZ, Math.min(shape.maxZ, feet.z)) - feet.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Virtueller Stick zum Zeichnen.
     *
     * @return Start x, y und Knauf x, y oder leer
     */
    public float[] stick() {
        for (Touch touch : touches.values()) {
            if (touch.stick && touch.dragged) {
                return new float[] {touch.startX, touch.startY, touch.x, touch.y};
            }
        }
        return new float[0];
    }

    // ---- Debug ----

    /**
     * Ob die Debug-Ansicht mit Flugkamera laeuft.
     *
     * @return {@code true} im Debug
     */
    public boolean debug() {
        return debug;
    }

    /**
     * Schaltet Debug-Ansicht: Kollisionskaesten und freie Flugkamera. Die Flugkamera wird nie gespeichert.
     *
     * @param value an oder aus
     */
    public void setDebug(boolean value) {
        if (value == debug) {
            return;
        }
        debug = value;
        if (value) {
            gameCamera = camera();
            flyPosition.set(stage.cameraPosition());
            flyYaw = stage.cameraYaw();
            flyPitch = stage.cameraPitch();
            boxes(shapes());
        } else {
            stage.cameraPosition().set(gameCamera.x(), gameCamera.y(), gameCamera.z());
            stage.setCameraAngles(gameCamera.yaw(), gameCamera.pitch());
            gameCamera = null;
            clearBoxes();
        }
    }

    private Stage3DSnapshot.Camera camera() {
        Vector3f eye = stage.cameraPosition();
        return new Stage3DSnapshot.Camera(eye.x, eye.y, eye.z, stage.cameraYaw(), stage.cameraPitch(),
                stage.fovDegrees());
    }

    private void fly(float seconds, Stage3DInput input) {
        flyYaw = (flyYaw + input.lookYaw()) % 360;
        flyPitch = clamp(flyPitch + input.lookPitch(), -89, 89);
        float degrees = 120 / input.viewHeight();
        for (Stage3DInput.Pointer p : input.pointers()) {
            Touch touch = touches.computeIfAbsent(p.id(), id -> {
                Touch t = new Touch();
                t.x = p.x();
                t.y = p.y();
                return t;
            });
            flyYaw -= (p.x() - touch.x) * degrees;
            flyPitch = clamp(flyPitch - (p.y() - touch.y) * degrees, -89, 89);
            touch.x = p.x();
            touch.y = p.y();
            if (p.phase() == Stage3DInput.Phase.UP) {
                touches.remove(p.id());
            }
        }
        Vector3f forward = direction(flyYaw, flyPitch);
        Vector3f side = direction(flyYaw - 90, 0);
        flyPosition.fma(input.forward() * 6 * seconds, forward).fma(input.right() * 6 * seconds, side);
        flyPosition.y += input.up() * 4 * seconds;
    }

    private void boxes(List<Stage3DColliders.Shape> shapes) {
        List<Stage3D.DebugBox> boxes = new ArrayList<>();
        for (Stage3DColliders.Shape s : shapes) {
            boxes.add(new Stage3D.DebugBox(s.minX, s.bottom, s.minZ, s.maxX, s.top, s.maxZ));
        }
        for (Stage3DSnapshot.Zone z : zones.values()) {
            boxes.add(new Stage3D.DebugBox(z.x() - z.width() / 2, z.y(), z.z() - z.depth() / 2,
                    z.x() + z.width() / 2, z.y() + z.height(), z.z() + z.depth() / 2));
        }
        Stage3D.Instance player = stage.instance(PLAYER);
        if (player != null) {
            Vector3f p = player.position();
            boxes.add(new Stage3D.DebugBox(p.x - RADIUS, p.y, p.z - RADIUS, p.x + RADIUS, p.y + HEIGHT,
                    p.z + RADIUS));
        }
        stage.setDebugBoxes(boxes);
        ownsBoxes = true;
    }

    private void clearBoxes() {
        if (ownsBoxes) {
            stage.setDebugBoxes(List.of());
            ownsBoxes = false;
        }
    }

    /**
     * Koordinaten fuer die Debug-Anzeige.
     *
     * @return Kamera und Figur
     */
    public String debugText() {
        Vector3f eye = stage.cameraPosition();
        Stage3D.Instance player = stage.instance(PLAYER);
        String figure = player == null ? "" : String.format(Locale.ROOT, "%nFigur %.2f %.2f %.2f",
                player.position().x, player.position().y, player.position().z);
        return String.format(Locale.ROOT, "Kamera %.2f %.2f %.2f  Gier %.0f  Nick %.0f", eye.x, eye.y, eye.z,
                stage.cameraYaw(), stage.cameraPitch()) + figure;
    }

    /**
     * Aktuelle Lage als kopierbare vJava-Zeilen: in der Flugkamera die Kamera, sonst die Figur.
     *
     * @return vJava
     */
    public String vjavaLine() {
        Stage3D.Instance player = stage.instance(PLAYER);
        if (debug || player == null) {
            Vector3f eye = stage.cameraPosition();
            Vector3f at = direction(stage.cameraYaw(), stage.cameraPitch()).add(eye);
            return String.format(Locale.ROOT, "camera3d move %.2f %.2f %.2f%ncamera3d look_at %.2f %.2f %.2f",
                    eye.x, eye.y, eye.z, at.x, at.y, at.z);
        }
        Vector3f p = player.position();
        return String.format(Locale.ROOT, "spawn3d punkt cube at %.2f %.2f %.2f", p.x, p.y, p.z);
    }

    // ---- Speichern ----

    /**
     * Ergaenzt den Buehnenstand um das Begehen; die Debug-Flugkamera wird durch die Spielkamera ersetzt.
     *
     * @param base Stand der Buehne
     * @return vollstaendiger Stand
     */
    public Stage3DSnapshot capture(Stage3DSnapshot base) {
        List<Stage3DSnapshot.Body> bodies = new ArrayList<>();
        physics.bodies.forEach((id, b) -> {
            if (!Float.isNaN(b.last.x)) {
                bodies.add(new Stage3DSnapshot.Body(id, b.velocity.x, b.velocity.y, b.velocity.z, b.last.x,
                        b.last.y, b.last.z));
            }
        });
        List<Float> start = homeSet ? List.of(home.x, home.y, home.z) : List.of();
        return base.with(gameCamera != null ? gameCamera : base.camera(), new Stage3DSnapshot.World(exploring,
                camera, yaw, pitch, verticalSpeed, accumulator, zones(), List.copyOf(inside), path, stuck, start,
                bodies, room));
    }

    /**
     * Stellt den Begeh-Stand wieder her.
     *
     * @param world Stand oder {@code null} (alter Spielstand)
     */
    public void restore(Stage3DSnapshot.World world) {
        reset();
        if (debug) {
            gameCamera = camera();
        }
        if (world == null) {
            return;
        }
        room = world.room();
        exploring = world.exploring();
        camera = world.camera();
        yaw = world.yaw();
        pitch = world.pitch();
        verticalSpeed = world.verticalSpeed();
        accumulator = world.accumulator();
        world.zones().forEach(z -> zones.put(z.id(), z));
        inside.addAll(world.inside());
        path.addAll(world.path().subList(0, world.path().size() & ~1));
        stuck = world.stuck();
        if (world.home().size() == 3) {
            home.set(world.home().get(0), world.home().get(1), world.home().get(2));
            homeSet = true;
        }
        for (Stage3DSnapshot.Body saved : world.bodies()) {
            Stage3DPhysics.Body body = new Stage3DPhysics.Body();
            body.velocity.set(saved.vx(), saved.vy(), saved.vz());
            body.last.set(saved.x(), saved.y(), saved.z());
            physics.bodies.put(saved.id(), body);
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
