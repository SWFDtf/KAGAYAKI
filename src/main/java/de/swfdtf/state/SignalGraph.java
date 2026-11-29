package de.swfdtf.state;

import java.util.Arrays;
import java.util.Objects;

/**
 * Gerichteter azyklischer Abhängigkeitsgraph für reaktives Data-Binding ({@code #1824}).
 *
 * <p>Knoten werden in Erzeugungsreihenfolge registriert; da ein {@link ComputedSignal} nur bereits existierende
 * Knoten als Abhängigkeiten annimmt, ist der Graph per Konstruktion azyklisch und die Registrierungsreihenfolge
 * eine topologische Ordnung. Ändert sich eine Quelle, landet sie in einer Min-Heap-Warteschlange (Schlüssel:
 * topologischer Index). Beim Abarbeiten wird jeder Knoten höchstens einmal neu berechnet; nur bei tatsächlicher
 * Wertänderung werden seine Bindings benachrichtigt und seine direkten Abhängigen eingereiht (gezielte
 * Dirty-Propagation, glitch-frei). Warteschlange und Eingabepuffer sind vorab allokiert: im Steady-State
 * entstehen keine Heap-Allokationen.</p>
 *
 * <p>Nicht thread-sicher; gedacht für den Update-Thread der Engine.</p>
 */
public final class SignalGraph {

    private SignalNode[] nodes = new SignalNode[16];
    private int nodeCount;
    private int[] heap = new int[16];
    private int heapSize;
    private int batchDepth;
    private boolean flushing;
    private long propagations;

    /** Erzeugt einen leeren Graphen. */
    public SignalGraph() {
    }

    /**
     * Erzeugt ein Quell-Signal.
     *
     * @param name    Name
     * @param initial Startwert
     * @return Signal
     */
    public UiSignal signal(String name, double initial) {
        return new UiSignal(this, name, initial);
    }

    /**
     * Erzeugt ein Quell-Signal mit Objektwert.
     *
     * @param name    Name
     * @param initial Startwert oder {@code null}
     * @return Signal
     */
    public UiSignal signalOf(String name, Object initial) {
        UiSignal s = new UiSignal(this, name, UiSignal.toDouble(initial));
        s.objectValue = initial;
        return s;
    }

    /**
     * Erzeugt ein abgeleitetes Signal.
     *
     * @param name         Name
     * @param computation  Berechnung
     * @param dependencies Abhängigkeiten (müssen zu diesem Graphen gehören)
     * @return abgeleitetes Signal
     * @throws IllegalArgumentException bei Knoten eines fremden Graphen
     */
    public ComputedSignal computed(String name, ComputedSignal.Computation computation, SignalNode... dependencies) {
        Objects.requireNonNull(computation, "computation");
        for (SignalNode dep : dependencies) {
            if (Objects.requireNonNull(dep, "dependency").graph() != this) {
                throw new IllegalArgumentException("Abhängigkeit gehört zu einem anderen Graphen: " + dep.name());
            }
        }
        return new ComputedSignal(this, name, computation, dependencies);
    }

    /**
     * Führt mehrere Änderungen gebündelt aus; propagiert wird erst am Ende (jeder Knoten höchstens einmal).
     *
     * @param changes Änderungen
     */
    public void batch(Runnable changes) {
        batchDepth++;
        try {
            changes.run();
        } finally {
            batchDepth--;
        }
        if (batchDepth == 0) {
            flush();
        }
    }

    /**
     * Liefert die Anzahl der Knoten.
     *
     * @return Knotenanzahl
     */
    public int size() {
        return nodeCount;
    }

    /**
     * Liefert die Anzahl verarbeiteter Knoten-Neuberechnungen seit Erzeugung.
     *
     * @return Propagationsschritte
     */
    public long propagations() {
        return propagations;
    }

    int register(SignalNode node) {
        if (nodeCount == nodes.length) {
            nodes = Arrays.copyOf(nodes, nodeCount * 2);
            heap = Arrays.copyOf(heap, nodeCount * 2);
        }
        nodes[nodeCount] = node;
        return nodeCount++;
    }

    void sourceChanged(UiSignal source) {
        enqueue(source);
        if (batchDepth == 0 && !flushing) {
            flush();
        }
    }

    private void flush() {
        flushing = true;
        try {
            while (heapSize > 0) {
                SignalNode node = nodes[pop()];
                node.queued = false;
                propagations++;
                if (node.recompute()) {
                    node.notifyBindings();
                    for (int i = 0; i < node.dependentCount(); i++) {
                        enqueue(node.dependentAt(i));
                    }
                }
            }
        } finally {
            flushing = false;
        }
    }

    private void enqueue(SignalNode node) {
        if (node.queued) {
            return;
        }
        node.queued = true;
        int i = heapSize++;
        heap[i] = node.index();
        while (i > 0) {
            int parent = (i - 1) >>> 1;
            if (heap[parent] <= heap[i]) {
                break;
            }
            int tmp = heap[parent];
            heap[parent] = heap[i];
            heap[i] = tmp;
            i = parent;
        }
    }

    private int pop() {
        int top = heap[0];
        heap[0] = heap[--heapSize];
        int i = 0;
        while (true) {
            int l = 2 * i + 1;
            int r = l + 1;
            int smallest = i;
            if (l < heapSize && heap[l] < heap[smallest]) {
                smallest = l;
            }
            if (r < heapSize && heap[r] < heap[smallest]) {
                smallest = r;
            }
            if (smallest == i) {
                return top;
            }
            int tmp = heap[smallest];
            heap[smallest] = heap[i];
            heap[i] = tmp;
            i = smallest;
        }
    }
}
