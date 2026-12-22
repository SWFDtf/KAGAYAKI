package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Kollaborative Sitzung über ein CRDT ({@code #5327}): ein RGA-Textpuffer (Replicated Growable Array) mit
 * Lamport-Zeitstempeln, Tombstones und Cursor-Synchronisation.
 *
 * <p>Jeder Editor besitzt eine Replik mit eigener Site-Kennung. Lokale Änderungen ({@link #insert(int, String)},
 * {@link #delete(int, int)}, {@link #moveCursor(int)}) erzeugen Operationen, die über {@link #drain()} abgeholt und
 * bei den anderen Repliken mit {@link #apply(Op)} eingespielt werden. Operationen, deren Bezugselement noch fehlt,
 * werden gepuffert. Gleichzeitige Änderungen konvergieren ohne Konflikt: alle Repliken zeigen nach dem Austausch
 * denselben Text.</p>
 *
 * <p>Die Klasse ist ein Transport-unabhängiges Modell. Die Anbindung an die Editoren erfolgt über den
 * LSP-Kanal des Servers.</p>
 */
public final class SharedEditingSession {

    /**
     * Eindeutige Kennung eines Zeichens: Lamport-Zähler, danach Site (Tie-Break).
     *
     * @param counter Lamport-Zähler
     * @param site    Site der erzeugenden Replik
     */
    public record Id(long counter, String site) implements Comparable<Id> {
        @Override
        public int compareTo(Id other) {
            int c = Long.compare(counter, other.counter);
            return c != 0 ? c : site.compareTo(other.site);
        }
    }

    /** Operation einer Replik. */
    public sealed interface Op permits Insert, Delete, Cursor {
    }

    /**
     * Einfügen eines Zeichens hinter einem Bezugselement.
     *
     * @param id    Kennung des neuen Zeichens
     * @param after Kennung des Vorgängers; {@code null} für den Textanfang
     * @param value Zeichen
     */
    public record Insert(Id id, Id after, char value) implements Op {
    }

    /**
     * Löschen eines Zeichens (Tombstone).
     *
     * @param id Kennung des Zeichens
     */
    public record Delete(Id id) implements Op {
    }

    /**
     * Cursor-Position einer Replik als Anker auf das Zeichen davor.
     *
     * @param site   Site des Editors
     * @param anchor Kennung des Zeichens vor dem Cursor; {@code null} für den Textanfang
     */
    public record Cursor(String site, Id anchor) implements Op {
    }

    /** Ein Element der Sequenz (auch gelöschte, als Tombstones). */
    private static final class Node {
        private final Id id;
        private final char value;
        private boolean deleted;

        Node(Id id, char value) {
            this.id = id;
            this.value = value;
        }
    }

    private final String site;
    private long lamport;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Op> outbox = new ArrayList<>();
    private final List<Op> pending = new ArrayList<>();
    private final Map<String, Id> cursors = new HashMap<>();

    /**
     * Erzeugt eine Replik.
     *
     * @param site eindeutige Kennung des Editors
     */
    public SharedEditingSession(String site) {
        if (site == null || site.isBlank()) {
            throw new IllegalArgumentException("site darf nicht leer sein");
        }
        this.site = site;
    }

    /**
     * Liefert den aktuellen Text.
     *
     * @return sichtbarer Text ohne Tombstones
     */
    public synchronized String text() {
        StringBuilder sb = new StringBuilder();
        for (Node n : nodes) {
            if (!n.deleted) {
                sb.append(n.value);
            }
        }
        return sb.toString();
    }

    /**
     * Fügt Text an einer sichtbaren Position ein (lokale Änderung).
     *
     * @param index Position im sichtbaren Text (0 bis Länge)
     * @param text  einzufügender Text
     * @throws IndexOutOfBoundsException bei ungültiger Position
     */
    public synchronized void insert(int index, String text) {
        List<Node> visible = visibleNodes();
        if (index < 0 || index > visible.size()) {
            throw new IndexOutOfBoundsException("Position außerhalb: " + index);
        }
        Id after = index == 0 ? null : visible.get(index - 1).id;
        for (int i = 0; i < text.length(); i++) {
            Id id = new Id(++lamport, site);
            Insert op = new Insert(id, after, text.charAt(i));
            integrate(op);
            outbox.add(op);
            after = id;
        }
    }

    /**
     * Löscht sichtbare Zeichen ab einer Position (lokale Änderung).
     *
     * @param index  Startposition
     * @param length Anzahl Zeichen
     * @throws IndexOutOfBoundsException bei ungültigem Bereich
     */
    public synchronized void delete(int index, int length) {
        List<Node> visible = visibleNodes();
        if (index < 0 || length < 0 || index + length > visible.size()) {
            throw new IndexOutOfBoundsException("Bereich außerhalb: " + index + "+" + length);
        }
        for (Node n : visible.subList(index, index + length)) {
            n.deleted = true;
            outbox.add(new Delete(n.id));
        }
    }

    /**
     * Setzt den eigenen Cursor (lokale Änderung) und sendet ihn an die anderen Repliken.
     *
     * @param index Cursorposition im sichtbaren Text
     */
    public synchronized void moveCursor(int index) {
        List<Node> visible = visibleNodes();
        if (index < 0 || index > visible.size()) {
            throw new IndexOutOfBoundsException("Cursor außerhalb: " + index);
        }
        Id anchor = index == 0 ? null : visible.get(index - 1).id;
        cursors.put(site, anchor);
        outbox.add(new Cursor(site, anchor));
    }

    /**
     * Liefert die Cursorposition einer Replik im sichtbaren Text.
     *
     * @param remoteSite Site des Editors
     * @return Position, oder {@code -1}, wenn kein Cursor bekannt ist
     */
    public synchronized int cursorOf(String remoteSite) {
        if (!cursors.containsKey(remoteSite)) {
            return -1;
        }
        Id anchor = cursors.get(remoteSite);
        if (anchor == null) {
            return 0;
        }
        int visible = 0;
        for (Node n : nodes) {
            if (!n.deleted) {
                visible++;
            }
            if (n.id.equals(anchor)) {
                return visible;
            }
        }
        return 0;
    }

    /**
     * Holt die seit dem letzten Aufruf erzeugten lokalen Operationen ab.
     *
     * @return Operationen in Erzeugungsreihenfolge
     */
    public synchronized List<Op> drain() {
        List<Op> ops = List.copyOf(outbox);
        outbox.clear();
        return ops;
    }

    /**
     * Spielt eine entfernte Operation ein. Nicht anwendbare Operationen werden gepuffert und später wiederholt.
     *
     * @param op entfernte Operation
     */
    public synchronized void apply(Op op) {
        if (op instanceof Cursor c) {
            cursors.put(c.site(), c.anchor());
            return;
        }
        pending.add(op);
        boolean progress = true;
        while (progress) {
            progress = false;
            for (int i = 0; i < pending.size(); i++) {
                if (integrate(pending.get(i))) {
                    pending.remove(i);
                    progress = true;
                    break;
                }
            }
        }
    }

    /**
     * Anzahl gepufferter Operationen, deren Bezugselement noch fehlt.
     *
     * @return Anzahl
     */
    public synchronized int pendingCount() {
        return pending.size();
    }

    private List<Node> visibleNodes() {
        List<Node> out = new ArrayList<>();
        for (Node n : nodes) {
            if (!n.deleted) {
                out.add(n);
            }
        }
        return out;
    }

    private int indexOf(Id id) {
        for (int i = 0; i < nodes.size(); i++) {
            if (nodes.get(i).id.equals(id)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Integriert eine Operation; liefert {@code false}, wenn ihr Bezugselement fehlt.
     *
     * @param op Operation
     * @return {@code true}, wenn integriert
     */
    private boolean integrate(Op op) {
        if (op instanceof Insert ins) {
            int pos = 0;
            if (ins.after() != null) {
                int idx = indexOf(ins.after());
                if (idx < 0) {
                    return false;
                }
                pos = idx + 1;
            }
            while (pos < nodes.size() && nodes.get(pos).id.compareTo(ins.id()) > 0) {
                pos++;
            }
            nodes.add(pos, new Node(ins.id(), ins.value()));
            lamport = Math.max(lamport, ins.id().counter());
            return true;
        }
        if (op instanceof Delete del) {
            int idx = indexOf(del.id());
            if (idx < 0) {
                return false;
            }
            nodes.get(idx).deleted = true;
            return true;
        }
        return true;
    }
}
