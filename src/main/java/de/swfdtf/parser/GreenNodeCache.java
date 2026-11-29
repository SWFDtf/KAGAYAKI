package de.swfdtf.parser;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Internierungs-Cache für Green-Elemente ({@code #5224}).
 *
 * <p>Token werden nach (Art, Text), kleine Knoten (höchstens {@link #MAX_INTERNED_CHILDREN} Kinder) nach (Art,
 * Kind-Identitäten) dedupliziert. Da Kinder bereits interniert sind, ist Identitätsgleichheit der Kinder gleich
 * struktureller Gleichheit. Dadurch teilen sich auch neu geparste Bereiche häufige Teilbäume (Namen, Literale,
 * Zeilenumbrüche) mit dem Vorgänger. Ein Cache gehört zu einem Dokument und ist nicht threadsicher.</p>
 */
public final class GreenNodeCache {

    /** Maximale Kinderzahl, bis zu der Knoten interniert werden. */
    public static final int MAX_INTERNED_CHILDREN = 3;

    private final Map<TokenKey, GreenToken> tokens = new HashMap<>();
    private final Map<NodeKey, GreenNode> nodes = new HashMap<>();
    private long hits;
    private long misses;

    /** Erzeugt einen leeren Cache. */
    public GreenNodeCache() {
    }

    /**
     * Liefert das internierte Token zu Art und Text.
     *
     * @param kind Token-Art
     * @param text exakter Text
     * @return interniertes Token
     */
    public GreenToken token(VJavaSyntaxKind kind, String text) {
        TokenKey key = new TokenKey(kind, text);
        GreenToken t = tokens.get(key);
        if (t != null) {
            hits++;
            return t;
        }
        misses++;
        t = new GreenToken(kind, text);
        tokens.put(key, t);
        return t;
    }

    /**
     * Liefert einen (bei wenigen Kindern internierten) Knoten.
     *
     * @param kind     Knotenart
     * @param children Kinder
     * @return Knoten
     */
    public GreenNode node(VJavaSyntaxKind kind, List<GreenElement> children) {
        if (children.size() > MAX_INTERNED_CHILDREN) {
            return new GreenNode(kind, children);
        }
        NodeKey key = new NodeKey(kind, children.toArray(new GreenElement[0]));
        GreenNode n = nodes.get(key);
        if (n != null) {
            hits++;
            return n;
        }
        misses++;
        n = new GreenNode(kind, children);
        nodes.put(key, n);
        return n;
    }

    /**
     * Liefert die Anzahl internierter Elemente.
     *
     * @return Token plus Knoten
     */
    public int size() {
        return tokens.size() + nodes.size();
    }

    /**
     * Liefert die Anzahl der Cache-Treffer.
     *
     * @return Treffer
     */
    public long hits() {
        return hits;
    }

    /**
     * Liefert die Anzahl der Neuanlagen.
     *
     * @return Fehlzugriffe
     */
    public long misses() {
        return misses;
    }

    private record TokenKey(VJavaSyntaxKind kind, String text) {
    }

    private static final class NodeKey {
        private final VJavaSyntaxKind kind;
        private final GreenElement[] children;
        private final int hash;

        NodeKey(VJavaSyntaxKind kind, GreenElement[] children) {
            this.kind = kind;
            this.children = children;
            int h = kind.hashCode();
            for (GreenElement c : children) {
                h = 31 * h + System.identityHashCode(c);
            }
            this.hash = h;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof NodeKey k) || k.kind != kind || k.children.length != children.length) {
                return false;
            }
            for (int i = 0; i < children.length; i++) {
                if (k.children[i] != children[i]) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public int hashCode() {
            return hash;
        }

        @Override
        public String toString() {
            return kind + Arrays.toString(children);
        }
    }
}
