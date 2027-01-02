package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Prioritäts-Akkumulator für das Snapshot-Budget ({@code #5052}): verteilt ein begrenztes Byte-Budget pro Tick
 * nach Distanz, Wichtigkeit und Wartezeit auf relevante Entitäten. Nicht gesendete Entitäten sammeln weiter
 * Priorität und erhalten kurz vor Ablauf der maximalen Wartezeit einen Starvation-Boost, sodass keine relevante
 * Entität dauerhaft verhungert.
 *
 * <p>Nach dem Versand wird der Akkumulator einer Entität auf null zurückgesetzt. Nicht mehr relevante Entitäten
 * werden aus dem internen Zustand entfernt. Nicht thread-sicher.</p>
 */
public final class ReplicationPrioritizer {

    /**
     * Konfiguration des Prioritäts-Akkumulators.
     *
     * @param distanceScale       Distanzskala in Weltraumeinheiten für den Abfall {@code 1 / (1 + d / scale)}
     * @param waitWeightPerSecond linearer Wartezeit-Multiplikator je Sekunde seit dem letzten Update
     * @param maxWaitSeconds      Ziel-Höchstwartezeit in Sekunden, vor deren Ablauf ein Boost greift
     * @param starvationBoost     zusätzliche Priorität bei Annäherung an {@code maxWaitSeconds}
     */
    public record Config(
            double distanceScale,
            double waitWeightPerSecond,
            double maxWaitSeconds,
            double starvationBoost) {

        /**
         * Validiert die Konfigurationswerte.
         *
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public Config {
            if (!Double.isFinite(distanceScale) || !(distanceScale > 0.0)) {
                throw new IllegalArgumentException("distanceScale muss positiv und endlich sein");
            }
            if (!Double.isFinite(waitWeightPerSecond) || waitWeightPerSecond < 0.0) {
                throw new IllegalArgumentException("waitWeightPerSecond muss >= 0 und endlich sein");
            }
            if (!Double.isFinite(maxWaitSeconds) || !(maxWaitSeconds > 0.0)) {
                throw new IllegalArgumentException("maxWaitSeconds muss positiv und endlich sein");
            }
            if (!Double.isFinite(starvationBoost) || starvationBoost < 0.0) {
                throw new IllegalArgumentException("starvationBoost muss >= 0 und endlich sein");
            }
        }

        /**
         * Standardkonfiguration (Skala 25 m, Wartegewicht 2/s, Ziel-Maximalwartezeit 1,0 s, Boost 1000).
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(25.0, 2.0, 1.0, 1_000.0);
        }
    }

    /**
     * Beschreibung einer für den aktuellen Tick relevanten Entität.
     *
     * @param entityId   eindeutige Entitäts-ID
     * @param distance   Abstand zum Betrachter ({@code >= 0})
     * @param importance Basiswichtigkeit ({@code > 0})
     * @param byteCost   serialisierte Größe dieses Updates in Bytes ({@code > 0})
     */
    public record EntitySnapshotInfo(int entityId, double distance, double importance, int byteCost) {

        /**
         * Validiert die Entitätsangaben.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public EntitySnapshotInfo {
            if (!Double.isFinite(distance) || distance < 0.0) {
                throw new IllegalArgumentException("distance muss >= 0 und endlich sein");
            }
            if (!Double.isFinite(importance) || !(importance > 0.0)) {
                throw new IllegalArgumentException("importance muss positiv und endlich sein");
            }
            if (byteCost <= 0) {
                throw new IllegalArgumentException("byteCost muss positiv sein");
            }
        }
    }

    /**
     * Ergebnis einer Budget-Verteilung für einen Tick.
     *
     * @param entityIds           ausgewählte Entitäts-IDs in absteigender Prioritätsreihenfolge
     * @param bytesUsed           verbrauchte Bytes ({@code <= budgetBytes})
     * @param maxStalenessSeconds größte verbleibende Wartezeit aller relevanten Entitäten nach diesem Tick
     */
    public record Allocation(int[] entityIds, int bytesUsed, double maxStalenessSeconds) {
    }

    private static final double DEFAULT_INITIAL_DT = 1.0 / 60.0;
    private static final double BOOST_THRESHOLD_RATIO = 0.50;

    private static final class Entry {
        double accumulator;
        double lastSentSeconds;
    }

    private record ScoredEntity(EntitySnapshotInfo info, double score, double waitSeconds) {
    }

    private final Config config;
    private final Map<Integer, Entry> entries = new HashMap<>();
    private double lastTickSeconds = Double.NaN;

    /**
     * Erzeugt einen Priorisierer mit Standardkonfiguration.
     */
    public ReplicationPrioritizer() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Priorisierer mit gegebener Konfiguration.
     *
     * @param config Konfiguration
     */
    public ReplicationPrioritizer(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Wählt unter dem gegebenen Byte-Budget die zu replizierenden Entitäten für den Zeitpunkt {@code nowSeconds}.
     *
     * @param relevantEntities Liste der für diesen Client relevanten Entitäten
     * @param budgetBytes      verfügbares Budget in Bytes ({@code >= 0})
     * @param nowSeconds       monoton wachsende Simulationszeit in Sekunden
     * @return Auswahl samt verbrauchtem Budget und maximaler Rest-Wartezeit
     * @throws IllegalArgumentException bei negativem Budget oder ungültiger Zeit
     */
    public Allocation select(List<EntitySnapshotInfo> relevantEntities, int budgetBytes, double nowSeconds) {
        Objects.requireNonNull(relevantEntities, "relevantEntities");
        if (budgetBytes < 0) {
            throw new IllegalArgumentException("budgetBytes muss >= 0 sein");
        }
        if (!Double.isFinite(nowSeconds)) {
            throw new IllegalArgumentException("nowSeconds muss endlich sein");
        }
        if (!Double.isNaN(lastTickSeconds) && nowSeconds < lastTickSeconds) {
            throw new IllegalArgumentException("nowSeconds darf nicht rückwärts laufen");
        }
        double dt = Double.isNaN(lastTickSeconds)
                ? DEFAULT_INITIAL_DT
                : Math.max(1.0e-6, nowSeconds - lastTickSeconds);
        lastTickSeconds = nowSeconds;

        if (relevantEntities.isEmpty()) {
            entries.clear();
            return new Allocation(new int[0], 0, 0.0);
        }

        Set<Integer> currentIds = new HashSet<>(relevantEntities.size() * 2);
        List<ScoredEntity> scored = new ArrayList<>(relevantEntities.size());
        double boostThreshold = config.maxWaitSeconds() * BOOST_THRESHOLD_RATIO;

        for (EntitySnapshotInfo info : relevantEntities) {
            int id = info.entityId();
            if (!currentIds.add(id)) {
                throw new IllegalArgumentException("Doppelte Entitäts-ID: " + id);
            }
            Entry entry = entries.get(id);
            if (entry == null) {
                entry = new Entry();
                entry.lastSentSeconds = nowSeconds;
                entries.put(id, entry);
            }
            double wait = Math.max(0.0, nowSeconds - entry.lastSentSeconds);
            double distanceFactor = 1.0 / (1.0 + info.distance() / config.distanceScale());
            double waitFactor = 1.0 + wait * config.waitWeightPerSecond();
            entry.accumulator += info.importance() * distanceFactor * waitFactor * dt;

            double score = entry.accumulator;
            if (wait >= boostThreshold) {
                double urgency = (wait - boostThreshold) / Math.max(1.0e-6, config.maxWaitSeconds() - boostThreshold);
                score += config.starvationBoost() * (1.0 + urgency);
            }
            scored.add(new ScoredEntity(info, score, wait));
        }

        entries.keySet().retainAll(currentIds);

        scored.sort((a, b) -> {
            int cmp = Double.compare(b.score(), a.score());
            if (cmp != 0) {
                return cmp;
            }
            int waitCmp = Double.compare(b.waitSeconds(), a.waitSeconds());
            if (waitCmp != 0) {
                return waitCmp;
            }
            return Integer.compare(a.info().entityId(), b.info().entityId());
        });

        int[] tempIds = new int[scored.size()];
        int chosenCount = 0;
        int bytesUsed = 0;
        for (ScoredEntity candidate : scored) {
            int cost = candidate.info().byteCost();
            if (bytesUsed + cost > budgetBytes) {
                continue;
            }
            bytesUsed += cost;
            int id = candidate.info().entityId();
            tempIds[chosenCount++] = id;
            Entry entry = entries.get(id);
            entry.accumulator = 0.0;
            entry.lastSentSeconds = nowSeconds;
        }

        double maxStaleness = 0.0;
        for (EntitySnapshotInfo info : relevantEntities) {
            Entry entry = entries.get(info.entityId());
            double staleness = Math.max(0.0, nowSeconds - entry.lastSentSeconds);
            if (staleness > maxStaleness) {
                maxStaleness = staleness;
            }
        }

        int[] resultIds = new int[chosenCount];
        System.arraycopy(tempIds, 0, resultIds, 0, chosenCount);
        return new Allocation(resultIds, bytesUsed, maxStaleness);
    }

    /**
     * Zeit in Sekunden seit dem letzten Versand einer verfolgten Entität.
     *
     * @param entityId   Entitäts-ID
     * @param nowSeconds aktueller Zeitpunkt in Sekunden
     * @return Wartezeit in Sekunden oder {@code -1.0}, wenn die Entität nicht verfolgt wird
     */
    public double stalenessSeconds(int entityId, double nowSeconds) {
        Entry entry = entries.get(entityId);
        if (entry == null) {
            return -1.0;
        }
        return Math.max(0.0, nowSeconds - entry.lastSentSeconds);
    }

    /**
     * Aktueller Akkumulatorwert einer verfolgten Entität.
     *
     * @param entityId Entitäts-ID
     * @return Akkumulatorwert oder {@code 0.0} bei unbekannter Entität
     */
    public double accumulatorOf(int entityId) {
        Entry entry = entries.get(entityId);
        return entry != null ? entry.accumulator : 0.0;
    }

    /**
     * Anzahl aktuell verfolgter relevanter Entitäten.
     *
     * @return Anzahl
     */
    public int trackedCount() {
        return entries.size();
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Löscht alle Akkumulatoren und setzt die Zeitbasis zurück.
     */
    public void reset() {
        entries.clear();
        lastTickSeconds = Double.NaN;
    }
}
