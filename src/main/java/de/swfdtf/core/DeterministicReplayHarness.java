package de.swfdtf.core;

import de.swfdtf.math.KagayakiMath2D;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Deterministisches PRNG-Seed-Replay-Harness für Kampf- und Partikelsysteme ({@code #3242}).
 *
 * <p>Zeichnet Spieler-Inputs, Choices und alle PRNG-Abrufe über {@link DeterministicGameLoop} im kompakten
 * {@code KIR1}-Format ({@link InputReplayStream}) auf und verifiziert beim erneuten Abspielen bit-identische
 * {@link Xxh3}- und {@link RollingStateHasher}-Zustands-Checksummen unabhängig von Render-Framerate und
 * JIT-/Interpreter-Modus.</p>
 */
@Deterministic
public final class DeterministicReplayHarness {

    /** Eingabeaktion: normaler Angriff. */
    public static final int ACTION_ATTACK = 1;
    /** Eingabeaktion: Spezial-Skill mit Partikel-Burst. */
    public static final int ACTION_SKILL = 2;
    /** Eingabeaktion: Verteidigungshaltung. */
    public static final int ACTION_DEFEND = 3;
    /** Eingabeaktion: Heiltrank. */
    public static final int ACTION_ITEM = 4;

    private static final int TICK_RATE = 60;
    private static final int MAX_TICKS_PER_FRAME = 16;

    /**
     * Ergebnis eines aufgenommenen oder wiedergegebenen Replay-Laufs.
     *
     * @param seed            verwendeter PRNG-Seed
     * @param streamBytes     serialisierter {@code KIR1}-Replay-Stream
     * @param tickHashes      {@link Xxh3}-64-Zustandshashes nach jedem Tick
     * @param finalChecksum   abschließender {@link Xxh3}-64-Hash des Endzustands
     * @param rollingChecksum abschließender {@link RollingStateHasher}-Hash über alle Ticks
     * @param osArch          Systemarchitektur des ausführenden Rechners ({@code os.arch})
     */
    public record ReplayArtifact(
            long seed,
            byte[] streamBytes,
            long[] tickHashes,
            long finalChecksum,
            long rollingChecksum,
            String osArch
    ) {

        /**
         * Defensiv kopierter Konstruktor.
         *
         * @param seed            PRNG-Seed
         * @param streamBytes     Stream-Bytes
         * @param tickHashes      Tick-Hashes
         * @param finalChecksum   Endzustand-Checksumme
         * @param rollingChecksum rollierende Checksumme
         * @param osArch          Architekturkennung
         */
        public ReplayArtifact {
            streamBytes = streamBytes != null ? streamBytes.clone() : new byte[0];
            tickHashes = tickHashes != null ? tickHashes.clone() : new long[0];
            osArch = osArch != null ? osArch : "unknown";
        }
    }

    /**
     * Deterministische Kampf- und Partikelsimulation ohne Heap-Collection-Iteration oder plattformabhängige
     * {@code Math.sin}/{@code Math.cos}-Intrinsics (nutzt {@link KagayakiMath2D}).
     */
    @Deterministic
    public static final class CombatParticleSimulation implements DeterministicGameLoop.Simulation {

        private static final int ACTOR_COUNT = 4;
        private static final int MAX_PARTICLES = 128;

        private final int[] hp = new int[]{320, 280, 350, 300};
        private final int[] mp = new int[]{80, 80, 60, 60};
        private final int[] guardTicks = new int[ACTOR_COUNT];
        private final int[] atk = new int[]{32, 28, 34, 30};

        private final double[] px = new double[MAX_PARTICLES];
        private final double[] py = new double[MAX_PARTICLES];
        private final double[] pvx = new double[MAX_PARTICLES];
        private final double[] pvy = new double[MAX_PARTICLES];
        private final double[] plife = new double[MAX_PARTICLES];
        private int particleCount;

        private final RollingStateHasher rollingHasher = new RollingStateHasher();
        private final long[] entityScratch = new long[ACTOR_COUNT * 2 + 2];
        private long rngAuditAccum;
        private long lastTickHash;

        /**
         * Erzeugt die Simulation mit frischem Ausgangszustand.
         */
        public CombatParticleSimulation() {
            rollingHasher.putVariable("actors", ACTOR_COUNT);
        }

        @Override
        public void step(DeterministicGameLoop.TickContext context) {
            long tick = context.tick();
            double dt = context.tickSeconds();

            for (int i = 0; i < ACTOR_COUNT; i++) {
                if (guardTicks[i] > 0) {
                    guardTicks[i]--;
                }
            }

            List<InputReplayStream.Event> inputs = context.inputs();
            int choice = context.choice();
            for (int i = 0; i < inputs.size(); i++) {
                InputReplayStream.Event ev = inputs.get(i);
                int actorIdx = Math.floorMod(ev.inputValue(), ACTOR_COUNT);
                int targetIdx = choice >= 0
                        ? Math.floorMod(choice, ACTOR_COUNT)
                        : (actorIdx < 2 ? 2 + (actorIdx % 2) : actorIdx % 2);
                resolveAction(context, ev.action(), actorIdx, targetIdx);
            }

            // Periodische Kampf-Regeneration und Umgebungsfunken über den deterministischen PRNG
            if ((tick & 7L) == 0L) {
                rngAuditAccum ^= context.nextLong();
                spawnBurst(context, 480.0, 260.0, 3, 95.0);
            }

            updateParticles(dt);

            for (int i = 0; i < ACTOR_COUNT; i++) {
                entityScratch[i * 2] = ((long) hp[i] << 32) | (mp[i] & 0xFFFFFFFFL);
                entityScratch[i * 2 + 1] = guardTicks[i];
            }
            entityScratch[ACTOR_COUNT * 2] = particleCount;
            entityScratch[ACTOR_COUNT * 2 + 1] = rngAuditAccum;
            rollingHasher.putVariable("pCount", particleCount);
            lastTickHash = rollingHasher.tick(tick, (tick << 4) ^ Math.max(0, choice), rngAuditAccum,
                    entityScratch, entityScratch.length);
        }

        private void resolveAction(
                DeterministicGameLoop.TickContext context,
                int action,
                int actorIdx,
                int targetIdx
        ) {
            if (hp[actorIdx] <= 0) {
                return;
            }
            switch (action) {
                case ACTION_ATTACK -> {
                    int roll = context.nextInt(100);
                    boolean crit = roll < 22;
                    int dmg = atk[actorIdx] + context.nextInt(12);
                    if (crit) {
                        dmg = (dmg * 3) / 2;
                    }
                    if (guardTicks[targetIdx] > 0) {
                        dmg = Math.max(1, dmg / 2);
                    }
                    hp[targetIdx] = Math.max(0, hp[targetIdx] - dmg);
                    spawnBurst(context, 300.0 + targetIdx * 120.0, 240.0, crit ? 10 : 5, crit ? 220.0 : 140.0);
                }
                case ACTION_SKILL -> {
                    if (mp[actorIdx] >= 12) {
                        mp[actorIdx] -= 12;
                        int dmg = atk[actorIdx] * 2 + context.nextInt(20);
                        if (guardTicks[targetIdx] > 0) {
                            dmg = Math.max(1, (dmg * 2) / 3);
                        }
                        hp[targetIdx] = Math.max(0, hp[targetIdx] - dmg);
                        spawnBurst(context, 300.0 + targetIdx * 120.0, 200.0, 14, 260.0);
                    }
                }
                case ACTION_DEFEND -> {
                    guardTicks[actorIdx] = 12;
                    mp[actorIdx] = Math.min(100, mp[actorIdx] + 4);
                }
                case ACTION_ITEM -> {
                    int heal = 25 + context.nextInt(16);
                    hp[actorIdx] = Math.min(400, hp[actorIdx] + heal);
                    spawnBurst(context, 300.0 + actorIdx * 120.0, 280.0, 6, 110.0);
                }
                default -> {
                }
            }
        }

        private void spawnBurst(
                DeterministicGameLoop.TickContext context,
                double originX,
                double originY,
                int count,
                double baseSpeed
        ) {
            for (int i = 0; i < count; i++) {
                if (particleCount >= MAX_PARTICLES) {
                    // Ältesten Partikel deterministisch ersetzen
                    shiftRemove(0);
                }
                double angle = (context.nextInt(3600) / 3600.0) * (2.0 * Math.PI);
                double speed = baseSpeed * (0.5 + (context.nextInt(1000) / 1000.0));
                int idx = particleCount++;
                px[idx] = originX;
                py[idx] = originY;
                pvx[idx] = KagayakiMath2D.cos(angle) * speed;
                pvy[idx] = KagayakiMath2D.sin(angle) * speed;
                plife[idx] = 0.45 + (context.nextInt(500) / 1000.0);
            }
        }

        private void updateParticles(double dt) {
            int i = 0;
            while (i < particleCount) {
                plife[i] -= dt;
                if (plife[i] <= 0.0) {
                    shiftRemove(i);
                    continue;
                }
                pvy[i] += 180.0 * dt;
                pvx[i] *= 0.985;
                pvy[i] *= 0.985;
                px[i] += pvx[i] * dt;
                py[i] += pvy[i] * dt;
                i++;
            }
        }

        private void shiftRemove(int idx) {
            int last = particleCount - 1;
            if (idx < last) {
                System.arraycopy(px, idx + 1, px, idx, last - idx);
                System.arraycopy(py, idx + 1, py, idx, last - idx);
                System.arraycopy(pvx, idx + 1, pvx, idx, last - idx);
                System.arraycopy(pvy, idx + 1, pvy, idx, last - idx);
                System.arraycopy(plife, idx + 1, plife, idx, last - idx);
            }
            particleCount = last;
        }

        @Override
        public byte[] snapshot() {
            int cap = 4 * ACTOR_COUNT * 3 + 4 + 8 + particleCount * 5 * 8;
            ByteBuffer buf = ByteBuffer.allocate(cap).order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < ACTOR_COUNT; i++) {
                buf.putInt(hp[i]);
                buf.putInt(mp[i]);
                buf.putInt(guardTicks[i]);
            }
            buf.putInt(particleCount);
            buf.putLong(rngAuditAccum);
            for (int i = 0; i < particleCount; i++) {
                buf.putDouble(px[i]);
                buf.putDouble(py[i]);
                buf.putDouble(pvx[i]);
                buf.putDouble(pvy[i]);
                buf.putDouble(plife[i]);
            }
            return buf.array();
        }

        /**
         * Rollierender Hash des zuletzt ausgeführten Ticks.
         *
         * @return 64-Bit-Hash
         */
        public long rollingChecksum() {
            return lastTickHash;
        }

        /**
         * Aktuelle Anzahl lebender Partikel.
         *
         * @return Partikelzahl
         */
        public int particleCount() {
            return particleCount;
        }
    }

    private DeterministicReplayHarness() {
    }

    /**
     * Erstellt ein deterministisches Standard-Kampfskript für
     * {@link #recordRun(long, int, DeterministicGameLoop.LiveInput)}.
     *
     * @return reproduzierbare Input-Quelle
     */
    public static DeterministicGameLoop.LiveInput defaultCombatScript() {
        return (tick, stream) -> {
            if (tick % 5 == 0) {
                int actor = (int) ((tick / 5) % 4);
                int action = switch ((int) ((tick / 5) % 4)) {
                    case 0 -> ACTION_ATTACK;
                    case 1 -> ACTION_SKILL;
                    case 2 -> ACTION_DEFEND;
                    default -> ACTION_ITEM;
                };
                stream.recordInput(tick, action, actor);
                stream.recordChoice(tick, (actor + 2) % 4);
            }
        };
    }

    /**
     * Zeichnet einen vollständigen Kampf- und Partikel-Lauf bei 60 Hz auf und serialisiert ihn in {@code KIR1}.
     *
     * @param seed   PRNG-Seed
     * @param ticks  Anzahl Ticks ({@code > 0})
     * @param script Eingabequelle
     * @return vollständiges Replay-Artefakt
     */
    public static ReplayArtifact recordRun(long seed, int ticks, DeterministicGameLoop.LiveInput script) {
        Objects.requireNonNull(script, "script");
        if (ticks <= 0) {
            throw new IllegalArgumentException("ticks muss > 0 sein");
        }
        CombatParticleSimulation sim = new CombatParticleSimulation();
        FrameClock clock = new FrameClock(TICK_RATE, MAX_TICKS_PER_FRAME);
        DeterministicGameLoop loop = DeterministicGameLoop.recording(sim, clock, seed, script, ticks);
        long frameNanos = 1_000_000_000L / TICK_RATE + 1L;
        while (!loop.finished()) {
            loop.runFrame(frameNanos);
        }
        long[] hashes = loop.stateHashes();
        long finalHash = Xxh3.hash64(sim.snapshot());
        return new ReplayArtifact(
                seed,
                loop.stream().toBytes(),
                hashes,
                finalHash,
                sim.rollingChecksum(),
                System.getProperty("os.arch", "unknown")
        );
    }

    /**
     * Spielt einen serialisierten {@code KIR1}-Stream mit beliebigem Render-Frame-Zeitplan erneut ab.
     *
     * @param streamBytes        serialisierter {@link InputReplayStream}
     * @param frameNanosSchedule zyklische Liste von Render-Frame-Dauern in Nanosekunden
     * @return Replay-Artefakt mit Endzustand-Checksumme
     */
    public static ReplayArtifact replayRun(byte[] streamBytes, long[] frameNanosSchedule) {
        Objects.requireNonNull(streamBytes, "streamBytes");
        Objects.requireNonNull(frameNanosSchedule, "frameNanosSchedule");
        if (frameNanosSchedule.length == 0) {
            throw new IllegalArgumentException("frameNanosSchedule darf nicht leer sein");
        }
        InputReplayStream stream = InputReplayStream.fromBytes(streamBytes);
        CombatParticleSimulation sim = new CombatParticleSimulation();
        FrameClock clock = new FrameClock(TICK_RATE, MAX_TICKS_PER_FRAME);
        DeterministicGameLoop loop = DeterministicGameLoop.replaying(sim, clock, stream);

        int idx = 0;
        while (!loop.finished()) {
            long frameNanos = frameNanosSchedule[idx % frameNanosSchedule.length];
            if (frameNanos <= 0) {
                throw new IllegalArgumentException("frameNanos muss > 0 sein");
            }
            loop.runFrame(frameNanos);
            idx++;
        }
        long[] hashes = loop.stateHashes();
        long finalHash = Xxh3.hash64(sim.snapshot());
        return new ReplayArtifact(
                stream.seed(),
                streamBytes,
                hashes,
                finalHash,
                sim.rollingChecksum(),
                System.getProperty("os.arch", "unknown")
        );
    }

    /**
     * Prüft, ob zwei Replay-Läufe bit-identische Tick-Hashes, Endzustand-Checksummen und rollierende Hashes liefern.
     *
     * @param expected erwartetes Artefakt
     * @param actual   verglichenes Artefakt
     * @return {@code true} bei vollständiger Bit-Identität
     */
    public static boolean verifyBitIdentical(ReplayArtifact expected, ReplayArtifact actual) {
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(actual, "actual");
        return expected.seed() == actual.seed()
                && expected.finalChecksum() == actual.finalChecksum()
                && expected.rollingChecksum() == actual.rollingChecksum()
                && Arrays.equals(expected.tickHashes(), actual.tickHashes());
    }

    /**
     * CLI-Einstiegspunkt zur Cross-JVM-/Cross-Architektur-Verifikation: gibt {@code os.arch},
     * {@code finalChecksum} und {@code rollingChecksum} als Hex-Werte aus.
     *
     * @param args optional {@code <seed> <ticks>}
     */
    public static void main(String[] args) {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 3242L;
        int ticks = args.length > 1 ? Integer.parseInt(args[1]) : 600;
        ReplayArtifact rec = recordRun(seed, ticks, defaultCombatScript());
        ReplayArtifact rep = replayRun(rec.streamBytes(), new long[]{6_944_444L, 16_666_667L, 33_333_333L});
        if (!verifyBitIdentical(rec, rep)) {
            throw new IllegalStateException("Replay-Abweichung erkannt!");
        }
        System.out.printf(Locale.ROOT, "REPLAY_OK arch=%s seed=%d ticks=%d final=%016x rolling=%016x%n",
                rep.osArch(), seed, ticks, rep.finalChecksum(), rep.rollingChecksum());
    }
}
