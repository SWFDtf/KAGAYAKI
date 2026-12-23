package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Replicated Growable Array für geordnete Listen wie Wegpunkte und Splines ({@code #1221}). Elemente werden relativ
 * zu ihrem Vorgänger eingefügt; gleichzeitige Einfügungen am selben Ort sortieren sich nach Stempel, sodass alle
 * Repliken dieselbe Reihenfolge erhalten. Gelöschte Elemente bleiben als Grabsteine erhalten. Operationen, deren
 * Abhängigkeit (Vorgänger oder Ziel) noch fehlt, werden zwischengespeichert und nachgeholt; das Ergebnis hängt damit
 * nicht von der Reihenfolge der Lieferung ab.
 *
 * @param <T> Elementtyp
 */
public final class RgaSequence<T> {

    /**
     * Eindeutige Element-Kennung: Lamport-Zähler und Replik-Kennung.
     *
     * @param counter Lamport-Zähler
     * @param replica Replik-Kennung
     */
    public record Id(long counter, String replica) implements Comparable<Id> {

        @Override
        public int compareTo(Id other) {
            int byCounter = Long.compare(counter, other.counter);
            return byCounter != 0 ? byCounter : replica.compareTo(other.replica);
        }
    }

    /**
     * Operation für den Austausch zwischen Repliken. Bei einer Einfügung ist {@code after} der Vorgänger, bei einer
     * Löschung ist {@code id} das gelöschte Element.
     *
     * @param id Kennung des eingefügten bzw. gelöschten Elements
     * @param after Kennung des Vorgängers (bei Einfügung)
     * @param value eingefügter Wert (bei Einfügung)
     * @param delete {@code true} für eine Löschung
     * @param <T> Elementtyp
     */
    public record Op<T>(Id id, Id after, T value, boolean delete) {
    }

    private static final Id HEAD = new Id(0, "");

    /** Element der Sequenz; Grabsteine bleiben in der Liste. */
    private static final class Node<T> {
        private final Id id;
        private final T value;
        private boolean tombstone;

        private Node(Id id, T value) {
            this.id = id;
            this.value = value;
        }
    }

    private final String replica;
    private final List<Node<T>> nodes = new ArrayList<>();
    private final List<Op<T>> pending = new ArrayList<>();
    private long clock;

    /**
     * Erstellt eine leere Sequenz für eine Replik.
     *
     * @param replica eindeutige Replik-Kennung
     */
    public RgaSequence(String replica) {
        this.replica = Objects.requireNonNull(replica, "replica");
    }

    /**
     * Fügt lokal hinter einem Element ein; {@link #head()} bezeichnet den Anfang.
     *
     * @param after Kennung des Vorgängers
     * @param value Wert (nicht {@code null})
     * @return erzeugte Operation zum Versand an andere Repliken
     */
    public Op<T> insertAfter(Id after, T value) {
        Op<T> op = new Op<>(new Id(++clock, replica), Objects.requireNonNull(after, "after"),
                Objects.requireNonNull(value, "value"), false);
        apply(op);
        return op;
    }

    /**
     * Löscht lokal ein Element.
     *
     * @param id Kennung des Elements
     * @return erzeugte Operation zum Versand an andere Repliken
     */
    public Op<T> delete(Id id) {
        Op<T> op = new Op<>(Objects.requireNonNull(id, "id"), null, null, true);
        apply(op);
        return op;
    }

    /**
     * Liefert die Kennung des Sequenzanfangs für Einfügungen am Anfang.
     *
     * @return Anfangs-Kennung
     */
    public static Id head() {
        return HEAD;
    }

    /**
     * Spielt eine Operation einer anderen Replik ein. Fehlt eine Abhängigkeit, wird sie zurückgehalten.
     *
     * @param op Operation
     */
    public void apply(Op<T> op) {
        pending.add(op);
        boolean progress = true;
        while (progress) {
            progress = false;
            Iterator<Op<T>> it = pending.iterator();
            while (it.hasNext()) {
                if (tryApply(it.next())) {
                    it.remove();
                    progress = true;
                }
            }
        }
    }

    /**
     * Liefert die sichtbaren Werte in Reihenfolge (ohne Grabsteine).
     *
     * @return Werte
     */
    public List<T> values() {
        List<T> visible = new ArrayList<>();
        for (Node<T> n : nodes) {
            if (!n.tombstone) {
                visible.add(n.value);
            }
        }
        return visible;
    }

    /**
     * Liefert die Kennungen der sichtbaren Elemente in Reihenfolge.
     *
     * @return Kennungen
     */
    public List<Id> ids() {
        List<Id> visible = new ArrayList<>();
        for (Node<T> n : nodes) {
            if (!n.tombstone) {
                visible.add(n.id);
            }
        }
        return visible;
    }

    /**
     * Liefert die Anzahl noch nicht anwendbarer Operationen.
     *
     * @return Anzahl wartender Operationen
     */
    public int pendingCount() {
        return pending.size();
    }

    private boolean tryApply(Op<T> op) {
        if (op.delete()) {
            Node<T> target = find(op.id());
            if (target == null) {
                return false;
            }
            target.tombstone = true;
            return true;
        }
        if (find(op.id()) != null) {
            return true;
        }
        int idx;
        if (HEAD.equals(op.after())) {
            idx = 0;
        } else {
            int at = indexOf(op.after());
            if (at < 0) {
                return false;
            }
            idx = at + 1;
        }
        while (idx < nodes.size() && nodes.get(idx).id.compareTo(op.id()) > 0) {
            idx++;
        }
        nodes.add(idx, new Node<>(op.id(), op.value()));
        clock = Math.max(clock, op.id().counter());
        return true;
    }

    private Node<T> find(Id id) {
        int at = indexOf(id);
        return at < 0 ? null : nodes.get(at);
    }

    private int indexOf(Id id) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
