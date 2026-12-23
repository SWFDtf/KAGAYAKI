package de.swfdtf.platform;

/**
 * Reine Java-Hochskalierung eines ARGB-Bildes per Bilineare Interpolation ({@code #5618}). Dient als CPU-Referenz; eine
 * NPU-Auslagerung und die 20-ms-Grenze auf einer Test-NPU sind damit nicht belegt.
 */
public final class CpuBilinearUpscaler {

    private CpuBilinearUpscaler() {
    }

    /**
     * Skaliert ein Bild auf die Zielgröße. Pixel liegen als packed ARGB vor, Zeile für Zeile.
     *
     * @param src       Quellpixel
     * @param srcWidth  Quellbreite
     * @param srcHeight Quellhöhe
     * @param dstWidth  Zielbreite
     * @param dstHeight Zielhöhe
     * @return Zielpixel
     * @throws IllegalArgumentException bei nicht positiven Maßen oder falscher Pixelzahl
     */
    public static int[] upscale(int[] src, int srcWidth, int srcHeight, int dstWidth, int dstHeight) {
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            throw new IllegalArgumentException("Maße müssen positiv sein");
        }
        if (src.length != srcWidth * srcHeight) {
            throw new IllegalArgumentException("Pixelzahl passt nicht zu den Quellmaßen");
        }
        int[] dst = new int[dstWidth * dstHeight];
        float scaleX = (float) srcWidth / dstWidth;
        float scaleY = (float) srcHeight / dstHeight;
        for (int y = 0; y < dstHeight; y++) {
            float fy = Math.max(0f, (y + 0.5f) * scaleY - 0.5f);
            int y0 = Math.min((int) fy, srcHeight - 1);
            int y1 = Math.min(y0 + 1, srcHeight - 1);
            float wy = fy - y0;
            for (int x = 0; x < dstWidth; x++) {
                float fx = Math.max(0f, (x + 0.5f) * scaleX - 0.5f);
                int x0 = Math.min((int) fx, srcWidth - 1);
                int x1 = Math.min(x0 + 1, srcWidth - 1);
                float wx = fx - x0;
                int p00 = src[y0 * srcWidth + x0];
                int p10 = src[y0 * srcWidth + x1];
                int p01 = src[y1 * srcWidth + x0];
                int p11 = src[y1 * srcWidth + x1];
                dst[y * dstWidth + x] = mix(p00, p10, p01, p11, wx, wy);
            }
        }
        return dst;
    }

    private static int mix(int p00, int p10, int p01, int p11, float wx, float wy) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            float top = channel(p00, shift) + (channel(p10, shift) - channel(p00, shift)) * wx;
            float bottom = channel(p01, shift) + (channel(p11, shift) - channel(p01, shift)) * wx;
            int value = (int) (top + (bottom - top) * wy + 0.5f);
            out |= Math.min(255, Math.max(0, value)) << shift;
        }
        return out;
    }

    private static int channel(int argb, int shift) {
        return (argb >>> shift) & 0xFF;
    }
}
