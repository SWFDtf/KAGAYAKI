package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Beschränkt Post-Effekte über einen ID-Puffer auf bestimmte Render-Layer oder Charakter-IDs ({@code #1553}).
 *
 * <p>Je Pixel steht im ID-Puffer die Kennung der zuoberst sichtbaren Figur ({@link #idFor}). Der Effekt wirkt nur auf
 * ausgewählte Pixel, und versetzte Abtastungen zählen nur, wenn sie in derselben Figur liegen; so bleiben alle
 * übrigen Pixel bitgleich und keine Nachbarfarbe wandert in die Figur. Der Aufrufer füllt den Puffer beim Zeichnen
 * ({@link #stamp}); eine Anbindung an {@link RenderPipeline2D} gibt es noch nicht.</p>
 */
public final class SelectiveFxMask {

    /** Verfügbare Effekte. */
    public enum Effect {
        /** Zeilenversatz mit Kanaltrennung. */
        GLITCH,
        /** Grobe Pixelblöcke. */
        PIXELATE,
        /** Farbumkehr. */
        INVERT,
        /** Aufhellendes Leuchten. */
        GLOW
    }

    /** Fragment-Shader. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uIds;
            uniform int uSelected[32];
            uniform int uCount;
            uniform int uEffect;
            uniform int uAmount;
            out vec4 fragColor;
            int idAt(ivec2 p) {
                return int(texelFetch(uIds, p, 0).r * 255.0 + 0.5);
            }
            vec3 same(ivec2 p, ivec2 q, int id) {
                ivec2 size = textureSize(uSource, 0);
                bool inside = all(greaterThanEqual(q, ivec2(0))) && all(lessThan(q, size));
                return texelFetch(uSource, inside && idAt(q) == id ? q : p, 0).rgb;
            }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec4 src = texelFetch(uSource, p, 0);
                int id = idAt(p);
                bool selected = false;
                for (int i = 0; i < uCount; ++i) {
                    selected = selected || uSelected[i] == id;
                }
                if (!selected) {
                    fragColor = src;
                    return;
                }
                vec3 c = src.rgb;
                if (uEffect == 0) {
                    int shift = ((p.y / 3) % 2 == 0 ? 1 : -1) * uAmount;
                    c = vec3(same(p, p + ivec2(shift, 0), id).r, src.g, same(p, p - ivec2(shift, 0), id).b);
                } else if (uEffect == 1) {
                    c = same(p, p - p % uAmount + uAmount / 2, id);
                } else if (uEffect == 2) {
                    c = 1.0 - src.rgb;
                } else {
                    vec3 halo = same(p, p + ivec2(uAmount, 0), id) + same(p, p - ivec2(uAmount, 0), id)
                            + same(p, p + ivec2(0, uAmount), id) + same(p, p - ivec2(0, uAmount), id);
                    c = min(src.rgb + 0.125 * halo, vec3(1.0));
                }
                fragColor = vec4(c, src.a);
            }
            """;

    private record Owner(String layer, String character) {
    }

    private final int width;
    private final int height;
    private final byte[] ids;
    private final List<Owner> owners = new ArrayList<>();
    private final Set<String> layers = new HashSet<>();
    private final Set<String> characters = new HashSet<>();

    /**
     * Erzeugt einen leeren ID-Puffer.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public SelectiveFxMask(int width, int height) {
        this.width = width;
        this.height = height;
        this.ids = new byte[width * height];
    }

    /**
     * Liefert die Kennung zu Ebene und Figur (höchstens 255 Kombinationen).
     *
     * @param layer     Ebenenname
     * @param character Charakter-ID
     * @return Kennung {@code 1..255}
     */
    public int idFor(String layer, String character) {
        Owner owner = new Owner(layer, character);
        int i = owners.indexOf(owner);
        if (i < 0) {
            if (owners.size() == 255) {
                throw new IllegalStateException("Mehr als 255 Figuren");
            }
            owners.add(owner);
            i = owners.size() - 1;
        }
        return i + 1;
    }

    /** Leert den ID-Puffer. */
    public void clear() {
        java.util.Arrays.fill(ids, (byte) 0);
    }

    /**
     * Zeichnet die Deckung einer Figur in Zeichenreihenfolge; spätere Figuren verdecken frühere.
     *
     * @param id    Kennung aus {@link #idFor}
     * @param x     linke Kante
     * @param y     obere Kante
     * @param w     Breite
     * @param h     Höhe
     * @param alpha Deckung je Texel ({@code w·h}); Werte ab {@code 0,5} zählen
     */
    public void stamp(int id, int x, int y, int w, int h, float[] alpha) {
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                int px = x + i;
                int py = y + j;
                if (px >= 0 && py >= 0 && px < width && py < height && alpha[j * w + i] >= 0.5f) {
                    ids[py * width + px] = (byte) id;
                }
            }
        }
    }

    /**
     * Wählt eine ganze Ebene.
     *
     * @param layer Ebenenname
     */
    public void selectLayer(String layer) {
        layers.add(layer);
    }

    /**
     * Wählt eine Figur.
     *
     * @param character Charakter-ID
     */
    public void selectCharacter(String character) {
        characters.add(character);
    }

    /**
     * Liefert die ausgewählten Kennungen.
     *
     * @return Kennungen
     */
    public int[] selectedIds() {
        return java.util.stream.IntStream.rangeClosed(1, owners.size())
                .filter(i -> layers.contains(owners.get(i - 1).layer())
                        || characters.contains(owners.get(i - 1).character()))
                .limit(32).toArray();
    }

    private int at(int x, int y) {
        return ids[y * width + x] & 0xFF;
    }

    /**
     * CPU-Referenz des Shaders.
     *
     * @param rgb    Bild, {@code 3·w·h}
     * @param effect Effekt
     * @param amount Versatz bzw. Blockgröße in Pixeln ({@code >= 1})
     * @return Ausgabe
     */
    public float[] apply(float[] rgb, Effect effect, int amount) {
        float[] out = rgb.clone();
        boolean[] selected = new boolean[256];
        for (int id : selectedIds()) {
            selected[id] = true;
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int id = at(x, y);
                if (!selected[id]) {
                    continue;
                }
                int o = (y * width + x) * 3;
                if (effect == Effect.GLITCH) {
                    int shift = ((y / 3) % 2 == 0 ? 1 : -1) * amount;
                    out[o] = rgb[same(x, y, x + shift, y, id)];
                    out[o + 2] = rgb[same(x, y, x - shift, y, id) + 2];
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    if (effect == Effect.PIXELATE) {
                        out[o + c] = rgb[same(x, y, x - x % amount + amount / 2, y - y % amount + amount / 2, id) + c];
                    } else if (effect == Effect.INVERT) {
                        out[o + c] = 1.0f - rgb[o + c];
                    } else {
                        float halo = rgb[same(x, y, x + amount, y, id) + c] + rgb[same(x, y, x - amount, y, id) + c]
                                + rgb[same(x, y, x, y + amount, id) + c] + rgb[same(x, y, x, y - amount, id) + c];
                        out[o + c] = Math.min(1.0f, rgb[o + c] + 0.125f * halo);
                    }
                }
            }
        }
        return out;
    }

    private int same(int x, int y, int qx, int qy, int id) {
        boolean ok = qx >= 0 && qy >= 0 && qx < width && qy < height && at(qx, qy) == id;
        return (ok ? qy * width + qx : y * width + x) * 3;
    }

    /**
     * Lädt den ID-Puffer in eine {@code R32F}-/{@code R8}-Textur passender Größe.
     *
     * @param texture Zieltextur
     */
    public void upload(int texture) {
        FloatBuffer data = MemoryUtil.memAllocFloat(ids.length);
        try {
            for (byte id : ids) {
                data.put((id & 0xFF) / 255.0f);
            }
            data.flip();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RED, GL11.GL_FLOAT, data);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    /** GPU-Ausführung mit eigener ID-Textur. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);
        private int idTexture;
        private int idWidth;
        private int idHeight;

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert den maskierten Effekt.
         *
         * @param sourceTexture Quelle
         * @param mask          Maske mit gefülltem ID-Puffer
         * @param effect        Effekt
         * @param amount        Versatz bzw. Blockgröße
         * @param targetFbo     Ziel
         */
        public void render(int sourceTexture, SelectiveFxMask mask, Effect effect, int amount, int targetFbo) {
            if (idWidth != mask.width || idHeight != mask.height) {
                GL11.glDeleteTextures(idTexture);
                idTexture = FullscreenProgram.texture(org.lwjgl.opengl.GL30.GL_R8, mask.width, mask.height);
                idWidth = mask.width;
                idHeight = mask.height;
            }
            mask.upload(idTexture);
            ShaderProgram p = pass.begin(targetFbo, mask.width, mask.height);
            int[] selected = mask.selectedIds();
            for (int i = 0; i < selected.length; i++) {
                p.setUniformInt("uSelected[" + i + "]", selected[i]);
            }
            p.setUniformInt("uCount", selected.length);
            p.setUniformInt("uEffect", effect.ordinal());
            p.setUniformInt("uAmount", amount);
            pass.texture(0, "uSource", sourceTexture);
            pass.texture(1, "uIds", idTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
            GL11.glDeleteTextures(idTexture);
        }
    }
}
