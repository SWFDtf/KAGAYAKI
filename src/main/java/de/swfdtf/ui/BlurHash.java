package de.swfdtf.ui;

import java.util.Locale;
import java.util.Objects;

/**
 * BlurHash-Kodierung und -Dekodierung ({@code #1848}): winzige Platzhalter-Texte für Bilder, die noch laden
 * (z. B. {@code LEHV6nWB2yk8pyo0adR*.7kCMdnj}). Reine Java-Umsetzung des öffentlich spezifizierten Formats
 * (Basis-83, DCT-Komponenten
 * in linearem sRGB).
 */
public final class BlurHash {

    private static final String ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz#$%*+,-.:;=?@[]^_{|}~";

    private BlurHash() {
    }

    private static int decode83(String text, int from, int to) {
        int value = 0;
        for (int i = from; i < to; i++) {
            int digit = ALPHABET.indexOf(text.charAt(i));
            if (digit < 0) {
                throw new IllegalArgumentException("Ungültiges BlurHash-Zeichen '" + text.charAt(i) + "'");
            }
            value = value * 83 + digit;
        }
        return value;
    }

    private static void encode83(StringBuilder out, int value, int length) {
        for (int i = 1; i <= length; i++) {
            int digit = (int) (Math.floor(value / Math.pow(83, length - i)) % 83);
            out.append(ALPHABET.charAt(digit));
        }
    }

    private static double srgbToLinear(int value) {
        double v = value / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    private static int linearToSrgb(double value) {
        double v = Math.clamp(value, 0.0, 1.0);
        double encoded = v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1.0 / 2.4) - 0.055;
        return (int) (encoded * 255.0 + 0.5);
    }

    private static double signPow(double value, double exponent) {
        return Math.copySign(Math.pow(Math.abs(value), exponent), value);
    }

    /**
     * Prüft, ob der Text ein gültiger BlurHash ist (Länge und Zeichensatz).
     *
     * @param hash Kandidat
     * @return {@code true} bei gültigem Hash
     */
    public static boolean isValid(String hash) {
        if (hash == null || hash.length() < 6) {
            return false;
        }
        for (int i = 0; i < hash.length(); i++) {
            if (ALPHABET.indexOf(hash.charAt(i)) < 0) {
                return false;
            }
        }
        int size = decode83(hash, 0, 1);
        int components = (size / 9 + 1) * (size % 9 + 1);
        return hash.length() == 4 + 2 * components;
    }

    /**
     * Dekodiert einen BlurHash zu straightem RGBA8 (Alpha {@code 255}).
     *
     * @param hash   BlurHash
     * @param width  Zielbreite in Pixeln ({@code > 0})
     * @param height Zielhöhe in Pixeln ({@code > 0})
     * @return RGBA-Bytes, Zeile für Zeile von oben
     * @throws IllegalArgumentException bei ungültigem Hash oder Maßen
     */
    public static byte[] decode(String hash, int width, int height) {
        Objects.requireNonNull(hash, "hash");
        if (width <= 0 || height <= 0 || !isValid(hash)) {
            throw new IllegalArgumentException("Ungültiger BlurHash oder Zielgröße: " + hash);
        }
        int size = decode83(hash, 0, 1);
        int numY = size / 9 + 1;
        int numX = size % 9 + 1;
        double maxValue = (decode83(hash, 1, 2) + 1) / 166.0;
        double[][] colors = new double[numX * numY][3];
        int dc = decode83(hash, 2, 6);
        colors[0] = new double[]{srgbToLinear(dc >> 16), srgbToLinear((dc >> 8) & 255), srgbToLinear(dc & 255)};
        for (int i = 1; i < colors.length; i++) {
            int value = decode83(hash, 4 + i * 2, 6 + i * 2);
            colors[i] = new double[]{
                signPow((value / (19 * 19) - 9) / 9.0, 2.0) * maxValue,
                signPow((value / 19 % 19 - 9) / 9.0, 2.0) * maxValue,
                signPow((value % 19 - 9) / 9.0, 2.0) * maxValue};
        }
        double[][] cosX = basis(width, numX);
        double[][] cosY = basis(height, numY);
        byte[] rgba = new byte[width * height * 4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double r = 0.0;
                double g = 0.0;
                double b = 0.0;
                for (int j = 0; j < numY; j++) {
                    for (int i = 0; i < numX; i++) {
                        double basis = cosX[x][i] * cosY[y][j];
                        double[] c = colors[j * numX + i];
                        r += c[0] * basis;
                        g += c[1] * basis;
                        b += c[2] * basis;
                    }
                }
                int o = (y * width + x) * 4;
                rgba[o] = (byte) linearToSrgb(r);
                rgba[o + 1] = (byte) linearToSrgb(g);
                rgba[o + 2] = (byte) linearToSrgb(b);
                rgba[o + 3] = (byte) 255;
            }
        }
        return rgba;
    }

    private static double[][] basis(int length, int components) {
        double[][] table = new double[length][components];
        for (int p = 0; p < length; p++) {
            for (int c = 0; c < components; c++) {
                table[p][c] = Math.cos(Math.PI * p * c / length);
            }
        }
        return table;
    }

    /**
     * Kodiert ein RGBA8-Bild zu einem BlurHash.
     *
     * @param rgba        RGBA-Bytes (Alpha wird ignoriert), {@code width * height * 4} lang
     * @param width       Breite in Pixeln
     * @param height      Höhe in Pixeln
     * @param componentsX horizontale Komponenten ({@code 1..9})
     * @param componentsY vertikale Komponenten ({@code 1..9})
     * @return BlurHash der Länge {@code 4 + 2 * componentsX * componentsY}
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public static String encode(byte[] rgba, int width, int height, int componentsX, int componentsY) {
        if (componentsX < 1 || componentsX > 9 || componentsY < 1 || componentsY > 9
                || width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("Ungültige Bild- oder Komponentenmaße");
        }
        double[] linear = new double[width * height * 3];
        for (int i = 0; i < width * height; i++) {
            for (int c = 0; c < 3; c++) {
                linear[i * 3 + c] = srgbToLinear(rgba[i * 4 + c] & 255);
            }
        }
        double[][] cosX = basis(width, componentsX);
        double[][] cosY = basis(height, componentsY);
        double[][] factors = new double[componentsX * componentsY][3];
        for (int j = 0; j < componentsY; j++) {
            for (int i = 0; i < componentsX; i++) {
                double norm = i == 0 && j == 0 ? 1.0 : 2.0;
                double[] sum = new double[3];
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        double basis = norm * cosX[x][i] * cosY[y][j];
                        int o = (y * width + x) * 3;
                        sum[0] += basis * linear[o];
                        sum[1] += basis * linear[o + 1];
                        sum[2] += basis * linear[o + 2];
                    }
                }
                double scale = 1.0 / (width * (double) height);
                factors[j * componentsX + i] = new double[]{sum[0] * scale, sum[1] * scale, sum[2] * scale};
            }
        }
        StringBuilder out = new StringBuilder();
        encode83(out, (componentsX - 1) + (componentsY - 1) * 9, 1);
        double maximum = 1.0;
        int quantisedMax = 0;
        if (factors.length > 1) {
            double actualMax = 0.0;
            for (int i = 1; i < factors.length; i++) {
                for (double v : factors[i]) {
                    actualMax = Math.max(actualMax, Math.abs(v));
                }
            }
            quantisedMax = (int) Math.clamp(Math.floor(actualMax * 166.0 - 0.5), 0.0, 82.0);
            maximum = (quantisedMax + 1) / 166.0;
        }
        encode83(out, quantisedMax, 1);
        double[] dc = factors[0];
        encode83(out, (linearToSrgb(dc[0]) << 16) + (linearToSrgb(dc[1]) << 8) + linearToSrgb(dc[2]), 4);
        for (int i = 1; i < factors.length; i++) {
            encode83(out, quantiseAc(factors[i][0], maximum) * 19 * 19 + quantiseAc(factors[i][1], maximum) * 19
                    + quantiseAc(factors[i][2], maximum), 2);
        }
        return out.toString();
    }

    private static int quantiseAc(double value, double maximum) {
        return (int) Math.clamp(Math.floor(signPow(value / maximum, 0.5) * 9.0 + 9.5), 0.0, 18.0);
    }

    /**
     * Liefert die mittlere Farbe eines BlurHashs (DC-Komponente) als {@code #RRGGBB}.
     *
     * @param hash gültiger BlurHash
     * @return Durchschnittsfarbe
     */
    public static String averageColorHex(String hash) {
        if (!isValid(hash)) {
            throw new IllegalArgumentException("Ungültiger BlurHash: " + hash);
        }
        return String.format(Locale.ROOT, "#%06x", decode83(hash, 2, 6));
    }
}
