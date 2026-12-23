package de.swfdtf.graphics;

/**
 * Gobo-Projektion durch 2D-Punkt- und Spotlichter ({@code #1461}). Die Maske wird auf die komponierte Bühne
 * (Hintergrund und Figuren) multipliziert und gefiltert addiert. Außerhalb des Kegels und der Reichweite ist der
 * Beitrag exakt 0; die Textur-UV wird auf die Texelmitten geklemmt, sodass auch {@code GL_REPEAT} nicht wiederholt.
 */
public final class GoboProjector2D {

    /** Größter halber Öffnungswinkel eines Spots in Radiant. */
    public static final double MAX_HALF_ANGLE = Math.toRadians(89.0);

    /** Fragment-Shader; {@code uSize} ist die Bühnengröße in Weltpixeln, {@code vUv} läuft über die Bühne. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vUv;
            uniform sampler2D uScene;
            uniform sampler2D uGobo;
            uniform vec2 uSize;
            uniform vec2 uLightPos;
            uniform vec2 uLightDir;
            uniform float uTanHalf;
            uniform float uRange;
            uniform vec3 uColor;
            out vec4 fragColor;
            void main() {
                vec4 scene = texture(uScene, vUv);
                vec2 rel = vUv * uSize - uLightPos;
                vec2 uv;
                float fall;
                if (uTanHalf > 0.0) {
                    float forward = dot(rel, uLightDir);
                    float lateral = dot(rel, vec2(-uLightDir.y, uLightDir.x));
                    if (forward <= 0.0 || forward >= uRange || abs(lateral) > forward * uTanHalf) {
                        fragColor = scene;
                        return;
                    }
                    uv = vec2(0.5 + 0.5 * lateral / (forward * uTanHalf), forward / uRange);
                    fall = 1.0 - forward / uRange;
                } else {
                    float d = length(rel);
                    if (d >= uRange) {
                        fragColor = scene;
                        return;
                    }
                    uv = rel / (2.0 * uRange) + 0.5;
                    fall = 1.0 - d / uRange;
                }
                vec2 halfTexel = 0.5 / vec2(textureSize(uGobo, 0));
                vec3 gobo = textureLod(uGobo, clamp(uv, halfTexel, 1.0 - halfTexel), 0.0).rgb;
                fragColor = vec4(scene.rgb + scene.rgb * gobo * uColor * fall, scene.a);
            }
            """;

    /**
     * Licht.
     *
     * @param x         Position X
     * @param y         Position Y
     * @param dirX      Richtung X (normiert), bei Punktlicht ohne Bedeutung
     * @param dirY      Richtung Y
     * @param halfAngle halber Öffnungswinkel in Radiant, {@code 0} = Punktlicht
     * @param range     Reichweite in Weltpixeln
     */
    public record Light(double x, double y, double dirX, double dirY, double halfAngle, double range) {

        /** Prüft und normiert. */
        public Light {
            if (!(range > 0.0) || halfAngle < 0.0 || halfAngle > MAX_HALF_ANGLE) {
                throw new IllegalArgumentException("range > 0 und halfAngle in [0, 89°] erwartet");
            }
            double length = Math.hypot(dirX, dirY);
            dirX = length == 0.0 ? 1.0 : dirX / length;
            dirY = length == 0.0 ? 0.0 : dirY / length;
        }

        /**
         * Wert des Uniforms {@code uTanHalf}.
         *
         * @return Tangens des halben Winkels, 0 beim Punktlicht
         */
        public double tanHalf() {
            return Math.tan(halfAngle);
        }
    }

    private GoboProjector2D() {
    }

    /**
     * CPU-Referenz der Projektion.
     *
     * @param light Licht
     * @param px    Punkt X
     * @param py    Punkt Y
     * @return {@code {u, v, abfall}} oder {@code null} außerhalb des Lichts
     */
    public static double[] project(Light light, double px, double py) {
        double rx = px - light.x();
        double ry = py - light.y();
        if (light.halfAngle() > 0.0) {
            double forward = rx * light.dirX() + ry * light.dirY();
            double lateral = ry * light.dirX() - rx * light.dirY();
            double width = forward * light.tanHalf();
            if (forward <= 0.0 || forward >= light.range() || Math.abs(lateral) > width) {
                return null;
            }
            return new double[] {0.5 + 0.5 * lateral / width, forward / light.range(), 1.0 - forward / light.range()};
        }
        double d = Math.hypot(rx, ry);
        if (d >= light.range()) {
            return null;
        }
        return new double[] {rx / (2.0 * light.range()) + 0.5, ry / (2.0 * light.range()) + 0.5,
            1.0 - d / light.range()};
    }
}
