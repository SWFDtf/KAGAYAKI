package de.swfdtf.liveops;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Clientseitige Datenminimierung ({@code #5856}): aggregiert Messwerte lokal zu Zählern und Histogrammen in
 * Minuten-Zeitfenstern, bevor sie über die Einwilligungs-Schranke übertragen werden.
 *
 * <p>Es werden niemals Einzelereignisse und niemals Zeitstempel unterhalb einer vollen Minute
 * ({@value #BUCKET_MILLIS} ms) gespeichert oder übertragen.
 */
public final class ClientMetricsAggregator {

    /** Minimale Zeitauflösung der übertragenen Aggregate (1 Minute). */
    public static final long BUCKET_MILLIS = 60_000L;

    /** Ingest-Pfad für aggregierte Client-Metriken. */
    public static final String AGGREGATES_PATH = "/v1/aggregates";

    private static final Pattern METRIC_NAME = Pattern.compile("[a-z][a-z0-9_.]{1,63}");
    private static final Gson GSON = new Gson();

    private static final class MinuteBucket {
        private final Map<String, Long> counters = new TreeMap<>();
        private final Map<String, FrameHistogram> histograms = new TreeMap<>();
    }

    private final Map<Long, MinuteBucket> buckets = new TreeMap<>();
    private long rawSamplesAggregated;

    /**
     * Erstellt einen leeren Aggregator.
     */
    public ClientMetricsAggregator() {
    }

    /**
     * Rundet einen Zeitstempel abwärts auf die volle Minute ({@value #BUCKET_MILLIS} ms).
     *
     * @param timestampMillis Zeitstempel in Millisekunden
     * @return Minuten-Zeitstempel (stets ganzzahliges Vielfaches von {@value #BUCKET_MILLIS})
     */
    public static long truncateToMinute(long timestampMillis) {
        return Math.floorDiv(timestampMillis, BUCKET_MILLIS) * BUCKET_MILLIS;
    }

    /**
     * Addiert einen Zählerwert im passenden Minutenfenster.
     *
     * @param metric    Metrikname ({@code snake_case})
     * @param delta     Zuwachs ({@code >= 0})
     * @param nowMillis lokaler Zeitstempel in Millisekunden (wird sofort auf volle Minuten gekürzt)
     */
    public synchronized void recordCounter(String metric, long delta, long nowMillis) {
        validateMetricName(metric);
        if (delta < 0L) {
            throw new IllegalArgumentException("delta darf nicht negativ sein");
        }
        MinuteBucket bucket = bucketFor(nowMillis);
        bucket.counters.merge(metric, delta, Long::sum);
        rawSamplesAggregated++;
    }

    /**
     * Fügt eine Dauer-Messung (in Mikrosekunden) in das lokale Histogramm des Minutenfensters ein.
     *
     * @param metric      Metrikname ({@code snake_case})
     * @param valueMicros Messwert in Mikrosekunden ({@code >= 0})
     * @param nowMillis   lokaler Zeitstempel in Millisekunden (wird sofort auf volle Minuten gekürzt)
     */
    public synchronized void recordHistogramSample(String metric, long valueMicros, long nowMillis) {
        validateMetricName(metric);
        MinuteBucket bucket = bucketFor(nowMillis);
        bucket.histograms.computeIfAbsent(metric, ignored -> new FrameHistogram()).record(valueMicros);
        rawSamplesAggregated++;
    }

    /**
     * Anzahl gepufferter Minutenfenster.
     *
     * @return Anzahl Minutenfenster
     */
    public synchronized int pendingBucketCount() {
        return buckets.size();
    }

    /**
     * Anzahl bisher lokal verdichteter Einzelmessungen seit dem letzten Versand.
     *
     * @return Anzahl verdichteter Einzelmessungen
     */
    public synchronized long pendingSampleCount() {
        return rawSamplesAggregated;
    }

    /**
     * Kodiert die lokal aggregierten Zähler und Histogramme als JSON ohne Einzelereignisse oder
     * Sub-Minuten-Zeitstempel.
     *
     * @return UTF-8-JSON-Nutzdaten
     */
    public synchronized byte[] encodePayload() {
        JsonObject root = new JsonObject();
        root.addProperty("v", 1);
        root.addProperty("resolutionMillis", BUCKET_MILLIS);
        JsonArray arr = new JsonArray();
        for (Map.Entry<Long, MinuteBucket> entry : buckets.entrySet()) {
            JsonObject bucketJson = new JsonObject();
            bucketJson.addProperty("minuteMillis", entry.getKey());
            JsonObject countersJson = new JsonObject();
            entry.getValue().counters.forEach(countersJson::addProperty);
            bucketJson.add("counters", countersJson);
            JsonObject histogramsJson = new JsonObject();
            entry.getValue().histograms.forEach((name, histogram) -> {
                JsonArray counts = new JsonArray();
                for (int i = 0; i < FrameHistogram.BUCKETS; i++) {
                    counts.add(histogram.count(i));
                }
                JsonObject hObj = new JsonObject();
                hObj.addProperty("samples", histogram.samples());
                hObj.add("buckets", counts);
                histogramsJson.add(name, hObj);
            });
            bucketJson.add("histograms", histogramsJson);
            arr.add(bucketJson);
        }
        root.add("buckets", arr);
        return GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Überträgt alle gesammelten Aggregate über die Einwilligungs-Schranke und leert den lokalen Puffer bei Erfolg.
     *
     * @param transport einwilligungsgeschützte Übertragung
     * @return {@code true}, wenn Daten übertragen wurden; {@code false} bei leerem Puffer oder fehlender Einwilligung
     * @throws IOException bei Transportfehlern
     */
    public synchronized boolean flush(ConsentGatedTransport transport) throws IOException {
        Objects.requireNonNull(transport, "transport");
        if (buckets.isEmpty()) {
            return false;
        }
        byte[] payload = encodePayload();
        boolean sent = transport.exchange(
                new LiveOpsRequest(ConsentCategory.TELEMETRY, AGGREGATES_PATH, payload)).isPresent();
        if (sent) {
            buckets.clear();
            rawSamplesAggregated = 0L;
        }
        return sent;
    }

    private MinuteBucket bucketFor(long nowMillis) {
        return buckets.computeIfAbsent(truncateToMinute(nowMillis), ignored -> new MinuteBucket());
    }

    private static void validateMetricName(String metric) {
        if (metric == null || !METRIC_NAME.matcher(metric).matches()) {
            throw new IllegalArgumentException("Ungültiger Metrikname: " + metric);
        }
    }
}
