package de.swfdtf.core;

/**
 * Kodiert Render-Befehle in 64-Bit-Sortierschlüssel ({@code #1751}), damit ein {@link RadixSorter} sie nach
 * Zustandswechseln ordnet.
 *
 * <p>Opake Befehle ({@link #opaque}) sortieren nach Layer, Shader, Material und danach Tiefe von vorn nach hinten:</p>
 * <pre>
 * [63..56] layer | [55] 0 | [54..39] shader | [38..23] material | [22..0] tiefe
 * </pre>
 *
 * <p>Transparente Befehle ({@link #transparent}) sortieren nach Layer, Tiefe von hinten nach vorn, dann Shader und
 * Material:</p>
 * <pre>
 * [63..56] layer | [55] 1 | [54..32] (2²³−1 − tiefe) | [31..16] shader | [15..0] material
 * </pre>
 *
 * <p>Die Tiefe ist ein Wert in {@code [0, 1]} und wird auf 23 Bit quantisiert. Shader- und Material-IDs müssen
 * in 16 Bit passen.</p>
 */
public final class RenderSortKey {

    /** Größter quantisierter Tiefenwert (23 Bit). */
    public static final int MAX_DEPTH = (1 << 23) - 1;

    /** Größte Shader- und Material-ID (16 Bit). */
    public static final int MAX_ID = 0xFFFF;

    /** Größter Layer (8 Bit). */
    public static final int MAX_LAYER = 0xFF;

    private static final int LAYER_SHIFT = 56;
    private static final int TRANSPARENT_BIT = 55;
    private static final int OPAQUE_SHADER_SHIFT = 39;
    private static final int OPAQUE_MATERIAL_SHIFT = 23;
    private static final int TRANSPARENT_DEPTH_SHIFT = 32;
    private static final int TRANSPARENT_SHADER_SHIFT = 16;

    private RenderSortKey() {
    }

    /**
     * Kodiert einen opaken Befehl.
     *
     * @param layer    Render-Layer (0 bis 255)
     * @param shader   Shader-ID (0 bis 65535)
     * @param material Material-ID (0 bis 65535)
     * @param depth    Tiefe in {@code [0, 1]} (0 = vorn)
     * @return Sortierschlüssel
     * @throws IllegalArgumentException wenn eine ID oder der Layer außerhalb des Bereichs liegt
     */
    public static long opaque(int layer, int shader, int material, float depth) {
        checkRanges(layer, shader, material);
        long key = (long) layer << LAYER_SHIFT;
        key |= (long) shader << OPAQUE_SHADER_SHIFT;
        key |= (long) material << OPAQUE_MATERIAL_SHIFT;
        key |= quantizeDepth(depth);
        return key;
    }

    /**
     * Kodiert einen transparenten Befehl (hinten zuerst).
     *
     * @param layer    Render-Layer (0 bis 255)
     * @param shader   Shader-ID (0 bis 65535)
     * @param material Material-ID (0 bis 65535)
     * @param depth    Tiefe in {@code [0, 1]} (0 = vorn)
     * @return Sortierschlüssel
     * @throws IllegalArgumentException wenn eine ID oder der Layer außerhalb des Bereichs liegt
     */
    public static long transparent(int layer, int shader, int material, float depth) {
        checkRanges(layer, shader, material);
        long key = (long) layer << LAYER_SHIFT;
        key |= 1L << TRANSPARENT_BIT;
        key |= (long) (MAX_DEPTH - quantizeDepth(depth)) << TRANSPARENT_DEPTH_SHIFT;
        key |= (long) shader << TRANSPARENT_SHADER_SHIFT;
        key |= material;
        return key;
    }

    /**
     * Liefert den Layer eines Schlüssels.
     *
     * @param key Sortierschlüssel
     * @return Layer
     */
    public static int layer(long key) {
        return (int) (key >>> LAYER_SHIFT) & MAX_LAYER;
    }

    /**
     * Liefert die Shader-ID eines Schlüssels.
     *
     * @param key Sortierschlüssel
     * @return Shader-ID
     */
    public static int shader(long key) {
        if (isTransparent(key)) {
            return (int) (key >>> TRANSPARENT_SHADER_SHIFT) & MAX_ID;
        }
        return (int) (key >>> OPAQUE_SHADER_SHIFT) & MAX_ID;
    }

    /**
     * Liefert, ob der Schlüssel einen transparenten Befehl beschreibt.
     *
     * @param key Sortierschlüssel
     * @return {@code true} bei transparent
     */
    public static boolean isTransparent(long key) {
        return ((key >>> TRANSPARENT_BIT) & 1L) != 0L;
    }

    private static long quantizeDepth(float depth) {
        if (Float.isNaN(depth)) {
            throw new IllegalArgumentException("depth must not be NaN");
        }
        float clamped = Math.max(0f, Math.min(1f, depth));
        return Math.round(clamped * MAX_DEPTH);
    }

    private static void checkRanges(int layer, int shader, int material) {
        if (layer < 0 || layer > MAX_LAYER) {
            throw new IllegalArgumentException("layer outside [0, 255]: " + layer);
        }
        if (shader < 0 || shader > MAX_ID) {
            throw new IllegalArgumentException("shader outside [0, 65535]: " + shader);
        }
        if (material < 0 || material > MAX_ID) {
            throw new IllegalArgumentException("material outside [0, 65535]: " + material);
        }
    }
}
