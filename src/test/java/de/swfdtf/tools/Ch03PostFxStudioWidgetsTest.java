package de.swfdtf.tools;

import de.swfdtf.graphics.CrtFilterPass;
import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.PostFxComposer;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1542} und {@code #1552}. */
class Ch03PostFxStudioWidgetsTest {

    @Test
    void calibrationExportIsValidVJavaWithExactUniformValues(@TempDir Path dir) throws IOException {
        CrtCalibrationWidget widget = new CrtCalibrationWidget();
        widget.layout(new Rect2f(0, 0, 900, 400));
        float[] before = widget.preview();
        Rect2f strength = widget.sliders().get(0).getBounds();
        float x = strength.x() + strength.width() * 0.83f;
        float y = strength.y() + strength.height() / 2;
        widget.dispatchMouseDown(x, y, 0);
        widget.dispatchMouseUp(x, y, 0);
        assertNotEquals(0.5f, widget.sliders().get(0).getValue());
        assertFalse(java.util.Arrays.equals(before, widget.preview()), "Testbild folgt den Reglern");
        widget.sliders().get(3).setValue(1.0e-4f);
        widget.sliders().get(6).setValue(0.123456789f);
        widget.maskButton().getOnClick().run();

        Path file = dir.resolve("crt.vjava");
        widget.export(file);
        Map<String, String> values = defines(file);
        CrtFilterPass.Settings s = widget.settings();
        for (int i = 0; i < CrtFilterPass.Mask.values().length; i++) {
            widget.export(file);
            int shaderValue = widget.settings().mask() == CrtFilterPass.Mask.NONE ? 0
                    : widget.settings().mask() == CrtFilterPass.Mask.APERTURE_GRILLE ? 1 : 2;
            assertEquals(shaderValue, Integer.parseInt(defines(file).get("crt_uMask")));
            widget.maskButton().getOnClick().run();
        }
        Map<String, Float> expected = Map.of("uMaskStrength", s.maskStrength(), "uTriadsAcross", s.triadsAcross(),
                "uScan", s.scanlineStrength(), "uConvergence", s.convergence(), "uHalation", s.halation(),
                "uHalationRadius", s.halationRadius(), "uCurvature", s.curvature());
        expected.forEach((uniform, value) -> {
            assertTrue(CrtFilterPass.FRAGMENT_SHADER_GLSL.contains(uniform));
            assertEquals(Float.floatToIntBits(value),
                    Float.floatToIntBits(Float.parseFloat(values.get("crt_" + uniform))), uniform);
        });
        assertFalse(values.get("crt_uConvergence").contains("E"));
    }

    @Test
    void nodeEditorBlocksCyclesAndSavesValidGraphsAsVJava(@TempDir Path dir) throws IOException {
        PostFxNodeEditor editor = new PostFxNodeEditor();
        editor.layout(new Rect2f(0, 0, 900, 500));
        String blur = editor.addNode(PostFxNodeEditor.Kind.BLUR, 220, 40);
        String blend = editor.addNode(PostFxNodeEditor.Kind.BLEND, 420, 120);
        drag(editor, "scene", blur, 0);
        drag(editor, blur, blend, 0);
        Path file = dir.resolve("fx.vjava");
        assertFalse(editor.save(file), "unverbundene Eingänge sind ungültig");
        assertFalse(Files.exists(file));

        drag(editor, blend, blur, 0);
        assertEquals("scene", editor.inputOf(blur, 0), "Zyklus blockiert, Graph unverändert");
        assertTrue(editor.message().contains("Zyklus"), editor.message());
        String lut = editor.addNode(PostFxNodeEditor.Kind.LUT, 220, 240);
        drag(editor, lut, lut, 0);
        assertNull(editor.inputOf(lut, 0));
        drag(editor, blend, lut, 0);
        drag(editor, "scene", blend, 1);
        drag(editor, lut, "backbuffer", 0);
        assertEquals(List.of(), editor.validate());
        assertTrue(editor.save(file));

        StringBuilder dsl = new StringBuilder();
        defines(file).values().forEach(v -> dsl.append(v, 1, v.length() - 1).append('\n'));
        try (PostFxComposer composer = PostFxComposer.parse(dsl.toString(), 32, 32,
                new PostFxComposer.CountingAllocator(),
                EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F))) {
            assertEquals(List.of(blur, blend, lut), composer.passOrder());
        }
    }

    private static void drag(PostFxNodeEditor editor, String from, String to, int port) {
        Rect2f a = editor.outputPort(from);
        Rect2f b = editor.inputPort(to, port);
        editor.dispatchMouseDown(a.x() + a.width() / 2, a.y() + a.height() / 2, 0);
        editor.dispatchMouseMove(b.x() + b.width() / 2, b.y() + b.height() / 2);
        editor.dispatchMouseUp(b.x() + b.width() / 2, b.y() + b.height() / 2, 0);
    }

    private static Map<String, String> defines(Path file) throws IOException {
        Map<String, String> out = new LinkedHashMap<>();
        for (VJavaAst.SetVarStatement s : VJavaParser.parse(file).defaultVariables()) {
            out.put(s.varName(), s.expression());
        }
        return out;
    }
}
