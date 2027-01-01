package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.openal.AL10;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Richtungs-Audio-Radar für gehörlose Spieler ({@code #1879}). Liest Hörer und verfolgte OpenAL-Quellen des
 * aktuellen Kontexts und zeichnet je spielender Quelle einen farb- und iconcodierten Bogen, dessen Mitte genau in
 * der Richtung der Quelle liegt (nicht auf feste Sektoren gerundet).
 */
public final class DirectionalAudioRadarHud extends UiNode {

    /** Geräuschart. */
    public enum Category {
        /** Schritte (Icon: zwei Punkte). */
        FOOTSTEPS("#58a6ff"),
        /** Alarm (Icon: Ausrufezeichen). */
        ALARM("#f85149"),
        /** Tür (Icon: Rahmen). */
        DOOR("#d29922"),
        /** Sprache (Icon: drei Balken). */
        SPEECH("#3fb950"),
        /** Explosion (Icon: Stern). */
        EXPLOSION("#ff7b00");

        private final String colorHex;

        Category(String colorHex) {
            this.colorHex = colorHex;
        }

        /**
         * Farbcode.
         *
         * @return Hex-Farbe
         */
        public String colorHex() {
            return colorHex;
        }
    }

    /**
     * Angezeigte Quelle.
     *
     * @param source         OpenAL-Quelle
     * @param category       Art
     * @param bearingDegrees Richtung im Uhrzeigersinn, {@code 0} = vorn
     */
    public record Blip(int source, Category category, float bearingDegrees) {
    }

    private static final float SWEEP = 30.0f;
    private static final int EDGE_MARGIN = 32;
    private static final int VIEW_HALF_ANGLE = 50;

    private final Map<Integer, Category> tracked = new LinkedHashMap<>();
    private List<Blip> blips = List.of();
    private boolean edgeMode;

    /** Erzeugt das Widget ohne Inhalt. */
    public DirectionalAudioRadarHud() {
    }

    /**
     * Verfolgt eine Quelle.
     *
     * @param source   OpenAL-Quellname
     * @param category Art
     */
    public void track(int source, Category category) {
        tracked.put(source, category);
    }

    /**
     * Beendet das Verfolgen.
     *
     * @param source OpenAL-Quellname
     */
    public void untrack(int source) {
        tracked.remove(source);
    }

    /**
     * Schaltet von der Radarscheibe auf Richtungspfeile am Bildschirmrand um ({@code #2082}); in diesem Modus
     * entsprechen die Widget-Grenzen dem Bildschirm, und Quellen im Blickfeld werden nicht angezeigt.
     *
     * @param enabled Randmodus
     */
    public void setEdgeMode(boolean enabled) {
        edgeMode = enabled;
    }

    /**
     * Punkt am Rand eines Rechtecks in Richtung einer Quelle.
     *
     * @param screen         Bildschirmrechteck (y nach unten)
     * @param bearingDegrees Richtung im Uhrzeigersinn, {@code 0} = vorn = oben
     * @return Mittelpunkt des Indikators, um {@value #EDGE_MARGIN} Pixel eingerückt
     */
    public static Vector2f edgePosition(Rect2f screen, float bearingDegrees) {
        double a = Math.toRadians(bearingDegrees);
        double dx = Math.sin(a);
        double dy = -Math.cos(a);
        double halfW = screen.width() / 2 - EDGE_MARGIN;
        double halfH = screen.height() / 2 - EDGE_MARGIN;
        double t = Math.min(halfW / Math.max(1e-9, Math.abs(dx)), halfH / Math.max(1e-9, Math.abs(dy)));
        return new Vector2f((float) (screen.x() + screen.width() / 2 + dx * t),
                (float) (screen.y() + screen.height() / 2 + dy * t));
    }

    /**
     * Im Randmodus gezeigte Indikatoren.
     *
     * @return Quellen außerhalb des Blickfelds (mehr als {@value #VIEW_HALF_ANGLE}° von vorn)
     */
    public List<Blip> offscreenBlips() {
        return blips.stream().filter(b -> Math.abs(b.bearingDegrees()) > VIEW_HALF_ANGLE).toList();
    }

    /**
     * Richtung einer Position relativ zum Hörer in seiner Blickebene.
     *
     * @param offset  Quelle minus Hörer
     * @param forward Blickrichtung
     * @param up      Oben-Vektor
     * @return Grad in {@code (-180, 180]}, rechts positiv
     */
    public static float bearing(Vector3f offset, Vector3f forward, Vector3f up) {
        Vector3f f = new Vector3f(forward).normalize();
        Vector3f right = new Vector3f(f).cross(up).normalize();
        return (float) Math.toDegrees(Math.atan2(offset.dot(right), offset.dot(f)));
    }

    /** Liest Hörer und Quellen aus dem aktuellen OpenAL-Kontext. */
    public void sampleOpenAl() {
        float[] orientation = new float[6];
        AL10.alGetListenerfv(AL10.AL_ORIENTATION, orientation);
        Vector3f listener = listenerPosition();
        Vector3f forward = new Vector3f(orientation[0], orientation[1], orientation[2]);
        Vector3f up = new Vector3f(orientation[3], orientation[4], orientation[5]);
        List<Blip> next = new ArrayList<>();
        float[] x = new float[1];
        float[] y = new float[1];
        float[] z = new float[1];
        for (Map.Entry<Integer, Category> entry : tracked.entrySet()) {
            int source = entry.getKey();
            if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING) {
                continue;
            }
            AL10.alGetSource3f(source, AL10.AL_POSITION, x, y, z);
            Vector3f position = new Vector3f(x[0], y[0], z[0]);
            float degrees = AL10.alGetSourcei(source, AL10.AL_SOURCE_RELATIVE) == AL10.AL_TRUE
                    ? bearing(position, new Vector3f(0, 0, -1), new Vector3f(0, 1, 0))
                    : bearing(position.sub(listener), forward, up);
            next.add(new Blip(source, entry.getValue(), degrees));
        }
        blips = List.copyOf(next);
    }

    private static Vector3f listenerPosition() {
        float[] x = new float[1];
        float[] y = new float[1];
        float[] z = new float[1];
        AL10.alGetListener3f(AL10.AL_POSITION, x, y, z);
        return new Vector3f(x[0], y[0], z[0]);
    }

    /**
     * Zuletzt gelesene Quellen.
     *
     * @return Anzeigen
     */
    public List<Blip> blips() {
        return blips;
    }

    /**
     * Setzt Anzeigen direkt (ohne OpenAL, z. B. Vorschau).
     *
     * @param next Anzeigen
     */
    public void show(List<Blip> next) {
        blips = List.copyOf(next);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float cx = b.x() + b.width() / 2;
        float cy = b.y() + b.height() / 2;
        float r = Math.min(b.width(), b.height()) / 2 - 2;
        float alpha = getAlpha();
        if (edgeMode) {
            for (Blip blip : offscreenBlips()) {
                Vector2f p = edgePosition(b, blip.bearingDegrees());
                String hex = blip.category().colorHex();
                UiRenderSupport.drawRoundedRect(pipeline, p.x - 16, p.y - 16, 32, 32, 16, "#0d1117", 2, hex, alpha);
                icon(pipeline, blip.category(), p.x, p.y, hex, alpha);
            }
            return;
        }
        for (Blip blip : blips) {
            String hex = blip.category().colorHex();
            HudPaint.sector(pipeline, cx, cy, r - 10, r, blip.bearingDegrees() - SWEEP / 2, SWEEP, hex, alpha, null);
            double a = Math.toRadians(blip.bearingDegrees());
            icon(pipeline, blip.category(), cx + (float) Math.sin(a) * (r - 24),
                    cy - (float) Math.cos(a) * (r - 24), hex, alpha);
        }
    }

    private static void icon(RenderPipeline2D pipeline, Category category, float x, float y, String hex, float a) {
        switch (category) {
            case FOOTSTEPS -> {
                UiRenderSupport.drawRoundedRect(pipeline, x - 8, y - 6, 6, 9, 3, hex, 0, null, a);
                UiRenderSupport.drawRoundedRect(pipeline, x + 2, y - 2, 6, 9, 3, hex, 0, null, a);
            }
            case ALARM -> {
                UiRenderSupport.drawRect(pipeline, x - 2, y - 8, 4, 10, hex, a);
                UiRenderSupport.drawRect(pipeline, x - 2, y + 4, 4, 4, hex, a);
            }
            case DOOR -> UiRenderSupport.drawRoundedRect(pipeline, x - 6, y - 8, 12, 16, 1, null, 2, hex, a);
            case EXPLOSION -> {
                UiRenderSupport.drawRect(pipeline, x - 2, y - 9, 4, 18, hex, a);
                UiRenderSupport.drawRect(pipeline, x - 9, y - 2, 18, 4, hex, a);
                UiRenderSupport.drawRect(pipeline, x - 5, y - 5, 10, 10, hex, a);
            }
            case SPEECH -> {
                UiRenderSupport.drawRect(pipeline, x - 8, y - 3, 3, 6, hex, a);
                UiRenderSupport.drawRect(pipeline, x - 2, y - 8, 3, 16, hex, a);
                UiRenderSupport.drawRect(pipeline, x + 4, y - 5, 3, 10, hex, a);
            }
        }
    }
}
