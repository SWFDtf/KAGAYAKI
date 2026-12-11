package de.swfdtf.vfx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;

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
 * Update-Pfad ist nach dem Aufwärmen allokationsfrei (ohne Sub-Emitter-Ereignisse).</p>
 *
 * <p>Optional je CPU-Instanz: Kurven über die Lebenszeit ({@code #4845}), Emitter-Form ({@code #4846}),
 * Sub-Emitter ({@code #4847}) und ein eigener {@link VfxRandomStream} ({@code #4849}). Für bitidentische
 * Wiederholungen muss der Zeit-Governor ruhen (Zeitziel {@link Float#POSITIVE_INFINITY}), da er sonst abhängig von
 * der Wanduhr drosselt.</p>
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
    private final long worldSeed;
    private final List<ChildRequest> childRequests = new ArrayList<>();
    private IntConsumer childListener;
    private long subEmitterSpawns;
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
        this.worldSeed = seed;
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
        return spawn(asset, x, y, z, worldSeed, sequence);
    }

    /**
     * Startet eine Effekt-Instanz mit eigenem Zufalls-Seed, unabhängig von früheren Starts ({@code #4849}).
     *
     * @param asset Emitter
     * @param x Position X
     * @param y Position Y
     * @param z Position Z
     * @param seed Seed des Instanz-Stroms
     * @return Handle
     * @throws IllegalStateException wenn {@link #MAX_INSTANCES} erreicht ist
     */
    public int spawn(EmitterAsset asset, float x, float y, float z, long seed) {
        return spawn(asset, x, y, z, seed, 0L);
    }

    private int spawn(EmitterAsset asset, float x, float y, float z, long seed, long stream) {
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
        inst.rng.reseed(seed, stream);
        inst.init(asset, slot, generations[slot], x, y, z, sequence++);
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

    private Instance requireCpu(int handle) {
        Instance inst = resolve(handle);
        if (inst == null || inst.gpuSim) {
            throw new IllegalArgumentException("Keine aktive CPU-Instanz: " + handle);
        }
        return inst;
    }

    /**
     * Setzt den Emitter-Ursprung absolut; bereits erzeugte Partikel bleiben im Weltraum.
     *
     * @param handle Handle (unbekannte Handles werden ignoriert)
     * @param x Position X
     * @param y Position Y
     * @param z Position Z
     */
    public void setPosition(int handle, float x, float y, float z) {
        Instance inst = resolve(handle);
        if (inst != null) {
            inst.ox = x;
            inst.oy = y;
            inst.oz = z;
        }
    }

    /**
     * Liest den Emitter-Ursprung.
     *
     * @param handle Handle
     * @param out Ziel für {@code x y z}
     * @return {@code false}, wenn die Instanz nicht mehr läuft
     */
    public boolean position(int handle, float[] out) {
        Instance inst = resolve(handle);
        if (inst == null) {
            return false;
        }
        out[0] = inst.ox;
        out[1] = inst.oy;
        out[2] = inst.oz;
        return true;
    }

    /**
     * Hängt Lebenszeit-Kurven an eine CPU-Instanz (vor dem ersten Update setzen, damit die Mischwerte streuen).
     *
     * @param handle Handle
     * @param curves Kurven
     */
    public void setLifetimeCurves(int handle, LifetimeCurveModule curves) {
        requireCpu(handle).curves = Objects.requireNonNull(curves, "curves");
    }

    /**
     * Setzt die Emitter-Form einer CPU-Instanz (ersetzt {@code INIT_POSITION_SPHERE}).
     *
     * @param handle Handle
     * @param shape Form
     */
    public void setShape(int handle, EmitterShapeModule shape) {
        requireCpu(handle).shape = Objects.requireNonNull(shape, "shape");
    }

    /**
     * Fügt einer CPU-Instanz einen Sub-Emitter hinzu.
     *
     * @param handle Handle
     * @param module Sub-Emitter
     */
    public void addSubEmitter(int handle, SubEmitterModule module) {
        requireCpu(handle).subEmitters.add(Objects.requireNonNull(module, "module"));
    }

    /**
     * Setzt die Kollisionsebene {@code y = planeY}; Partikel darunter kollidieren und sterben.
     *
     * @param handle Handle einer CPU-Instanz
     * @param planeY Höhe der Ebene
     */
    public void setCollisionPlane(int handle, float planeY) {
        requireCpu(handle).collisionY = planeY;
    }

    /**
     * Ändert die Spawn-Rate einer Instanz.
     *
     * @param handle Handle einer CPU-Instanz
     * @param rate Partikel je Sekunde ({@code >= 0})
     */
    public void setSpawnRate(int handle, float rate) {
        if (!(rate >= 0f) || !Float.isFinite(rate)) {
            throw new IllegalArgumentException("rate muss >= 0 sein");
        }
        requireCpu(handle).rate = rate;
    }

    /**
     * Skaliert die Rendergröße einer Instanz.
     *
     * @param handle Handle einer CPU-Instanz
     * @param scale Faktor
     */
    public void setSizeScale(int handle, float scale) {
        requireCpu(handle).sizeScale = scale;
    }

    /**
     * Moduliert die Renderfarbe einer Instanz.
     *
     * @param handle Handle einer CPU-Instanz
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Deckkraft
     */
    public void setTint(int handle, float r, float g, float b, float a) {
        Instance inst = requireCpu(handle);
        inst.tintR = r;
        inst.tintG = g;
        inst.tintB = b;
        inst.tintA = a;
    }

    /**
     * Schreibt die normierte Lebenszeit je Partikel (Reihenfolge wie {@link #writeRenderData}).
     *
     * @param handle Handle einer CPU-Instanz
     * @param out Ziel
     * @return geschriebene Partikel
     */
    public int writeAges(int handle, float[] out) {
        Instance inst = requireCpu(handle);
        System.arraycopy(inst.age, 0, out, 0, inst.count);
        return inst.count;
    }

    /**
     * Schreibt den Drehwinkel je Partikel in Radiant (ohne Kurven {@code 0}).
     *
     * @param handle Handle einer CPU-Instanz
     * @param out Ziel
     * @return geschriebene Partikel
     */
    public int writeRotations(int handle, float[] out) {
        Instance inst = requireCpu(handle);
        for (int i = 0; i < inst.count; i++) {
            out[i] = inst.curves == null ? 0f : inst.curves.rotation().evaluate(inst.age[i], inst.blend[i]);
        }
        return inst.count;
    }

    /**
     * Meldet jede durch einen Sub-Emitter erzeugte Kind-Instanz.
     *
     * @param listener Empfänger des Handles oder {@code null}
     */
    public void setSubEmitterListener(IntConsumer listener) {
        this.childListener = listener;
    }

    /**
     * Liefert die Zahl bisher erzeugter Kind-Instanzen.
     *
     * @return Kind-Instanzen
     */
    public long subEmitterSpawns() {
        return subEmitterSpawns;
    }

    private void spawnChildren() {
        for (int i = 0; i < childRequests.size(); i++) {
            ChildRequest q = childRequests.get(i);
            if (freeSlotCount == 0 && nextSlot >= MAX_INSTANCES) {
                break;
            }
            SubEmitterModule m = q.module();
            int handle = spawn(m.child(), q.x(), q.y(), q.z());
            Instance child = resolve(handle);
            child.inheritVx = q.vx() * m.inheritVelocity();
            child.inheritVy = q.vy() * m.inheritVelocity();
            child.inheritVz = q.vz() * m.inheritVelocity();
            if (m.inheritColor()) {
                child.tintR = q.r();
                child.tintG = q.g();
                child.tintB = q.b();
                child.tintA = q.a();
            }
            subEmitterSpawns++;
            if (childListener != null) {
                childListener.accept(handle);
            }
        }
        childRequests.clear();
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
                inst.simulateCpu(dt, childRequests);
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
        spawnChildren();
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

    /** Vorgemerktes Sub-Emitter-Ereignis (Zustand des Elternpartikels). */
    private record ChildRequest(SubEmitterModule module, float x, float y, float z, float vx, float vy, float vz,
                                float r, float g, float b, float a) {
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
        final VfxRandomStream rng = new VfxRandomStream(0L, 0L);
        LifetimeCurveModule curves;
        EmitterShapeModule shape;
        final List<SubEmitterModule> subEmitters = new ArrayList<>(0);
        float collisionY;
        float inheritVx;
        float inheritVy;
        float inheritVz;
        float tintR;
        float tintG;
        float tintB;
        float tintA;
        float sizeScale;
        final float[] point = new float[3];
        final float[] rgba = new float[4];
        final float[] scratch = new float[4];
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
        float[] blend = new float[0];

        int capacity() {
            return px.length;
        }

        void init(EmitterAsset a, int s, int gen, float x, float y, float z, long seq) {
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
            curves = null;
            shape = null;
            subEmitters.clear();
            collisionY = Float.NEGATIVE_INFINITY;
            inheritVx = 0f;
            inheritVy = 0f;
            inheritVz = 0f;
            tintR = 1f;
            tintG = 1f;
            tintB = 1f;
            tintA = 1f;
            sizeScale = 1f;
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
                blend = new float[n];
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
            return rng.nextFloat();
        }

        private void colorAt(int i, float t, float[] out, int o) {
            if (curves == null) {
                out[o] = r0 + (r1 - r0) * t;
                out[o + 1] = g0 + (g1 - g0) * t;
                out[o + 2] = b0 + (b1 - b0) * t;
                out[o + 3] = a0 + (a1 - a0) * t;
            } else {
                curves.color(t, blend[i], out, o, scratch);
            }
            out[o] *= tintR;
            out[o + 1] *= tintG;
            out[o + 2] *= tintB;
            out[o + 3] *= tintA;
        }

        private void fire(SubEmitterModule.Trigger trigger, int i, List<ChildRequest> events) {
            for (int k = 0; k < subEmitters.size(); k++) {
                SubEmitterModule m = subEmitters.get(k);
                if (m.trigger() == trigger) {
                    colorAt(i, Math.min(1f, age[i]), rgba, 0);
                    events.add(new ChildRequest(m, px[i], py[i], pz[i], vx[i], vy[i], vz[i], rgba[0], rgba[1],
                            rgba[2], rgba[3]));
                }
            }
        }

        void simulateCpu(float dt, List<ChildRequest> events) {
            if (count > granted) {
                count = granted;
            }
            int spawn = Math.max(0, Math.min(pendingSpawn, granted - count));
            for (int k = 0; k < spawn; k++) {
                spawnOne(count);
                fire(SubEmitterModule.Trigger.BIRTH, count++, events);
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
                float step = curves == null ? dt : dt * curves.speed().evaluate(a, blend[i]);
                px[i] += nvx * step;
                py[i] += nvy * step;
                pz[i] += nvz * step;
                if (py[i] < collisionY) {
                    py[i] = collisionY;
                    fire(SubEmitterModule.Trigger.COLLISION, i, events);
                    age[i] = 1f;
                }
            }
            int i = 0;
            while (i < n) {
                if (age[i] >= 1f) {
                    fire(SubEmitterModule.Trigger.DEATH, i, events);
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
                    blend[i] = blend[n];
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
            if (shape == null) {
                px[i] = ox + rx * radius;
                py[i] = oy + ry * radius;
                pz[i] = oz + rz * radius;
            } else {
                shape.sample(rng, point);
                px[i] = ox + point[0];
                py[i] = oy + point[1];
                pz[i] = oz + point[2];
            }
            // Richtung im Kegel: Mischung aus Achse und Zufallsvektor, nach Öffnungswinkel gewichtet
            float spread = 1f - cosCone;
            float dx = dirX + rx * spread;
            float dy = dirY + ry * spread;
            float dz = dirZ + rz * spread;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            float speed = speedMin + (speedMax - speedMin) * random();
            float s = len > 1e-6f ? speed / len : 0f;
            vx[i] = dx * s + inheritVx;
            vy[i] = dy * s + inheritVy;
            vz[i] = dz * s + inheritVz;
            age[i] = 0f;
            invLife[i] = 1f / (lifeMin + (lifeMax - lifeMin) * random());
            size[i] = sizeMin + (sizeMax - sizeMin) * random();
            blend[i] = curves == null ? 0f : random();
        }

        int writeRenderData(float[] out) {
            for (int i = 0; i < count; i++) {
                float t = age[i];
                int o = i * 8;
                out[o] = px[i];
                out[o + 1] = py[i];
                out[o + 2] = pz[i];
                float factor = curves == null ? 1f + (endScale - 1f) * t : curves.size().evaluate(t, blend[i]);
                out[o + 3] = size[i] * factor * sizeScale;
                colorAt(i, t, out, o + 4);
            }
            return count;
        }
    }
}
