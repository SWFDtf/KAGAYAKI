package de.swfdtf.vfx;

import java.util.Objects;

/**
 * CPU-Emitter für gameplay-relevante Partikel mit Kollisionsrückmeldung und Skript-Ereignissen ({@code #4843}).
 *
 * <p>Die Partikel liegen als Structure-of-Arrays in {@code float[]}; die Integrationsschleifen sind
 * verzweigungsfrei und damit für die Auto-Vektorisierung des JIT geeignet. Es wird bewusst <em>nicht</em> die
 * Vector-API verwendet (unter Java 21 ein Inkubator-Modul). Kollisionen gegen bis zu {@value #MAX_PLANES} Ebenen
 * spiegeln die Normalgeschwindigkeit mit dem Rückprallfaktor. Ereignisse werden in vorab angelegten Puffern
 * gesammelt und nach der Simulation gemeldet: je Schritt höchstens {@code maxParticles} Kollisionen (Überzählige
 * zählt {@link #droppedEvents()}), {@code DEATH}-Ereignisse gehen nie verloren. Ruhekontakt (Aufprall höchstens
 * so schnell wie zwei Schwerkraft-Schritte) meldet keine Kollision. Nicht thread-sicher; {@code update} ist
 * allokationsfrei.</p>
 */
public final class CpuEmitterExecutor {

    /** Maximale Zahl an Kollisionsebenen. */
    public static final int MAX_PLANES = 8;

    private final EmitterProgram program;
    private final SpawnClock clock;
    private final int capacity;
    private final float[] px;
    private final float[] py;
    private final float[] pz;
    private final float[] vx;
    private final float[] vy;
    private final float[] vz;
    private final float[] age;
    private final float[] invLife;
    private final int[] id;
    private final float[] planes = new float[MAX_PLANES * 5];
    private final CpuParticleListener.Kind[] eventKind;
    private final int[] eventId;
    private final float[] event;
    private CpuParticleListener listener;
    private int planeCount;
    private int count;
    private int events;
    private long dropped;
    private int nextId;
    private int rng;

    /**
     * Übersetzt den Emitter.
     *
     * @param asset Emitter (Kapazität = {@code maxParticles})
     * @param seed Zufalls-Seed
     */
    public CpuEmitterExecutor(EmitterAsset asset, long seed) {
        Objects.requireNonNull(asset, "asset");
        program = EmitterProgram.of(asset);
        clock = new SpawnClock(asset, program);
        capacity = asset.maxParticles();
        px = new float[capacity];
        py = new float[capacity];
        pz = new float[capacity];
        vx = new float[capacity];
        vy = new float[capacity];
        vz = new float[capacity];
        age = new float[capacity];
        invLife = new float[capacity];
        id = new int[capacity];
        eventKind = new CpuParticleListener.Kind[capacity * 2];
        eventId = new int[capacity * 2];
        event = new float[capacity * 8];
        rng = (int) (seed ^ (seed >>> 32)) | 1;
    }

    /**
     * Fügt eine Kollisionsebene hinzu; erlaubt ist die Seite mit {@code n·p + d >= 0}.
     *
     * @param nx Normale X (Einheitsvektor)
     * @param ny Normale Y
     * @param nz Normale Z
     * @param d Abstandsterm
     * @param restitution Rückprallfaktor {@code 0..1}
     */
    public void addPlane(float nx, float ny, float nz, float d, float restitution) {
        if (planeCount == MAX_PLANES) {
            throw new IllegalStateException("Zu viele Ebenen");
        }
        int o = planeCount++ * 5;
        planes[o] = nx;
        planes[o + 1] = ny;
        planes[o + 2] = nz;
        planes[o + 3] = d;
        planes[o + 4] = restitution;
    }

    /**
     * Setzt den Ereignisempfänger.
     *
     * @param target Empfänger oder {@code null}
     */
    public void setListener(CpuParticleListener target) {
        listener = target;
    }

    /**
     * Erzeugt sofort Partikel (durch die Kapazität begrenzt).
     *
     * @param n Anzahl
     * @param x Ursprung X
     * @param y Ursprung Y
     * @param z Ursprung Z
     * @return tatsächlich erzeugte Partikel
     */
    public int emit(int n, float x, float y, float z) {
        int spawn = Math.max(0, Math.min(n, capacity - count));
        for (int k = 0; k < spawn; k++) {
            spawnOne(count++, x, y, z);
        }
        return spawn;
    }

    /**
     * Rechnet einen Schritt: Spawn aus dem Modul-Stack am Ursprung, Integration, Kollision, Alterung, Ereignisse.
     *
     * @param dt Sekunden
     */
    public void update(float dt) {
        emit(clock.advance(dt), 0f, 0f, 0f);
        events = 0;
        int n = count;
        float damp = Math.max(0f, 1f - program.drag() * dt);
        integrate(px, vx, program.gravX() * dt, damp, dt, n);
        integrate(py, vy, program.gravY() * dt, damp, dt, n);
        integrate(pz, vz, program.gravZ() * dt, damp, dt, n);
        for (int i = 0; i < n; i++) {
            age[i] += dt * invLife[i];
        }
        float resting = 2f * dt * (float) Math.sqrt(program.gravX() * program.gravX()
                + program.gravY() * program.gravY() + program.gravZ() * program.gravZ());
        for (int p = 0; p < planeCount; p++) {
            collide(p * 5, n, resting);
        }
        for (int i = count - 1; i >= 0; i--) {
            if (age[i] >= 1f) {
                record(CpuParticleListener.Kind.DEATH, i, 0f);
                remove(i);
            }
        }
        if (listener != null) {
            for (int e = 0; e < events; e++) {
                listener.onParticle(eventKind[e], eventId[e], event[e * 4], event[e * 4 + 1], event[e * 4 + 2],
                        event[e * 4 + 3]);
            }
        }
    }

    private static void integrate(float[] p, float[] v, float gravity, float damp, float dt, int n) {
        for (int i = 0; i < n; i++) {
            v[i] = (v[i] + gravity) * damp;
        }
        for (int i = 0; i < n; i++) {
            p[i] += v[i] * dt;
        }
    }

    private void collide(int o, int n, float resting) {
        float nx = planes[o];
        float ny = planes[o + 1];
        float nz = planes[o + 2];
        float d = planes[o + 3];
        float bounce = 1f + planes[o + 4];
        for (int i = 0; i < n; i++) {
            float dist = px[i] * nx + py[i] * ny + pz[i] * nz + d;
            if (dist < 0f) {
                px[i] -= dist * nx;
                py[i] -= dist * ny;
                pz[i] -= dist * nz;
                float vn = vx[i] * nx + vy[i] * ny + vz[i] * nz;
                if (vn < 0f) {
                    vx[i] -= bounce * vn * nx;
                    vy[i] -= bounce * vn * ny;
                    vz[i] -= bounce * vn * nz;
                    if (-vn > resting) {
                        record(CpuParticleListener.Kind.COLLISION, i, -vn);
                    }
                }
            }
        }
    }

    private void record(CpuParticleListener.Kind kind, int i, float speed) {
        if (listener == null) {
            return;
        }
        if (kind == CpuParticleListener.Kind.COLLISION && events >= capacity) {
            dropped++;
            return;
        }
        eventKind[events] = kind;
        eventId[events] = id[i];
        event[events * 4] = px[i];
        event[events * 4 + 1] = py[i];
        event[events * 4 + 2] = pz[i];
        event[events * 4 + 3] = speed;
        events++;
    }

    private void remove(int i) {
        int last = --count;
        px[i] = px[last];
        py[i] = py[last];
        pz[i] = pz[last];
        vx[i] = vx[last];
        vy[i] = vy[last];
        vz[i] = vz[last];
        age[i] = age[last];
        invLife[i] = invLife[last];
        id[i] = id[last];
    }

    private float random() {
        rng ^= rng << 13;
        rng ^= rng >>> 17;
        rng ^= rng << 5;
        return (rng >>> 8) * (1f / (1 << 24));
    }

    private void spawnOne(int i, float x, float y, float z) {
        float sz = random() * 2f - 1f;
        float phi = random() * (float) (Math.PI * 2);
        float r = program.radius() * (float) Math.cbrt(random());
        float s = (float) Math.sqrt(1f - sz * sz);
        px[i] = x + r * s * (float) Math.cos(phi);
        py[i] = y + r * s * (float) Math.sin(phi);
        pz[i] = z + r * sz;
        // gleichverteilte Richtung im Kegel um die Achse
        float cos = 1f - random() * (1f - program.cosCone());
        float sin = (float) Math.sqrt(Math.max(0f, 1f - cos * cos));
        float turn = random() * (float) (Math.PI * 2);
        float ax = program.dirX();
        float ay = program.dirY();
        float az = program.dirZ();
        float bx = Math.abs(ax) < 0.9f ? 1f : 0f;
        float by = 1f - bx;
        float tx = -az * by;
        float ty = az * bx;
        float tz = ax * by - ay * bx;
        float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        tx /= len;
        ty /= len;
        tz /= len;
        float ux = ay * tz - az * ty;
        float uy = az * tx - ax * tz;
        float uz = ax * ty - ay * tx;
        float c = (float) Math.cos(turn) * sin;
        float q = (float) Math.sin(turn) * sin;
        float speed = program.speedMin() + random() * (program.speedMax() - program.speedMin());
        vx[i] = (ax * cos + tx * c + ux * q) * speed;
        vy[i] = (ay * cos + ty * c + uy * q) * speed;
        vz[i] = (az * cos + tz * c + uz * q) * speed;
        age[i] = 0f;
        invLife[i] = 1f / (program.lifeMin() + random() * (program.lifeMax() - program.lifeMin()));
        id[i] = nextId++;
    }

    /**
     * Zahl lebender Partikel.
     *
     * @return Partikel
     */
    public int count() {
        return count;
    }

    /**
     * Zahl verworfener Ereignisse seit der Erzeugung.
     *
     * @return verworfene Ereignisse
     */
    public long droppedEvents() {
        return dropped;
    }

    /**
     * Schreibt Positionen ({@code x y z} je lebendem Partikel).
     *
     * @param out Ziel mit mindestens {@code 3 · count()} Werten
     * @return geschriebene Partikel
     */
    public int writePositions(float[] out) {
        for (int i = 0; i < count; i++) {
            out[i * 3] = px[i];
            out[i * 3 + 1] = py[i];
            out[i * 3 + 2] = pz[i];
        }
        return count;
    }
}
