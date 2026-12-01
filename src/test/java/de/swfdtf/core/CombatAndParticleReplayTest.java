package de.swfdtf.core;

import de.swfdtf.gameplay.ActionDispatcher;
import de.swfdtf.gameplay.CombatEngine;
import de.swfdtf.gameplay.CombatEvent;
import de.swfdtf.gameplay.CombatMode;
import de.swfdtf.gameplay.Combatant;
import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.HeadlessGpuParticleBackend;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;
import de.swfdtf.vfx.VfxWorld;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deterministische PRNG-Seed-Replay-Tests für Kampf- und Partikelsysteme ({@code #3242}).
 */
class CombatAndParticleReplayTest {

    @Test
    void combatAndParticlesReplayProducesBitIdenticalChecksumsAcrossVariableFrameRates() {
        long seed = 3242_777L;
        int ticks = 600;

        DeterministicReplayHarness.ReplayArtifact recorded = DeterministicReplayHarness.recordRun(
                seed, ticks, DeterministicReplayHarness.defaultCombatScript());

        DeterministicReplayHarness.ReplayArtifact replay60Hz = DeterministicReplayHarness.replayRun(
                recorded.streamBytes(), new long[]{16_666_667L});
        DeterministicReplayHarness.ReplayArtifact replay144Hz = DeterministicReplayHarness.replayRun(
                recorded.streamBytes(), new long[]{6_944_444L});
        DeterministicReplayHarness.ReplayArtifact replayJitter = DeterministicReplayHarness.replayRun(
                recorded.streamBytes(), new long[]{3_333_333L, 50_000_000L, 11_111_111L, 25_000_000L});

        assertTrue(DeterministicReplayHarness.verifyBitIdentical(recorded, replay60Hz));
        assertTrue(DeterministicReplayHarness.verifyBitIdentical(recorded, replay144Hz));
        assertTrue(DeterministicReplayHarness.verifyBitIdentical(recorded, replayJitter));
        assertEquals(ticks, replay60Hz.tickHashes().length);
        assertArrayEquals(recorded.tickHashes(), replayJitter.tickHashes());

        // Unterschiedlicher Seed darf nicht dieselbe Checksumme ergeben
        DeterministicReplayHarness.ReplayArtifact otherSeed = DeterministicReplayHarness.recordRun(
                seed + 1L, ticks, DeterministicReplayHarness.defaultCombatScript());
        assertNotEquals(recorded.finalChecksum(), otherSeed.finalChecksum());
        assertNotEquals(recorded.rollingChecksum(), otherSeed.rollingChecksum());

        System.out.printf("REPLAY #3242: arch=%s seed=%d ticks=%d final=%016x rolling=%016x%n",
                recorded.osArch(), seed, ticks, recorded.finalChecksum(), recorded.rollingChecksum());
        // Architektur-übergreifende Golden-Checksummen: aufgezeichnet auf aarch64 (Apple M3), geprüft u. a.
        // auf x86_64 (CI-Linux-Runner) — gleiche Werte belegen identische Endzustände über CPU-Architekturen.
        assertEquals(0x26c9f35a860cf492L, recorded.finalChecksum(), "Golden-Endzustand (aarch64-Referenz)");
        assertEquals(0x28caf94ae09dc65aL, recorded.rollingChecksum(), "Golden-Rolling-Hash (aarch64-Referenz)");
    }

    @Test
    void gameplayCombatEngineAndVfxWorldReplayProducesIdenticalFinalChecksums() {
        long seed = 987654321L;
        long hash1 = runRealCombatAndVfxAndHash(seed);
        long hash2 = runRealCombatAndVfxAndHash(seed);
        long hashDifferentSeed = runRealCombatAndVfxAndHash(seed + 1L);

        assertEquals(hash1, hash2);
        assertNotEquals(hash1, hashDifferentSeed);
    }

    @Test
    void interpreterOnlyChildJvmMatchesJitReplayChecksum() throws IOException, InterruptedException {
        DeterministicReplayHarness.ReplayArtifact inProcess = DeterministicReplayHarness.recordRun(
                3242L, 600, DeterministicReplayHarness.defaultCombatScript());

        String javaExe = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        Process process = new ProcessBuilder(
                javaExe,
                "-Xint",
                "-cp", classpath,
                DeterministicReplayHarness.class.getName(),
                "3242",
                "600"
        ).redirectErrorStream(true).start();

        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Child-JVM-Timeout");
        assertEquals(0, process.exitValue(), "Child-JVM-Fehler:\n" + output);

        String expectedFinal = String.format("final=%016x", inProcess.finalChecksum());
        String expectedRolling = String.format("rolling=%016x", inProcess.rollingChecksum());
        assertTrue(output.contains(expectedFinal), "Erwartet " + expectedFinal + " in: " + output);
        assertTrue(output.contains(expectedRolling), "Erwartet " + expectedRolling + " in: " + output);
    }

    @Test
    void tamperedSeedOrPrngDesyncInReplayStreamIsDetected() {
        DeterministicReplayHarness.ReplayArtifact recorded = DeterministicReplayHarness.recordRun(
                3242L, 60, DeterministicReplayHarness.defaultCombatScript());
        InputReplayStream parsed = InputReplayStream.fromBytes(recorded.streamBytes());

        // Erzeuge Stream mit falschem Seed, aber gleichen Events -> PRNG-Desync wird hart erkannt
        InputReplayStream tampered = new InputReplayStream(recorded.seed() + 99L);
        for (InputReplayStream.Event e : parsed.events()) {
            tampered.append(e);
        }
        tampered.completeTick(parsed.tickCount() - 1);

        assertThrows(IllegalStateException.class, () ->
                DeterministicReplayHarness.replayRun(tampered.toBytes(), new long[]{16_666_667L}));
    }

    @Test
    void replayHarnessPassesDeterministicMathGuard() throws IOException {
        Path classesDir = Path.of(DeterministicReplayHarness.class.getProtectionDomain()
                .getCodeSource().getLocation().getPath());
        Path mainClass = classesDir.resolve("de/swfdtf/core/DeterministicReplayHarness.class");
        Path simClass = classesDir.resolve("de/swfdtf/core/DeterministicReplayHarness$CombatParticleSimulation.class");

        assertTrue(DeterministicMathGuard.scan(java.nio.file.Files.readAllBytes(mainClass)).isEmpty());
        assertTrue(DeterministicMathGuard.scan(java.nio.file.Files.readAllBytes(simClass)).isEmpty());
    }

    private static long runRealCombatAndVfxAndHash(long seed) {
        ActionDispatcher dispatcher = new ActionDispatcher()
                .register("slash", (ctx, action) -> {
                    Combatant target = ctx.combatant(action.targetId());
                    int bonus = ctx.random(action).nextInt(15);
                    boolean crit = ctx.random(action).nextInt(10) < 2;
                    long dmg = 18L + bonus + (crit ? 12L : 0L);
                    ctx.dealDamage(action, target, dmg, crit);
                })
                .register("spark", (ctx, action) -> {
                    Combatant target = ctx.combatant(action.targetId());
                    long dmg = 22L + ctx.random(action).nextInt(10);
                    ctx.dealDamage(action, target, dmg, false);
                    ctx.applyStatus(action, target, "burn");
                });

        List<Combatant> combatants = List.of(
                new Combatant("hero", 0, 220, 25, 10, 120),
                new Combatant("mage", 0, 180, 30, 8, 105),
                new Combatant("slimeA", 1, 200, 18, 6, 95),
                new Combatant("slimeB", 1, 210, 20, 7, 110)
        );
        CombatEngine.ActionSelector selector = (ctx, actor) -> {
            String target = actor.team() == 0 ? "slimeA" : "hero";
            if (ctx.combatant(target).hp() <= 0) {
                target = actor.team() == 0 ? "slimeB" : "mage";
            }
            String skill = (actor.actionCount() & 1) == 0 ? "slash" : "spark";
            return new CombatEngine.Intent(skill, target);
        };

        CombatEngine engine = new CombatEngine(CombatMode.ATB, seed, dispatcher, selector, combatants);
        CombatEngine.CombatResult result = engine.run(24);

        EmitterAsset emitter = new EmitterAsset(
                "combat-sparks",
                VfxSimTarget.CPU,
                500,
                128,
                1.5f,
                true,
                List.of(
                        VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(60.0f))),
                        VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of("min", new VfxParam.FloatValue(0.3f),
                                "max", new VfxParam.FloatValue(0.9f))),
                        VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                        VfxModule.of(VfxModuleType.RENDER_SPRITE)
                )
        );
        VfxWorld vfx = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), seed);
        int handle = vfx.spawn(emitter, 10.0f, 20.0f, 0.0f);
        for (int i = 0; i < 90; i++) {
            vfx.update(1.0f / 60.0f);
        }
        int alive = vfx.particleCount(handle);
        float[] renderData = new float[alive * 8];
        int written = vfx.writeRenderData(handle, renderData);

        ByteBuffer buf = ByteBuffer.allocate(
                8 + result.events().size() * 16 + result.finalHp().size() * 8 + 4 + written * 8 * 4
        ).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(result.winningTeam());
        buf.putInt(result.actions());
        for (CombatEvent ev : result.events()) {
            buf.putLong(ev.damage());
            buf.putInt(ev.critical() ? 1 : 0);
            buf.putInt((int) ev.targetHpAfter());
        }
        for (Long hp : result.finalHp().values()) {
            buf.putLong(hp);
        }
        buf.putInt(written);
        for (int i = 0; i < written * 8; i++) {
            buf.putFloat(renderData[i]);
        }
        byte[] all = buf.array();
        return Xxh3.hash64(all, 0, buf.position(), seed);
    }
}
