package de.swfdtf.gpu;

import de.swfdtf.core.Kshader;
import de.swfdtf.core.ShaderDialect;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Die aus kshader erzeugten GLSL-Stufen übersetzen und linken auf dem echten Treiber ({@code #5602}). */
class KshaderGpuTest {

    private static final String SOURCE = """
            shader All {
              param float f = 0.5; param vec2 v2; param vec3 v3; param color c = vec4(1.0, 0.0, 0.0, 1.0);
              param texture2d tex;
              attribute vec2 position;
              varying vec2 uv;
              vertex {
                uv = position;
                if (f > 2.0) { return vec4(position, 0.0, 1.0); } else { return vec4(position, 0.0, 1.0); }
              }
              fragment {
                let s = sample(tex, uv + v2);
                var x = sin(f) + cos(f) + abs(-f) + floor(f) + fract(f) + sqrt(f) + pow(f, f) + step(f, f);
                x = x + min(f, f) + max(f, f) + clamp(f, f, f) + mod(f, 0.3) + smoothstep(0.0, 1.0, f);
                let n = normalize(cross(v3 + 1.0, vec3(0.0, 1.0, 0.0)));
                let d = dot(n, v3) + length(uv) + x * 1e-3;
                if (d >= 100.0) { return s; }
                return mix(c, s, 0.0) * vec4(1.0, 1.0, 1.0, 1.0);
              }
            }
            """;

    @Test
    void generatedGlslCompilesAndLinks() {
        Kshader shader = Kshader.compile(SOURCE);
        try (GlTestContext gl = GlTestContext.create(8, 8)) {
            int program = GL20.glCreateProgram();
            GL20.glAttachShader(program, compile(GL20.GL_VERTEX_SHADER, shader.glslVertex()));
            GL20.glAttachShader(program, compile(GL20.GL_FRAGMENT_SHADER, shader.glslFragment()));
            GL20.glLinkProgram(program);
            assertEquals(GL11.GL_TRUE, GL20.glGetProgrami(program, GL20.GL_LINK_STATUS),
                    GL20.glGetProgramInfoLog(program));
            gl.assertNoGlError();
            System.out.println("kshader GLSL gelinkt auf " + gl.renderer());
        }
    }

    private static int compile(int type, String body) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, ShaderDialect.GLSL_330_CORE.apply(body));
        GL20.glCompileShader(shader);
        assertEquals(GL11.GL_TRUE, GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS),
                GL20.glGetShaderInfoLog(shader) + body);
        return shader;
    }
}
