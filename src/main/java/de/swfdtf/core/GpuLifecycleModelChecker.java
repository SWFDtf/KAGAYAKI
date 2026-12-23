package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * Explizit-Zustands-Modellprüfer für {@link GpuLifecycleMachine} ({@code #5607}): Breitensuche über das Produkt aus
 * Maschinenzustand und Umgebung. Die Umgebung führt unabhängig von der Maschine, ob wirklich ein Kontext existiert
 * und ob die Ressourcen aus ihm stammen; Kontextverlust und -rückkehr können jederzeit eintreten.
 */
public final class GpuLifecycleModelChecker {

    /**
     * Gefundener Verstoß.
     *
     * @param trace  kürzeste Ereignisfolge ab dem Startzustand
     * @param reason verletzte Eigenschaft
     */
    public record Violation(List<GpuLifecycleMachine.Event> trace, String reason) {
    }

    /**
     * Ergebnis der Prüfung.
     *
     * @param states      Anzahl erreichter Zustände
     * @param transitions Anzahl geprüfter Übergänge
     * @param violation   erster Verstoß, leer wenn alle Zustände sicher sind
     */
    public record Result(int states, int transitions, Optional<Violation> violation) {
    }

    private record Node(GpuLifecycleMachine.State machine, boolean context, boolean resources) {
    }

    private record Entry(Node node, List<GpuLifecycleMachine.Event> trace) {
    }

    private GpuLifecycleModelChecker() {
    }

    /**
     * Prüft die Übergangsfunktion erschöpfend. Eigenschaften: keine GPU-Aktion ohne Kontext, kein Zeichnen mit
     * Ressourcen eines früheren Kontexts, und aus Vordergrund mit Kontext ist nie dauerhaft ohne Ressourcen.
     *
     * @param step Übergangsfunktion, im Betrieb {@code GpuLifecycleMachine::next}
     * @return Ergebnis
     */
    public static Result check(BiFunction<GpuLifecycleMachine.State, GpuLifecycleMachine.Event,
            GpuLifecycleMachine.Transition> step) {
        Node start = new Node(GpuLifecycleMachine.State.INITIAL, true, true);
        Set<Node> seen = new HashSet<>(Set.of(start));
        ArrayDeque<Entry> queue = new ArrayDeque<>(List.of(new Entry(start, List.of())));
        int transitions = 0;
        while (!queue.isEmpty()) {
            Entry entry = queue.removeFirst();
            Node node = entry.node();
            for (GpuLifecycleMachine.Event event : GpuLifecycleMachine.Event.values()) {
                boolean context = node.context();
                boolean resources = node.resources();
                if (event == GpuLifecycleMachine.Event.CONTEXT_LOST) {
                    context = false;
                    resources = false;
                } else if (event == GpuLifecycleMachine.Event.CONTEXT_RESTORED) {
                    context = true;
                }
                GpuLifecycleMachine.Transition t = step.apply(node.machine(), event);
                transitions++;
                List<GpuLifecycleMachine.Event> trace = new ArrayList<>(entry.trace());
                trace.add(event);
                String reason = null;
                for (GpuLifecycleMachine.Action action : t.actions()) {
                    if (!context) {
                        reason = action + " ohne Kontext";
                    } else if (action == GpuLifecycleMachine.Action.RESTORE) {
                        resources = true;
                    } else if (!resources) {
                        reason = "DRAW mit ungültigen Ressourcen";
                    }
                }
                if (reason == null && !t.next().suspended() && context && !resources) {
                    reason = "Vordergrund mit Kontext, aber Ressourcen nicht wiederhergestellt";
                }
                if (reason != null) {
                    return new Result(seen.size(), transitions, Optional.of(new Violation(trace, reason)));
                }
                Node next = new Node(t.next(), context, resources);
                if (seen.add(next)) {
                    queue.add(new Entry(next, trace));
                }
            }
        }
        return new Result(seen.size(), transitions, Optional.empty());
    }
}
