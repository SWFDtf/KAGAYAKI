package de.swfdtf.state;

import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Client-seitige Projektilvorhersage und Abgleich mit Server-Projektilen über Spawn-IDs ({@code #5057}):
 * Beim lokalen Schuss wird sofort ein vorhergesagtes Projektil mit eindeutiger {@code spawnId} erzeugt. Trifft
 * später der autoritative Server-Spawn mit derselben {@code spawnId} ein, verschmilzt das bestehende Projektil
 * nahtlos ohne Doppel-Spawn und ohne sichtbaren Positionssprung (der visuelle Versatz klingt exponentiell ab).
 *
 * <p>Unbestätigte Vorhersagen verfallen nach {@code predictionTimeoutSeconds}. Nicht thread-sicher.</p>
 */
public final class PredictedProjectile {

    /** Standard-Ablaufzeit unbestätigter Projektilvorhersagen in Sekunden. */
    public static final double DEFAULT_TIMEOUT_SECONDS = 0.5;

    /** Standard-Abklingrate des visuellen Versatzes beim Verschmelzen (1/s). */
    public static final double DEFAULT_BLEND_RATE = 18.0;

    /**
     * Autoritätsstatus eines verfolgten Projektils.
     */
    public enum Authority {
        /** Lokal vorhergesagt, noch nicht vom Server bestätigt. */
        PREDICTED,
        /** Vorhergesagt und mit einem autoritativen Server-Projektil verschmolzen. */
        CONFIRMED,
        /** Autoritativer Spawn eines anderen Spielers ohne lokale Vorhersage. */
        REMOTE
    }

    /**
     * Unveränderliche Momentaufnahme eines aktiven Projektils.
     *
     * @param spawnId        client-seitige Korrelations-ID ({@code 0} bei rein fremden Projektilen)
     * @param serverEntityId autoritative Server-Entitäts-ID ({@code -1}, solange unbestätigt)
     * @param position       logische (vorhergesagte oder autoritative) Position
     * @param visualPosition geglättete Darstellungsposition
     * @param velocity       Geschwindigkeit in m/s
     * @param ageSeconds     Alter des Projektils in Sekunden
     * @param authority      Autoritätsstatus
     */
    public record Snapshot(
            long spawnId,
            int serverEntityId,
            Vec3 position,
            Vec3 visualPosition,
            Vec3 velocity,
            double ageSeconds,
            Authority authority) {
    }

    /**
     * Diagnosezähler für Spawn- und Verschmelzungsvorgänge.
     *
     * @param activeCount        aktuell aktive Projektile
     * @param predictedSpawns    Anzahl lokal vorhergesagter Spawns
     * @param mergedSpawns       Anzahl nahtlos verschmolzener Server-Bestätigungen
     * @param remoteSpawns       Anzahl fremder Projektile ohne lokale Vorhersage
     * @param expiredPredictions Anzahl abgelaufener unbestätigter Vorhersagen
     * @param visibleSpawnEvents Gesamtzahl sichtbarer Spawn-Ereignisse (bleibt beim Verschmelzen unverändert)
     */
    public record Stats(
            int activeCount,
            long predictedSpawns,
            long mergedSpawns,
            long remoteSpawns,
            long expiredPredictions,
            long visibleSpawnEvents) {
    }

    private static final double OFFSET_EPSILON = 1.0e-5;

    private static final class Entry {
        long spawnId;
        int serverEntityId;
        Vec3 position;
        Vec3 visualOffset;
        Vec3 velocity;
        double ageSeconds;
        double createdAtSeconds;
        Authority authority;

        Entry(long spawnId, int serverEntityId, Vec3 position, Vec3 velocity,
                double ageSeconds, double createdAtSeconds, Authority authority) {
            this.spawnId = spawnId;
            this.serverEntityId = serverEntityId;
            this.position = position;
            this.visualOffset = Vec3.ZERO;
            this.velocity = velocity;
            this.ageSeconds = ageSeconds;
            this.createdAtSeconds = createdAtSeconds;
            this.authority = authority;
        }

        Vec3 visualPosition() {
            return position.add(visualOffset);
        }

        Snapshot toSnapshot() {
            return new Snapshot(spawnId, serverEntityId, position, visualPosition(), velocity, ageSeconds, authority);
        }
    }

    private final double predictionTimeoutSeconds;
    private final double mergeBlendRate;
    private final Map<Long, Entry> bySpawnId = new LinkedHashMap<>();
    private final Map<Integer, Entry> byServerId = new LinkedHashMap<>();
    private final List<Entry> active = new ArrayList<>();
    private long nextSpawnId = 1L;
    private long predictedSpawns;
    private long mergedSpawns;
    private long remoteSpawns;
    private long expiredPredictions;
    private long visibleSpawnEvents;

    /**
     * Erzeugt einen Projektil-Vorhersage-Verwalter mit Standardparametern.
     */
    public PredictedProjectile() {
        this(DEFAULT_TIMEOUT_SECONDS, DEFAULT_BLEND_RATE);
    }

    /**
     * Erzeugt einen Projektil-Vorhersage-Verwalter.
     *
     * @param predictionTimeoutSeconds Ablaufzeit unbestätigter Vorhersagen in Sekunden ({@code > 0})
     * @param mergeBlendRate           exponentielle Abklingrate des visuellen Versatzes in {@code 1/s} ({@code > 0})
     * @throws IllegalArgumentException bei nicht positiven Parametern
     */
    public PredictedProjectile(double predictionTimeoutSeconds, double mergeBlendRate) {
        if (!Double.isFinite(predictionTimeoutSeconds) || !(predictionTimeoutSeconds > 0.0)) {
            throw new IllegalArgumentException("predictionTimeoutSeconds muss positiv sein");
        }
        if (!Double.isFinite(mergeBlendRate) || !(mergeBlendRate > 0.0)) {
            throw new IllegalArgumentException("mergeBlendRate muss positiv sein");
        }
        this.predictionTimeoutSeconds = predictionTimeoutSeconds;
        this.mergeBlendRate = mergeBlendRate;
    }

    /**
     * Spawnt sofort ein lokal vorhergesagtes Projektil und vergibt eine eindeutige {@code spawnId}.
     *
     * @param origin     Startposition
     * @param velocity   Startgeschwindigkeit in m/s
     * @param nowSeconds aktuelle Client-Zeit in Sekunden
     * @return vergebene {@code spawnId} zur Übermittlung an den Server
     */
    public long spawnPredicted(Vec3 origin, Vec3 velocity, double nowSeconds) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(velocity, "velocity");
        long spawnId = nextSpawnId++;
        Entry entry = new Entry(spawnId, -1, origin, velocity, 0.0, nowSeconds, Authority.PREDICTED);
        bySpawnId.put(spawnId, entry);
        active.add(entry);
        predictedSpawns++;
        visibleSpawnEvents++;
        return spawnId;
    }

    /**
     * Gleicht einen autoritativen Server-Projektil-Spawn mit lokalen Vorhersagen ab. Existiert bereits ein
     * Projektil mit derselben {@code spawnId}, werden Server-ID, Position und Geschwindigkeit nahtlos übernommen,
     * ohne ein zweites Projektil oder ein weiteres sichtbares Spawn-Ereignis auszulösen.
     *
     * @param spawnId          vom Schützen mitgesendete Spawn-ID ({@code <= 0} für fremde Projektile)
     * @param serverEntityId   autoritative Entitäts-ID des Servers ({@code >= 0})
     * @param serverPosition   autoritative Position
     * @param serverVelocity   autoritative Geschwindigkeit
     * @param serverAgeSeconds Alter des Projektils auf dem Server in Sekunden ({@code >= 0})
     * @param nowSeconds       aktuelle Client-Zeit in Sekunden
     * @return {@code true}, wenn ein vorhergesagtes Projektil verschmolzen wurde; {@code false} bei neuem Fremd-Spawn
     */
    public boolean reconcileServerSpawn(
            long spawnId,
            int serverEntityId,
            Vec3 serverPosition,
            Vec3 serverVelocity,
            double serverAgeSeconds,
            double nowSeconds) {
        Objects.requireNonNull(serverPosition, "serverPosition");
        Objects.requireNonNull(serverVelocity, "serverVelocity");
        if (serverEntityId < 0) {
            throw new IllegalArgumentException("serverEntityId muss >= 0 sein");
        }
        if (!Double.isFinite(serverAgeSeconds) || serverAgeSeconds < 0.0) {
            throw new IllegalArgumentException("serverAgeSeconds muss >= 0 sein");
        }

        Entry existingByServer = byServerId.get(serverEntityId);
        if (existingByServer != null) {
            adoptAuthoritativeState(existingByServer, serverPosition, serverVelocity, serverAgeSeconds);
            return existingByServer.authority == Authority.CONFIRMED;
        }

        if (spawnId > 0L) {
            Entry predicted = bySpawnId.get(spawnId);
            if (predicted != null) {
                adoptAuthoritativeState(predicted, serverPosition, serverVelocity, serverAgeSeconds);
                predicted.serverEntityId = serverEntityId;
                predicted.authority = Authority.CONFIRMED;
                byServerId.put(serverEntityId, predicted);
                mergedSpawns++;
                return true;
            }
        }

        Entry remote = new Entry(Math.max(0L, spawnId), serverEntityId, serverPosition, serverVelocity,
                serverAgeSeconds, nowSeconds, Authority.REMOTE);
        byServerId.put(serverEntityId, remote);
        if (spawnId > 0L) {
            bySpawnId.put(spawnId, remote);
        }
        active.add(remote);
        remoteSpawns++;
        visibleSpawnEvents++;
        return false;
    }

    /**
     * Aktualisiert ein bereits bekanntes Server-Projektil unter Erhalt der visuellen Stetigkeit.
     *
     * @param serverEntityId Server-Entitäts-ID
     * @param serverPosition autoritative Position
     * @param serverVelocity autoritative Geschwindigkeit
     * @return {@code true}, wenn das Projektil existiert
     */
    public boolean reconcileServerUpdate(int serverEntityId, Vec3 serverPosition, Vec3 serverVelocity) {
        Objects.requireNonNull(serverPosition, "serverPosition");
        Objects.requireNonNull(serverVelocity, "serverVelocity");
        Entry entry = byServerId.get(serverEntityId);
        if (entry == null) {
            return false;
        }
        adoptAuthoritativeState(entry, serverPosition, serverVelocity, entry.ageSeconds);
        return true;
    }

    /**
     * Entfernt ein Projektil anhand seiner Server-Entitäts-ID.
     *
     * @param serverEntityId Server-Entitäts-ID
     * @return {@code true}, wenn ein Projektil entfernt wurde
     */
    public boolean despawnServer(int serverEntityId) {
        Entry entry = byServerId.remove(serverEntityId);
        if (entry == null) {
            return false;
        }
        if (entry.spawnId > 0L) {
            bySpawnId.remove(entry.spawnId);
        }
        active.remove(entry);
        return true;
    }

    /**
     * Simuliert alle aktiven Projektile um {@code dtSeconds} vorwärts, lässt Verschmelzungsversätze abklingen und
     * bereinigt abgelaufene unbestätigte Vorhersagen.
     *
     * @param dtSeconds  Zeitschritt in Sekunden ({@code >= 0})
     * @param nowSeconds aktuelle Zeit in Sekunden
     */
    public void step(double dtSeconds, double nowSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds muss >= 0 sein");
        }
        double decay = Math.exp(-mergeBlendRate * dtSeconds);
        for (int i = active.size() - 1; i >= 0; i--) {
            Entry entry = active.get(i);
            if (entry.authority == Authority.PREDICTED
                    && nowSeconds - entry.createdAtSeconds >= predictionTimeoutSeconds) {
                active.remove(i);
                bySpawnId.remove(entry.spawnId);
                expiredPredictions++;
                continue;
            }
            entry.position = entry.position.addScaled(entry.velocity, dtSeconds);
            entry.ageSeconds += dtSeconds;
            if (entry.visualOffset.lengthSquared() > 0.0) {
                Vec3 nextOffset = entry.visualOffset.scale(decay);
                entry.visualOffset = nextOffset.length() <= OFFSET_EPSILON ? Vec3.ZERO : nextOffset;
            }
        }
    }

    /**
     * Momentaufnahme eines Projektils über seine {@code spawnId}.
     *
     * @param spawnId client-seitige Spawn-ID
     * @return Snapshot oder {@code null}
     */
    public Snapshot bySpawnId(long spawnId) {
        Entry entry = bySpawnId.get(spawnId);
        return entry != null ? entry.toSnapshot() : null;
    }

    /**
     * Momentaufnahme eines Projektils über seine Server-Entitäts-ID.
     *
     * @param serverEntityId autoritative Entitäts-ID
     * @return Snapshot oder {@code null}
     */
    public Snapshot byServerEntityId(int serverEntityId) {
        Entry entry = byServerId.get(serverEntityId);
        return entry != null ? entry.toSnapshot() : null;
    }

    /**
     * Unveränderliche Liste aller aktuell aktiven Projektile.
     *
     * @return aktive Projektile
     */
    public List<Snapshot> activeProjectiles() {
        List<Snapshot> out = new ArrayList<>(active.size());
        for (Entry entry : active) {
            out.add(entry.toSnapshot());
        }
        return List.copyOf(out);
    }

    /**
     * Aktuelle Diagnosezähler.
     *
     * @return Statistik
     */
    public Stats stats() {
        return new Stats(active.size(), predictedSpawns, mergedSpawns, remoteSpawns,
                expiredPredictions, visibleSpawnEvents);
    }

    private static void adoptAuthoritativeState(Entry entry, Vec3 serverPos, Vec3 serverVel, double serverAge) {
        Vec3 prevVisual = entry.visualPosition();
        entry.position = serverPos;
        entry.velocity = serverVel;
        entry.ageSeconds = serverAge;
        entry.visualOffset = prevVisual.sub(serverPos);
    }
}
