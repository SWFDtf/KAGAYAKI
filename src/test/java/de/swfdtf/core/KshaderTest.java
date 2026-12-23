package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Struktur- und Typprüfung des kshader-Compilers ({@code #5602}). GLSL-Gültigkeit belegt {@code KshaderGpuTest}. */
class KshaderTest {

    private static final String SOURCE = """
            shader Tint {
              param float strength = 0.5 range(0.0, 1.0);
              param color tint = vec4(1.0, 0.0, 0.0, 1.0);
              param texture2d albedo;
              attribute vec2 position;
              varying vec2 uv;
              vertex { uv = position * 0.5 + 0.5; return vec4(position, 0.0, 1.0); }
              fragment {
                let base = sample(albedo, uv);
                var c = base.rgb;
                if (strength > 0.25) { c = mix(c, tint.rgb, strength); }
                return vec4(c, base.a);
              }
            }
            """;

    @Test
    void compilesTypedParametersToGlslAndWgsl() {
        Kshader shader = Kshader.compile(SOURCE);
        assertEquals("Tint", shader.name());
        assertEquals(new Kshader.Parameter("strength", "float", List.of(0.5), 0.0, 1.0), shader.parameters().get(0));
        assertEquals("vec4", shader.parameters().get(1).type());
        assertEquals("texture2d", shader.parameters().get(2).type());
        assertTrue(shader.glslFragment().contains("uniform sampler2D k_albedo;"), shader.glslFragment());
        assertTrue(shader.glslFragment().contains("texture(k_albedo, k_uv)"), shader.glslFragment());
        assertTrue(shader.glslVertex().contains("gl_Position"), shader.glslVertex());
        assertTrue(shader.wgsl().contains("textureSample(k_albedo, k_albedo_sampler, stage_in.k_uv)"), shader.wgsl());
        assertTrue(shader.wgsl().contains("@group(0) @binding(0) var<uniform> params: Params;"), shader.wgsl());
        assertTrue(shader.wgsl().contains("params.k_strength"), shader.wgsl());
        assertTrue(shader.wgsl().contains("@vertex\nfn vs_main(@location(0) k_position: vec2<f32>)"), shader.wgsl());
    }

    @Test
    void rejectsTypeAndStageErrorsWithLine() {
        String head = "shader S {\nparam texture2d t;\nattribute vec2 p;\nvertex { return vec4(p, 0.0, 1.0); }\n";
        for (String body : List.of(
                "return vec3(1.0, 1.0, 1.0);",
                "let a = vec2(1.0, 1.0) + vec3(1.0, 1.0, 1.0); return vec4(1.0, 1.0, 1.0, 1.0);",
                "return vec4(p, 0.0, 1.0);",
                "if (1.0 > 0.0) { return sample(t, vec2(0.0, 0.0)); } return vec4(1.0, 1.0, 1.0, 1.0);",
                "let a = 1.0;")) {
            KshaderException e = assertThrows(KshaderException.class,
                    () -> Kshader.compile(head + "fragment { " + body + " }\n}"), body);
            assertTrue(e.line() >= 5, e.getMessage());
        }
        assertThrows(KshaderException.class, () -> Kshader.compile("shader S {"));
    }
}
