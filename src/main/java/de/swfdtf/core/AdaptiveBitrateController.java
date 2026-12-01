package de.swfdtf.core;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Adaptive Bitrate mit Latenzmessung für Cloud-Streaming ({@code #6051}).
 *
 * <p>Der Controller erhält periodische Empfängerberichte ({@link Feedback}), misst daraus Round-Trip-Zeit
 * (Echo des Sendezeitstempels abzüglich Haltezeit beim Empfänger), Paketverlust und Empfangsrate und passt
 * Ziel-Bitrate und Auflösungsstufe ({@link Rung}) fortlaufend an:</p>
 * <ul>
 *   <li><b>Überlast</b> — RTT über {@code minRtt + max(15 ms, minRtt/4)} (Warteschlange wächst) oder Verlust über
 *       10 %: Bitrate auf 85 % der gemessenen Empfangsrate, höchstens einmal je {@code max(200 ms, 2·sRTT)}.</li>
 *   <li><b>Unterlast</b> — RTT nahe {@code minRtt} und Verlust unter 2 %: multiplikativer Anstieg um 8 %/s,
 *       begrenzt auf das 1,5-Fache der Empfangsrate und {@code maxBps}.</li>
 *   <li>sonst Halten.</li>
 * </ul>
 * <p>Die Auflösung folgt der Bitrate über die Leiter; ein Hochschalten verlangt 20 % Reserve (Hysterese).</p>
 */
public final class AdaptiveBitrateController {

    /** Verlustschwelle für Überlast. */
    public static final double LOSS_OVERUSE = 0.10;
    /** Verlustschwelle für Anstieg. */
    public static final double LOSS_INCREASE = 0.02;
    /** Standard-Auflösungsleiter (1080p ab 6 Mbit/s, 720p ab 3, 540p ab 1,5, 360p darunter). */
    public static final List<Rung> DEFAULT_LADDER = List.of(
            new Rung(1920, 1080, 6_000_000L),
            new Rung(1280, 720, 3_000_000L),
            new Rung(960, 540, 1_500_000L),
            new Rung(640, 360, 0L));

    private static final long MIN_QUEUE_THRESHOLD_NANOS = 15_000_000L;
    private static final long MIN_DECREASE_GAP_NANOS = 200_000_000L;
    private static final double DECREASE_FACTOR = 0.85;
    private static final double INCREASE_PER_SECOND = 0.08;

    /**
     * Auflösungsstufe.
     *
     * @param width      Breite in Pixeln
     * @param height     Höhe in Pixeln
     * @param minBitrate Mindestbitrate in bit/s, ab der die Stufe gewählt wird
     */
    public record Rung(int width, int height, long minBitrate) {
    }

    /**
     * Periodischer Empfängerbericht.
     *
     * @param echoedSendNanos   Sendezeitstempel des zuletzt empfangenen Pakets (Senderuhr)
     * @param receiverHoldNanos Zeit zwischen Empfang dieses Pakets und Absenden des Berichts
     * @param packetsExpected   im Intervall erwartete Pakete (aus Sequenzlücken)
     * @param packetsReceived   im Intervall empfangene Pakete
     * @param bytesReceived     im Intervall empfangene Bytes
     * @param intervalNanos     Länge des Berichtsintervalls ({@code > 0})
     */
    public record Feedback(long echoedSendNanos, long receiverHoldNanos, long packetsExpected, long packetsReceived,
                           long bytesReceived, long intervalNanos) {
    }

    /** Regelzustand nach einem Bericht. */
    public enum Trend {
        /** Bitrate wird erhöht. */
        INCREASE,
        /** Bitrate bleibt. */
        HOLD,
        /** Bitrate wurde gesenkt. */
        DECREASE
    }

    /**
     * Entscheidung nach einem Bericht.
     *
     * @param bitrateBps   neue Ziel-Bitrate in bit/s
     * @param rung         gewählte Auflösungsstufe
     * @param trend        Regelzustand
     * @param rttNanos     gemessene Round-Trip-Zeit
     * @param minRttNanos  kleinste bisher gemessene Round-Trip-Zeit
     * @param lossFraction gemessener Verlustanteil {@code 0..1}
     * @param receiveBps   gemessene Empfangsrate in bit/s
     */
    public record Decision(long bitrateBps, Rung rung, Trend trend, long rttNanos, long minRttNanos,
                           double lossFraction, long receiveBps) {
    }

    private final long minBps;
    private final long maxBps;
    private final List<Rung> ladder;
    private long bitrate;
    private Rung rung;
    private long minRtt = Long.MAX_VALUE;
    private long smoothedRtt;
    private long lastDecreaseNanos = Long.MIN_VALUE / 2;

    /**
     * Erzeugt den Controller mit {@link #DEFAULT_LADDER}.
     *
     * @param initialBps Startbitrate
     * @param minBps     Untergrenze
     * @param maxBps     Obergrenze
     */
    public AdaptiveBitrateController(long initialBps, long minBps, long maxBps) {
        this(initialBps, minBps, maxBps, DEFAULT_LADDER);
    }

    /**
     * Erzeugt den Controller.
     *
     * @param initialBps Startbitrate
     * @param minBps     Untergrenze ({@code > 0})
     * @param maxBps     Obergrenze ({@code >= minBps})
     * @param ladder     Auflösungsleiter (nicht leer, eine Stufe mit {@code minBitrate == 0})
     * @throws IllegalArgumentException bei ungültigen Grenzen oder Leiter
     */
    public AdaptiveBitrateController(long initialBps, long minBps, long maxBps, List<Rung> ladder) {
        if (minBps <= 0 || maxBps < minBps) {
            throw new IllegalArgumentException("require 0 < minBps <= maxBps");
        }
        Objects.requireNonNull(ladder, "ladder must not be null");
        if (ladder.stream().noneMatch(r -> r.minBitrate() == 0)) {
            throw new IllegalArgumentException("ladder needs a rung with minBitrate 0");
        }
        this.minBps = minBps;
        this.maxBps = maxBps;
        this.ladder = ladder.stream().sorted(Comparator.comparingLong(Rung::minBitrate).reversed()).toList();
        this.bitrate = clamp(initialBps);
        this.rung = rungFor(bitrate);
    }

    /**
     * Verarbeitet einen Empfängerbericht und passt Bitrate und Auflösung an.
     *
     * @param nowNanos Ankunftszeit des Berichts (Senderuhr)
     * @param feedback Bericht
     * @return Entscheidung
     * @throws IllegalArgumentException bei nicht positivem Intervall
     */
    public Decision onFeedback(long nowNanos, Feedback feedback) {
        Objects.requireNonNull(feedback, "feedback must not be null");
        if (feedback.intervalNanos() <= 0) {
            throw new IllegalArgumentException("intervalNanos must be > 0");
        }
        long rtt = Math.max(0, nowNanos - feedback.echoedSendNanos() - feedback.receiverHoldNanos());
        minRtt = Math.min(minRtt, rtt);
        smoothedRtt = smoothedRtt == 0 ? rtt : (7 * smoothedRtt + rtt) / 8;
        double loss = feedback.packetsExpected() <= 0 ? 0.0
                : Math.max(0.0, 1.0 - (double) feedback.packetsReceived() / feedback.packetsExpected());
        long receiveBps = feedback.bytesReceived() * 8L * 1_000_000_000L / feedback.intervalNanos();

        long queueThreshold = Math.max(MIN_QUEUE_THRESHOLD_NANOS, minRtt / 4);
        Trend trend;
        if (rtt > minRtt + queueThreshold || loss > LOSS_OVERUSE) {
            if (nowNanos - lastDecreaseNanos >= Math.max(MIN_DECREASE_GAP_NANOS, 2 * smoothedRtt)) {
                bitrate = clamp(Math.min(bitrate, (long) (receiveBps * DECREASE_FACTOR)));
                lastDecreaseNanos = nowNanos;
                trend = Trend.DECREASE;
            } else {
                trend = Trend.HOLD;
            }
        } else if (rtt <= minRtt + queueThreshold / 2 && loss < LOSS_INCREASE) {
            double factor = 1.0 + INCREASE_PER_SECOND * feedback.intervalNanos() / 1e9;
            long cap = Math.max(minBps, (long) (receiveBps * 1.5));
            long raised = (long) (bitrate * factor);
            bitrate = clamp(Math.max(bitrate, Math.min(raised, cap)));
            trend = Trend.INCREASE;
        } else {
            trend = Trend.HOLD;
        }
        rung = selectRung();
        return new Decision(bitrate, rung, trend, rtt, minRtt, loss, receiveBps);
    }

    /**
     * Liefert die aktuelle Ziel-Bitrate.
     *
     * @return bit/s
     */
    public long bitrate() {
        return bitrate;
    }

    /**
     * Liefert die aktuelle Auflösungsstufe.
     *
     * @return Stufe
     */
    public Rung rung() {
        return rung;
    }

    /**
     * Liefert die geglättete Round-Trip-Zeit.
     *
     * @return Nanosekunden ({@code 0} vor dem ersten Bericht)
     */
    public long smoothedRttNanos() {
        return smoothedRtt;
    }

    private Rung selectRung() {
        Rung target = rungFor(bitrate);
        if (target.minBitrate() <= rung.minBitrate()) {
            return target; // Herunterschalten sofort
        }
        // Hysterese: nur auf eine höhere Stufe wechseln, deren Mindestbitrate mit 20 % Reserve erreicht ist
        for (Rung candidate : ladder) {
            if (candidate.minBitrate() <= rung.minBitrate()) {
                break;
            }
            if (bitrate >= candidate.minBitrate() * 1.2) {
                return candidate;
            }
        }
        return rung;
    }

    private Rung rungFor(long bps) {
        for (Rung candidate : ladder) {
            if (bps >= candidate.minBitrate()) {
                return candidate;
            }
        }
        return ladder.get(ladder.size() - 1);
    }

    private long clamp(long bps) {
        return Math.max(minBps, Math.min(maxBps, bps));
    }
}
