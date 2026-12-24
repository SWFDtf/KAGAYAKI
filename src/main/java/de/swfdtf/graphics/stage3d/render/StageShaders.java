package de.swfdtf.graphics.stage3d.render;

/** GLSL-Ruempfe, gueltig als 330 core und 300 es (keine impliziten Umwandlungen, keine Sampler-Vergleiche). */
final class StageShaders {

    /** Gelenke je Teilnetz; 3 vec4 je Gelenk, passt in die 256 Vektoren von GLES 3.0. */
    static final int MAX_JOINTS = 64;

    /** Haeutung: je Gelenk die oberen drei Zeilen der Matrix. Ohne Gewichte bleibt der Vertex stehen. */
    private static final String SKIN = """
            layout(location = 3) in vec4 aJoints;
            layout(location = 4) in vec4 aWeights;
            uniform int uSkinned;
            uniform vec4 uJoints[192];
            void skin(inout vec3 position, inout vec3 normal) {
                if (uSkinned == 0) {
                    return;
                }
                float total = aWeights.x + aWeights.y + aWeights.z + aWeights.w;
                if (total <= 0.0) {
                    return;
                }
                vec4 row0 = vec4(0.0);
                vec4 row1 = vec4(0.0);
                vec4 row2 = vec4(0.0);
                for (int i = 0; i < 4; i++) {
                    int at = int(aJoints[i]) * 3;
                    float weight = aWeights[i] / total;
                    row0 += uJoints[at] * weight;
                    row1 += uJoints[at + 1] * weight;
                    row2 += uJoints[at + 2] * weight;
                }
                vec4 p = vec4(position, 1.0);
                position = vec3(dot(row0, p), dot(row1, p), dot(row2, p));
                normal = vec3(dot(row0.xyz, normal), dot(row1.xyz, normal), dot(row2.xyz, normal));
            }
            """;

    /** Objekte: Lage, Normale, Textur- und Schattenkoordinaten. */
    static final String SCENE_VERTEX = SKIN + """
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uViewProjection;
            uniform mat4 uModel;
            uniform mat4 uNormalMatrix;
            uniform mat4 uLightViewProjection;
            uniform float uNormalOffset;
            uniform float uUvScale;
            out vec3 vWorld;
            out vec3 vNormal;
            out vec2 vUv;
            out vec4 vShadow;
            void main() {
                vec3 position = aPosition;
                vec3 normal = aNormal;
                skin(position, normal);
                vec4 world = uModel * vec4(position, 1.0);
                vWorld = world.xyz;
                vNormal = mat3(uNormalMatrix) * normal;
                vUv = aUv * uUvScale;
                vShadow = uLightViewProjection * vec4(world.xyz + normalize(vNormal) * uNormalOffset, 1.0);
                gl_Position = uViewProjection * world;
            }
            """;

    /** Beleuchtung in linearem Licht: Umgebung, Sonne mit weichem Schatten, Punktlichter, Nebel. */
    static final String SCENE_FRAGMENT = """
            in vec3 vWorld;
            in vec3 vNormal;
            in vec2 vUv;
            in vec4 vShadow;
            uniform sampler2D uTexture;
            uniform sampler2D uShadowMap;
            uniform vec3 uColor;
            uniform float uCutoff;
            uniform float uHandedness;
            uniform vec3 uCameraPosition;
            uniform vec3 uToSun;
            uniform vec3 uSunColor;
            uniform int uShadows;
            uniform float uShadowTexel;
            uniform vec3 uAmbient;
            uniform int uLightCount;
            uniform vec4 uLightPosition[8];
            uniform vec3 uLightColor[8];
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform int uEncode;
            out vec4 fragColor;

            float sunVisibility() {
                vec3 p = vShadow.xyz / vShadow.w * 0.5 + 0.5;
                if (p.x < 0.0 || p.x > 1.0 || p.y < 0.0 || p.y > 1.0 || p.z > 1.0) {
                    return 1.0;
                }
                vec2 texel = p.xy / uShadowTexel - 0.5;
                vec2 f = fract(texel);
                vec2 base = floor(texel);
                float sum = 0.0;
                for (int y = -1; y <= 2; y++) {
                    float wy = y == -1 ? 1.0 - f.y : (y == 2 ? f.y : 1.0);
                    for (int x = -1; x <= 2; x++) {
                        float wx = x == -1 ? 1.0 - f.x : (x == 2 ? f.x : 1.0);
                        vec2 uv = (base + vec2(float(x), float(y)) + 0.5) * uShadowTexel;
                        sum += wx * wy * step(p.z - 0.0008, textureLod(uShadowMap, uv, 0.0).r);
                    }
                }
                return sum / 9.0;
            }

            void main() {
                vec4 texel = texture(uTexture, vUv);
                if (texel.a < uCutoff) {
                    discard;
                }
                vec3 albedo = pow(texel.rgb, vec3(2.2)) * uColor;
                vec3 normal = normalize(vNormal) * (gl_FrontFacing ? uHandedness : -uHandedness);
                vec3 light = uAmbient;
                float facing = max(dot(normal, uToSun), 0.0);
                if (facing > 0.0) {
                    light += uSunColor * facing * (uShadows == 1 ? sunVisibility() : 1.0);
                }
                for (int i = 0; i < uLightCount; i++) {
                    vec3 toLight = uLightPosition[i].xyz - vWorld;
                    float distance = length(toLight);
                    float falloff = clamp(1.0 - distance / uLightPosition[i].w, 0.0, 1.0);
                    light += uLightColor[i] * falloff * falloff
                            * max(dot(normal, toLight / max(distance, 0.0001)), 0.0);
                }
                vec3 color = albedo * light;
                if (uFogDensity > 0.0) {
                    float fog = 1.0 - exp(-uFogDensity * length(vWorld - uCameraPosition));
                    color = mix(color, uFogColor, fog);
                }
                if (uEncode == 1) {
                    color = pow(color, vec3(1.0 / 2.2));
                }
                fragColor = vec4(color, 1.0);
            }
            """;

    /** Schattenkarte. */
    static final String DEPTH_VERTEX = SKIN + """
            layout(location = 0) in vec3 aPosition;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uViewProjection;
            uniform mat4 uModel;
            uniform float uUvScale;
            out vec2 vUv;
            void main() {
                vUv = aUv * uUvScale;
                vec3 position = aPosition;
                vec3 normal = vec3(0.0);
                skin(position, normal);
                gl_Position = uViewProjection * uModel * vec4(position, 1.0);
            }
            """;

    /** Schattenkarte: Loecher in Texturen werfen keinen Schatten. */
    static final String DEPTH_FRAGMENT = """
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform float uCutoff;
            void main() {
                if (texture(uTexture, vUv).a < uCutoff) {
                    discard;
                }
            }
            """;

    /** Debug-Linien in Weltkoordinaten. */
    static final String LINE_VERTEX = """
            layout(location = 0) in vec3 aPosition;
            uniform mat4 uViewProjection;
            void main() {
                gl_Position = uViewProjection * vec4(aPosition, 1.0);
            }
            """;

    /** Debug-Linien: feste Farbe. */
    static final String LINE_FRAGMENT = """
            uniform vec3 uColor;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(uColor, 1.0);
            }
            """;

    /** Bildschirmfuellendes Dreieck. */
    static final String SCREEN_VERTEX = """
            layout(location = 0) in vec2 aPosition;
            out vec2 vUv;
            out vec2 vNdc;
            void main() {
                vNdc = aPosition;
                vUv = aPosition * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
            """;

    /** Himmel: Farbe oder Rundum-Panorama. */
    static final String SKY_FRAGMENT = """
            in vec2 vNdc;
            uniform sampler2D uTexture;
            uniform vec3 uColor;
            uniform int uPanorama;
            uniform int uEncode;
            uniform vec3 uForward;
            uniform vec3 uRight;
            uniform vec3 uUp;
            out vec4 fragColor;
            void main() {
                vec3 color = uColor;
                if (uPanorama == 1) {
                    vec3 d = normalize(uForward + uRight * vNdc.x + uUp * vNdc.y);
                    vec2 uv = vec2(0.5 + atan(d.x, -d.z) / 6.2831853, acos(clamp(d.y, -1.0, 1.0)) / 3.14159265);
                    color = pow(textureLod(uTexture, uv, 0.0).rgb, vec3(2.2));
                }
                if (uEncode == 1) {
                    color = pow(color, vec3(1.0 / 2.2));
                }
                fragColor = vec4(color, 1.0);
            }
            """;

    /** Bloom: helle Anteile. */
    static final String BRIGHT_FRAGMENT = """
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform int uDecode;
            out vec4 fragColor;
            void main() {
                vec3 color = texture(uTexture, vUv).rgb;
                if (uDecode == 1) {
                    color = pow(color, vec3(2.2));
                }
                fragColor = vec4(max(color - vec3(0.85), vec3(0.0)), 1.0);
            }
            """;

    /** Bloom: Gauss in eine Richtung. */
    static final String BLUR_FRAGMENT = """
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform vec3 uStep;
            out vec4 fragColor;
            void main() {
                vec3 sum = texture(uTexture, vUv).rgb * 0.227027;
                vec2 a = uStep.xy * 1.384615;
                vec2 b = uStep.xy * 3.230769;
                sum += (texture(uTexture, vUv + a).rgb + texture(uTexture, vUv - a).rgb) * 0.316216;
                sum += (texture(uTexture, vUv + b).rgb + texture(uTexture, vUv - b).rgb) * 0.070270;
                fragColor = vec4(sum, 1.0);
            }
            """;

    /** Ausgabe ins Ziel: Bloom addieren und in sRGB wandeln. */
    static final String COMPOSITE_FRAGMENT = """
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform sampler2D uBloom;
            uniform float uBloomStrength;
            uniform int uDecode;
            out vec4 fragColor;
            void main() {
                vec3 color = texture(uTexture, vUv).rgb;
                if (uDecode == 1) {
                    color = pow(color, vec3(2.2));
                }
                if (uBloomStrength > 0.0) {
                    color += texture(uBloom, vUv).rgb * uBloomStrength;
                }
                fragColor = vec4(pow(color, vec3(1.0 / 2.2)), 1.0);
            }
            """;

    private StageShaders() {
    }
}
