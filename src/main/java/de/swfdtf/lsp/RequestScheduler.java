package de.swfdtf.lsp;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Prioritätsgesteuerte Ausführung von Sprachserver-Anfragen mit Abbruch ({@code #5261}).
 *
 * <p>Ein Arbeitsthread führt Anfragen aus. Interaktive Anfragen ({@link Priority#INTERACTIVE}) haben Vorrang vor
 * Hintergrundarbeit ({@link Priority#BACKGROUND}, z. B. Indexierung). Lange Hintergrundarbeit ruft zwischen ihren
 * Schritten {@link Context#checkpoint()} auf: dort werden wartende interaktive Anfragen sofort abgearbeitet und
 * abgebrochene Anfragen beendet. Eine Anfrage mit einer bereits benutzten Kennung kann mit {@link #cancel(Object)}
 * abgebrochen werden; das entspricht {@code $/cancelRequest}.</p>
 *
 * <p>Die Latenz einer interaktiven Anfrage während Hintergrundarbeit ist daher durch die Dauer eines Schritts
 * begrenzt, nicht durch die Gesamtdauer der Hintergrundarbeit.</p>
 */
public final class RequestScheduler implements AutoCloseable {

    /** Ausführungspriorität einer Anfrage. */
    public enum Priority {
        /** Vom Benutzer ausgelöst (Vervollständigung, Hover, Diagnosen). */
        INTERACTIVE,
        /** Hintergrundarbeit (Indexierung, Analyse). */
        BACKGROUND
    }

    /** Arbeitskontext einer Anfrage: Abbruchprüfung und Übergabepunkt zu interaktiven Anfragen. */
    public interface Context {

        /**
         * Prüft den Abbruch und führt wartende interaktive Anfragen aus.
         *
         * @throws CancellationException wenn die Anfrage abgebrochen wurde
         */
        void checkpoint();

        /**
         * Liefert, ob die Anfrage abgebrochen wurde.
         *
         * @return {@code true} nach {@link RequestScheduler#cancel(Object)}
         */
        boolean isCancelled();
    }

    /** Abbruchmarke einer Anfrage. */
    private static final class Token implements Context {
        private final RequestScheduler owner;
        private volatile boolean cancelled;

        Token(RequestScheduler owner) {
            this.owner = owner;
        }

        @Override
        public void checkpoint() {
            if (cancelled) {
                throw new CancellationException("Anfrage abgebrochen");
            }
            owner.drainInteractive();
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }

    private final Object lock = new Object();
    private final Deque<Runnable> interactive = new ArrayDeque<>();
    private final Deque<Runnable> background = new ArrayDeque<>();
    private final Map<Object, Token> tokens = new HashMap<>();
    private final Thread worker;
    private boolean closed;

    /** Startet den Arbeitsthread. */
    public RequestScheduler() {
        worker = new Thread(this::loop, "vjava-lsp-requests");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Reiht eine Anfrage ein.
     *
     * @param id       eindeutige Kennung für {@link #cancel(Object)}; {@code null} ist nicht zulässig
     * @param priority Priorität
     * @param work     Arbeit mit Abbruchprüfung
     * @param <T>      Ergebnistyp
     * @return Zukunft mit dem Ergebnis; abgebrochene Anfragen enden mit {@link CancellationException}
     * @throws IllegalStateException wenn der Scheduler geschlossen ist
     */
    public <T> CompletableFuture<T> submit(Object id, Priority priority, Function<Context, T> work) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(work, "work");
        CompletableFuture<T> future = new CompletableFuture<>();
        Token token = new Token(this);
        Runnable body = () -> {
            try {
                if (token.isCancelled()) {
                    future.completeExceptionally(new CancellationException("Anfrage abgebrochen"));
                } else {
                    future.complete(work.apply(token));
                }
            } catch (RuntimeException e) {
                future.completeExceptionally(e);
            } finally {
                synchronized (lock) {
                    tokens.remove(id, token);
                }
            }
        };
        synchronized (lock) {
            if (closed) {
                throw new IllegalStateException("Scheduler ist geschlossen");
            }
            tokens.put(id, token);
            (priority == Priority.INTERACTIVE ? interactive : background).add(body);
            lock.notifyAll();
        }
        return future;
    }

    /**
     * Bricht eine wartende oder laufende Anfrage ab.
     *
     * @param id Kennung der Anfrage
     * @return {@code true}, wenn eine noch nicht beendete Anfrage mit dieser Kennung existierte
     */
    public boolean cancel(Object id) {
        synchronized (lock) {
            Token token = tokens.remove(id);
            if (token == null) {
                return false;
            }
            token.cancelled = true;
            return true;
        }
    }

    /**
     * Schließt den Scheduler; bereits eingereihte Anfragen werden noch ausgeführt, danach endet der Thread.
     *
     * @throws InterruptedException wenn das Warten auf den Thread unterbrochen wird
     */
    @Override
    public void close() throws InterruptedException {
        synchronized (lock) {
            closed = true;
            lock.notifyAll();
        }
        worker.join();
    }

    private void loop() {
        while (true) {
            Runnable job;
            synchronized (lock) {
                while (interactive.isEmpty() && background.isEmpty() && !closed) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
                job = interactive.isEmpty() ? background.poll() : interactive.poll();
            }
            if (job == null) {
                return;
            }
            job.run();
        }
    }

    /** Führt wartende interaktive Anfragen auf dem Arbeitsthread aus. */
    private void drainInteractive() {
        while (true) {
            Runnable job;
            synchronized (lock) {
                job = interactive.poll();
            }
            if (job == null) {
                return;
            }
            job.run();
        }
    }
}
