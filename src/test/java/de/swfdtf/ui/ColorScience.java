package de.swfdtf.ui;

/** Testhilfe: LMS-Dichromat-Simulation (Viénot), Machado 2009, CIELAB und CIEDE2000. */
final class ColorScience {

    private static final double[][] LMS = {
        {0.17886, 0.43996, 0.03597}, {0.03380, 0.27515, 0.03621}, {0.00031, 0.00192, 0.01528}};

    private static final double[][][] MACHADO = {
        {{0.152286, 1.052583, -0.204868}, {0.114503, 0.786281, 0.099216}, {-0.003882, -0.048116, 1.051998}},
        {{0.367322, 0.860646, -0.227968}, {0.280085, 0.672501, 0.047413}, {-0.011820, 0.042940, 0.968881}},
        {{1.255528, -0.076749, -0.178779}, {-0.078411, 0.930809, 0.147602}, {0.004733, 0.691367, 0.303900}}};

    private ColorScience() {
    }

    static double[] linear(String hex) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            double c = Integer.parseInt(hex.substring(1 + i * 2, 3 + i * 2), 16) / 255.0;
            out[i] = c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
        }
        return out;
    }

    private static double[] mul(double[][] m, double[] v) {
        double[] out = new double[3];
        for (int r = 0; r < 3; r++) {
            out[r] = m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2];
        }
        return out;
    }

    private static double[][] invert(double[][] m) {
        double[][] c = new double[3][3];
        for (int r = 0; r < 3; r++) {
            for (int k = 0; k < 3; k++) {
                c[k][r] = m[(r + 1) % 3][(k + 1) % 3] * m[(r + 2) % 3][(k + 2) % 3]
                        - m[(r + 1) % 3][(k + 2) % 3] * m[(r + 2) % 3][(k + 1) % 3];
            }
        }
        double det = m[0][0] * c[0][0] + m[0][1] * c[1][0] + m[0][2] * c[2][0];
        for (double[] row : c) {
            for (int k = 0; k < 3; k++) {
                row[k] /= det;
            }
        }
        return c;
    }

    /** Projiziert in LMS entlang der fehlenden Zapfenachse (0=L, 1=M, 2=S). */
    static double[] simulateLms(double[] rgb, int missing) {
        double[] white = mul(LMS, new double[]{1, 1, 1});
        double[] anchor = mul(LMS, missing == 2 ? new double[]{1, 0, 0} : new double[]{0, 0, 1});
        double[] normal = {
            white[1] * anchor[2] - white[2] * anchor[1],
            white[2] * anchor[0] - white[0] * anchor[2],
            white[0] * anchor[1] - white[1] * anchor[0]};
        double[] lms = mul(LMS, rgb);
        int a = (missing + 1) % 3;
        int b = (missing + 2) % 3;
        lms[missing] = -(normal[a] * lms[a] + normal[b] * lms[b]) / normal[missing];
        return mul(invert(LMS), lms);
    }

    static double[] simulateMachado(double[] rgb, int type) {
        return mul(MACHADO[type], rgb);
    }

    static double[] lab(double[] rgb) {
        double r = Math.clamp(rgb[0], 0, 1);
        double g = Math.clamp(rgb[1], 0, 1);
        double b = Math.clamp(rgb[2], 0, 1);
        double fx = f((0.4124564 * r + 0.3575761 * g + 0.1804375 * b) / 0.95047);
        double fy = f(0.2126729 * r + 0.7151522 * g + 0.0721750 * b);
        double fz = f((0.0193339 * r + 0.1191920 * g + 0.9503041 * b) / 1.08883);
        return new double[]{116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)};
    }

    private static double f(double t) {
        return t > 216.0 / 24389 ? Math.cbrt(t) : (24389.0 / 27 * t + 16) / 116;
    }

    static double contrast(String a, String b) {
        double[] x = linear(a);
        double[] y = linear(b);
        double la = 0.2126 * x[0] + 0.7152 * x[1] + 0.0722 * x[2] + 0.05;
        double lb = 0.2126 * y[0] + 0.7152 * y[1] + 0.0722 * y[2] + 0.05;
        return Math.max(la, lb) / Math.min(la, lb);
    }

    static double deltaE2000(double[] p, double[] q) {
        double c1 = Math.hypot(p[1], p[2]);
        double c2 = Math.hypot(q[1], q[2]);
        double cm = (c1 + c2) / 2;
        double g = 0.5 * (1 - Math.sqrt(Math.pow(cm, 7) / (Math.pow(cm, 7) + Math.pow(25, 7))));
        double a1 = (1 + g) * p[1];
        double a2 = (1 + g) * q[1];
        double cp1 = Math.hypot(a1, p[2]);
        double cp2 = Math.hypot(a2, q[2]);
        double h1 = (Math.toDegrees(Math.atan2(p[2], a1)) + 360) % 360;
        double h2 = (Math.toDegrees(Math.atan2(q[2], a2)) + 360) % 360;
        double dh = h2 - h1;
        if (cp1 * cp2 == 0) {
            dh = 0;
        } else if (dh > 180) {
            dh -= 360;
        } else if (dh < -180) {
            dh += 360;
        }
        double bigH = 2 * Math.sqrt(cp1 * cp2) * Math.sin(Math.toRadians(dh / 2));
        double lm = (p[0] + q[0]) / 2;
        double cpm = (cp1 + cp2) / 2;
        double hm = h1 + h2;
        if (cp1 * cp2 != 0) {
            hm = Math.abs(h1 - h2) <= 180 ? hm / 2 : (hm < 360 ? (hm + 360) / 2 : (hm - 360) / 2);
        }
        double t = 1 - 0.17 * cos(hm - 30) + 0.24 * cos(2 * hm) + 0.32 * cos(3 * hm + 6) - 0.2 * cos(4 * hm - 63);
        double rotation = 30 * Math.exp(-Math.pow((hm - 275) / 25, 2));
        double rc = 2 * Math.sqrt(Math.pow(cpm, 7) / (Math.pow(cpm, 7) + Math.pow(25, 7)));
        double sl = 1 + 0.015 * Math.pow(lm - 50, 2) / Math.sqrt(20 + Math.pow(lm - 50, 2));
        double sc = 1 + 0.045 * cpm;
        double sh = 1 + 0.015 * cpm * t;
        double rt = -Math.sin(Math.toRadians(2 * rotation)) * rc;
        double dl = (q[0] - p[0]) / sl;
        double dc = (cp2 - cp1) / sc;
        double dhh = bigH / sh;
        return Math.sqrt(dl * dl + dc * dc + dhh * dhh + rt * dc * dhh);
    }

    private static double cos(double degrees) {
        return Math.cos(Math.toRadians(degrees));
    }
}
