package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Priorisierter, zeitgestempelter Eingabepuffer für Combo-Moves und Dash-Canceling ({@code #1088}).
 *
 * <p>Gepufferte Eingaben bleiben {@code bufferWindow} Sekunden gültig. Pro Tick feuert höchstens die Aktion mit der
 * höchsten Priorität (bei Gleichstand die ältere), deren Bedingungen erfüllt sind. Während eines laufenden Moves
 * feuert eine Aktion nur, wenn der Move gerade ein passendes Cancel-Fenster offen hat; dabei werden die restlichen
 * Recovery-Frames abgebrochen.</p>
 */
public final class ComboInputBuffer {

    /**
     * Cancel-Fenster eines Moves.
     *
     * @param from    Beginn in Sekunden seit Move-Start (inklusiv)
     * @param to      Ende in Sekunden seit Move-Start (inklusiv)
     * @param actions Aktionen, die den Move in diesem Fenster abbrechen dürfen
     */
    public record CancelWindow(double from, double to, Set<String> actions) {

        /** Kopiert die Aktionsmenge. */
        public CancelWindow {
            actions = Set.copyOf(actions);
        }
    }

    private record Entry(String action, int priority, double time, boolean needsGround) {
    }

    private static final double EPSILON = 1.0e-9;

    private final double bufferWindow;
    private final List<Entry> entries = new ArrayList<>();
    private List<CancelWindow> windows = List.of();
    private String move;
    private double moveStart;
    private double moveDuration;

    /**
     * Erzeugt einen Puffer.
     *
     * @param bufferWindow Gültigkeitsdauer einer Eingabe in s (positiv)
     */
    public ComboInputBuffer(double bufferWindow) {
        if (!(bufferWindow > 0.0)) {
            throw new IllegalArgumentException("bufferWindow muss positiv sein");
        }
        this.bufferWindow = bufferWindow;
    }

    /**
     * Puffert eine Eingabe.
     *
     * @param action      Aktionsname
     * @param priority    Priorität (größer gewinnt)
     * @param time        Zeitstempel in s
     * @param needsGround {@code true}, wenn die Aktion nur am Boden ausgeführt werden darf
     */
    public void press(String action, int priority, double time, boolean needsGround) {
        entries.add(new Entry(Objects.requireNonNull(action, "action"), priority, time, needsGround));
    }

    /**
     * Startet einen Move mit Recovery-Dauer und Cancel-Fenstern.
     *
     * @param name     Name des Moves
     * @param time     Startzeit in s
     * @param duration Gesamtdauer inklusive Recovery in s
     * @param cancels  Cancel-Fenster
     */
    public void startMove(String name, double time, double duration, List<CancelWindow> cancels) {
        move = Objects.requireNonNull(name, "name");
        moveStart = time;
        moveDuration = duration;
        windows = List.copyOf(cancels);
    }

    /**
     * Laufender Move.
     *
     * @return Name oder leer
     */
    public Optional<String> activeMove() {
        return Optional.ofNullable(move);
    }

    /**
     * Anzahl noch gepufferter Eingaben.
     *
     * @return Anzahl
     */
    public int size() {
        return entries.size();
    }

    /**
     * Verarbeitet einen Tick.
     *
     * @param now      aktuelle Zeit in s
     * @param grounded steht der Charakter in diesem Tick am Boden
     * @return die in diesem Tick ausgelöste Aktion
     */
    public Optional<String> tick(double now, boolean grounded) {
        entries.removeIf(e -> now - e.time() > bufferWindow + EPSILON);
        if (move != null && now - moveStart >= moveDuration - EPSILON) {
            move = null;
        }
        Optional<Entry> next = entries.stream()
                .filter(e -> e.time() <= now + EPSILON)
                .filter(e -> grounded || !e.needsGround())
                .filter(e -> move == null || cancellable(e.action(), now - moveStart))
                .min(Comparator.<Entry>comparingInt(e -> -e.priority()).thenComparingDouble(Entry::time));
        next.ifPresent(e -> {
            entries.remove(e);
            move = null;
        });
        return next.map(Entry::action);
    }

    private boolean cancellable(String action, double elapsed) {
        return windows.stream().anyMatch(w -> elapsed >= w.from() - EPSILON && elapsed <= w.to() + EPSILON
                && w.actions().contains(action));
    }
}
