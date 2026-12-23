package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.SceneEnergyMeter;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** CPU-Joule pro Szene aus der Kernel-Abrechnung, lokal auf Apple Silicon ({@code #5612}). */
class SceneEnergyMeterGpuTest {

    @Test
    void joulesPerSceneSpreadStaysBelowTenPercent(@TempDir Path dir) throws Exception {
        assumeTrue(SceneEnergyMeter.isSupported(), "nur macOS arm64");
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    "Eins."
                    "Zwei."
                    "Drei."
                    "Vier."
                    return
                """);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        RenderDevice device = new Gl33RenderDevice();
        RenderTarget target = device.createRenderTarget(640, 360, RenderTargetFormat.RGBA8);
        RenderCommandBuffer commands = new RenderCommandBuffer();
        commands.clear(0.1f, 0.1f, 0.1f, 1.0f);
        commands.drawTriangles(new float[] {
            -1, -1, 0, 0, 0.5f, 1,  1, -1, 0, 0.5f, 0, 1,  0, 1, 0.5f, 0, 0, 1});
        Runnable scene = () -> {
            session.start();
            for (int line = 0; line < 4; line++) {
                for (int frame = 0; frame < 60; frame++) {
                    session.update(1.0 / 60.0);
                    device.submit(commands, target);
                }
                session.advance();
            }
        };
        SceneEnergyMeter.Report report = new SceneEnergyMeter().measure(scene, 3, 10);
        System.out.println("Energie: " + report.summary() + " " + report.joules());
        assertTrue(report.meanJoules() > 0.01, report.summary());
        assertTrue(report.relativeStdDev() < 0.10, report.summary());
    }
}
