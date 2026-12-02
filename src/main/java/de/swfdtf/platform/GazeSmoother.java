package de.swfdtf.platform;

/**
 * Glättung von Blickdaten ({@code #2439}): zwei {@link OneEuroFilter} (x/y) für Fixationen und langsame
 * Verfolgung, plus Sakkadenerkennung. Ein reiner One-Euro-Filter mit der für ±25 px Rauschen nötigen niedrigen
 * Grenzfrequenz bräuchte Sekunden, um einer Sakkade zu folgen. Daher gilt: liegen zwei aufeinanderfolgende
 * Rohpunkte beide mindestens {@code saccadeThresholdPx / 2} und ihr Mittel mindestens {@code saccadeThresholdPx}
 * vom Fixationsschwerpunkt entfernt und untereinander näher als das 1,5-Fache davon, wird der Filter sofort auf
 * dieses Mittel gesetzt. Die Verzögerung beträgt damit einen Abtastabstand. Der Fixationsschwerpunkt ist der
 * laufende Mittelwert der Rohpunkte seit der letzten Sakkade (auf 64 Punkte begrenzt); er konvergiert viel
 * schneller als der stark glättende One-Euro-Ausgang und vermeidet so Fehlalarme in dessen Einschwingphase.
 * Nicht thread-sicher.
 */
public final class GazeSmoother {

    /**
     * Parameter der Glättung.
     *
     * @param minCutoffHz One-Euro-Grenzfrequenz bei Stillstand
     * @param beta One-Euro-Geschwindigkeitskoeffizient
     * @param derivativeCutoffHz Grenzfrequenz der Geschwindigkeitsglättung
     * @param saccadeThresholdPx Mindestabstand des Mittels zweier Rohpunkte, ab dem eine Sakkade gilt
     */
    public record Config(double minCutoffHz, double beta, double derivativeCutoffHz, double saccadeThresholdPx) {

        /** Standardwerte, abgestimmt auf Rauschen um σ = 25 px bei 90–250 Hz Abtastrate. */
        public static final Config DEFAULT = new Config(0.25, 0.0, 0.3, 95.0);
    }

    private final Config config;
    private final OneEuroFilter filterX;
    private final OneEuroFilter filterY;
    private static final int CENTER_WINDOW = 64;
    private static final double PAIR_DISTANCE_FACTOR = 1.5;

    private int centerCount;
    private double centerX;
    private double centerY;
    private boolean hasPending;
    private double pendingX;
    private double pendingY;
    private long saccadeCount;

    /** Erstellt einen Glätter mit {@link Config#DEFAULT}. */
    public GazeSmoother() {
        this(Config.DEFAULT);
    }

    /**
     * Erstellt einen Glätter.
     *
     * @param config Parameter
     */
    public GazeSmoother(Config config) {
        this.config = config;
        this.filterX = new OneEuroFilter(config.minCutoffHz(), config.beta(), config.derivativeCutoffHz());
        this.filterY = new OneEuroFilter(config.minCutoffHz(), config.beta(), config.derivativeCutoffHz());
    }

    /**
     * Verarbeitet einen Rohpunkt.
     *
     * @param raw Rohpunkt (ungültige Punkte werden durchgereicht, ohne den Zustand zu ändern)
     * @return geglätteter Punkt mit dem Zeitstempel des Rohpunkts
     */
    public GazeSample accept(GazeSample raw) {
        if (!raw.valid()) {
            hasPending = false;
            return new GazeSample(raw.timestampNanos(), filterX.value(), filterY.value(), false);
        }
        long t = raw.timestampNanos();
        if (!filterX.isInitialized()) {
            filterX.reset(raw.x(), t);
            filterY.reset(raw.y(), t);
            centerCount = 1;
            centerX = raw.x();
            centerY = raw.y();
            return raw;
        }
        double half = config.saccadeThresholdPx() / 2;
        boolean far = distance(raw.x(), raw.y(), centerX, centerY) >= half;
        double pairLimit = PAIR_DISTANCE_FACTOR * config.saccadeThresholdPx();
        if (far && hasPending && distance(raw.x(), raw.y(), pendingX, pendingY) < pairLimit) {
            double meanX = (pendingX + raw.x()) / 2;
            double meanY = (pendingY + raw.y()) / 2;
            if (distance(meanX, meanY, centerX, centerY) >= config.saccadeThresholdPx()) {
                hasPending = false;
                saccadeCount++;
                centerCount = 2;
                centerX = meanX;
                centerY = meanY;
                filterX.reset(meanX, t);
                filterY.reset(meanY, t);
                return new GazeSample(t, meanX, meanY, true);
            }
        }
        hasPending = far;
        pendingX = raw.x();
        pendingY = raw.y();
        centerCount = Math.min(centerCount + 1, CENTER_WINDOW);
        centerX += (raw.x() - centerX) / centerCount;
        centerY += (raw.y() - centerY) / centerCount;
        double x = filterX.filter(raw.x(), t);
        double y = filterY.filter(raw.y(), t);
        return new GazeSample(t, x, y, true);
    }

    /**
     * Liefert die Anzahl erkannter Sakkaden.
     *
     * @return Zähler
     */
    public long saccadeCount() {
        return saccadeCount;
    }

    private static double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }
}
