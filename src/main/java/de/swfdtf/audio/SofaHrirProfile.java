package de.swfdtf.audio;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Binaurales HRTF-Profil aus einer SOFA-Datei ({@code #2050}), Konvention {@code SimpleFreeFieldHRIR}.
 *
 * <p>Gelesen werden der NetCDF-Classic-Container (CDF-1/CDF-2, siehe {@link NetcdfClassicReader}) und – wie die
 * gängigen Veröffentlichungen (MIT KEMAR, SADIE II) – NetCDF-4/HDF5-Container über jHDF ({@link Hdf5SofaReader}).
 * Gelesen werden {@code SourcePosition} (sphärisch in Grad
 * oder kartesisch in Metern), {@code Data.IR} {@code [M, 2, N]}, {@code Data.SamplingRate} und optional
 * {@code Data.Delay}.</p>
 *
 * <p>Interpolation: Je Ohr wird die Laufzeit als tieffrequente Gruppenlaufzeit (200 bis 1600 Hz) bestimmt. Aus den
 * acht nächstgelegenen Messpunkten wird das kleinste umschließende sphärische Dreieck gewählt (baryzentrische
 * Gewichte; Rückfall: inverser quadratischer Abstand über vier Punkte). Die Impulsantworten werden gewichtet
 * gemittelt, nachdem jede per gefenstertem Sinc auf die gemeinsame, gewichtete Laufzeit verschoben wurde. So bleibt
 * die interaurale Laufzeitdifferenz (ITD) beim Überblenden erhalten und Kammfilter an den Pinna-Kerben werden
 * vermieden. Azimut folgt SOFA (0° vorn, gegen den Uhrzeigersinn, 90° links), Elevation positiv nach oben.</p>
 */
public final class SofaHrirProfile {

    private static final int NEIGHBORS = 4;
    private static final int CANDIDATES = 8;
    private static final int SINC_HALF = 8;

    private final int sampleRate;
    private final int length;
    private final double[] azimuth;
    private final double[] elevation;
    private final double[][] unit;
    private final float[][][] ir;
    private final double[][] onset;

    private SofaHrirProfile(int sampleRate, int length, double[] azimuth, double[] elevation, float[][][] ir) {
        this.sampleRate = sampleRate;
        this.length = length;
        this.azimuth = azimuth;
        this.elevation = elevation;
        this.ir = ir;
        int m = azimuth.length;
        this.unit = new double[m][];
        this.onset = new double[m][2];
        for (int i = 0; i < m; i++) {
            unit[i] = unitVector(azimuth[i], elevation[i]);
            onset[i][0] = onsetOf(ir[i][0], sampleRate);
            onset[i][1] = onsetOf(ir[i][1], sampleRate);
        }
    }

    /**
     * Lädt eine SOFA-Datei (NetCDF Classic oder NetCDF-4/HDF5).
     *
     * @param file Pfad
     * @return Profil
     * @throws IOException bei Lese-, Format- oder Konventionsfehlern
     */
    public static SofaHrirProfile load(Path file) throws IOException {
        byte[] magic = new byte[4];
        try (java.io.InputStream in = Files.newInputStream(file)) {
            int read = in.readNBytes(magic, 0, 4);
            if (read == 4 && isHdf5(magic)) {
                return readHdf5(file);
            }
        }
        return parse(Files.readAllBytes(file));
    }

    private static SofaHrirProfile readHdf5(Path file) throws IOException {
        try (SofaSource source = Hdf5SofaReader.open(file)) {
            return fromSource(source);
        } catch (RuntimeException e) {
            throw new IOException("HDF5-Datei beschädigt oder nicht lesbar: " + e.getMessage(), e);
        }
    }

    private static boolean isHdf5(byte[] data) {
        return data.length >= 4 && (data[0] & 0xFF) == 0x89 && data[1] == 'H' && data[2] == 'D' && data[3] == 'F';
    }

    /**
     * Parst eine SOFA-Datei (NetCDF Classic oder NetCDF-4/HDF5).
     *
     * @param bytes Dateiinhalt
     * @return Profil
     * @throws IOException bei Format- oder Konventionsfehlern
     */
    public static SofaHrirProfile parse(byte[] bytes) throws IOException {
        if (isHdf5(bytes)) {
            // jHDF liest nur Dateien: Zwischendatei, nach dem Lesen (und Schließen) wieder löschen.
            Path temp = Files.createTempFile("kagayaki-sofa", ".h5");
            try {
                Files.write(temp, bytes);
                return readHdf5(temp);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
        return fromSource(NetcdfClassicReader.parse(bytes));
    }

    private static SofaHrirProfile fromSource(SofaSource nc) throws IOException {
        String conv = nc.globalString("SOFAConventions");
        if (conv == null || !conv.startsWith("SimpleFreeFieldHRIR")) {
            throw new IOException("SOFA-Konvention nicht unterstützt: " + conv);
        }
        int[] irShape = nc.shape("Data.IR");
        int[] posShape = nc.shape("SourcePosition");
        if (irShape == null || posShape == null || irShape.length != 3 || irShape[1] != 2
                || posShape.length != 2 || posShape[1] != 3 || posShape[0] != irShape[0]) {
            throw new IOException("Data.IR [M,2,N] und SourcePosition [M,3] erwartet");
        }
        int m = irShape[0];
        int n = irShape[2];
        double[] fs = nc.readDoubles("Data.SamplingRate");
        double[] pos = nc.readDoubles("SourcePosition");
        double[] raw = nc.readDoubles("Data.IR");
        double[] delay = nc.shape("Data.Delay") != null ? nc.readDoubles("Data.Delay") : new double[2];
        boolean cartesian = "cartesian".equals(nc.variableAttribute("SourcePosition", "Type"));
        double[] az = new double[m];
        double[] el = new double[m];
        for (int i = 0; i < m; i++) {
            double a = pos[3 * i];
            double b = pos[3 * i + 1];
            double c = pos[3 * i + 2];
            if (cartesian) {
                az[i] = Math.toDegrees(Math.atan2(b, a));
                el[i] = Math.toDegrees(Math.atan2(c, Math.hypot(a, b)));
            } else {
                az[i] = a;
                el[i] = b;
            }
            az[i] = ((az[i] % 360.0) + 360.0) % 360.0;
        }
        double maxDelay = 0;
        for (double d : delay) {
            maxDelay = Math.max(maxDelay, d);
        }
        int outLen = n + (int) Math.ceil(maxDelay);
        float[][][] ir = new float[m][2][outLen];
        for (int i = 0; i < m; i++) {
            for (int ear = 0; ear < 2; ear++) {
                float[] src = new float[n];
                for (int k = 0; k < n; k++) {
                    src[k] = (float) raw[(i * 2 + ear) * n + k];
                }
                double d = delay.length == 2 ? delay[ear] : delay.length == 2 * m ? delay[2 * i + ear] : 0.0;
                shift(src, d, ir[i][ear]);
            }
        }
        return new SofaHrirProfile((int) Math.round(fs[0]), outLen, az, el, ir);
    }

    /**
     * Abtastrate der Impulsantworten.
     *
     * @return Rate in Hz
     */
    public int sampleRate() {
        return sampleRate;
    }

    /**
     * Länge einer Impulsantwort.
     *
     * @return Samples
     */
    public int length() {
        return length;
    }

    /**
     * Anzahl der Messpunkte.
     *
     * @return Anzahl
     */
    public int measurementCount() {
        return azimuth.length;
    }

    /**
     * Azimut eines Messpunkts.
     *
     * @param index Index
     * @return Grad in [0, 360)
     */
    public double azimuthDegrees(int index) {
        return azimuth[index];
    }

    /**
     * Elevation eines Messpunkts.
     *
     * @param index Index
     * @return Grad
     */
    public double elevationDegrees(int index) {
        return elevation[index];
    }

    /**
     * Interpolierte Impulsantworten für eine Richtung.
     *
     * @param azimuthDeg   Azimut in Grad (0 vorn, 90 links)
     * @param elevationDeg Elevation in Grad (positiv oben)
     * @return {@code [2][length]} (links, rechts); an Messpunkten exakt die gespeicherten Daten
     */
    public float[][] hrir(double azimuthDeg, double elevationDeg) {
        int[] idx = new int[NEIGHBORS];
        double[] w = new double[NEIGHBORS];
        int count = neighbors(azimuthDeg, elevationDeg, idx, w);
        float[][] out = new float[2][length];
        for (int ear = 0; ear < 2; ear++) {
            if (count == 1) {
                System.arraycopy(ir[idx[0]][ear], 0, out[ear], 0, length);
                continue;
            }
            double target = 0;
            for (int j = 0; j < count; j++) {
                target += w[j] * onset[idx[j]][ear];
            }
            float[] tmp = new float[length];
            for (int j = 0; j < count; j++) {
                shift(ir[idx[j]][ear], target - onset[idx[j]][ear], tmp);
                for (int k = 0; k < length; k++) {
                    out[ear][k] += (float) (w[j] * tmp[k]);
                }
            }
        }
        return out;
    }

    /**
     * Interaurale Laufzeitdifferenz einer Richtung ({@code Laufzeit rechts − Laufzeit links}); positiv, wenn die Quelle
     * links liegt.
     *
     * @param azimuthDeg   Azimut in Grad
     * @param elevationDeg Elevation in Grad
     * @return ITD in Sekunden
     */
    public double itdSeconds(double azimuthDeg, double elevationDeg) {
        int[] idx = new int[NEIGHBORS];
        double[] w = new double[NEIGHBORS];
        int count = neighbors(azimuthDeg, elevationDeg, idx, w);
        double itd = 0;
        for (int j = 0; j < count; j++) {
            itd += w[j] * (onset[idx[j]][1] - onset[idx[j]][0]);
        }
        return itd / sampleRate;
    }

    private int neighbors(double azDeg, double elDeg, int[] idx, double[] w) {
        double[] q = unitVector(azDeg, elDeg);
        int[] near = new int[CANDIDATES];
        double[] dist = new double[CANDIDATES];
        Arrays.fill(dist, Double.MAX_VALUE);
        Arrays.fill(near, -1);
        for (int i = 0; i < unit.length; i++) {
            double dot = unit[i][0] * q[0] + unit[i][1] * q[1] + unit[i][2] * q[2];
            double d = Math.acos(Math.max(-1.0, Math.min(1.0, dot)));
            for (int s = 0; s < CANDIDATES; s++) {
                if (d < dist[s]) {
                    for (int t = CANDIDATES - 1; t > s; t--) {
                        dist[t] = dist[t - 1];
                        near[t] = near[t - 1];
                    }
                    dist[s] = d;
                    near[s] = i;
                    break;
                }
            }
        }
        if (dist[0] < 1e-6) {
            idx[0] = near[0];
            w[0] = 1.0;
            return 1;
        }
        int count = 0;
        for (int s = 0; s < CANDIDATES && near[s] >= 0; s++) {
            count++;
        }
        // Sphärische Dreiecks-Interpolation: kleinstes umschließendes Dreieck der nächsten Messpunkte.
        double bestSpread = Double.MAX_VALUE;
        int[] bestTri = null;
        double[] bestG = null;
        for (int a = 0; a < count; a++) {
            for (int b = a + 1; b < count; b++) {
                for (int c = b + 1; c < count; c++) {
                    double[] g = barycentric(unit[near[a]], unit[near[b]], unit[near[c]], q);
                    if (g != null && g[0] >= -1e-9 && g[1] >= -1e-9 && g[2] >= -1e-9) {
                        double spread = dist[a] + dist[b] + dist[c];
                        if (spread < bestSpread) {
                            bestSpread = spread;
                            bestTri = new int[] {near[a], near[b], near[c]};
                            bestG = g;
                        }
                    }
                }
            }
        }
        if (bestTri != null) {
            double sum = bestG[0] + bestG[1] + bestG[2];
            for (int k = 0; k < 3; k++) {
                idx[k] = bestTri[k];
                w[k] = Math.max(0.0, bestG[k]) / sum;
            }
            return 3;
        }
        // Rückfall: inverser quadratischer Abstand über die vier nächsten Punkte.
        int n = Math.min(NEIGHBORS, count);
        double sum = 0;
        for (int s = 0; s < n; s++) {
            idx[s] = near[s];
            w[s] = 1.0 / (dist[s] * dist[s]);
            sum += w[s];
        }
        for (int s = 0; s < n; s++) {
            w[s] /= sum;
        }
        return n;
    }

    /** Löst {@code q = g0 a + g1 b + g2 c} (Cramersche Regel); {@code null} bei entartetem Dreieck. */
    private static double[] barycentric(double[] a, double[] b, double[] c, double[] q) {
        double det = det3(a, b, c);
        if (Math.abs(det) < 1e-9) {
            return null;
        }
        return new double[] {det3(q, b, c) / det, det3(a, q, c) / det, det3(a, b, q) / det};
    }

    private static double det3(double[] a, double[] b, double[] c) {
        return a[0] * (b[1] * c[2] - b[2] * c[1]) - a[1] * (b[0] * c[2] - b[2] * c[0])
                + a[2] * (b[0] * c[1] - b[1] * c[0]);
    }

    private static double[] unitVector(double azDeg, double elDeg) {
        double az = Math.toRadians(azDeg);
        double el = Math.toRadians(elDeg);
        return new double[] {Math.cos(el) * Math.cos(az), Math.cos(el) * Math.sin(az), Math.sin(el)};
    }

    /**
     * Laufzeit einer Impulsantwort als tieffrequente Gruppenlaufzeit (200 bis 1600 Hz, Phasensteigung zwischen
     * 100-Hz-Stützstellen, betragsgewichtet). Liefert Sub-Sample-Genauigkeit unabhängig vom Verstärkungsfaktor.
     */
    static double onsetOf(float[] h, int sampleRate) {
        int count = 15;
        double[] re = new double[count];
        double[] im = new double[count];
        for (int i = 0; i < count; i++) {
            double w = 2.0 * Math.PI * (200.0 + 100.0 * i) / sampleRate;
            for (int n = 0; n < h.length; n++) {
                re[i] += h[n] * Math.cos(w * n);
                im[i] -= h[n] * Math.sin(w * n);
            }
        }
        double dw = 2.0 * Math.PI * 100.0 / sampleRate;
        double sum = 0;
        double weight = 0;
        for (int i = 0; i + 1 < count; i++) {
            double dr = re[i + 1] * re[i] + im[i + 1] * im[i];
            double di = im[i + 1] * re[i] - re[i + 1] * im[i];
            double mag = Math.hypot(dr, di);
            sum += mag * (-Math.atan2(di, dr) / dw);
            weight += mag;
        }
        return weight == 0.0 ? 0.0 : sum / weight;
    }

    /** {@code dst[n] = src(n - shift)} mit Blackman-gefenstertem Sinc für Bruchteile; ganzzahlig exakt. */
    static void shift(float[] src, double shift, float[] dst) {
        Arrays.fill(dst, 0f);
        for (int n = 0; n < dst.length; n++) {
            double t = n - shift;
            int i0 = (int) Math.floor(t);
            double f = t - i0;
            if (f < 1e-9) {
                dst[n] = i0 >= 0 && i0 < src.length ? src[i0] : 0f;
                continue;
            }
            double acc = 0;
            for (int k = -SINC_HALF + 1; k <= SINC_HALF; k++) {
                int idx = i0 + k;
                if (idx < 0 || idx >= src.length) {
                    continue;
                }
                double x = f - k;
                double u = x / SINC_HALF;
                double arg = Math.PI * x;
                double w = 0.42 + 0.5 * Math.cos(Math.PI * u) + 0.08 * Math.cos(2.0 * Math.PI * u);
                acc += src[idx] * Math.sin(arg) / arg * w;
            }
            dst[n] = (float) acc;
        }
    }
}
