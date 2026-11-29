package de.swfdtf.graphics;

/**
 * Interne Float-Hilfsroutinen für Quaternionen und 4×4-Matrizen der 3D-Animation ({@code #4822}–{@code #4827}).
 *
 * <p>Quaternionen liegen als {@code (x, y, z, w)} vor, Matrizen spaltenweise ({@code m[col * 4 + row]}).
 * Alle Methoden schreiben in übergebene Arrays und allokieren nicht.</p>
 */
final class PoseMath {

    private PoseMath() {
    }

    /**
     * Schreibt die TRS-Matrix {@code T · R · S} spaltenweise in {@code out[o..o+15]}.
     */
    static void composeTrs(float tx, float ty, float tz, float qx, float qy, float qz, float qw,
                           float sx, float sy, float sz, float[] out, int o) {
        float xx = qx * qx;
        float yy = qy * qy;
        float zz = qz * qz;
        float xy = qx * qy;
        float xz = qx * qz;
        float yz = qy * qz;
        float wx = qw * qx;
        float wy = qw * qy;
        float wz = qw * qz;
        out[o] = (1f - 2f * (yy + zz)) * sx;
        out[o + 1] = 2f * (xy + wz) * sx;
        out[o + 2] = 2f * (xz - wy) * sx;
        out[o + 3] = 0f;
        out[o + 4] = 2f * (xy - wz) * sy;
        out[o + 5] = (1f - 2f * (xx + zz)) * sy;
        out[o + 6] = 2f * (yz + wx) * sy;
        out[o + 7] = 0f;
        out[o + 8] = 2f * (xz + wy) * sz;
        out[o + 9] = 2f * (yz - wx) * sz;
        out[o + 10] = (1f - 2f * (xx + yy)) * sz;
        out[o + 11] = 0f;
        out[o + 12] = tx;
        out[o + 13] = ty;
        out[o + 14] = tz;
        out[o + 15] = 1f;
    }

    /**
     * Multipliziert {@code a · b} (beide spaltenweise) nach {@code out[oo..]}; {@code out} darf nicht mit den
     * Eingabebereichen überlappen.
     */
    static void mul(float[] a, int ao, float[] b, int bo, float[] out, int oo) {
        for (int c = 0; c < 4; c++) {
            float b0 = b[bo + c * 4];
            float b1 = b[bo + c * 4 + 1];
            float b2 = b[bo + c * 4 + 2];
            float b3 = b[bo + c * 4 + 3];
            for (int r = 0; r < 4; r++) {
                out[oo + c * 4 + r] = a[ao + r] * b0 + a[ao + 4 + r] * b1 + a[ao + 8 + r] * b2
                        + a[ao + 12 + r] * b3;
            }
        }
    }

    /**
     * Invertiert eine affine Matrix (obere 3×3 beliebig invertierbar, letzte Zeile {@code 0 0 0 1}).
     */
    static void invertAffine(float[] m, int mo, float[] out, int oo) {
        float a00 = m[mo];
        float a10 = m[mo + 1];
        float a20 = m[mo + 2];
        float a01 = m[mo + 4];
        float a11 = m[mo + 5];
        float a21 = m[mo + 6];
        float a02 = m[mo + 8];
        float a12 = m[mo + 9];
        float a22 = m[mo + 10];
        float c00 = a11 * a22 - a12 * a21;
        float c01 = a02 * a21 - a01 * a22;
        float c02 = a01 * a12 - a02 * a11;
        float det = a00 * c00 + a10 * c01 + a20 * c02;
        float inv = 1f / det;
        float i00 = c00 * inv;
        float i01 = c01 * inv;
        float i02 = c02 * inv;
        float i10 = (a12 * a20 - a10 * a22) * inv;
        float i11 = (a00 * a22 - a02 * a20) * inv;
        float i12 = (a02 * a10 - a00 * a12) * inv;
        float i20 = (a10 * a21 - a11 * a20) * inv;
        float i21 = (a01 * a20 - a00 * a21) * inv;
        float i22 = (a00 * a11 - a01 * a10) * inv;
        float tx = m[mo + 12];
        float ty = m[mo + 13];
        float tz = m[mo + 14];
        out[oo] = i00;
        out[oo + 1] = i10;
        out[oo + 2] = i20;
        out[oo + 3] = 0f;
        out[oo + 4] = i01;
        out[oo + 5] = i11;
        out[oo + 6] = i21;
        out[oo + 7] = 0f;
        out[oo + 8] = i02;
        out[oo + 9] = i12;
        out[oo + 10] = i22;
        out[oo + 11] = 0f;
        out[oo + 12] = -(i00 * tx + i01 * ty + i02 * tz);
        out[oo + 13] = -(i10 * tx + i11 * ty + i12 * tz);
        out[oo + 14] = -(i20 * tx + i21 * ty + i22 * tz);
        out[oo + 15] = 1f;
    }

    /**
     * Quaternion-Produkt {@code a · b} nach {@code out[oo..oo+3]}.
     */
    static void quatMul(float ax, float ay, float az, float aw, float bx, float by, float bz, float bw,
                        float[] out, int oo) {
        out[oo] = aw * bx + ax * bw + ay * bz - az * by;
        out[oo + 1] = aw * by - ax * bz + ay * bw + az * bx;
        out[oo + 2] = aw * bz + ax * by - ay * bx + az * bw;
        out[oo + 3] = aw * bw - ax * bx - ay * by - az * bz;
    }

    /**
     * Rotiert den Vektor {@code (vx, vy, vz)} mit dem Einheitsquaternion {@code q} nach {@code out[oo..oo+2]}.
     */
    static void rotate(float qx, float qy, float qz, float qw, float vx, float vy, float vz, float[] out, int oo) {
        float tx = 2f * (qy * vz - qz * vy);
        float ty = 2f * (qz * vx - qx * vz);
        float tz = 2f * (qx * vy - qy * vx);
        out[oo] = vx + qw * tx + (qy * tz - qz * ty);
        out[oo + 1] = vy + qw * ty + (qz * tx - qx * tz);
        out[oo + 2] = vz + qw * tz + (qx * ty - qy * tx);
    }

    /**
     * Liefert {@code 1/√len2}; nahe 1 (benachbarte Frames, |1 − len2| &lt; 10⁻³) per Newton-Schritt ab 1 mit
     * Fehler &lt; 4·10⁻⁷, sonst exakt.
     */
    static float invLength(float len2) {
        if (len2 > 0.999f && len2 < 1.001f) {
            return 1.5f - 0.5f * len2;
        }
        return len2 > 1e-30f ? 1f / (float) Math.sqrt(len2) : 0f;
    }

    /**
     * Normalisiert das Quaternion in {@code q[o..o+3]}; Nullquaternionen werden zur Identität.
     */
    static void normalize(float[] q, int o) {
        float len2 = q[o] * q[o] + q[o + 1] * q[o + 1] + q[o + 2] * q[o + 2] + q[o + 3] * q[o + 3];
        if (len2 < 1e-20f) {
            q[o] = 0f;
            q[o + 1] = 0f;
            q[o + 2] = 0f;
            q[o + 3] = 1f;
            return;
        }
        float inv = (float) (1.0 / Math.sqrt(len2));
        q[o] *= inv;
        q[o + 1] *= inv;
        q[o + 2] *= inv;
        q[o + 3] *= inv;
    }
}
