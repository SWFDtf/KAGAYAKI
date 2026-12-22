package de.swfdtf.core;

/**
 * Rundung auf FP16 ohne {@code Float.floatToFloat16} (Java 20+, in TeaVM nicht vorhanden; {@code #5436}).
 * Ergebnis wie {@code Float.float16ToFloat(Float.floatToFloat16(value))}.
 */
final class HalfPrecision {

    private HalfPrecision() {
    }

    static float round(float value) {
        float magnitude = Math.abs(value);
        // Ab 65520 rundet FP16 nach unendlich; NaN fällt durch den Vergleich nicht hinein.
        if (magnitude >= 65520.0f) {
            return Math.copySign(Float.POSITIVE_INFINITY, value);
        }
        if (Float.isNaN(value)) {
            return value;
        }
        // Stufenweite der Zielzahl: 2^(Exponent-10), im subnormalen Bereich konstant 2^-24.
        int exponent = Math.max((Float.floatToRawIntBits(magnitude) >>> 23) - 127, -14);
        float step = Float.intBitsToFloat((exponent - 10 + 127) << 23);
        return Math.copySign((float) Math.rint(magnitude / step) * step, value);
    }
}
