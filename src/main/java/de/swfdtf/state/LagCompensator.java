package de.swfdtf.state;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;
import java.util.Optional;

/**
 * Server-seitige Lag-Kompensation für Trefferprüfungen ({@code #5055}): spult die Hitboxen aller Entitäten über
 * {@link HitboxHistory} auf den historischen Zeitpunkt zurück, den der Schütze gesehen hat
 * ({@code serverTime - min(maxRewind, rtt + interpolationDelay)}), und prüft den Schussstrahl exakt gegen die
 * orientierte historische Hitbox (OBB-Slab-Test).
 *
 * <p>Nicht thread-sicher; läuft auf dem autoritativen Server-Tick.</p>
 */
public final class LagCompensator {

    /**
     * Ergebnis eines bestätigten Treffers auf einer historischen Hitbox.
     *
     * @param entityId            getroffene Entitäts-ID
     * @param distance            Entfernung entlang des Strahls in Metern
     * @param hitPoint            Trefferpunkt in Weltkoordinaten
     * @param evaluatedTimeMillis historischer Zeitpunkt der Trefferprüfung in Millisekunden
     */
    public record RayHit(int entityId, double distance, Vec3 hitPoint, long evaluatedTimeMillis) {
    }

    private final HitboxHistory history;
    private final long maxRewindMillis;
    private final HitboxHistory.PoseOut scratchPose = new HitboxHistory.PoseOut();

    /**
     * Erzeugt einen Lag-Kompensator mit maximalem Rückspulfenster gleich {@link HitboxHistory#retentionMillis()}.
     *
     * @param history Historien-Puffer der Hitboxen
     */
    public LagCompensator(HitboxHistory history) {
        this(history, Objects.requireNonNull(history, "history").retentionMillis());
    }

    /**
     * Erzeugt einen Lag-Kompensator mit begrenztem Rückspulfenster.
     *
     * @param history         Historien-Puffer der Hitboxen
     * @param maxRewindMillis maximal zulässiges Rückspulen in Millisekunden ({@code 1 .. history.retentionMillis()})
     * @throws IllegalArgumentException bei ungültigem Rückspulfenster
     */
    public LagCompensator(HitboxHistory history, long maxRewindMillis) {
        this.history = Objects.requireNonNull(history, "history");
        if (maxRewindMillis <= 0L || maxRewindMillis > history.retentionMillis()) {
            throw new IllegalArgumentException("maxRewindMillis außerhalb [1, " + history.retentionMillis() + "]");
        }
        this.maxRewindMillis = maxRewindMillis;
    }

    /**
     * Berechnet den geklemmten historischen Prüfzeitpunkt aus Serverzeit, RTT (Snapshot-Hinweg + Schuss-Rückweg) und
     * client-seitigem Interpolationsverzug.
     *
     * @param serverTimeMillis         Empfangszeit auf dem Server in ms
     * @param rttMillis                gemessene Round-Trip-Time des Schützen in ms ({@code >= 0})
     * @param interpolationDelayMillis Interpolationsverzug des Clients in ms ({@code >= 0})
     * @return geklemmter historischer Zeitpunkt in ms
     */
    public long computeRewindTime(long serverTimeMillis, long rttMillis, long interpolationDelayMillis) {
        long clampedRtt = Math.max(0L, rttMillis);
        long clampedInterp = Math.max(0L, interpolationDelayMillis);
        long rewind = Math.min(maxRewindMillis, clampedRtt + clampedInterp);
        return serverTimeMillis - rewind;
    }

    /**
     * Prüft einen Schuss gegen die historische Szene zum Zeitpunkt, den der Schütze gesehen hat.
     *
     * @param origin                   Strahlursprung in Weltkoordinaten
     * @param direction                Strahlrichtung (wird normiert)
     * @param maxDistance              maximale Reichweite in Metern ({@code > 0})
     * @param serverTimeMillis         aktuelle Serverzeit in ms
     * @param rttMillis                RTT des Schützen in ms
     * @param interpolationDelayMillis Interpolationsverzug des Clients in ms
     * @param shooterEntityId          ID des Schützen (wird übersprungen)
     * @return nächster Treffer oder leer
     */
    public Optional<RayHit> verifyShot(
            Vec3 origin,
            Vec3 direction,
            double maxDistance,
            long serverTimeMillis,
            long rttMillis,
            long interpolationDelayMillis,
            int shooterEntityId) {
        long evalTime = computeRewindTime(serverTimeMillis, rttMillis, interpolationDelayMillis);
        return raycast(origin, direction, maxDistance, evalTime, shooterEntityId);
    }

    /**
     * Prüft einen Schuss mit explizit vom Client gemeldetem Ansichtszeitpunkt, geklemmt auf
     * {@code [serverTimeMillis - maxRewindMillis, serverTimeMillis]}.
     *
     * @param origin               Strahlursprung in Weltkoordinaten
     * @param direction            Strahlrichtung (wird normiert)
     * @param maxDistance          maximale Reichweite in Metern ({@code > 0})
     * @param clientViewTimeMillis vom Client gesehene Weltzeit in ms
     * @param serverTimeMillis     aktuelle Serverzeit in ms
     * @param shooterEntityId      ID des Schützen (wird übersprungen)
     * @return nächster Treffer oder leer
     */
    public Optional<RayHit> verifyShotAt(
            Vec3 origin,
            Vec3 direction,
            double maxDistance,
            long clientViewTimeMillis,
            long serverTimeMillis,
            int shooterEntityId) {
        long minAllowed = serverTimeMillis - maxRewindMillis;
        long evalTime = Math.max(minAllowed, Math.min(serverTimeMillis, clientViewTimeMillis));
        return raycast(origin, direction, maxDistance, evalTime, shooterEntityId);
    }

    /**
     * Führt einen Strahltest gegen alle historischen Hitboxen zum exakten Zeitpunkt {@code queryTimeMillis} aus.
     *
     * @param origin          Strahlursprung
     * @param direction       Strahlrichtung (wird normiert)
     * @param maxDistance     maximale Reichweite ({@code > 0})
     * @param queryTimeMillis Prüfzeitpunkt in ms
     * @param ignoreEntityId  zu überspringende Entitäts-ID (z. B. Schütze)
     * @return nächster Treffer oder leer
     */
    public Optional<RayHit> raycast(
            Vec3 origin,
            Vec3 direction,
            double maxDistance,
            long queryTimeMillis,
            int ignoreEntityId) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(direction, "direction");
        if (!Double.isFinite(maxDistance) || !(maxDistance > 0.0)) {
            throw new IllegalArgumentException("maxDistance muss positiv und endlich sein");
        }
        Vec3 dir = direction.normalize();
        if (dir.lengthSquared() == 0.0) {
            throw new IllegalArgumentException("direction darf nicht der Nullvektor sein");
        }

        int bestEntity = -1;
        double bestDist = Double.POSITIVE_INFINITY;
        int count = history.entityCount();
        for (int i = 0; i < count; i++) {
            int entityId = history.entityIdAt(i);
            if (entityId == ignoreEntityId) {
                continue;
            }
            if (!history.sampleInto(entityId, queryTimeMillis, scratchPose)) {
                continue;
            }
            double dist = intersectObb(origin, dir, maxDistance, scratchPose);
            if (dist >= 0.0 && (dist < bestDist || (dist == bestDist && entityId < bestEntity))) {
                bestDist = dist;
                bestEntity = entityId;
            }
        }
        if (bestEntity < 0) {
            return Optional.empty();
        }
        return Optional.of(new RayHit(bestEntity, bestDist, origin.addScaled(dir, bestDist), queryTimeMillis));
    }

    /**
     * Prüft gezielt eine einzelne Ziel-Entität zum Zeitpunkt {@code queryTimeMillis}.
     *
     * @param targetEntityId  Ziel-Entität
     * @param origin          Strahlursprung
     * @param direction       Strahlrichtung
     * @param maxDistance     maximale Reichweite
     * @param queryTimeMillis Prüfzeitpunkt in ms
     * @return {@code true} bei Treffer
     */
    public boolean verifyTargetHit(
            int targetEntityId,
            Vec3 origin,
            Vec3 direction,
            double maxDistance,
            long queryTimeMillis) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(direction, "direction");
        Vec3 dir = direction.normalize();
        if (dir.lengthSquared() == 0.0 || !(maxDistance > 0.0)) {
            return false;
        }
        if (!history.sampleInto(targetEntityId, queryTimeMillis, scratchPose)) {
            return false;
        }
        return intersectObb(origin, dir, maxDistance, scratchPose) >= 0.0;
    }

    /**
     * Maximales Rückspulfenster in Millisekunden.
     *
     * @return maximales Rückspulfenster
     */
    public long maxRewindMillis() {
        return maxRewindMillis;
    }

    // Exakter Strahl-OBB-Schnitt in lokalem Raum der Hitbox (Kay-Kajiya-Slab-Verfahren); -1.0 bei Fehlschuss.
    private static double intersectObb(Vec3 origin, Vec3 dir, double maxDistance, HitboxHistory.PoseOut pose) {
        Quat invRot = new Quat(-pose.qx(), -pose.qy(), -pose.qz(), pose.qw());
        Vec3 relOrigin = new Vec3(origin.x() - pose.px(), origin.y() - pose.py(), origin.z() - pose.pz());
        Vec3 localOrigin = invRot.rotate(relOrigin);
        Vec3 localDir = invRot.rotate(dir);

        double tMin = 0.0;
        double tMax = maxDistance;
        double[] o = {localOrigin.x(), localOrigin.y(), localOrigin.z()};
        double[] d = {localDir.x(), localDir.y(), localDir.z()};
        double[] h = {pose.hx(), pose.hy(), pose.hz()};

        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(d[axis]) < 1.0e-12) {
                if (o[axis] < -h[axis] || o[axis] > h[axis]) {
                    return -1.0;
                }
            } else {
                double invD = 1.0 / d[axis];
                double t1 = (-h[axis] - o[axis]) * invD;
                double t2 = (h[axis] - o[axis]) * invD;
                if (t1 > t2) {
                    double tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                }
                tMin = Math.max(tMin, t1);
                tMax = Math.min(tMax, t2);
                if (tMin > tMax) {
                    return -1.0;
                }
            }
        }
        return tMin;
    }
}
