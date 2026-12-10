package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Per-Quad-Bitmaske für Terrain-Löcher ({@code #3839}): markierte Höhenkarten-Zellen werden im Terrain-Fragment-Shader
 * per {@code discard} verworfen (Höhleneingänge, Tunnel) und können über {@link #isHole} als Lochmaske an den
 * Physik-Collider ({@code HeightfieldShape.setHoleCells}) gegeben werden, sodass Sicht, Licht, Kamera und
 * Charakter-Collider dieselben Zellen durchlässig behandeln.
 *
 * <p>Die Maske liegt als {@code R32UI}-Textur vor: Texel {@code (x / 32, z)} trägt 32 Zellen entlang X, Bit
 * {@code x % 32} markiert das Loch. Der Shader ({@link #FRAGMENT_SHADER_GLSL}) bestimmt die Zelle exakt aus der
 * interpolierten Welt-XZ-Position und {@code uSampleSpacing}; er verwirft ausschließlich Fragmente innerhalb markierter
 * Zellen. Nachbarzellen werden nie verändert, es entstehen also keine Risse; die Lochkante verläuft unabhängig von der
 * CDLOD-Stufe und vom Vertex-Morphing exakt auf dem Zellraster.</p>
 */
public final class TerrainHoleMask {

    /**
     * GLSL-330-Fragment-Shader des Terrains mit Lochmaske (Varying {@code vWorldXZ} des
     * {@link CdlodTerrain#VERTEX_SHADER_GLSL}); färbt wie {@link CdlodTerrain#FRAGMENT_SHADER_GLSL}.
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in float vHeight;
            in vec2 vWorldXZ;
            uniform vec2 uHeightRange;
            uniform float uSampleSpacing;
            uniform usampler2D uHoleMask;
            uniform ivec2 uHoleCells;
            out vec4 fragColor;

            void main() {
                ivec2 cell = ivec2(floor(vWorldXZ / uSampleSpacing));
                if (cell.x >= 0 && cell.y >= 0 && cell.x < uHoleCells.x && cell.y < uHoleCells.y) {
                    uint word = texelFetch(uHoleMask, ivec2(cell.x >> 5, cell.y), 0).r;
                    if (((word >> uint(cell.x & 31)) & 1u) != 0u) {
                        discard;
                    }
                }
                float t = clamp((vHeight - uHeightRange.x) / max(uHeightRange.y - uHeightRange.x, 1e-6), 0.0, 1.0);
                fragColor = vec4(mix(vec3(0.20, 0.35, 0.15), vec3(0.85, 0.85, 0.80), t), 1.0);
            }
            """;

    private final int cellsX;
    private final int cellsZ;
    private final int wordsX;
    private final int[] words;
    private int holeCount;
    private int version;

    /**
     * Erzeugt eine leere Maske (keine Löcher).
     *
     * @param cellsX Zellen entlang X ({@code samplesX - 1}, {@code >= 1})
     * @param cellsZ Zellen entlang Z ({@code samplesZ - 1}, {@code >= 1})
     * @throws IllegalArgumentException bei nicht positiven Maßen
     */
    public TerrainHoleMask(int cellsX, int cellsZ) {
        if (cellsX < 1 || cellsZ < 1) {
            throw new IllegalArgumentException("ungültige Zellzahl");
        }
        this.cellsX = cellsX;
        this.cellsZ = cellsZ;
        this.wordsX = (cellsX + 31) >> 5;
        this.words = new int[Math.multiplyExact(wordsX, cellsZ)];
    }

    /**
     * Zellen entlang X.
     *
     * @return Anzahl
     */
    public int cellsX() {
        return cellsX;
    }

    /**
     * Zellen entlang Z.
     *
     * @return Anzahl
     */
    public int cellsZ() {
        return cellsZ;
    }

    /**
     * 32-Bit-Wörter je Zeile (Breite der {@code R32UI}-Textur).
     *
     * @return Anzahl
     */
    public int wordsX() {
        return wordsX;
    }

    /**
     * Zähler, der bei jeder Änderung steigt (für das erneute Hochladen der Textur).
     *
     * @return Versionsnummer
     */
    public int version() {
        return version;
    }

    /**
     * Anzahl markierter Zellen.
     *
     * @return Lochzellen
     */
    public int holeCount() {
        return holeCount;
    }

    /**
     * Markiert oder löscht eine Zelle.
     *
     * @param cellX Zellspalte
     * @param cellZ Zellzeile
     * @param hole  {@code true} = Loch
     * @throws IndexOutOfBoundsException außerhalb der Karte
     */
    public void setHole(int cellX, int cellZ, boolean hole) {
        if (cellX < 0 || cellZ < 0 || cellX >= cellsX || cellZ >= cellsZ) {
            throw new IndexOutOfBoundsException("Zelle außerhalb: " + cellX + "," + cellZ);
        }
        int i = cellZ * wordsX + (cellX >> 5);
        int bit = 1 << (cellX & 31);
        boolean was = (words[i] & bit) != 0;
        if (was == hole) {
            return;
        }
        words[i] ^= bit;
        holeCount += hole ? 1 : -1;
        version++;
    }

    /**
     * Markiert oder löscht ein Rechteck von Zellen.
     *
     * @param x0   erste Spalte
     * @param z0   erste Zeile
     * @param w    Breite in Zellen
     * @param h    Höhe in Zellen
     * @param hole {@code true} = Loch
     */
    public void fillRect(int x0, int z0, int w, int h, boolean hole) {
        for (int z = z0; z < z0 + h; z++) {
            for (int x = x0; x < x0 + w; x++) {
                setHole(x, z, hole);
            }
        }
    }

    /**
     * Ob eine Zelle ein Loch ist; Zellen außerhalb der Karte zählen nie als Loch.
     *
     * @param cellX Zellspalte
     * @param cellZ Zellzeile
     * @return {@code true} bei Loch
     */
    public boolean isHole(int cellX, int cellZ) {
        if (cellX < 0 || cellZ < 0 || cellX >= cellsX || cellZ >= cellsZ) {
            return false;
        }
        return (words[cellZ * wordsX + (cellX >> 5)] & (1 << (cellX & 31))) != 0;
    }

    /**
     * Ob eine Weltposition in einer Loch-Zelle liegt (CPU-Referenz des Shader-Tests).
     *
     * @param x       Welt X
     * @param z       Welt Z
     * @param spacing Zellgröße ({@code TerrainHeightmap.spacing()})
     * @return {@code true} bei Loch
     */
    public boolean isHoleAt(double x, double z, double spacing) {
        return isHole((int) Math.floor(x / spacing), (int) Math.floor(z / spacing));
    }

    /**
     * Kopie der Maske im Texturlayout ({@code wordsX × cellsZ}, zeilenweise).
     *
     * @return Wörter
     */
    public int[] words() {
        return Arrays.copyOf(words, words.length);
    }
}
