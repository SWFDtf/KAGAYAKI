package de.swfdtf.vfx;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Objects;

/**
 * VFX-Laufzeit: verwaltet alle aktiven Effekt-Instanzen, plant CPU- und GPU-Emitter, setzt Partikelbudgets durch
 * und recycelt Instanzen aus einem Pool ({@code #4826}).
 *
 * <p>Je {@link #update(float)}:</p>
 * <ol>
 *   <li>Zeit fortschreiben, Spawn-Bedarf je Instanz bestimmen (Rate, Bursts, Zyklus/Schleife).</li>
 *   <li>Budget-Zuteilung: Instanzen nach Priorität (absteigend, bei Gleichstand ältere zuerst) sortieren und den
 *       Bedarf {@code min(maxParticles, lebend + Spawn)} zuteilen, solange das globale Budget (CPU + GPU) und für
 *       CPU-Emitter zusätzlich das CPU-Budget reichen. Instanzen ohne volle Zuteilung sind gedrosselt: sie erzeugen
 *       höchstens bis zur Zuteilung und verwerfen überzählige Partikel.</li>
 *   <li>CPU-Emitter auf dem aufrufenden Thread simulieren (SoA-Arrays, allokationsfrei), GPU-Emitter über das
 *       {@link GpuParticleBackend} dispatchen und den Frame einreichen.</li>
 *   <li>Beendete Instanzen in den Pool zurückgeben (Partikel-Arrays werden wiederverwendet).</li>
 *   <li>Zeit-Governor: überschreitet ein Update das CPU-Zeitziel, wird das CPU-Partikelbudget proportional
 *       gesenkt; bei deutlicher Unterschreitung langsam wieder angehoben (bis zum konfigurierten Maximum).</li>
 * </ol>
 * <p>Der Pool wählt die kleinste passende Instanz (Best Fit nach CPU-Kapazität). Nicht thread-sicher; der
 * Update-Pfad ist nach dem Aufwärmen allokationsfrei.</p>
 */
public final class VfxWorld {

    /** Globales Standard-Partikelbudget (CPU + GPU). */
    public static final int DEFAULT_PARTICLE_BUDGET = 1_000_000;
    /** Maximale Anzahl gleichzeitiger Instanzen. */
    public static final int MAX_INSTANCES = 1 << 16;

    private static final int MIN_CPU_BUDGET = 1024;

    private final int particleBudget;
    private final int maxCpuBudget;
    private final long cpuTargetNanos;
    private final GpuParticleBackend gpu;
    private final Instance[] slots = new Instance[MAX_INSTANCES];
    private final int[] generations = new int[MAX_INSTANCES];
    private final int[] freeSlots = new int[MAX_INSTANCES];
    private int freeSlotCount;
    private final ArrayDeque<Instance> pool = new ArrayDeque<>();
    private Instance[] active = new Instance[64];
    private int activeCount;
    private int nextSlot;
    private long sequence;
    private int seed;
    private int cpuBudget;
    private long frame;
    private long poolHits;
    private long instancesCreated;

    private long lastNanos;
    private int lastThrottled;
    private int lastCpu;
    private int lastGpu;
    private long lastGranted;

    /**
     * Erstellt eine VFX-Welt.
     *
     * @param particleBudget globales Partikelbudget (CPU + GPU)
     * @param cpuParticleBudget maximales CPU-Partikelbudget (wird vom Governor nach unten angepasst)
     * @param cpuTimeTargetMillis Zielzeit je Update in Millisekunden für den Governor
     * @param gpu GPU-Backend
     * @param seed Zufalls-Seed
     */
    public VfxWorld(int particleBudget, int cpuParticleBudget, float cpuTimeTargetMillis, GpuParticleBackend gpu,
                    long seed) {
        if (particleBudget < 1 || cpuParticleBudget < MIN_CPU_BUDGET || !(cpuTimeTargetMillis > 0f)) {
            throw new IllegalArgumentException("Ungültige Budgets");
        }
        this.particleBudget = particleBudget;
        this.maxCpuBudget = cpuParticleBudget;
        this.cpuBudget = cpuParticleBudget;
        this.cpuTargetNanos = (long) (cpuTimeTargetMillis * 1_000_000.0);
        this.gpu = Objects.requireNonNull(gpu, "gpu");
        this.seed = (int) (seed ^ (seed >>> 32)) | 1;
    }

    /**
     * Startet eine Effekt-Instanz.
     *
     * @param asset Emitter
     * @param x Position X
     * @param y Position Y
     * @param z Position Z
     * @return Handle
     * @throws IllegalStateException wenn {@link #MAX_INSTANCES} erreicht ist
     */
    public int spawn(EmitterAsset asset, float x, float y, float z) {
        Objects.requireNonNull(asset, "asset");
        int slot;
        if (freeSlotCount > 0) {
            slot = freeSlots[--freeSlotCount];
        } else if (nextSlot < MAX_INSTANCES) {
            slot = nextSlot++;
        } else {
            throw new IllegalStateException("Zu viele VFX-Instanzen");
        }
        int needed = asset.simulation() == VfxSimTarget.CPU ? asset.maxParticles() : 0;
        Instance inst = null;
        for (Instance candidate : pool) {
            if (candidate.capacity() >= needed && (inst == null || candidate.capacity() < inst.capacity())) {
                inst = candidate;
            }
        }
        if (inst != null) {
            pool.remove(inst);
            poolHits++;
        } else {
            inst = new Instance();
            instancesCreated++;
        }
        seed = seed * 1103515245 + 12345;
        inst.init(asset, slot, generations[slot], x, y, z, sequence++, seed);
        slots[slot] = inst;
        if (inst.gpuSim) {
            gpu.allocate(slot, asset.maxParticles());
        }
        if (activeCount == active.length) {
            active = Arrays.copyOf(active, active.length * 2);
        }
        active[activeCount++] = inst;
        return handle(slot, generations[slot]);
    }

    private static int handle(int slot, int generation) {
        return (generation & 0x7FFF) << 16 | slot;
    }

    private Instance resolve(int handle) {
        int slot = handle & 0xFFFF;
        Instance inst = slots[slot];
        if (inst == null || inst.generation != (handle >>> 16) || !inst.active) {
            return null;
        }
        return inst;
    }

    /**
     * Prüft, ob eine Instanz noch aktiv ist.
     *
     * @param handle Handle
     * @return {@code true}, solange die Instanz läuft
     */
    public boolean isAlive(int handle) {
        return resolve(handle) != null;
    }

    /**
     * Beendet das Erzeugen; die Instanz endet, sobald ihre Partikel gestorben sind.
     *
     * @param handle Handle
     */
    public void stop(int handle) {
        Instance inst = resolve(handle);
        if (inst != null) {
            inst.stopped = true;
        }
    }

    /**
     * Liefert die lebenden Partikel einer Instanz.
     *
     * @param handle Handle
     * @return Partikel oder {@code 0}
     */
    public int particleCount(int handle) {
        Instance inst = resolve(handle);
        return inst == null ? 0 : inst.alive(gpu);
    }

    /**
     * Liefert die im letzten Update zugeteilte Partikelobergrenze einer Instanz.
     *
     * @param handle Handle
     * @return Zuteilung oder {@code 0}
     */
    public int grantedParticles(int handle) {
        Instance inst = resolve(handle);
        return inst == null ? 0 : inst.granted;
    }

    /**
     * Prüft, ob eine Instanz im letzten Update gedrosselt wurde.
     *
     * @param handle Handle
     * @return {@code true} bei unvollständiger Zuteilung
     */
    public boolean isThrottled(int handle) {
        Instance inst = resolve(handle);
        return inst != null && inst.throttled;
    }

    /**
     * Liefert die Anzahl aktiver Instanzen.
     *
     * @return Instanzen
     */
    public int instanceCount() {
        return activeCount;
    }

    /**
     * Liefert, wie oft eine Instanz aus dem Pool wiederverwendet wurde.
     *
     * @return Pool-Treffer
     */
    public long poolHits() {
        return poolHits;
    }

    /**
     * Liefert die Zahl neu angelegter Instanzobjekte.
     *
     * @return angelegte Instanzen
     */
    public long instancesCreated() {
        return instancesCreated;
    }

    /**
     * Liefert das aktuelle CPU-Partikelbudget.
     *
     * @return CPU-Budget
     */
    public int cpuParticleBudget() {
        return cpuBudget;
    }

    /**
     * Liefert das globale Partikelbudget.
     *
     * @return Budget
     */
    public int particleBudget() {
        return particleBudget;
    }

    /**
     * Liefert die Kennzahlen des letzten Updates.
     *
     * @return Kennzahlen
     */
    public VfxFrameStats lastStats() {
        return new VfxFrameStats(frame, lastNanos, activeCount, lastThrottled, lastCpu, lastGpu, lastGranted,
                cpuBudget);
    }

    /**
     * Schreibt Render-Daten einer CPU-Instanz ({@code x y z size r g b a} je Partikel).
     *
     * @param handle Handle
     * @param out Ziel (mindestens {@code 8 · particleCount})
     * @return geschriebene Partikel
     */
    public int writeRenderData(int handle, float[] out) {
        Instance inst = resolve(handle);
        if (inst == null || inst.gpuSim) {
            return 0;
        }
        return inst.writeRenderData(out);
    }

    /**
     * Schreitet alle Instanzen um {@code dt} fort.
     *
     * @param dt Zeitschritt in Sekunden
     */
    public void update(float dt) {
        long start = System.nanoTime();
        frame++;
        for (int i = 0; i < activeCount; i++) {
            active[i].advance(dt);
        }
        sortByPriority();
        long remaining = particleBudget;
        long cpuRemaining = cpuBudget;
        int throttled = 0;
        int cpu = 0;
        int gpuCount = 0;
        long granted = 0;
        for (int i = 0; i < activeCount; i++) {
            Instance inst = active[i];
            int demand = inst.demand(gpu);
            long limit = inst.gpuSim ? remaining : Math.min(remaining, cpuRemaining);
            int grant = (int) Math.min(demand, Math.max(0, limit));
            inst.granted = grant;
            inst.throttled = grant < demand;
            if (inst.throttled) {
                throttled++;
            }
            remaining -= grant;
            if (!inst.gpuSim) {
                cpuRemaining -= grant;
            }
            granted += grant;
            if (inst.gpuSim) {
                gpu.dispatch(inst.slot, Math.max(0, Math.min(inst.pendingSpawn, grant - inst.gpuAlive(gpu))), grant,
                        dt, inst.meanLifetime());
                gpuCount += gpu.aliveCount(inst.slot);
            } else {
                inst.simulateCpu(dt);
                cpu += inst.count;
            }
        }
        gpu.submitFrame();
        for (int i = 0; i < activeCount; i++) {
            Instance inst = active[i];
            if (inst.finished(gpu)) {
                retire(inst);
                active[i] = active[--activeCount];
                active[activeCount] = null;
                i--;
            }
        }
        long elapsed = System.nanoTime() - start;
        if (elapsed > cpuTargetNanos && cpu > 0) {
            int target = (int) (cpuBudget * ((double) cpuTargetNanos / elapsed) * 0.9);
            cpuBudget = Math.max(MIN_CPU_BUDGET, Math.min(cpuBudget, target));
        } else if (elapsed < cpuTargetNanos / 2) {
            cpuBudget = (int) Math.min(maxCpuBudget, cpuBudget + Math.max(256, cpuBudget / 32));
        }
        lastNanos = elapsed;
        lastThrottled = throttled;
        lastCpu = cpu;
        lastGpu = gpuCount;
        lastGranted = granted;
    }

    private void retire(Instance inst) {
        inst.active = false;
        if (inst.gpuSim) {
            gpu.release(inst.slot);
        }
        slots[inst.slot] = null;
        generations[inst.slot] = (generations[inst.slot] + 1) & 0x7FFF;
        freeSlots[freeSlotCount++] = inst.slot;
        inst.asset = null;
        pool.push(inst);
    }

    private void sortByPriority() {
        for (int i = 1; i < activeCount; i++) {
            Instance x = active[i];
            int j = i - 1;
            while (j >= 0 && before(x, active[j])) {
                active[j + 1] = active[j];
                j--;
            }
            active[j + 1] = x;
        }
    }

    private static boolean before(Instance a, Instance b) {
        return a.priority > b.priority || a.priority == b.priority && a.sequence < b.sequence;
    }

    /** Laufzeitzustand einer Effekt-Instanz inklusive CPU-Partikel-Arrays. */
    private static final class Instance {
        EmitterAsset asset;
        int slot;
        int generation;
        boolean active;
        boolean stopped;
        boolean gpuSim;
        boolean throttled;
        int priority;
        long sequence;
        int granted;
        int pendingSpawn;
        float time;
        int cycle;
        int burstCycleDone;
        float spawnCarry;
        int rng;
        float ox;
        float oy;
        float oz;
        // kompiliertes Programm
        float rate;
        int burstCount;
        float burstTime;
        float lifeMin;
        float lifeMax;
        float radius;
        float dirX;
        float dirY;
        float dirZ;
        float cosCone;
        float speedMin;
        float speedMax;
        float sizeMin;
        float sizeMax;
        float r0;
        float g0;
        float b0;
        float a0;
        float r1;
        float g1;
        float b1;
        float a1;
        float gravX;
        float gravY;
        float gravZ;
        float drag;
        float endScale;
        // SoA-Partikel
        int count;
        float[] px = new float[0];
        float[] py = new float[0];
        float[] pz = new float[0];
        float[] vx = new float[0];
        float[] vy = new float[0];
        float[] vz = new float[0];
        float[] age = new float[0];
        float[] invLife = new float[0];
        float[] size = new float[0];

        int capacity() {
            return px.length;
        }

        void init(EmitterAsset a, int s, int gen, float x, float y, float z, long seq, int seedValue) {
            asset = a;
            slot = s;
            generation = gen;
            active = true;
            stopped = false;
            gpuSim = a.simulation() == VfxSimTarget.GPU;
            throttled = false;
            priority = a.priority();
            sequence = seq;
            granted = 0;
            pendingSpawn = 0;
            time = 0f;
            cycle = 0;
            burstCycleDone = -1;
            spawnCarry = 0f;
            rng = seedValue | 1;
            ox = x;
            oy = y;
            oz = z;
            count = 0;
            compile(a);
            if (!gpuSim && px.length < a.maxParticles()) {
                int n = a.maxParticles();
                px = new float[n];
                py = new float[n];
                pz = new float[n];
                vx = new float[n];
                vy = new float[n];
                vz = new float[n];
                age = new float[n];
                invLife = new float[n];
                size = new float[n];
            }
        }

        private void compile(EmitterAsset a) {
            VfxModule m = a.module(VfxModuleType.SPAWN_RATE);
            rate = m == null ? 0f : m.floatParam("rate");
            m = a.module(VfxModuleType.SPAWN_BURST);
            burstCount = m == null ? 0 : m.intParam("count");
            burstTime = m == null ? 0f : m.floatParam("time");
            m = a.module(VfxModuleType.INIT_LIFETIME);
            lifeMin = m == null ? 1f : m.floatParam("min");
            lifeMax = m == null ? 1f : m.floatParam("max");
            m = a.module(VfxModuleType.INIT_POSITION_SPHERE);
            radius = m == null ? 0f : m.floatParam("radius");
            m = a.module(VfxModuleType.INIT_VELOCITY_CONE);
            if (m == null) {
                dirX = 0f;
                dirY = 0f;
                dirZ = 0f;
                cosCone = 1f;
                speedMin = 0f;
                speedMax = 0f;
            } else {
                VfxParam.Vec3Value d = (VfxParam.Vec3Value) m.param("direction");
                float len = (float) Math.sqrt(d.x() * d.x() + d.y() * d.y() + d.z() * d.z());
                dirX = len > 0f ? d.x() / len : 0f;
                dirY = len > 0f ? d.y() / len : 1f;
                dirZ = len > 0f ? d.z() / len : 0f;
                cosCone = (float) Math.cos(Math.toRadians(m.floatParam("angle")));
                speedMin = m.floatParam("speedMin");
                speedMax = m.floatParam("speedMax");
            }
            m = a.module(VfxModuleType.INIT_SIZE);
            sizeMin = m == null ? 0.1f : m.floatParam("min");
            sizeMax = m == null ? 0.1f : m.floatParam("max");
            m = a.module(VfxModuleType.INIT_COLOR);
            VfxParam.ColorValue c0 = m == null ? new VfxParam.ColorValue(1f, 1f, 1f, 1f)
                    : (VfxParam.ColorValue) m.param("color");
            r0 = c0.r();
            g0 = c0.g();
            b0 = c0.b();
            a0 = c0.a();
            m = a.module(VfxModuleType.UPDATE_COLOR_OVER_LIFE);
            VfxParam.ColorValue c1 = m == null ? c0 : (VfxParam.ColorValue) m.param("end");
            r1 = c1.r();
            g1 = c1.g();
            b1 = c1.b();
            a1 = c1.a();
            m = a.module(VfxModuleType.UPDATE_GRAVITY);
            VfxParam.Vec3Value g = m == null ? new VfxParam.Vec3Value(0f, 0f, 0f)
                    : (VfxParam.Vec3Value) m.param("acceleration");
            gravX = g.x();
            gravY = g.y();
            gravZ = g.z();
            m = a.module(VfxModuleType.UPDATE_DRAG);
            drag = m == null ? 0f : m.floatParam("drag");
            m = a.module(VfxModuleType.UPDATE_SIZE_OVER_LIFE);
            endScale = m == null ? 1f : m.floatParam("endScale");
        }

        float meanLifetime() {
            return (lifeMin + lifeMax) * 0.5f;
        }

        int gpuAlive(GpuParticleBackend gpu) {
            return gpu.aliveCount(slot);
        }

        int alive(GpuParticleBackend gpu) {
            return gpuSim ? gpu.aliveCount(slot) : count;
        }

        void advance(float dt) {
            pendingSpawn = 0;
            boolean emitting = !stopped && (asset.looping() || time < asset.duration());
            if (emitting) {
                spawnCarry += rate * dt;
                int n = (int) spawnCarry;
                spawnCarry -= n;
                pendingSpawn = n;
                if (burstCount > 0 && burstCycleDone < cycle && time - cycle * asset.duration() >= burstTime) {
                    pendingSpawn += burstCount;
                    burstCycleDone = cycle;
                }
            }
            time += dt;
            if (asset.looping() && time - cycle * asset.duration() >= asset.duration()) {
                cycle++;
            }
        }

        int demand(GpuParticleBackend gpu) {
            long need = (long) alive(gpu) + pendingSpawn;
            return (int) Math.min(asset.maxParticles(), need);
        }

        boolean finished(GpuParticleBackend gpu) {
            boolean emitting = !stopped && (asset.looping() || time < asset.duration());
            return !emitting && alive(gpu) == 0;
        }

        private float random() {
            rng ^= rng << 13;
            rng ^= rng >>> 17;
            rng ^= rng << 5;
            return (rng >>> 8) * (1f / (1 << 24));
        }

        void simulateCpu(float dt) {
            if (count > granted) {
                count = granted;
            }
            int spawn = Math.max(0, Math.min(pendingSpawn, granted - count));
            for (int k = 0; k < spawn; k++) {
                spawnOne(count++);
            }
            float damp = Math.max(0f, 1f - drag * dt);
            float gx = gravX * dt;
            float gy = gravY * dt;
            float gz = gravZ * dt;
            int n = count;
            for (int i = 0; i < n; i++) {
                float a = age[i] + dt * invLife[i];
                age[i] = a;
                float nvx = (vx[i] + gx) * damp;
                float nvy = (vy[i] + gy) * damp;
                float nvz = (vz[i] + gz) * damp;
                vx[i] = nvx;
                vy[i] = nvy;
                vz[i] = nvz;
                px[i] += nvx * dt;
                py[i] += nvy * dt;
                pz[i] += nvz * dt;
            }
            int i = 0;
            while (i < n) {
                if (age[i] >= 1f) {
                    n--;
                    px[i] = px[n];
                    py[i] = py[n];
                    pz[i] = pz[n];
                    vx[i] = vx[n];
                    vy[i] = vy[n];
                    vz[i] = vz[n];
                    age[i] = age[n];
                    invLife[i] = invLife[n];
                    size[i] = size[n];
                } else {
                    i++;
                }
            }
            count = n;
        }

        private void spawnOne(int i) {
            float rx = random() * 2f - 1f;
            float ry = random() * 2f - 1f;
            float rz = random() * 2f - 1f;
            px[i] = ox + rx * radius;
            py[i] = oy + ry * radius;
            pz[i] = oz + rz * radius;
            // Richtung im Kegel: Mischung aus Achse und Zufallsvektor, nach Öffnungswinkel gewichtet
            float spread = 1f - cosCone;
            float dx = dirX + rx * spread;
            float dy = dirY + ry * spread;
            float dz = dirZ + rz * spread;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float speed = speedMin + (speedMax - speedMin) * random();
            float s = len > 1e-6f ? speed / len : 0f;
            vx[i] = dx * s;
            vy[i] = dy * s;
            vz[i] = dz * s;
            age[i] = 0f;
            invLife[i] = 1f / (lifeMin + (lifeMax - lifeMin) * random());
            size[i] = sizeMin + (sizeMax - sizeMin) * random();
        }

        int writeRenderData(float[] out) {
            for (int i = 0; i < count; i++) {
                float t = age[i];
                int o = i * 8;
                out[o] = px[i];
                out[o + 1] = py[i];
                out[o + 2] = pz[i];
                out[o + 3] = size[i] * (1f + (endScale - 1f) * t);
                out[o + 4] = r0 + (r1 - r0) * t;
                out[o + 5] = g0 + (g1 - g0) * t;
                out[o + 6] = b0 + (b1 - b0) * t;
                out[o + 7] = a0 + (a1 - a0) * t;
            }
            return count;
        }
    }
}
