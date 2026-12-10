package de.swfdtf.graphics;

import java.util.stream.IntStream;

/**
 * CPU-Referenz der Normal- und Tangent-Map-Erzeugung für Terrain-Kacheln ({@code #3834}); entspricht Schritt für
 * Schritt dem Fragment-Shader von {@link GlHeightmapNormalBaker}.
 *
 * <p>Die Steigung wird mit einem 3×3-Sobel-Filter auf den (normalisierten) Höhenwerten bestimmt
 * ({@code dh/dx = Σ(rechts) − Σ(links)} gewichtet {@code 1-2-1}, geteilt durch {@code 8 · spacing}); Ränder werden
 * geklemmt. Die Normale ist {@code normalize(−dh/dx, 1, −dh/dz)} und wird als {@code (nx, nz)} abgelegt
 * ({@code ny = sqrt(1 − nx² − nz²)}); der Tangent entlang {@code +x} ist {@code normalize(1, dh/dx, 0)} und wird als
 * {@code (tx, ty)} abgelegt ({@code tz = 0}). Die Berechnung läuft in 32-Bit-Gleitkomma über mehrere Kerne.</p>
 */
public final class HeightmapNormals {

    private HeightmapNormals() {
    }

    /**
     * Berechnet Normal- und Tangent-Map.
     *
     * @param grid        Höhenkarte
     * @param spacing     Sample-Abstand in Metern ({@code > 0})
     * @param heightScale Höhe in Metern, die dem Wert {@code 1.0} entspricht ({@code > 0})
     * @return {@code {normals, tangents}}, je {@code 2 · width · height} Floats zeilenweise
     * @throws IllegalArgumentException bei nicht positivem Abstand oder Maßstab
     */
    public static float[][] bake(HeightGrid grid, double spacing, double heightScale) {
        if (!(spacing > 0.0) || !(heightScale > 0.0)) {
            throw new IllegalArgumentException("spacing und heightScale müssen positiv sein");
        }
        int w = grid.width();
        int h = grid.height();
        float[] s = grid.samples();
        float k = (float) (heightScale / (8.0 * spacing));
        float[] normals = new float[2 * w * h];
        float[] tangents = new float[2 * w * h];
        IntStream.range(0, h).parallel().forEach(y -> {
            int ym = Math.max(0, y - 1) * w;
            int y0 = y * w;
            int yp = Math.min(h - 1, y + 1) * w;
            for (int x = 0; x < w; x++) {
                int xm = Math.max(0, x - 1);
                int xp = Math.min(w - 1, x + 1);
                float dx = ((s[yp + xp] + 2f * s[y0 + xp] + s[ym + xp])
                        - (s[yp + xm] + 2f * s[y0 + xm] + s[ym + xm])) * k;
                float dz = ((s[yp + xm] + 2f * s[yp + x] + s[yp + xp])
                        - (s[ym + xm] + 2f * s[ym + x] + s[ym + xp])) * k;
                float invN = 1f / (float) Math.sqrt(dx * dx + 1f + dz * dz);
                int o = 2 * (y0 + x);
                normals[o] = -dx * invN;
                normals[o + 1] = -dz * invN;
                float invT = 1f / (float) Math.sqrt(1f + dx * dx);
                tangents[o] = invT;
                tangents[o + 1] = dx * invT;
            }
        });
        return new float[][] {normals, tangents};
    }
}
