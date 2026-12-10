package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Verschachtelter Scissor- und Rounded-Clip-Stack ({@code #1832}) für {@code overflow: hidden}-Container mit
 * {@code border-radius}.
 *
 * <p>Jeder {@link Clip} ist ein ganzzahliges Rechteck in Framebuffer-Pixeln (Ursprung unten links, wie bei
 * {@code glScissor}) mit optionalem Eckenradius. Die Tiefe ist unbegrenzt. Die Maskierung besteht aus zwei Teilen:
 * Das Hardware-Scissor ist der Schnitt aller Rechtecke ({@link #scissor()}), die Rundungen prüft der Fragment-Shader
 * ({@link #FRAGMENT_GLSL}) für jeden gerundeten Eintrag per Signed-Distance-Funktion der Rounded-Box am Pixelzentrum.
 * Die Daten dafür liefert {@link #shaderData()} als Zeile einer {@code RGBA32F}-Textur (zwei Texel je Eintrag),
 * deshalb ist die Anzahl nur durch die Texturbreite begrenzt. Gerundete Einträge, die eine innere Maske ohnehin
 * vollständig umschließt (inneres Rechteck liegt um den Radius eingerückt im äußeren), entfallen aus den Shader-Daten;
 * Einträge ohne Rundung deckt allein das Scissor ab.</p>
 */
public final class RoundedScissorStack {

    /**
     * Ein Clip-Eintrag.
     *
     * @param x      linke Kante in Pixeln
     * @param y      untere Kante in Pixeln
     * @param w      Breite in Pixeln
     * @param h      Höhe in Pixeln
     * @param radius Eckenradius in Pixeln (wird auf {@code min(w, h) / 2} begrenzt)
     */
    public record Clip(int x, int y, int w, int h, float radius) {

        /**
         * Prüft den Eintrag.
         *
         * @throws IllegalArgumentException bei negativer Größe oder negativem Radius
         */
        public Clip {
            if (w < 0 || h < 0 || radius < 0f) {
                throw new IllegalArgumentException("Ungültiger Clip");
            }
        }

        /**
         * Liefert den wirksamen Radius.
         *
         * @return Radius begrenzt auf die halbe kürzere Kante
         */
        public float effectiveRadius() {
            return Math.min(radius, Math.min(w, h) / 2.0f);
        }

        /**
         * Prüft, ob ein Punkt in der gerundeten Fläche liegt.
         *
         * @param px X in Pixelkoordinaten
         * @param py Y in Pixelkoordinaten
         * @return {@code true}, wenn innerhalb (Rand eingeschlossen)
         */
        public boolean contains(double px, double py) {
            double r = effectiveRadius();
            double qx = Math.abs(px - (x + w / 2.0)) - (w / 2.0 - r);
            double qy = Math.abs(py - (y + h / 2.0)) - (h / 2.0 - r);
            double outside = Math.hypot(Math.max(qx, 0.0), Math.max(qy, 0.0));
            double sdf = outside + Math.min(Math.max(qx, qy), 0.0) - r;
            return sdf <= 0.0;
        }
    }

    /** Anzahl der {@code float}-Werte je Eintrag in {@link #shaderData()} (zwei RGBA-Texel). */
    public static final int FLOATS_PER_CLIP = 8;

    /**
     * GLSL-Funktion (330 core): {@code float roundedClipMask(sampler2D data, int count)} liefert {@code 1.0} für
     * Fragmente innerhalb aller gerundeten Clips, sonst {@code 0.0}. {@code data} ist die Textur aus
     * {@link #shaderData()} (Breite {@code 2 · count}, Höhe 1, {@code RGBA32F}, nearest), ausgewertet am
     * Pixelzentrum {@code gl_FragCoord.xy}.
     */
    public static final String FRAGMENT_GLSL = """
            float roundedClipMask(sampler2D data, int count) {
                for (int i = 0; i < count; i++) {
                    vec4 rect = texelFetch(data, ivec2(2 * i, 0), 0);
                    float r = texelFetch(data, ivec2(2 * i + 1, 0), 0).x;
                    vec2 center = (rect.xy + rect.zw) * 0.5;
                    vec2 q = abs(gl_FragCoord.xy - center) - ((rect.zw - rect.xy) * 0.5 - r);
                    float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
                    if (sdf > 0.0) {
                        return 0.0;
                    }
                }
                return 1.0;
            }
            """;

    private final List<Clip> clips = new ArrayList<>();

    /** Erzeugt einen leeren Stack. */
    public RoundedScissorStack() {
    }

    /**
     * Legt einen Container-Clip auf den Stack.
     *
     * @param clip Clip
     */
    public void push(Clip clip) {
        clips.add(Objects.requireNonNull(clip, "clip"));
    }

    /**
     * Entfernt den obersten Clip.
     *
     * @return der entfernte Clip
     * @throws IllegalStateException wenn der Stack leer ist
     */
    public Clip pop() {
        if (clips.isEmpty()) {
            throw new IllegalStateException("Clip-Stack ist leer");
        }
        return clips.remove(clips.size() - 1);
    }

    /**
     * Liefert die Tiefe des Stacks.
     *
     * @return Anzahl der Einträge
     */
    public int depth() {
        return clips.size();
    }

    /**
     * Berechnet das Hardware-Scissor (Schnitt aller Rechtecke).
     *
     * @return {@code {x, y, w, h}}; bei leerem Schnitt {@code w = h = 0}; bei leerem Stack {@code null}
     */
    public int[] scissor() {
        if (clips.isEmpty()) {
            return null;
        }
        long x0 = Long.MIN_VALUE;
        long y0 = Long.MIN_VALUE;
        long x1 = Long.MAX_VALUE;
        long y1 = Long.MAX_VALUE;
        for (Clip c : clips) {
            x0 = Math.max(x0, c.x());
            y0 = Math.max(y0, c.y());
            x1 = Math.min(x1, (long) c.x() + c.w());
            y1 = Math.min(y1, (long) c.y() + c.h());
        }
        if (x1 <= x0 || y1 <= y0) {
            return new int[]{(int) x0, (int) y0, 0, 0};
        }
        return new int[]{(int) x0, (int) y0, (int) (x1 - x0), (int) (y1 - y0)};
    }

    /**
     * Prüft, ob ein Pixel (am Pixelzentrum) innerhalb aller Clips liegt – die Referenz für den Shader.
     *
     * @param pixelX Spalte
     * @param pixelY Zeile
     * @return {@code true}, wenn das Pixel gezeichnet wird
     */
    public boolean containsPixel(int pixelX, int pixelY) {
        for (Clip c : clips) {
            if (!c.contains(pixelX + 0.5, pixelY + 0.5)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Liefert die Einträge, die der Shader noch prüfen muss (gerundet und nicht von einer inneren Maske umschlossen).
     *
     * @return Einträge von außen nach innen
     */
    public List<Clip> shaderClips() {
        List<Clip> out = new ArrayList<>();
        for (int i = 0; i < clips.size(); i++) {
            Clip a = clips.get(i);
            float r = a.effectiveRadius();
            if (r <= 0f) {
                continue;
            }
            boolean redundant = false;
            for (int j = 0; j < clips.size() && !redundant; j++) {
                Clip b = clips.get(j);
                redundant = j != i && b.x() >= a.x() + r && b.y() >= a.y() + r && (long) b.x() + b.w() <= a.x()
                        + a.w() - r && (long) b.y() + b.h() <= a.y() + a.h() - r;
            }
            if (!redundant) {
                out.add(a);
            }
        }
        return out;
    }

    /**
     * Packt {@link #shaderClips()} für die Shader-Textur: je Eintrag {@code x0, y0, x1, y1} und
     * {@code radius, 0, 0, 0}.
     *
     * @return Floats ({@value #FLOATS_PER_CLIP} je Eintrag)
     */
    public float[] shaderData() {
        List<Clip> list = shaderClips();
        float[] data = new float[list.size() * FLOATS_PER_CLIP];
        for (int i = 0; i < list.size(); i++) {
            Clip c = list.get(i);
            int o = i * FLOATS_PER_CLIP;
            data[o] = c.x();
            data[o + 1] = c.y();
            data[o + 2] = (float) ((long) c.x() + c.w());
            data[o + 3] = (float) ((long) c.y() + c.h());
            data[o + 4] = c.effectiveRadius();
        }
        return data;
    }
}
