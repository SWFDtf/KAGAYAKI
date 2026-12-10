package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Analytische Strahlungs-Szene für das Baken von Light-Probes ({@code #3850}): Himmelsverlauf mit weichem
 * Sonnenschein, Kugeln und Quader (Wände) mit Albedo und Emission. Dieselbe Szene liest die CPU-Referenz
 * ({@link LightProbeBaker}) und der GPU-Shader ({@link LightProbeGlBaker}); beide rechnen mit denselben Formeln.
 *
 * <p>Getroffene Flächen strahlen {@code Emission + Albedo · (Himmel(n) + Sonne · max(n·s, 0))} ab (ein Bounce
 * als Näherung der indirekten Beleuchtung).</p>
 */
public final class LightProbeScene {

    /** Höchstzahl je Primitivtyp (Größe der Shader-Uniform-Arrays). */
    public static final int MAX_PRIMITIVES = 8;

    private static final double EPS = 1e-4;

    /**
     * RGB-Wert.
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     */
    public record Rgb(double r, double g, double b) {
    }

    /**
     * Kugel.
     *
     * @param x        Mittelpunkt X
     * @param y        Mittelpunkt Y
     * @param z        Mittelpunkt Z
     * @param radius   Radius
     * @param albedo   diffuse Reflexion
     * @param emission Eigenstrahlung
     */
    public record Sphere(double x, double y, double z, double radius, Rgb albedo, Rgb emission) {
    }

    /**
     * Achsparalleler Quader.
     *
     * @param minX     kleinste X-Koordinate
     * @param minY     kleinste Y-Koordinate
     * @param minZ     kleinste Z-Koordinate
     * @param maxX     größte X-Koordinate
     * @param maxY     größte Y-Koordinate
     * @param maxZ     größte Z-Koordinate
     * @param albedo   diffuse Reflexion
     * @param emission Eigenstrahlung
     */
    public record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, Rgb albedo,
                      Rgb emission) {
    }

    private final Rgb zenith;
    private final Rgb horizon;
    private final Rgb ground;
    private final double[] sunDir;
    private final Rgb sunColor;
    private final List<Sphere> spheres = new ArrayList<>();
    private final List<Box> boxes = new ArrayList<>();

    /**
     * Erzeugt die Szene ohne Primitive.
     *
     * @param zenith   Himmelsfarbe im Zenit
     * @param horizon  Himmelsfarbe am Horizont
     * @param ground   Bodenfarbe (Halbraum unterhalb des Horizonts)
     * @param sunDir   Richtung <em>zur</em> Sonne (wird normiert)
     * @param sunColor Sonnenfarbe/-stärke
     * @throws IllegalArgumentException wenn {@code sunDir} der Nullvektor ist
     */
    public LightProbeScene(Rgb zenith, Rgb horizon, Rgb ground, double[] sunDir, Rgb sunColor) {
        this.zenith = Objects.requireNonNull(zenith, "zenith");
        this.horizon = Objects.requireNonNull(horizon, "horizon");
        this.ground = Objects.requireNonNull(ground, "ground");
        this.sunColor = Objects.requireNonNull(sunColor, "sunColor");
        double len = Math.sqrt(sunDir[0] * sunDir[0] + sunDir[1] * sunDir[1] + sunDir[2] * sunDir[2]);
        if (len < 1e-12) {
            throw new IllegalArgumentException("sunDir darf nicht null sein");
        }
        this.sunDir = new double[]{sunDir[0] / len, sunDir[1] / len, sunDir[2] / len};
    }

    /**
     * Fügt eine Kugel hinzu.
     *
     * @param sphere Kugel
     * @return diese Szene
     * @throws IllegalStateException wenn bereits {@link #MAX_PRIMITIVES} Kugeln vorhanden sind
     */
    public LightProbeScene add(Sphere sphere) {
        if (spheres.size() >= MAX_PRIMITIVES) {
            throw new IllegalStateException("höchstens " + MAX_PRIMITIVES + " Kugeln");
        }
        spheres.add(Objects.requireNonNull(sphere, "sphere"));
        return this;
    }

    /**
     * Fügt einen Quader hinzu.
     *
     * @param box Quader
     * @return diese Szene
     * @throws IllegalStateException wenn bereits {@link #MAX_PRIMITIVES} Quader vorhanden sind
     */
    public LightProbeScene add(Box box) {
        if (boxes.size() >= MAX_PRIMITIVES) {
            throw new IllegalStateException("höchstens " + MAX_PRIMITIVES + " Quader");
        }
        boxes.add(Objects.requireNonNull(box, "box"));
        return this;
    }

    /**
     * Kugeln der Szene.
     *
     * @return unveränderliche Liste
     */
    public List<Sphere> spheres() {
        return List.copyOf(spheres);
    }

    /**
     * Quader der Szene.
     *
     * @return unveränderliche Liste
     */
    public List<Box> boxes() {
        return List.copyOf(boxes);
    }

    /**
     * Himmelsfarbe im Zenit.
     *
     * @return Farbe
     */
    public Rgb zenith() {
        return zenith;
    }

    /**
     * Himmelsfarbe am Horizont.
     *
     * @return Farbe
     */
    public Rgb horizon() {
        return horizon;
    }

    /**
     * Bodenfarbe.
     *
     * @return Farbe
     */
    public Rgb ground() {
        return ground;
    }

    /**
     * Normierte Richtung zur Sonne.
     *
     * @return Kopie von {@code [x, y, z]}
     */
    public double[] sunDir() {
        return sunDir.clone();
    }

    /**
     * Sonnenfarbe.
     *
     * @return Farbe
     */
    public Rgb sunColor() {
        return sunColor;
    }

    /**
     * Prüft, ob ein Punkt im Inneren einer Kugel oder eines Quaders liegt (dort ist keine Probe platzierbar).
     *
     * @param x X
     * @param y Y
     * @param z Z
     * @return {@code true} bei Lage in Geometrie
     */
    public boolean isSolid(double x, double y, double z) {
        for (Sphere s : spheres) {
            double dx = x - s.x();
            double dy = y - s.y();
            double dz = z - s.z();
            if (dx * dx + dy * dy + dz * dz < s.radius() * s.radius()) {
                return true;
            }
        }
        for (Box b : boxes) {
            if (x > b.minX() && x < b.maxX() && y > b.minY() && y < b.maxY() && z > b.minZ() && z < b.maxZ()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Himmelsstrahlung in Richtung {@code d} (normiert).
     *
     * @param dx Richtung X
     * @param dy Richtung Y
     * @param dz Richtung Z
     * @return RGB-Strahldichte
     */
    public double[] sky(double dx, double dy, double dz) {
        Rgb far = dy >= 0 ? zenith : ground;
        double t = Math.abs(dy);
        double glow = 0.25 * Math.pow(Math.max(dx * sunDir[0] + dy * sunDir[1] + dz * sunDir[2], 0.0), 8.0);
        return new double[]{
            horizon.r() + (far.r() - horizon.r()) * t + sunColor.r() * glow,
            horizon.g() + (far.g() - horizon.g()) * t + sunColor.g() * glow,
            horizon.b() + (far.b() - horizon.b()) * t + sunColor.b() * glow};
    }

    /**
     * Strahldichte, die ein Strahl vom Ursprung entlang {@code d} (normiert) einsammelt.
     *
     * @param ox Ursprung X
     * @param oy Ursprung Y
     * @param oz Ursprung Z
     * @param dx Richtung X
     * @param dy Richtung Y
     * @param dz Richtung Z
     * @return RGB-Strahldichte (Himmel oder beleuchtete Trefferfläche)
     */
    public double[] radiance(double ox, double oy, double oz, double dx, double dy, double dz) {
        double best = Double.MAX_VALUE;
        Rgb albedo = null;
        Rgb emission = null;
        double nx = 0;
        double ny = 0;
        double nz = 0;
        for (Sphere s : spheres) {
            double cx = ox - s.x();
            double cy = oy - s.y();
            double cz = oz - s.z();
            double b = cx * dx + cy * dy + cz * dz;
            double c = cx * cx + cy * cy + cz * cz - s.radius() * s.radius();
            double disc = b * b - c;
            if (disc < 0) {
                continue;
            }
            double t = -b - Math.sqrt(disc);
            if (t > EPS && t < best) {
                best = t;
                albedo = s.albedo();
                emission = s.emission();
                nx = (cx + t * dx) / s.radius();
                ny = (cy + t * dy) / s.radius();
                nz = (cz + t * dz) / s.radius();
            }
        }
        double sdx = safe(dx);
        double sdy = safe(dy);
        double sdz = safe(dz);
        for (Box bx : boxes) {
            double t1x = (bx.minX() - ox) / sdx;
            double t2x = (bx.maxX() - ox) / sdx;
            double t1y = (bx.minY() - oy) / sdy;
            double t2y = (bx.maxY() - oy) / sdy;
            double t1z = (bx.minZ() - oz) / sdz;
            double t2z = (bx.maxZ() - oz) / sdz;
            double nearX = Math.min(t1x, t2x);
            double nearY = Math.min(t1y, t2y);
            double nearZ = Math.min(t1z, t2z);
            double tn = Math.max(Math.max(nearX, nearY), nearZ);
            double tf = Math.min(Math.min(Math.max(t1x, t2x), Math.max(t1y, t2y)), Math.max(t1z, t2z));
            if (tn <= tf && tn > EPS && tn < best) {
                best = tn;
                albedo = bx.albedo();
                emission = bx.emission();
                nx = 0;
                ny = 0;
                nz = 0;
                if (tn == nearX) {
                    nx = -Math.signum(sdx);
                } else if (tn == nearY) {
                    ny = -Math.signum(sdy);
                } else {
                    nz = -Math.signum(sdz);
                }
            }
        }
        if (albedo == null) {
            return sky(dx, dy, dz);
        }
        double[] amb = sky(nx, ny, nz);
        double sun = Math.max(nx * sunDir[0] + ny * sunDir[1] + nz * sunDir[2], 0.0);
        return new double[]{
            emission.r() + albedo.r() * (amb[0] + sunColor.r() * sun),
            emission.g() + albedo.g() * (amb[1] + sunColor.g() * sun),
            emission.b() + albedo.b() * (amb[2] + sunColor.b() * sun)};
    }

    private static double safe(double d) {
        return Math.abs(d) < 1e-8 ? (d < 0 ? -1e-8 : 1e-8) : d;
    }
}
