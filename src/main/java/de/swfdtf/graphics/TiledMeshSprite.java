package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * 9-Slice als ein einziges Vertex-Mesh: skalierte Ecken, gekachelte Ränder, elastisches Inneres ({@code #1487}).
 *
 * <p>Ränder werden mit konstanter Texeldichte wiederholt; die letzte Kachel wird per UV beschnitten statt
 * gestaucht. Jede Kachel ist ein eigenes Quad (kein {@code GL_REPEAT}, damit Atlas-Texturen funktionieren).
 * Vertices liegen als {@code x, y, u, v} vor, je Quad vier Ecken (im Uhrzeigersinn ab links oben).</p>
 */
public final class TiledMeshSprite {

    /**
     * Fertiges Mesh.
     *
     * @param vertices   {@code x, y, u, v} je Vertex
     * @param indices    Dreiecksindizes
     * @param repeatsX   Anzahl Kacheln (inklusive angeschnittener) je waagerechtem Rand
     * @param repeatsY   Anzahl Kacheln je senkrechtem Rand
     */
    public record Mesh(float[] vertices, int[] indices, int repeatsX, int repeatsY) {
    }

    private final int texWidth;
    private final int texHeight;
    private final int left;
    private final int top;
    private final int right;
    private final int bottom;
    private final float scale;

    /**
     * Erzeugt das Sprite.
     *
     * @param texWidth  Texturbreite in Texeln
     * @param texHeight Texturhöhe in Texeln
     * @param left      linker Rand in Texeln
     * @param top       oberer Rand in Texeln
     * @param right     rechter Rand in Texeln
     * @param bottom    unterer Rand in Texeln
     * @param scale     Pixel je Texel für Ecken und Ränder
     * @throws IllegalArgumentException wenn kein Mittelbereich bleibt
     */
    public TiledMeshSprite(int texWidth, int texHeight, int left, int top, int right, int bottom, float scale) {
        if (left < 0 || top < 0 || right < 0 || bottom < 0 || left + right >= texWidth
                || top + bottom >= texHeight || !(scale > 0f)) {
            throw new IllegalArgumentException("Ungültige Ränder oder Skalierung");
        }
        this.texWidth = texWidth;
        this.texHeight = texHeight;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.scale = scale;
    }

    /**
     * Baut das Mesh für die Zielgröße.
     *
     * @param width  Zielbreite in Pixeln (mindestens beide Ränder)
     * @param height Zielhöhe in Pixeln
     * @return Mesh
     * @throws IllegalArgumentException wenn die Größe kleiner als die Ränder ist
     */
    public Mesh build(float width, float height) {
        float l = left * scale;
        float r = right * scale;
        float t = top * scale;
        float b = bottom * scale;
        if (width < l + r || height < t + b) {
            throw new IllegalArgumentException("Zielgröße kleiner als die Ränder");
        }
        float u1 = (float) left / texWidth;
        float u2 = (float) (texWidth - right) / texWidth;
        float v1 = (float) top / texHeight;
        float v2 = (float) (texHeight - bottom) / texHeight;
        List<float[]> quads = new ArrayList<>();
        quads.add(new float[] {0, 0, l, t, 0, 0, u1, v1});
        quads.add(new float[] {width - r, 0, width, t, u2, 0, 1, v1});
        quads.add(new float[] {0, height - b, l, height, 0, v2, u1, 1});
        quads.add(new float[] {width - r, height - b, width, height, u2, v2, 1, 1});
        int repeatsX = tile(quads, l, width - r, (texWidth - left - right) * scale,
                new float[] {0, t, height - b, height}, new float[] {u1, u2, 0, v1, v2, 1}, true);
        int repeatsY = tile(quads, t, height - b, (texHeight - top - bottom) * scale,
                new float[] {0, l, width - r, width}, new float[] {v1, v2, 0, u1, u2, 1}, false);
        quads.add(new float[] {l, t, width - r, height - b, u1, v1, u2, v2});
        return toMesh(quads, repeatsX, repeatsY);
    }

    private static int tile(List<float[]> quads, float from, float to, float tileSize, float[] cross,
                            float[] uv, boolean horizontal) {
        int count = (int) Math.ceil((to - from) / tileSize - 1e-4);
        for (int i = 0; i < count; i++) {
            float a = from + i * tileSize;
            float z = Math.min(to, a + tileSize);
            float end = uv[0] + (uv[1] - uv[0]) * ((z - a) / tileSize);
            if (horizontal) {
                quads.add(new float[] {a, cross[0], z, cross[1], uv[0], uv[2], end, uv[3]});
                quads.add(new float[] {a, cross[2], z, cross[3], uv[0], uv[4], end, uv[5]});
            } else {
                quads.add(new float[] {cross[0], a, cross[1], z, uv[2], uv[0], uv[3], end});
                quads.add(new float[] {cross[2], a, cross[3], z, uv[4], uv[0], uv[5], end});
            }
        }
        return Math.max(0, count);
    }

    private static Mesh toMesh(List<float[]> quads, int repeatsX, int repeatsY) {
        float[] vertices = new float[quads.size() * 16];
        int[] indices = new int[quads.size() * 6];
        for (int q = 0; q < quads.size(); q++) {
            float[] s = quads.get(q);
            float[] corner = {
                s[0], s[1], s[4], s[5], s[2], s[1], s[6], s[5],
                s[2], s[3], s[6], s[7], s[0], s[3], s[4], s[7]
            };
            System.arraycopy(corner, 0, vertices, q * 16, 16);
            int v = q * 4;
            int[] tri = {v, v + 1, v + 2, v, v + 2, v + 3};
            System.arraycopy(tri, 0, indices, q * 6, 6);
        }
        return new Mesh(vertices, indices, repeatsX, repeatsY);
    }
}
