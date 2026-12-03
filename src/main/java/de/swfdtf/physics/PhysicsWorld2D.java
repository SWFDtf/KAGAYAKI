package de.swfdtf.physics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Dedizierter 2D-Starrkörperpfad ({@code #3629}) für reine 2D-Visual-Novels und Plattformer, ohne 3D-Overhead.
 *
 * <p>Körper ({@link Body2D}) tragen {@code x, y, angle} und eine skalare Trägheit {@code I_z}; Formen sind Kreise und
 * (rotierte) Quader. Ein {@link #step(double)} läuft allokationsfrei im Dauerbetrieb: Spatial-Hash-Broadphase (eine
 * Zelle je Körper, Halb-Nachbarschaft mit exakter Zellprüfung) → Narrowphase (Kreis-Kreis, Kreis-Quader,
 * Quader-Quader per 2D-SAT mit
 * Referenzkanten-Clipping, ≤ 2 Kontaktpunkte je Paar = Manifold) → Warm-Start über eine primitive Hashtabelle →
 * Sequential-Impulse-Löser (Normal + Coulomb-Reibung, Restitution, Baumgarte-Positionskorrektur) → semi-implizite
 * Integration. Statische Körper werden separat per AABB gegen alle dynamischen getestet (für wenige große
 * Kollider wie Boden/Wände gedacht; Kosten ∝ dynamisch × statisch).</p>
 *
 * <p>Deterministisch (feste Reihenfolge nach Körper-ID und Zellen), kein Sleeping. Nicht thread-sicher.</p>
 */
public final class PhysicsWorld2D implements FixedStepSimulation {

    /** Standard-Anzahl der Velocity-Iterationen. */
    public static final int DEFAULT_ITERATIONS = 2;

    private static final double BIAS_FACTOR = 0.2;
    private static final double LINEAR_SLOP = 0.005;
    private static final double MAX_BIAS_VELOCITY = 3.0;
    private static final double RESTITUTION_THRESHOLD = 1.0;
    private static final double REL_TOL = 0.95;
    private static final double ABS_TOL = 0.01;
    private static final int[] NEIGHBOR_DX = {0, 1, -1, 0, 1};
    private static final int[] NEIGHBOR_DY = {0, 0, 1, 1, 1};
    private static final long HASH_MULTIPLIER = 0x9E3779B97F4A7C15L;

    private final List<Body2D> allBodies = new ArrayList<>();
    private Body2D[] dynamic = new Body2D[64];
    private int dynamicCount;
    private Body2D[] statics = new Body2D[8];
    private int staticCount;
    private double[] staticMinX = new double[8];
    private double[] staticMinY = new double[8];
    private double[] staticMaxX = new double[8];
    private double[] staticMaxY = new double[8];
    private double gravityX;
    private double gravityY = -9.81;
    private int iterations = DEFAULT_ITERATIONS;
    private long stepCount;

    // Broadphase-Hash.
    private int[] head = new int[128];
    private int[] bodyNext = new int[64];
    private double cellSize = 1.0;
    private int[] cellX = new int[64];
    private int[] cellY = new int[64];

    // Kontakte (Struct of Arrays).
    private int contactCount;
    private int[] ia = new int[256];
    private int[] ib = new int[256];
    private double[] vel = new double[3 * 64];
    private double[] invMassOf = new double[64];
    private double[] invInertiaOf = new double[64];
    private double[] nx = new double[256];
    private double[] ny = new double[256];
    private double[] px = new double[256];
    private double[] py = new double[256];
    private double[] sep = new double[256];
    private double[] jn = new double[256];
    private double[] jt = new double[256];
    private double[] rax = new double[256];
    private double[] ray = new double[256];
    private double[] rbx = new double[256];
    private double[] rby = new double[256];
    private double[] massN = new double[256];
    private double[] massT = new double[256];
    private double[] bias = new double[256];
    private double[] mu = new double[256];
    private long[] keys = new long[256];

    // Warm-Start-Tabelle (offene Adressierung, Schlüssel 0 = leer).
    private long[] warmKeys = new long[512];
    private double[] warmValues = new double[1024];

    // Scratch für Box-Box-Clipping.
    private final double[] incident = new double[4];
    private final double[] clip1 = new double[4];
    private final double[] clip2 = new double[4];

    /**
     * Erzeugt eine leere Welt mit Schwerkraft {@code (0, -9.81)}.
     */
    public PhysicsWorld2D() {
    }

    /**
     * Legt einen Kreis an.
     *
     * @param x      x-Position
     * @param y      y-Position
     * @param radius Radius (positiv)
     * @param mass   Masse in kg ({@code 0} = statisch)
     * @return neuer Körper
     */
    public Body2D createCircle(double x, double y, double radius, double mass) {
        if (!(radius > 0.0)) {
            throw new IllegalArgumentException("radius must be positive");
        }
        return add(new Body2D(allBodies.size(), Body2D.ShapeType.CIRCLE, radius, radius, requireMass(mass), x, y, 0.0));
    }

    /**
     * Legt einen Quader an.
     *
     * @param x          x-Position
     * @param y          y-Position
     * @param halfWidth  halbe Breite (positiv)
     * @param halfHeight halbe Höhe (positiv)
     * @param angle      Startwinkel in Radiant
     * @param mass       Masse in kg ({@code 0} = statisch)
     * @return neuer Körper
     */
    public Body2D createBox(double x, double y, double halfWidth, double halfHeight, double angle, double mass) {
        if (!(halfWidth > 0.0) || !(halfHeight > 0.0)) {
            throw new IllegalArgumentException("half extents must be positive");
        }
        return add(new Body2D(allBodies.size(), Body2D.ShapeType.BOX, halfWidth, halfHeight, requireMass(mass), x, y,
                angle));
    }

    private static double requireMass(double mass) {
        if (!(mass >= 0.0) || Double.isInfinite(mass)) {
            throw new IllegalArgumentException("mass must be finite and >= 0");
        }
        return mass;
    }

    private Body2D add(Body2D body) {
        allBodies.add(body);
        if (allBodies.size() > invMassOf.length) {
            int n = invMassOf.length * 2;
            invMassOf = Arrays.copyOf(invMassOf, n);
            invInertiaOf = Arrays.copyOf(invInertiaOf, n);
            vel = Arrays.copyOf(vel, 3 * n);
        }
        invMassOf[body.id] = body.invMass;
        invInertiaOf[body.id] = body.invInertia;
        if (body.isStatic()) {
            if (staticCount == statics.length) {
                int n = staticCount * 2;
                statics = Arrays.copyOf(statics, n);
                staticMinX = Arrays.copyOf(staticMinX, n);
                staticMinY = Arrays.copyOf(staticMinY, n);
                staticMaxX = Arrays.copyOf(staticMaxX, n);
                staticMaxY = Arrays.copyOf(staticMaxY, n);
            }
            double ex = body.type == Body2D.ShapeType.CIRCLE ? body.halfWidth
                    : Math.abs(body.cos) * body.halfWidth + Math.abs(body.sin) * body.halfHeight;
            double ey = body.type == Body2D.ShapeType.CIRCLE ? body.halfWidth
                    : Math.abs(body.sin) * body.halfWidth + Math.abs(body.cos) * body.halfHeight;
            staticMinX[staticCount] = body.x - ex;
            staticMaxX[staticCount] = body.x + ex;
            staticMinY[staticCount] = body.y - ey;
            staticMaxY[staticCount] = body.y + ey;
            statics[staticCount++] = body;
        } else {
            if (dynamicCount == dynamic.length) {
                dynamic = Arrays.copyOf(dynamic, dynamicCount * 2);
                bodyNext = Arrays.copyOf(bodyNext, dynamicCount * 2);
            }
            dynamic[dynamicCount++] = body;
        }
        return body;
    }

    /**
     * Alle Körper in ID-Reihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<Body2D> bodies() {
        return Collections.unmodifiableList(allBodies);
    }

    /**
     * Setzt die Schwerkraft.
     *
     * @param gx Beschleunigung in x (m/s²)
     * @param gy Beschleunigung in y (m/s²)
     */
    public void setGravity(double gx, double gy) {
        this.gravityX = gx;
        this.gravityY = gy;
    }

    /**
     * Setzt die Zahl der Velocity-Iterationen.
     *
     * @param iterations Iterationen (≥ 1)
     */
    public void setVelocityIterations(int iterations) {
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be >= 1");
        }
        this.iterations = iterations;
    }

    /**
     * Anzahl der Kontaktpunkte des letzten Schritts.
     *
     * @return Kontaktpunkte
     */
    public int contactCount() {
        return contactCount;
    }

    /**
     * Anzahl ausgeführter Schritte.
     *
     * @return Schrittzähler
     */
    public long stepCount() {
        return stepCount;
    }

    @Override
    public void step(double dt) {
        buildGrid();
        contactCount = 0;
        findContacts();
        for (int i = 0; i < dynamicCount; i++) {
            Body2D b = dynamic[i];
            b.vx += gravityX * dt;
            b.vy += gravityY * dt;
        }
        prepare(dt);
        for (int i = 0; i < dynamicCount; i++) { // Geschwindigkeiten in flache, cachefreundliche Arrays
            Body2D b = dynamic[i];
            vel[3 * b.id] = b.vx;
            vel[3 * b.id + 1] = b.vy;
            vel[3 * b.id + 2] = b.omega;
        }
        warmStart();
        for (int it = 0; it < iterations; it++) {
            solve();
        }
        storeWarmStart();
        for (int i = 0; i < dynamicCount; i++) {
            Body2D b = dynamic[i];
            b.vx = vel[3 * b.id];
            b.vy = vel[3 * b.id + 1];
            b.omega = vel[3 * b.id + 2];
            integrate(b, dt);
        }
        stepCount++;
    }

    private static void integrate(Body2D b, double dt) {
        b.x += b.vx * dt;
        b.y += b.vy * dt;
        double d = b.omega * dt;
        if (d == 0.0) {
            return;
        }
        b.angle += d;
        if (Math.abs(d) < 0.5) {
            // Inkrementelle Rotation per Taylor-Reihe (ohne sin/cos), danach Renormierung.
            double d2 = d * d;
            double cd = 1.0 - 0.5 * d2 + d2 * d2 / 24.0;
            double sd = d * (1.0 - d2 / 6.0 + d2 * d2 / 120.0);
            double c = b.cos * cd - b.sin * sd;
            double s = b.sin * cd + b.cos * sd;
            double k = 1.5 - 0.5 * (c * c + s * s);
            b.cos = c * k;
            b.sin = s * k;
        } else {
            b.cos = Math.cos(b.angle);
            b.sin = Math.sin(b.angle);
        }
    }

    // ------------------------------------------------------------------ Broadphase

    private void buildGrid() {
        double maxRadius = 0.0;
        for (int i = 0; i < dynamicCount; i++) {
            maxRadius = Math.max(maxRadius, dynamic[i].boundingRadius);
        }
        cellSize = Math.max(2.0 * maxRadius, 1.0e-6);
        int table = Integer.highestOneBit(Math.max(dynamicCount * 2, 16)) << 1;
        if (head.length != table) {
            head = new int[table];
        }
        if (cellX.length < dynamicCount) {
            cellX = new int[dynamic.length];
            cellY = new int[dynamic.length];
        }
        Arrays.fill(head, -1);
        double inv = 1.0 / cellSize;
        int mask = table - 1;
        for (int i = 0; i < dynamicCount; i++) {
            Body2D b = dynamic[i];
            int cx = (int) Math.floor(b.x * inv);
            int cy = (int) Math.floor(b.y * inv);
            cellX[i] = cx;
            cellY[i] = cy;
            int slot = hash(cx, cy, mask);
            bodyNext[i] = head[slot];
            head[slot] = i;
        }
    }

    private static int hash(int cx, int cy, int mask) {
        return (cx * 73856093 ^ cy * 19349663) & mask;
    }

    /** Halb-Nachbarschaft: eigene Zelle (nur Körper mit größerem Index) plus vier Vorwärtszellen; jedes Paar einmal. */
    private void findContacts() {
        int mask = head.length - 1;
        for (int i = 0; i < dynamicCount; i++) {
            Body2D a = dynamic[i];
            int cx = cellX[i];
            int cy = cellY[i];
            for (int n = 0; n < 5; n++) {
                int tx = cx + NEIGHBOR_DX[n];
                int ty = cy + NEIGHBOR_DY[n];
                for (int j = head[hash(tx, ty, mask)]; j >= 0; j = bodyNext[j]) {
                    if (cellX[j] != tx || cellY[j] != ty || (n == 0 && j <= i)) {
                        continue;
                    }
                    Body2D b = dynamic[j];
                    double ddx = b.x - a.x;
                    double ddy = b.y - a.y;
                    double r = a.boundingRadius + b.boundingRadius;
                    if (ddx * ddx + ddy * ddy <= r * r) {
                        if (a.id < b.id) {
                            collide(a, b);
                        } else {
                            collide(b, a);
                        }
                    }
                }
            }
            double r = a.boundingRadius;
            for (int s = 0; s < staticCount; s++) {
                if (a.x + r >= staticMinX[s] && a.x - r <= staticMaxX[s]
                        && a.y + r >= staticMinY[s] && a.y - r <= staticMaxY[s]) {
                    Body2D st = statics[s];
                    if (a.id < st.id) {
                        collide(a, st);
                    } else {
                        collide(st, a);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Narrowphase

    private void collide(Body2D a, Body2D b) {
        if (a.type == Body2D.ShapeType.CIRCLE) {
            if (b.type == Body2D.ShapeType.CIRCLE) {
                circleCircle(a, b);
            } else {
                circleBox(a, b, false);
            }
        } else if (b.type == Body2D.ShapeType.CIRCLE) {
            circleBox(b, a, true);
        } else {
            boxBox(a, b);
        }
    }

    private void circleCircle(Body2D a, Body2D b) {
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double r = a.halfWidth + b.halfWidth;
        double d2 = dx * dx + dy * dy;
        if (d2 >= r * r) {
            return;
        }
        double dist = Math.sqrt(d2);
        double nxv = dist > 1e-12 ? dx / dist : 1.0;
        double nyv = dist > 1e-12 ? dy / dist : 0.0;
        double s = dist - r;
        double off = a.halfWidth + 0.5 * s;
        addContact(a, b, nxv, nyv, a.x + nxv * off, a.y + nyv * off, s, 0);
    }

    /** Kreis-Quader; {@code flip} = Quader ist Körper A des Paares (Normale A→B zeigt dann vom Quader zum Kreis). */
    private void circleBox(Body2D circle, Body2D box, boolean flip) {
        double dx = circle.x - box.x;
        double dy = circle.y - box.y;
        double lx = box.cos * dx + box.sin * dy;
        double ly = -box.sin * dx + box.cos * dy;
        double hx = box.halfWidth;
        double hy = box.halfHeight;
        double cxl = Math.max(-hx, Math.min(hx, lx));
        double cyl = Math.max(-hy, Math.min(hy, ly));
        double nlx;
        double nly;
        double s;
        if (cxl == lx && cyl == ly) { // Mittelpunkt im Quader: über die nächstgelegene Kante hinaus
            double penX = hx - Math.abs(lx);
            double penY = hy - Math.abs(ly);
            if (penX < penY) {
                nlx = lx >= 0 ? 1.0 : -1.0;
                nly = 0.0;
                s = -penX - circle.halfWidth;
            } else {
                nlx = 0.0;
                nly = ly >= 0 ? 1.0 : -1.0;
                s = -penY - circle.halfWidth;
            }
        } else {
            double ex = lx - cxl;
            double ey = ly - cyl;
            double d2 = ex * ex + ey * ey;
            double r = circle.halfWidth;
            if (d2 >= r * r) {
                return;
            }
            double dist = Math.sqrt(d2);
            nlx = ex / dist;
            nly = ey / dist;
            s = dist - r;
        }
        // Normale Quader -> Kreis in Weltkoordinaten.
        double bx = box.cos * nlx - box.sin * nly;
        double by = box.sin * nlx + box.cos * nly;
        // Kontaktpunkt: Mitte zwischen den Oberflächen, ausgehend vom Kreismittelpunkt.
        double off = circle.halfWidth + 0.5 * s;
        double pxw = circle.x - bx * off;
        double pyw = circle.y - by * off;
        if (flip) { // A = Quader, B = Kreis: Normale A→B = Quader→Kreis
            addContact(box, circle, bx, by, pxw, pyw, s, 0);
        } else { // A = Kreis, B = Quader: Normale A→B = Kreis→Quader
            addContact(circle, box, -bx, -by, pxw, pyw, s, 0);
        }
    }

    /** Box2D-Lite-artiger SAT mit Referenzkanten-Clipping (A→B-Normale, ≤ 2 Punkte). */
    private void boxBox(Body2D a, Body2D b) {
        double hax = a.halfWidth;
        double hay = a.halfHeight;
        double hbx = b.halfWidth;
        double hby = b.halfHeight;
        double dpx = b.x - a.x;
        double dpy = b.y - a.y;
        double dax = a.cos * dpx + a.sin * dpy;
        double day = -a.sin * dpx + a.cos * dpy;
        double dbx = b.cos * dpx + b.sin * dpy;
        double dby = -b.sin * dpx + b.cos * dpy;
        double c = Math.abs(a.cos * b.cos + a.sin * b.sin);
        double s = Math.abs(a.cos * b.sin - a.sin * b.cos);
        double faceAx = Math.abs(dax) - hax - (c * hbx + s * hby);
        double faceAy = Math.abs(day) - hay - (s * hbx + c * hby);
        if (faceAx > 0.0 || faceAy > 0.0) {
            return;
        }
        double faceBx = Math.abs(dbx) - (c * hax + s * hay) - hbx;
        double faceBy = Math.abs(dby) - (s * hax + c * hay) - hby;
        if (faceBx > 0.0 || faceBy > 0.0) {
            return;
        }
        int axis = 0;
        double separation = faceAx;
        double nxv = dax > 0.0 ? a.cos : -a.cos;
        double nyv = dax > 0.0 ? a.sin : -a.sin;
        if (faceAy > REL_TOL * separation + ABS_TOL * hay) {
            axis = 1;
            separation = faceAy;
            nxv = day > 0.0 ? -a.sin : a.sin;
            nyv = day > 0.0 ? a.cos : -a.cos;
        }
        if (faceBx > REL_TOL * separation + ABS_TOL * hbx) {
            axis = 2;
            separation = faceBx;
            nxv = dbx > 0.0 ? b.cos : -b.cos;
            nyv = dbx > 0.0 ? b.sin : -b.sin;
        }
        if (faceBy > REL_TOL * separation + ABS_TOL * hby) {
            axis = 3;
            nxv = dby > 0.0 ? -b.sin : b.sin;
            nyv = dby > 0.0 ? b.cos : -b.cos;
        }
        double frontX;
        double frontY;
        double front;
        double sideX;
        double sideY;
        double negSide;
        double posSide;
        if (axis == 0 || axis == 1) {
            frontX = nxv;
            frontY = nyv;
            boolean xAxis = axis == 0;
            front = a.x * frontX + a.y * frontY + (xAxis ? hax : hay);
            sideX = xAxis ? -a.sin : a.cos;
            sideY = xAxis ? a.cos : a.sin;
            double side = a.x * sideX + a.y * sideY;
            double hSide = xAxis ? hay : hax;
            negSide = -side + hSide;
            posSide = side + hSide;
            computeIncidentEdge(hbx, hby, b, frontX, frontY);
        } else {
            frontX = -nxv;
            frontY = -nyv;
            boolean xAxis = axis == 2;
            front = b.x * frontX + b.y * frontY + (xAxis ? hbx : hby);
            sideX = xAxis ? -b.sin : b.cos;
            sideY = xAxis ? b.cos : b.sin;
            double side = b.x * sideX + b.y * sideY;
            double hSide = xAxis ? hby : hbx;
            negSide = -side + hSide;
            posSide = side + hSide;
            computeIncidentEdge(hax, hay, a, frontX, frontY);
        }
        if (!clip(incident, clip1, -sideX, -sideY, negSide) || !clip(clip1, clip2, sideX, sideY, posSide)) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            double vx = clip2[2 * i];
            double vy = clip2[2 * i + 1];
            double sepI = frontX * vx + frontY * vy - front;
            if (sepI <= 0.0) {
                addContact(a, b, nxv, nyv, vx - sepI * frontX, vy - sepI * frontY, sepI, i);
            }
        }
    }

    private void computeIncidentEdge(double hx, double hy, Body2D body, double nxv, double nyv) {
        // n = -R^T * normal (im Körperraum)
        double lx = -(body.cos * nxv + body.sin * nyv);
        double ly = -(-body.sin * nxv + body.cos * nyv);
        double x0;
        double y0;
        double x1;
        double y1;
        if (Math.abs(lx) > Math.abs(ly)) {
            if (lx > 0.0) {
                x0 = hx;
                y0 = -hy;
                x1 = hx;
                y1 = hy;
            } else {
                x0 = -hx;
                y0 = hy;
                x1 = -hx;
                y1 = -hy;
            }
        } else if (ly > 0.0) {
            x0 = hx;
            y0 = hy;
            x1 = -hx;
            y1 = hy;
        } else {
            x0 = -hx;
            y0 = -hy;
            x1 = hx;
            y1 = -hy;
        }
        incident[0] = body.x + body.cos * x0 - body.sin * y0;
        incident[1] = body.y + body.sin * x0 + body.cos * y0;
        incident[2] = body.x + body.cos * x1 - body.sin * y1;
        incident[3] = body.y + body.sin * x1 + body.cos * y1;
    }

    /** Schneidet das Segment {@code in} an der Halbebene {@code n·p ≤ offset}; {@code false} bei < 2 Punkten. */
    private static boolean clip(double[] in, double[] out, double nxv, double nyv, double offset) {
        double d0 = nxv * in[0] + nyv * in[1] - offset;
        double d1 = nxv * in[2] + nyv * in[3] - offset;
        int n = 0;
        if (d0 <= 0.0) {
            out[0] = in[0];
            out[1] = in[1];
            n++;
        }
        if (d1 <= 0.0) {
            out[2 * n] = in[2];
            out[2 * n + 1] = in[3];
            n++;
        }
        if (d0 * d1 < 0.0) {
            double t = d0 / (d0 - d1);
            out[2 * n] = in[0] + t * (in[2] - in[0]);
            out[2 * n + 1] = in[1] + t * (in[3] - in[1]);
            n++;
        }
        return n == 2;
    }

    private void addContact(Body2D a, Body2D b, double nxv, double nyv, double pxv, double pyv, double s, int point) {
        if (contactCount == ia.length) {
            growContacts();
        }
        int c = contactCount++;
        ia[c] = a.id;
        ib[c] = b.id;
        nx[c] = nxv;
        ny[c] = nyv;
        px[c] = pxv;
        py[c] = pyv;
        sep[c] = s;
        long key = ((long) a.id << 34) | ((long) b.id << 2) | point;
        keys[c] = key + 1; // 0 bleibt „leer“ in der Tabelle
        int slot = warmSlot(key + 1);
        if (warmKeys[slot] == key + 1) {
            jn[c] = warmValues[2 * slot];
            jt[c] = warmValues[2 * slot + 1];
        } else {
            jn[c] = 0.0;
            jt[c] = 0.0;
        }
    }

    private int warmSlot(long key) {
        int mask = warmKeys.length - 1;
        int slot = (int) ((key * HASH_MULTIPLIER) >>> 40) & mask;
        while (warmKeys[slot] != 0L && warmKeys[slot] != key) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    private void growContacts() {
        int n = ia.length * 2;
        ia = Arrays.copyOf(ia, n);
        ib = Arrays.copyOf(ib, n);
        nx = Arrays.copyOf(nx, n);
        ny = Arrays.copyOf(ny, n);
        px = Arrays.copyOf(px, n);
        py = Arrays.copyOf(py, n);
        sep = Arrays.copyOf(sep, n);
        jn = Arrays.copyOf(jn, n);
        jt = Arrays.copyOf(jt, n);
        rax = Arrays.copyOf(rax, n);
        ray = Arrays.copyOf(ray, n);
        rbx = Arrays.copyOf(rbx, n);
        rby = Arrays.copyOf(rby, n);
        massN = Arrays.copyOf(massN, n);
        massT = Arrays.copyOf(massT, n);
        bias = Arrays.copyOf(bias, n);
        mu = Arrays.copyOf(mu, n);
        keys = Arrays.copyOf(keys, n);
    }

    // ------------------------------------------------------------------ Löser

    private void prepare(double dt) {
        double invDt = 1.0 / dt;
        for (int c = 0; c < contactCount; c++) {
            Body2D a = allBodies.get(ia[c]);
            Body2D b = allBodies.get(ib[c]);
            double nxv = nx[c];
            double nyv = ny[c];
            rax[c] = px[c] - a.x;
            ray[c] = py[c] - a.y;
            rbx[c] = px[c] - b.x;
            rby[c] = py[c] - b.y;
            double rnA = rax[c] * nyv - ray[c] * nxv;
            double rnB = rbx[c] * nyv - rby[c] * nxv;
            double kn = a.invMass + b.invMass + a.invInertia * rnA * rnA + b.invInertia * rnB * rnB;
            massN[c] = kn > 0.0 ? 1.0 / kn : 0.0;
            double rtA = rax[c] * nxv + ray[c] * nyv;
            double rtB = rbx[c] * nxv + rby[c] * nyv;
            double kt = a.invMass + b.invMass + a.invInertia * rtA * rtA + b.invInertia * rtB * rtB;
            massT[c] = kt > 0.0 ? 1.0 / kt : 0.0;
            mu[c] = Math.sqrt(a.friction * b.friction);
            double penetration = Math.min(0.0, sep[c] + LINEAR_SLOP);
            double b0 = Math.min(-BIAS_FACTOR * invDt * penetration, MAX_BIAS_VELOCITY);
            double e = Math.max(a.restitution, b.restitution);
            if (e > 0.0) {
                double dvx = (b.vx - b.omega * rby[c]) - (a.vx - a.omega * ray[c]);
                double dvy = (b.vy + b.omega * rbx[c]) - (a.vy + a.omega * rax[c]);
                double vn = dvx * nxv + dvy * nyv;
                if (vn < -RESTITUTION_THRESHOLD) {
                    b0 = Math.max(b0, -e * vn);
                }
            }
            bias[c] = b0;
        }
    }

    private void warmStart() {
        for (int c = 0; c < contactCount; c++) {
            double tx = -ny[c];
            double ty = nx[c];
            apply(ia[c], ib[c], c, nx[c] * jn[c] + tx * jt[c], ny[c] * jn[c] + ty * jt[c]);
        }
    }

    private void solve() {
        double[] v = vel;
        for (int c = 0; c < contactCount; c++) {
            int a = 3 * ia[c];
            int b = 3 * ib[c];
            double nxv = nx[c];
            double nyv = ny[c];
            double dvx = (v[b] - v[b + 2] * rby[c]) - (v[a] - v[a + 2] * ray[c]);
            double dvy = (v[b + 1] + v[b + 2] * rbx[c]) - (v[a + 1] + v[a + 2] * rax[c]);
            double vn = dvx * nxv + dvy * nyv;
            double old = jn[c];
            double next = Math.max(old + massN[c] * (-vn + bias[c]), 0.0);
            double d = next - old;
            jn[c] = next;
            if (d != 0.0) {
                apply(ia[c], ib[c], c, nxv * d, nyv * d);
                // Relativgeschwindigkeit analytisch nachführen (spart das erneute Laden beider Körper).
                double ma = invMassOf[ia[c]];
                double mb = invMassOf[ib[c]];
                double wa = invInertiaOf[ia[c]] * (rax[c] * nyv - ray[c] * nxv) * d;
                double wb = invInertiaOf[ib[c]] * (rbx[c] * nyv - rby[c] * nxv) * d;
                dvx += (ma + mb) * nxv * d - wb * rby[c] - wa * ray[c];
                dvy += (ma + mb) * nyv * d + wb * rbx[c] + wa * rax[c];
            }
            double tx = -nyv;
            double ty = nxv;
            double vt = dvx * tx + dvy * ty;
            double max = mu[c] * next;
            double oldT = jt[c];
            double nextT = Math.max(-max, Math.min(max, oldT - massT[c] * vt));
            double dt = nextT - oldT;
            jt[c] = nextT;
            if (dt != 0.0) {
                apply(ia[c], ib[c], c, tx * dt, ty * dt);
            }
        }
    }

    private void apply(int a, int b, int c, double ix, double iy) {
        double[] v = vel;
        double ma = invMassOf[a];
        double mb = invMassOf[b];
        v[3 * a] -= ma * ix;
        v[3 * a + 1] -= ma * iy;
        v[3 * a + 2] -= invInertiaOf[a] * (rax[c] * iy - ray[c] * ix);
        v[3 * b] += mb * ix;
        v[3 * b + 1] += mb * iy;
        v[3 * b + 2] += invInertiaOf[b] * (rbx[c] * iy - rby[c] * ix);
    }

    private void storeWarmStart() {
        int needed = Integer.highestOneBit(Math.max(contactCount * 2, 16)) << 1;
        if (warmKeys.length != needed) {
            warmKeys = new long[needed];
            warmValues = new double[2 * needed];
        } else {
            Arrays.fill(warmKeys, 0L);
        }
        for (int c = 0; c < contactCount; c++) {
            int slot = warmSlot(keys[c]);
            warmKeys[slot] = keys[c];
            warmValues[2 * slot] = jn[c];
            warmValues[2 * slot + 1] = jt[c];
        }
    }
}
