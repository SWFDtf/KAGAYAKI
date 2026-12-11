package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.joml.Math;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Horizontales 360°-Kompassband ({@code #1837}).
 *
 * <p>Azimute zählen im Uhrzeigersinn ab Norden ({@code -Z}), Osten ist {@code +X}. Das Band zeigt den Ausschnitt
 * {@code Blickrichtung ± Sichtfeld/2}; alle Winkeldifferenzen laufen über den kürzesten Weg in
 * {@code [-180°, 180°)}, daher gibt es beim Übergang {@code 359.9° → 0.1°} keinen Sprung. Die angezeigte
 * Blickrichtung folgt dem Ziel in {@link #update(double)} exponentiell geglättet.</p>
 */
public class CompassBarWidget extends UiNode {

    private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    /** Art eines Markers (bestimmt die Farbe). */
    public enum MarkerKind {
        /** Wegpunkt. */
        WAYPOINT,
        /** Nicht-Spieler-Figur. */
        NPC
    }

    /**
     * Sichtbarer Marker oder Himmelsrichtung im Band.
     *
     * @param id       Marker-ID bzw. Himmelsrichtungskürzel
     * @param x        Bildschirm-X der Mitte
     * @param badge    Entfernungstext, leer bei Himmelsrichtungen
     * @param distance Entfernung in Welteinheiten, {@code 0} bei Himmelsrichtungen
     */
    public record Projection(String id, float x, String badge, float distance) {
    }

    private record Marker(String id, MarkerKind kind, Vector3f position) {
    }

    private final Map<String, Marker> markers = new LinkedHashMap<>();
    private final Vector3f observer = new Vector3f();
    private float heading;
    private float targetHeading;
    private float fieldOfView = 180.0f;
    private float smoothingRate = 12.0f;

    /** Erzeugt ein leeres Kompassband mit 180° Sichtfeld. */
    public CompassBarWidget() {
    }

    /**
     * Normalisiert einen Winkel auf {@code [0°, 360°)}.
     *
     * @param degrees Winkel
     * @return normalisierter Winkel
     */
    public static float normalize(float degrees) {
        float value = degrees % 360.0f;
        value = value < 0.0f ? value + 360.0f : value;
        return value >= 360.0f ? 0.0f : value;
    }

    /**
     * Kürzeste vorzeichenbehaftete Differenz von {@code from} nach {@code to}.
     *
     * @param from Startwinkel
     * @param to   Zielwinkel
     * @return Differenz in {@code [-180°, 180°)}
     */
    public static float shortestDelta(float from, float to) {
        return normalize(to - from + 180.0f) - 180.0f;
    }

    /**
     * Berechnet den Azimut einer Weltrichtung in der XZ-Ebene.
     *
     * @param dx Ost-Anteil
     * @param dz Süd-Anteil
     * @return Azimut in {@code [0°, 360°)}
     */
    public static float azimuthOf(float dx, float dz) {
        return normalize((float) Math.toDegrees(Math.atan2(dx, -dz)));
    }

    /**
     * Setzt die Ziel-Blickrichtung; die Anzeige gleitet in {@link #update(double)} dorthin.
     *
     * @param degrees Azimut
     */
    public void setHeading(float degrees) {
        this.targetHeading = normalize(degrees);
    }

    /**
     * Setzt die Ziel-Blickrichtung aus einem Kamera-Vorwärtsvektor.
     *
     * @param forward Vorwärtsrichtung in Weltkoordinaten
     */
    public void setForward(Vector3fc forward) {
        setHeading(azimuthOf(forward.x(), forward.z()));
    }

    /**
     * Setzt die Blickrichtung ohne Glättung.
     *
     * @param degrees Azimut
     */
    public void snapHeading(float degrees) {
        this.targetHeading = normalize(degrees);
        this.heading = targetHeading;
    }

    /**
     * Liefert die angezeigte Blickrichtung.
     *
     * @return Azimut in {@code [0°, 360°)}
     */
    public float getHeading() {
        return heading;
    }

    /**
     * Setzt die Glättungsrate (größer = schneller).
     *
     * @param rate Rate pro Sekunde
     */
    public void setSmoothingRate(float rate) {
        this.smoothingRate = java.lang.Math.max(0.0f, rate);
    }

    /**
     * Setzt den sichtbaren Winkelausschnitt.
     *
     * @param degrees Sichtfeld in {@code [10°, 360°]}
     */
    public void setFieldOfView(float degrees) {
        this.fieldOfView = java.lang.Math.clamp(degrees, 10.0f, 360.0f);
    }

    /**
     * Setzt die Position des Beobachters.
     *
     * @param position Weltposition
     */
    public void setObserverPosition(Vector3fc position) {
        observer.set(position);
    }

    /**
     * Legt einen Marker an oder verschiebt ihn.
     *
     * @param id       eindeutige ID
     * @param kind     Art
     * @param position Weltposition
     */
    public void putMarker(String id, MarkerKind kind, Vector3fc position) {
        markers.put(Objects.requireNonNull(id, "id"),
                new Marker(id, Objects.requireNonNull(kind, "kind"), new Vector3f(position)));
    }

    /**
     * Entfernt einen Marker.
     *
     * @param id Marker-ID
     */
    public void removeMarker(String id) {
        markers.remove(id);
    }

    /**
     * Liefert die sichtbaren Marker mit Position im aktuellen Layout.
     *
     * @return Projektionen in Einfügereihenfolge
     */
    public List<Projection> visibleMarkers() {
        List<Projection> result = new ArrayList<>();
        for (Marker marker : markers.values()) {
            float dx = marker.position().x - observer.x;
            float dz = marker.position().z - observer.z;
            float x = projectX(azimuthOf(dx, dz));
            if (!Float.isNaN(x)) {
                float distance = observer.distance(marker.position());
                result.add(new Projection(marker.id(), x, java.lang.Math.round(distance) + " m", distance));
            }
        }
        return result;
    }

    /**
     * Liefert die sichtbaren Himmelsrichtungen.
     *
     * @return Projektionen
     */
    public List<Projection> visibleCardinals() {
        List<Projection> result = new ArrayList<>();
        for (int i = 0; i < CARDINALS.length; i++) {
            float x = projectX(i * 45.0f);
            if (!Float.isNaN(x)) {
                result.add(new Projection(CARDINALS[i], x, "", 0.0f));
            }
        }
        return result;
    }

    /**
     * Projiziert einen Azimut auf das Band.
     *
     * @param azimuth Azimut
     * @return Bildschirm-X oder {@code NaN} außerhalb des Sichtfelds
     */
    public float projectX(float azimuth) {
        float delta = shortestDelta(heading, azimuth);
        if (java.lang.Math.abs(delta) > fieldOfView * 0.5f) {
            return Float.NaN;
        }
        Rect2f inner = getContentBounds();
        return inner.x() + inner.width() * (0.5f + delta / fieldOfView);
    }

    @Override
    public void update(double dt) {
        float t = 1.0f - (float) java.lang.Math.exp(-smoothingRate * java.lang.Math.max(0.0, dt));
        heading = normalize(heading + shortestDelta(heading, targetHeading) * t);
        super.update(dt);
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        Rect2f inner = getContentBounds();
        float center = inner.x() + inner.width() * 0.5f;
        UiRenderSupport.drawRect(pipeline, inner.x(), inner.y(), inner.width(), inner.height(),
                ThemePalette.PANEL_GLASS, getAlpha());
        for (Projection p : visibleCardinals()) {
            UiRenderSupport.drawRect(pipeline, p.x(), inner.y(), 1.0f, 6.0f, ThemePalette.TEXT_MUTED, getAlpha());
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, p.id(), p.x() - 6.0f, inner.y() + 8.0f,
                    14.0f, ThemePalette.TEXT_PRIMARY, false);
        }
        for (Projection p : visibleMarkers()) {
            String color = markers.get(p.id()).kind() == MarkerKind.NPC
                    ? ThemePalette.SUCCESS : ThemePalette.ACTIVE_SELECTED;
            UiRenderSupport.drawRect(pipeline, p.x() - 4.0f, inner.y() + inner.height() - 22.0f, 8.0f, 8.0f,
                    color, getAlpha());
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, p.badge(), p.x() - 14.0f,
                    inner.y() + inner.height() - 12.0f, 11.0f, ThemePalette.TEXT_MUTED, false);
        }
        UiRenderSupport.drawRect(pipeline, center - 1.0f, inner.y(), 2.0f, inner.height(),
                ThemePalette.ACCENT_HOVER, getAlpha());
    }
}
