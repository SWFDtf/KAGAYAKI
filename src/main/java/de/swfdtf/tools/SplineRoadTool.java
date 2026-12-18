package de.swfdtf.tools;

import de.swfdtf.math.ArcLengthTable;
import de.swfdtf.math.CentripetalSpline2D;

import java.util.Arrays;
import java.util.Objects;

/**
 * Straßen-Werkzeug des Level-Editors ({@code #3847}): macht aus einem {@link RoadSplineEditor}-Spline (Catmull-Rom oder
 * Hermite) eine Straße. Es ebnet das Terrain unter der Trasse samt Böschung, malt Straße und Spurrillen in eine
 * Splatmap und extrudiert ein UV-korrektes Straßen-Mesh.
 *
 * <p><b>Trasse:</b> Die Kurve wird in gleichen Bogenlängenschritten abgetastet. Die Straßenhöhe folgt dem Terrain
 * entlang der Mittellinie, wird mit einem Dreieckskern geglättet, auf ein Maximalgefälle begrenzt und noch einmal
 * geglättet; dadurch hat auch das Längsprofil keine Knicke. Quer zur Fahrtrichtung ist die Fahrbahn eben.</p>
 *
 * <p><b>Terrain:</b> Texel bis zur halben Fahrbahnbreite plus Randstreifen erhalten exakt die Straßenhöhe.
 * Dahinter steigt (Einschnitt) bzw. fällt (Damm) die Böschung mit der Neigung {@code batter} (Höhe je Meter),
 * bis sie das ursprüngliche Terrain trifft und dort stetig in dieses übergeht; jenseits
 * {@code halfWidth + shoulder + maxEmbankment} bleibt das Terrain unverändert. Erreicht die Böschung das Terrain
 * nicht rechtzeitig, zählt der Bericht die ungeschlossenen Texel.</p>
 *
 * <p><b>Mesh:</b> Pro Station eine Querreihe ({@code lateralSegments + 1} Eckpunkte). {@code u} läuft quer von 0 bis 1,
 * {@code v} ist die kumulierte 3D-Länge der Mittellinie geteilt durch {@code tileLength}; die Textur hat damit
 * entlang der Straße eine konstante Dichte (Texel je Meter), unabhängig von Kurven und Gefälle. Am Innen- bzw.
 * Außenrand einer Kurve weicht die Dichte um {@code halfWidth / Kurvenradius} ab.</p>
 */
public final class SplineRoadTool {

    /**
     * Straßen-Einstellungen.
     *
     * @param halfWidth       halbe Fahrbahnbreite in Metern
     * @param shoulder        ebener Randstreifen neben der Fahrbahn in Metern (mindestens ein Texelabstand,
     *                        damit die Fahrbahnkante bündig auf dem Terrain liegt)
     * @param batter          Böschungsneigung (Höhe je Meter seitlicher Entfernung, z. B. {@code 0.667} = 1:1,5)
     * @param maxEmbankment   größte Breite der Böschung neben der Fahrbahn in Metern
     * @param stationSpacing  Abstand der Querreihen entlang der Kurve in Metern
     * @param tileLength      Länge einer Texturwiederholung in Metern
     * @param maxGrade        größtes Längsgefälle (Höhe je Meter, z. B. {@code 0.1})
     * @param smoothing       Radius des Glättungskerns für das Längsprofil in Metern
     * @param lateralSegments Segmente quer über die Fahrbahn (mindestens 1)
     * @param surfaceLift     Höhe des Meshes über der Fahrbahn-Heightmap in Metern (gegen Z-Fighting)
     * @param splatFade       Breite des weichen Übergangs der Straßenschicht außerhalb der Fahrbahn in Metern
     * @param roadLayer       Splat-Schicht der Straße ({@code 0..3})
     * @param rutLayer        Splat-Schicht der Spurrillen ({@code 0..3}) oder {@code -1} für keine
     * @param rutOffset       Abstand der Spurrillen von der Mittellinie in Metern
     * @param rutWidth        Breite einer Spurrille in Metern
     */
    public record Config(double halfWidth, double shoulder, double batter, double maxEmbankment, double stationSpacing,
                         double tileLength, double maxGrade, double smoothing, int lateralSegments,
                         double surfaceLift, double splatFade, int roadLayer, int rutLayer, double rutOffset,
                         double rutWidth) {

        /** Prüft Maße und Schichten. */
        public Config {
            if (!(halfWidth > 0.0) || !(shoulder >= 0.0) || !(batter > 0.0) || !(maxEmbankment > 0.0)
                    || !(stationSpacing > 0.0) || !(tileLength > 0.0) || !(maxGrade > 0.0) || !(smoothing >= 0.0)
                    || lateralSegments < 1 || !(splatFade > 0.0) || roadLayer < 0 || roadLayer > 3 || rutLayer > 3
                    || !(rutWidth > 0.0)) {
                throw new IllegalArgumentException("Ungültige Straßen-Einstellungen");
            }
        }

        /**
         * Übliche Landstraße: 6 m breit mit 1,5 m Randstreifen, Böschung 1:1,5 bis 30 m, Stationen alle 2 m,
         * Textur alle 6 m, Gefälle höchstens 12 %,
         * Längsprofil auf 30 m geglättet.
         *
         * @return Standard-Einstellungen
         */
        public static Config countryRoad() {
            return new Config(3.0, 1.5, 2.0 / 3.0, 30.0, 2.0, 6.0, 0.12, 30.0, 4, 0.01, 1.0, 3, 2, 1.0, 0.5);
        }
    }

    /**
     * Extrudiertes Straßen-Mesh: {@code rows × columns} Eckpunkte, zwei Dreiecke je Zelle (Normale nach oben).
     *
     * @param positions Eckpunkte {@code x, y, z} (Welt)
     * @param normals   Vertex-Normalen
     * @param uvs       Texturkoordinaten {@code u, v}
     * @param indices   Dreiecksindizes
     * @param rows      Querreihen
     * @param columns   Eckpunkte je Querreihe
     */
    public record Mesh(float[] positions, float[] normals, float[] uvs, int[] indices, int rows, int columns) {
    }

    /**
     * Ergebnis des Terrain-Carvings.
     *
     * @param changedTexels    Texel, deren Höhe sich geändert hat
     * @param unclosedTexels   Texel am äußeren Böschungsrand, die das Terrain nicht erreichen (sollte {@code 0} sein)
     * @param x0               erste Spalte des bearbeiteten Rechtecks
     * @param z0               erste Zeile des bearbeiteten Rechtecks
     * @param w                Breite des Rechtecks in Texeln
     * @param h                Höhe des Rechtecks in Texeln
     */
    public record Report(int changedTexels, int unclosedTexels, int x0, int z0, int w, int h) {
    }

    /**
     * Fertige Straße.
     *
     * @param length  Länge der Mittellinie in Metern
     * @param stationX Welt X je Station
     * @param stationY Straßenhöhe (Welt Y, ohne {@code surfaceLift}) je Station
     * @param stationZ Welt Z je Station
     * @param mesh    Mesh
     * @param report  Carving-Bericht
     */
    public record Road(double length, double[] stationX, double[] stationY, double[] stationZ, Mesh mesh,
                       Report report) {
    }

    private SplineRoadTool() {
    }

    /**
     * Baut eine Straße: ebnet das Terrain, malt die Splatmap und erzeugt das Mesh.
     *
     * @param editor  Spline
     * @param terrain Höhenkarte (wird verändert; Normalmap und Collider werden mit aktualisiert)
     * @param originX Weltposition des Texels {@code (0, 0)} in X
     * @param originY vertikaler Versatz des Terrains
     * @param originZ Weltposition des Texels {@code (0, 0)} in Z
     * @param config  Einstellungen
     * @param splat   RGBA8-Splatmap ({@code 4 · width · height} Bytes, Schichten 0–3) oder {@code null}
     * @return Straße
     * @throws IllegalArgumentException wenn die Trasse das Terrain verlässt oder die Splatmap falsch dimensioniert ist
     */
    public static Road carve(RoadSplineEditor editor, TerrainSculptor terrain, double originX, double originY,
                             double originZ, Config config, byte[] splat) {
        Objects.requireNonNull(editor, "editor");
        Objects.requireNonNull(terrain, "terrain");
        Objects.requireNonNull(config, "config");
        if (splat != null && splat.length != 4 * terrain.width() * terrain.height()) {
            throw new IllegalArgumentException("Splatmap muss 4 · width · height Bytes haben");
        }
        CentripetalSpline2D spline = editor.build();
        ArcLengthTable table = RoadSplineEditor.arcLengths(spline);
        double length = table.totalLength();
        int n = (int) Math.ceil(length / config.stationSpacing()) + 1;
        double[] x = new double[n];
        double[] z = new double[n];
        double[] tx = new double[n];
        double[] tz = new double[n];
        double[] tmp = new double[2];
        for (int i = 0; i < n; i++) {
            double u = table.parameterAt(length * i / (n - 1));
            spline.point(u, tmp);
            x[i] = tmp[0];
            z[i] = tmp[1];
            spline.derivative(u, tmp);
            double len = Math.hypot(tmp[0], tmp[1]);
            tx[i] = tmp[0] / len;
            tz[i] = tmp[1] / len;
        }
        PrefabStampTool.Surface ground = PrefabStampTool.terrain(terrain, originX, 0.0, originZ);
        double[] profile = new double[n];
        for (int i = 0; i < n; i++) {
            PrefabStampTool.Hit hit = ground.hitDown(x[i], z[i]);
            if (hit == null) {
                throw new IllegalArgumentException("Trasse verlässt das Terrain bei Station " + i);
            }
            profile[i] = hit.point().y();
        }
        double ds = length / (n - 1);
        int radius = (int) Math.round(config.smoothing() / ds);
        profile = smooth(profile, radius);
        limitGrade(profile, config.maxGrade() * ds);
        profile = smooth(profile, Math.max(1, radius));

        Report report = carveTerrain(terrain, originX, originZ, x, z, profile, config, splat);
        terrain.editedRect(report.x0(), report.z0(), report.w(), report.h());

        double[] worldY = new double[n];
        for (int i = 0; i < n; i++) {
            worldY[i] = originY + profile[i];
        }
        Mesh mesh = extrude(x, z, tx, tz, worldY, config);
        return new Road(length, x, worldY, z, mesh, report);
    }

    private static double[] smooth(double[] values, int radius) {
        if (radius <= 0) {
            return values.clone();
        }
        int n = values.length;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = 0.0;
            double weights = 0.0;
            for (int k = -radius; k <= radius; k++) {
                double wgt = radius + 1 - Math.abs(k);
                sum += wgt * values[Math.max(0, Math.min(n - 1, i + k))];
                weights += wgt;
            }
            out[i] = sum / weights;
        }
        return out;
    }

    private static void limitGrade(double[] y, double maxStep) {
        for (int i = 1; i < y.length; i++) {
            y[i] = Math.max(y[i - 1] - maxStep, Math.min(y[i - 1] + maxStep, y[i]));
        }
        for (int i = y.length - 2; i >= 0; i--) {
            y[i] = Math.max(y[i + 1] - maxStep, Math.min(y[i + 1] + maxStep, y[i]));
        }
    }

    private static Report carveTerrain(TerrainSculptor terrain, double originX, double originZ, double[] x, double[] z,
                                       double[] profile, Config config, byte[] splat) {
        int tw = terrain.width();
        int th = terrain.height();
        double sp = terrain.spacing();
        double flat = config.halfWidth() + config.shoulder();
        double reach = flat + config.maxEmbankment();
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < x.length; i++) {
            minX = Math.min(minX, x[i]);
            maxX = Math.max(maxX, x[i]);
            minZ = Math.min(minZ, z[i]);
            maxZ = Math.max(maxZ, z[i]);
        }
        int rx0 = Math.max(0, (int) Math.floor((minX - reach - originX) / sp));
        int rz0 = Math.max(0, (int) Math.floor((minZ - reach - originZ) / sp));
        int rx1 = Math.min(tw - 1, (int) Math.ceil((maxX + reach - originX) / sp));
        int rz1 = Math.min(th - 1, (int) Math.ceil((maxZ + reach - originZ) / sp));
        int w = rx1 - rx0 + 1;
        int h = rz1 - rz0 + 1;
        double[] best = new double[w * h];
        double[] station = new double[w * h];
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        double reach2 = reach * reach;
        for (int i = 0; i + 1 < x.length; i++) {
            int sx0 = Math.max(rx0, (int) Math.floor((Math.min(x[i], x[i + 1]) - reach - originX) / sp));
            int sx1 = Math.min(rx1, (int) Math.ceil((Math.max(x[i], x[i + 1]) + reach - originX) / sp));
            int sz0 = Math.max(rz0, (int) Math.floor((Math.min(z[i], z[i + 1]) - reach - originZ) / sp));
            int sz1 = Math.min(rz1, (int) Math.ceil((Math.max(z[i], z[i + 1]) + reach - originZ) / sp));
            double ax = x[i];
            double az = z[i];
            double bx = x[i + 1] - ax;
            double bz = z[i + 1] - az;
            double len2 = bx * bx + bz * bz;
            for (int tz = sz0; tz <= sz1; tz++) {
                for (int tx = sx0; tx <= sx1; tx++) {
                    double px = originX + tx * sp - ax;
                    double pz = originZ + tz * sp - az;
                    double raw = (px * bx + pz * bz) / len2;
                    double t = Math.max(0.0, Math.min(1.0, raw));
                    double dx = px - t * bx;
                    double dz = pz - t * bz;
                    double d2 = dx * dx + dz * dz;
                    int idx = (tz - rz0) * w + (tx - rx0);
                    if (d2 < best[idx] && d2 <= reach2) {
                        best[idx] = d2;
                        // An den Enden läuft das Längsprofil über eine Segmentlänge weiter (kein Knick zur Endkappe).
                        double along = i == 0 ? Math.max(-1.0, Math.min(1.0, raw))
                                : i == x.length - 2 ? Math.max(0.0, Math.min(2.0, raw)) : t;
                        station[idx] = i + along;
                    }
                }
            }
        }
        double range = terrain.heightRange();
        double quantum = range / 65535.0;
        int changed = 0;
        int unclosed = 0;
        for (int tz = rz0; tz <= rz1; tz++) {
            for (int tx = rx0; tx <= rx1; tx++) {
                int idx = (tz - rz0) * w + (tx - rx0);
                if (best[idx] == Double.POSITIVE_INFINITY) {
                    continue;
                }
                double d = Math.sqrt(best[idx]);
                int i = Math.max(0, Math.min(x.length - 2, (int) Math.floor(station[idx])));
                double t = station[idx] - i;
                double road = profile[i] + (profile[i + 1] - profile[i]) * t;
                double ground = terrain.heightMeters(tx, tz);
                double e = d - flat;
                double carved;
                if (e <= 0.0) {
                    carved = road;
                } else if (ground >= road) {
                    carved = Math.min(ground, road + e * config.batter());
                } else {
                    carved = Math.max(ground, road - e * config.batter());
                }
                if (e > config.maxEmbankment() - 1.5 * sp && Math.abs(carved - ground) > 1.5 * quantum) {
                    unclosed++;
                }
                int value = (int) Math.round(Math.max(0.0, Math.min(range, carved)) / quantum);
                if (value != terrain.height16(tx, tz)) {
                    terrain.setHeight16(tx, tz, value);
                    changed++;
                }
                if (splat != null) {
                    paint(splat, (tz * tw + tx) * 4, d, config);
                }
            }
        }
        return new Report(changed, unclosed, rx0, rz0, w, h);
    }

    /** Mischt die Straßen- und Spurschicht in einen RGBA8-Texel ein; die Summe der Kanäle bleibt erhalten. */
    private static void paint(byte[] splat, int offset, double d, Config config) {
        double e = d - config.halfWidth();
        double road = e <= 0.0 ? 1.0 : 1.0 - smoothstep(e / config.splatFade());
        if (road > 0.0) {
            mix(splat, offset, config.roadLayer(), road);
        }
        if (config.rutLayer() >= 0 && e <= 0.0) {
            double rut = 1.0 - Math.abs(d - config.rutOffset()) / (config.rutWidth() * 0.5);
            if (rut > 0.0) {
                mix(splat, offset, config.rutLayer(), smoothstep(rut));
            }
        }
    }

    private static void mix(byte[] splat, int offset, int layer, double weight) {
        for (int c = 0; c < 4; c++) {
            int old = splat[offset + c] & 0xFF;
            double target = c == layer ? 255.0 : 0.0;
            splat[offset + c] = (byte) Math.round(old + (target - old) * weight);
        }
    }

    private static double smoothstep(double t) {
        double c = Math.max(0.0, Math.min(1.0, t));
        return c * c * (3.0 - 2.0 * c);
    }

    private static Mesh extrude(double[] x, double[] z, double[] tx, double[] tz, double[] y, Config config) {
        int rows = x.length;
        int cols = config.lateralSegments() + 1;
        float[] pos = new float[rows * cols * 3];
        float[] uv = new float[rows * cols * 2];
        double v = 0.0;
        for (int i = 0; i < rows; i++) {
            if (i > 0) {
                v += Math.sqrt(sq(x[i] - x[i - 1]) + sq(y[i] - y[i - 1]) + sq(z[i] - z[i - 1]));
            }
            double rx = tz[i];
            double rz = -tx[i];
            for (int j = 0; j < cols; j++) {
                double side = -config.halfWidth() + 2.0 * config.halfWidth() * j / config.lateralSegments();
                int o = i * cols + j;
                pos[3 * o] = (float) (x[i] + rx * side);
                pos[3 * o + 1] = (float) (y[i] + config.surfaceLift());
                pos[3 * o + 2] = (float) (z[i] + rz * side);
                uv[2 * o] = (float) j / config.lateralSegments();
                uv[2 * o + 1] = (float) (v / config.tileLength());
            }
        }
        int[] idx = new int[(rows - 1) * (cols - 1) * 6];
        int k = 0;
        for (int i = 0; i < rows - 1; i++) {
            for (int j = 0; j < cols - 1; j++) {
                int a = i * cols + j;
                int b = a + 1;
                int c = a + cols;
                int d = c + 1;
                idx[k++] = a;
                idx[k++] = c;
                idx[k++] = b;
                idx[k++] = b;
                idx[k++] = c;
                idx[k++] = d;
            }
        }
        return new Mesh(pos, normals(pos, idx), uv, idx, rows, cols);
    }

    private static float[] normals(float[] pos, int[] idx) {
        float[] n = new float[pos.length];
        for (int t = 0; t < idx.length; t += 3) {
            int a = 3 * idx[t];
            int b = 3 * idx[t + 1];
            int c = 3 * idx[t + 2];
            double e1x = pos[b] - pos[a];
            double e1y = pos[b + 1] - pos[a + 1];
            double e1z = pos[b + 2] - pos[a + 2];
            double e2x = pos[c] - pos[a];
            double e2y = pos[c + 1] - pos[a + 1];
            double e2z = pos[c + 2] - pos[a + 2];
            float fx = (float) (e1y * e2z - e1z * e2y);
            float fy = (float) (e1z * e2x - e1x * e2z);
            float fz = (float) (e1x * e2y - e1y * e2x);
            for (int vtx : new int[] {a, b, c}) {
                n[vtx] += fx;
                n[vtx + 1] += fy;
                n[vtx + 2] += fz;
            }
        }
        for (int i = 0; i < n.length; i += 3) {
            double len = Math.sqrt((double) n[i] * n[i] + (double) n[i + 1] * n[i + 1] + (double) n[i + 2] * n[i + 2]);
            if (len > 0.0) {
                n[i] /= (float) len;
                n[i + 1] /= (float) len;
                n[i + 2] /= (float) len;
            }
        }
        return n;
    }

    private static double sq(double v) {
        return v * v;
    }
}
