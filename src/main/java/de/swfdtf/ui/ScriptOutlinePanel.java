package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Outline eines {@code .vjava}-Skripts ({@code #1298}): {@code define}, {@code label}, {@code menu},
 * {@code screen}, {@code transform} und {@code @->{}<<}-Blöcke, filterbar und dem Cursor folgend.
 */
public final class ScriptOutlinePanel extends UiNode {

    /**
     * Symbol.
     *
     * @param kind  Art ({@code define}, {@code label}, {@code menu}, {@code screen}, {@code transform}, {@code java})
     * @param name  Anzeigename
     * @param start erste Zeile (0-basiert)
     * @param end   letzte Zeile (inklusive)
     * @param depth Verschachtelungstiefe
     */
    public record Symbol(String kind, String name, int start, int end, int depth) {
    }

    private static final float ROW = 20.0f;
    private static final Pattern HEAD = Pattern.compile("^(define|label|menu|screen|transform)\\b\\s*([^:(=]*)");

    private final SplitEditorPane editor;
    private String parsedText;
    private List<Symbol> symbols = List.of();
    private String filter = "";
    private Symbol current;

    /**
     * Erzeugt das Panel.
     *
     * @param editor beobachtete Editor-Ansicht
     */
    public ScriptOutlinePanel(SplitEditorPane editor) {
        this.editor = editor;
        refresh();
    }

    /**
     * Zerlegt ein Skript in Symbole.
     *
     * @param source Skripttext
     * @return Symbole in Dokumentreihenfolge
     */
    public static List<Symbol> parse(String source) {
        String[] lines = source.split("\n", -1);
        List<Symbol> result = new ArrayList<>();
        List<Integer> openEnds = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String text = lines[i].strip();
            int at = i;
            openEnds.removeIf(end -> end < at);
            if (text.startsWith("@->{")) {
                int end = i;
                while (end < lines.length - 1 && !lines[end].contains("}<<")) {
                    end++;
                }
                result.add(new Symbol("java", "@->{ }<<", i, end, openEnds.size()));
                i = end;
                continue;
            }
            Matcher head = HEAD.matcher(text);
            if (!head.find()) {
                continue;
            }
            int indent = lines[i].indexOf(text);
            int end = i;
            for (int j = i + 1; j < lines.length; j++) {
                if (lines[j].isBlank()) {
                    continue;
                }
                if (lines[j].length() - lines[j].stripLeading().length() <= indent) {
                    break;
                }
                end = j;
            }
            String name = head.group(2).strip();
            result.add(new Symbol(head.group(1), name.isEmpty() ? head.group(1) : name, i, end, openEnds.size()));
            if (end > i) {
                openEnds.add(end);
            }
        }
        return result;
    }

    /** Liest Text und Cursor neu; {@link #update(double)} ruft dies in jedem Frame auf. */
    public void refresh() {
        String text = editor.document().table().text();
        if (!text.equals(parsedText)) {
            parsedText = text;
            symbols = parse(text);
        }
        int line = editor.document().table().lineOfOffset(editor.cursor());
        current = null;
        for (Symbol symbol : symbols) {
            if (symbol.start <= line && line <= symbol.end) {
                current = symbol;
            }
        }
    }

    @Override
    public void update(double dt) {
        refresh();
        super.update(dt);
    }

    /**
     * Liefert das den Cursor umschließende Symbol.
     *
     * @return Symbol oder {@code null}
     */
    public Symbol current() {
        return current;
    }

    /**
     * Setzt den Filter (Teilzeichenkette von Art oder Name).
     *
     * @param text Filter, leer = alles
     */
    public void setFilter(String text) {
        filter = text.toLowerCase(Locale.ROOT);
    }

    /**
     * Liefert die sichtbaren Symbole samt ihrer Eltern.
     *
     * @return gefilterte Symbole
     */
    public List<Symbol> visibleSymbols() {
        return symbols.stream().filter(s -> matches(s) || symbols.stream().anyMatch(c -> c.depth > s.depth
                && c.start > s.start && c.end <= s.end && matches(c))).toList();
    }

    private boolean matches(Symbol s) {
        return (s.kind + " " + s.name).toLowerCase(Locale.ROOT).contains(filter);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int row = (int) ((ly - getBounds().y()) / ROW);
        List<Symbol> visible = visibleSymbols();
        if (row < 0 || row >= visible.size()) {
            return false;
        }
        editor.setCursor(editor.document().table().lineStart(visible.get(row).start));
        editor.scrollTo(0, visible.get(row).start * (double) SplitEditorPane.LINE_HEIGHT);
        refresh();
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        float y = b.y();
        for (Symbol s : visibleSymbols()) {
            if (s.equals(current)) {
                UiRenderSupport.drawRect(pipeline, b.x(), y, b.width(), ROW, ThemePalette.ACTIVE_SELECTED, 0.6f);
            }
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, s.kind + " " + s.name,
                    b.x() + 6 + s.depth * 14, y + 2, 14.0f, ThemePalette.TEXT_PRIMARY, false);
            y += ROW;
        }
    }
}
