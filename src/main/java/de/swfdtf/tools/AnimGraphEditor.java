package de.swfdtf.tools;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Visueller Knoteneditor für Animations-Graphen ({@code #4838}): zeigt die Knoten eines
 * {@link AnimGraphDocument} als verschiebbare Kästen (Clips, Blend-Spaces, IK, Zustandsautomaten) mit Verbindungen,
 * erlaubt das Bearbeiten (Knoten verschieben, Übergangsbedingungen, Übergänge, Blend-Stützpunkte, beliebige
 * Änderungen über {@link #edit(Consumer)}) und zeigt eine Live-Vorschau des gewählten Charakters aus dem laufenden
 * {@link AnimGraphLiveHost}. {@link #save()} prüft das Dokument, schreibt es atomar und lädt es im Host nach, ohne
 * dass das Spiel neu gestartet werden muss. Der {@link AnimGraphDebugView} ({@code #4839}) hängt als Kind im Editor.
 *
 * <p>Noch nicht in das {@code StudioWindowController}-Layout eingehängt; das Zeichnen der Verbindungen ist nur
 * kompiliert, nicht visuell geprüft. Neue Knoten entstehen über {@link #edit(Consumer)} mit den
 * {@code add…}-Methoden des Dokuments, nicht über eine Palette.</p>
 */
public final class AnimGraphEditor extends UiNode {

    /** Breite eines Knotenkastens. */
    public static final float NODE_WIDTH = 150.0f;
    /** Höhe eines Knotenkastens. */
    public static final float NODE_HEIGHT = 48.0f;
    /** Breite des Debug-Bereichs rechts. */
    public static final float DEBUG_WIDTH = 280.0f;

    private final AnimGraphDocument document;
    private final Path file;
    private final AnimGraphLiveHost host;
    private final AnimGraphDebugView debugView;
    private final Map<String, TextWidget> boxes = new LinkedHashMap<>();
    private final List<Runnable> savedListeners = new ArrayList<>();
    private String selected;
    private int character;
    private boolean dirty;
    private String dragging;
    private float dragOffsetX;
    private float dragOffsetY;
    private List<String> problems = List.of();

    /**
     * Erzeugt den Editor.
     *
     * @param document bearbeitetes Dokument
     * @param file Datei, in die {@link #save()} schreibt
     * @param host laufender Graph des Spiels (Vorschau, Debug, Nachladen)
     */
    public AnimGraphEditor(AnimGraphDocument document, Path file, AnimGraphLiveHost host) {
        this.document = Objects.requireNonNull(document, "document");
        this.file = Objects.requireNonNull(file, "file");
        this.host = Objects.requireNonNull(host, "host");
        this.debugView = new AnimGraphDebugView(host, 0);
        addChild(debugView);
        rebuildBoxes();
    }

    /**
     * Liefert das Dokument.
     *
     * @return Dokument
     */
    public AnimGraphDocument document() {
        return document;
    }

    /**
     * Liefert den Live-Debugger.
     *
     * @return Viewer
     */
    public AnimGraphDebugView debugView() {
        return debugView;
    }

    /**
     * Gibt an, ob ungespeicherte Änderungen vorliegen.
     *
     * @return {@code true} bei Änderungen
     */
    public boolean isDirty() {
        return dirty;
    }

    /**
     * Liefert die Fehler der letzten Prüfung (nach {@link #save()}).
     *
     * @return Fehlermeldungen
     */
    public List<String> problems() {
        return problems;
    }

    /**
     * Registriert einen Beobachter, der nach jedem erfolgreichen Speichern und Nachladen läuft.
     *
     * @param listener Beobachter
     */
    public void onSaved(Runnable listener) {
        savedListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Wählt einen Knoten.
     *
     * @param nodeId ID oder {@code null}
     */
    public void select(String nodeId) {
        selected = nodeId;
        for (Map.Entry<String, TextWidget> e : boxes.entrySet()) {
            e.getValue().setBorderColorHex(e.getKey().equals(nodeId) ? "#f2cc60" : "#30363d");
        }
    }

    /**
     * Liefert den gewählten Knoten.
     *
     * @return ID oder {@code null}
     */
    public String selectedNode() {
        return selected;
    }

    /**
     * Wählt den Charakter für Vorschau und Debug-Anzeige.
     *
     * @param newCharacter Index
     */
    public void selectCharacter(int newCharacter) {
        character = newCharacter;
        debugView.selectCharacter(newCharacter);
    }

    /**
     * Liefert den gewählten Charakter.
     *
     * @return Index
     */
    public int selectedCharacter() {
        return character;
    }

    /**
     * Liefert die Gelenkpositionen des gewählten Charakters im Modellraum (Live-Vorschau).
     *
     * @return {@code x,y,z} je Bone
     */
    public float[] previewJoints() {
        return host.jointPositions(character);
    }

    /**
     * Wendet eine Änderung auf das Dokument an und baut die Kästen neu auf.
     *
     * @param change Änderung
     */
    public void edit(Consumer<AnimGraphDocument> change) {
        change.accept(document);
        dirty = true;
        rebuildBoxes();
        layout(getBounds());
    }

    /**
     * Ändert eine Bedingung eines Übergangs.
     *
     * @param machine Knoten-ID des Automaten
     * @param transition Index des Übergangs
     * @param condition Index der Bedingung
     * @param parameter Parametername
     * @param op Operator
     * @param value Vergleichswert
     */
    public void setCondition(String machine, int transition, int condition, String parameter,
                             AnimGraphDocument.Op op, float value) {
        edit(doc -> {
            AnimGraphDocument.Condition c = doc.node(machine).transitions.get(transition).conditions.get(condition);
            c.parameter = parameter;
            c.op = op;
            c.value = value;
        });
    }

    /**
     * Fügt einen Übergang hinzu.
     *
     * @param machine Knoten-ID des Automaten
     * @param from Quellzustand oder {@code *}
     * @param to Zielzustand
     * @param conditions Bedingungen
     */
    public void addTransition(String machine, String from, String to, AnimGraphDocument.Condition... conditions) {
        edit(doc -> {
            AnimGraphDocument.Transition t = new AnimGraphDocument.Transition(from, to);
            t.conditions.addAll(List.of(conditions));
            doc.node(machine).transitions.add(t);
        });
    }

    /**
     * Verschiebt einen Knoten.
     *
     * @param nodeId ID
     * @param x neue X-Position im Editor
     * @param y neue Y-Position im Editor
     */
    public void moveNode(String nodeId, double x, double y) {
        edit(doc -> {
            doc.node(nodeId).x = x;
            doc.node(nodeId).y = y;
        });
    }

    /**
     * Liefert die Fläche eines Knotenkastens.
     *
     * @param nodeId ID
     * @return Rechteck oder {@code null}
     */
    public Rect2f nodeBounds(String nodeId) {
        TextWidget box = boxes.get(nodeId);
        return box == null ? null : box.getBounds();
    }

    /**
     * Prüft das Dokument gegen den Host, schreibt die Datei atomar und lädt den Graphen im laufenden Spiel nach.
     *
     * @return {@code true}, wenn gespeichert und nachgeladen wurde; sonst stehen die Fehler in {@link #problems()}
     * @throws IOException bei Schreibfehlern
     */
    public boolean save() throws IOException {
        problems = host.validate(document);
        if (!problems.isEmpty()) {
            return false;
        }
        document.save(file);
        if (!host.reload(file)) {
            problems = List.of(String.valueOf(host.lastError()));
            return false;
        }
        dirty = false;
        for (Runnable l : savedListeners) {
            l.run();
        }
        return true;
    }

    private void rebuildBoxes() {
        List<UiNode> keep = new ArrayList<>();
        keep.add(debugView);
        clearChildren();
        boxes.clear();
        for (AnimGraphDocument.Node n : document.nodes) {
            TextWidget box = new TextWidget(label(n).replace("[", "[["));
            box.setFontSize(13.0f);
            box.setBackgroundColorHex("#161b22");
            box.setBorderColorHex(n.id.equals(selected) ? "#f2cc60" : "#30363d");
            box.setBorderThickness(2.0f);
            box.setCornerRadius(6.0f);
            box.setPadding(6.0f);
            boxes.put(n.id, box);
            addChild(box);
        }
        for (UiNode k : keep) {
            addChild(k);
        }
    }

    private static String label(AnimGraphDocument.Node n) {
        return switch (n.kind) {
            case CLIP -> n.id + " (Clip " + n.clip + ")";
            case BLEND_SPACE -> n.id + " (Blend " + n.parameter + ")";
            case IK -> n.id + " (IK " + n.endBone + ")";
            case STATE_MACHINE -> n.id + " (" + n.states.size() + " Zustände)";
        };
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        for (AnimGraphDocument.Node n : document.nodes) {
            boxes.get(n.id).layout(new Rect2f(area.x() + (float) n.x, area.y() + (float) n.y, NODE_WIDTH,
                    NODE_HEIGHT));
        }
        debugView.layout(new Rect2f(area.right() - DEBUG_WIDTH, area.y(), DEBUG_WIDTH, area.height()));
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        List<String> ids = new ArrayList<>(boxes.keySet());
        for (int i = ids.size() - 1; i >= 0; i--) {
            Rect2f b = boxes.get(ids.get(i)).getBounds();
            if (b.contains(lx, ly)) {
                select(ids.get(i));
                dragging = ids.get(i);
                dragOffsetX = lx - b.x();
                dragOffsetY = ly - b.y();
                return true;
            }
        }
        select(null);
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragging != null) {
            Rect2f area = getContentBounds();
            AnimGraphDocument.Node n = document.node(dragging);
            n.x = Math.max(0.0, lx - dragOffsetX - area.x());
            n.y = Math.max(0.0, ly - dragOffsetY - area.y());
            dirty = true;
            boxes.get(dragging).layout(new Rect2f(area.x() + (float) n.x, area.y() + (float) n.y, NODE_WIDTH,
                    NODE_HEIGHT));
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean wasDragging = dragging != null;
        dragging = null;
        return wasDragging;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        for (AnimGraphDocument.Node n : document.nodes) {
            List<String> inputs = new ArrayList<>();
            n.entries.forEach(e -> inputs.add(e.node));
            n.states.forEach(s -> inputs.add(s.node));
            if (n.input != null) {
                inputs.add(n.input);
            }
            Rect2f to = boxes.get(n.id).getBounds();
            for (String in : inputs) {
                TextWidget from = boxes.get(in);
                if (from == null) {
                    continue;
                }
                Rect2f f = from.getBounds();
                float x0 = f.right();
                float y0 = f.y() + f.height() / 2;
                float x1 = to.x();
                float y1 = to.y() + to.height() / 2;
                float mid = (x0 + x1) / 2;
                pipeline.drawRoundedRect(Math.min(x0, mid), y0 - 1, Math.abs(mid - x0), 2, 0, 0.55f, 0.6f, 0.65f, 1f);
                pipeline.drawRoundedRect(mid - 1, Math.min(y0, y1), 2, Math.abs(y1 - y0), 0, 0.55f, 0.6f, 0.65f, 1f);
                pipeline.drawRoundedRect(Math.min(mid, x1), y1 - 1, Math.abs(x1 - mid), 2, 0, 0.55f, 0.6f, 0.65f, 1f);
            }
        }
    }
}
