package de.swfdtf.ui;

import java.util.Objects;

/**
 * Binäre Teilung des Docking-Baums ({@code #1222}) mit stufenlosem Teilungsverhältnis.
 */
public final class SplitNode extends DockNode {

    /** Teilungsrichtung. */
    public enum Orientation {
        /** Kinder nebeneinander (vertikaler Splitter-Griff). */
        HORIZONTAL,
        /** Kinder übereinander (horizontaler Splitter-Griff). */
        VERTICAL
    }

    private final Orientation orientation;
    private double ratio;
    private DockNode first;
    private DockNode second;

    /**
     * Erzeugt eine Teilung.
     *
     * @param id          Knoten-ID
     * @param orientation Richtung
     * @param ratio       Anteil des ersten Kindes am verfügbaren Platz ({@code 0..1})
     * @param first       erstes Kind (links bzw. oben)
     * @param second      zweites Kind (rechts bzw. unten)
     */
    public SplitNode(String id, Orientation orientation, double ratio, DockNode first, DockNode second) {
        super(id);
        this.orientation = Objects.requireNonNull(orientation, "orientation");
        setRatio(ratio);
        this.first = Objects.requireNonNull(first, "first");
        this.second = Objects.requireNonNull(second, "second");
    }

    /**
     * Liefert die Richtung.
     *
     * @return Richtung
     */
    public Orientation orientation() {
        return orientation;
    }

    /**
     * Liefert das Teilungsverhältnis.
     *
     * @return Anteil des ersten Kindes
     */
    public double ratio() {
        return ratio;
    }

    /**
     * Setzt das Teilungsverhältnis stufenlos.
     *
     * @param ratio Anteil {@code 0..1}
     */
    public void setRatio(double ratio) {
        if (!(ratio >= 0.0 && ratio <= 1.0)) {
            throw new IllegalArgumentException("ratio muss in [0,1] liegen: " + ratio);
        }
        this.ratio = ratio;
    }

    /**
     * Liefert das erste Kind.
     *
     * @return erstes Kind
     */
    public DockNode first() {
        return first;
    }

    /**
     * Liefert das zweite Kind.
     *
     * @return zweites Kind
     */
    public DockNode second() {
        return second;
    }

    void replaceChild(DockNode oldChild, DockNode newChild) {
        if (first == oldChild) {
            first = newChild;
        } else if (second == oldChild) {
            second = newChild;
        } else {
            throw new IllegalArgumentException("Kein Kind: " + oldChild.id());
        }
    }

    @Override
    public int minWidth(int splitterThickness) {
        return orientation == Orientation.HORIZONTAL
                ? first.minWidth(splitterThickness) + splitterThickness + second.minWidth(splitterThickness)
                : Math.max(first.minWidth(splitterThickness), second.minWidth(splitterThickness));
    }

    @Override
    public int minHeight(int splitterThickness) {
        return orientation == Orientation.VERTICAL
                ? first.minHeight(splitterThickness) + splitterThickness + second.minHeight(splitterThickness)
                : Math.max(first.minHeight(splitterThickness), second.minHeight(splitterThickness));
    }

    @Override
    public int depth() {
        return 1 + Math.max(first.depth(), second.depth());
    }
}
