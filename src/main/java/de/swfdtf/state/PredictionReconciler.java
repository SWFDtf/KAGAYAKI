package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.ToDoubleBiFunction;

/**
 * Client-seitige Vorhersage mit Server-Reconciliation ({@code #5037}): Der Client simuliert eigene Eingaben
 * sofort ({@link #predict}), puffert sie mit fortlaufender Sequenznummer und spielt nach einer Server-Korrektur
 * ({@link #reconcile}) alle noch unbestätigten Eingaben auf dem autoritativen Zustand neu ab.
 *
 * <p>Der {@link Simulator} muss deterministisch und derselbe wie auf dem Server sein; die Korrektur ist der mit
 * {@code distance} gemessene Abstand zwischen dem bisher angezeigten und dem neu berechneten Zustand. Nicht
 * thread-sicher (gehört dem Simulations-Thread).</p>
 *
 * @param <S> Zustandstyp (unveränderlich)
 * @param <I> Eingabetyp
 */
public final class PredictionReconciler<S, I> {

    /**
     * Ein deterministischer Simulationsschritt (feste Schrittweite).
     *
     * @param <S> Zustandstyp
     * @param <I> Eingabetyp
     */
    @FunctionalInterface
    public interface Simulator<S, I> {

        /**
         * Berechnet den Folgezustand.
         *
         * @param state Zustand vor dem Schritt
         * @param input Eingabe dieses Schritts
         * @return Zustand nach dem Schritt
         */
        S step(S state, I input);
    }

    private record Pending<I>(int sequence, I input) {
    }

    private final Simulator<S, I> simulator;
    private final ToDoubleBiFunction<S, S> distance;
    private final Deque<Pending<I>> pending = new ArrayDeque<>();
    private S predicted;
    private int nextSequence = 1;
    private int lastAcknowledged;
    private double maxCorrection;
    private long replayedInputs;

    /**
     * Erzeugt den Reconciler.
     *
     * @param initial   Anfangszustand
     * @param simulator deterministischer Simulationsschritt
     * @param distance  Abstandsmaß zwischen zwei Zuständen (z. B. Meter)
     */
    public PredictionReconciler(S initial, Simulator<S, I> simulator, ToDoubleBiFunction<S, S> distance) {
        this.predicted = Objects.requireNonNull(initial, "initial");
        this.simulator = Objects.requireNonNull(simulator, "simulator");
        this.distance = Objects.requireNonNull(distance, "distance");
    }

    /**
     * Wendet eine Eingabe sofort lokal an und puffert sie bis zur Bestätigung.
     *
     * @param input Eingabe
     * @return Sequenznummer (ab 1), die zusammen mit der Eingabe an den Server gesendet wird
     */
    public int predict(I input) {
        int sequence = nextSequence++;
        pending.addLast(new Pending<>(sequence, input));
        predicted = simulator.step(predicted, input);
        return sequence;
    }

    /**
     * Verarbeitet einen autoritativen Zustand: Bestätigte Eingaben werden verworfen, die unbestätigten auf dem
     * Serverzustand neu abgespielt.
     *
     * @param acknowledgedSequence höchste vom Server verarbeitete Sequenznummer
     * @param authoritative        Serverzustand nach dieser Eingabe
     * @return Korrekturdistanz zwischen bisherigem und neuem vorhergesagtem Zustand (0 = keine Abweichung)
     */
    public double reconcile(int acknowledgedSequence, S authoritative) {
        Objects.requireNonNull(authoritative, "authoritative");
        if (acknowledgedSequence < lastAcknowledged) {
            return 0.0;
        }
        lastAcknowledged = acknowledgedSequence;
        while (!pending.isEmpty() && pending.peekFirst().sequence() <= acknowledgedSequence) {
            pending.removeFirst();
        }
        S replayed = authoritative;
        for (Pending<I> p : pending) {
            replayed = simulator.step(replayed, p.input());
            replayedInputs++;
        }
        double correction = distance.applyAsDouble(predicted, replayed);
        maxCorrection = Math.max(maxCorrection, correction);
        predicted = replayed;
        return correction;
    }

    /**
     * Aktuell angezeigter (vorhergesagter) Zustand.
     *
     * @return vorhergesagter Zustand
     */
    public S state() {
        return predicted;
    }

    /**
     * Anzahl der noch unbestätigten Eingaben.
     *
     * @return Länge des Eingabepuffers
     */
    public int pendingInputs() {
        return pending.size();
    }

    /**
     * Größte bisher aufgetretene Korrektur.
     *
     * @return maximale Korrekturdistanz
     */
    public double maxCorrection() {
        return maxCorrection;
    }

    /**
     * Gesamtzahl der bei Korrekturen neu abgespielten Eingaben.
     *
     * @return Anzahl Wiederholungen
     */
    public long replayedInputs() {
        return replayedInputs;
    }
}
