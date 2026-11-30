package de.swfdtf.xr;

import de.swfdtf.core.BlockingLoopFrameDriver;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stereo-Renderpfad mit Multiview/Layered ({@code #6024}): Draw-Calls im XR-Modus gegenüber Mono, getrennte
 * Projektionen je Auge und Gleichheit zum naiven Per-Eye-Pfad.
 */
class StereoRendererTest {

    private static List<StereoMesh> scene(int count) {
        Random random = new Random(6024);
        List<StereoMesh> meshes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float[] p = new float[9];
            for (int v = 0; v < 3; v++) {
                p[v * 3] = random.nextFloat() * 4f - 2f;
                p[v * 3 + 1] = 0.5f + random.nextFloat() * 2f;
                p[v * 3 + 2] = -2f - random.nextFloat() * 8f;
            }
            meshes.add(new StereoMesh(i, p));
        }
        return meshes;
    }

    private static float[] monoViewProjection() {
        XrFov fov = new XrFov(-0.87f, 0.87f, 0.84f, -0.96f);
        return StereoRenderer.multiply(StereoRenderer.projectionFromFov(fov, 0.05f, 100f),
                StereoRenderer.viewFromPose(XrPose.at(0, 1.6f, 0)));
    }

    @Test
    void xrModeDrawCallsRiseLessThanTenPercentOverMono() {
        List<StereoMesh> meshes = scene(250);
        HeadlessStereoBackend monoBackend = new HeadlessStereoBackend(true, true);
        StereoRenderer mono = new StereoRenderer(monoBackend, StereoMode.MULTIVIEW);
        int frames = 90;
        for (int i = 0; i < frames; i++) {
            mono.renderMono(meshes, monoViewProjection());
        }
        double monoPerFrame = (double) monoBackend.drawCalls() / frames;

        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        HeadlessStereoBackend xrBackend = new HeadlessStereoBackend(true, true);
        StereoRenderer stereo = new StereoRenderer(xrBackend, StereoMode.MULTIVIEW);
        XrSession[] holder = new XrSession[1];
        holder[0] = new XrSession(runtime, "Draw-Call-Vergleich", (frame, views, image) -> {
            StereoFrameStats stats = stereo.renderStereo(meshes, views, 0.05f, 100f);
            assertEquals(StereoMode.MULTIVIEW, stats.mode());
            if (frame == frames - 1) {
                holder[0].requestExit();
            }
        });
        holder[0].run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));
        double xrPerFrame = (double) xrBackend.drawCalls() / holder[0].renderedFrames();

        assertEquals(250.0, monoPerFrame);
        assertTrue(xrPerFrame < monoPerFrame * 1.10,
                "XR " + xrPerFrame + " Draw-Calls/Frame vs. Mono " + monoPerFrame);
        assertEquals(0, runtime.errorCount());
    }

    @Test
    void layeredFallbackKeepsDrawCallsAndPerEyeDoublesThem() {
        List<StereoMesh> meshes = scene(100);
        List<XrView> views = new SimulatedXrRuntimeViews().views();
        StereoRenderer layered = new StereoRenderer(new HeadlessStereoBackend(false, true), StereoMode.MULTIVIEW);
        assertEquals(StereoMode.LAYERED, layered.mode());
        assertEquals(100, layered.renderStereo(meshes, views, 0.05f, 100f).drawCalls());

        StereoRenderer perEye = new StereoRenderer(new HeadlessStereoBackend(false, false), StereoMode.MULTIVIEW);
        assertEquals(StereoMode.PER_EYE, perEye.mode());
        assertEquals(200, perEye.renderStereo(meshes, views, 0.05f, 100f).drawCalls());
        assertThrows(IllegalArgumentException.class,
                () -> new StereoRenderer(new HeadlessStereoBackend(true, true), StereoMode.MONO));
    }

    @Test
    void singlePassPathsMatchPerEyeReferenceWithSeparateProjections() {
        List<StereoMesh> meshes = scene(40);
        List<XrView> views = new SimulatedXrRuntimeViews().views();
        HeadlessStereoBackend reference = new HeadlessStereoBackend(false, false);
        new StereoRenderer(reference, StereoMode.PER_EYE).renderStereo(meshes, views, 0.05f, 100f);
        for (StereoMode mode : List.of(StereoMode.MULTIVIEW, StereoMode.LAYERED)) {
            HeadlessStereoBackend backend = new HeadlessStereoBackend(true, true);
            new StereoRenderer(backend, mode).renderStereo(meshes, views, 0.05f, 100f);
            for (int eye = 0; eye < 2; eye++) {
                List<float[]> expected = reference.layerVertices(eye);
                List<float[]> actual = backend.layerVertices(eye);
                assertEquals(expected.size(), actual.size());
                for (int i = 0; i < expected.size(); i++) {
                    assertArrayEquals(expected.get(i), actual.get(i), 1e-6f, mode + " Auge " + eye);
                }
            }
        }
        HeadlessStereoBackend backend = new HeadlessStereoBackend(true, true);
        StereoMesh probe = new StereoMesh(0, new float[] {0f, 1.6f, -2f});
        new StereoRenderer(backend, StereoMode.MULTIVIEW).renderStereo(List.of(probe), views, 0.05f, 100f);
        float leftX = backend.layerVertices(0).get(0)[0];
        float rightX = backend.layerVertices(1).get(0)[0];
        assertTrue(leftX > rightX + 0.01f, "Stereo-Disparität fehlt: " + leftX + " / " + rightX);
    }

    @Test
    void projectionFromFovMapsNearAndFarPlanes() {
        XrFov fov = new XrFov(-0.7f, 0.7f, 0.7f, -0.7f);
        float[] p = StereoRenderer.projectionFromFov(fov, 0.1f, 50f);
        assertEquals(-1f, clipZ(p, -0.1f), 1e-5f);
        assertEquals(1f, clipZ(p, -50f), 1e-4f);
        float[] view = StereoRenderer.viewFromPose(new XrPose(1, 2, 3, 0, (float) Math.sin(Math.PI / 4), 0,
                (float) Math.cos(Math.PI / 4)));
        // Augenposition muss auf den Ursprung abgebildet werden
        assertEquals(0f, view[0] * 1 + view[4] * 2 + view[8] * 3 + view[12], 1e-5f);
        assertEquals(0f, view[1] * 1 + view[5] * 2 + view[9] * 3 + view[13], 1e-5f);
        assertEquals(0f, view[2] * 1 + view[6] * 2 + view[10] * 3 + view[14], 1e-5f);
    }

    private static float clipZ(float[] m, float z) {
        return (m[10] * z + m[14]) / (m[11] * z + m[15]);
    }

    /** Liefert die Augen-Ansichten der Referenz-Laufzeit für einen laufenden Frame. */
    private static final class SimulatedXrRuntimeViews {

        List<XrView> views() {
            SimulatedXrRuntime runtime = new SimulatedXrRuntime();
            long instance = runtime.createInstance("views", List.of());
            long session = runtime.createSession(instance, runtime.getSystem(instance).systemId());
            runtime.pollEvent(session);
            runtime.pollEvent(session);
            runtime.beginSession(session);
            return runtime.locateViews(session, 0L);
        }
    }
}
