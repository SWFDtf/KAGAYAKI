package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Schwebendes Popover an einem Ziel-Widget ({@code #1892}): bevorzugt darunter, sonst darüber, rechts oder links;
 * immer vollständig im Bild. Blendet aus seinem Auslöser ein.
 */
public class AnchoredPopoverOverlay extends Screen {

    /** Abstand zum Ziel. */
    public static final float GAP = 8.0f;

    /** Seite des Ziels. */
    public enum Side {
        /** Darunter. */
        BOTTOM,
        /** Darüber. */
        TOP,
        /** Rechts. */
        RIGHT,
        /** Links. */
        LEFT
    }

    /**
     * Berechnete Lage.
     *
     * @param bounds Rechteck
     * @param side gewählte Seite
     */
    public record Placement(Rect2f bounds, Side side) {
    }

    private final UiNode content;
    private final UiSpring fade = new UiSpring(1.0, 0.25, 0.0);
    private UiNode target;
    private Placement placement;
    private boolean reduceMotion;

    /**
     * Erzeugt ein verborgenes Popover.
     *
     * @param name Screen-Name
     * @param content Inhalt mit bevorzugter Größe
     */
    public AnchoredPopoverOverlay(String name, UiNode content) {
        super(name, SceneLayer.Z_SCREENS + 40, false);
        this.content = Objects.requireNonNull(content, "content");
        setRoot(new Fixed());
        getRoot().addChild(content);
        setVisible(false);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::close);
    }

    /**
     * Berechnet die Lage eines Popovers.
     *
     * @param anchor Ziel-Rechteck
     * @param width Wunschbreite
     * @param height Wunschhöhe
     * @param screenW Bildbreite
     * @param screenH Bildhöhe
     * @return vollständig sichtbare Lage
     */
    public static Placement place(Rect2f anchor, float width, float height, float screenW, float screenH) {
        float w = Math.min(width, screenW);
        float h = Math.min(height, screenH);
        Side side = Side.BOTTOM;
        if (anchor.y() + anchor.height() + GAP + h > screenH) {
            if (anchor.y() - GAP - h >= 0.0f) {
                side = Side.TOP;
            } else if (anchor.x() + anchor.width() + GAP + w <= screenW) {
                side = Side.RIGHT;
            } else if (anchor.x() - GAP - w >= 0.0f) {
                side = Side.LEFT;
            }
        }
        float centerX = anchor.x() + (anchor.width() - w) / 2.0f;
        float centerY = anchor.y() + (anchor.height() - h) / 2.0f;
        float x = switch (side) {
            case BOTTOM, TOP -> centerX;
            case RIGHT -> anchor.x() + anchor.width() + GAP;
            case LEFT -> anchor.x() - GAP - w;
        };
        float y = switch (side) {
            case BOTTOM -> anchor.y() + anchor.height() + GAP;
            case TOP -> anchor.y() - GAP - h;
            case RIGHT, LEFT -> centerY;
        };
        return new Placement(new Rect2f(Math.clamp(x, 0.0f, screenW - w), Math.clamp(y, 0.0f, screenH - h), w, h),
                side);
    }

    /**
     * Öffnet das Popover am Ziel; die Einblendung startet vom aktuellen Wert.
     *
     * @param anchor Ziel-Widget
     */
    public void open(UiNode anchor) {
        this.target = Objects.requireNonNull(anchor, "anchor");
        setVisible(true);
        fade.retarget(1.0);
        if (reduceMotion) {
            fade.snap(1.0);
        }
        content.setAlpha((float) fade.value());
    }

    /** Schließt das Popover. */
    public void close() {
        setVisible(false);
        fade.snap(0.0);
        target = null;
    }

    /**
     * Bewegung reduzieren.
     *
     * @param reduce {@code true}: ohne Einblendung
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Aktuelle Lage.
     *
     * @return Lage oder {@code null} vor dem ersten Layout
     */
    public Placement placement() {
        return placement;
    }

    @Override
    public void layout(float logicalWidth, float logicalHeight) {
        if (target == null) {
            return;
        }
        getRoot().setBounds(new Rect2f(0.0f, 0.0f, logicalWidth, logicalHeight));
        placement = place(target.getBounds(), content.getPreferredWidth(), content.getPreferredHeight(),
                logicalWidth, logicalHeight);
        content.layout(placement.bounds());
    }

    @Override
    public void update(double dt) {
        fade.advance(dt);
        content.setAlpha((float) fade.value());
        super.update(dt);
    }
}
