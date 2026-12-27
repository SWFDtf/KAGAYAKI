package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Minimap-HUD mit Kachel- oder Vektorkarte, Fog-of-War, Blickkegel, Quest-Markern und stufenlosem Zoom
 * ({@code #1836}). Weltkoordinaten entsprechen Texeln der {@link FogOfWarMask} (Ursprung oben links). Die Karte
 * wird nur nach Änderungen neu gerastert, die Maske nur im geänderten Rechteck hochgeladen. Der GL-Kontext muss
 * beim Rendern und bei {@link #dispose()} aktuell sein.
 */
public final class MinimapWidget extends UiNode {

    /** Kleinster Zoom (ganze Karte). */
    public static final float MIN_ZOOM = 1.0f;

    /** Größter Zoom. */
    public static final float MAX_ZOOM = 8.0f;

    private static final float ZOOM_PER_WHEEL_STEP = 1.15f;
    private static final int CONE_SIZE = 64;
    private static final float MARKER_SIZE = 8.0f;

    /**
     * Quest-Marker.
     *
     * @param id       eindeutige Kennung
     * @param x        Welt-x
     * @param y        Welt-y
     * @param colorHex Farbe
     */
    public record QuestMarker(String id, float x, float y, String colorHex) {
    }

    private record Segment(float x0, float y0, float x1, float y1, float width, String colorHex) {
    }

    private final FogOfWarMask fog;
    private final Map<String, QuestMarker> markers = new LinkedHashMap<>();
    private final List<Segment> segments = new ArrayList<>();
    private int tileColumns;
    private int tileRows;
    private int[] tiles;
    private String[] tileColors;
    private float playerX;
    private float playerY;
    private float headingDegrees;
    private float coneHalfAngleDegrees = 35.0f;
    private float coneLength = 60.0f;
    private float zoom = MIN_ZOOM;
    private boolean mapDirty = true;
    private Texture mapTexture;
    private Texture coneTexture;
    private float bakedHalfAngle = -1.0f;
    private int fogTexture;
    private ByteBuffer upload;

    /**
     * Erzeugt eine Minimap über einer Karte von {@code worldWidth × worldHeight} Einheiten.
     *
     * @param worldWidth  Breite der Fog-Maske
     * @param worldHeight Höhe der Fog-Maske
     */
    public MinimapWidget(int worldWidth, int worldHeight) {
        this.fog = new FogOfWarMask(worldWidth, worldHeight);
        this.playerX = worldWidth * 0.5f;
        this.playerY = worldHeight * 0.5f;
        setPreferredSize(220.0f, 220.0f);
    }

    /**
     * Fog-of-War-Maske.
     *
     * @return Maske
     */
    public FogOfWarMask fog() {
        return fog;
    }

    /**
     * Setzt eine Kachelkarte, die die gesamte Welt abdeckt.
     *
     * @param columns Spalten
     * @param rows    Zeilen
     * @param indices Kachelindizes zeilenweise ({@code columns * rows})
     * @param colors  Hex-Farbe je Index
     */
    public void setTileMap(int columns, int rows, int[] indices, String[] colors) {
        if (columns <= 0 || rows <= 0 || indices.length != columns * rows) {
            throw new IllegalArgumentException("Kachelkarte passt nicht: " + columns + "x" + rows);
        }
        this.tileColumns = columns;
        this.tileRows = rows;
        this.tiles = indices.clone();
        this.tileColors = colors.clone();
        this.mapDirty = true;
    }

    /**
     * Fügt eine Linie der Vektorkarte hinzu (wird über die Kacheln gezeichnet).
     *
     * @param x0       Start x
     * @param y0       Start y
     * @param x1       Ende x
     * @param y1       Ende y
     * @param width    Strichbreite in Welteinheiten
     * @param colorHex Farbe
     */
    public void addVectorLine(float x0, float y0, float x1, float y1, float width, String colorHex) {
        segments.add(new Segment(x0, y0, x1, y1, width, colorHex));
        this.mapDirty = true;
    }

    /**
     * Setzt Position und Blickrichtung des Spielers und deckt den Umkreis auf.
     *
     * @param x            Welt-x
     * @param y            Welt-y
     * @param heading      Grad im Uhrzeigersinn, 0 = nach oben
     * @param revealRadius Sichtradius in Welteinheiten
     */
    public void setPlayer(float x, float y, float heading, float revealRadius) {
        this.playerX = x;
        this.playerY = y;
        this.headingDegrees = heading;
        fog.reveal(x, y, revealRadius, revealRadius * 0.25f);
    }

    /**
     * Konfiguriert den Blickkegel.
     *
     * @param halfAngleDegrees halber Öffnungswinkel
     * @param length           Länge in Welteinheiten
     */
    public void setViewCone(float halfAngleDegrees, float length) {
        this.coneHalfAngleDegrees = Math.clamp(halfAngleDegrees, 1.0f, 89.0f);
        this.coneLength = Math.max(1.0f, length);
    }

    /**
     * Setzt oder ersetzt einen Quest-Marker.
     *
     * @param marker Marker
     */
    public void putMarker(QuestMarker marker) {
        Objects.requireNonNull(marker, "marker");
        markers.put(marker.id(), marker);
    }

    /**
     * Entfernt einen Quest-Marker.
     *
     * @param id Kennung
     */
    public void removeMarker(String id) {
        markers.remove(id);
    }

    /**
     * Setzt den Zoom stufenlos.
     *
     * @param value Faktor, auf {@link #MIN_ZOOM}..{@link #MAX_ZOOM} begrenzt
     */
    public void setZoom(float value) {
        this.zoom = Math.clamp(value, MIN_ZOOM, MAX_ZOOM);
    }

    /**
     * Aktueller Zoom.
     *
     * @return Faktor
     */
    public float zoom() {
        return zoom;
    }

    /**
     * Sichtbarer Weltausschnitt: um den Spieler zentriert, an den Kartenrändern geklemmt.
     *
     * @return Ausschnitt in Welteinheiten
     */
    public Rect2f viewRect() {
        float w = fog.width() / zoom;
        float h = fog.height() / zoom;
        float x = Math.clamp(playerX - w * 0.5f, 0.0f, fog.width() - w);
        float y = Math.clamp(playerY - h * 0.5f, 0.0f, fog.height() - h);
        return new Rect2f(x, y, w, h);
    }

    /**
     * Bildschirmposition eines Markers; außerhalb des Ausschnitts wird er an den Rand geklemmt.
     *
     * @param id Kennung
     * @return Mittelpunkt in Canvas-Koordinaten oder {@code null}, wenn unbekannt
     */
    public float[] markerScreenPosition(String id) {
        QuestMarker marker = markers.get(id);
        if (marker == null) {
            return null;
        }
        Rect2f view = viewRect();
        Rect2f b = getContentBounds();
        float half = MARKER_SIZE * 0.5f;
        float sx = b.x() + (marker.x() - view.x()) / view.width() * b.width();
        float sy = b.y() + (marker.y() - view.y()) / view.height() * b.height();
        return new float[]{
            Math.clamp(sx, b.x() + half, Math.max(b.x() + half, b.right() - half)),
            Math.clamp(sy, b.y() + half, Math.max(b.y() + half, b.bottom() - half))
        };
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        setZoom((float) (zoom * Math.pow(ZOOM_PER_WHEEL_STEP, scrollY)));
        return true;
    }

    /**
     * Lädt nur die geänderte Masken-Region hoch (beim ersten Mal die ganze Textur). Wird von {@code render}
     * aufgerufen und braucht einen aktuellen GL-Kontext.
     */
    public void uploadFog() {
        RenderPipeline2D.flushPendingQuads();
        boolean create = fogTexture == 0;
        int[] region = fog.consumeDirtyRegion();
        if (create) {
            region = new int[]{0, 0, fog.width(), fog.height()};
            upload = MemoryUtil.memAlloc(fog.width() * fog.height());
        } else if (region == null) {
            return;
        }
        // Nur die geänderten Zeilen in den nativen Puffer kopieren.
        for (int row = 0; row < region[3]; row++) {
            int from = (region[1] + row) * fog.width() + region[0];
            upload.put(row * region[2], fog.data(), from, region[2]);
        }
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        int previousAlignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT);
        if (create) {
            fogTexture = GL11.glGenTextures();
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, fogTexture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        if (create) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            // Rot-Kanal als Alpha, Farbe schwarz: passt zum premultiplied Blending der Pipeline.
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_R, GL11.GL_ZERO);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_G, GL11.GL_ZERO);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_B, GL11.GL_ZERO);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_A, GL11.GL_RED);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, region[2], region[3], 0,
                    GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, upload);
        } else {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, region[0], region[1], region[2], region[3],
                    GL11.GL_RED, GL11.GL_UNSIGNED_BYTE, upload);
        }
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, previousAlignment);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, previousTexture);
    }

    /** Rastert Kacheln und Vektorlinien in ein RGBA-Bild in Weltauflösung (oben zuerst). */
    byte[] bakeMap() {
        int w = fog.width();
        int h = fog.height();
        byte[] rgba = new byte[w * h * 4];
        float[] background = ThemePalette.straightRgba(ThemePalette.PANEL_SURFACE);
        float[][] palette = null;
        if (tiles != null) {
            palette = new float[tileColors.length][];
            for (int i = 0; i < tileColors.length; i++) {
                palette[i] = ThemePalette.straightRgba(tileColors[i]);
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float[] color = background;
                if (palette != null) {
                    int index = tiles[y * tileRows / h * tileColumns + x * tileColumns / w];
                    color = index >= 0 && index < palette.length ? palette[index] : background;
                }
                put(rgba, (y * w + x) * 4, color);
            }
        }
        for (Segment s : segments) {
            float[] color = ThemePalette.straightRgba(s.colorHex());
            float dx = s.x1() - s.x0();
            float dy = s.y1() - s.y0();
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
            int half = Math.max(0, (int) (s.width() * 0.5f));
            for (int i = 0; i <= steps; i++) {
                int cx = (int) (s.x0() + dx * i / steps);
                int cy = (int) (s.y0() + dy * i / steps);
                for (int y = Math.max(0, cy - half); y <= Math.min(h - 1, cy + half); y++) {
                    for (int x = Math.max(0, cx - half); x <= Math.min(w - 1, cx + half); x++) {
                        put(rgba, (y * w + x) * 4, color);
                    }
                }
            }
        }
        return rgba;
    }

    private static void put(byte[] rgba, int at, float[] color) {
        rgba[at] = (byte) Math.round(color[0] * 255);
        rgba[at + 1] = (byte) Math.round(color[1] * 255);
        rgba[at + 2] = (byte) Math.round(color[2] * 255);
        rgba[at + 3] = (byte) 255;
    }

    /** Kegel nach oben mit Spitze in der Bildmitte, premultiplied weiß. */
    private byte[] bakeCone() {
        byte[] rgba = new byte[CONE_SIZE * CONE_SIZE * 4];
        float center = CONE_SIZE * 0.5f;
        double limit = Math.toRadians(coneHalfAngleDegrees);
        for (int y = 0; y < CONE_SIZE; y++) {
            for (int x = 0; x < CONE_SIZE; x++) {
                float dx = x + 0.5f - center;
                float dy = center - (y + 0.5f);
                double dist = Math.hypot(dx, dy);
                if (dist <= center && Math.abs(Math.atan2(dx, dy)) <= limit) {
                    int a = (int) (110 * (1.0 - dist / center * 0.7));
                    int at = (y * CONE_SIZE + x) * 4;
                    rgba[at] = (byte) a;
                    rgba[at + 1] = (byte) a;
                    rgba[at + 2] = (byte) a;
                    rgba[at + 3] = (byte) a;
                }
            }
        }
        return rgba;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getContentBounds();
        if (b.width() <= 0.0f || b.height() <= 0.0f) {
            return;
        }
        if (mapDirty || mapTexture == null) {
            if (mapTexture != null) {
                mapTexture.dispose();
            }
            mapTexture = Texture.createFromRgba(fog.width(), fog.height(), bakeMap(), true, "minimap-map");
            mapDirty = false;
        }
        if (coneTexture == null || bakedHalfAngle != coneHalfAngleDegrees) {
            if (coneTexture != null) {
                coneTexture.dispose();
            }
            coneTexture = Texture.createFromRgba(CONE_SIZE, CONE_SIZE, bakeCone(), true, "minimap-cone");
            bakedHalfAngle = coneHalfAngleDegrees;
        }
        uploadFog();
        Rect2f view = viewRect();
        Rect2f uv = new Rect2f(view.x() / fog.width(), view.y() / fog.height(),
                view.width() / fog.width(), view.height() / fog.height());
        float[] tint = {1.0f, 1.0f, 1.0f, getAlpha()};
        pipeline.drawTexturedQuad(mapTexture.getTextureId(), b.x(), b.y(), b.width(), b.height(), uv, tint, null);
        pipeline.drawTexturedQuad(fogTexture, b.x(), b.y(), b.width(), b.height(), uv, tint, null);

        float px = b.x() + (playerX - view.x()) / view.width() * b.width();
        float py = b.y() + (playerY - view.y()) / view.height() * b.height();
        float reach = coneLength / view.width() * b.width();
        // Der Kegel darf den Widget-Rand nicht überragen.
        float radius = Math.min(reach, Math.min(Math.min(px - b.x(), b.right() - px),
                Math.min(py - b.y(), b.bottom() - py)));
        if (radius > 1.0f) {
            pipeline.drawTexturedQuad(coneTexture.getTextureId(), px - radius, py - radius, radius * 2, radius * 2,
                    null, tint, null, headingDegrees, 0.5f, 0.5f);
        }
        for (QuestMarker marker : markers.values()) {
            float[] at = markerScreenPosition(marker.id());
            float[] rgb = ThemePalette.straightRgba(marker.colorHex());
            pipeline.drawRect(at[0] - MARKER_SIZE * 0.5f, at[1] - MARKER_SIZE * 0.5f, MARKER_SIZE, MARKER_SIZE,
                    rgb[0], rgb[1], rgb[2], getAlpha());
        }
        UiRenderSupport.drawRect(pipeline, px - 3.0f, py - 3.0f, 6.0f, 6.0f, ThemePalette.TEXT_PRIMARY, getAlpha());
    }

    /** Gibt Texturen und nativen Puffer frei. */
    public void dispose() {
        RenderPipeline2D.flushPendingQuads();
        if (mapTexture != null) {
            mapTexture.dispose();
            mapTexture = null;
        }
        if (coneTexture != null) {
            coneTexture.dispose();
            coneTexture = null;
        }
        if (fogTexture != 0) {
            GL11.glDeleteTextures(fogTexture);
            fogTexture = 0;
            MemoryUtil.memFree(upload);
            upload = null;
        }
    }
}
