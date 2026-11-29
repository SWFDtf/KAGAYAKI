package de.swfdtf.vfx;

/**
 * Typ eines Modulparameters ({@code #4825}); bestimmt die JSON-Kodierung in {@code .kagvfx}.
 */
public enum VfxParamType {
    /** 32-Bit-Gleitkommazahl (JSON-Zahl). */
    FLOAT,
    /** 32-Bit-Ganzzahl (JSON-Zahl ohne Bruchteil). */
    INT,
    /** Wahrheitswert. */
    BOOL,
    /** Vektor {@code [x, y, z]}. */
    VEC3,
    /** Farbe {@code [r, g, b, a]}. */
    COLOR,
    /** Zeichenkette (z. B. Textur-Pfad). */
    STRING
}
