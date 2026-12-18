package de.swfdtf.tools;

import de.swfdtf.math.Quat;
import de.swfdtf.math.SplitMix64;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Prefab-Stamp-Werkzeug des Level-Editors ({@code #3846}): setzt ganze Entity-Prefabs auf Terrain oder Meshes, richtet
 * sie an der Oberflächennormale aus und wendet optional eine Zufallsdrehung um die Normale sowie Skalierungs-Jitter an.
 *
 * <p>Die Normale wird aus der Oberfläche am Stempelpunkt und an acht Punkten auf dem Wurzelring des Prefabs gemittelt
 * (robust gegen kleine Unebenheiten). Anschließend wird das Prefab senkrecht so verschoben, dass sein höchster
 * Wurzelpunkt die Oberfläche genau berührt: nichts schwebt, die übrigen Wurzelpunkte sind höchstens eingegraben.</p>
 *
 * <p>Die Ergebnisse ({@link Placement}) tragen die volle Ausrichtung und Skalierung; das
 * {@link WorldEditorScene.EditorEntity} der Szene speichert bisher nur Position und Gier und nimmt sie noch nicht auf.
 * Nicht thread-sicher (Zufallsfolge).</p>
 */
public final class PrefabStampTool {

    private static final int RING_POINTS = 8;

    /** Oberfläche, auf die gestempelt wird. */
    public interface Surface {

        /**
         * Oberflächenpunkt senkrecht unter {@code (x, z)}: die höchste nach oben zeigende Fläche.
         *
         * @param x Welt X
         * @param z Welt Z
         * @return Treffer oder {@code null}, wenn dort keine Oberfläche liegt
         */
        Hit hitDown(double x, double z);
    }

    /**
     * Oberflächentreffer.
     *
     * @param point  Punkt auf der Oberfläche
     * @param normal Einheitsnormale (zeigt nach oben)
     */
    public record Hit(Vec3 point, Vec3 normal) {
    }

    /**
     * Teil eines Prefabs (eine Entity des Entity-Baums).
     *
     * @param name   Entity-Name
     * @param offset Position relativ zum Prefab-Ursprung (Wurzelpunkt am Boden, Y nach oben)
     */
    public record Part(String name, Vec3 offset) {

        /** Prüft die Angaben. */
        public Part {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(offset, "offset");
        }
    }

    /**
     * Prefab: Entity-Baum mit Wurzelring.
     *
     * @param name       Prefab-Name
     * @param rootRadius Radius des Wurzelrings (Stammfuß) in Metern; liegt in der lokalen XZ-Ebene
     * @param parts      Entities des Prefabs (mindestens eine)
     */
    public record Prefab(String name, double rootRadius, List<Part> parts) {

        /** Prüft Radius und Teileliste. */
        public Prefab {
            Objects.requireNonNull(name, "name");
            if (!(rootRadius >= 0.0) || parts.isEmpty()) {
                throw new IllegalArgumentException("Prefab: rootRadius >= 0 und mindestens ein Teil nötig");
            }
            parts = List.copyOf(parts);
        }
    }

    /**
     * Stempel-Einstellungen.
     *
     * @param alignToNormal {@code true} = Hochachse folgt der Oberflächennormale, sonst bleibt das Prefab senkrecht
     * @param randomYaw     {@code true} = zufällige Drehung um die Hochachse des Prefabs
     * @param scaleJitter   Streuung des Maßstabs {@code 0..0.9}: Faktor gleichverteilt in {@code [1−j, 1+j]}
     * @param seed          Startwert der Zufallsfolge
     */
    public record Settings(boolean alignToNormal, boolean randomYaw, double scaleJitter, long seed) {

        /** Prüft die Streuung. */
        public Settings {
            if (!(scaleJitter >= 0.0 && scaleJitter <= 0.9)) {
                throw new IllegalArgumentException("scaleJitter muss in 0..0.9 liegen: " + scaleJitter);
            }
        }
    }

    /**
     * Platzierte Entity eines Prefabs.
     *
     * @param name     Entity-Name
     * @param position Weltposition
     * @param rotation Weltdrehung
     * @param scale    Maßstab
     */
    public record PlacedPart(String name, Vec3 position, Quat rotation, double scale) {
    }

    /**
     * Ergebnis eines Stempels.
     *
     * @param prefab   Prefab-Name
     * @param position Weltposition des Prefab-Ursprungs (Wurzelpunkt)
     * @param rotation Weltdrehung des Prefabs
     * @param scale    Maßstab
     * @param parts    platzierte Entities
     */
    public record Placement(String prefab, Vec3 position, Quat rotation, double scale, List<PlacedPart> parts) {

        /**
         * Weltposition eines Punktes im lokalen Prefab-Raum.
         *
         * @param local Punkt relativ zum Prefab-Ursprung (ungeskaliert)
         * @return Weltpunkt
         */
        public Vec3 toWorld(Vec3 local) {
            return position.add(rotation.rotate(local.scale(scale)));
        }
    }

    private final Settings settings;
    private final SplitMix64 random;

    /**
     * Erzeugt das Werkzeug.
     *
     * @param settings Einstellungen
     */
    public PrefabStampTool(Settings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.random = new SplitMix64(settings.seed());
    }

    /**
     * Stempelt ein Prefab an einen Punkt der Oberfläche.
     *
     * @param prefab  Prefab
     * @param surface Oberfläche
     * @param x       Welt X
     * @param z       Welt Z
     * @return Platzierung oder leer, wenn dort keine Oberfläche liegt
     */
    public Optional<Placement> stamp(Prefab prefab, Surface surface, double x, double z) {
        Hit center = surface.hitDown(x, z);
        if (center == null) {
            return Optional.empty();
        }
        double scale = 1.0 + settings.scaleJitter() * (2.0 * nextDouble() - 1.0);
        double ring = prefab.rootRadius() * scale;
        Vec3 normal = Vec3.UNIT_Y;
        if (settings.alignToNormal()) {
            Vec3 sum = center.normal();
            for (int i = 0; i < RING_POINTS; i++) {
                double a = 2.0 * Math.PI * i / RING_POINTS;
                Hit h = surface.hitDown(x + ring * Math.cos(a), z + ring * Math.sin(a));
                if (h != null) {
                    sum = sum.add(h.normal());
                }
            }
            normal = sum.normalize();
        }
        Quat rotation = alignment(normal);
        if (settings.randomYaw()) {
            rotation = Quat.fromAxisAngle(normal, 2.0 * Math.PI * nextDouble()).mul(rotation).normalize();
        }
        // Höchsten Wurzelpunkt auf die Oberfläche legen: nichts schwebt.
        double lift = Double.NEGATIVE_INFINITY;
        Vec3 origin = center.point();
        for (int i = -1; i < RING_POINTS; i++) {
            Vec3 local = i < 0 ? Vec3.ZERO : ringPoint(prefab.rootRadius(), i, RING_POINTS, 0.0);
            Vec3 world = origin.add(rotation.rotate(local.scale(scale)));
            Hit h = surface.hitDown(world.x(), world.z());
            if (h != null) {
                lift = Math.max(lift, world.y() - h.point().y());
            }
        }
        Vec3 position = origin.add(new Vec3(0.0, -lift, 0.0));
        List<PlacedPart> parts = new ArrayList<>();
        for (Part part : prefab.parts()) {
            parts.add(new PlacedPart(part.name(), position.add(rotation.rotate(part.offset().scale(scale))), rotation,
                    scale));
        }
        return Optional.of(new Placement(prefab.name(), position, rotation, scale, parts));
    }

    /**
     * Punkt auf dem Wurzelring in lokalen Koordinaten (XZ-Ebene).
     *
     * @param radius Ringradius
     * @param index  Punktindex
     * @param count  Punktzahl
     * @param phase  Startwinkel in Radiant
     * @return lokaler Punkt mit {@code y = 0}
     */
    public static Vec3 ringPoint(double radius, int index, int count, double phase) {
        double a = phase + 2.0 * Math.PI * index / count;
        return new Vec3(radius * Math.cos(a), 0.0, radius * Math.sin(a));
    }

    private static Quat alignment(Vec3 normal) {
        double dot = Math.max(-1.0, Math.min(1.0, Vec3.UNIT_Y.dot(normal)));
        Vec3 axis = Vec3.UNIT_Y.cross(normal);
        if (axis.lengthSquared() < 1e-18) {
            return Quat.IDENTITY;
        }
        return Quat.fromAxisAngle(axis, Math.acos(dot));
    }

    private double nextDouble() {
        return (random.nextLong() >>> 11) * 0x1.0p-53;
    }

    /**
     * Terrain-Oberfläche über einer {@link TerrainSculptor}-Höhenkarte; Dreiecke wie im Physik-Collider und im
     * CDLOD-Gitter (Diagonale von {@code (x, z)} nach {@code (x+1, z+1)}).
     *
     * @param terrain Höhenkarte
     * @param originX Weltposition des Texels {@code (0, 0)} in X
     * @param originY vertikaler Versatz
     * @param originZ Weltposition des Texels {@code (0, 0)} in Z
     * @return Oberfläche
     */
    public static Surface terrain(TerrainSculptor terrain, double originX, double originY, double originZ) {
        return (x, z) -> {
            double s = terrain.spacing();
            double fx = (x - originX) / s;
            double fz = (z - originZ) / s;
            if (fx < 0 || fz < 0 || fx > terrain.width() - 1 || fz > terrain.height() - 1) {
                return null;
            }
            int ix = (int) Math.min(terrain.width() - 2, Math.floor(fx));
            int iz = (int) Math.min(terrain.height() - 2, Math.floor(fz));
            double u = fx - ix;
            double v = fz - iz;
            double h00 = terrain.heightMeters(ix, iz);
            double h10 = terrain.heightMeters(ix + 1, iz);
            double h01 = terrain.heightMeters(ix, iz + 1);
            double h11 = terrain.heightMeters(ix + 1, iz + 1);
            double y;
            double dhdx;
            double dhdz;
            if (u >= v) {
                y = h00 + u * (h10 - h00) + v * (h11 - h10);
                dhdx = (h10 - h00) / s;
                dhdz = (h11 - h10) / s;
            } else {
                y = h00 + u * (h11 - h01) + v * (h01 - h00);
                dhdx = (h11 - h01) / s;
                dhdz = (h01 - h00) / s;
            }
            return new Hit(new Vec3(x, originY + y, z), new Vec3(-dhdx, 1.0, -dhdz).normalize());
        };
    }

    /**
     * Mesh-Oberfläche: die nach oben zeigenden Dreiecke eines Dreiecksnetzes; getroffen wird das höchste Dreieck über
     * dem Punkt (Brute Force, gedacht für Editor-Stempel einzelner Objekte).
     *
     * @param vertices  Eckpunkte {@code x, y, z} hintereinander
     * @param triangles Indexdreiecke (je drei Indizes, so geordnet, dass {@code (b − a) × (c − a)} nach +Y zeigt)
     * @return Oberfläche
     * @throws IllegalArgumentException bei ungültigen Feldlängen
     */
    public static Surface mesh(float[] vertices, int[] triangles) {
        if (vertices.length % 3 != 0 || triangles.length % 3 != 0) {
            throw new IllegalArgumentException("Mesh: Feldlängen müssen durch 3 teilbar sein");
        }
        float[] v = vertices.clone();
        int[] t = triangles.clone();
        return (x, z) -> {
            Hit best = null;
            for (int i = 0; i < t.length; i += 3) {
                int a = 3 * t[i];
                int b = 3 * t[i + 1];
                int c = 3 * t[i + 2];
                // Normale (b − a) × (c − a); nur nach oben zeigende Flächen sind Oberfläche.
                double e1x = v[b] - v[a];
                double e1y = v[b + 1] - v[a + 1];
                double e1z = v[b + 2] - v[a + 2];
                double e2x = v[c] - v[a];
                double e2y = v[c + 1] - v[a + 1];
                double e2z = v[c + 2] - v[a + 2];
                double nx = e1y * e2z - e1z * e2y;
                double ny = e1z * e2x - e1x * e2z;
                double nz = e1x * e2y - e1y * e2x;
                if (ny <= 1e-12) {
                    continue;
                }
                // Baryzentrische Koordinaten in der XZ-Projektion.
                double px = x - v[a];
                double pz = z - v[a + 2];
                double l1 = (px * e2z - pz * e2x) / (e1x * e2z - e1z * e2x);
                double l2 = (e1x * pz - e1z * px) / (e1x * e2z - e1z * e2x);
                double eps = 1e-9;
                if (l1 < -eps || l2 < -eps || l1 + l2 > 1.0 + eps) {
                    continue;
                }
                double y = v[a + 1] + l1 * e1y + l2 * e2y;
                if (best == null || y > best.point().y()) {
                    best = new Hit(new Vec3(x, y, z), new Vec3(nx, ny, nz).normalize());
                }
            }
            return best;
        };
    }
}
