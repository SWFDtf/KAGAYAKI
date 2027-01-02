package de.swfdtf.state;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Historien-Puffer für Hitbox-Transformationen ({@code #5056}): speichert pro Entität Position, Orientierung und
 * halbe Ausdehnung der letzten {@code retentionMillis} (Standard 1000 ms) in flachen Ringpuffern und interpoliert
 * beliebige Zeitpunkte zwischen Ticks per binärer Suche ({@code O(log N)}).
 *
 * <p>Mit {@link #sampleInto(int, long, PoseOut)} erfolgt eine Abfrage vollständig allokationsfrei im Sub-Mikrosekunden-
 * Bereich. Nicht thread-sicher.</p>
 */
public final class HitboxHistory {

    /** Standard-Vorhaltedauer in Millisekunden (1000 ms). */
    public static final long DEFAULT_RETENTION_MILLIS = 1000L;

    /** Standard-Ringkapazität pro Entität (genügt für 1000 ms bis 128 Hz). */
    public static final int DEFAULT_CAPACITY = 128;

    private static final int DIRECT_INDEX_LIMIT = 4096;

    /**
     * Unveränderliche Hitbox-Pose zu einem Zeitpunkt.
     *
     * @param position    Mittelpunkt der Hitbox in Weltkoordinaten
     * @param orientation Orientierung (Einheitsquaternion)
     * @param halfExtents halbe Kantenlängen entlang der lokalen Achsen
     */
    public record HitboxPose(Vec3 position, Quat orientation, Vec3 halfExtents) {

        /**
         * Validiert Nicht-Null der Komponenten.
         */
        public HitboxPose {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(orientation, "orientation");
            Objects.requireNonNull(halfExtents, "halfExtents");
        }
    }

    /**
     * Wiederverwendbarer Ausgabepuffer für allokationsfreie Abfragen ({@link #sampleInto(int, long, PoseOut)}).
     */
    public static final class PoseOut {

        private double px;
        private double py;
        private double pz;
        private double qx;
        private double qy;
        private double qz;
        private double qw = 1.0;
        private double hx;
        private double hy;
        private double hz;

        /**
         * Erzeugt einen leeren Ausgabepuffer.
         */
        public PoseOut() {
        }

        /**
         * X-Koordinate der Position.
         *
         * @return X
         */
        public double px() {
            return px;
        }

        /**
         * Y-Koordinate der Position.
         *
         * @return Y
         */
        public double py() {
            return py;
        }

        /**
         * Z-Koordinate der Position.
         *
         * @return Z
         */
        public double pz() {
            return pz;
        }

        /**
         * X-Komponente des Orientierungs-Quaternions.
         *
         * @return qx
         */
        public double qx() {
            return qx;
        }

        /**
         * Y-Komponente des Orientierungs-Quaternions.
         *
         * @return qy
         */
        public double qy() {
            return qy;
        }

        /**
         * Z-Komponente des Orientierungs-Quaternions.
         *
         * @return qz
         */
        public double qz() {
            return qz;
        }

        /**
         * W-Komponente des Orientierungs-Quaternions.
         *
         * @return qw
         */
        public double qw() {
            return qw;
        }

        /**
         * Halbe Breite (lokale X-Achse).
         *
         * @return hx
         */
        public double hx() {
            return hx;
        }

        /**
         * Halbe Höhe (lokale Y-Achse).
         *
         * @return hy
         */
        public double hy() {
            return hy;
        }

        /**
         * Halbe Tiefe (lokale Z-Achse).
         *
         * @return hz
         */
        public double hz() {
            return hz;
        }

        /**
         * Wandelt den Inhalt in ein unveränderliches {@link HitboxPose}-Record um.
         *
         * @return Pose
         */
        public HitboxPose toPose() {
            return new HitboxPose(
                    new Vec3(px, py, pz),
                    new Quat(qx, qy, qz, qw),
                    new Vec3(hx, hy, hz));
        }
    }

    private static final class EntityRing {
        final long[] times;
        final double[] px;
        final double[] py;
        final double[] pz;
        final double[] qx;
        final double[] qy;
        final double[] qz;
        final double[] qw;
        final double[] hx;
        final double[] hy;
        final double[] hz;
        final int capacity;
        int head;
        int size;

        EntityRing(int capacity) {
            this.capacity = capacity;
            this.times = new long[capacity];
            this.px = new double[capacity];
            this.py = new double[capacity];
            this.pz = new double[capacity];
            this.qx = new double[capacity];
            this.qy = new double[capacity];
            this.qz = new double[capacity];
            this.qw = new double[capacity];
            this.hx = new double[capacity];
            this.hy = new double[capacity];
            this.hz = new double[capacity];
        }

        int slot(int logicalIndex) {
            int idx = head + logicalIndex;
            return idx >= capacity ? idx - capacity : idx;
        }

        void append(long timeMillis, double x, double y, double z,
                double rx, double ry, double rz, double rw,
                double ex, double ey, double ez, long retentionMillis) {
            if (size > 0) {
                int last = slot(size - 1);
                if (timeMillis < times[last]) {
                    throw new IllegalArgumentException("Zeitstempel darf nicht rückwärts laufen: "
                            + timeMillis + " < " + times[last]);
                }
                if (timeMillis == times[last]) {
                    writeAt(last, timeMillis, x, y, z, rx, ry, rz, rw, ex, ey, ez);
                    return;
                }
            }
            int writeSlot;
            if (size < capacity) {
                writeSlot = slot(size);
                size++;
            } else {
                writeSlot = head;
                head++;
                if (head == capacity) {
                    head = 0;
                }
            }
            writeAt(writeSlot, timeMillis, x, y, z, rx, ry, rz, rw, ex, ey, ez);

            // Ältere Proben außerhalb des Fensters verwerfen; genau ein Anker vor der Grenze bleibt zur Interpolation.
            long cutoff = timeMillis - retentionMillis;
            while (size > 2 && times[slot(1)] < cutoff) {
                head++;
                if (head == capacity) {
                    head = 0;
                }
                size--;
            }
        }

        void writeAt(int s, long t, double x, double y, double z,
                double rx, double ry, double rz, double rw,
                double ex, double ey, double ez) {
            times[s] = t;
            px[s] = x;
            py[s] = y;
            pz[s] = z;
            qx[s] = rx;
            qy[s] = ry;
            qz[s] = rz;
            qw[s] = rw;
            hx[s] = ex;
            hy[s] = ey;
            hz[s] = ez;
        }

        boolean sample(long queryTimeMillis, PoseOut out) {
            if (size == 0) {
                return false;
            }
            int firstSlot = head;
            if (queryTimeMillis < times[firstSlot]) {
                return false;
            }
            int lastSlot = slot(size - 1);
            if (queryTimeMillis >= times[lastSlot] || size == 1) {
                copySlot(lastSlot, out);
                return true;
            }
            if (queryTimeMillis == times[firstSlot]) {
                copySlot(firstSlot, out);
                return true;
            }
            // Binäre Suche nach größtem lo mit times[slot(lo)] <= queryTimeMillis.
            int lo = 0;
            int hi = size - 1;
            while (lo + 1 < hi) {
                int mid = (lo + hi) >>> 1;
                if (times[slot(mid)] <= queryTimeMillis) {
                    lo = mid;
                } else {
                    hi = mid;
                }
            }
            int s0 = slot(lo);
            int s1 = slot(lo + 1);
            long t0 = times[s0];
            long t1 = times[s1];
            double alpha = (double) (queryTimeMillis - t0) / (double) (t1 - t0);

            out.px = px[s0] + (px[s1] - px[s0]) * alpha;
            out.py = py[s0] + (py[s1] - py[s0]) * alpha;
            out.pz = pz[s0] + (pz[s1] - pz[s0]) * alpha;
            out.hx = hx[s0] + (hx[s1] - hx[s0]) * alpha;
            out.hy = hy[s0] + (hy[s1] - hy[s0]) * alpha;
            out.hz = hz[s0] + (hz[s1] - hz[s0]) * alpha;

            double dot = qx[s0] * qx[s1] + qy[s0] * qy[s1] + qz[s0] * qz[s1] + qw[s0] * qw[s1];
            double sign = dot < 0.0 ? -1.0 : 1.0;
            double rx = qx[s0] + (qx[s1] * sign - qx[s0]) * alpha;
            double ry = qy[s0] + (qy[s1] * sign - qy[s0]) * alpha;
            double rz = qz[s0] + (qz[s1] * sign - qz[s0]) * alpha;
            double rw = qw[s0] + (qw[s1] * sign - qw[s0]) * alpha;
            double len = Math.sqrt(rx * rx + ry * ry + rz * rz + rw * rw);
            if (len > 0.0) {
                double inv = 1.0 / len;
                out.qx = rx * inv;
                out.qy = ry * inv;
                out.qz = rz * inv;
                out.qw = rw * inv;
            } else {
                out.qx = 0.0;
                out.qy = 0.0;
                out.qz = 0.0;
                out.qw = 1.0;
            }
            return true;
        }

        void copySlot(int s, PoseOut out) {
            out.px = px[s];
            out.py = py[s];
            out.pz = pz[s];
            out.qx = qx[s];
            out.qy = qy[s];
            out.qz = qz[s];
            out.qw = qw[s];
            out.hx = hx[s];
            out.hy = hy[s];
            out.hz = hz[s];
        }
    }

    private final long retentionMillis;
    private final int capacityPerEntity;
    private final EntityRing[] directRings = new EntityRing[DIRECT_INDEX_LIMIT];
    private final Map<Integer, EntityRing> overflowRings = new HashMap<>();
    private int[] activeIds = new int[64];
    private int activeCount;

    /**
     * Erzeugt einen Historien-Puffer mit 1000 ms Vorhaltedauer und Kapazität 128 pro Entität.
     */
    public HitboxHistory() {
        this(DEFAULT_RETENTION_MILLIS, DEFAULT_CAPACITY);
    }

    /**
     * Erzeugt einen Historien-Puffer mit konfigurierbarer Dauer und Kapazität.
     *
     * @param retentionMillis   Vorhaltedauer in Millisekunden ({@code > 0})
     * @param capacityPerEntity maximale Anzahl gespeicherter Ticks je Entität ({@code >= 2})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public HitboxHistory(long retentionMillis, int capacityPerEntity) {
        if (retentionMillis <= 0L) {
            throw new IllegalArgumentException("retentionMillis muss positiv sein");
        }
        if (capacityPerEntity < 2) {
            throw new IllegalArgumentException("capacityPerEntity muss >= 2 sein");
        }
        this.retentionMillis = retentionMillis;
        this.capacityPerEntity = capacityPerEntity;
    }

    /**
     * Zeichnet die Hitbox-Transformation einer Entität zum angegebenen Tick-Zeitpunkt auf.
     *
     * @param entityId    Entitäts-ID
     * @param timeMillis  Zeitstempel in Millisekunden (monoton je Entität)
     * @param position    Mittelpunkt in Weltkoordinaten
     * @param orientation Orientierung (wird normiert)
     * @param halfExtents halbe Ausdehnungen (positiv)
     */
    public void record(int entityId, long timeMillis, Vec3 position, Quat orientation, Vec3 halfExtents) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(halfExtents, "halfExtents");
        if (!(halfExtents.x() > 0.0) || !(halfExtents.y() > 0.0) || !(halfExtents.z() > 0.0)) {
            throw new IllegalArgumentException("halfExtents müssen positiv sein");
        }
        Quat q = orientation.normalize();
        EntityRing ring = getOrCreateRing(entityId);
        ring.append(timeMillis, position.x(), position.y(), position.z(),
                q.x(), q.y(), q.z(), q.w(),
                halfExtents.x(), halfExtents.y(), halfExtents.z(), retentionMillis);
    }

    /**
     * Fragt die historische Pose einer Entität allokationsfrei ab (mit linearer/NLERP-Interpolation zwischen Ticks).
     *
     * @param entityId        Entitäts-ID
     * @param queryTimeMillis Zielzeitpunkt in Millisekunden
     * @param out             Ausgabepuffer
     * @return {@code true}, wenn eine Pose für den Zeitpunkt verfügbar ist
     */
    public boolean sampleInto(int entityId, long queryTimeMillis, PoseOut out) {
        EntityRing ring = findRing(entityId);
        if (ring == null) {
            return false;
        }
        return ring.sample(queryTimeMillis, out);
    }

    /**
     * Fragt die historische Pose einer Entität als unveränderliches {@link HitboxPose}-Objekt ab.
     *
     * @param entityId        Entitäts-ID
     * @param queryTimeMillis Zielzeitpunkt in Millisekunden
     * @return interpolierte Pose oder {@code null}, wenn kein Eintrag vorliegt
     */
    public HitboxPose sample(int entityId, long queryTimeMillis) {
        PoseOut out = new PoseOut();
        return sampleInto(entityId, queryTimeMillis, out) ? out.toPose() : null;
    }

    /**
     * Entfernt die gesamte Historie einer Entität.
     *
     * @param entityId Entitäts-ID
     */
    public void removeEntity(int entityId) {
        boolean removed;
        if (entityId >= 0 && entityId < DIRECT_INDEX_LIMIT) {
            removed = directRings[entityId] != null;
            directRings[entityId] = null;
        } else {
            removed = overflowRings.remove(entityId) != null;
        }
        if (removed) {
            for (int i = 0; i < activeCount; i++) {
                if (activeIds[i] == entityId) {
                    activeIds[i] = activeIds[--activeCount];
                    break;
                }
            }
        }
    }

    /**
     * Vorhaltedauer in Millisekunden.
     *
     * @return Vorhaltedauer
     */
    public long retentionMillis() {
        return retentionMillis;
    }

    /**
     * Anzahl gespeicherter Zeitstempel für eine Entität.
     *
     * @param entityId Entitäts-ID
     * @return Anzahl Proben
     */
    public int sampleCount(int entityId) {
        EntityRing ring = findRing(entityId);
        return ring != null ? ring.size : 0;
    }

    /**
     * Ältester gespeicherter Zeitstempel einer Entität.
     *
     * @param entityId Entitäts-ID
     * @return Zeitstempel in ms oder {@link Long#MIN_VALUE}, falls unbekannt
     */
    public long oldestTimeMillis(int entityId) {
        EntityRing ring = findRing(entityId);
        return ring != null && ring.size > 0 ? ring.times[ring.head] : Long.MIN_VALUE;
    }

    /**
     * Neuester gespeicherter Zeitstempel einer Entität.
     *
     * @param entityId Entitäts-ID
     * @return Zeitstempel in ms oder {@link Long#MIN_VALUE}, falls unbekannt
     */
    public long newestTimeMillis(int entityId) {
        EntityRing ring = findRing(entityId);
        return ring != null && ring.size > 0 ? ring.times[ring.slot(ring.size - 1)] : Long.MIN_VALUE;
    }

    /**
     * Anzahl aktuell verfolgter Entitäten.
     *
     * @return Anzahl Entitäten
     */
    public int entityCount() {
        return activeCount;
    }

    /**
     * Paketinterne Iteration über alle verfolgten Entitäts-IDs ohne Allokation.
     *
     * @param index Index {@code [0, entityCount())}
     * @return Entitäts-ID
     */
    int entityIdAt(int index) {
        return activeIds[index];
    }

    private EntityRing findRing(int entityId) {
        if (entityId >= 0 && entityId < DIRECT_INDEX_LIMIT) {
            return directRings[entityId];
        }
        return overflowRings.get(entityId);
    }

    private EntityRing getOrCreateRing(int entityId) {
        EntityRing existing = findRing(entityId);
        if (existing != null) {
            return existing;
        }
        EntityRing created = new EntityRing(capacityPerEntity);
        if (entityId >= 0 && entityId < DIRECT_INDEX_LIMIT) {
            directRings[entityId] = created;
        } else {
            overflowRings.put(entityId, created);
        }
        if (activeCount == activeIds.length) {
            int[] grown = new int[activeIds.length * 2];
            System.arraycopy(activeIds, 0, grown, 0, activeCount);
            activeIds = grown;
        }
        activeIds[activeCount++] = entityId;
        return created;
    }
}
