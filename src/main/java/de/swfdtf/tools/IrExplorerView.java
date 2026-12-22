package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.HBox;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;
import de.swfdtf.ui.Viewport;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Studio-Ansicht „KIR-Explorer“ ({@code #5305}): zeigt die KIR einer Funktion vor und nach dem gewählten Pass als
 * zeilenweisen Diff. Entfernte Zeilen beginnen mit {@code -} und sind rot, neue beginnen mit {@code +} und sind
 * grün; unveränderte Zeilen beginnen mit zwei Leerzeichen.
 *
 * <p>Die Pipeline läuft einmal im Konstruktor; die Auswahl eines Passes zeigt nur dessen Zwischenstände.</p>
 */
public final class IrExplorerView extends VBox {

    private static final float BUTTON_HEIGHT = 36.0f;
    private static final float FONT_SIZE = 14.0f;

    /** Art einer Diff-Zeile. */
    public enum Kind {
        /** Unverändert. */
        SAME,
        /** Nur vor dem Pass vorhanden. */
        REMOVED,
        /** Nur nach dem Pass vorhanden. */
        ADDED
    }

    /**
     * Eine Zeile des Diffs.
     *
     * @param kind Art
     * @param text KIR-Zeile ohne Präfix
     */
    public record DiffLine(Kind kind, String text) {
    }

    private final KagayakiIr.Module module;
    private final IrPassManager.Result result;
    private final int passCount;
    private final List<TextButton> passButtons = new ArrayList<>();
    private final TextButton functionButton;
    private final VBox lineBox = new VBox();
    private int function;
    private int pass;
    private List<DiffLine> lines = List.of();

    /**
     * Führt die konfigurierte Pipeline aus und zeigt den ersten Pass der ersten Funktion.
     *
     * @param manager konfigurierter Passmanager
     * @param module  KIR-Modul
     * @throws IllegalArgumentException bei leerer Pipeline oder leerem Modul
     */
    public IrExplorerView(IrPassManager manager, KagayakiIr.Module module) {
        this.module = Objects.requireNonNull(module, "module");
        this.passCount = manager.pipeline().size();
        if (passCount == 0 || module.functions().isEmpty()) {
            throw new IllegalArgumentException("KIR-Explorer braucht mindestens einen Pass und eine Funktion");
        }
        this.result = manager.run(module);
        setSpacing(8.0f);
        setFillWidth(true);
        functionButton = button("", () -> selectFunction((function + 1) % module.functions().size()));
        addChild(functionButton);
        HBox passes = new HBox();
        passes.setSpacing(8.0f);
        passes.setPreferredHeight(BUTTON_HEIGHT);
        for (int i = 0; i < passCount; i++) {
            int index = i;
            TextButton b = button((i + 1) + ". " + manager.pipeline().get(i), () -> selectPass(index));
            passButtons.add(b);
            passes.addChild(b);
        }
        addChild(passes);
        lineBox.setSpacing(2.0f);
        addChild(lineBox);
        refresh();
    }

    /**
     * Wählt einen Pass.
     *
     * @param index Position in der Pipeline
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public void selectPass(int index) {
        pass = Objects.checkIndex(index, passCount);
        refresh();
    }

    /**
     * Wählt eine Funktion.
     *
     * @param index Position im Modul
     * @throws IndexOutOfBoundsException bei ungültigem Index
     */
    public void selectFunction(int index) {
        function = Objects.checkIndex(index, module.functions().size());
        refresh();
    }

    /**
     * Liefert die angezeigten Diff-Zeilen.
     *
     * @return Zeilen des gewählten Passes
     */
    public List<DiffLine> lines() {
        return lines;
    }

    /**
     * Liefert die Pass-Knöpfe in Pipeline-Reihenfolge.
     *
     * @return Knöpfe
     */
    public List<TextButton> passButtons() {
        return List.copyOf(passButtons);
    }

    /**
     * Liefert die Zeilen-Widgets.
     *
     * @return Widgets in Anzeigereihenfolge
     */
    public List<UiNode> lineWidgets() {
        return List.copyOf(lineBox.getChildren());
    }

    /**
     * Zeilenweiser Diff über die längste gemeinsame Teilfolge; bei Gleichstand stehen Entfernungen zuerst.
     *
     * @param before alte Zeilen
     * @param after  neue Zeilen
     * @return Diff, dessen {@code SAME}+{@code REMOVED} die alten und {@code SAME}+{@code ADDED} die neuen Zeilen sind
     */
    public static List<DiffLine> diff(List<String> before, List<String> after) {
        int n = before.size();
        int m = after.size();
        int[][] lcs = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                lcs[i][j] = before.get(i).equals(after.get(j)) ? lcs[i + 1][j + 1] + 1
                        : Math.max(lcs[i + 1][j], lcs[i][j + 1]);
            }
        }
        List<DiffLine> out = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < n || j < m) {
            if (i < n && j < m && before.get(i).equals(after.get(j))) {
                out.add(new DiffLine(Kind.SAME, before.get(i++)));
                j++;
            } else if (i < n && (j == m || lcs[i + 1][j] >= lcs[i][j + 1])) {
                out.add(new DiffLine(Kind.REMOVED, before.get(i++)));
            } else {
                out.add(new DiffLine(Kind.ADDED, after.get(j++)));
            }
        }
        return out;
    }

    /**
     * Liefert die KIR-Textzeilen einer einzelnen Funktion (ohne Modulkopf).
     *
     * @param sourceFile Quelldatei des Moduls
     * @param function   Funktion
     * @return Zeilen ab {@code fn}
     */
    public static List<String> printLines(String sourceFile, KagayakiIr.Function function) {
        List<String> all = KagayakiIr.print(new KagayakiIr.Module("m", sourceFile, List.of(function)))
                .lines().toList();
        int start = 0;
        while (!all.get(start).startsWith("fn ")) {
            start++;
        }
        return all.subList(start, all.size());
    }

    /**
     * Senkt das Skript im Editor nach KIR. Beginnt es mit {@code module}, ist es vJava-Kernsprache und der
     * Editorinhalt wird gesenkt. Sonst ist es ein Visual-Novel-Skript: Einstieg ist das Label dieser Datei unter
     * dem Cursor (davor: das erste); weil Label aus dem Projekt gelesen werden, muss die Datei gespeichert sein.
     *
     * @param file        aktive Datei
     * @param source      aktueller Editorinhalt
     * @param projectRoot Projektwurzel
     * @param cursorLine  1-basierte Cursorzeile
     * @return KIR-Modul
     * @throws IOException      bei Lesefehlern
     * @throws RuntimeException wenn das Skript nicht gesenkt werden kann
     */
    public static KagayakiIr.Module load(Path file, String source, Path projectRoot, int cursorLine)
            throws IOException {
        boolean core = source.lines().map(String::strip).filter(l -> !l.isEmpty() && !l.startsWith("#"))
                .findFirst().filter(l -> l.startsWith("module ")).isPresent();
        if (core) {
            return IrLowering.lowerSource(file.getFileName().toString(), source);
        }
        String saved = Files.readString(file, StandardCharsets.UTF_8);
        if (!saved.replace("\r\n", "\n").equals(source.replace("\r\n", "\n"))) {
            throw new IllegalStateException("Ungespeicherte Änderungen: Skript zuerst speichern");
        }
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectRoot);
        Path active = file.toAbsolutePath().normalize();
        List<VJavaAst.LabelNode> labels = project.labels().values().stream()
                .filter(l -> active.endsWith(Path.of(l.sourceFile()).normalize()))
                .sorted(Comparator.comparingInt(VJavaAst.LabelNode::lineNumber))
                .toList();
        if (labels.isEmpty()) {
            throw new IllegalStateException("Kein Label in " + file.getFileName());
        }
        VJavaAst.LabelNode entry = labels.get(0);
        for (VJavaAst.LabelNode label : labels) {
            if (label.lineNumber() <= cursorLine) {
                entry = label;
            }
        }
        return IrLowering.lowerScript(project, entry.name()).module();
    }

    /**
     * Baut das modale Studio-Overlay um eine Ansicht.
     *
     * @param name  Screen-Name
     * @param view  Explorer
     * @param close Aktion für „Schließen“
     * @return unsichtbarer Screen
     */
    public static Screen overlay(String name, IrExplorerView view, Runnable close) {
        Frame backdrop = new Frame();
        backdrop.setBackgroundColorHex(ThemePalette.PANEL_GLASS).setPadding(200.0f, 60.0f);
        Frame card = new Frame();
        card.setBackgroundColorHex(ThemePalette.PANEL_SURFACE).setBorderColorHex(ThemePalette.ACCENT_IDLE)
                .setBorderThickness(1.5f).setCornerRadius(10.0f).setPadding(24.0f);
        VBox content = new VBox();
        content.setSpacing(12.0f).setFillWidth(true);
        content.addChild(button("Schließen (Esc)", close));
        Viewport scroll = new Viewport();
        scroll.setPreferredSize(1440.0f, 840.0f);
        scroll.addChild(view);
        content.addChild(scroll);
        card.addChild(content);
        backdrop.addChild(card);
        Screen screen = new Screen(name, 870, true);
        screen.setRoot(backdrop);
        screen.setVisible(false);
        screen.addKeyBinding(GLFW.GLFW_KEY_ESCAPE, close);
        return screen;
    }

    private void refresh() {
        IrPassManager.Step step = result.steps().get(pass * module.functions().size() + function);
        lines = List.copyOf(diff(printLines(module.sourceFile(), step.before()),
                printLines(module.sourceFile(), step.after())));
        functionButton.setText("Funktion: " + step.before().name());
        for (int i = 0; i < passButtons.size(); i++) {
            passButtons.get(i).setBackgroundColorHex(i == pass ? ThemePalette.ACCENT_IDLE : ThemePalette.ELEVATED);
        }
        for (UiNode child : List.copyOf(lineBox.getChildren())) {
            lineBox.removeChild(child);
        }
        for (DiffLine line : lines) {
            String prefix = switch (line.kind()) {
                case SAME -> "  ";
                case REMOVED -> "- ";
                case ADDED -> "+ ";
            };
            String color = switch (line.kind()) {
                case SAME -> ThemePalette.TEXT_MUTED;
                case REMOVED -> ThemePalette.ERROR;
                case ADDED -> ThemePalette.SUCCESS;
            };
            // "[" und "{" sind in TextWidgets Markup und werden verdoppelt.
            TextWidget widget = new TextWidget(prefix + line.text().replace("[", "[[").replace("{", "{{"));
            widget.setFontSize(FONT_SIZE).setColorHex(color);
            lineBox.addChild(widget);
        }
    }

    private static TextButton button(String label, Runnable action) {
        TextButton b = new TextButton(label, action);
        b.setBackgroundColorHex(ThemePalette.ELEVATED);
        b.setBorderColorHex(ThemePalette.BORDER);
        b.setPreferredSize(220.0f, BUTTON_HEIGHT);
        return b;
    }
}
