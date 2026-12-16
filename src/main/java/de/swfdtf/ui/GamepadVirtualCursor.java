package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Magnetischer Gamepad-Virtual-Cursor ({@code #1850}): steuert einen optionalen Zeiger per Analogstick für
 * Inventar-Rätsel und Weltkarten.
 *
 * <p>Die Zeigergeschwindigkeit folgt der Stick-Auslenkung ({@code speed * deflection^curve}, Totzone abgezogen und
 * neu skaliert). Über Interaktionszielen greift die Gravitationsdämpfung: Je näher der Zeiger einem Ziel-Rechteck
 * kommt, desto stärker wird die Geschwindigkeit auf {@link #getMinSpeedFactor()} reduziert (glatte Kurve, im Ziel
 * konstant). Die Dämpfung ändert nur die Geschwindigkeit, nie die Richtung; der Zeiger lässt sich jederzeit aus dem
 * Ziel herausbewegen.</p>
 */
public final class GamepadVirtualCursor {

    /** Standardgeschwindigkeit bei voller Auslenkung in logischen Pixeln pro Sekunde. */
    public static final float DEFAULT_SPEED = 900.0f;

    /** Standard-Totzone des Sticks. */
    public static final float DEFAULT_DEAD_ZONE = 0.15f;

    /** Standardradius der Dämpfungszone um ein Ziel. */
    public static final float DEFAULT_MAGNET_RADIUS = 60.0f;

    /** Standardfaktor im Ziel (Restgeschwindigkeit). */
    public static final float DEFAULT_MIN_SPEED_FACTOR = 0.3f;

    private float x;
    private float y;
    private float speed = DEFAULT_SPEED;
    private float deadZone = DEFAULT_DEAD_ZONE;
    private float curve = 1.0f;
    private float magnetRadius = DEFAULT_MAGNET_RADIUS;
    private float minSpeedFactor = DEFAULT_MIN_SPEED_FACTOR;
    private boolean magnetismEnabled = true;
    private Rect2f area = new Rect2f(0.0f, 0.0f, 1920.0f, 1080.0f);
    private List<Rect2f> targets = List.of();
    private Supplier<List<Rect2f>> targetSource;
    private boolean visible = true;

    /** Erzeugt einen Cursor in der Mitte der Standardfläche {@code 1920x1080}. */
    public GamepadVirtualCursor() {
        this.x = area.centerX();
        this.y = area.centerY();
    }

    /**
     * Liefert die X-Position.
     *
     * @return logische X-Koordinate
     */
    public float getX() {
        return x;
    }

    /**
     * Liefert die Y-Position.
     *
     * @return logische Y-Koordinate
     */
    public float getY() {
        return y;
    }

    /**
     * Setzt die Position (wird an die Fläche geklemmt).
     *
     * @param newX X-Koordinate
     * @param newY Y-Koordinate
     */
    public void setPosition(float newX, float newY) {
        this.x = Math.clamp(newX, area.x(), area.right());
        this.y = Math.clamp(newY, area.y(), area.bottom());
    }

    /**
     * Setzt die begehbare Fläche (typisch der logische Canvas).
     *
     * @param newArea Fläche
     */
    public void setArea(Rect2f newArea) {
        this.area = Objects.requireNonNull(newArea, "newArea");
        setPosition(x, y);
    }

    /**
     * Setzt die Geschwindigkeit bei voller Auslenkung.
     *
     * @param pixelsPerSecond Pixel pro Sekunde ({@code > 0})
     */
    public void setSpeed(float pixelsPerSecond) {
        if (!(pixelsPerSecond > 0.0f)) {
            throw new IllegalArgumentException("speed muss > 0 sein: " + pixelsPerSecond);
        }
        this.speed = pixelsPerSecond;
    }

    /**
     * Setzt die Totzone.
     *
     * @param zone Totzone in {@code [0, 1)}
     */
    public void setDeadZone(float zone) {
        if (!(zone >= 0.0f && zone < 1.0f)) {
            throw new IllegalArgumentException("deadZone muss in [0,1) liegen: " + zone);
        }
        this.deadZone = zone;
    }

    /**
     * Setzt den Exponenten der Auslenkungskurve ({@code 1} linear, größer: feinere Kontrolle nahe der Mitte).
     *
     * @param exponent Exponent ({@code >= 1})
     */
    public void setCurve(float exponent) {
        this.curve = Math.max(1.0f, exponent);
    }

    /**
     * Konfiguriert die Gravitationsdämpfung.
     *
     * @param radius         Radius der Dämpfungszone um ein Ziel ({@code >= 0})
     * @param minSpeedFactor Geschwindigkeitsfaktor im Ziel ({@code (0, 1]})
     */
    public void setMagnetism(float radius, float minSpeedFactor) {
        if (radius < 0.0f || !(minSpeedFactor > 0.0f && minSpeedFactor <= 1.0f)) {
            throw new IllegalArgumentException("Ungültige Magnetismus-Parameter: " + radius + ", " + minSpeedFactor);
        }
        this.magnetRadius = radius;
        this.minSpeedFactor = minSpeedFactor;
    }

    /**
     * Liefert den Geschwindigkeitsfaktor im Ziel.
     *
     * @return Faktor in {@code (0, 1]}
     */
    public float getMinSpeedFactor() {
        return minSpeedFactor;
    }

    /**
     * Liefert den Radius der Dämpfungszone.
     *
     * @return Radius in logischen Pixeln
     */
    public float getMagnetRadius() {
        return magnetRadius;
    }

    /**
     * Schaltet die Dämpfung ein oder aus.
     *
     * @param enabled {@code true} für magnetisches Verhalten
     */
    public void setMagnetismEnabled(boolean enabled) {
        this.magnetismEnabled = enabled;
    }

    /**
     * Liefert, ob die Dämpfung aktiv ist.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isMagnetismEnabled() {
        return magnetismEnabled;
    }

    /**
     * Setzt feste Interaktionsziele.
     *
     * @param newTargets Ziel-Rechtecke in logischen Koordinaten
     */
    public void setTargets(List<Rect2f> newTargets) {
        this.targets = List.copyOf(newTargets);
        this.targetSource = null;
    }

    /**
     * Setzt eine Quelle, die vor jedem {@link #update(double, float, float)} die Ziele liefert.
     *
     * @param source Lieferant der Ziel-Rechtecke
     */
    public void setTargetSource(Supplier<List<Rect2f>> source) {
        this.targetSource = Objects.requireNonNull(source, "source");
    }

    /**
     * Sammelt die Bounds aller sichtbaren, aktiven, fokussierbaren Knoten unterhalb von {@code root} als Ziele.
     *
     * @param root Wurzelknoten eines Screens
     * @return Ziel-Rechtecke
     */
    public static List<Rect2f> collectTargets(UiNode root) {
        List<Rect2f> result = new ArrayList<>();
        collect(root, result);
        return result;
    }

    private static void collect(UiNode node, List<Rect2f> out) {
        if (node == null || !node.isVisible()) {
            return;
        }
        if (node.isFocusable() && node.isEnabled()
                && node.getBounds().width() > 0.0f && node.getBounds().height() > 0.0f) {
            out.add(node.getBounds());
        }
        for (UiNode child : node.getChildren()) {
            collect(child, out);
        }
    }

    /**
     * Liefert den Abstand des Zeigers zum nächsten Ziel ({@code 0} innerhalb).
     *
     * @return Abstand in logischen Pixeln oder {@link Float#POSITIVE_INFINITY} ohne Ziele
     */
    public float distanceToNearestTarget() {
        float best = Float.POSITIVE_INFINITY;
        for (Rect2f t : targets) {
            best = Math.min(best, distance(t, x, y));
        }
        return best;
    }

    /**
     * Liefert das Ziel unter dem Zeiger.
     *
     * @return Ziel-Rechteck oder {@code null}
     */
    public Rect2f targetUnderCursor() {
        for (Rect2f t : targets) {
            if (t.contains(x, y)) {
                return t;
            }
        }
        return null;
    }

    private static float distance(Rect2f rect, float px, float py) {
        float dx = Math.max(Math.max(rect.x() - px, 0.0f), px - rect.right());
        float dy = Math.max(Math.max(rect.y() - py, 0.0f), py - rect.bottom());
        return (float) Math.hypot(dx, dy);
    }

    /**
     * Liefert den aktuellen Dämpfungsfaktor an der Zeigerposition.
     *
     * @return Faktor in {@code [minSpeedFactor, 1]}
     */
    public float currentSpeedFactor() {
        if (!magnetismEnabled || magnetRadius <= 0.0f || minSpeedFactor >= 1.0f) {
            return 1.0f;
        }
        float d = distanceToNearestTarget();
        if (d >= magnetRadius) {
            return 1.0f;
        }
        float t = d / magnetRadius;
        float smooth = t * t * (3.0f - 2.0f * t);
        return minSpeedFactor + (1.0f - minSpeedFactor) * smooth;
    }

    /**
     * Bewegt den Zeiger um einen Zeitschritt.
     *
     * @param dt     Zeitschritt in Sekunden
     * @param stickX Stick-X in {@code [-1, 1]}
     * @param stickY Stick-Y in {@code [-1, 1]}, GLFW-Konvention (positiv nach unten)
     */
    public void update(double dt, float stickX, float stickY) {
        if (targetSource != null) {
            targets = List.copyOf(targetSource.get());
        }
        float magnitude = (float) Math.min(1.0, Math.hypot(stickX, stickY));
        if (magnitude <= deadZone || dt <= 0.0) {
            return;
        }
        float scaled = (magnitude - deadZone) / (1.0f - deadZone);
        float velocity = speed * (float) Math.pow(scaled, curve) * currentSpeedFactor();
        float dx = stickX / magnitude * velocity * (float) dt;
        float dy = stickY / magnitude * velocity * (float) dt;
        setPosition(x + dx, y + dy);
    }

    /**
     * Liest linken Stick und {@code A} des aktiven Gamepads, bewegt den Zeiger und klickt bei {@code A}.
     *
     * @param dt    Zeitschritt in Sekunden
     * @param input Eingabezustand
     * @param root  Wurzelknoten, an den der Klick gesendet wird (darf {@code null} sein)
     * @return {@code true}, wenn ein Klick ausgelöst und von einem Knoten verarbeitet wurde
     */
    public boolean poll(double dt, InputManager input, UiNode root) {
        if (!input.isGamepadConnected()) {
            return false;
        }
        int pad = input.getActiveGamepadId();
        update(dt, input.getRawGamepadAxis(pad, GLFW.GLFW_GAMEPAD_AXIS_LEFT_X),
                input.getRawGamepadAxis(pad, GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y));
        if (root != null) {
            root.dispatchMouseMove(x, y);
            if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A)) {
                return click(root);
            }
        }
        return false;
    }

    /**
     * Sendet einen linken Mausklick an der Zeigerposition an {@code root}.
     *
     * @param root Wurzelknoten
     * @return {@code true}, wenn der Klick verarbeitet wurde
     */
    public boolean click(UiNode root) {
        boolean down = root.dispatchMouseDown(x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        boolean up = root.dispatchMouseUp(x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        return down || up;
    }

    /**
     * Schaltet die Darstellung des Zeigers.
     *
     * @param show {@code true} für sichtbar
     */
    public void setVisible(boolean show) {
        this.visible = show;
    }

    /**
     * Zeichnet den Zeiger als Ring mit Mittelpunkt; im Ziel in Akzentfarbe.
     *
     * @param pipeline aktive 2D-Pipeline (darf {@code null} sein)
     */
    public void render(RenderPipeline2D pipeline) {
        if (!visible || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        boolean onTarget = targetUnderCursor() != null;
        String color = onTarget ? ThemePalette.ACCENT_HOVER : ThemePalette.TEXT_PRIMARY;
        float radius = onTarget ? 14.0f : 10.0f;
        UiRenderSupport.drawRoundedRect(pipeline, x - radius, y - radius, radius * 2.0f, radius * 2.0f, radius,
                null, 2.0f, color, 1.0f);
        UiRenderSupport.drawRect(pipeline, x - 1.5f, y - 1.5f, 3.0f, 3.0f, color, 1.0f);
    }
}
