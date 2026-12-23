package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Schräge Nahebene nach Lengyel (Oblique View Frustum) für Portal-Fenster (Kapitel 4, {@code #1795}).
 *
 * <p>Ersetzt die Nahebene einer Projektion durch eine beliebige Ebene im Kameraraum. Punkte mit
 * {@code C · p > 0} bleiben sichtbar, Punkte mit {@code C · p < 0} werden verworfen. Dadurch schneidet die
 * Portalebene nichts vor dem Portal ab, und Geometrie hinter dem Portal bleibt vollständig.</p>
 *
 * <p>Nur die dritte Zeile der Projektion ändert sich. Die Rechnung folgt Lengyel: {@code q = P^-1 (sgn Cx, sgn Cy,
 * 1, 1)} im Kameraraum, {@code c = 2 C / (C · q)}, neue dritte Zeile {@code c - Zeile4}.</p>
 */
public final class ObliqueNearPlane {

    private static final float MIN_DENOMINATOR = 1.0e-6f;

    private ObliqueNearPlane() {
    }

    /**
     * Berechnet die schräge Projektion.
     *
     * @param projection  Projektionsmatrix (Kamera zu Clip), darf nicht verändert werden
     * @param clipPlane   Ebene im Kameraraum als {@code (nx, ny, nz, d)}, sichtbar wo {@code n · p + d >= 0}
     * @return neue Projektionsmatrix mit angepasster Nahebene
     * @throws IllegalArgumentException wenn die Kamera nahezu auf der Ebene liegt oder die Projektion ungültig ist
     */
    public static Matrix4f apply(Matrix4f projection, Vector4f clipPlane) {
        Vector4f c = new Vector4f(clipPlane);
        Vector4f q = new Matrix4f(projection).invert(new Matrix4f())
                .transform(new Vector4f(Math.signum(c.x), Math.signum(c.y), 1.0f, 1.0f));
        float denominator = c.dot(q);
        if (!(denominator > MIN_DENOMINATOR) || !Float.isFinite(denominator)) {
            throw new IllegalArgumentException("Kamera liegt nahezu auf der Portalebene oder auf der falschen Seite: "
                    + denominator);
        }
        Vector4f scaled = new Vector4f(c).mul(2.0f / denominator);
        float[] a = new float[16];
        projection.get(a);
        float[] components = {scaled.x, scaled.y, scaled.z, scaled.w};
        for (int column = 0; column < 4; column++) {
            a[column * 4 + 2] = components[column] - a[column * 4 + 3];
        }
        return new Matrix4f().set(a);
    }
}
