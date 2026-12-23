package de.swfdtf.vfx;

/**
 * Photonenstrahlen durch eine plankonvexe Glaslinse mit exakter Brechung an der Kugelfläche ({@code #1615}).
 *
 * <p>Die Linse hat eine ebene Fläche bei {@code x = 0} und eine Kugelfläche mit Radius {@code R}, deren Scheitel bei
 * {@code x = d} liegt (Mittelpunkt {@code (d − R, 0)}). Parallele Strahlen laufen entlang der x-Achse ein. Jeder
 * Strahl wird an der Kugelfläche nach der vektoriellen Form des Snellius-Gesetzes gebrochen und mit der
 * Achse geschnitten; so entsteht der Brennpunkt je Höhe. Als analytische Referenz gilt die Paraxial-Formel
 * {@code f = d + R / (n − 1)}. Dies ist die CPU-Referenz der Strahlgeometrie: das Splatten auf dem Boden und
 * dynamische Brechungskörper sind nicht enthalten.</p>
 */
public final class PhotonCaustics2D {

    private final double refractiveIndex;
    private final double radius;
    private final double thickness;

    /**
     * Erstellt die Linse.
     *
     * @param refractiveIndex Brechungsindex des Glases ({@code > 1})
     * @param radius Radius der Kugelfläche ({@code > 0})
     * @param thickness Abstand von der ebenen Fläche zum Scheitel ({@code >= 0})
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public PhotonCaustics2D(double refractiveIndex, double radius, double thickness) {
        if (!(refractiveIndex > 1) || !(radius > 0) || !(thickness >= 0)) {
            throw new IllegalArgumentException("ungültige Linsengeometrie");
        }
        this.refractiveIndex = refractiveIndex;
        this.radius = radius;
        this.thickness = thickness;
    }

    /**
     * Paraxialer Brennpunkt, gemessen von der Achsenmitte des ebenen Ursprungs.
     *
     * @return {@code d + R / (n − 1)}
     */
    public double paraxialFocus() {
        return thickness + radius / (refractiveIndex - 1);
    }

    /**
     * Schnittpunkt des gebrochenen Strahls mit der Achse für einen einfallenden Strahl in Höhe {@code height}.
     *
     * @param height Höhe des einfallenden Strahls ({@code |height| < R})
     * @return X-Position des Achsenschnitts
     * @throws IllegalArgumentException bei Höhe außerhalb der Kugelfläche oder Totalreflexion
     */
    public double focusX(double height) {
        if (!(Math.abs(height) < radius)) {
            throw new IllegalArgumentException("Höhe liegt außerhalb der Kugelfläche");
        }
        double cx = thickness - radius;
        double px = cx + Math.sqrt(radius * radius - height * height);
        double py = height;
        double nx = (cx - px) / radius;
        double ny = (0 - py) / radius;
        double dx = 1;
        double dy = 0;
        double eta = refractiveIndex;
        double cosI = -(dx * nx + dy * ny);
        double k = 1 - eta * eta * (1 - cosI * cosI);
        if (k < 0) {
            throw new IllegalArgumentException("Totalreflexion");
        }
        double factor = eta * cosI - Math.sqrt(k);
        double tx = eta * dx + factor * nx;
        double ty = eta * dy + factor * ny;
        double s = -py / ty;
        return px + s * tx;
    }
}
