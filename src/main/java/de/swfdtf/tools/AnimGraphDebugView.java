package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Bar;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Live-Debugger des Animations-Graph-Editors ({@code #4839}): zeigt für einen gewählten Charakter in Echtzeit die
 * aktiven Zustände jedes Automaten, den Fortschritt laufender Übergänge und je Clip einen Gewichtsbalken mit dem
 * effektiven Gewicht an der Ausgabepose.
 *
 * <p>Die Werte stammen aus {@link AnimGraphLiveHost#debugFrame(int)} (konsistent zum letzten Tick) und werden nach
 * derselben Auswertungsregel berechnet wie die Laufzeit ({@code AnimGraphDocument.Compiled#clipWeights}). Der Viewer
 * aktualisiert sich in {@link #update(double)}; {@link #refresh()} erzwingt es.</p>
 */
public final class AnimGraphDebugView extends UiNode {

    private static final float ROW_HEIGHT = 22.0f;

    private final AnimGraphLiveHost host;
    private int character;
    private long shownTick = -1;
    private int shownGeneration = -1;
    private AnimGraphLiveHost.DebugFrame frame;
    private final Map<String, Bar> clipBars = new LinkedHashMap<>();
    private final Map<String, TextWidget> clipLabels = new LinkedHashMap<>();
    private final Map<String, TextWidget> machineLabels = new LinkedHashMap<>();
    private final Map<String, Bar> machineBars = new LinkedHashMap<>();

    /**
     * Erzeugt den Viewer.
     *
     * @param host laufender Graph
     * @param character beobachteter Charakter
     */
    public AnimGraphDebugView(AnimGraphLiveHost host, int character) {
        this.host = Objects.requireNonNull(host, "host");
        this.character = character;
        refresh();
    }

    /**
     * Wählt den beobachteten Charakter.
     *
     * @param newCharacter Charakterindex
     */
    public void selectCharacter(int newCharacter) {
        character = newCharacter;
        refresh();
    }

    /**
     * Liefert den beobachteten Charakter.
     *
     * @return Index
     */
    public int character() {
        return character;
    }

    /**
     * Liefert den Gewichtsbalken eines Clip-Knotens.
     *
     * @param clipNodeId Knoten-ID
     * @return Balken oder {@code null}
     */
    public Bar clipBar(String clipNodeId) {
        return clipBars.get(clipNodeId);
    }

    /**
     * Liefert alle Clip-Knoten-IDs mit Balken.
     *
     * @return IDs
     */
    public List<String> clipIds() {
        return new ArrayList<>(clipBars.keySet());
    }

    /**
     * Liefert den Fortschrittsbalken der Überblendung eines Automaten.
     *
     * @param machineId Knoten-ID des Automaten
     * @return Balken oder {@code null}
     */
    public Bar transitionBar(String machineId) {
        return machineBars.get(machineId);
    }

    /**
     * Liefert die Textzeile eines Automaten ({@code loco: Idle -> Move 63 %}).
     *
     * @param machineId Knoten-ID
     * @return Text oder {@code null}
     */
    public String machineText(String machineId) {
        TextWidget label = machineLabels.get(machineId);
        return label == null ? null : label.getSourceText();
    }

    /**
     * Liefert die zuletzt angezeigte Momentaufnahme.
     *
     * @return Momentaufnahme
     */
    public AnimGraphLiveHost.DebugFrame frame() {
        return frame;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        refresh();
    }

    /** Liest die Momentaufnahme und aktualisiert Balken und Texte; baut die Widgets bei neuem Graphen auf. */
    public void refresh() {
        AnimGraphLiveHost.DebugFrame next = host.debugFrame(character);
        if (next.generation() != shownGeneration) {
            rebuild(next);
        }
        frame = next;
        shownTick = next.tick();
        for (Map.Entry<String, Float> e : next.clipWeights().entrySet()) {
            Bar bar = clipBars.get(e.getKey());
            if (bar != null) {
                bar.setValue(e.getValue());
                clipLabels.get(e.getKey()).setText(e.getKey() + String.format(Locale.ROOT, " %.3f", e.getValue()));
            }
        }
        for (AnimGraphDocument.MachineState m : next.machines()) {
            String text = m.previous() == null ? m.machine() + ": " + m.current()
                    : m.machine() + ": " + m.previous() + " -> " + m.current() + " " + Math.round(m.progress() * 100)
                    + " %";
            machineLabels.get(m.machine()).setText(text.replace("[", "[["));
            machineBars.get(m.machine()).setValue(m.progress());
        }
    }

    /**
     * Liefert den Tick der angezeigten Werte.
     *
     * @return Tick
     */
    public long shownTick() {
        return shownTick;
    }

    private void rebuild(AnimGraphLiveHost.DebugFrame next) {
        clearChildren();
        clipBars.clear();
        clipLabels.clear();
        machineLabels.clear();
        machineBars.clear();
        for (AnimGraphDocument.MachineState m : next.machines()) {
            TextWidget label = new TextWidget(m.machine());
            label.setFontSize(14.0f);
            Bar bar = new Bar(1.0f, 1.0f);
            machineLabels.put(m.machine(), label);
            machineBars.put(m.machine(), bar);
            addChild(label);
            addChild(bar);
        }
        for (String id : next.clipWeights().keySet()) {
            TextWidget label = new TextWidget(id);
            label.setFontSize(14.0f);
            Bar bar = new Bar(0.0f, 1.0f);
            clipLabels.put(id, label);
            clipBars.put(id, bar);
            addChild(label);
            addChild(bar);
        }
        shownGeneration = next.generation();
        layout(getBounds());
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        float y = area.y();
        for (UiNode child : getChildren()) {
            child.layout(new Rect2f(area.x(), y, area.width(), ROW_HEIGHT));
            y += ROW_HEIGHT + 2.0f;
        }
    }
}
