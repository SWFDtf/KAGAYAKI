package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Typisierter Wert eines Modulparameters ({@code #4825}).
 *
 * <p>Gleitkommawerte müssen endlich sein (JSON kennt weder {@code NaN} noch Unendlich).</p>
 */
public sealed interface VfxParam {

    /**
     * Liefert den Parametertyp.
     *
     * @return Typ
     */
    VfxParamType type();

    /**
     * Gleitkommawert.
     *
     * @param value Wert (endlich)
     */
    record FloatValue(float value) implements VfxParam {
        /**
         * Prüft den Wert.
         *
         * @param value Wert
         */
        public FloatValue {
            requireFinite(value);
        }

        @Override
        public VfxParamType type() {
            return VfxParamType.FLOAT;
        }
    }

    /**
     * Ganzzahl.
     *
     * @param value Wert
     */
    record IntValue(int value) implements VfxParam {
        @Override
        public VfxParamType type() {
            return VfxParamType.INT;
        }
    }

    /**
     * Wahrheitswert.
     *
     * @param value Wert
     */
    record BoolValue(boolean value) implements VfxParam {
        @Override
        public VfxParamType type() {
            return VfxParamType.BOOL;
        }
    }

    /**
     * Dreidimensionaler Vektor.
     *
     * @param x X
     * @param y Y
     * @param z Z
     */
    record Vec3Value(float x, float y, float z) implements VfxParam {
        /**
         * Prüft die Komponenten.
         *
         * @param x X
         * @param y Y
         * @param z Z
         */
        public Vec3Value {
            requireFinite(x);
            requireFinite(y);
            requireFinite(z);
        }

        @Override
        public VfxParamType type() {
            return VfxParamType.VEC3;
        }
    }

    /**
     * RGBA-Farbe (linear, nicht vormultipliziert).
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Alpha
     */
    record ColorValue(float r, float g, float b, float a) implements VfxParam {
        /**
         * Prüft die Komponenten.
         *
         * @param r Rot
         * @param g Grün
         * @param b Blau
         * @param a Alpha
         */
        public ColorValue {
            requireFinite(r);
            requireFinite(g);
            requireFinite(b);
            requireFinite(a);
        }

        @Override
        public VfxParamType type() {
            return VfxParamType.COLOR;
        }
    }

    /**
     * Zeichenkette.
     *
     * @param value Text
     */
    record TextValue(String value) implements VfxParam {
        /**
         * Prüft den Text.
         *
         * @param value Text
         */
        public TextValue {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public VfxParamType type() {
            return VfxParamType.STRING;
        }
    }

    /**
     * Prüft, dass ein Wert endlich ist.
     *
     * @param value Wert
     * @throws VfxFormatException bei {@code NaN} oder Unendlich
     */
    static void requireFinite(float value) {
        if (!Float.isFinite(value)) {
            throw new VfxFormatException("Parameterwert muss endlich sein: " + value);
        }
    }
}
