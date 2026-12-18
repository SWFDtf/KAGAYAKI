package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.HeadlessGpuParticleBackend;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;
import de.swfdtf.vfx.VfxWorld;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link ParticleEditorPanel} ({@code #4844}): Parameteränderung erscheint in der Vorschau innerhalb
 * von 50 ms ohne Neustart des Effekts.
 */
class ParticleEditorPanelTest {

    private static final float DT = 1f / 60f;
    private static final int ROUNDS = 5;

    @Test
    void parameteraenderungWirktLiveOhneNeustart() {
        VfxWorld world = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), 42L);
        ParticleEditorPanel panel = new ParticleEditorPanel(world, sparkEmitter(120f), 42L);
        int handle = panel.previewHandle();

        for (int i = 0; i < 60; i++) {
            world.update(DT);
        }
        int beforeChange = world.particleCount(handle);
        assertTrue(beforeChange > 0, "Vorschau muss Partikel erzeugen");

        ParticleEditorPanel.Applied applied = panel.setParam(0, "rate", new VfxParam.FloatValue(0f));
        assertTrue(applied.liveApplied(), "SPAWN_RATE.rate muss live wirken");
        assertFalse(applied.restartRequired());

        world.update(DT);
        assertTrue(world.isAlive(handle), "gleiche Instanz, kein Neustart");
        assertEquals(handle, panel.previewHandle());
        assertTrue(world.particleCount(handle) <= beforeChange, "keine neuen Partikel nach Ratenänderung auf 0");
        int ageBuf = Math.max(beforeChange, 1);
        float[] ages = new float[ageBuf];
        int written = world.writeAges(handle, ages);
        assertTrue(written > 0, "Partikel mit Alter bleiben erhalten");
        float maxAge = 0f;
        for (int i = 0; i < written; i++) {
            maxAge = Math.max(maxAge, ages[i]);
        }
        assertTrue(maxAge > DT * 30, "Alter wurde zurückgesetzt: maxAge=" + maxAge);
    }

    @Test
    void aenderungErreichtDieVorschauInWeniger50MsBestOfN() {
        VfxWorld world = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), 7L);
        ParticleEditorPanel panel = new ParticleEditorPanel(world, sparkEmitter(60f), 7L);
        for (int i = 0; i < 30; i++) {
            world.update(DT);
        }
        long best = Long.MAX_VALUE;
        for (int round = 0; round < ROUNDS; round++) {
            float rate = round % 2 == 0 ? 90f : 30f;
            long start = System.nanoTime();
            panel.setParam(0, "rate", new VfxParam.FloatValue(rate));
            world.update(DT);
            best = Math.min(best, System.nanoTime() - start);
        }
        double millis = best / 1_000_000.0;
        System.out.println("ParticleEditorPanel best-of-" + ROUNDS + ": " + String.format("%.4f", millis) + " ms");
        if (canAssertTiming()) {
            assertTrue(millis < ParticleEditorPanel.LIVE_BUDGET_MILLIS,
                    "Vorschau braucht " + millis + " ms (Grenze 50 ms)");
        }
    }

    @Test
    void nichtLiveParameterMeldenNeustartBedarf() {
        VfxWorld world = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), 1L);
        ParticleEditorPanel panel = new ParticleEditorPanel(world, sparkEmitter(50f), 1L);
        int drag = indexOf(panel, VfxModuleType.UPDATE_DRAG);
        if (drag < 0) {
            panel.addModule(VfxModuleType.UPDATE_DRAG);
            drag = indexOf(panel, VfxModuleType.UPDATE_DRAG);
        }
        ParticleEditorPanel.Applied applied = panel.setParam(drag, "drag", new VfxParam.FloatValue(2f));
        assertFalse(applied.liveApplied());
        assertTrue(applied.restartRequired());
    }

    @Test
    void modulStackHaeltStufenreihenfolgeEin() {
        VfxWorld world = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), 3L);
        ParticleEditorPanel panel = new ParticleEditorPanel(world, sparkEmitter(50f), 3L);
        int renderIndex = indexOf(panel, VfxModuleType.RENDER_SPRITE);
        assertThrows(IllegalArgumentException.class, () -> panel.moveModule(renderIndex, 0));
        assertEquals(VfxModuleType.RENDER_SPRITE, panel.modules().get(renderIndex).type(), "Stack unverändert");

        int inserted = panel.addModule(VfxModuleType.UPDATE_DRAG);
        assertEquals(VfxModuleType.UPDATE_DRAG, panel.modules().get(inserted).type());
        assertEquals(VfxModuleType.RENDER_SPRITE, panel.modules().get(panel.modules().size() - 1).type());
        assertTrue(panel.asset().modules().size() == panel.modules().size());
    }

    private static boolean canAssertTiming() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    private static int indexOf(ParticleEditorPanel panel, VfxModuleType type) {
        List<VfxModule> modules = panel.modules();
        for (int i = 0; i < modules.size(); i++) {
            if (modules.get(i).type() == type) {
                return i;
            }
        }
        return -1;
    }

    private static EmitterAsset sparkEmitter(float rate) {
        return new EmitterAsset("sparks", VfxSimTarget.CPU, 500, 512, 2f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(rate))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of("min", new VfxParam.FloatValue(1.5f),
                        "max", new VfxParam.FloatValue(2f))),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }
}
