package de.swfdtf.audio;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * Schreibt eine {@code SimpleFreeFieldHRIR}-SOFA-Datei im NetCDF-Classic-Format (CDF-1/CDF-2) für Tests und stellt
 * ein analytisches Kopf-/Pinna-Modell bereit (Woodworth-ITD, Kopfschatten-ILD, elevationsabhängige Pinna-Kerbe).
 */
final class SofaTestFile {

    static final int FS = 48_000;
    static final int N = 256;
    private static final double HEAD_RADIUS = 0.0875;
    private static final double SPEED_OF_SOUND = 343.0;
    private static final double BASE_DELAY = 40.0;
    private static final double NOTCH_Q = 4.0;

    private SofaTestFile() {
    }

    /** Interaurale Laufzeitdifferenz (rechts minus links) in Samples nach Woodworth. */
    static double modelItdSamples(double azDeg, double elDeg) {
        double beta = Math.asin(Math.sin(Math.toRadians(azDeg)) * Math.cos(Math.toRadians(elDeg)));
        return FS * HEAD_RADIUS / SPEED_OF_SOUND * (beta + Math.sin(beta));
    }

    /** Mittenfrequenz der Pinna-Kerbe in Hz. */
    static double modelNotchHz(double elDeg) {
        return 7000.0 + 40.0 * elDeg;
    }

    /** Modell-HRIR eines Ohrs, per inverser DFT (exakte Bruchteilverzögerung, unabhängig vom Loader). */
    static double[] modelHrir(double azDeg, double elDeg, int ear) {
        double itd = modelItdSamples(azDeg, elDeg);
        double delay = BASE_DELAY + (ear == 0 ? Math.max(0.0, -itd) : Math.max(0.0, itd));
        double beta = Math.asin(Math.sin(Math.toRadians(azDeg)) * Math.cos(Math.toRadians(elDeg)));
        boolean far = ear == 0 ? beta < 0 : beta > 0;
        double gain = far ? 1.0 - 0.3 * Math.abs(Math.sin(beta)) : 1.0;
        double w0 = 2.0 * Math.PI * modelNotchHz(elDeg) / FS;
        double alpha = Math.sin(w0) / (2.0 * NOTCH_Q);
        double b0 = 1.0;
        double b1 = -2.0 * Math.cos(w0);
        double b2 = 1.0;
        double a0 = 1.0 + alpha;
        double a1 = -2.0 * Math.cos(w0);
        double a2 = 1.0 - alpha;
        double[] h = new double[N];
        for (int k = 0; k <= N / 2; k++) {
            double w = 2.0 * Math.PI * k / N;
            double cr = Math.cos(w);
            double ci = -Math.sin(w);
            double c2r = Math.cos(2 * w);
            double c2i = -Math.sin(2 * w);
            double nr = b0 + b1 * cr + b2 * c2r;
            double ni = b1 * ci + b2 * c2i;
            double dr = a0 + a1 * cr + a2 * c2r;
            double di = a1 * ci + a2 * c2i;
            double den = dr * dr + di * di;
            double hr = (nr * dr + ni * di) / den;
            double hi = (ni * dr - nr * di) / den;
            double pr = Math.cos(-w * delay);
            double pi = Math.sin(-w * delay);
            double re = gain * (hr * pr - hi * pi);
            double im = gain * (hr * pi + hi * pr);
            double scale = (k == 0 || k == N / 2) ? 1.0 : 2.0;
            for (int n = 0; n < N; n++) {
                h[n] += scale * (re * Math.cos(w * n) - im * Math.sin(w * n)) / N;
            }
        }
        return h;
    }

    /** Baut die Datei auf dem Modellraster. */
    static byte[] modelFile(int version, double azStep, double elMin, double elMax, double elStep,
                            boolean cartesian, double delay) {
        java.util.List<double[]> pts = new java.util.ArrayList<>();
        for (double el = elMin; el <= elMax + 1e-9; el += elStep) {
            for (double az = 0; az < 360.0 - 1e-9; az += azStep) {
                pts.add(new double[] {az, el});
            }
        }
        int m = pts.size();
        double[] pos = new double[m * 3];
        double[] ir = new double[m * 2 * N];
        for (int i = 0; i < m; i++) {
            double az = pts.get(i)[0];
            double el = pts.get(i)[1];
            if (cartesian) {
                pos[3 * i] = Math.cos(Math.toRadians(el)) * Math.cos(Math.toRadians(az));
                pos[3 * i + 1] = Math.cos(Math.toRadians(el)) * Math.sin(Math.toRadians(az));
                pos[3 * i + 2] = Math.sin(Math.toRadians(el));
            } else {
                pos[3 * i] = az;
                pos[3 * i + 1] = el;
                pos[3 * i + 2] = 1.0;
            }
            for (int ear = 0; ear < 2; ear++) {
                System.arraycopy(modelHrir(az, el, ear), 0, ir, (i * 2 + ear) * N, N);
            }
        }
        return write(version, m, pos, ir, delay, cartesian ? "cartesian" : "spherical", "SimpleFreeFieldHRIR");
    }

    static byte[] write(int version, int m, double[] pos, double[] ir, double delay, String type, String conv) {
        int[] dims = {m, 2, 1, N, 1, 3};
        String[] dimNames = {"M", "R", "E", "N", "I", "C"};
        String[] varNames = {"ListenerPosition", "SourcePosition", "Data.SamplingRate", "Data.Delay", "Data.IR"};
        int[][] varDims = {{4, 5}, {0, 5}, {4}, {4, 1}, {0, 1, 3}};
        double[][] varData = {{0, 0, 0}, pos, {FS}, {delay, delay}, ir};
        long[] begins = new long[varNames.length];
        byte[] header = header(version, dims, dimNames, varNames, varDims, varData, begins, type, conv);
        long off = header.length;
        for (int i = 0; i < varNames.length; i++) {
            begins[i] = off;
            off += 8L * varData[i].length;
        }
        header = header(version, dims, dimNames, varNames, varDims, varData, begins, type, conv);
        ByteBuffer out = ByteBuffer.allocate((int) off);
        out.put(header);
        for (double[] d : varData) {
            for (double v : d) {
                out.putDouble(v);
            }
        }
        return out.array();
    }

    private static void name(ByteArrayOutputStream o, String s) {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        putInt(o, b.length);
        o.writeBytes(b);
        pad(o, b.length);
    }

    private static void pad(ByteArrayOutputStream o, int n) {
        for (int i = 0; i < (4 - n % 4) % 4; i++) {
            o.write(0);
        }
    }

    private static void putInt(ByteArrayOutputStream o, int v) {
        o.writeBytes(ByteBuffer.allocate(4).putInt(v).array());
    }

    private static void charAttr(ByteArrayOutputStream o, String key, String value) {
        name(o, key);
        putInt(o, 2);
        byte[] b = value.getBytes(StandardCharsets.UTF_8);
        putInt(o, b.length);
        o.writeBytes(b);
        pad(o, b.length);
    }

    private static byte[] header(int version, int[] dims, String[] dimNames, String[] varNames, int[][] varDims,
                                 double[][] varData, long[] begins, String type, String conv) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.writeBytes(new byte[] {'C', 'D', 'F', (byte) version});
        putInt(o, 0);
        putInt(o, 0x0A);
        putInt(o, dims.length);
        for (int i = 0; i < dims.length; i++) {
            name(o, dimNames[i]);
            putInt(o, dims[i]);
        }
        putInt(o, 0x0C);
        putInt(o, 2);
        charAttr(o, "Conventions", "SOFA");
        charAttr(o, "SOFAConventions", conv);
        putInt(o, 0x0B);
        putInt(o, varNames.length);
        for (int i = 0; i < varNames.length; i++) {
            name(o, varNames[i]);
            putInt(o, varDims[i].length);
            for (int d : varDims[i]) {
                putInt(o, d);
            }
            if (varNames[i].equals("SourcePosition")) {
                putInt(o, 0x0C);
                putInt(o, 1);
                charAttr(o, "Type", type);
            } else {
                putInt(o, 0);
                putInt(o, 0);
            }
            putInt(o, 6);
            putInt(o, (int) (8L * varData[i].length));
            if (version == 2) {
                o.writeBytes(ByteBuffer.allocate(8).putLong(begins[i]).array());
            } else {
                putInt(o, (int) begins[i]);
            }
        }
        return o.toByteArray();
    }
}
