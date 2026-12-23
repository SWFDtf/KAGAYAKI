package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;

/**
 * Virtualisiertes Karussell mit Einrasten ({@code #1863}). Beim Ziehen folgt die Spur dem Zeiger 1:1; beim Loslassen
 * rastet sie mit einer Feder (Dämpfung 0,8, Reaktionszeit 0,4 s) und übergebener Geschwindigkeit zentriert ein. Ein
 * schneller Wisch führt genau zur nächsten Karte. Nur Karten nahe der Mitte existieren als Kinder. Mit
 * {@link #setReducedMotion(boolean)} springt es ohne Überschwingen.
 */
public final class SnapCarouselWidget extends UiNode {

    /** Ab dieser Geschwindigkeit (Pixel/s) gilt das Loslassen als Wisch. */
    public static final float SWIPE_VELOCITY = 400.0f;

    private static final double DAMPING = 0.8;
    private static final double OMEGA = 2.0 * Math.PI / 0.4;
    private static final float RUBBER = 0.35f;

    private final int count;
    private final IntFunction<UiNode> factory;
    private final float cardWidth;
    private final float spacing;
    private final Map<Integer, UiNode> live = new HashMap<>();
    private boolean loop;
    private boolean reducedMotion;
    private double position;
    private double target;
    private double velocity;
    private boolean dragging;
    private boolean settling;
    private int startIndex;
    private double grabX;
    private double grabPosition;
    private double lastX;
    private double lastTime;
    private double clock;

    /**
     * Erzeugt das Karussell.
     *
     * @param count     Kartenzahl
     * @param cardWidth Kartenbreite in Pixeln
     * @param spacing   Abstand
     * @param factory   erzeugt die Karte zu einem Index
     */
    public SnapCarouselWidget(int count, float cardWidth, float spacing, IntFunction<UiNode> factory) {
        if (count < 1 || !(cardWidth > 0.0f)) {
            throw new IllegalArgumentException("count >= 1 und cardWidth > 0 erforderlich");
        }
        this.count = count;
        this.cardWidth = cardWidth;
        this.spacing = spacing;
        this.factory = Objects.requireNonNull(factory, "factory");
        setFocusable(true);
    }

    /**
     * Schaltet die Endlosschleife.
     *
     * @param value {@code true} für Schleife
     * @return {@code this}
     */
    public SnapCarouselWidget setLoop(boolean value) {
        this.loop = value;
        return this;
    }

    /**
     * Schaltet reduzierte Bewegung.
     *
     * @param value {@code true} für Sprung statt Feder
     * @return {@code this}
     */
    public SnapCarouselWidget setReducedMotion(boolean value) {
        this.reducedMotion = value;
        return this;
    }

    private double pitch() {
        return cardWidth + spacing;
    }

    /**
     * Spurposition in Pixeln; {@code i * (cardWidth + spacing)} zentriert Karte {@code i}.
     *
     * @return Position
     */
    public double position() {
        return position;
    }

    /**
     * Zielkarte (bzw. aktuelle Karte), modulo Kartenzahl.
     *
     * @return Index
     */
    public int currentPage() {
        return Math.floorMod((int) Math.round(target / pitch()), count);
    }

    /**
     * Liefert, ob die Spur ruht.
     *
     * @return {@code true} ohne Bewegung
     */
    public boolean isSettled() {
        return !dragging && !settling;
    }

    /**
     * Anzahl der existierenden Karten-Widgets.
     *
     * @return Anzahl
     */
    public int liveCards() {
        return live.size();
    }

    /**
     * Karte zum Index, falls sie gerade existiert.
     *
     * @param index Index
     * @return Widget oder {@code null}
     */
    public UiNode card(int index) {
        return live.get(index);
    }

    /**
     * Rastet auf eine Karte ein.
     *
     * @param index Kartenindex (bei Schleife auch außerhalb von {@code 0..count-1})
     */
    public void showPage(int index) {
        int page = loop ? index : Math.clamp(index, 0, count - 1);
        target = page * pitch();
        settling = true;
        if (reducedMotion) {
            position = target;
            velocity = 0.0;
            settling = false;
            place();
        }
    }

    /**
     * Beginnt das Ziehen; eine laufende Bewegung wird an der sichtbaren Stelle gegriffen.
     *
     * @param x           Zeiger-X
     * @param timeSeconds Zeitpunkt
     */
    public void beginDrag(float x, double timeSeconds) {
        dragging = true;
        settling = false;
        velocity = 0.0;
        startIndex = (int) Math.round(position / pitch());
        grabX = x;
        grabPosition = position;
        lastX = x;
        lastTime = timeSeconds;
    }

    /**
     * Zieht die Spur.
     *
     * @param x           Zeiger-X
     * @param timeSeconds Zeitpunkt
     */
    public void dragTo(float x, double timeSeconds) {
        if (!dragging) {
            return;
        }
        double raw = grabPosition - (x - grabX);
        double max = (count - 1) * pitch();
        if (!loop && raw < 0.0) {
            raw *= RUBBER;
        } else if (!loop && raw > max) {
            raw = max + (raw - max) * RUBBER;
        }
        position = raw;
        double dt = timeSeconds - lastTime;
        if (dt > 0.0) {
            velocity = -(x - lastX) / dt;
            lastX = x;
            lastTime = timeSeconds;
        }
        place();
    }

    /**
     * Lässt los und rastet ein.
     *
     * @param timeSeconds Zeitpunkt
     */
    public void endDrag(double timeSeconds) {
        if (!dragging) {
            return;
        }
        dragging = false;
        if (timeSeconds - lastTime > 0.1) {
            velocity = 0.0;
        }
        int page = Math.abs(velocity) >= SWIPE_VELOCITY
                ? startIndex + (velocity > 0.0 ? 1 : -1)
                : (int) Math.round(position / pitch());
        showPage(page);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        clock += dt;
        if (!settling || dt <= 0.0) {
            return;
        }
        // Geschlossene Lösung der unterkritisch gedämpften Feder: unabhängig von der Bildrate stabil.
        double x = position - target;
        double decay = DAMPING * OMEGA;
        double wd = OMEGA * Math.sqrt(1.0 - DAMPING * DAMPING);
        double b = (velocity + decay * x) / wd;
        double e = Math.exp(-decay * dt);
        double cos = Math.cos(wd * dt);
        double sin = Math.sin(wd * dt);
        double nx = e * (x * cos + b * sin);
        velocity = e * ((b * wd - decay * x) * cos - (x * wd + decay * b) * sin);
        position = target + nx;
        if (Math.abs(nx) < 0.05 && Math.abs(velocity) < 1.0) {
            position = target;
            velocity = 0.0;
            settling = false;
        }
        place();
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        place();
    }

    private void place() {
        Rect2f inner = getContentBounds();
        double pitch = pitch();
        int reach = (int) Math.ceil(inner.width() / 2.0 / pitch) + 1;
        int centre = (int) Math.round(position / pitch);
        Map<Integer, UiNode> keep = new HashMap<>();
        for (int virtual = centre - reach; virtual <= centre + reach; virtual++) {
            if (!loop && (virtual < 0 || virtual >= count)) {
                continue;
            }
            int index = Math.floorMod(virtual, count);
            if (keep.containsKey(index)) {
                continue;
            }
            UiNode card = live.remove(index);
            if (card == null) {
                card = factory.apply(index);
                addChild(card);
            }
            keep.put(index, card);
            float x = (float) (inner.x() + (inner.width() - cardWidth) / 2.0 + virtual * pitch - position);
            card.layout(new Rect2f(x, inner.y(), cardWidth, inner.height()));
        }
        live.values().forEach(this::removeChild);
        live.clear();
        live.putAll(keep);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        beginDrag(lx, clock);
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        dragTo(lx, clock);
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (!dragging) {
            return false;
        }
        endDrag(clock);
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused() || key != GLFW.GLFW_KEY_LEFT && key != GLFW.GLFW_KEY_RIGHT) {
            return false;
        }
        showPage((int) Math.round(target / pitch()) + (key == GLFW.GLFW_KEY_RIGHT ? 1 : -1));
        return true;
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!isVisible() || getAlpha() <= 0.0f) {
            return;
        }
        drawBackgroundBox(pipeline, getAlpha());
        Rect2f inner = getContentBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, inner);
        try {
            for (UiNode child : List.copyOf(children)) {
                child.render(pipeline, fontManager, textureManager, elapsedSeconds);
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
        if (UiRenderSupport.isPipelineReady(pipeline)) {
            float x = inner.x() + (inner.width() - count * 14.0f) / 2.0f;
            for (int i = 0; i < count; i++) {
                UiRenderSupport.drawRoundedRect(pipeline, x + i * 14.0f, inner.bottom() - 12.0f, 8.0f, 8.0f, 4.0f,
                        i == currentPage() ? ThemePalette.ACCENT_HOVER : ThemePalette.BORDER, 0.0f, null, getAlpha());
            }
        }
    }
}
