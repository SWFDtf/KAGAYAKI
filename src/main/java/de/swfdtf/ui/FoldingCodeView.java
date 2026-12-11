package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BooleanSupplier;

/**
 * Code-Ansicht mit Gutter, Falten ({@code #1248}) sowie Go-to-Definition und Find-All-References
 * ({@code #1249}). Die Ansicht dient der Navigation; sie bearbeitet den Text nicht.
 *
 * <p>Zeilen sind 1-basiert, Spalten 0-basiert. Tasten: Pfeile, Pos1/Ende, Bild auf/ab; {@code Ctrl+[}/{@code ]}
 * klappt am Cursor zu/auf, {@code Ctrl+Shift+[}/{@code ]} alles zu/auf; {@code F12} springt zur Definition,
 * {@code Shift+F12} sucht alle Verweise ({@code Ctrl} darf auch {@code Cmd} sein). {@code Ctrl+Klick} springt zur
 * Definition; da Mausereignisse keine Modifier tragen, liefert diese der {@link BooleanSupplier}.</p>
 */
public class FoldingCodeView extends UiNode {

    /** Zeilenhöhe in logischen Pixeln. */
    public static final float LINE_HEIGHT = 18.0f;

    /** Breite der Gutter-Spalte. */
    public static final float GUTTER_WIDTH = 56.0f;

    /** Breite einer Textspalte. */
    public static final float CELL_WIDTH = 8.0f;

    private static final float FONT_SIZE = 13.0f;

    private Path file;
    private List<String> lines = List.of("");
    private List<CodeFoldRange> folds = List.of();
    private final Set<Integer> collapsed = new TreeSet<>();
    private int[] visible = {1};
    private int caretLine = 1;
    private int caretColumn;
    private int topRow;
    private long documentVersion;
    private ProjectSymbolIndex index;
    private MultiModeCommandPalette.Navigator navigator;
    private BooleanSupplier controlDown = () -> false;
    private Map<Path, List<ProjectSymbolIndex.Occurrence>> references = Map.of();

    /** Erzeugt eine leere Ansicht. */
    public FoldingCodeView() {
        setFocusable(true);
    }

    /**
     * Lädt ein Dokument und klappt alles auf.
     *
     * @param path Datei (darf {@code null} sein)
     * @param text Inhalt
     */
    public void setDocument(Path path, String text) {
        this.file = path;
        String normalized = text.replace("\r\n", "\n");
        this.lines = List.of(normalized.split("\n", -1));
        this.folds = CodeFoldRange.compute(normalized);
        collapsed.clear();
        caretLine = 1;
        caretColumn = 0;
        topRow = 0;
        documentVersion++;
        rebuild();
    }

    /**
     * Verbindet Projektindex und Sprungziel für {@code F12}/{@code Ctrl+Klick}.
     *
     * @param symbols    Projektindex
     * @param target     Empfänger für Sprünge (auch in andere Dateien)
     * @param controlKeys liefert, ob Ctrl/Cmd gedrückt ist
     */
    public void setNavigation(ProjectSymbolIndex symbols, MultiModeCommandPalette.Navigator target,
            BooleanSupplier controlKeys) {
        this.index = symbols;
        this.navigator = target;
        this.controlDown = controlKeys;
    }

    /**
     * Datei des Dokuments.
     *
     * @return Pfad oder {@code null}
     */
    public Path file() {
        return file;
    }

    /**
     * Dokumentzeilen.
     *
     * @return unveränderliche Liste
     */
    public List<String> lines() {
        return lines;
    }

    /**
     * Zähler, der bei jedem neuen Dokument steigt.
     *
     * @return Version
     */
    public long documentVersion() {
        return documentVersion;
    }

    /**
     * Faltbare Bereiche.
     *
     * @return Bereiche nach Kopfzeile
     */
    public List<CodeFoldRange> folds() {
        return folds;
    }

    /**
     * Ist der Bereich mit dieser Kopfzeile zugeklappt?
     *
     * @param startLine Kopfzeile
     * @return {@code true}, wenn zugeklappt
     */
    public boolean isCollapsed(int startLine) {
        return collapsed.contains(startLine);
    }

    /**
     * Klappt den Bereich mit dieser Kopfzeile um.
     *
     * @param startLine Kopfzeile
     * @return {@code false}, wenn dort kein Bereich beginnt
     */
    public boolean toggleFold(int startLine) {
        if (folds.stream().noneMatch(f -> f.startLine() == startLine)) {
            return false;
        }
        if (!collapsed.remove(startLine)) {
            collapsed.add(startLine);
        }
        rebuild();
        return true;
    }

    /** Klappt alle Bereiche zu. */
    public void collapseAll() {
        folds.forEach(f -> collapsed.add(f.startLine()));
        rebuild();
    }

    /** Klappt alle Bereiche auf. */
    public void expandAll() {
        collapsed.clear();
        rebuild();
    }

    private void rebuild() {
        BitSet hidden = new BitSet(lines.size() + 1);
        for (CodeFoldRange fold : folds) {
            if (collapsed.contains(fold.startLine())) {
                hidden.set(fold.startLine() + 1, fold.endLine() + 1);
            }
        }
        int[] result = new int[lines.size()];
        int count = 0;
        for (int line = 1; line <= lines.size(); line++) {
            if (!hidden.get(line)) {
                result[count++] = line;
            }
        }
        visible = Arrays.copyOf(result, count);
        setCaret(visible[rowOf(caretLine)], caretColumn);
        topRow = Math.clamp(topRow, 0, visible.length - 1);
    }

    /** Zeile der Anzeige, die {@code line} zeigt bzw. deren Falte sie verbirgt. */
    private int rowOf(int line) {
        int found = Arrays.binarySearch(visible, line);
        return found >= 0 ? found : Math.max(0, -found - 2);
    }

    /**
     * Sichtbare Dokumentzeilen in Anzeigereihenfolge.
     *
     * @return Kopie der Zeilennummern
     */
    public int[] visibleLines() {
        return visible.clone();
    }

    /**
     * Cursorzeile.
     *
     * @return 1-basierte Zeile
     */
    public int caretLine() {
        return caretLine;
    }

    /**
     * Cursorspalte.
     *
     * @return 0-basierte Spalte
     */
    public int caretColumn() {
        return caretColumn;
    }

    private void setCaret(int line, int column) {
        caretLine = line;
        caretColumn = Math.clamp(column, 0, lines.get(line - 1).length());
    }

    /**
     * Springt zu einer Zeile (Linter-, Definitions- oder Palettensprung) und klappt dabei jeden Bereich auf, der
     * sie verbirgt.
     *
     * @param line   1-basierte Zielzeile (wird auf das Dokument begrenzt)
     * @param column Spalte
     */
    public void jumpTo(int line, int column) {
        int target = Math.clamp(line, 1, lines.size());
        for (CodeFoldRange fold : folds) {
            if (target > fold.startLine() && target <= fold.endLine()) {
                collapsed.remove(fold.startLine());
            }
        }
        rebuild();
        setCaret(target, column);
        scrollToCaret();
    }

    /**
     * Zentriert die Ansicht auf eine Zeile, ohne Cursor oder Falten zu ändern.
     *
     * @param line 1-basierte Zeile
     */
    public void centerOn(int line) {
        int row = rowOf(Math.clamp(line, 1, lines.size()));
        topRow = Math.clamp(row - visibleRowCount() / 2, 0, Math.max(0, visible.length - visibleRowCount()));
    }

    /**
     * Erste angezeigte Dokumentzeile.
     *
     * @return 1-basierte Zeile
     */
    public int firstShownLine() {
        return visible[topRow];
    }

    /**
     * Letzte angezeigte Dokumentzeile.
     *
     * @return 1-basierte Zeile
     */
    public int lastShownLine() {
        return visible[Math.min(visible.length - 1, topRow + visibleRowCount() - 1)];
    }

    private int visibleRowCount() {
        return Math.max(1, (int) (getBounds().height() / LINE_HEIGHT));
    }

    private void scrollToCaret() {
        int row = rowOf(caretLine);
        if (row < topRow || row >= topRow + visibleRowCount()) {
            centerOn(caretLine);
        }
    }

    /**
     * Springt zur Definition des Symbols an der Cursorposition.
     *
     * @return {@code true}, wenn eine Definition gefunden wurde
     */
    public boolean goToDefinition() {
        if (index == null) {
            return false;
        }
        return index.occurrenceAt(file, caretLine, caretColumn)
                .flatMap(o -> index.definition(o.kind(), o.name()))
                .map(def -> {
                    if (def.file().equals(file)) {
                        jumpTo(def.line(), def.column());
                    }
                    navigator.goTo(def.file(), def.line());
                    return true;
                })
                .orElse(false);
    }

    /**
     * Sucht alle Verweise auf das Symbol an der Cursorposition.
     *
     * @return Verweise gruppiert nach Datei (leer ohne Symbol)
     */
    public Map<Path, List<ProjectSymbolIndex.Occurrence>> findReferences() {
        references = index == null ? Map.of() : index.occurrenceAt(file, caretLine, caretColumn)
                .map(o -> index.referencesByFile(o.kind(), o.name()))
                .orElse(Map.of());
        return references;
    }

    /**
     * Ergebnis der letzten Verweissuche.
     *
     * @return Verweise gruppiert nach Datei
     */
    public Map<Path, List<ProjectSymbolIndex.Occurrence>> references() {
        return references;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        boolean control = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        boolean shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
        int row = rowOf(caretLine);
        switch (key) {
            case GLFW.GLFW_KEY_UP -> moveToRow(row - 1);
            case GLFW.GLFW_KEY_DOWN -> moveToRow(row + 1);
            case GLFW.GLFW_KEY_PAGE_UP -> moveToRow(row - visibleRowCount());
            case GLFW.GLFW_KEY_PAGE_DOWN -> moveToRow(row + visibleRowCount());
            case GLFW.GLFW_KEY_HOME -> setCaret(caretLine, 0);
            case GLFW.GLFW_KEY_END -> setCaret(caretLine, Integer.MAX_VALUE);
            case GLFW.GLFW_KEY_LEFT -> {
                if (caretColumn > 0) {
                    setCaret(caretLine, caretColumn - 1);
                } else if (row > 0) {
                    setCaret(visible[row - 1], Integer.MAX_VALUE);
                }
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if (caretColumn < lines.get(caretLine - 1).length()) {
                    setCaret(caretLine, caretColumn + 1);
                } else if (row < visible.length - 1) {
                    setCaret(visible[row + 1], 0);
                }
            }
            case GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_KEY_RIGHT_BRACKET -> {
                if (!control) {
                    return false;
                }
                boolean close = key == GLFW.GLFW_KEY_LEFT_BRACKET;
                if (shift && close) {
                    collapseAll();
                } else if (shift) {
                    expandAll();
                } else {
                    foldAtCaret(close);
                }
            }
            case GLFW.GLFW_KEY_F12 -> {
                if (shift) {
                    findReferences();
                } else {
                    goToDefinition();
                }
                return true;
            }
            default -> {
                return false;
            }
        }
        scrollToCaret();
        return true;
    }

    private void moveToRow(int row) {
        setCaret(visible[Math.clamp(row, 0, visible.length - 1)], caretColumn);
    }

    private void foldAtCaret(boolean close) {
        CodeFoldRange innermost = null;
        for (CodeFoldRange fold : folds) {
            if (caretLine >= fold.startLine() && caretLine <= fold.endLine()
                    && collapsed.contains(fold.startLine()) != close) {
                innermost = fold;
            }
        }
        if (innermost != null) {
            toggleFold(innermost.startLine());
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        Rect2f b = getBounds();
        int row = topRow + (int) ((ly - b.y()) / LINE_HEIGHT);
        if (row < 0 || row >= visible.length) {
            return true;
        }
        int line = visible[row];
        if (lx < b.x() + GUTTER_WIDTH) {
            toggleFold(line);
            return true;
        }
        setCaret(line, (int) ((lx - b.x() - GUTTER_WIDTH) / CELL_WIDTH));
        if (controlDown.getAsBoolean()) {
            goToDefinition();
        }
        return true;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        topRow = Math.clamp(topRow - (int) Math.signum(scrollY) * 3, 0,
                Math.max(0, visible.length - visibleRowCount()));
        return true;
    }

    /**
     * Texte der aktuell angezeigten Zeilen, wie sie gezeichnet werden (zugeklappte mit Vorschau).
     *
     * @return Zeilentexte von oben nach unten
     */
    public List<String> shownText() {
        List<String> shown = new ArrayList<>();
        for (int row = topRow; row < Math.min(visible.length, topRow + visibleRowCount()); row++) {
            int line = visible[row];
            String text = lines.get(line - 1);
            if (collapsed.contains(line)) {
                for (CodeFoldRange fold : folds) {
                    if (fold.startLine() == line) {
                        text = text + " " + fold.preview();
                    }
                }
            }
            shown.add(text);
        }
        return shown;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, b);
        List<String> shown = shownText();
        Set<Integer> heads = new TreeSet<>();
        folds.forEach(f -> heads.add(f.startLine()));
        for (int i = 0; i < shown.size(); i++) {
            int line = visible[topRow + i];
            float y = b.y() + i * LINE_HEIGHT;
            CodeTextPainter.draw(pipeline, fontManager, textureManager, Integer.toString(line), b.x() + 2.0f, y,
                    FONT_SIZE, ThemePalette.TEXT_MUTED, alpha);
            if (heads.contains(line)) {
                CodeTextPainter.draw(pipeline, fontManager, textureManager, collapsed.contains(line) ? "+" : "-",
                        b.x() + GUTTER_WIDTH - 12.0f, y, FONT_SIZE, ThemePalette.ACCENT_HOVER, alpha);
            }
            String text = shown.get(i);
            int indent = text.length() - text.stripLeading().length();
            CodeTextPainter.draw(pipeline, fontManager, textureManager, text.strip(),
                    b.x() + GUTTER_WIDTH + indent * CELL_WIDTH, y, FONT_SIZE, ThemePalette.TEXT_PRIMARY, alpha);
            if (line == caretLine && isFocused()) {
                UiRenderSupport.drawRect(pipeline, b.x() + GUTTER_WIDTH + caretColumn * CELL_WIDTH, y, 1.0f,
                        LINE_HEIGHT, ThemePalette.TEXT_PRIMARY, alpha);
            }
        }
        UiRenderSupport.popScissor(pipeline, scissor);
    }
}
