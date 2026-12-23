package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Fußspuren in Schnee oder Schlamm: Eindruck in die Bodenhöhe plus daraus abgeleitete Normal-Decals, gespeist
 * von Fuß-Kontaktpunkten, in einem Ringpuffer fester Größe ({@code #1733}).
 */
public final class FootprintTrail {

    private static final class Decal {
        private double x;
        private double z;
        private double cos;
        private double sin;
        private double birth;
        private double snowAtBirth;
    }

    private final Decal[] ring;
    private final double length;
    private final double width;
    private final double depth;
    private final double lifetime;
    private int next;
    private int count;
    private double time;
    private double snow;

    /**
     * Erzeugt den Ringpuffer.
     *
     * @param capacity maximale Zahl gleichzeitiger Spuren
     * @param length Abdrucklänge
     * @param width Abdruckbreite
     * @param depth Eindrucktiefe
     * @param lifetime Lebensdauer in Sekunden
     */
    public FootprintTrail(int capacity, double length, double width, double depth, double lifetime) {
        if (capacity < 1 || !(length > 0) || !(width > 0) || !(depth > 0) || !(lifetime > 0)) {
            throw new IllegalArgumentException("Alle Parameter müssen positiv sein");
        }
        ring = new Decal[capacity];
        for (int i = 0; i < capacity; i++) {
            ring[i] = new Decal();
        }
        this.length = length;
        this.width = width;
        this.depth = depth;
        this.lifetime = lifetime;
    }

    /**
     * Setzt eine Spur an einem Fuß-Kontaktpunkt; bei vollem Puffer ersetzt sie die älteste.
     *
     * @param contact Kontaktpunkt
     * @param heading Laufrichtung in Radiant (0 = +X)
     */
    public void onFootContact(Vec3 contact, double heading) {
        Decal d = ring[next];
        d.x = contact.x();
        d.z = contact.z();
        d.cos = Math.cos(heading);
        d.sin = Math.sin(heading);
        d.birth = time;
        d.snowAtBirth = snow;
        next = (next + 1) % ring.length;
        count = Math.min(ring.length, count + 1);
    }

    /**
     * Schreibt Zeit und Schneefall fort.
     *
     * @param dt Zeitschritt
     * @param snowfallPerSecond neu gefallene Schneehöhe je Sekunde (0 bei Schlamm)
     */
    public void update(double dt, double snowfallPerSecond) {
        time += dt;
        snow += Math.max(0, snowfallPerSecond) * dt;
    }

    private double alpha(Decal d) {
        double byTime = 1.0 - (time - d.birth) / lifetime;
        double bySnow = 1.0 - (snow - d.snowAtBirth) / depth;
        return Math.max(0, Math.min(byTime, bySnow));
    }

    /** @return Zahl belegter Pufferplätze, nie größer als {@link #capacity()} */
    public int size() {
        return count;
    }

    /** @return Puffergröße */
    public int capacity() {
        return ring.length;
    }

    /**
     * Deckkraft einer Spur.
     *
     * @param age 0 = neueste
     * @return 0..1
     */
    public double alphaOf(int age) {
        if (age < 0 || age >= count) {
            throw new IndexOutOfBoundsException("age " + age);
        }
        return alpha(ring[Math.floorMod(next - 1 - age, ring.length)]);
    }

    /**
     * Höhenversatz des Bodens (0 oder negativ).
     *
     * @param x Weltposition x
     * @param z Weltposition z
     * @return Versatz
     */
    public double heightOffset(double x, double z) {
        double lowest = 0;
        for (int i = 0; i < count; i++) {
            Decal d = ring[i];
            double dx = x - d.x;
            double dz = z - d.z;
            double u = (dx * d.cos + dz * d.sin) / (length * 0.5);
            double v = (dz * d.cos - dx * d.sin) / (width * 0.5);
            double r2 = u * u + v * v;
            if (r2 < 1) {
                double mask = 1 - r2 * r2;
                lowest = Math.min(lowest, -depth * mask * alpha(d));
            }
        }
        return lowest;
    }

    /**
     * Backt das Normal-Decal eines Bodenausschnitts (RGB je Texel, Y oben, Bereich -1..1).
     *
     * @param originX linke Kante
     * @param originZ vordere Kante
     * @param size Kantenlänge
     * @param resolution Texel je Kante
     * @return {@code resolution*resolution*3} Werte
     */
    public float[] bakeNormals(double originX, double originZ, double size, int resolution) {
        float[] out = new float[resolution * resolution * 3];
        double step = size / resolution;
        for (int j = 0; j < resolution; j++) {
            for (int i = 0; i < resolution; i++) {
                double x = originX + (i + 0.5) * step;
                double z = originZ + (j + 0.5) * step;
                double sx = (heightOffset(x + step, z) - heightOffset(x - step, z)) / (2 * step);
                double sz = (heightOffset(x, z + step) - heightOffset(x, z - step)) / (2 * step);
                double inv = 1 / Math.sqrt(sx * sx + 1 + sz * sz);
                int o = (j * resolution + i) * 3;
                out[o] = (float) (-sx * inv);
                out[o + 1] = (float) inv;
                out[o + 2] = (float) (-sz * inv);
            }
        }
        return out;
    }
}
