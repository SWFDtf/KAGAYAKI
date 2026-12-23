package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Verlet-Stoffbahn (Umhang, Banner) als Partikel-Feder-Netz mit Distanz-Constraints, Windfeld und
 * Kapsel-Kollision ({@code #1724}).
 *
 * <p>Die Kollision ist der letzte Schritt jedes Teilschritts. Damit auch Dreiecksflächen (nicht nur Vertices)
 * außerhalb bleiben, werden Vertices auf den Radius {@code sqrt(r² + L²/3)} projiziert, wobei {@code L} die
 * aktuell längste Dreieckskante ist: Für jeden Dreieckspunkt gilt dann ein Abstand von mindestens {@code r}
 * zur Kapselachse. Nicht threadsicher; {@link #stepAsync} darf erst nach Abschluss erneut gerufen werden.</p>
 */
public final class ClothCape3D {

    /**
     * Kollisionskapsel (Charakter-Rücken).
     *
     * @param a erstes Achsenende
     * @param b zweites Achsenende
     * @param radius Radius
     */
    public record Capsule(Vec3 a, Vec3 b, double radius) {
    }

    /** Windfeld: Windgeschwindigkeit an einem Ort zu einer Zeit. */
    @FunctionalInterface
    public interface WindField {
        /**
         * Tastet den Wind ab.
         *
         * @param x Ort x
         * @param y Ort y
         * @param z Ort z
         * @param time Zeit in Sekunden
         * @return Wind als Beschleunigung
         */
        Vec3 sample(double x, double y, double z, double time);
    }

    private static final int ITERATIONS = 6;
    private static final double DAMPING = 0.985;
    private static final double GRAVITY = -9.81;

    private final int columns;
    private final int rows;
    private final double[] pos;
    private final double[] prev;
    private final int[] links;
    private final double[] rest;
    private Vec3 anchorOffset = Vec3.ZERO;
    private final double[] pinRest;
    private Capsule lastCapsule;
    private double time;

    /**
     * Legt eine senkrecht hängende Stoffbahn an; die oberste Reihe ist fixiert.
     *
     * @param columns Spalten (mindestens 2)
     * @param rows Reihen (mindestens 2)
     * @param width Breite
     * @param height Höhe
     * @param topCenter Mitte der Oberkante
     */
    public ClothCape3D(int columns, int rows, double width, double height, Vec3 topCenter) {
        if (columns < 2 || rows < 2) {
            throw new IllegalArgumentException("Netz braucht mindestens 2x2 Vertices");
        }
        this.columns = columns;
        this.rows = rows;
        pos = new double[columns * rows * 3];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                int i = (r * columns + c) * 3;
                pos[i] = topCenter.x() - width / 2 + width * c / (columns - 1);
                pos[i + 1] = topCenter.y() - height * r / (rows - 1);
                pos[i + 2] = topCenter.z();
            }
        }
        prev = pos.clone();
        pinRest = new double[columns * 3];
        System.arraycopy(pos, 0, pinRest, 0, columns * 3);
        int count = (columns - 1) * rows + columns * (rows - 1) + 2 * (columns - 1) * (rows - 1);
        links = new int[count * 2];
        rest = new double[count];
        int n = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < columns; c++) {
                int i = r * columns + c;
                if (c + 1 < columns) {
                    n = link(n, i, i + 1);
                }
                if (r + 1 < rows) {
                    n = link(n, i, i + columns);
                }
                if (c + 1 < columns && r + 1 < rows) {
                    n = link(n, i, i + columns + 1);
                    n = link(n, i + 1, i + columns);
                }
            }
        }
    }

    private int link(int n, int i, int j) {
        links[n * 2] = i * 3;
        links[n * 2 + 1] = j * 3;
        rest[n] = distance(i * 3, j * 3);
        return n + 1;
    }

    private double distance(int i, int j) {
        double dx = pos[j] - pos[i];
        double dy = pos[j + 1] - pos[i + 1];
        double dz = pos[j + 2] - pos[i + 2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** {@return Anzahl der Vertices} */
    public int vertexCount() {
        return columns * rows;
    }

    /**
     * Liefert die Position eines Vertex.
     *
     * @param column Spalte
     * @param row Reihe
     * @return Position
     */
    public Vec3 vertex(int column, int row) {
        int i = (row * columns + column) * 3;
        return new Vec3(pos[i], pos[i + 1], pos[i + 2]);
    }

    /**
     * Verschiebt die fixierte Oberkante relativ zur Ausgangslage (Schulterbewegung).
     *
     * @param offset Versatz
     */
    public void setAnchorOffset(Vec3 offset) {
        anchorOffset = offset;
    }

    /**
     * Simuliert einen Schritt auf einem Worker-Thread.
     *
     * @param dt Zeitschritt
     * @param capsule Kapsel
     * @param wind Windfeld
     * @param worker Ausführer, z. B. {@code JobSystem}
     * @return Abschluss
     */
    public CompletableFuture<Void> stepAsync(double dt, Capsule capsule, WindField wind, Executor worker) {
        return CompletableFuture.runAsync(() -> step(dt, capsule, wind), worker);
    }

    /**
     * Simuliert einen Schritt. Schnelle Kapselbewegungen werden unterteilt, damit kein Stoff durchtunnelt.
     *
     * @param dt Zeitschritt
     * @param capsule Kapsel am Ende des Schritts
     * @param wind Windfeld
     */
    public void step(double dt, Capsule capsule, WindField wind) {
        Capsule from = lastCapsule == null ? capsule : lastCapsule;
        double moved = Math.max(capsule.a().sub(from.a()).length(), capsule.b().sub(from.b()).length());
        int substeps = Math.max(1, (int) Math.ceil(moved / (capsule.radius() * 0.25)));
        double h = dt / substeps;
        for (int s = 1; s <= substeps; s++) {
            double f = (double) s / substeps;
            Capsule now = new Capsule(from.a().lerp(capsule.a(), f), from.b().lerp(capsule.b(), f), capsule.radius());
            substep(h, now, wind);
        }
        lastCapsule = capsule;
    }

    private void substep(double h, Capsule capsule, WindField wind) {
        time += h;
        for (int i = columns * 3; i < pos.length; i += 3) {
            Vec3 w = wind.sample(pos[i], pos[i + 1], pos[i + 2], time);
            integrate(i, w.x() * h * h);
            integrate(i + 1, (w.y() + GRAVITY) * h * h);
            integrate(i + 2, w.z() * h * h);
        }
        for (int c = 0; c < columns; c++) {
            pos[c * 3] = pinRest[c * 3] + anchorOffset.x();
            pos[c * 3 + 1] = pinRest[c * 3 + 1] + anchorOffset.y();
            pos[c * 3 + 2] = pinRest[c * 3 + 2] + anchorOffset.z();
        }
        for (int it = 0; it < ITERATIONS; it++) {
            solveLinks();
            project(capsule, capsule.radius(), columns * 3);
        }
        double used = 0.0;
        for (int it = 0; it < 8; it++) {
            double longest = longestEdge();
            double needed = Math.sqrt(capsule.radius() * capsule.radius() + longest * longest / 3.0);
            if (needed <= used) {
                break;
            }
            used = needed * 1.0005;
            project(capsule, used, 0);
        }
    }

    private void integrate(int i, double accel) {
        double current = pos[i];
        pos[i] = current + (current - prev[i]) * DAMPING + accel;
        prev[i] = current;
    }

    private void solveLinks() {
        int pinned = columns * 3;
        for (int n = 0; n < rest.length; n++) {
            int i = links[n * 2];
            int j = links[n * 2 + 1];
            double d = distance(i, j);
            double wi = i < pinned ? 0.0 : 1.0;
            double wj = j < pinned ? 0.0 : 1.0;
            if (d < 1e-9 || wi + wj == 0.0) {
                continue;
            }
            double k = (d - rest[n]) / d / (wi + wj);
            for (int a = 0; a < 3; a++) {
                double delta = (pos[j + a] - pos[i + a]) * k;
                pos[i + a] += delta * wi;
                pos[j + a] -= delta * wj;
            }
        }
    }

    private double longestEdge() {
        double longest = 0.0;
        for (int n = 0; n < rest.length; n++) {
            longest = Math.max(longest, distance(links[n * 2], links[n * 2 + 1]));
        }
        return longest;
    }

    private void project(Capsule capsule, double radius, int first) {
        Vec3 a = capsule.a();
        double abx = capsule.b().x() - a.x();
        double aby = capsule.b().y() - a.y();
        double abz = capsule.b().z() - a.z();
        double len2 = abx * abx + aby * aby + abz * abz;
        for (int i = first; i < pos.length; i += 3) {
            double t = len2 == 0.0 ? 0.0
                    : ((pos[i] - a.x()) * abx + (pos[i + 1] - a.y()) * aby + (pos[i + 2] - a.z()) * abz) / len2;
            t = Math.max(0.0, Math.min(1.0, t));
            double cx = a.x() + abx * t;
            double cy = a.y() + aby * t;
            double cz = a.z() + abz * t;
            double dx = pos[i] - cx;
            double dy = pos[i + 1] - cy;
            double dz = pos[i + 2] - cz;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < radius) {
                if (d < 1e-9) {
                    pos[i + 2] = cz + radius;
                } else {
                    double k = radius / d;
                    pos[i] = cx + dx * k;
                    pos[i + 1] = cy + dy * k;
                    pos[i + 2] = cz + dz * k;
                }
            }
        }
    }
}
