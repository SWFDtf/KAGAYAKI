package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Top-Down-Dachhöhenkarte für 2.5D-Regen- und Schneeschutz (Kapitel 4, {@code #1794}).
 *
 * <p>Jede Zelle speichert die Welt-Y-Höhe des Dachs. Die Abfrage ist NEAREST: Sie nimmt die Zelle, in
 * der der Punkt liegt, ohne Interpolation. Lineares Sampling würde an Dachkanten Höhen erfinden. Zellen ohne
 * Dach enthalten {@code -Infinity}, sodass Partikel daneben sichtbar bleiben.</p>
 *
 * <p>Partikel mit {@code y < roofY} liegen unter dem Dach und werden verworfen. Die Karte ist das
 * CPU-Modell des Shader-Tests. Eine GPU-Textur mit NEAREST-Filter wird nicht erzeugt.</p>
 */
public final class RoofOcclusionMap {

    private final int width;
    private final int height;
    private final double originX;
    private final double originZ;
    private final double cellSize;
    private final float[] roofY;

    /**
     * Erzeugt eine leere Karte ohne Dächer.
     *
     * @param width    Zellen in X, positiv
     * @param height   Zellen in Z, positiv
     * @param originX  Weltkoordinate der linken Kante der Zelle (0, 0)
     * @param originZ  Weltkoordinate der oberen Kante der Zelle (0, 0)
     * @param cellSize Kantenlänge einer Zelle in Metern, positiv
     * @throws IllegalArgumentException wenn Größe oder Zellkante nicht positiv sind
     */
    public RoofOcclusionMap(int width, int height, double originX, double originZ, double cellSize) {
        if (width <= 0 || height <= 0 || !(cellSize > 0.0)) {
            throw new IllegalArgumentException("Größe und Zellkante müssen positiv sein");
        }
        this.width = width;
        this.height = height;
        this.originX = originX;
        this.originZ = originZ;
        this.cellSize = cellSize;
        this.roofY = new float[width * height];
        Arrays.fill(roofY, Float.NEGATIVE_INFINITY);
    }

    /**
     * Setzt die Dachhöhe einer Zelle.
     *
     * @param cx    Zellindex in X
     * @param cz    Zellindex in Z
     * @param yRoof Welt-Y der Dachfläche
     * @throws IndexOutOfBoundsException wenn die Zelle außerhalb der Karte liegt
     */
    public void setRoof(int cx, int cz, float yRoof) {
        roofY[index(cx, cz)] = yRoof;
    }

    /**
     * Dachhöhe am Weltpunkt (NEAREST, ohne Interpolation).
     *
     * @param x Weltkoordinate X
     * @param z Weltkoordinate Z
     * @return Dach-Y, oder {@code -Infinity} wenn kein Dach vorhanden ist
     */
    public float roofYAt(double x, double z) {
        int cx = (int) Math.floor((x - originX) / cellSize);
        int cz = (int) Math.floor((z - originZ) / cellSize);
        if (cx < 0 || cz < 0 || cx >= width || cz >= height) {
            return Float.NEGATIVE_INFINITY;
        }
        return roofY[cz * width + cx];
    }

    /**
     * Ob ein Partikel unter dem Dach liegt und im Shader verworfen wird.
     *
     * @param x Weltkoordinate X
     * @param y Welt-Y des Partikels
     * @param z Weltkoordinate Z
     * @return {@code true}, wenn {@code y < roofY}
     */
    public boolean discardParticle(double x, double y, double z) {
        return y < roofYAt(x, z);
    }

    /**
     * Ob ein Punkt unter einem Dach liegt, also verdeckt ist.
     *
     * @param x Weltkoordinate X
     * @param y Welt-Y
     * @param z Weltkoordinate Z
     * @return {@code true}, wenn ein Dach über dem Punkt liegt
     */
    public boolean covered(double x, double y, double z) {
        return roofYAt(x, z) > y;
    }

    private int index(int cx, int cz) {
        if (cx < 0 || cz < 0 || cx >= width || cz >= height) {
            throw new IndexOutOfBoundsException("Zelle außerhalb: " + cx + "," + cz);
        }
        return cz * width + cx;
    }
}
