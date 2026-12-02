package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Laufzeitobjekte für Kanäle, {@code select} und strukturierte Nebenläufigkeit der vJava-Kernsprache
 * ({@code #1032}, {@code #1033}).
 *
 * <p>Alles läuft kooperativ und einthreadig auf dem {@link CoroutineScheduler}: Ein blockierender Kanalzugriff
 * parkt die Coroutine in einer FIFO-Warteschlange des Kanals; die Gegenseite weckt sie, indem sie ihr den
 * Ergebniswert mitgibt ({@link CoroutineScheduler.Coroutine#wake(Object)}). Es gibt keine Locks, keine Threads und
 * keine Zufallsentscheidungen: Bereitschaft wird in Deklarationsreihenfolge geprüft, Wartende werden strikt in
 * Ankunftsreihenfolge bedient.</p>
 */
final class VJavaConcurrency {

    /** Marker: Operation kann jetzt nicht abgeschlossen werden (Coroutine muss parken). */
    static final Object NOT_READY = new Object();

    /** Marker: Kanal ist geschlossen und leer. */
    static final Object CLOSED = new Object();

    private VJavaConcurrency() {
    }

    /**
     * Weckwert, der beim Fortsetzen als Fehler an der Suspensionsstelle ausgelöst wird.
     *
     * @param error auszulösende Ausnahme
     */
    record Failure(ScriptExecutionException error) {
    }

    /**
     * Ergebnis eines {@code select}: gewählter Zweig und ggf. empfangener Wert.
     *
     * @param arm   Index des Zweigs
     * @param value empfangener Wert oder {@code null}
     */
    record SelectResult(int arm, Object value) {
    }

    /** Wartender Eintrag in der Sende- oder Empfangswarteschlange eines Kanals. */
    static final class Waiter {
        private final SelectWait wait;
        private final int arm;
        private final Channel channel;
        private final boolean sender;
        private final Object sendValue;

        Waiter(SelectWait wait, int arm, Channel channel, boolean sender, Object sendValue) {
            this.wait = wait;
            this.arm = arm;
            this.channel = channel;
            this.sender = sender;
            this.sendValue = sendValue;
        }
    }

    /**
     * Gemeinsamer Wartezustand einer Coroutine auf einen oder mehrere Kanäle ({@code select} bzw. einzelnes
     * {@code send}/{@code recv}). Der erste Zweig, der bereit wird, gewinnt; alle anderen Einträge verschwinden.
     */
    static final class SelectWait {
        private final CoroutineScheduler.Coroutine owner;
        private final boolean plain;
        private final List<Waiter> entries = new ArrayList<>();
        private boolean fired;

        SelectWait(CoroutineScheduler.Coroutine owner, boolean plain) {
            this.owner = owner;
            this.plain = plain;
        }

        /** Nimmt den Eintrag in Anspruch; liefert {@code false}, wenn die Wartende schon bedient wurde. */
        private boolean claim(Waiter w) {
            if (fired) {
                return false;
            }
            fired = true;
            for (Waiter other : entries) {
                if (other != w) {
                    (other.sender ? other.channel.sendWaiters : other.channel.recvWaiters).remove(other);
                }
            }
            entries.clear();
            return true;
        }

        /** Entfernt alle Einträge aus den Kanalwarteschlangen (Abbruch der wartenden Coroutine). */
        void cancel() {
            fired = true;
            for (Waiter w : entries) {
                (w.sender ? w.channel.sendWaiters : w.channel.recvWaiters).remove(w);
            }
            entries.clear();
        }

        private Object resultFor(Waiter w, Object value) {
            return plain ? value : new SelectResult(w.arm, value);
        }
    }

    /**
     * Typisierter Nachrichtenkanal mit fester Kapazität ({@code 0} = ungepuffert, Rendezvous).
     */
    static final class Channel {
        private final int capacity;
        private final Object[] ring;
        private int head;
        private int size;
        private boolean closed;
        private final ArrayDeque<Waiter> recvWaiters = new ArrayDeque<>();
        private final ArrayDeque<Waiter> sendWaiters = new ArrayDeque<>();

        Channel(int capacity) {
            if (capacity < 0) {
                throw new ScriptExecutionException("Kanalkapazität darf nicht negativ sein: " + capacity);
            }
            this.capacity = capacity;
            this.ring = new Object[capacity];
        }

        /**
         * Liefert die Kapazität.
         *
         * @return Kapazität (0 = ungepuffert)
         */
        int capacity() {
            return capacity;
        }

        /**
         * Liefert die Zahl gepufferter Nachrichten.
         *
         * @return Anzahl im Puffer
         */
        int buffered() {
            return size;
        }

        /**
         * Prüft, ob der Kanal geschlossen wurde.
         *
         * @return {@code true} nach {@code close}
         */
        boolean isClosed() {
            return closed;
        }

        /**
         * Versucht, ohne Warten zu senden.
         *
         * @param value Nachricht
         * @return {@code true}, wenn die Nachricht übergeben oder gepuffert wurde
         * @throws ScriptExecutionException wenn der Kanal geschlossen ist
         */
        boolean trySend(Object value) {
            if (closed) {
                throw new ScriptExecutionException("send auf einem geschlossenen Kanal");
            }
            Waiter r = pollClaimed(recvWaiters);
            if (r != null) {
                r.wait.owner.wake(r.wait.resultFor(r, value));
                return true;
            }
            if (size < capacity) {
                ring[(head + size) % capacity] = value;
                size++;
                return true;
            }
            return false;
        }

        /**
         * Versucht, ohne Warten zu empfangen.
         *
         * @return Nachricht, {@link #CLOSED} (geschlossen und leer) oder {@link #NOT_READY}
         */
        Object tryRecv() {
            if (size > 0) {
                Object v = ring[head];
                ring[head] = null;
                head = (head + 1) % capacity;
                size--;
                Waiter s = pollClaimed(sendWaiters);
                if (s != null) {
                    ring[(head + size) % capacity] = s.sendValue;
                    size++;
                    s.wait.owner.wake(s.wait.resultFor(s, VJavaCoreInterpreter.UNIT));
                }
                return v;
            }
            Waiter s = pollClaimed(sendWaiters);
            if (s != null) {
                s.wait.owner.wake(s.wait.resultFor(s, VJavaCoreInterpreter.UNIT));
                return s.sendValue;
            }
            return closed ? CLOSED : NOT_READY;
        }

        private static Waiter pollClaimed(ArrayDeque<Waiter> queue) {
            Waiter w;
            while ((w = queue.pollFirst()) != null) {
                if (w.wait.claim(w)) {
                    return w;
                }
            }
            return null;
        }

        /** Reiht eine wartende Coroutine als Sender ein. */
        void enqueueSend(SelectWait wait, int arm, Object value) {
            Waiter w = new Waiter(wait, arm, this, true, value);
            wait.entries.add(w);
            sendWaiters.addLast(w);
        }

        /** Reiht eine wartende Coroutine als Empfänger ein. */
        void enqueueRecv(SelectWait wait, int arm) {
            Waiter w = new Waiter(wait, arm, this, false, null);
            wait.entries.add(w);
            recvWaiters.addLast(w);
        }

        /**
         * Schließt den Kanal: wartende Empfänger erhalten {@code null}, wartende Sender einen Fehler.
         */
        void close() {
            if (closed) {
                return;
            }
            closed = true;
            Waiter r;
            while ((r = pollClaimed(recvWaiters)) != null) {
                r.wait.owner.wake(r.wait.resultFor(r, null));
            }
            Waiter s;
            while ((s = pollClaimed(sendWaiters)) != null) {
                s.wait.owner.wake(new Failure(new ScriptExecutionException(
                        "Kanal wurde während eines wartenden send geschlossen")));
            }
        }

        @Override
        public String toString() {
            return "<channel cap=" + capacity + " buffered=" + size + (closed ? " closed" : "") + ">";
        }
    }

    /** Erwartbare Kanaloperation, die {@code send(ch, v)} bzw. {@code recv(ch)} liefert. */
    record ChannelOp(Channel channel, boolean send, Object value) {

        /**
         * Versucht die Operation sofort.
         *
         * @return Ergebnis ({@code Unit} bzw. Nachricht bzw. {@code null} bei geschlossenem Kanal) oder
         *         {@link #NOT_READY}
         */
        Object tryNow() {
            if (send) {
                return channel.trySend(value) ? VJavaCoreInterpreter.UNIT : NOT_READY;
            }
            Object r = channel.tryRecv();
            return r == CLOSED ? null : r;
        }

        /**
         * Parkt die Coroutine auf dem Kanal.
         *
         * @param co wartende Coroutine
         */
        void park(CoroutineScheduler.Coroutine co) {
            SelectWait w = new SelectWait(co, true);
            if (send) {
                channel.enqueueSend(w, 0, value);
            } else {
                channel.enqueueRecv(w, 0);
            }
            co.waitSelect = w;
        }
    }

    /** Art einer Gruppen-Erwartung. */
    enum GroupKind {
        /** {@code await_all}: alle Mitglieder müssen erfolgreich enden. */
        ALL,
        /** {@code await_race}: das erste erfolgreich beendete Mitglied gewinnt, die übrigen werden abgebrochen. */
        RACE,
        /** Beenden eines {@code task_scope}-Blocks: alle Kinder müssen terminiert sein. */
        JOIN
    }

    /**
     * Erwartung mehrerer Coroutines ({@code await_all}, {@code await_race}, Scope-Ende).
     */
    static final class GroupAwait {
        private final GroupKind kind;
        private final List<CoroutineScheduler.Coroutine> members;
        private final TaskScope scope;

        GroupAwait(GroupKind kind, List<CoroutineScheduler.Coroutine> members, TaskScope scope) {
            this.kind = kind;
            this.members = members;
            this.scope = scope;
        }

        /**
         * Prüft, ob die Erwartung erfüllt ist.
         *
         * @return Ergebnis, {@link Failure} oder {@link #NOT_READY}
         */
        Object check() {
            List<CoroutineScheduler.Coroutine> list = kind == GroupKind.JOIN ? scope.children : members;
            switch (kind) {
                case ALL -> {
                    List<Object> results = new ArrayList<>(list.size());
                    for (CoroutineScheduler.Coroutine c : list) {
                        if (c.isFailed() || c.isCancelled()) {
                            return new Failure(c.terminationError());
                        }
                        if (!c.isDone()) {
                            return NOT_READY;
                        }
                        results.add(c.result());
                    }
                    return Collections.unmodifiableList(results);
                }
                case RACE -> {
                    boolean allTerminated = true;
                    for (CoroutineScheduler.Coroutine c : list) {
                        if (c.isDone()) {
                            for (CoroutineScheduler.Coroutine other : list) {
                                if (other != c) {
                                    other.cancel();
                                }
                            }
                            return c.result();
                        }
                        allTerminated &= c.isTerminated();
                    }
                    if (allTerminated) {
                        return new Failure(new ScriptExecutionException(
                                "await_race: kein Task wurde erfolgreich beendet"));
                    }
                    return NOT_READY;
                }
                default -> {
                    for (CoroutineScheduler.Coroutine c : list) {
                        if (!c.isTerminated()) {
                            return NOT_READY;
                        }
                    }
                    return VJavaCoreInterpreter.UNIT;
                }
            }
        }

        /**
         * Liefert die erwarteten Coroutines.
         *
         * @return aktuelle Mitglieder (bei {@link GroupKind#JOIN} die Kinder des Scopes)
         */
        List<CoroutineScheduler.Coroutine> members() {
            return kind == GroupKind.JOIN ? scope.children : members;
        }
    }

    /**
     * Strukturierter Nebenläufigkeits-Scope eines {@code task_scope}-Blocks: besitzt seine Kind-Coroutines,
     * bricht sie kaskadierend ab und erlaubt dem Besitzer das Verlassen erst, wenn alle terminiert sind.
     */
    static final class TaskScope {
        private final CoroutineScheduler.Coroutine owner;
        final List<CoroutineScheduler.Coroutine> children = new ArrayList<>();
        private boolean cancelled;
        private ScriptExecutionException failure;
        /** Besitzer, der gerade am Scope-Ende wartet (Kinder wecken ihn bei Terminierung). */
        CoroutineScheduler.Coroutine joinWaiter;

        TaskScope(CoroutineScheduler.Coroutine owner) {
            this.owner = owner;
        }

        /**
         * Liefert den Besitzer.
         *
         * @return Coroutine, die den Block ausführt
         */
        CoroutineScheduler.Coroutine owner() {
            return owner;
        }

        /**
         * Liefert den ersten Fehler eines Kindes.
         *
         * @return Fehler oder {@code null}
         */
        ScriptExecutionException failure() {
            return failure;
        }

        /**
         * Bindet eine Coroutine an den Scope und startet sie auf dem Scheduler des Besitzers.
         *
         * @param child Kind-Coroutine
         * @throws ScriptExecutionException wenn sie schon an einen Scope gebunden oder gestartet ist
         */
        void spawn(CoroutineScheduler.Coroutine child) {
            if (child.scope != null || child.isRegistered()) {
                throw new ScriptExecutionException("Task '" + child.name() + "' ist bereits gestartet oder gebunden");
            }
            child.scope = this;
            children.add(child);
            if (cancelled || failure != null) {
                child.cancel();
                return;
            }
            owner.scheduler().register(child);
            if (joinWaiter != null) {
                child.addGroupWaiter(joinWaiter);
            }
        }

        /** Bricht alle offenen Kinder ab (kaskadierend) — wirkt sofort, im selben Tick. */
        void cancelAll() {
            cancelled = true;
            for (CoroutineScheduler.Coroutine c : new ArrayList<>(children)) {
                c.cancel();
            }
        }

        /** Meldet den Fehler eines Kindes: Geschwister werden abgebrochen, der Besitzer wird unterbrochen. */
        void childFailed(CoroutineScheduler.Coroutine failed, ScriptExecutionException error) {
            if (failure != null) {
                return;
            }
            failure = error;
            for (CoroutineScheduler.Coroutine c : new ArrayList<>(children)) {
                if (c != failed) {
                    c.cancel();
                }
            }
            if (!owner.isTerminated() && owner.isWaiting()) {
                owner.interrupt(error);
            }
        }
    }
}
