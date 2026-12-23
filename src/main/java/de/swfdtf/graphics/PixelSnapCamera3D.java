package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Orthografische Pixel-Art-3D-Kamera, deren Position im View-Space auf das virtuelle Pixel-Gitter einrastet
 * ({@code #1722}).
 *
 * <p>Die Position entlang Rechts- und Hoch-Achse wird auf Vielfache von {@link #worldPerPixel()} gerundet, die Tiefe
 * bleibt unverändert. Dadurch verschiebt sich das Bild nur um ganze Pixel; die Rasterisierung aller Kanten bleibt
 * gleich. Die Garantie gilt für orthografische Projektion (bei Perspektive verschieben sich Tiefen verschieden
 * stark). {@link Snap#residualX()} erlaubt beim Hochskalieren weiche Bewegung.</p>
 */
public final class PixelSnapCamera3D {

    /**
     * Ergebnis des Einrastens.
     *
     * @param position  eingerastete Kameraposition
     * @param pixelX    Gitterindex entlang der Rechts-Achse
     * @param pixelY    Gitterindex entlang der Hoch-Achse
     * @param residualX abgeschnittener Rest in virtuellen Pixeln (X)
     * @param residualY abgeschnittener Rest in virtuellen Pixeln (Y)
     */
    public record Snap(Vector3f position, long pixelX, long pixelY, float residualX, float residualY) {
    }

    private final int width;
    private final int height;
    private final float worldPerPixel;

    /**
     * Erzeugt die Kamera.
     *
     * @param virtualWidth  virtuelle Breite in Pixeln
     * @param virtualHeight virtuelle Höhe in Pixeln
     * @param worldHeight   sichtbare Welthöhe
     */
    public PixelSnapCamera3D(int virtualWidth, int virtualHeight, float worldHeight) {
        if (virtualWidth <= 0 || virtualHeight <= 0 || !(worldHeight > 0)) {
            throw new IllegalArgumentException("Maße müssen positiv sein");
        }
        this.width = virtualWidth;
        this.height = virtualHeight;
        this.worldPerPixel = worldHeight / virtualHeight;
    }

    /**
     * Weltlänge eines virtuellen Pixels.
     *
     * @return Weltlänge
     */
    public float worldPerPixel() {
        return worldPerPixel;
    }

    /**
     * Rastet die Kameraposition ein.
     *
     * @param position gewünschte Position
     * @param forward  Blickrichtung
     * @param up       ungefähre Hoch-Richtung
     * @return Einrast-Ergebnis
     */
    public Snap snap(Vector3f position, Vector3f forward, Vector3f up) {
        Vector3f f = new Vector3f(forward).normalize();
        Vector3f r = new Vector3f(f).cross(up).normalize();
        Vector3f u = new Vector3f(r).cross(f);
        double x = position.dot(r) / (double) worldPerPixel;
        double y = position.dot(u) / (double) worldPerPixel;
        long px = Math.round(x);
        long py = Math.round(y);
        float depth = position.dot(f);
        Vector3f out = new Vector3f(r).mul(px * worldPerPixel)
                .add(new Vector3f(u).mul(py * worldPerPixel)).add(new Vector3f(f).mul(depth));
        return new Snap(out, px, py, (float) (x - px), (float) (y - py));
    }

    /**
     * Baut View-Projektion für eine Position (mit {@link #snap} gerastert zu übergeben).
     *
     * @param position Kameraposition
     * @param forward  Blickrichtung
     * @param up       ungefähre Hoch-Richtung
     * @return View-Projektions-Matrix
     */
    public Matrix4f viewProjection(Vector3f position, Vector3f forward, Vector3f up) {
        float halfW = width * worldPerPixel * 0.5f;
        float halfH = height * worldPerPixel * 0.5f;
        Vector3f target = new Vector3f(position).add(new Vector3f(forward).normalize());
        return new Matrix4f().ortho(-halfW, halfW, -halfH, halfH, 0.1f, 200f).lookAt(position, target, up);
    }
}
