package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.SwitchScanEngine;
import de.swfdtf.graphics.SceneLayer;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Ein-Tasten-Bedienung ({@code #1881}): Gruppen (gemeinsamer Container) und darin Steuerelemente werden im Takt
 * durchlaufen; ein Druck wählt. Dialoge erhalten ein Ziel „Weiter“, modale Screens ein Ziel „Zurück“, Regler
 * „weniger/mehr“, offene Auswahlfelder „hoch/runter“. Die Auswahl wird zusätzlich oben links angeschrieben, weil
 * Gruppen, „Weiter“ und „Zurück“ keinen eigenen Fokusrahmen haben. Freie Texteingabe ist nicht abgedeckt.
 */
public final class SwitchScanningNavigator {

    private final ScreenManager screens;
    private final SwitchScanEngine engine;
    private final int key;
    private final Map<String, UiNode> nodes = new LinkedHashMap<>();
    private String signature = "";
    private UiNode highlighted;
    private final TextWidget hintText = new TextWidget("").setDropShadow(true);
    private final Screen hint = new Screen("switch_scan_hint", SceneLayer.Z_TOAST + 1, false);

    /**
     * Erzeugt den Navigator und reserviert die Taste.
     *
     * @param screens Screen-Stack
     * @param glfwKey die einzige Eingabetaste
     * @param intervalSeconds Taktintervall
     */
    public SwitchScanningNavigator(ScreenManager screens, int glfwKey, double intervalSeconds) {
        this.screens = Objects.requireNonNull(screens, "screens");
        this.key = glfwKey;
        this.engine = new SwitchScanEngine(SwitchScanEngine.Config.builder()
                .scanIntervalSeconds(intervalSeconds).loopLimit(2).pauseSlotEnabled(false).build());
        screens.setReservedKey(glfwKey);
        hintText.setPadding(16.0f, 8.0f, 16.0f, 8.0f);
        hint.setRoot(hintText);
    }

    /** Gibt die Taste wieder frei und entfernt Hervorhebung und Anzeige. */
    public void close() {
        if (highlighted != null) {
            highlighted.setFocused(false);
            highlighted = null;
        }
        screens.setReservedKey(-1);
        screens.hideScreenImmediate(hint.getName());
    }

    /**
     * Treibt Takt und Taste; je Frame nach {@link ScreenManager#update} aufrufen.
     *
     * @param dt Sekunden
     * @param input Eingabe
     */
    public void update(double dt, InputManager input) {
        refresh();
        // Die Engine führt die Aktion des gewählten Ziels selbst aus.
        engine.update(dt, input.isKeyDown(key));
        highlight();
    }

    /**
     * Beschriftung des hervorgehobenen Einzelziels.
     *
     * @return ID oder leer während der Gruppenwahl
     */
    public String highlightedId() {
        SwitchScanEngine.ScanTarget t = engine.highlightedTarget();
        return t == null ? "" : t.id();
    }

    /**
     * Beschriftungen der hervorgehobenen Gruppe.
     *
     * @return Beschriftungen
     */
    public List<String> highlightedGroup() {
        SwitchScanEngine.ScanRow row = engine.highlightedRow();
        return row == null ? List.of() : row.items().stream().map(SwitchScanEngine.ScanTarget::label).toList();
    }

    /**
     * Beschriftung des hervorgehobenen Einzelziels.
     *
     * @return Text oder leer
     */
    public String highlightedLabel() {
        SwitchScanEngine.ScanTarget t = engine.highlightedTarget();
        return t == null ? "" : t.label();
    }

    private void highlight() {
        String shown = highlightedLabel().isEmpty() ? String.join(" · ", highlightedGroup()) : highlightedLabel();
        String literal = shown.replace("{", "{{").replace("[", "[[");
        if (!literal.equals(hintText.getSourceText())) {
            hintText.setText(literal);
        }
        if (screens.getScreen(hint.getName()) != hint || !hint.isVisible()) {
            screens.showScreen(hint);
        }
        SwitchScanEngine.ScanTarget t = engine.highlightedTarget();
        UiNode next = t == null ? null : nodes.get(t.id());
        if (highlighted != null && highlighted != next) {
            highlighted.setFocused(false);
        }
        highlighted = next;
        if (next != null) {
            next.setFocused(true);
        }
    }

    private void press(UiNode node, int glfwKey) {
        node.setFocused(true);
        if (node instanceof HoldDeleteButton hold) {
            hold.click();
        } else {
            node.dispatchKeyPressed(glfwKey, 0);
        }
        node.setFocused(false);
        highlighted = null;
        engine.setGraph(SwitchScanEngine.FocusGraph.matrix(List.of()));
        signature = "";
    }

    private void refresh() {
        Map<Object, List<SwitchScanEngine.ScanTarget>> groups = new LinkedHashMap<>();
        nodes.clear();
        StringBuilder sig = new StringBuilder();
        List<Screen> eligible = screens.getInputEligibleScreensTopDown();
        for (Screen s : eligible) {
            if (s instanceof AdvDialogueScreen adv) {
                add(groups, sig, s, "advance", "Weiter", adv::handlePrimaryAdvance);
            } else if (s instanceof NvlDialogueScreen nvl) {
                add(groups, sig, s, "advance", "Weiter", nvl::handlePrimaryAdvance);
            } else if (s instanceof BubbleDialogueScreen bubble) {
                add(groups, sig, s, "advance", "Weiter", bubble::handlePrimaryAdvance);
            }
            if (s.getRoot() != null) {
                collect(s.getRoot(), groups, sig);
            }
        }
        Screen modal = screens.getTopModalScreen();
        if (modal != null && !MainMenuScreen.SCREEN_NAME.equals(modal.getName())) {
            add(groups, sig, modal.getName(), "back:" + modal.getName(), "Zurück",
                    () -> screens.hideScreen(modal.getName()));
        }
        if (!sig.toString().equals(signature)) {
            signature = sig.toString();
            List<SwitchScanEngine.ScanRow> rows = new ArrayList<>();
            groups.values().forEach(items -> rows.add(new SwitchScanEngine.ScanRow("g" + rows.size(), items)));
            engine.setGraph(SwitchScanEngine.FocusGraph.matrix(rows));
        }
    }

    private void collect(UiNode node, Map<Object, List<SwitchScanEngine.ScanTarget>> groups, StringBuilder sig) {
        if (!node.isVisible() || !node.isEnabled()) {
            return;
        }
        if (node.isFocusable()) {
            Object group = node.getParent() != null ? node.getParent() : node;
            String id = "n" + System.identityHashCode(node);
            String label = node instanceof TextButton b ? b.getText() : node.getClass().getSimpleName();
            if (node instanceof Slider) {
                addNode(groups, sig, node, id + "-", label + " weniger", node, GLFW.GLFW_KEY_LEFT);
                addNode(groups, sig, node, id + "+", label + " mehr", node, GLFW.GLFW_KEY_RIGHT);
            } else {
                addNode(groups, sig, group, id, label, node, GLFW.GLFW_KEY_ENTER);
                if (node instanceof SelectBox box && box.isExpanded()) {
                    addNode(groups, sig, group, id + "u", "hoch", node, GLFW.GLFW_KEY_UP);
                    addNode(groups, sig, group, id + "d", "runter", node, GLFW.GLFW_KEY_DOWN);
                }
            }
        }
        node.getChildren().forEach(child -> collect(child, groups, sig));
    }

    private void addNode(Map<Object, List<SwitchScanEngine.ScanTarget>> groups, StringBuilder sig, Object group,
                         String id, String label, UiNode node, int glfwKey) {
        nodes.put(id, node);
        add(groups, sig, group, id, label, () -> press(node, glfwKey));
    }

    private static void add(Map<Object, List<SwitchScanEngine.ScanTarget>> groups, StringBuilder sig, Object group,
                            String id, String label, Runnable action) {
        List<SwitchScanEngine.ScanTarget> items = groups.computeIfAbsent(group, ignored -> new ArrayList<>());
        items.add(new SwitchScanEngine.ScanTarget(id, label, groups.size() - 1, items.size(), true, action));
        sig.append(id).append('|');
    }
}
