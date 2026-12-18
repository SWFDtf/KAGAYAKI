package de.swfdtf.tools;

import de.swfdtf.tools.MaterialPreviewModel.Environment;
import de.swfdtf.tools.MaterialPreviewModel.Update;
import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless-Teil von {@code #4639}: Farbänderungen laufen als Uniform-Update ohne neue Übersetzung,
 * Strukturänderungen übersetzen neu; die Umgebung ist eine Tönung als Uniform.
 */
class MaterialPreviewModelTest {

    /** Konstantenfarbe {@code t0} als einziger Eingang von {@code output}. */
    private static ShaderGraphDocument colorGraph(float r, float g, float b) {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int color = doc.addNode("constant", PortType.FLOAT4, List.of(), List.of(r, g, b, 1f));
        int out = doc.addNode("output", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        doc.connect(color, out, 0);
        return doc;
    }

    @Test
    void colorChangeIsUniformOnlyAndKeepsCompiledProgram() {
        ShaderGraphDocument doc = colorGraph(0.8f, 0.2f, 0.1f);
        MaterialPreviewModel model = new MaterialPreviewModel();

        assertEquals(Update.RECOMPILED, model.update(doc));
        doc.setValues(0, List.of(0.1f, 0.9f, 0.3f, 1f));
        assertEquals(Update.UNIFORMS_ONLY, model.update(doc));

        assertEquals(1, model.recompileCount(), "Farbänderung darf keine Übersetzung auslösen");
        assertEquals(1, model.uniformUpdateCount());
        assertArrayEquals(new float[] {0.1f, 0.9f, 0.3f, 1f}, model.uniformValues(doc).get("u_0"));
    }

    @Test
    void structuralChangeRecompiles() {
        ShaderGraphDocument doc = colorGraph(0.8f, 0.2f, 0.1f);
        MaterialPreviewModel model = new MaterialPreviewModel();
        model.update(doc);

        doc.addNode("constant", PortType.FLOAT4, List.of(), List.of(0f, 0f, 1f, 1f));

        assertEquals(Update.RECOMPILED, model.update(doc));
        assertEquals(2, model.recompileCount());
    }

    @Test
    void fragmentSourceDeclaresUniformsAndOutput() {
        String source = MaterialPreviewModel.fragmentSource(colorGraph(1f, 0f, 0f));

        assertTrue(source.contains("uniform vec4 u_0;"), source);
        assertTrue(source.contains("uniform vec3 u_env;"), source);
        assertTrue(source.contains("fragColor = vec4(base.rgb * lambert * u_env, base.a);"), source);
    }

    @Test
    void unsupportedNodeKindIsRejectedWithMessage() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int tex = doc.addNode("texture2d", PortType.TEXTURE2D, List.of(), List.of());
        int uv = doc.addNode("uv", PortType.FLOAT2, List.of(), List.of());
        int sample = doc.addNode("sample", PortType.FLOAT4, List.of(PortType.TEXTURE2D, PortType.FLOAT2),
                List.of());
        doc.connect(tex, sample, 0);
        doc.connect(uv, sample, 1);
        int out = doc.addNode("output", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        doc.connect(sample, out, 0);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> MaterialPreviewModel.fragmentSource(doc));
        assertTrue(ex.getMessage().contains("sample"), ex.getMessage());
    }

    @Test
    void environmentIsExposedAsTintUniform() {
        MaterialPreviewModel model = new MaterialPreviewModel();
        model.setEnvironment(Environment.NIGHT);

        Map<String, float[]> uniforms = model.uniformValues(colorGraph(1f, 1f, 1f));

        assertArrayEquals(Environment.NIGHT.tint(), uniforms.get("u_env"));
        assertEquals(Environment.STUDIO, new MaterialPreviewModel().environment());
    }
}
