package de.swfdtf.vfx;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Emitter-Formen mit flächen- bzw. längengleichmäßiger Verteilung ({@code #4846}).
 *
 * <p>Jede Form schreibt eine Position relativ zum Emitter-Ursprung. Flächenformen verteilen auf der Oberfläche
 * (nicht im Volumen); {@link Bones} verteilt längengewichtet auf den Knochensegmenten.</p>
 */
public sealed interface EmitterShapeModule {

    /**
     * Zieht einen Punkt.
     *
     * @param rng Zufallsstrom
     * @param out Ziel für {@code x y z} (Länge mindestens 3)
     */
    void sample(VfxRandomStream rng, float[] out);

    private static void requirePositive(float v, String name) {
        if (!(v > 0f) || !Float.isFinite(v)) {
            throw new IllegalArgumentException(name + " muss > 0 sein: " + v);
        }
    }

    private static void put(float[] out, double x, double y, double z) {
        out[0] = (float) x;
        out[1] = (float) y;
        out[2] = (float) z;
    }

    /** Alle Partikel im Ursprung. */
    record Point() implements EmitterShapeModule {
        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            put(out, 0, 0, 0);
        }
    }

    /**
     * Kugeloberfläche.
     *
     * @param radius Radius
     */
    record Sphere(float radius) implements EmitterShapeModule {
        /**
         * Prüft den Radius.
         *
         * @param radius Radius
         */
        public Sphere {
            requirePositive(radius, "radius");
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            // Archimedes: z gleichverteilt ergibt flächengleiche Verteilung
            double z = 1.0 - 2.0 * rng.nextFloat();
            double phi = 2.0 * Math.PI * rng.nextFloat();
            double r = Math.sqrt(Math.max(0.0, 1.0 - z * z));
            put(out, radius * r * Math.cos(phi), radius * r * Math.sin(phi), radius * z);
        }
    }

    /**
     * Mantelfläche eines Kegels mit Spitze im Ursprung und Achse {@code +Y}.
     *
     * @param radius Radius der Grundfläche
     * @param height Höhe
     */
    record Cone(float radius, float height) implements EmitterShapeModule {
        /**
         * Prüft die Maße.
         *
         * @param radius Radius
         * @param height Höhe
         */
        public Cone {
            requirePositive(radius, "radius");
            requirePositive(height, "height");
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            double t = Math.sqrt(rng.nextFloat());
            double phi = 2.0 * Math.PI * rng.nextFloat();
            put(out, t * radius * Math.cos(phi), t * height, t * radius * Math.sin(phi));
        }
    }

    /**
     * Oberfläche eines achsparallelen Quaders um den Ursprung.
     *
     * @param halfX halbe Breite
     * @param halfY halbe Höhe
     * @param halfZ halbe Tiefe
     */
    record Box(float halfX, float halfY, float halfZ) implements EmitterShapeModule {
        /**
         * Prüft die Maße.
         *
         * @param halfX halbe Breite
         * @param halfY halbe Höhe
         * @param halfZ halbe Tiefe
         */
        public Box {
            requirePositive(halfX, "halfX");
            requirePositive(halfY, "halfY");
            requirePositive(halfZ, "halfZ");
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            double ax = (double) halfY * halfZ;
            double ay = (double) halfX * halfZ;
            double az = (double) halfX * halfY;
            double pick = rng.nextFloat() * (ax + ay + az);
            double sign = rng.nextInt() < 0 ? -1.0 : 1.0;
            double u = 2.0 * rng.nextFloat() - 1.0;
            double v = 2.0 * rng.nextFloat() - 1.0;
            if (pick < ax) {
                put(out, sign * halfX, u * halfY, v * halfZ);
            } else if (pick < ax + ay) {
                put(out, u * halfX, sign * halfY, v * halfZ);
            } else {
                put(out, u * halfX, v * halfY, sign * halfZ);
            }
        }
    }

    /**
     * Torusoberfläche um die {@code Y}-Achse.
     *
     * @param major Abstand Ursprung zur Röhrenmitte
     * @param minor Röhrenradius ({@code <= major})
     */
    record Torus(float major, float minor) implements EmitterShapeModule {
        /**
         * Prüft die Radien.
         *
         * @param major Hauptradius
         * @param minor Röhrenradius
         */
        public Torus {
            requirePositive(minor, "minor");
            requirePositive(major, "major");
            if (minor > major) {
                throw new IllegalArgumentException("minor darf major nicht übersteigen");
            }
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            // Flächenelement ∝ major + minor·cos(theta): Verwerfungsverfahren (Annahmerate >= 50 %)
            double theta;
            do {
                theta = 2.0 * Math.PI * rng.nextFloat();
            } while (rng.nextFloat() * (major + minor) > major + minor * Math.cos(theta));
            double phi = 2.0 * Math.PI * rng.nextFloat();
            double ring = major + minor * Math.cos(theta);
            put(out, ring * Math.cos(phi), minor * Math.sin(theta), ring * Math.sin(phi));
        }
    }

    /** Oberfläche eines Dreiecksnetzes, nach Dreiecksfläche gewichtet. */
    final class MeshSurface implements EmitterShapeModule {

        private final float[] vertices;
        private final int[] indices;
        private final double[] cumulative;

        /**
         * Erstellt die Form (Daten werden kopiert).
         *
         * @param vertices Ecken als {@code x y z}
         * @param indices Dreiecke als Eckenindizes
         * @throws IllegalArgumentException bei leerem Netz, falschen Längen oder Gesamtfläche 0
         */
        public MeshSurface(float[] vertices, int[] indices) {
            if (vertices.length % 3 != 0 || indices.length == 0 || indices.length % 3 != 0) {
                throw new IllegalArgumentException("Ungültiges Netz");
            }
            this.vertices = vertices.clone();
            this.indices = indices.clone();
            this.cumulative = new double[indices.length / 3];
            double total = 0;
            for (int t = 0; t < cumulative.length; t++) {
                int a = this.indices[t * 3] * 3;
                int b = this.indices[t * 3 + 1] * 3;
                int c = this.indices[t * 3 + 2] * 3;
                double ux = this.vertices[b] - this.vertices[a];
                double uy = this.vertices[b + 1] - this.vertices[a + 1];
                double uz = this.vertices[b + 2] - this.vertices[a + 2];
                double vx = this.vertices[c] - this.vertices[a];
                double vy = this.vertices[c + 1] - this.vertices[a + 1];
                double vz = this.vertices[c + 2] - this.vertices[a + 2];
                double nx = uy * vz - uz * vy;
                double ny = uz * vx - ux * vz;
                double nz = ux * vy - uy * vx;
                total += 0.5 * Math.sqrt(nx * nx + ny * ny + nz * nz);
                cumulative[t] = total;
            }
            if (!(total > 0)) {
                throw new IllegalArgumentException("Netz ohne Fläche");
            }
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            int t = pick(cumulative, rng.nextFloat());
            double s = Math.sqrt(rng.nextFloat());
            double r = rng.nextFloat();
            double wa = 1.0 - s;
            double wb = s * (1.0 - r);
            double wc = s * r;
            int a = indices[t * 3] * 3;
            int b = indices[t * 3 + 1] * 3;
            int c = indices[t * 3 + 2] * 3;
            put(out, wa * vertices[a] + wb * vertices[b] + wc * vertices[c],
                    wa * vertices[a + 1] + wb * vertices[b + 1] + wc * vertices[c + 1],
                    wa * vertices[a + 2] + wb * vertices[b + 2] + wc * vertices[c + 2]);
        }
    }

    /**
     * Knochensegmente eines Skeletts; die Segmente werden bei jedem Zug neu abgefragt und folgen so der Pose.
     *
     * @param segments liefert je Knochen {@code x0 y0 z0 x1 y1 z1} relativ zum Emitter-Ursprung
     */
    record Bones(Supplier<float[]> segments) implements EmitterShapeModule {
        /**
         * Prüft die Quelle.
         *
         * @param segments Segmentquelle
         */
        public Bones {
            Objects.requireNonNull(segments, "segments");
        }

        @Override
        public void sample(VfxRandomStream rng, float[] out) {
            float[] s = segments.get();
            double total = 0;
            for (int i = 0; i + 5 < s.length; i += 6) {
                total += length(s, i);
            }
            double target = rng.nextFloat() * total;
            int bone = 0;
            while (bone + 11 < s.length && target >= length(s, bone)) {
                target -= length(s, bone);
                bone += 6;
            }
            double t = rng.nextFloat();
            put(out, s[bone] + (s[bone + 3] - s[bone]) * t, s[bone + 1] + (s[bone + 4] - s[bone + 1]) * t,
                    s[bone + 2] + (s[bone + 5] - s[bone + 2]) * t);
        }

        private static double length(float[] s, int i) {
            double dx = s[i + 3] - s[i];
            double dy = s[i + 4] - s[i + 1];
            double dz = s[i + 5] - s[i + 2];
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    private static int pick(double[] cumulative, float u) {
        double target = u * cumulative[cumulative.length - 1];
        int lo = 0;
        int hi = cumulative.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (cumulative[mid] > target) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return lo;
    }
}
