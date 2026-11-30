package de.swfdtf.core;

import java.util.Arrays;
import java.util.Objects;
import java.util.SplittableRandom;

/**
 * Unveränderlicher Piece-Table-Textpuffer ({@code #1224}) für den Studio-Editor.
 *
 * <p>Der Text wird als Folge von Stücken ({@code piece}) über zwei Puffer beschrieben: den unveränderlichen
 * Originalpuffer und einen nur angehängten Add-Puffer. Die Stücke liegen in einem persistenten Treap mit
 * Teilbaum-Aggregaten (Länge, Zeilenumbrüche); jede Änderung ({@link #insert}, {@link #delete}) liefert eine neue
 * Instanz in erwartet {@code O(log n)} und teilt alle unveränderten Knoten mit der Vorgängerversion. Damit sind
 * alte Versionen (Undo-Schnappschüsse) kostenlos und bytegenau erhalten.</p>
 *
 * <p>Der Zeilenstart-Index entsteht aus den Aggregaten und den sortierten {@code '\n'}-Positionen je Puffer:
 * {@link #lineStart(int)} und {@link #lineOfOffset(int)} laufen in {@code O(log n)}. Die Puffer werden zwischen
 * allen Versionen einer Dokumentfamilie geteilt; Instanzen sind daher nicht thread-sicher.</p>
 */
public final class PieceTable {

    /** Gemeinsame Puffer einer Versionsfamilie (Original unveränderlich, Add-Puffer nur angehängt). */
    private static final class Buffers {
        private final String original;
        private final int[] originalLf;
        private final StringBuilder add = new StringBuilder();
        private int[] addLf = new int[64];
        private int addLfCount;
        private final SplittableRandom random = new SplittableRandom(0x6b61676179616b69L);

        Buffers(String original) {
            this.original = original;
            int count = 0;
            for (int i = 0; i < original.length(); i++) {
                if (original.charAt(i) == '\n') {
                    count++;
                }
            }
            originalLf = new int[count];
            int k = 0;
            for (int i = 0; i < original.length(); i++) {
                if (original.charAt(i) == '\n') {
                    originalLf[k++] = i;
                }
            }
        }

        int append(String text) {
            int start = add.length();
            add.append(text);
            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '\n') {
                    if (addLfCount == addLf.length) {
                        addLf = Arrays.copyOf(addLf, addLfCount * 2);
                    }
                    addLf[addLfCount++] = start + i;
                }
            }
            return start;
        }

        CharSequence buffer(boolean isAdd) {
            return isAdd ? add : original;
        }

        int[] lf(boolean isAdd) {
            return isAdd ? addLf : originalLf;
        }

        int lfCount(boolean isAdd) {
            return isAdd ? addLfCount : originalLf.length;
        }

        /** Index des ersten Zeilenumbruchs mit Position {@code >= pos}. */
        int lowerBound(boolean isAdd, int pos) {
            int[] arr = lf(isAdd);
            int lo = 0;
            int hi = lfCount(isAdd);
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (arr[mid] < pos) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            return lo;
        }

        int countLf(boolean isAdd, int start, int len) {
            return lowerBound(isAdd, start + len) - lowerBound(isAdd, start);
        }
    }

    /** Persistenter Treap-Knoten: ein Stück plus Teilbaum-Aggregate. */
    private static final class Node {
        private final boolean isAdd;
        private final int start;
        private final int len;
        private final int lf;
        private final int priority;
        private final Node left;
        private final Node right;
        private final int sumLen;
        private final int sumLf;
        private final int count;

        Node(boolean isAdd, int start, int len, int lf, int priority, Node left, Node right) {
            this.isAdd = isAdd;
            this.start = start;
            this.len = len;
            this.lf = lf;
            this.priority = priority;
            this.left = left;
            this.right = right;
            this.sumLen = len + sumLen(left) + sumLen(right);
            this.sumLf = lf + sumLf(left) + sumLf(right);
            this.count = 1 + count(left) + count(right);
        }

        Node with(Node newLeft, Node newRight) {
            return new Node(isAdd, start, len, lf, priority, newLeft, newRight);
        }
    }

    private final Buffers buffers;
    private final Node root;

    private PieceTable(Buffers buffers, Node root) {
        this.buffers = buffers;
        this.root = root;
    }

    /**
     * Erzeugt einen Puffer mit {@code text} als Originalinhalt.
     *
     * @param text Anfangstext
     * @return neuer Puffer
     */
    public static PieceTable of(String text) {
        Objects.requireNonNull(text, "text");
        Buffers buffers = new Buffers(text);
        Node root = text.isEmpty() ? null
                : new Node(false, 0, text.length(), buffers.originalLf.length, buffers.random.nextInt(), null, null);
        return new PieceTable(buffers, root);
    }

    /**
     * Liefert die Textlänge in {@code char}s.
     *
     * @return Länge
     */
    public int length() {
        return sumLen(root);
    }

    /**
     * Liefert die Zeilenanzahl ({@code '\n'}-Anzahl + 1).
     *
     * @return Zeilenanzahl
     */
    public int lineCount() {
        return sumLf(root) + 1;
    }

    /**
     * Liefert die Anzahl der Stücke (Diagnose).
     *
     * @return Stückzahl
     */
    public int pieceCount() {
        return count(root);
    }

    /**
     * Fügt {@code text} an {@code offset} ein.
     *
     * @param offset Einfügeposition {@code 0..length()}
     * @param text   einzufügender Text
     * @return neue Version
     * @throws IndexOutOfBoundsException bei ungültigem Offset
     */
    public PieceTable insert(int offset, String text) {
        Objects.checkIndex(offset, length() + 1);
        if (text.isEmpty()) {
            return this;
        }
        int start = buffers.append(text);
        Node piece = new Node(true, start, text.length(), buffers.countLf(true, start, text.length()),
                buffers.random.nextInt(), null, null);
        Node[] parts = split(root, offset);
        return new PieceTable(buffers, merge(merge(parts[0], piece), parts[1]));
    }

    /**
     * Löscht {@code length} Zeichen ab {@code offset}.
     *
     * @param offset Startposition
     * @param length Anzahl Zeichen
     * @return neue Version
     * @throws IndexOutOfBoundsException bei ungültigem Bereich
     */
    public PieceTable delete(int offset, int length) {
        Objects.checkFromIndexSize(offset, length, length());
        if (length == 0) {
            return this;
        }
        Node[] a = split(root, offset);
        Node[] b = split(a[1], length);
        return new PieceTable(buffers, merge(a[0], b[1]));
    }

    /**
     * Liefert das Zeichen an {@code offset}.
     *
     * @param offset Position
     * @return Zeichen
     */
    public char charAt(int offset) {
        Objects.checkIndex(offset, length());
        Node n = root;
        int k = offset;
        while (true) {
            int l = sumLen(n.left);
            if (k < l) {
                n = n.left;
            } else if (k < l + n.len) {
                return buffers.buffer(n.isAdd).charAt(n.start + k - l);
            } else {
                k -= l + n.len;
                n = n.right;
            }
        }
    }

    /**
     * Liefert den Text im Bereich {@code [start, end)}.
     *
     * @param start Startposition
     * @param end   exklusives Ende
     * @return Teiltext
     */
    public String substring(int start, int end) {
        Objects.checkFromToIndex(start, end, length());
        StringBuilder sb = new StringBuilder(end - start);
        appendRange(root, start, end, sb);
        return sb.toString();
    }

    /**
     * Liefert den gesamten Text.
     *
     * @return Text
     */
    public String text() {
        return substring(0, length());
    }

    /**
     * Liefert den Offset des Zeilenanfangs (0-basierte Zeile).
     *
     * @param line Zeile {@code 0..lineCount()-1}
     * @return Offset des ersten Zeichens der Zeile
     */
    public int lineStart(int line) {
        Objects.checkIndex(line, lineCount());
        if (line == 0) {
            return 0;
        }
        int k = line;
        int base = 0;
        Node n = root;
        while (true) {
            int leftLf = sumLf(n.left);
            if (k <= leftLf) {
                n = n.left;
            } else if (k <= leftLf + n.lf) {
                int idx = buffers.lowerBound(n.isAdd, n.start) + (k - leftLf) - 1;
                int bufPos = buffers.lf(n.isAdd)[idx];
                return base + sumLen(n.left) + (bufPos - n.start) + 1;
            } else {
                k -= leftLf + n.lf;
                base += sumLen(n.left) + n.len;
                n = n.right;
            }
        }
    }

    /**
     * Liefert die 0-basierte Zeile, in der {@code offset} liegt.
     *
     * @param offset Position {@code 0..length()}
     * @return Zeile
     */
    public int lineOfOffset(int offset) {
        Objects.checkIndex(offset, length() + 1);
        int lines = 0;
        int k = offset;
        Node n = root;
        while (n != null) {
            int l = sumLen(n.left);
            if (k <= l) {
                n = n.left;
            } else if (k <= l + n.len) {
                return lines + sumLf(n.left) + buffers.countLf(n.isAdd, n.start, k - l);
            } else {
                lines += sumLf(n.left) + n.lf;
                k -= l + n.len;
                n = n.right;
            }
        }
        return lines;
    }

    /**
     * Liefert den Inhalt einer Zeile ohne Zeilenumbruch.
     *
     * @param line 0-basierte Zeile
     * @return Zeileninhalt
     */
    public String line(int line) {
        int start = lineStart(line);
        int end = line + 1 < lineCount() ? lineStart(line + 1) - 1 : length();
        return substring(start, end);
    }

    private void appendRange(Node n, int from, int to, StringBuilder sb) {
        if (n == null || from >= to) {
            return;
        }
        int l = sumLen(n.left);
        if (from < l) {
            appendRange(n.left, from, Math.min(to, l), sb);
        }
        int pieceFrom = Math.max(from, l);
        int pieceTo = Math.min(to, l + n.len);
        if (pieceFrom < pieceTo) {
            sb.append(buffers.buffer(n.isAdd), n.start + pieceFrom - l, n.start + pieceTo - l);
        }
        if (to > l + n.len) {
            appendRange(n.right, Math.max(0, from - l - n.len), to - l - n.len, sb);
        }
    }

    /** Teilt den Baum in die ersten {@code k} Zeichen und den Rest (Stücke werden ggf. geteilt). */
    private Node[] split(Node n, int k) {
        if (n == null) {
            return new Node[] {null, null};
        }
        int l = sumLen(n.left);
        if (k <= l) {
            Node[] s = split(n.left, k);
            return new Node[] {s[0], n.with(s[1], n.right)};
        }
        if (k >= l + n.len) {
            Node[] s = split(n.right, k - l - n.len);
            return new Node[] {n.with(n.left, s[0]), s[1]};
        }
        int off = k - l;
        Node head = new Node(n.isAdd, n.start, off, buffers.countLf(n.isAdd, n.start, off),
                n.priority, n.left, null);
        Node tail = new Node(n.isAdd, n.start + off, n.len - off,
                buffers.countLf(n.isAdd, n.start + off, n.len - off), n.priority, null, n.right);
        return new Node[] {head, tail};
    }

    private static Node merge(Node a, Node b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        if (a.priority > b.priority) {
            return a.with(a.left, merge(a.right, b));
        }
        return b.with(merge(a, b.left), b.right);
    }

    private static int sumLen(Node n) {
        return n == null ? 0 : n.sumLen;
    }

    private static int sumLf(Node n) {
        return n == null ? 0 : n.sumLf;
    }

    private static int count(Node n) {
        return n == null ? 0 : n.count;
    }
}
