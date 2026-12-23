package de.swfdtf.core;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Momentaufnahme blockierter Threads für den Thread- und Lock-Contention-Monitor ({@code #1352}).
 *
 * <p>Liest über {@link ThreadMXBean} alle Threads, die auf einen Monitor oder Synchronizer warten, und liefert je
 * Wartestelle den wartenden Thread, den Lock, dessen Besitzer und den Stacktrace des Wartenden. Die Anzeige im
 * Studio (rote Spanne) baut auf diesen Daten auf; die Auswertung selbst ist von der Darstellung getrennt.</p>
 */
public final class ContentionSampler {

    /**
     * Eine Wartestelle.
     *
     * @param blockedThread Name des wartenden Threads
     * @param lockName      Bezeichnung des Locks, auf den gewartet wird
     * @param ownerThread   Name des Threads, der den Lock hält (leer, wenn unbekannt)
     * @param blockedMillis bisherige Wartezeit in Millisekunden (nur mit aktiver Contention-Messung, sonst {@code -1})
     * @param stack         Stacktrace des wartenden Threads, oberste Frames zuerst
     */
    public record Span(String blockedThread, String lockName, String ownerThread, long blockedMillis,
            List<StackTraceElement> stack) {

        /** Kopie der Stacktrace-Liste, damit der Datensatz unveränderlich bleibt. */
        public Span {
            stack = List.copyOf(stack);
        }
    }

    private final ThreadMXBean bean;

    /** Erstellt einen Sampler über die JVM-eigene Thread-Verwaltung und aktiviert die Contention-Messung. */
    public ContentionSampler() {
        this(ManagementFactory.getThreadMXBean());
    }

    /**
     * Erstellt einen Sampler über einem gegebenen {@link ThreadMXBean} und aktiviert dort die Contention-Messung,
     * sofern die JVM sie unterstützt.
     *
     * @param bean Thread-Verwaltung der JVM
     * @throws NullPointerException wenn {@code bean} {@code null} ist
     */
    public ContentionSampler(ThreadMXBean bean) {
        this.bean = Objects.requireNonNull(bean, "bean");
        if (bean.isThreadContentionMonitoringSupported()) {
            bean.setThreadContentionMonitoringEnabled(true);
        }
    }

    /**
     * Sammelt alle aktuell blockierten Threads mit Lock-Information.
     *
     * @param maxDepth maximale Stacktiefe je Thread, mindestens 1
     * @return Wartestellen in der Reihenfolge der Thread-IDs
     * @throws IllegalArgumentException wenn {@code maxDepth} kleiner als 1 ist
     */
    public List<Span> sample(int maxDepth) {
        if (maxDepth < 1) {
            throw new IllegalArgumentException("maxDepth muss mindestens 1 sein: " + maxDepth);
        }
        ThreadInfo[] infos = bean.getThreadInfo(bean.getAllThreadIds(), maxDepth);
        List<Span> spans = new ArrayList<>();
        for (ThreadInfo info : infos) {
            if (info == null || info.getLockName() == null) {
                continue;
            }
            if (info.getThreadState() != Thread.State.BLOCKED && info.getThreadState() != Thread.State.WAITING) {
                continue;
            }
            spans.add(new Span(info.getThreadName(), info.getLockName(),
                    info.getLockOwnerName() == null ? "" : info.getLockOwnerName(),
                    info.getBlockedTime(), List.of(info.getStackTrace())));
        }
        return List.copyOf(spans);
    }
}
