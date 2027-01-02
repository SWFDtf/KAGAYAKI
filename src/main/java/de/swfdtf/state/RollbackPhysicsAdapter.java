package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Rollback-fähige deterministische 2D-Physik-Integration ({@code #5059}): kapselt Körper (Kreise und AABBs),
 * Spatial-Hash-Broadphase (inklusive deterministisch sortierter Kandidatenpaare) sowie persistente Kontakte mit
 * Warm-Start-Impuls-Cache in einem bitidentisch serialisierbaren Snapshot-Format ({@code KP2D}) mit direkter
 * Anbindung an {@link RollbackStateRing}.
 *
 * <p>Alle Berechnungen sind FMA-frei in fester Körper- und Paar-Reihenfolge formuliert. Nach
 * {@link #restoreFrom(ByteBuffer)} liefert jede Resimulation bitidentische Körper-, Broadphase- und Kontaktzustände.
 * Nicht thread-sicher.</p>
 */
public final class RollbackPhysicsAdapter {

    /** Binärmagie des Snapshot-Formats ({@code "KP2D"}). */
    public static final int MAGIC = 0x4B503244;

    /** Standard-Iterationszahl des Sequential-Impulse-Lösers. */
    public static final int DEFAULT_SOLVER_ITERATIONS = 6;

    /** Standard-Zellgröße der Spatial-Hash-Broadphase. */
    public static final double DEFAULT_CELL_SIZE = 2.0;

    private static final double BIAS_FACTOR = 0.2;
    private static final double SLOP = 0.005;
    private static final double RESTITUTION_THRESHOLD = 1.0;

    /**
     * Körperform der 2D-Physik.
     */
    public enum ShapeKind {
        /** Kreis mit Radius in {@code halfW}. */
        CIRCLE,
        /** Achsenparalleles Rechteck mit halber Breite {@code halfW} und halber Höhe {@code halfH}. */
        BOX
    }

    /**
     * Unveränderlicher Kontakt-Schnappschuss.
     *
     * @param bodyA          erste Körper-ID ({@code < bodyB})
     * @param bodyB          zweite Körper-ID
     * @param nx             Kontaktnormale X (von A nach B)
     * @param ny             Kontaktnormale Y (von A nach B)
     * @param penetration    Eindringtiefe ({@code >= 0})
     * @param normalImpulse  akkumulierter Normalimpuls (Warm-Start)
     * @param tangentImpulse akkumulierter Tangentialimpuls (Warm-Start)
     */
    public record ContactState(
            int bodyA,
            int bodyB,
            double nx,
            double ny,
            double penetration,
            double normalImpulse,
            double tangentImpulse) {
    }

    private static final class Body {
        int id;
        ShapeKind shape;
        double x;
        double y;
        double vx;
        double vy;
        double halfW;
        double halfH;
        double invMass;
        double restitution;
        double friction;
    }

    private static final class Contact {
        int bodyA;
        int bodyB;
        long key;
        double nx;
        double ny;
        double penetration;
        double jn;
        double jt;
        double massN;
        double bias;
        double mu;
    }

    private Body[] bodies = new Body[32];
    private int bodyCount;
    private double gravityX;
    private double gravityY = -9.81;
    private double cellSize;
    private int solverIterations;
    private long stepCount;

    // Deterministische Broadphase-Paare (aufsteigend nach pairKey sortiert).
    private long[] broadphasePairs = new long[64];
    private int broadphasePairCount;

    // Aktive Kontakte des letzten Schritts (aufsteigend nach pairKey sortiert).
    private Contact[] contacts = new Contact[64];
    private int contactCount;

    // Persistenter Warm-Start-Cache: sortierte Paarschlüssel + Normal-/Tangentialimpulse.
    private long[] warmKeys = new long[64];
    private double[] warmJn = new double[64];
    private double[] warmJt = new double[64];
    private int warmCount;

    /**
     * Erzeugt einen Adapter mit Standard-Zellgröße (2,0 m) und 6 Solver-Iterationen.
     */
    public RollbackPhysicsAdapter() {
        this(DEFAULT_CELL_SIZE, DEFAULT_SOLVER_ITERATIONS);
    }

    /**
     * Erzeugt einen Adapter mit konfigurierbarer Broadphase-Zellgröße und Solver-Iterationen.
     *
     * @param cellSize         Zellgröße des Spatial-Hash-Gitters ({@code > 0})
     * @param solverIterations Anzahl Sequential-Impulse-Iterationen ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public RollbackPhysicsAdapter(double cellSize, int solverIterations) {
        if (!Double.isFinite(cellSize) || !(cellSize > 0.0)) {
            throw new IllegalArgumentException("cellSize muss positiv und endlich sein");
        }
        if (solverIterations < 1) {
            throw new IllegalArgumentException("solverIterations muss >= 1 sein");
        }
        this.cellSize = cellSize;
        this.solverIterations = solverIterations;
    }

    /**
     * Setzt die Schwerkraft.
     *
     * @param gx X-Komponente
     * @param gy Y-Komponente
     */
    public void setGravity(double gx, double gy) {
        this.gravityX = gx;
        this.gravityY = gy;
    }

    /**
     * Fügt einen 2D-Kreiskörper hinzu.
     *
     * @param x           Start-X
     * @param y           Start-Y
     * @param radius      Radius ({@code > 0})
     * @param mass        Masse ({@code 0} = statisch)
     * @param restitution Elastizität {@code [0, 1]}
     * @param friction    Reibungskoeffizient {@code >= 0}
     * @return vergebene Körper-ID
     */
    public int addCircle(double x, double y, double radius, double mass, double restitution, double friction) {
        if (!(radius > 0.0)) {
            throw new IllegalArgumentException("radius muss positiv sein");
        }
        return addBody(ShapeKind.CIRCLE, x, y, radius, radius, mass, restitution, friction);
    }

    /**
     * Fügt einen achsenparallelen 2D-Quader hinzu.
     *
     * @param x           Start-X
     * @param y           Start-Y
     * @param halfW       halbe Breite ({@code > 0})
     * @param halfH       halbe Höhe ({@code > 0})
     * @param mass        Masse ({@code 0} = statisch)
     * @param restitution Elastizität {@code [0, 1]}
     * @param friction    Reibungskoeffizient {@code >= 0}
     * @return vergebene Körper-ID
     */
    public int addBox(double x, double y, double halfW, double halfH,
            double mass, double restitution, double friction) {
        if (!(halfW > 0.0) || !(halfH > 0.0)) {
            throw new IllegalArgumentException("halfW und halfH müssen positiv sein");
        }
        return addBody(ShapeKind.BOX, x, y, halfW, halfH, mass, restitution, friction);
    }

    /**
     * Wendet einen linearen Impuls auf einen dynamischen Körper an.
     *
     * @param bodyId Körper-ID
     * @param ix     Impuls X
     * @param iy     Impuls Y
     */
    public void applyImpulse(int bodyId, double ix, double iy) {
        Body b = body(bodyId);
        if (b.invMass > 0.0) {
            b.vx += ix * b.invMass;
            b.vy += iy * b.invMass;
        }
    }

    /**
     * Führt einen deterministischen 2D-Physikschritt aus (Gravity → Broadphase → Narrowphase → Warm-Start →
     * Sequential-Impulse-Solver → Integration → Persistierung des Warm-Start-Caches).
     *
     * @param dt Zeitschritt in Sekunden ({@code > 0})
     */
    public void step(double dt) {
        if (!Double.isFinite(dt) || !(dt > 0.0)) {
            throw new IllegalArgumentException("dt muss positiv und endlich sein");
        }
        for (int i = 0; i < bodyCount; i++) {
            Body b = bodies[i];
            if (b.invMass > 0.0) {
                b.vx += gravityX * dt;
                b.vy += gravityY * dt;
            }
        }

        buildBroadphasePairs();
        generateContacts(dt);
        warmStartContacts();
        for (int iter = 0; iter < solverIterations; iter++) {
            solveContacts();
        }
        for (int i = 0; i < bodyCount; i++) {
            Body b = bodies[i];
            if (b.invMass > 0.0) {
                b.x += b.vx * dt;
                b.y += b.vy * dt;
            }
        }
        storeWarmStartCache();
        stepCount++;
    }

    /**
     * Exakte Snapshot-Größe in Bytes für den aktuellen Zustand.
     *
     * @return Byteanzahl
     */
    public int serializedSize() {
        int headerBytes = 4 + 8 + 8 + 8 + 8 + 4 + 4 + 4 + 4 + 4;
        int bodyBytes = bodyCount * (1 + 9 * 8);
        int pairBytes = broadphasePairCount * 8;
        int contactBytes = contactCount * (4 + 4 + 5 * 8);
        int warmBytes = warmCount * (8 + 8 + 8);
        return headerBytes + bodyBytes + pairBytes + contactBytes + warmBytes;
    }

    /**
     * Serialisiert Körper, Broadphase-Paare, aktive Kontakte und Warm-Start-Cache bitgenau in {@code out}.
     *
     * @param out Zielpuffer (Big-Endian wird gesetzt)
     */
    public void saveTo(ByteBuffer out) {
        Objects.requireNonNull(out, "out");
        out.order(ByteOrder.BIG_ENDIAN);
        out.putInt(MAGIC);
        out.putLong(stepCount);
        out.putLong(Double.doubleToRawLongBits(gravityX));
        out.putLong(Double.doubleToRawLongBits(gravityY));
        out.putLong(Double.doubleToRawLongBits(cellSize));
        out.putInt(solverIterations);
        out.putInt(bodyCount);
        out.putInt(broadphasePairCount);
        out.putInt(contactCount);
        out.putInt(warmCount);

        for (int i = 0; i < bodyCount; i++) {
            Body b = bodies[i];
            out.put((byte) b.shape.ordinal());
            out.putLong(Double.doubleToRawLongBits(b.x));
            out.putLong(Double.doubleToRawLongBits(b.y));
            out.putLong(Double.doubleToRawLongBits(b.vx));
            out.putLong(Double.doubleToRawLongBits(b.vy));
            out.putLong(Double.doubleToRawLongBits(b.halfW));
            out.putLong(Double.doubleToRawLongBits(b.halfH));
            out.putLong(Double.doubleToRawLongBits(b.invMass));
            out.putLong(Double.doubleToRawLongBits(b.restitution));
            out.putLong(Double.doubleToRawLongBits(b.friction));
        }

        for (int i = 0; i < broadphasePairCount; i++) {
            out.putLong(broadphasePairs[i]);
        }

        for (int i = 0; i < contactCount; i++) {
            Contact c = contacts[i];
            out.putInt(c.bodyA);
            out.putInt(c.bodyB);
            out.putLong(Double.doubleToRawLongBits(c.nx));
            out.putLong(Double.doubleToRawLongBits(c.ny));
            out.putLong(Double.doubleToRawLongBits(c.penetration));
            out.putLong(Double.doubleToRawLongBits(c.jn));
            out.putLong(Double.doubleToRawLongBits(c.jt));
        }

        for (int i = 0; i < warmCount; i++) {
            out.putLong(warmKeys[i]);
            out.putLong(Double.doubleToRawLongBits(warmJn[i]));
            out.putLong(Double.doubleToRawLongBits(warmJt[i]));
        }
    }

    /**
     * Stellt Körper, Broadphase-Paare, Kontakte und Warm-Start-Cache bitgenau aus {@code in} wieder her.
     *
     * @param in Quellpuffer
     * @throws IllegalArgumentException bei ungültiger Magie oder beschädigten Daten
     */
    public void restoreFrom(ByteBuffer in) {
        Objects.requireNonNull(in, "in");
        in.order(ByteOrder.BIG_ENDIAN);
        if (in.remaining() < 56) {
            throw new IllegalArgumentException("Snapshot zu kurz");
        }
        int magic = in.getInt();
        if (magic != MAGIC) {
            throw new IllegalArgumentException("Ungültige Physik-Snapshot-Magie: " + magic);
        }
        stepCount = in.getLong();
        gravityX = Double.longBitsToDouble(in.getLong());
        gravityY = Double.longBitsToDouble(in.getLong());
        cellSize = Double.longBitsToDouble(in.getLong());
        solverIterations = in.getInt();
        int nBodies = in.getInt();
        int nPairs = in.getInt();
        int nContacts = in.getInt();
        int nWarm = in.getInt();
        if (nBodies < 0 || nPairs < 0 || nContacts < 0 || nWarm < 0) {
            throw new IllegalArgumentException("Negative Zähler im Physik-Snapshot");
        }

        if (bodies.length < nBodies) {
            bodies = new Body[Math.max(nBodies, bodies.length * 2)];
        }
        bodyCount = nBodies;
        ShapeKind[] kinds = ShapeKind.values();
        for (int i = 0; i < nBodies; i++) {
            Body b = bodies[i];
            if (b == null) {
                b = new Body();
                bodies[i] = b;
            }
            b.id = i;
            int ord = in.get() & 0xFF;
            if (ord >= kinds.length) {
                throw new IllegalArgumentException("Unbekannte Form: " + ord);
            }
            b.shape = kinds[ord];
            b.x = Double.longBitsToDouble(in.getLong());
            b.y = Double.longBitsToDouble(in.getLong());
            b.vx = Double.longBitsToDouble(in.getLong());
            b.vy = Double.longBitsToDouble(in.getLong());
            b.halfW = Double.longBitsToDouble(in.getLong());
            b.halfH = Double.longBitsToDouble(in.getLong());
            b.invMass = Double.longBitsToDouble(in.getLong());
            b.restitution = Double.longBitsToDouble(in.getLong());
            b.friction = Double.longBitsToDouble(in.getLong());
        }

        if (broadphasePairs.length < nPairs) {
            broadphasePairs = new long[Math.max(nPairs, broadphasePairs.length * 2)];
        }
        broadphasePairCount = nPairs;
        for (int i = 0; i < nPairs; i++) {
            broadphasePairs[i] = in.getLong();
        }

        if (contacts.length < nContacts) {
            contacts = new Contact[Math.max(nContacts, contacts.length * 2)];
        }
        contactCount = nContacts;
        for (int i = 0; i < nContacts; i++) {
            Contact c = contacts[i];
            if (c == null) {
                c = new Contact();
                contacts[i] = c;
            }
            c.bodyA = in.getInt();
            c.bodyB = in.getInt();
            c.key = pairKey(c.bodyA, c.bodyB);
            c.nx = Double.longBitsToDouble(in.getLong());
            c.ny = Double.longBitsToDouble(in.getLong());
            c.penetration = Double.longBitsToDouble(in.getLong());
            c.jn = Double.longBitsToDouble(in.getLong());
            c.jt = Double.longBitsToDouble(in.getLong());
        }

        if (warmKeys.length < nWarm) {
            int cap = Math.max(nWarm, warmKeys.length * 2);
            warmKeys = new long[cap];
            warmJn = new double[cap];
            warmJt = new double[cap];
        }
        warmCount = nWarm;
        for (int i = 0; i < nWarm; i++) {
            warmKeys[i] = in.getLong();
            warmJn[i] = Double.longBitsToDouble(in.getLong());
            warmJt[i] = Double.longBitsToDouble(in.getLong());
        }
    }

    /**
     * Speichert den aktuellen Physikzustand für {@code tick} direkt in einen {@link RollbackStateRing}.
     *
     * @param ring Ziel-Ringpuffer
     * @param tick Simulations-Tick
     */
    public void saveSnapshot(RollbackStateRing ring, long tick) {
        Objects.requireNonNull(ring, "ring");
        ByteBuffer buf = ByteBuffer.allocate(serializedSize());
        saveTo(buf);
        buf.flip();
        ring.save(tick, buf);
    }

    /**
     * Stellt den Physikzustand für {@code tick} aus einem {@link RollbackStateRing} wieder her.
     *
     * @param ring Quell-Ringpuffer
     * @param tick gewünschter Simulations-Tick
     * @return {@code true}, wenn der Tick im Ring vorhanden war und wiederhergestellt wurde
     */
    public boolean restoreSnapshot(RollbackStateRing ring, long tick) {
        Objects.requireNonNull(ring, "ring");
        int len = ring.length(tick);
        if (len < 0) {
            return false;
        }
        ByteBuffer buf = ByteBuffer.allocate(len);
        int read = ring.load(tick, buf);
        if (read < 0) {
            return false;
        }
        buf.flip();
        restoreFrom(buf);
        return true;
    }

    /**
     * Liefert die exakten kanonischen Snapshot-Bytes des aktuellen Zustands.
     *
     * @return Snapshot-Bytes
     */
    public byte[] snapshotBytes() {
        byte[] data = new byte[serializedSize()];
        saveTo(ByteBuffer.wrap(data));
        return data;
    }

    /**
     * Deterministischer 64-Bit-Hash über den gesamten serialisierten Physikzustand (Körper, Broadphase, Kontakte).
     *
     * @return 64-Bit-Prüfsumme
     */
    public long stateHash() {
        byte[] bytes = snapshotBytes();
        long h = 0xCBF29CE484222325L;
        for (byte b : bytes) {
            h ^= (b & 0xFFL);
            h *= 0x100000001B3L;
        }
        return h;
    }

    /**
     * Anzahl Körper in der Welt.
     *
     * @return Körperanzahl
     */
    public int bodyCount() {
        return bodyCount;
    }

    /**
     * Anzahl abgeschlossener Simulationsschritte.
     *
     * @return Schrittzähler
     */
    public long stepCount() {
        return stepCount;
    }

    /**
     * Anzahl ermittelter Broadphase-Kandidatenpaare im letzten Schritt.
     *
     * @return Paaranzahl
     */
    public int broadphasePairCount() {
        return broadphasePairCount;
    }

    /**
     * Anzahl aktiver Kontakte im letzten Schritt.
     *
     * @return Kontaktanzahl
     */
    public int contactCount() {
        return contactCount;
    }

    /**
     * Liefert einen aktiven Kontakt nach Index.
     *
     * @param index Kontaktindex {@code [0, contactCount())}
     * @return Kontaktzustand
     */
    public ContactState contact(int index) {
        if (index < 0 || index >= contactCount) {
            throw new IndexOutOfBoundsException("contact " + index);
        }
        Contact c = contacts[index];
        return new ContactState(c.bodyA, c.bodyB, c.nx, c.ny, c.penetration, c.jn, c.jt);
    }

    /**
     * X-Position eines Körpers.
     *
     * @param bodyId Körper-ID
     * @return X
     */
    public double x(int bodyId) {
        return body(bodyId).x;
    }

    /**
     * Y-Position eines Körpers.
     *
     * @param bodyId Körper-ID
     * @return Y
     */
    public double y(int bodyId) {
        return body(bodyId).y;
    }

    /**
     * X-Geschwindigkeit eines Körpers.
     *
     * @param bodyId Körper-ID
     * @return vx
     */
    public double vx(int bodyId) {
        return body(bodyId).vx;
    }

    /**
     * Y-Geschwindigkeit eines Körpers.
     *
     * @param bodyId Körper-ID
     * @return vy
     */
    public double vy(int bodyId) {
        return body(bodyId).vy;
    }

    private int addBody(ShapeKind shape, double x, double y, double halfW, double halfH,
            double mass, double restitution, double friction) {
        if (!Double.isFinite(mass) || mass < 0.0) {
            throw new IllegalArgumentException("mass muss >= 0 und endlich sein");
        }
        if (bodyCount == bodies.length) {
            bodies = Arrays.copyOf(bodies, bodies.length * 2);
        }
        Body b = new Body();
        b.id = bodyCount;
        b.shape = shape;
        b.x = x;
        b.y = y;
        b.halfW = halfW;
        b.halfH = halfH;
        b.invMass = mass == 0.0 ? 0.0 : 1.0 / mass;
        b.restitution = Math.max(0.0, Math.min(1.0, restitution));
        b.friction = Math.max(0.0, friction);
        bodies[bodyCount++] = b;
        return b.id;
    }

    private Body body(int id) {
        if (id < 0 || id >= bodyCount) {
            throw new IndexOutOfBoundsException("bodyId " + id);
        }
        return bodies[id];
    }

    private void buildBroadphasePairs() {
        Map<Long, int[]> cells = new HashMap<>();
        Map<Long, Integer> cellCounts = new HashMap<>();
        double invCell = 1.0 / cellSize;

        for (int i = 0; i < bodyCount; i++) {
            Body b = bodies[i];
            int minCx = (int) Math.floor((b.x - b.halfW) * invCell);
            int maxCx = (int) Math.floor((b.x + b.halfW) * invCell);
            int minCy = (int) Math.floor((b.y - b.halfH) * invCell);
            int maxCy = (int) Math.floor((b.y + b.halfH) * invCell);
            for (int cx = minCx; cx <= maxCx; cx++) {
                for (int cy = minCy; cy <= maxCy; cy++) {
                    long cellKey = (((long) cx) << 32) | (cy & 0xFFFFFFFFL);
                    int[] arr = cells.get(cellKey);
                    int count = cellCounts.getOrDefault(cellKey, 0);
                    if (arr == null) {
                        arr = new int[8];
                        cells.put(cellKey, arr);
                    } else if (count == arr.length) {
                        arr = Arrays.copyOf(arr, arr.length * 2);
                        cells.put(cellKey, arr);
                    }
                    arr[count++] = i;
                    cellCounts.put(cellKey, count);
                }
            }
        }

        broadphasePairCount = 0;
        for (Map.Entry<Long, int[]> e : cells.entrySet()) {
            int[] ids = e.getValue();
            int count = cellCounts.get(e.getKey());
            for (int i = 0; i < count; i++) {
                int idA = ids[i];
                Body a = bodies[idA];
                for (int j = i + 1; j < count; j++) {
                    int idB = ids[j];
                    Body b = bodies[idB];
                    if (a.invMass == 0.0 && b.invMass == 0.0) {
                        continue;
                    }
                    if (!aabbOverlaps(a, b)) {
                        continue;
                    }
                    long key = pairKey(idA, idB);
                    if (broadphasePairCount == broadphasePairs.length) {
                        broadphasePairs = Arrays.copyOf(broadphasePairs, broadphasePairs.length * 2);
                    }
                    broadphasePairs[broadphasePairCount++] = key;
                }
            }
        }

        if (broadphasePairCount > 1) {
            Arrays.sort(broadphasePairs, 0, broadphasePairCount);
            int unique = 1;
            for (int i = 1; i < broadphasePairCount; i++) {
                if (broadphasePairs[i] != broadphasePairs[unique - 1]) {
                    broadphasePairs[unique++] = broadphasePairs[i];
                }
            }
            broadphasePairCount = unique;
        }
    }

    private void generateContacts(double dt) {
        contactCount = 0;
        double invDt = 1.0 / dt;
        for (int p = 0; p < broadphasePairCount; p++) {
            long key = broadphasePairs[p];
            int idA = (int) (key >>> 32);
            int idB = (int) (key & 0xFFFFFFFFL);
            Body a = bodies[idA];
            Body b = bodies[idB];

            double nx;
            double ny;
            double pen;

            if (a.shape == ShapeKind.CIRCLE && b.shape == ShapeKind.CIRCLE) {
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double rSum = a.halfW + b.halfW;
                double distSq = dx * dx + dy * dy;
                if (distSq >= rSum * rSum) {
                    continue;
                }
                if (distSq > 1.0e-18) {
                    double dist = Math.sqrt(distSq);
                    nx = dx / dist;
                    ny = dy / dist;
                    pen = rSum - dist;
                } else {
                    nx = 1.0;
                    ny = 0.0;
                    pen = rSum;
                }
            } else if (a.shape == ShapeKind.BOX && b.shape == ShapeKind.BOX) {
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double ox = (a.halfW + b.halfW) - Math.abs(dx);
                double oy = (a.halfH + b.halfH) - Math.abs(dy);
                if (ox <= 0.0 || oy <= 0.0) {
                    continue;
                }
                if (ox < oy) {
                    nx = dx >= 0.0 ? 1.0 : -1.0;
                    ny = 0.0;
                    pen = ox;
                } else {
                    nx = 0.0;
                    ny = dy >= 0.0 ? 1.0 : -1.0;
                    pen = oy;
                }
            } else {
                boolean aIsCircle = a.shape == ShapeKind.CIRCLE;
                Body circle = aIsCircle ? a : b;
                Body box = aIsCircle ? b : a;
                double clampedX = Math.max(box.x - box.halfW, Math.min(box.x + box.halfW, circle.x));
                double clampedY = Math.max(box.y - box.halfH, Math.min(box.y + box.halfH, circle.y));
                double dx = circle.x - clampedX;
                double dy = circle.y - clampedY;
                double distSq = dx * dx + dy * dy;
                double r = circle.halfW;
                double cnx;
                double cny;
                if (distSq > 0.0) {
                    if (distSq >= r * r) {
                        continue;
                    }
                    double dist = Math.sqrt(distSq);
                    cnx = -dx / dist;
                    cny = -dy / dist;
                    pen = r - dist;
                } else {
                    double ox = box.halfW - Math.abs(circle.x - box.x);
                    double oy = box.halfH - Math.abs(circle.y - box.y);
                    if (ox < oy) {
                        cnx = circle.x < box.x ? 1.0 : -1.0;
                        cny = 0.0;
                        pen = r + ox;
                    } else {
                        cnx = 0.0;
                        cny = circle.y < box.y ? 1.0 : -1.0;
                        pen = r + oy;
                    }
                }
                nx = aIsCircle ? cnx : -cnx;
                ny = aIsCircle ? cny : -cny;
            }

            if (contactCount == contacts.length) {
                contacts = Arrays.copyOf(contacts, contacts.length * 2);
            }
            Contact c = contacts[contactCount];
            if (c == null) {
                c = new Contact();
                contacts[contactCount] = c;
            }
            c.bodyA = idA;
            c.bodyB = idB;
            c.key = key;
            c.nx = nx;
            c.ny = ny;
            c.penetration = pen;

            int warmIdx = findWarmIndex(key);
            if (warmIdx >= 0) {
                c.jn = warmJn[warmIdx];
                c.jt = warmJt[warmIdx];
            } else {
                c.jn = 0.0;
                c.jt = 0.0;
            }

            double invMassSum = a.invMass + b.invMass;
            c.massN = invMassSum > 0.0 ? 1.0 / invMassSum : 0.0;
            c.mu = Math.sqrt(a.friction * b.friction);

            double bias = Math.max(0.0, pen - SLOP) * (BIAS_FACTOR * invDt);
            double e = Math.max(a.restitution, b.restitution);
            if (e > 0.0) {
                double vn = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                if (vn < -RESTITUTION_THRESHOLD) {
                    bias = Math.max(bias, -e * vn);
                }
            }
            c.bias = bias;
            contactCount++;
        }
    }

    private void warmStartContacts() {
        for (int i = 0; i < contactCount; i++) {
            Contact c = contacts[i];
            Body a = bodies[c.bodyA];
            Body b = bodies[c.bodyB];
            double tx = -c.ny;
            double ty = c.nx;
            double ix = c.nx * c.jn + tx * c.jt;
            double iy = c.ny * c.jn + ty * c.jt;
            a.vx -= a.invMass * ix;
            a.vy -= a.invMass * iy;
            b.vx += b.invMass * ix;
            b.vy += b.invMass * iy;
        }
    }

    private void solveContacts() {
        for (int i = 0; i < contactCount; i++) {
            Contact c = contacts[i];
            Body a = bodies[c.bodyA];
            Body b = bodies[c.bodyB];
            double rvx = b.vx - a.vx;
            double rvy = b.vy - a.vy;
            double vn = rvx * c.nx + rvy * c.ny;
            double oldJn = c.jn;
            double nextJn = Math.max(0.0, oldJn + (-vn + c.bias) * c.massN);
            double dJn = nextJn - oldJn;
            c.jn = nextJn;
            if (dJn != 0.0) {
                double ix = c.nx * dJn;
                double iy = c.ny * dJn;
                a.vx -= a.invMass * ix;
                a.vy -= a.invMass * iy;
                b.vx += b.invMass * ix;
                b.vy += b.invMass * iy;
            }

            double tx = -c.ny;
            double ty = c.nx;
            double vt = (b.vx - a.vx) * tx + (b.vy - a.vy) * ty;
            double maxJt = c.mu * c.jn;
            double oldJt = c.jt;
            double nextJt = Math.max(-maxJt, Math.min(maxJt, oldJt - vt * c.massN));
            double dJt = nextJt - oldJt;
            c.jt = nextJt;
            if (dJt != 0.0) {
                double ix = tx * dJt;
                double iy = ty * dJt;
                a.vx -= a.invMass * ix;
                a.vy -= a.invMass * iy;
                b.vx += b.invMass * ix;
                b.vy += b.invMass * iy;
            }
        }
    }

    private void storeWarmStartCache() {
        if (warmKeys.length < contactCount) {
            int cap = Math.max(contactCount, warmKeys.length * 2);
            warmKeys = new long[cap];
            warmJn = new double[cap];
            warmJt = new double[cap];
        }
        warmCount = contactCount;
        for (int i = 0; i < contactCount; i++) {
            Contact c = contacts[i];
            warmKeys[i] = c.key;
            warmJn[i] = c.jn;
            warmJt[i] = c.jt;
        }
    }

    private int findWarmIndex(long key) {
        return Arrays.binarySearch(warmKeys, 0, warmCount, key);
    }

    private static boolean aabbOverlaps(Body a, Body b) {
        return Math.abs(a.x - b.x) <= a.halfW + b.halfW
                && Math.abs(a.y - b.y) <= a.halfH + b.halfH;
    }

    private static long pairKey(int idA, int idB) {
        int lo = Math.min(idA, idB);
        int hi = Math.max(idA, idB);
        return (((long) lo) << 32) | (hi & 0xFFFFFFFFL);
    }
}
