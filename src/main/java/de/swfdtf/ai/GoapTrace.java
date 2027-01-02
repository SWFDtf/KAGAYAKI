package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.List;

/**
 * Protokoll einer GOAP-Suche für den Plan-Debugger ({@code #4460}). Ein Protokoll gehört zu genau einer Suche.
 */
public final class GoapTrace {

    /**
     * Erzeugter Suchknoten.
     *
     * @param id     Nummer, {@code 0} = Wurzel
     * @param parent Nummer des Vorgängers, {@code -1} bei der Wurzel
     * @param action Aktion, die zum Knoten führt, leer bei der Wurzel
     * @param g      Kosten bis hier
     * @param h      geschätzte Restkosten
     */
    public record Node(int id, int parent, String action, int g, int h) {

        /**
         * Bewertung {@code g + h}.
         *
         * @return f
         */
        public int f() {
            return g + h;
        }
    }

    /**
     * Verworfener Pfad.
     *
     * @param parent     Knoten, an dem die Aktion verworfen wurde
     * @param action     Aktion
     * @param missing    Nummern der unerfüllten oder widersprüchlichen Fakten, leer beim Prozedural-Check
     * @param procedural {@code true}, wenn der Prozedural-Check abgelehnt hat
     */
    public record Rejection(int parent, String action, List<Integer> missing, boolean procedural) {

        /**
         * Kopiert die Liste.
         */
        public Rejection {
            missing = List.copyOf(missing);
        }
    }

    private final List<Node> nodes = new ArrayList<>();
    private final List<Rejection> rejections = new ArrayList<>();
    private final List<Integer> path = new ArrayList<>();

    /**
     * Leeres Protokoll.
     */
    public GoapTrace() {
    }

    /**
     * Alle erzeugten Knoten.
     *
     * @return Knoten, Index = Nummer
     */
    public List<Node> nodes() {
        return List.copyOf(nodes);
    }

    /**
     * Alle verworfenen Pfade.
     *
     * @return Verwerfungen
     */
    public List<Rejection> rejections() {
        return List.copyOf(rejections);
    }

    /**
     * Knoten des gewählten Minimalpfads von der Wurzel zum Ziel; leer, wenn kein Plan gefunden wurde.
     *
     * @return Knotennummern
     */
    public List<Integer> path() {
        return List.copyOf(path);
    }

    int add(int parent, String action, int g, int h) {
        nodes.add(new Node(nodes.size(), parent, action, g, h));
        return nodes.size() - 1;
    }

    void reject(int parent, String action, List<Integer> missing, boolean procedural) {
        rejections.add(new Rejection(parent, action, missing, procedural));
    }

    void choose(int goal) {
        for (int id = goal; id >= 0; id = nodes.get(id).parent()) {
            path.add(0, id);
        }
    }
}
