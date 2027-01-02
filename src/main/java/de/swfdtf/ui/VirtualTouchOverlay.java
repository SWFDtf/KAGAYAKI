package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.TouchGestureRecognizer;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Virtuelles Analog-Stick- und Radial-Aktionsbutton-Overlay für Touchscreens ({@code #2437}).
 *
 * <p><strong>Stick:</strong> Im {@link StickMode#FLOATING}-Modus zentriert eine Berührung in der Stick-Zone
 * (Standard: linke Hälfte des Overlays, also beide linken Quadranten) den Stick am Touch-Punkt; im
 * {@link StickMode#FIXED}-Modus bleibt der Ursprung fest und nur Berührungen nahe dem Stick greifen ihn.
 * Die Auslenkung wird auf den Stickradius normiert, innerhalb des Totzonen-Rings ({@link #setDeadzone(float)})
 * liefert der Stick {@code (0, 0)}, außerhalb wird der Rest auf {@code [0, 1]} umskaliert. Die Achsen sind ein
 * JOML-{@link Vector2f} in {@code [-1, 1]} mit Gamepad-Konvention ({@code +x} rechts, {@code +y} nach unten).
 * Bei {@link #setOriginTracking(boolean)} folgt der Ursprung dem Finger, sobald dieser den Radius verlässt.</p>
 *
 * <p><strong>Aktionsbuttons:</strong> Auf einem Kreisbogen um {@link #setButtonAnchor(float, float)} angeordnet,
 * Berührung löst {@link #setOnButton(BiConsumer)} aus. Mehrere Finger arbeiten unabhängig (Stick + Buttons).
 * Eingaben kommen über {@link #handle(TouchGestureRecognizer.TouchPoint)}; optional bildet
 * {@link #setMouseEmulation(boolean)} die linke Maustaste auf einen Pointer ab.</p>
 */
public class VirtualTouchOverlay extends UiNode {

    /** Verhalten des Sticks. */
    public enum StickMode {
        /** Ursprung entsteht am Touch-Punkt innerhalb der Stick-Zone. */
        FLOATING,
        /** Ursprung ist fest, der Stick ist nur nahe dem Ursprung greifbar. */
        FIXED
    }

    private static final long MOUSE_POINTER = -1L;

    /** Dauer des Ausblendens nach physischer Eingabe ({@code #2467}). */
    public static final double FADE_OUT_SECONDS = 0.4;

    private float touchHudTargetAlpha = 1.0f;
    private float touchHudAlpha = 1.0f;
    private double lastRenderSeconds = Double.NaN;
    private boolean leftHandedMode;
    private float safeHorizontal;
    private float safeVertical;

    /** Unsichtbarer Rand um jeden Aktionsbutton in Pixeln ({@code #2536}). */
    public static final float HIT_TOLERANCE_PX = 14.0f;

    private final Map<String, Vector2f> tapBias = new LinkedHashMap<>();

    private record Button(String id, String label, float angleDegrees) {
    }

    private final Vector2f axes = new Vector2f();
    private final Vector2f origin = new Vector2f();
    private final Vector2f thumb = new Vector2f();
    private final Vector2f fixedOrigin = new Vector2f(180.0f, 780.0f);
    private final Vector2f buttonAnchor = new Vector2f(1700.0f, 780.0f);
    private final Map<String, Button> buttons = new LinkedHashMap<>();
    private final Map<Long, String> buttonPointers = new LinkedHashMap<>();
    private StickMode stickMode = StickMode.FLOATING;
    private float stickRadius = 110.0f;
    private float deadzone = 0.15f;
    private boolean originTracking = true;
    private boolean mouseEmulation;
    private long stickPointer = Long.MIN_VALUE;
    private Rect2f stickZone;
    private float buttonRingRadius = 110.0f;
    private float buttonSize = 88.0f;
    private float arcStartDegrees = 200.0f;
    private float arcEndDegrees = 290.0f;
    private BiConsumer<String, Boolean> onButton;

    /** Erzeugt ein Overlay mit Floating-Stick (Radius 110, Totzone 15 %). */
    public VirtualTouchOverlay() {
    }

    /**
     * Wählt den Stick-Modus.
     *
     * @param mode Modus
     * @return {@code this}
     */
    public VirtualTouchOverlay setStickMode(StickMode mode) {
        this.stickMode = Objects.requireNonNull(mode, "mode");
        releaseStick();
        return this;
    }

    /**
     * Liefert den Stick-Modus.
     *
     * @return Modus
     */
    public StickMode getStickMode() {
        return stickMode;
    }

    /**
     * Setzt den Stickradius.
     *
     * @param radius Radius in Layoutpixeln ({@code > 0})
     * @return {@code this}
     */
    public VirtualTouchOverlay setStickRadius(float radius) {
        if (!(radius > 0.0f) || !Float.isFinite(radius)) {
            throw new IllegalArgumentException("Radius muss positiv sein: " + radius);
        }
        this.stickRadius = radius;
        return this;
    }

    /**
     * Liefert den Stickradius.
     *
     * @return Radius
     */
    public float getStickRadius() {
        return stickRadius;
    }

    /**
     * Setzt die Totzone als Anteil des Radius.
     *
     * @param fraction Anteil in {@code [0, 1)}
     * @return {@code this}
     */
    public VirtualTouchOverlay setDeadzone(float fraction) {
        if (!(fraction >= 0.0f && fraction < 1.0f)) {
            throw new IllegalArgumentException("Totzone muss in [0, 1) liegen: " + fraction);
        }
        this.deadzone = fraction;
        return this;
    }

    /**
     * Liefert die Totzone.
     *
     * @return Anteil des Radius
     */
    public float getDeadzone() {
        return deadzone;
    }

    /**
     * Schaltet das Ursprungs-Tracking ein: Der Ursprung folgt dem Finger, sobald dieser den Radius verlässt.
     *
     * @param enabled {@code true} zum Mitführen des Ursprungs
     * @return {@code this}
     */
    public VirtualTouchOverlay setOriginTracking(boolean enabled) {
        this.originTracking = enabled;
        return this;
    }

    /**
     * Legt die Zone fest, in der ein Floating-Stick entstehen darf.
     *
     * @param zone Rechteck in Overlay-Koordinaten, {@code null} für die linke Hälfte der Overlay-Fläche
     * @return {@code this}
     */
    public VirtualTouchOverlay setStickZone(Rect2f zone) {
        this.stickZone = zone;
        return this;
    }

    /**
     * Liefert die wirksame Stick-Zone.
     *
     * @return gesetzte Zone oder linke Hälfte der Overlay-Fläche
     */
    public Rect2f getStickZone() {
        Rect2f b = getBounds();
        Rect2f zone = stickZone != null ? stickZone : new Rect2f(b.x(), b.y(), b.width() * 0.5f, b.height());
        return leftHandedMode ? new Rect2f(mirrorX(zone.right()), zone.y(), zone.width(), zone.height()) : zone;
    }

    /**
     * Setzt den festen Ursprung für {@link StickMode#FIXED}.
     *
     * @param x X in Overlay-Koordinaten
     * @param y Y in Overlay-Koordinaten
     * @return {@code this}
     */
    public VirtualTouchOverlay setFixedOrigin(float x, float y) {
        fixedOrigin.set(x, y);
        return this;
    }

    /**
     * Setzt den Mittelpunkt des Aktionsbutton-Bogens.
     *
     * @param x X
     * @param y Y
     * @return {@code this}
     */
    public VirtualTouchOverlay setButtonAnchor(float x, float y) {
        buttonAnchor.set(x, y);
        return this;
    }

    /**
     * Setzt Geometrie des Button-Bogens.
     *
     * @param ringRadius   Abstand der Buttonmittelpunkte vom Anker
     * @param size         Buttondurchmesser (mindestens 44, die Touch-Zielgröße)
     * @param startDegrees Startwinkel (0 = rechts, 90 = unten, Uhrzeigersinn)
     * @param endDegrees   Endwinkel
     * @return {@code this}
     */
    public VirtualTouchOverlay setButtonArc(float ringRadius, float size, float startDegrees, float endDegrees) {
        this.buttonRingRadius = Math.max(0.0f, ringRadius);
        this.buttonSize = Math.max(44.0f, size);
        this.arcStartDegrees = startDegrees;
        this.arcEndDegrees = endDegrees;
        relayoutButtons();
        return this;
    }

    /**
     * Fügt einen Radial-Aktionsbutton hinzu; alle Buttons verteilen sich gleichmäßig auf dem Bogen.
     *
     * @param id    Aktions-ID
     * @param label Beschriftung
     * @return {@code this}
     */
    public VirtualTouchOverlay addActionButton(String id, String label) {
        buttons.put(Objects.requireNonNull(id, "id"), new Button(id, label == null ? "" : label, 0.0f));
        relayoutButtons();
        return this;
    }

    /**
     * Registriert den Button-Beobachter.
     *
     * @param listener erhält Aktions-ID und {@code true} (gedrückt) bzw. {@code false} (losgelassen)
     * @return {@code this}
     */
    public VirtualTouchOverlay setOnButton(BiConsumer<String, Boolean> listener) {
        this.onButton = listener;
        return this;
    }

    /**
     * Erlaubt die linke Maustaste als Touch-Ersatz (Desktop-Test).
     *
     * @param enabled {@code true} zum Aktivieren
     * @return {@code this}
     */
    public VirtualTouchOverlay setMouseEmulation(boolean enabled) {
        this.mouseEmulation = enabled;
        return this;
    }

    /**
     * Liefert die aktuellen Stickachsen als Kopie.
     *
     * @return Achsen mit {@code x, y} in {@code [-1, 1]}
     */
    public Vector2f getAxes() {
        return new Vector2f(axes);
    }

    /**
     * Liefert die Stickachsen ohne Allokation (nur lesen).
     *
     * @return unveränderliche Sicht auf die Achsen
     */
    public Vector2fc axes() {
        return axes;
    }

    /**
     * Liefert, ob der Stick gerade gehalten wird.
     *
     * @return {@code true} bei aktivem Stick
     */
    public boolean isStickActive() {
        return stickPointer != Long.MIN_VALUE;
    }

    /**
     * Liefert den aktuellen Stick-Ursprung.
     *
     * @return Ursprung in Overlay-Koordinaten (bei Floating-Stick der Touch-Punkt)
     */
    public Vector2fc stickOrigin() {
        return origin;
    }

    /**
     * Liefert die Position des Daumens (Stick-Knopf).
     *
     * @return Position in Overlay-Koordinaten
     */
    public Vector2fc stickThumb() {
        return thumb;
    }

    /**
     * Liefert den Mittelpunkt eines Aktionsbuttons.
     *
     * @param id Aktions-ID
     * @return Mittelpunkt
     * @throws IllegalArgumentException bei unbekannter ID
     */
    public Vector2f buttonCenter(String id) {
        Button button = buttons.get(id);
        if (button == null) {
            throw new IllegalArgumentException("Unbekannter Button: " + id);
        }
        double rad = Math.toRadians(button.angleDegrees());
        float x = buttonAnchor.x + (float) Math.cos(rad) * buttonRingRadius;
        return new Vector2f(leftHandedMode ? mirrorX(x) : x,
                buttonAnchor.y + (float) Math.sin(rad) * buttonRingRadius);
    }

    /**
     * Liefert, ob ein Aktionsbutton gehalten wird.
     *
     * @param id Aktions-ID
     * @return {@code true} bei gedrücktem Button
     */
    public boolean isButtonDown(String id) {
        return buttonPointers.containsValue(id);
    }

    /**
     * Liefert den Buttondurchmesser.
     *
     * @return Durchmesser in Layoutpixeln
     */
    public float getButtonSize() {
        return buttonSize;
    }

    /**
     * Verarbeitet einen Touch-Kontaktpunkt.
     *
     * @param point Kontakt
     * @return {@code true}, wenn der Kontakt von Stick oder Button beansprucht wird
     */
    public boolean handle(TouchGestureRecognizer.TouchPoint point) {
        Objects.requireNonNull(point, "point");
        return switch (point.phase()) {
            case DOWN -> touchDown(point.pointerId(), point.x(), point.y());
            case MOVE -> touchMove(point.pointerId(), point.x(), point.y());
            case UP, CANCEL -> touchUp(point.pointerId());
        };
    }

    /**
     * Beginnt einen Kontakt.
     *
     * @param pointerId Pointer-ID
     * @param x         X in Overlay-Koordinaten
     * @param y         Y in Overlay-Koordinaten
     * @return {@code true}, wenn beansprucht
     */
    public boolean touchDown(long pointerId, float x, float y) {
        touchHudTargetAlpha = 1.0f;
        touchHudAlpha = 1.0f;
        Button hit = buttonAt(x, y);
        if (hit != null) {
            learnTap(hit.id(), x, y);
            buttonPointers.put(pointerId, hit.id());
            fire(hit.id(), true);
            return true;
        }
        if (stickPointer != Long.MIN_VALUE) {
            return false;
        }
        if (stickMode == StickMode.FLOATING) {
            if (!getStickZone().contains(x, y)) {
                return false;
            }
            origin.set(x, y);
        } else {
            Vector2f center = fixedStickCenter();
            if (center.distance(x, y) > stickRadius * 1.5f) {
                return false;
            }
            origin.set(center);
        }
        stickPointer = pointerId;
        updateStick(x, y);
        return true;
    }

    private Button buttonAt(float x, float y) {
        Button best = null;
        float bestDistance = buttonSize * 0.5f + HIT_TOLERANCE_PX;
        for (Button button : buttons.values()) {
            if (buttonPointers.containsValue(button.id())) {
                continue;
            }
            Vector2f c = buttonCenter(button.id());
            float distance = c.distance(x, y);
            Vector2f bias = tapBias.get(button.id());
            if (bias != null) {
                distance = Math.min(distance, c.add(bias).distance(x, y));
            }
            if (distance <= bestDistance) {
                best = button;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void learnTap(String id, float x, float y) {
        Vector2f offset = new Vector2f(x, y).sub(buttonCenter(id));
        if (offset.length() <= buttonSize * 0.5f) {
            return;
        }
        Vector2f bias = tapBias.computeIfAbsent(id, key -> new Vector2f());
        bias.lerp(offset, 0.2f);
        if (bias.length() > HIT_TOLERANCE_PX) {
            bias.normalize(HIT_TOLERANCE_PX);
        }
    }

    /**
     * Verschiebung der Trefferzone, die aus knappen Fehltipps gelernt wurde.
     *
     * @param id Button
     * @return Verschiebung in Pixeln
     */
    public Vector2f hitboxBias(String id) {
        Vector2f bias = tapBias.get(id);
        return bias == null ? new Vector2f() : new Vector2f(bias);
    }

    /**
     * Bewegt einen Kontakt.
     *
     * @param pointerId Pointer-ID
     * @param x         X
     * @param y         Y
     * @return {@code true}, wenn der Kontakt dem Stick gehört
     */
    public boolean touchMove(long pointerId, float x, float y) {
        if (pointerId != stickPointer) {
            return buttonPointers.containsKey(pointerId);
        }
        updateStick(x, y);
        return true;
    }

    /**
     * Beendet einen Kontakt.
     *
     * @param pointerId Pointer-ID
     * @return {@code true}, wenn der Kontakt zu Stick oder Button gehörte
     */
    public boolean touchUp(long pointerId) {
        String id = buttonPointers.remove(pointerId);
        if (id != null) {
            fire(id, false);
            return true;
        }
        if (pointerId == stickPointer) {
            releaseStick();
            return true;
        }
        return false;
    }

    private void updateStick(float x, float y) {
        float dx = x - origin.x;
        float dy = y - origin.y;
        float dist = (float) Math.hypot(dx, dy);
        if (dist > stickRadius) {
            if (originTracking && stickMode == StickMode.FLOATING) {
                float excess = dist - stickRadius;
                origin.add(dx / dist * excess, dy / dist * excess);
                dx = x - origin.x;
                dy = y - origin.y;
                dist = stickRadius;
            } else {
                dx = dx / dist * stickRadius;
                dy = dy / dist * stickRadius;
                dist = stickRadius;
            }
        }
        thumb.set(origin.x + dx, origin.y + dy);
        float magnitude = dist / stickRadius;
        if (magnitude <= deadzone) {
            axes.set(0.0f, 0.0f);
            return;
        }
        float scaled = Math.min(1.0f, (magnitude - deadzone) / (1.0f - deadzone));
        axes.set(dx / dist * scaled, dy / dist * scaled);
        float length = axes.length();
        if (length > 1.0f) {
            axes.div(length);
        }
        axes.set(Math.clamp(axes.x, -1.0f, 1.0f), Math.clamp(axes.y, -1.0f, 1.0f));
    }

    private void releaseStick() {
        stickPointer = Long.MIN_VALUE;
        axes.set(0.0f, 0.0f);
        thumb.set(origin);
    }

    private void fire(String id, boolean down) {
        if (onButton != null) {
            onButton.accept(id, down);
        }
    }

    private void relayoutButtons() {
        List<Button> ordered = new ArrayList<>(buttons.values());
        buttons.clear();
        int n = ordered.size();
        for (int i = 0; i < n; i++) {
            float t = n == 1 ? 0.5f : i / (float) (n - 1);
            float angle = arcStartDegrees + (arcEndDegrees - arcStartDegrees) * t;
            Button b = ordered.get(i);
            buttons.put(b.id(), new Button(b.id(), b.label(), angle));
        }
    }

    /**
     * Spiegelt Stick und Aktionsknöpfe samt Trefferflächen innerhalb der Overlay-Grenzen ({@code #2508}).
     *
     * @param enabled {@code true} = Stick rechts, Knöpfe links
     * @return dieses Overlay
     */
    public VirtualTouchOverlay setLeftHandedMode(boolean enabled) {
        this.leftHandedMode = enabled;
        releaseStick();
        List<String> held = new ArrayList<>(buttonPointers.values());
        buttonPointers.clear();
        held.forEach(id -> fire(id, false));
        return this;
    }

    private float mirrorX(float x) {
        return 2.0f * getBounds().x() + getBounds().width() - x;
    }

    private Vector2f fixedStickCenter() {
        return leftHandedMode ? new Vector2f(mirrorX(fixedOrigin.x), fixedOrigin.y) : fixedOrigin;
    }

    /**
     * Gespeicherte Anordnung.
     *
     * @param stickX  Mitte des festen Sticks relativ zur Breite
     * @param stickY  Mitte des festen Sticks relativ zur Höhe
     * @param buttonX Anker der Buttons relativ zur Breite
     * @param buttonY Anker der Buttons relativ zur Höhe
     */
    public record Layout(float stickX, float stickY, float buttonX, float buttonY) {
    }

    /**
     * Liefert die Anordnung, unabhängig von der Auflösung ({@code #2452}).
     *
     * @return Anordnung
     */
    public Layout exportLayout() {
        Rect2f b = getBounds();
        return new Layout((fixedOrigin.x - b.x()) / b.width(), (fixedOrigin.y - b.y()) / b.height(),
                (buttonAnchor.x - b.x()) / b.width(), (buttonAnchor.y - b.y()) / b.height());
    }

    /**
     * Lädt eine Anordnung für die aktuellen Maße.
     *
     * @param layout Anordnung
     */
    public void importLayout(Layout layout) {
        Objects.requireNonNull(layout, "layout");
        Rect2f b = getBounds();
        fixedOrigin.set(b.x() + layout.stickX() * b.width(), b.y() + layout.stickY() * b.height());
        buttonAnchor.set(b.x() + layout.buttonX() * b.width(), b.y() + layout.buttonY() * b.height());
    }

    /**
     * Rückt Stick und Buttons gleich weit nach innen ({@code #2582}), etwa für abgerundete Displays.
     *
     * @param horizontal Rand links und rechts in Pixeln
     * @param vertical   Rand unten in Pixeln
     */
    public void applySafeInsets(float horizontal, float vertical) {
        float dx = horizontal - safeHorizontal;
        float dy = vertical - safeVertical;
        safeHorizontal = horizontal;
        safeVertical = vertical;
        fixedOrigin.add(dx, -dy);
        buttonAnchor.add(-dx, -dy);
    }

    /** Meldet eine Eingabe von Gamepad oder Tastatur: die Bedienelemente blenden aus ({@code #2467}). */
    public void notePhysicalInput() {
        touchHudTargetAlpha = 0.0f;
    }

    /**
     * Ruft {@link #notePhysicalInput()} auf, wenn in diesem Frame eine Taste oder ein Gamepad-Knopf gedrückt
     * wurde. Mausklicks zählen nicht, weil sie auch Berührungen abbilden.
     *
     * @param input Eingabemanager
     */
    public void observePhysicalInput(InputManager input) {
        Objects.requireNonNull(input, "input");
        for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key++) {
            if (input.wasKeyJustPressed(key)) {
                notePhysicalInput();
                return;
            }
        }
        for (int button = 0; button <= GLFW.GLFW_GAMEPAD_BUTTON_LAST; button++) {
            if (input.wasGamepadButtonJustPressed(button)) {
                notePhysicalInput();
                return;
            }
        }
    }

    /**
     * Führt das weiche Ausblenden fort; wird beim Rendern selbst aufgerufen.
     *
     * @param dtSeconds vergangene Zeit
     */
    public void advanceFade(double dtSeconds) {
        if (dtSeconds > 0.0 && touchHudAlpha > touchHudTargetAlpha) {
            touchHudAlpha = Math.max(touchHudTargetAlpha, touchHudAlpha - (float) (dtSeconds / FADE_OUT_SECONDS));
        }
    }

    /**
     * Liefert die Zieldeckkraft der Bedienelemente.
     *
     * @return 1 = sichtbar, 0 = ausgeblendet
     */
    public float getTouchHudTargetAlpha() {
        return touchHudTargetAlpha;
    }

    /**
     * Liefert die aktuelle Deckkraft der Bedienelemente.
     *
     * @return Wert in {@code [0, 1]}
     */
    public float getTouchHudAlpha() {
        return touchHudAlpha;
    }

    @Override
    protected boolean isInteractive() {
        return false;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return mouseEmulation && button == 0 && touchDown(MOUSE_POINTER, lx, ly);
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (mouseEmulation && (stickPointer == MOUSE_POINTER)) {
            touchMove(MOUSE_POINTER, lx, ly);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        return mouseEmulation && button == 0 && touchUp(MOUSE_POINTER);
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        if (!Double.isNaN(lastRenderSeconds)) {
            advanceFade(elapsedSeconds - lastRenderSeconds);
        }
        lastRenderSeconds = elapsedSeconds;
        float hud = getAlpha() * touchHudAlpha;
        if (hud <= 0.0f) {
            return;
        }
        boolean active = isStickActive();
        if (active || stickMode == StickMode.FIXED) {
            Vector2fc center = active ? origin : fixedStickCenter();
            float a = hud * (active ? 0.9f : 0.45f);
            circle(pipeline, center.x(), center.y(), stickRadius, null, ThemePalette.BORDER, a);
            circle(pipeline, center.x(), center.y(), stickRadius * deadzone, null, ThemePalette.TEXT_MUTED, a);
            Vector2fc knob = active ? thumb : fixedStickCenter();
            circle(pipeline, knob.x(), knob.y(), stickRadius * 0.38f, ThemePalette.ACCENT_IDLE, null, a);
        }
        for (Button button : buttons.values()) {
            Vector2f c = buttonCenter(button.id());
            boolean down = buttonPointers.containsValue(button.id());
            circle(pipeline, c.x, c.y, buttonSize * 0.5f,
                    down ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ELEVATED, ThemePalette.BORDER,
                    hud * 0.85f);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, button.label(),
                    c.x - button.label().length() * 5.0f, c.y - 10.0f, 20.0f, ThemePalette.TEXT_PRIMARY, false);
        }
    }

    private static void circle(RenderPipeline2D pipeline, float cx, float cy, float radius, String fill,
            String border, float alpha) {
        UiRenderSupport.drawRoundedRect(pipeline, cx - radius, cy - radius, radius * 2.0f, radius * 2.0f, radius,
                fill, border != null ? 2.0f : 0.0f, border, alpha);
    }
}
