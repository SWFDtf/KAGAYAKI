package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Spieler ordnen ihr HUD selbst ({@code #1967}): Elemente mit der Maus auf einem Raster ziehen, mit {@code +}/{@code -}
 * skalieren, mit {@code H} ausblenden, mit {@code R} zurücksetzen. Gespeichert werden in {@link PreferencesState}
 * relative Anker: 0 heißt am linken bzw. oberen Rand, 1 am rechten bzw. unteren, unabhängig von der Auflösung.
 */
public final class PlayerHudCustomizerScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "hud_customizer";

    /** Rasterweite in Pixeln. */
    public static final float GRID = 24.0f;

    /**
     * Lage eines Elements.
     *
     * @param anchorX waagerechter Anker in {@code [0, 1]}
     * @param anchorY senkrechter Anker in {@code [0, 1]}
     * @param scale   Größenfaktor in {@code [0.5, 2]}
     * @param visible ob es gezeigt wird
     */
    public record Placement(float anchorX, float anchorY, float scale, boolean visible) {

        /** Klemmt die Werte. */
        public Placement {
            anchorX = Float.isFinite(anchorX) ? Math.clamp(anchorX, 0.0f, 1.0f) : 0.0f;
            anchorY = Float.isFinite(anchorY) ? Math.clamp(anchorY, 0.0f, 1.0f) : 0.0f;
            scale = Float.isFinite(scale) ? Math.clamp(scale, 0.5f, 2.0f) : 1.0f;
        }

        private String encode() {
            return anchorX + "," + anchorY + "," + scale + "," + visible;
        }

        private static Placement decode(String text, Placement fallback) {
            String[] parts = text == null ? new String[0] : text.split(",");
            if (parts.length != 4) {
                return fallback;
            }
            try {
                return new Placement(Float.parseFloat(parts[0]), Float.parseFloat(parts[1]),
                        Float.parseFloat(parts[2]), Boolean.parseBoolean(parts[3]));
            } catch (NumberFormatException ex) {
                return fallback;
            }
        }
    }

    private record Element(UiNode node, float width, float height, Placement fallback) {
    }

    private final PreferencesState preferences;
    private final float canvasWidth;
    private final float canvasHeight;
    private final Map<String, Element> elements = new LinkedHashMap<>();
    private String selected;
    private String dragging;
    private float grabX;
    private float grabY;

    /**
     * Erzeugt den Editor.
     *
     * @param preferences  Ablage der Anordnung
     * @param canvasWidth  logische Breite
     * @param canvasHeight logische Höhe
     */
    public PlayerHudCustomizerScreen(PreferencesState preferences, float canvasWidth, float canvasHeight) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.canvasWidth = canvasWidth;
        this.canvasHeight = canvasHeight;
        keepUnscaled();
        setRoot(new Editor());
        addKeyBinding(GLFW.GLFW_KEY_EQUAL, () -> resize(0.25f));
        addKeyBinding(GLFW.GLFW_KEY_KP_ADD, () -> resize(0.25f));
        addKeyBinding(GLFW.GLFW_KEY_MINUS, () -> resize(-0.25f));
        addKeyBinding(GLFW.GLFW_KEY_KP_SUBTRACT, () -> resize(-0.25f));
        addKeyBinding(GLFW.GLFW_KEY_H, () -> change(p -> new Placement(p.anchorX(), p.anchorY(), p.scale(),
                !p.visible())));
        addKeyBinding(GLFW.GLFW_KEY_R, () -> preferences.setHudLayout(Map.of()));
        setVisible(false);
    }

    /**
     * Meldet ein HUD-Element an.
     *
     * @param id       Kennung, z. B. {@code minimap}
     * @param node     Widget
     * @param width    Breite bei Größe 1
     * @param height   Höhe bei Größe 1
     * @param fallback Lage, solange der Spieler nichts geändert hat
     */
    public void register(String id, UiNode node, float width, float height, Placement fallback) {
        elements.put(Objects.requireNonNull(id, "id"), new Element(Objects.requireNonNull(node, "node"), width,
                height, Objects.requireNonNull(fallback, "fallback")));
    }

    /**
     * Gespeicherte Lage.
     *
     * @param id Kennung
     * @return Lage
     */
    public Placement placement(String id) {
        return Placement.decode(preferences.getHudLayout().get(id), element(id).fallback());
    }

    /**
     * Setzt und speichert die Lage.
     *
     * @param id    Kennung
     * @param value Lage
     */
    public void setPlacement(String id, Placement value) {
        element(id);
        Map<String, String> layout = preferences.getHudLayout();
        layout.put(id, value.encode());
        preferences.setHudLayout(layout);
    }

    /**
     * Rechteck eines Elements auf einer Fläche.
     *
     * @param id   Kennung
     * @param area Fläche
     * @return Rechteck
     */
    public Rect2f boundsOf(String id, Rect2f area) {
        Element element = element(id);
        Placement p = placement(id);
        float w = element.width() * p.scale();
        float h = element.height() * p.scale();
        return new Rect2f(area.x() + p.anchorX() * (area.width() - w), area.y() + p.anchorY() * (area.height() - h),
                w, h);
    }

    /**
     * Ebene, die alle angemeldeten Elemente nach der gespeicherten Anordnung legt; dasselbe Widget kann nur in einer
     * solchen Ebene stecken.
     *
     * @return Wurzelknoten für den HUD-Screen
     */
    public UiNode createHudLayer() {
        UiNode layer = new UiNode() {
            @Override
            public void layout(Rect2f area) {
                setBounds(area);
                elements.forEach((id, element) -> {
                    element.node().setVisible(placement(id).visible());
                    element.node().layout(boundsOf(id, area));
                });
            }
        };
        elements.values().forEach(element -> layer.addChild(element.node()));
        return layer;
    }

    private Element element(String id) {
        Element element = elements.get(id);
        if (element == null) {
            throw new IllegalArgumentException("Unbekanntes HUD-Element: " + id);
        }
        return element;
    }

    private void resize(float step) {
        change(p -> new Placement(p.anchorX(), p.anchorY(), p.scale() + step, p.visible()));
    }

    private void change(java.util.function.UnaryOperator<Placement> operator) {
        if (selected != null) {
            setPlacement(selected, operator.apply(placement(selected)));
        }
    }

    private final class Editor extends UiNode {
        private final Rect2f canvas() {
            return new Rect2f(0.0f, 0.0f, canvasWidth, canvasHeight);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            for (String id : elements.keySet()) {
                Rect2f b = boundsOf(id, canvas());
                if (button == 0 && b.contains(lx, ly)) {
                    selected = id;
                    dragging = id;
                    grabX = lx - b.x();
                    grabY = ly - b.y();
                }
            }
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (dragging == null) {
                return;
            }
            Placement p = placement(dragging);
            Rect2f b = boundsOf(dragging, canvas());
            float freeX = Math.max(1.0f, canvasWidth - b.width());
            float freeY = Math.max(1.0f, canvasHeight - b.height());
            setPlacement(dragging, new Placement(snap(lx - grabX, freeX) / freeX, snap(ly - grabY, freeY) / freeY,
                    p.scale(), p.visible()));
        }

        // Aufs Raster; am fernen Rand bündig, auch wenn er zwischen zwei Rasterlinien liegt.
        private float snap(float position, float max) {
            return position >= max - GRID / 2.0f ? max : Math.clamp(Math.round(position / GRID) * GRID, 0.0f, max);
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            dragging = null;
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            OverlayPaint.fill(pipeline, canvas(), ThemePalette.CANVAS_BG, 0.75f);
            elements.forEach((id, element) -> {
                Rect2f b = boundsOf(id, canvas());
                boolean on = placement(id).visible();
                OverlayPaint.fill(pipeline, b, id.equals(selected) ? ThemePalette.ACCENT_IDLE : ThemePalette.ELEVATED,
                        on ? 0.9f : 0.35f);
                HudPaint.text(pipeline, fonts, textures, elapsed, on ? id : id + " (aus)",
                        new Rect2f(b.x() + 6.0f, b.y() + 4.0f, b.width() - 12.0f, 24.0f), 16.0f,
                        ThemePalette.TEXT_PRIMARY, 1.0f);
            });
        }
    }
}
