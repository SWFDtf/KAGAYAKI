package de.swfdtf.ai;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * KI-LOD-Budgeter ({@code #4450}): wählt je Agent und Frame die Tick-Frequenz nach Kamera-Distanz, Sichtkegel und
 * Quest-Relevanz und begrenzt die KI-Zeit je Frame.
 *
 * <p>Stufen: quest-relevant oder näher als {@code nearRadius} → 60 Hz (auch hinter der Kamera); bis
 * {@code midRadius} im Sichtkegel 15 Hz, außerhalb 2 Hz; bis {@code farRadius} im Sichtkegel 2 Hz; sonst
 * eingefroren. Agenten der Stufe {@link AiLodTier#FULL} werden immer zuerst und ohne Budgetgrenze getickt, ihre
 * Reaktionszeit hängt also nicht von der Zahl der übrigen Agenten ab. Die übrigen fälligen Ticks laufen nur,
 * solange das Budget reicht; Verschobenes kommt im nächsten Frame in Umlaufreihenfolge zuerst an die Reihe
 * (kein Verhungern). Reichen allein die nahen Agenten über das Budget hinaus, wird es überschritten.</p>
 *
 * <p>{@link #update} allokiert nichts. Nicht thread-sicher.</p>
 */
public final class AiLodBudgeter {

    /** Rückruf für den KI-Tick eines Agenten. */
    @FunctionalInterface
    public interface TickHandler {
        /**
         * Führt die KI eines Agenten aus.
         *
         * @param agent Agentenindex
         * @param elapsedFrames Frames seit dem letzten Tick dieses Agenten (mindestens 1)
         */
        void tick(int agent, int elapsedFrames);
    }

    private final float nearSq;
    private final float midSq;
    private final float farSq;
    private final float coneCos;
    private final long budgetNanos;
    private final LongSupplier clock;

    private final float[] x;
    private final float[] y;
    private final boolean[] quest;
    private final AiLodTier[] tiers;
    private final long[] lastTick;
    private float camX;
    private float camY;
    private float dirX = 1f;
    private float dirY;
    private long frame;
    private int cursor;
    private int deferred;

    /**
     * Erzeugt den Budgeter.
     *
     * @param agentCount Zahl der Agenten
     * @param nearRadius Radius voller Simulation
     * @param midRadius Radius reduzierter Simulation
     * @param farRadius Radius, hinter dem eingefroren wird
     * @param viewHalfAngleDegrees halber Öffnungswinkel des Sichtkegels
     * @param budgetNanos KI-Zeitbudget je Frame
     * @param clock Nanosekunden-Uhr, etwa {@code System::nanoTime}
     * @throws IllegalArgumentException bei nicht aufsteigenden Radien oder nicht positivem Budget
     */
    public AiLodBudgeter(int agentCount, float nearRadius, float midRadius, float farRadius,
                         float viewHalfAngleDegrees, long budgetNanos, LongSupplier clock) {
        if (!(nearRadius > 0f && nearRadius <= midRadius && midRadius <= farRadius) || budgetNanos <= 0) {
            throw new IllegalArgumentException("Radien müssen aufsteigend und das Budget positiv sein");
        }
        this.nearSq = nearRadius * nearRadius;
        this.midSq = midRadius * midRadius;
        this.farSq = farRadius * farRadius;
        this.coneCos = (float) Math.cos(Math.toRadians(viewHalfAngleDegrees));
        this.budgetNanos = budgetNanos;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.x = new float[agentCount];
        this.y = new float[agentCount];
        this.quest = new boolean[agentCount];
        this.tiers = new AiLodTier[agentCount];
        this.lastTick = new long[agentCount];
        for (int i = 0; i < agentCount; i++) {
            tiers[i] = AiLodTier.FROZEN;
            // Versetzte Startphasen verteilen die seltenen Ticks gleichmäßig auf die Frames.
            lastTick[i] = -(i % AiLodTier.SPARSE.interval());
        }
    }

    /**
     * Setzt die Position eines Agenten.
     *
     * @param agent Agentenindex
     * @param px X
     * @param py Y
     */
    public void setPosition(int agent, float px, float py) {
        x[agent] = px;
        y[agent] = py;
    }

    /**
     * Markiert einen Agenten als quest-relevant (immer 60 Hz).
     *
     * @param agent Agentenindex
     * @param relevant Relevanz
     */
    public void setQuestRelevant(int agent, boolean relevant) {
        quest[agent] = relevant;
    }

    /**
     * Setzt Kameraposition und Blickrichtung.
     *
     * @param px X
     * @param py Y
     * @param lookX Blickrichtung X
     * @param lookY Blickrichtung Y
     */
    public void setCamera(float px, float py, float lookX, float lookY) {
        float length = (float) Math.sqrt(lookX * lookX + lookY * lookY);
        if (length > 0f) {
            dirX = lookX / length;
            dirY = lookY / length;
        }
        camX = px;
        camY = py;
    }

    private AiLodTier classify(int agent) {
        if (quest[agent]) {
            return AiLodTier.FULL;
        }
        float dx = x[agent] - camX;
        float dy = y[agent] - camY;
        float distSq = dx * dx + dy * dy;
        if (distSq <= nearSq) {
            return AiLodTier.FULL;
        }
        if (distSq > farSq) {
            return AiLodTier.FROZEN;
        }
        boolean visible = dx * dirX + dy * dirY >= coneCos * (float) Math.sqrt(distSq);
        if (distSq <= midSq) {
            return visible ? AiLodTier.REDUCED : AiLodTier.SPARSE;
        }
        return visible ? AiLodTier.SPARSE : AiLodTier.FROZEN;
    }

    /**
     * Verarbeitet ein Frame: klassifiziert alle Agenten und tickt die fälligen.
     *
     * @param handler KI-Tick
     * @return Zahl ausgeführter Ticks
     */
    public int update(TickHandler handler) {
        long start = clock.getAsLong();
        frame++;
        int ticks = 0;
        for (int i = 0; i < tiers.length; i++) {
            tiers[i] = classify(i);
            if (tiers[i] == AiLodTier.FULL) {
                run(handler, i);
                ticks++;
            }
        }
        deferred = 0;
        int count = tiers.length;
        int resume = -1;
        for (int step = 0; step < count; step++) {
            int i = (cursor + step) % count;
            int interval = tiers[i].interval();
            if (interval <= 1 || frame - lastTick[i] < interval) {
                continue;
            }
            if (resume >= 0 || clock.getAsLong() - start >= budgetNanos) {
                if (resume < 0) {
                    resume = i;
                }
                deferred++;
                continue;
            }
            run(handler, i);
            ticks++;
        }
        if (resume >= 0) {
            cursor = resume;
        }
        return ticks;
    }

    private void run(TickHandler handler, int agent) {
        int elapsed = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, frame - lastTick[agent]));
        lastTick[agent] = frame;
        handler.tick(agent, elapsed);
    }

    /**
     * Stufe eines Agenten im letzten Frame.
     *
     * @param agent Agentenindex
     * @return Stufe
     */
    public AiLodTier tier(int agent) {
        return tiers[agent];
    }

    /**
     * Zahl der im letzten Frame wegen des Budgets verschobenen Ticks.
     *
     * @return verschobene Ticks
     */
    public int deferredCount() {
        return deferred;
    }
}
