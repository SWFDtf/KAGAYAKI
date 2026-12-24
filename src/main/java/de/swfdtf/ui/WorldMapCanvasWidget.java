package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Weltkarte ({@code #1875}) mit Kachel- und Vektor-Layer, Schnellreisepunkten, eigenen Markierungen und
 * Pfadlinien. Das Mausrad zoomt so, dass die Weltkoordinate unter dem Zeiger bleibt; deshalb wird die Ansicht
 * nicht an den Kartenrand geklemmt. Linke Taste zieht oder wählt, rechte setzt eine Markierung.
 */
public final class WorldMapCanvasWidget extends UiNode {

    /** Kleinster Zoom (Pixel je Welteinheit). */
    public static final double MIN_ZOOM = 0.25;

    /** Größter Zoom. */
    public static final double MAX_ZOOM = 16.0;

    private static final double STEP = 1.15;
    private static final double CLICK_SLOP = 4.0;
    private static final float PIN = 12.0f;

    /** Schaltbarer Layer. */
    public enum Layer {
        /** Kacheln. */
        TILES,
        /** Vektorlinien. */
        VECTOR,
        /** Pfad-Overlay. */
        PATH,
        /** Schnellreise und Markierungen. */
        PINS
    }

    /**
     * Punkt auf der Karte.
     *
     * @param id Kennung
     * @param x  Welt-x
     * @param y  Welt-y
     */
    public record Pin(String id, double x, double y) {
    }

    private record Tile(Rect2f area, String colorHex) {
    }

    private record Line(double x0, double y0, double x1, double y1, String colorHex) {
    }

    private final Set<Layer> visibleLayers = EnumSet.allOf(Layer.class);
    private final List<Tile> tiles = new ArrayList<>();
    private final List<Line> lines = new ArrayList<>();
    private final List<Pin> fastTravel = new ArrayList<>();
    private final List<Pin> markers = new ArrayList<>();
    private final List<Pin> path = new ArrayList<>();
    private Consumer<Pin> travelListener = pin -> { };
    private double centerX;
    private double centerY;
    private double zoom = 1.0;
    private boolean held;
    private boolean panned;
    private float downX;
    private float downY;
    private float lastX;
    private float lastY;
    private int markerCounter;

    /** Erzeugt das Widget ohne Inhalt. */
    public WorldMapCanvasWidget() {
    }

    /**
     * Zentriert die Ansicht.
     *
     * @param x    Welt-x
     * @param y    Welt-y
     * @param next Zoom
     */
    public void setView(double x, double y, double next) {
        centerX = x;
        centerY = y;
        zoom = Math.clamp(next, MIN_ZOOM, MAX_ZOOM);
    }

    /**
     * Zoom.
     *
     * @return Pixel je Welteinheit
     */
    public double zoom() {
        return zoom;
    }

    /**
     * Schaltet einen Layer.
     *
     * @param layer   Layer
     * @param visible sichtbar
     */
    public void setLayerVisible(Layer layer, boolean visible) {
        if (visible) {
            visibleLayers.add(layer);
        } else {
            visibleLayers.remove(layer);
        }
    }

    /**
     * Ist der Layer sichtbar?
     *
     * @param layer Layer
     * @return Zustand
     */
    public boolean isLayerVisible(Layer layer) {
        return visibleLayers.contains(layer);
    }

    /**
     * Fügt eine Kachel in Weltkoordinaten hinzu.
     *
     * @param area     Fläche
     * @param colorHex Farbe
     */
    public void addTile(Rect2f area, String colorHex) {
        tiles.add(new Tile(area, colorHex));
    }

    /**
     * Fügt eine Vektorlinie hinzu.
     *
     * @param x0       Start x
     * @param y0       Start y
     * @param x1       Ende x
     * @param y1       Ende y
     * @param colorHex Farbe
     */
    public void addLine(double x0, double y0, double x1, double y1, String colorHex) {
        lines.add(new Line(x0, y0, x1, y1, colorHex));
    }

    /**
     * Fügt einen Schnellreisepunkt hinzu.
     *
     * @param pin Punkt
     */
    public void addFastTravel(Pin pin) {
        fastTravel.add(pin);
    }

    /**
     * Setzt das Pfad-Overlay.
     *
     * @param points Stützpunkte
     */
    public void setPath(List<Pin> points) {
        path.clear();
        path.addAll(points);
    }

    /**
     * Beobachter für Klicks auf Schnellreisepunkte.
     *
     * @param listener Beobachter
     */
    public void setTravelListener(Consumer<Pin> listener) {
        this.travelListener = listener;
    }

    /**
     * Eigene Markierungen.
     *
     * @return Markierungen
     */
    public List<Pin> markers() {
        return List.copyOf(markers);
    }

    /**
     * Welt-x unter einem Bildschirm-x.
     *
     * @param sx Bildschirm-x
     * @return Welt-x
     */
    public double worldX(double sx) {
        return centerX + (sx - (getBounds().x() + getBounds().width() / 2.0)) / zoom;
    }

    /**
     * Welt-y unter einem Bildschirm-y.
     *
     * @param sy Bildschirm-y
     * @return Welt-y
     */
    public double worldY(double sy) {
        return centerY + (sy - (getBounds().y() + getBounds().height() / 2.0)) / zoom;
    }

    /**
     * Bildschirm-x eines Welt-x.
     *
     * @param wx Welt-x
     * @return Bildschirm-x
     */
    public double screenX(double wx) {
        return getBounds().x() + getBounds().width() / 2.0 + (wx - centerX) * zoom;
    }

    /**
     * Bildschirm-y eines Welt-y.
     *
     * @param wy Welt-y
     * @return Bildschirm-y
     */
    public double screenY(double wy) {
        return getBounds().y() + getBounds().height() / 2.0 + (wy - centerY) * zoom;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        double wx = worldX(lx);
        double wy = worldY(ly);
        zoom = Math.clamp(zoom * Math.pow(STEP, scrollY), MIN_ZOOM, MAX_ZOOM);
        centerX += wx - worldX(lx);
        centerY += wy - worldY(ly);
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button == 1) {
            markers.add(new Pin("marker-" + ++markerCounter, worldX(lx), worldY(ly)));
            return true;
        }
        if (button != 0) {
            return false;
        }
        held = true;
        panned = false;
        downX = lx;
        downY = ly;
        lastX = lx;
        lastY = ly;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (!held) {
            return;
        }
        panned = panned || Math.hypot(lx - downX, ly - downY) > CLICK_SLOP;
        if (panned) {
            centerX -= (lx - lastX) / zoom;
            centerY -= (ly - lastY) / zoom;
            lastX = lx;
            lastY = ly;
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (button != 0 || !held) {
            return false;
        }
        held = false;
        if (!panned && visibleLayers.contains(Layer.PINS)) {
            for (Pin pin : fastTravel) {
                if (Math.hypot(screenX(pin.x()) - lx, screenY(pin.y()) - ly) <= PIN) {
                    travelListener.accept(pin);
                    break;
                }
            }
        }
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        float alpha = getAlpha();
        Rect2f b = getBounds();
        UiRenderSupport.ScissorState clip = UiRenderSupport.pushScissor(pipeline, b);
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), ThemePalette.CANVAS_BG, alpha);
        if (visibleLayers.contains(Layer.TILES)) {
            for (Tile t : tiles) {
                UiRenderSupport.drawRect(pipeline, (float) screenX(t.area().x()), (float) screenY(t.area().y()),
                        (float) (t.area().width() * zoom), (float) (t.area().height() * zoom), t.colorHex(), alpha);
            }
        }
        if (visibleLayers.contains(Layer.VECTOR)) {
            for (Line l : lines) {
                HudPaint.line(pipeline, (float) screenX(l.x0()), (float) screenY(l.y0()), (float) screenX(l.x1()),
                        (float) screenY(l.y1()), 3, l.colorHex(), alpha);
            }
        }
        if (visibleLayers.contains(Layer.PATH)) {
            for (int i = 1; i < path.size(); i++) {
                Pin from = path.get(i - 1);
                Pin to = path.get(i);
                HudPaint.line(pipeline, (float) screenX(from.x()), (float) screenY(from.y()),
                        (float) screenX(to.x()), (float) screenY(to.y()), 4, ThemePalette.WARNING, alpha);
            }
        }
        if (visibleLayers.contains(Layer.PINS)) {
            drawPins(pipeline, fastTravel, ThemePalette.SUCCESS, alpha);
            drawPins(pipeline, markers, ThemePalette.ERROR, alpha);
        }
        if (clip != null) {
            UiRenderSupport.popScissor(pipeline, clip);
        }
    }

    private void drawPins(RenderPipeline2D pipeline, List<Pin> pins, String hex, float alpha) {
        for (Pin pin : pins) {
            UiRenderSupport.drawRoundedRect(pipeline, (float) screenX(pin.x()) - PIN / 2,
                    (float) screenY(pin.y()) - PIN / 2, PIN, PIN, PIN / 2, hex, 0.0f, null, alpha);
        }
    }
}
