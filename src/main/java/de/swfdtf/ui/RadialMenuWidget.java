package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Modales Sektor-Radialmenü mit Maus- und Analogstick-Auswahl, Totzone, Winkel-Hysterese, Zeitlupen-Dämpfung
 * und Untermenü-Ringen ({@code #1838}).
 *
 * <p>Sektor 0 liegt mittig oben, die weiteren folgen im Uhrzeigersinn. Eine bestehende Auswahl wechselt erst,
 * wenn der Zeigewinkel die Sektorgrenze um mehr als die Hysterese überschreitet. Innerhalb der Totzone bleibt
 * die Auswahl unverändert. Der Aufrufer multipliziert sein Spiel-Delta mit {@link #getTimeScale()}.</p>
 */
public class RadialMenuWidget extends UiNode {

    private static final float RING_THICKNESS = 70.0f;
    private static final float INNER_RADIUS = 50.0f;
    private static final float DRAG_SELECT_PX = 70.0f;
    private static final double SUBMENU_DWELL_SECONDS = 0.25;

    /**
     * Eintrag eines Rings.
     *
     * @param label    Beschriftung
     * @param action   Aktion bei Bestätigung (nur bei Blättern)
     * @param children Untermenü, leer bei Blättern
     */
    public record Item(String label, Runnable action, List<Item> children) {
        /** Kopiert die Kinderliste. */
        public Item {
            Objects.requireNonNull(label, "label");
            children = children != null ? List.copyOf(children) : List.of();
        }
    }

    private final List<Item> rootItems;
    private final Deque<List<Item>> parents = new ArrayDeque<>();
    private List<Item> current;
    private int selected = -1;
    private boolean open;
    private float deadZone = 0.35f;
    private int holdButton = -1;
    private int dwellSector = -1;
    private double submenuDwell;
    private float hysteresisDegrees = 4.0f;
    private float slowMotionScale = 0.2f;
    private float timeScale = 1.0f;
    private float lastMouseX = Float.NaN;
    private float lastMouseY = Float.NaN;

    /**
     * Erzeugt das Menü (zunächst geschlossen).
     *
     * @param items Einträge des ersten Rings
     */
    public RadialMenuWidget(List<Item> items) {
        this.rootItems = List.copyOf(items);
        this.current = rootItems;
    }

    /** Öffnet das Menü im ersten Ring ohne Auswahl. */
    public void open() {
        open = true;
        parents.clear();
        current = rootItems;
        selected = -1;
        lastMouseX = Float.NaN;
        lastMouseY = Float.NaN;
    }

    /** Schließt das Menü. */
    public void close() {
        open = false;
        selected = -1;
    }

    /**
     * Liefert, ob das Menü offen ist.
     *
     * @return {@code true} wenn offen
     */
    public boolean isOpen() {
        return open;
    }

    /**
     * Setzt die Totzone des Analogsticks.
     *
     * @param radius Auslenkung in {@code [0, 0.95]}
     */
    public void setDeadZone(float radius) {
        this.deadZone = Math.clamp(radius, 0.0f, 0.95f);
    }

    /**
     * Setzt die Winkel-Hysterese.
     *
     * @param degrees Grad jenseits der Sektorgrenze
     */
    public void setHysteresisDegrees(float degrees) {
        this.hysteresisDegrees = Math.max(0.0f, degrees);
    }

    /**
     * Setzt den Zeitfaktor, auf den bei offenem Menü gedämpft wird.
     *
     * @param scale Faktor in {@code [0, 1]}
     */
    public void setSlowMotionScale(float scale) {
        this.slowMotionScale = Math.clamp(scale, 0.0f, 1.0f);
    }

    /**
     * Liefert den aktuellen Spiel-Zeitfaktor.
     *
     * @return Faktor zwischen Zeitlupe und {@code 1}
     */
    public float getTimeScale() {
        return timeScale;
    }

    /**
     * Liefert den gewählten Sektor.
     *
     * @return Index oder {@code -1}
     */
    public int getSelectedIndex() {
        return selected;
    }

    /**
     * Liefert die Einträge des aktiven Rings.
     *
     * @return Einträge
     */
    public List<Item> getCurrentItems() {
        return current;
    }

    /**
     * Liefert die Ringtiefe.
     *
     * @return {@code 0} im ersten Ring
     */
    public int getDepth() {
        return parents.size();
    }

    /**
     * Verarbeitet eine Stick-Auslenkung (GLFW-Konvention: {@code y} positiv nach unten).
     *
     * @param x horizontale Achse
     * @param y vertikale Achse
     */
    public void applyStick(float x, float y) {
        if (open && Math.hypot(x, y) >= deadZone) {
            point(x, y);
        }
    }

    /**
     * Halten-und-Loslassen-Bedienung ({@code #2469}): Solange die Taste gehalten wird, öffnet ein markierter Sektor
     * mit Untereinträgen nach kurzer Zeit sein Unterrad; Loslassen bestätigt.
     *
     * @param button GLFW-Gamepad-Taste oder {@code -1} zum Abschalten
     */
    public void setHoldButton(int button) {
        holdButton = button;
    }

    /**
     * Verarbeitet das Loslassen der Haltetaste: Ein markierter Blatt-Eintrag wird ausgeführt, sonst schließt das Rad.
     */
    public void releaseHold() {
        if (open && selected >= 0 && current.get(selected).children().isEmpty()) {
            confirm();
        } else {
            close();
        }
    }

    /**
     * Finger- oder Mausgeste vom Mittelpunkt aus ({@code #2511}): ab 70 px wählt die Richtung beim Loslassen.
     *
     * @param dx Abstand vom Mittelpunkt in X
     * @param dy Abstand vom Mittelpunkt in Y
     */
    public void dragRelease(float dx, float dy) {
        if (!open || Math.hypot(dx, dy) < DRAG_SELECT_PX) {
            return;
        }
        selected = -1;
        point(dx, dy);
        confirm();
    }

    /**
     * Liest linken Stick sowie A (bestätigen) und B (zurück) des aktiven Gamepads.
     *
     * @param input Eingabezustand
     */
    public void pollGamepad(InputManager input) {
        if (!open || !input.isGamepadConnected()) {
            return;
        }
        int pad = input.getActiveGamepadId();
        applyStick(input.getRawGamepadAxis(pad, GLFW.GLFW_GAMEPAD_AXIS_LEFT_X),
                input.getRawGamepadAxis(pad, GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y));
        if (holdButton >= 0 && input.wasGamepadButtonJustReleased(holdButton)) {
            releaseHold();
        } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A)) {
            confirm();
        } else if (input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_B)) {
            back();
        }
    }

    /** Bestätigt die Auswahl: öffnet ein Untermenü oder führt die Aktion aus und schließt. */
    public void confirm() {
        if (!open || selected < 0) {
            return;
        }
        Item item = current.get(selected);
        if (!item.children().isEmpty()) {
            parents.push(current);
            current = item.children();
            selected = -1;
            return;
        }
        close();
        if (item.action() != null) {
            item.action().run();
        }
    }

    /** Geht einen Ring zurück bzw. schließt im ersten Ring. */
    public void back() {
        if (parents.isEmpty()) {
            close();
        } else {
            current = parents.pop();
            selected = -1;
        }
    }

    private void point(float dx, float dy) {
        int count = current.size();
        if (count == 0) {
            return;
        }
        float angle = CompassBarWidget.normalize((float) Math.toDegrees(Math.atan2(dx, -dy)));
        float width = 360.0f / count;
        if (selected >= 0
                && Math.abs(CompassBarWidget.shortestDelta(selected * width, angle))
                <= width * 0.5f + hysteresisDegrees) {
            return;
        }
        selected = (int) ((angle + width * 0.5f) / width) % count;
    }

    @Override
    public void update(double dt) {
        float target = open ? slowMotionScale : 1.0f;
        timeScale += (target - timeScale) * (float) (1.0 - Math.exp(-10.0 * Math.max(0.0, dt)));
        if (open && holdButton >= 0 && selected >= 0 && !current.get(selected).children().isEmpty()) {
            submenuDwell = selected == dwellSector ? submenuDwell + Math.max(0.0, dt) : 0.0;
            dwellSector = selected;
            if (submenuDwell >= SUBMENU_DWELL_SECONDS) {
                submenuDwell = 0.0;
                dwellSector = -1;
                confirm();
            }
        } else {
            submenuDwell = 0.0;
            dwellSector = -1;
        }
        super.update(dt);
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        // Nur echte Bewegung zählt, sonst überschriebe der ruhende Zeiger jedes Frame die Stick-Auswahl.
        if (!open || lx == lastMouseX && ly == lastMouseY) {
            return;
        }
        lastMouseX = lx;
        lastMouseY = ly;
        Rect2f b = getBounds();
        float dx = lx - (b.x() + b.width() * 0.5f);
        float dy = ly - (b.y() + b.height() * 0.5f);
        if (Math.hypot(dx, dy) >= INNER_RADIUS) {
            point(dx, dy);
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (!open) {
            return false;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            back();
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            Rect2f b = getBounds();
            if (Math.hypot(lx - (b.x() + b.width() * 0.5f), ly - (b.y() + b.height() * 0.5f)) >= INNER_RADIUS) {
                confirm();
            }
        }
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!open) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            back();
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!open || current.isEmpty()) {
            return;
        }
        Rect2f b = getBounds();
        float cx = b.x() + b.width() * 0.5f;
        float cy = b.y() + b.height() * 0.5f;
        float inner = INNER_RADIUS + parents.size() * RING_THICKNESS;
        float width = 360.0f / current.size();
        // Tortenstücke als Punktraster (die 2D-Pipeline hat kein Dreiecks-Primitiv).
        for (float angle = 0.0f; angle < 360.0f; angle += 3.0f) {
            int sector = (int) ((angle + width * 0.5f) / width) % current.size();
            String color = sector == selected ? ThemePalette.ACCENT_IDLE
                    : sector % 2 == 0 ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE;
            double rad = Math.toRadians(angle);
            for (float r = inner; r < inner + RING_THICKNESS - 4.0f; r += 6.0f) {
                UiRenderSupport.drawRect(pipeline, cx + (float) Math.sin(rad) * r - 3.0f,
                        cy - (float) Math.cos(rad) * r - 3.0f, 6.0f, 6.0f, color, getAlpha());
            }
        }
        float labelRadius = inner + RING_THICKNESS * 0.5f;
        for (int i = 0; i < current.size(); i++) {
            double rad = Math.toRadians(i * width);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, current.get(i).label(),
                    cx + (float) Math.sin(rad) * labelRadius - 20.0f, cy - (float) Math.cos(rad) * labelRadius - 8.0f,
                    14.0f, ThemePalette.TEXT_PRIMARY, false);
        }
    }
}
