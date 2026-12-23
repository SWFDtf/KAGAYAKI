package de.swfdtf.core;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Dry-Run für {@code @->{ … }<<}-Java-Blöcke vor einem Hot-Swap ({@code #1335}).
 *
 * <p>Der Block läuft in einem eigenen Daemon-Thread. Endet er innerhalb des Zeitlimits, wird sein Ergebnis gemeldet.
 * Überschreitet er es, wird er per {@link Thread#interrupt()} zum Abbruch aufgefordert und als {@link Outcome#TIMEOUT}
 * gemeldet, ohne dass der aufrufende Thread (etwa der Fensterthread) wartet.</p>
 *
 * <p>Grenze: Die JVM kann einen Thread nicht erzwingen zu beenden. Ein Block, der weder schläft noch auf
 * Unterbrechung reagiert (etwa eine reine Busy-Schleife ohne Prüfung), läuft nach dem Timeout weiter, bis er
 * selbst endet. Ein vollständig sicherer Abbruch braucht eine Instrumentierung des Blocks, die hier nicht
 * enthalten ist.</p>
 */
public final class JavaBlockDryRunner {

    /** Ausgang eines Dry-Runs. */
    public enum Outcome {
        /** Der Block endete im Zeitlimit ohne Ausnahme. */
        OK,
        /** Der Block warf eine Ausnahme; sie steht in {@link Result#error()}. */
        EXCEPTION,
        /** Der Block überschritt das Zeitlimit und wurde zum Abbruch aufgefordert. */
        TIMEOUT
    }

    /**
     * Ergebnis eines Dry-Runs.
     *
     * @param outcome Ausgang
     * @param error   Ursache bei {@link Outcome#EXCEPTION} oder {@link Outcome#TIMEOUT} (ansonsten {@code null})
     */
    public record Result(Outcome outcome, Throwable error) {
    }

    private JavaBlockDryRunner() {
    }

    /**
     * Führt einen Java-Block mit Zeitlimit aus.
     *
     * @param block   der zu prüfende Block
     * @param timeout Zeitlimit, positiv
     * @return Ergebnis des Dry-Runs
     * @throws IllegalArgumentException wenn {@code timeout} nicht positiv ist
     * @throws NullPointerException     wenn ein Argument {@code null} ist
     */
    public static Result run(Runnable block, Duration timeout) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(timeout, "timeout");
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("timeout muss positiv sein: " + timeout);
        }
        ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "java-block-dry-run");
            t.setDaemon(true);
            return t;
        });
        try {
            Future<?> future = executor.submit(block);
            try {
                future.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
                return new Result(Outcome.OK, null);
            } catch (TimeoutException e) {
                future.cancel(true);
                return new Result(Outcome.TIMEOUT, e);
            } catch (ExecutionException e) {
                return new Result(Outcome.EXCEPTION, e.getCause());
            } catch (InterruptedException e) {
                future.cancel(true);
                Thread.currentThread().interrupt();
                return new Result(Outcome.TIMEOUT, e);
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
