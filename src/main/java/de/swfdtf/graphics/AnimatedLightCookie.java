package de.swfdtf.graphics;

import de.swfdtf.core.GameClock;

/**
 * Animierte Light-Cookie-Modulation ({@code #1463}): Flackern, Rotation und UV-Scroll als reine Funktion der
 * Spielzeit. Steht die Spieluhr, ist der Zustand bitgleich; nichts wird intern aufsummiert.
 *
 * @param rotationSpeed    Drehgeschwindigkeit in Radiant je Sekunde
 * @param scrollU          UV-Scroll in U je Sekunde
 * @param scrollV          UV-Scroll in V je Sekunde
 * @param baseIntensity    Grundhelligkeit
 * @param flickerAmplitude maximale Abweichung durch Flackern
 * @param flickerHz        Flacker-Stützstellen je Sekunde
 * @param seed             Zufallssaat des Flackerns
 */
public record AnimatedLightCookie(double rotationSpeed, double scrollU, double scrollV, double baseIntensity,
                                  double flickerAmplitude, double flickerHz, long seed) {

    /** GLSL-Gegenstück zu {@link #transformUv}; {@code offset} und {@code rotation} stammen aus {@link State}. */
    public static final String TRANSFORM_GLSL = """
            vec2 cookieUv(vec2 uv, float rotation, vec2 offset) {
                vec2 p = uv - 0.5;
                float c = cos(rotation);
                float s = sin(rotation);
                return fract(vec2(c * p.x - s * p.y, s * p.x + c * p.y) + 0.5 + offset);
            }
            """;

    /**
     * Animationszustand.
     *
     * @param rotation  Winkel in Radiant
     * @param offsetU   Scroll in {@code [0, 1)}
     * @param offsetV   Scroll in {@code [0, 1)}
     * @param intensity Helligkeit
     */
    public record State(double rotation, double offsetU, double offsetV, double intensity) {
    }

    /**
     * Zustand zu einer Spielzeit.
     *
     * @param seconds Spielzeit
     * @return Zustand
     */
    public State stateAt(double seconds) {
        double t = seconds * flickerHz;
        long i = (long) Math.floor(t);
        double f = t - i;
        double smooth = f * f * (3.0 - 2.0 * f);
        double noise = hash(i) + (hash(i + 1) - hash(i)) * smooth;
        return new State((rotationSpeed * seconds) % (2.0 * Math.PI), fract(scrollU * seconds),
                fract(scrollV * seconds), Math.max(0.0, baseIntensity + flickerAmplitude * noise));
    }

    /**
     * Zustand zur Zeit der Spieluhr.
     *
     * @param clock Spieluhr
     * @return Zustand
     */
    public State state(GameClock clock) {
        return stateAt(clock.getTotalTimeSeconds());
    }

    /**
     * Wendet Rotation um die Texturmitte und Scroll auf eine UV an.
     *
     * @param state Zustand
     * @param u     U
     * @param v     V
     * @return {@code {u, v}} in {@code [0, 1)}
     */
    public static double[] transformUv(State state, double u, double v) {
        double c = Math.cos(state.rotation());
        double s = Math.sin(state.rotation());
        double x = u - 0.5;
        double y = v - 0.5;
        return new double[] {fract(c * x - s * y + 0.5 + state.offsetU()),
            fract(s * x + c * y + 0.5 + state.offsetV())};
    }

    private double hash(long i) {
        long z = seed + i * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (z >>> 11) * 0x1.0p-53 * 2.0 - 1.0;
    }

    private static double fract(double v) {
        return v - Math.floor(v);
    }
}
