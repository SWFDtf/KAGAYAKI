package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.NativeGlRenderDevice;
import de.swfdtf.core.RenderBackendSwitcher;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Wechsel Software-Backend ↔ echtes OpenGL mitten in einer laufenden Skriptszene ({@code #5613}, ohne Vulkan). */
class RenderBackendSwitchGpuTest {

    @Test
    void switchesBothWaysWithoutLosingSceneState(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    "Eins."
                    "Zwei."
                    "Und drei."
                    return
                """);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.start();
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            RenderBackendSwitcher switcher = new RenderBackendSwitcher(new Gl33RenderDevice(), device -> {
                if (device instanceof NativeGlRenderDevice nativeDevice) {
                    nativeDevice.dispose();
                }
            });
            switcher.createTarget("scene", 64, 64, RenderTargetFormat.RGBA8);
            byte[] first = frame(switcher, session);

            session.advance();
            byte[] beforeSwitch = frame(switcher, session);
            switcher.switchTo(NativeGlRenderDevice::new);
            assertArrayEquals(beforeSwitch, switcher.target("scene").toRgba8(), "Inhalt verloren");
            assertEquals("GL33-native", switcher.device().backendName());
            assertEquals("Zwei.", session.getRuntime().getActiveDialogue().interpolatedText());
            assertArrayEquals(beforeSwitch, frame(switcher, session), "GL zeichnet die Szene anders");

            session.advance();
            byte[] third = frame(switcher, session);
            switcher.switchTo(Gl33RenderDevice::new);
            assertArrayEquals(third, frame(switcher, session));
            assertEquals("Und drei.", session.getRuntime().getActiveDialogue().interpolatedText());
            assertEquals(false, java.util.Arrays.equals(first, third));
            gl.assertNoGlError();
        }
    }

    /** Zeichnet einen vom Skriptzustand abhängigen Balken. */
    private static byte[] frame(RenderBackendSwitcher switcher, ScriptSession session) {
        float right = -1.0f + session.getRuntime().getActiveDialogue().interpolatedText().length() * 0.25f;
        RenderCommandBuffer commands = new RenderCommandBuffer();
        commands.clear(0.0f, 0.0f, 0.0f, 1.0f);
        commands.drawTriangles(new float[] {
            -1, -0.5f, 1, 1, 0, 1,  right, -0.5f, 1, 1, 0, 1,  right, 0.5f, 1, 1, 0, 1,
            -1, -0.5f, 1, 1, 0, 1,  right, 0.5f, 1, 1, 0, 1,  -1, 0.5f, 1, 1, 0, 1});
        RenderDevice device = switcher.device();
        device.submit(commands, switcher.target("scene"));
        return switcher.target("scene").toRgba8();
    }
}
