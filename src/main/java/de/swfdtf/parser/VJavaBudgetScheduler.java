package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.function.LongSupplier;

/**
 * Kooperativer Scheduler mit Zeitbudget je Frame für Hintergrund-Coroutines ({@code #1120}). Unterbrochen wird an
 * Schleifenkanten; synchrone Aufrufe innerhalb eines Schleifendurchlaufs laufen zu Ende. Die Prüfung rechnet den
 * bisher längsten Durchlauf ein, damit der nächste das Budget nicht überzieht.
 */
public final class VJavaBudgetScheduler {

    private final long budgetNanos;
    private final LongSupplier clock;
    private final ArrayDeque<CoroutineScheduler> tasks = new ArrayDeque<>();
    private long deadline;
    private long last;
    private long longestStep;

    /**
     * Erzeugt einen Scheduler mit Systemuhr.
     *
     * @param budgetNanos Budget je Frame, z. B. {@code 500_000}
     */
    public VJavaBudgetScheduler(long budgetNanos) {
        this(budgetNanos, System::nanoTime);
    }

    /**
     * Erzeugt einen Scheduler mit eigener Uhr.
     *
     * @param budgetNanos Budget je Frame
     * @param clock       monotone Uhr in Nanosekunden
     * @throws IllegalArgumentException bei nicht positivem Budget
     */
    public VJavaBudgetScheduler(long budgetNanos, LongSupplier clock) {
        if (budgetNanos <= 0) {
            throw new IllegalArgumentException("Budget muss positiv sein");
        }
        this.budgetNanos = budgetNanos;
        this.clock = clock;
    }

    /**
     * Startet eine {@code async def}-Funktion als Hintergrund-Task.
     *
     * @param interpreter Interpreter
     * @param module      Modul
     * @param function    Funktion
     * @param args        Argumente
     * @return Coroutine
     */
    public CoroutineScheduler.Coroutine spawn(VJavaCoreInterpreter interpreter, String module, String function,
                                              Object... args) {
        CoroutineScheduler own = new CoroutineScheduler();
        own.preempt = this::exhausted;
        CoroutineScheduler.Coroutine coroutine = own.spawn(interpreter, module, function, args);
        tasks.add(own);
        return coroutine;
    }

    private boolean exhausted() {
        long now = clock.getAsLong();
        longestStep = Math.max(longestStep, now - last);
        last = now;
        return now + longestStep >= deadline;
    }

    /**
     * Führt Tasks reihum aus, bis das Budget erschöpft ist oder jeder einmal an der Reihe war.
     *
     * @param dt Frame-Dauer in Sekunden
     * @return verbrauchte Nanosekunden
     */
    public long tick(double dt) {
        long start = clock.getAsLong();
        deadline = start + budgetNanos;
        int count = tasks.size();
        for (int i = 0; i < count; i++) {
            last = clock.getAsLong();
            if (last + longestStep >= deadline) {
                break;
            }
            CoroutineScheduler task = tasks.poll();
            task.update(dt);
            if (task.activeCount() > 0) {
                tasks.add(task);
            }
        }
        long used = clock.getAsLong() - start;
        // Ein einmaliger Ausreißer (GC, JIT) darf die Tasks nicht dauerhaft aushungern.
        longestStep = Math.min(longestStep / 2, budgetNanos / 4);
        return used;
    }

    /**
     * Anzahl noch laufender Tasks.
     *
     * @return Anzahl
     */
    public int activeCount() {
        return tasks.size();
    }
}
