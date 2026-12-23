package de.swfdtf.graphics;

/**
 * Wind- und Atem-Sway im Vertex-Shader ({@code #1486}) für Gräser, Vorhänge und Haare. Die Vertex-Farbe steuert:
 * Rot ist das Gewicht ({@code 0} = verankert), Grün die Phasenverschiebung (Anteil einer Periode). Kosten auf der CPU:
 * nur Uniforms je Zeichenaufruf.
 */
public final class FoliageSwayShader {

    /** Vertex-Shader; {@code vPos} ist zugleich Transform-Feedback-Ausgang. */
    public static final String VERTEX_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec4 aColor;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uProjection;
            uniform float uTime;
            uniform vec2 uWind;
            uniform float uFrequency;
            uniform float uWavelength;
            uniform float uBreath;
            uniform float uBreathFrequency;
            out vec2 vPos;
            out vec2 vUv;
            const float TAU = 6.28318530718;
            void main() {
                float phase = aColor.g * TAU;
                float wave = sin(uTime * uFrequency * TAU + aPos.x / uWavelength * TAU + phase);
                float breath = sin(uTime * uBreathFrequency * TAU + phase);
                vec2 offset = uWind * wave + vec2(0.0, uBreath * breath);
                vPos = aPos + aColor.r * offset;
                vUv = aUv;
                gl_Position = uProjection * vec4(vPos, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader für texturierte Sprites. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uTexture;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uTexture, vUv);
            }
            """;

    /**
     * Wind-Parameter, identisch zu den Uniforms.
     *
     * @param windX           maximale Auslenkung X
     * @param windY           maximale Auslenkung Y
     * @param frequency       Schwingungen je Sekunde
     * @param wavelength      Wellenlänge in Positionseinheiten, größer 0
     * @param breath          Atemhub
     * @param breathFrequency Atemzüge je Sekunde
     */
    public record Wind(double windX, double windY, double frequency, double wavelength, double breath,
                       double breathFrequency) {
    }

    private FoliageSwayShader() {
    }

    /**
     * CPU-Referenz des Vertex-Shaders.
     *
     * @param wind   Parameter
     * @param time   Zeit in Sekunden
     * @param x      Ursprung X
     * @param y      Ursprung Y
     * @param weight Gewicht (Vertex-Rot)
     * @param phase  Phase (Vertex-Grün)
     * @return verschobene Position {@code {x, y}}
     */
    public static double[] displace(Wind wind, double time, double x, double y, double weight, double phase) {
        double tau = 2.0 * Math.PI;
        double wave = Math.sin(time * wind.frequency() * tau + x / wind.wavelength() * tau + phase * tau);
        double breath = Math.sin(time * wind.breathFrequency() * tau + phase * tau);
        return new double[] {x + weight * wind.windX() * wave,
            y + weight * (wind.windY() * wave + wind.breath() * breath)};
    }
}
