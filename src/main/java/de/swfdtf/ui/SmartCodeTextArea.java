package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Code-Editor auf Basis von {@link RichCodeTextArea} mit Multi-Cursor ({@code #1254}), Sticky-Scroll
 * ({@code #1255}), Inlay-Hints ({@code #1257}), Hover-Vorschau ({@code #1258}), Regenbogen-Klammern
 * ({@code #1259}), Code-Lens ({@code #1260}) und Snippets ({@code #1261}).
 *
 * <p>Wortumbruch ist aus, damit Spalten und Zusatzzeilen eindeutig bleiben. Tasten zusätzlich zur Basisklasse:
 * {@code Ctrl+D} nächstes Vorkommen, {@code Ctrl+C/X/V}, {@code Esc} ein Caret, {@code Tab} Snippet; Maus:
 * {@code Alt}-Klick weiteres Caret, {@code Alt}-Ziehen Blockauswahl.</p>
 */
public class SmartCodeTextArea extends RichCodeTextArea {

    private static final float FONT_SIZE = 13.0f;

    private final MultiCursorModel cursors = new MultiCursorModel(0);
    private final StickyScrollHeader sticky;
    private SnippetSession snippet;
    private Supplier<String> clipboardReader = () -> "";
    private Consumer<String> clipboardWriter = s -> {
    };
    private Function<String, List<EditorInlayHints.Hint>> hintSource = s -> List.of();
    private Function<String, List<EditorCodeLens.Lens>> lensSource = s -> List.of();
    private Consumer<String> testAction = s -> {
    };
    private boolean hintsEnabled = true;
    private String decoratedText;
    private List<Integer> starts = List.of(0);
    private List<EditorInlayHints.Hint> hints = List.of();
    private List<EditorCodeLens.Lens> lenses = List.of();
    private HoverPreviewPopover hover;
    private int columnAnchor = -1;

    /** Erzeugt den Editor. */
    public SmartCodeTextArea() {
        setWordWrap(false);
        setHighlighter(BracketPairs::spans);
        sticky = new StickyScrollHeader(this);
        addChild(sticky);
    }

    /**
     * Verbindet die System-Zwischenablage.
     *
     * @param reader liest den Text
     * @param writer schreibt den Text
     */
    public void setClipboard(Supplier<String> reader, Consumer<String> writer) {
        clipboardReader = Objects.requireNonNull(reader, "reader");
        clipboardWriter = Objects.requireNonNull(writer, "writer");
    }

    /**
     * Liefert den Sticky-Scroll-Kopf.
     *
     * @return Kopf
     */
    public StickyScrollHeader stickyHeader() {
        return sticky;
    }

    /**
     * Liefert die Carets.
     *
     * @return Multi-Cursor-Modell
     */
    public MultiCursorModel cursorModel() {
        sync();
        return cursors;
    }

    /**
     * Liefert die laufende Snippet-Sitzung.
     *
     * @return Sitzung oder {@code null}
     */
    public SnippetSession snippetSession() {
        return snippet;
    }

    /**
     * Liefert die logische Zeile des Cursors.
     *
     * @return Zeile ab {@code 0}
     */
    public int caretLine() {
        return lineOf(getText(), caret());
    }

    /**
     * Setzt den Cursor an den Beginn einer Zeile und zentriert sie.
     *
     * @param line logische Zeile ab {@code 0}
     */
    public void revealLine(int line) {
        List<Integer> starts = MultiCursorModel.lineStarts(getText());
        int offset = starts.get(Math.clamp(line, 0, starts.size() - 1));
        setSelection(offset, offset);
        centerOnLine(line);
    }

    private static int lineOf(String text, int offset) {
        int line = 0;
        for (int i = 0; i < offset && i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    // ---- Dekorationen ----------------------------------------------------------------------------------------------

    /**
     * Setzt die Quelle der Inlay-Hints.
     *
     * @param source Text zu Hinweisen
     */
    public void setInlayHints(Function<String, List<EditorInlayHints.Hint>> source) {
        hintSource = Objects.requireNonNull(source, "source");
        decoratedText = null;
    }

    /**
     * Schaltet die Inlay-Hints.
     *
     * @param enabled {@code true} zum Anzeigen
     */
    public void setInlayHintsEnabled(boolean enabled) {
        hintsEnabled = enabled;
        decoratedText = null;
    }

    /**
     * Setzt Code-Lenses und deren Testaktion.
     *
     * @param source       Text zu Metazeilen
     * @param startAtLabel erhält beim Klick auf „Ab hier testen“ den Labelnamen
     */
    public void setCodeLenses(Function<String, List<EditorCodeLens.Lens>> source, Consumer<String> startAtLabel) {
        lensSource = Objects.requireNonNull(source, "source");
        testAction = Objects.requireNonNull(startAtLabel, "startAtLabel");
        decoratedText = null;
    }

    /**
     * Liefert die angezeigten Inlay-Hints.
     *
     * @return Hinweise
     */
    public List<EditorInlayHints.Hint> inlayHints() {
        decorate();
        return hints;
    }

    /**
     * Liefert die angezeigten Metazeilen.
     *
     * @return Metazeilen
     */
    public List<EditorCodeLens.Lens> codeLenses() {
        decorate();
        return lenses;
    }

    private void decorate() {
        String text = getText();
        if (!text.equals(decoratedText)) {
            decoratedText = text;
            starts = MultiCursorModel.lineStarts(text);
            hints = hintsEnabled ? List.copyOf(hintSource.apply(text)) : List.of();
            lenses = List.copyOf(lensSource.apply(text));
        }
    }

    private boolean decorated() {
        decorate();
        return !hints.isEmpty() || !lenses.isEmpty();
    }

    private boolean hasLens(int line) {
        return lenses.stream().anyMatch(l -> l.line() == line);
    }

    /** Oberkante der Textzeile (unterhalb ihrer Metazeile). */
    private float lineTop(int line) {
        float y = getContentBounds().y();
        for (int l = topRow(); l < line; l++) {
            y += LINE_HEIGHT * (hasLens(l) ? 2 : 1);
        }
        for (int l = line; l < topRow(); l++) {
            y -= LINE_HEIGHT * (hasLens(l) ? 2 : 1);
        }
        return y + (hasLens(line) ? LINE_HEIGHT : 0.0f);
    }

    private float hintShift(int line, int column) {
        int cells = 0;
        for (EditorInlayHints.Hint h : hints) {
            if (h.line() == line && h.column() < column) {
                cells += h.label().length() + 1;
            }
        }
        return cells * CELL_WIDTH;
    }

    @Override
    public Rect2f caretRect(int offset) {
        Rect2f base = super.caretRect(offset);
        if (!decorated()) {
            return base;
        }
        int found = Collections.binarySearch(starts, offset);
        int line = found >= 0 ? found : -found - 2;
        int column = offset - starts.get(line);
        return new Rect2f(base.x() + hintShift(line, column), lineTop(line), 1.0f, LINE_HEIGHT);
    }

    @Override
    public int offsetAtPoint(float lx, float ly) {
        if (!decorated()) {
            return super.offsetAtPoint(lx, ly);
        }
        String text = getText();
        List<Integer> starts = MultiCursorModel.lineStarts(text);
        int line = topRow();
        while (line + 1 < starts.size() && ly >= lineTop(line) + LINE_HEIGHT) {
            line++;
        }
        int end = line + 1 < starts.size() ? starts.get(line + 1) - 1 : text.length();
        int best = starts.get(line);
        for (int i = best + 1; i <= end; i++) {
            if (Math.abs(caretRect(i).x() - lx) < Math.abs(caretRect(best).x() - lx)) {
                best = i;
            }
        }
        return best;
    }

    /**
     * Liefert das Rechteck der Aktion „Ab hier testen“ über einem Label.
     *
     * @param label Labelname
     * @return Rechteck oder {@code null}, wenn nicht vorhanden
     */
    public Rect2f testActionBounds(String label) {
        for (EditorCodeLens.Lens lens : codeLenses()) {
            if (lens.testable() && lens.name().equals(label)) {
                Rect2f start = lensOrigin(lens);
                float x = start.x() + (lens.referenceText().length() + 3) * CELL_WIDTH;
                return new Rect2f(x, start.y(), EditorCodeLens.TEST_ACTION.length() * CELL_WIDTH, LINE_HEIGHT);
            }
        }
        return null;
    }

    private Rect2f lensOrigin(EditorCodeLens.Lens lens) {
        List<Integer> starts = MultiCursorModel.lineStarts(getText());
        float x = super.caretRect(starts.get(lens.line())).x();
        return new Rect2f(x, lineTop(lens.line()) - LINE_HEIGHT, 1.0f, LINE_HEIGHT);
    }

    // ---- Bearbeitung -----------------------------------------------------------------------------------------------

    private void sync() {
        MultiCursorModel.Cursor p = cursors.primary();
        // Weicht die Basisauswahl ab (setText, Undo, Sprung), sind die übrigen Carets veraltet.
        if (!cursors.isMulti() || p.caret() != caret() || p.anchor() != anchor()
                || cursors.cursors().stream().anyMatch(c -> c.end() > length())) {
            cursors.reset(anchor(), caret());
        }
    }

    /** Überträgt einen neuen Text als einen einzigen Bearbeitungsschritt. */
    private void applyText(String updated) {
        String old = getText();
        int max = Math.min(old.length(), updated.length());
        int prefix = 0;
        while (prefix < max && old.charAt(prefix) == updated.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix
                && old.charAt(old.length() - 1 - suffix) == updated.charAt(updated.length() - 1 - suffix)) {
            suffix++;
        }
        if (prefix + suffix < old.length() || prefix + suffix < updated.length()) {
            setSelection(prefix, old.length() - suffix);
            insert(updated.substring(prefix, updated.length() - suffix));
        }
    }

    private void applyCursors(String updated) {
        applyText(updated);
        setSelection(cursors.primary().anchor(), cursors.primary().caret());
    }

    private boolean editSnippet(int from, int to, String value) {
        if (snippet == null) {
            return false;
        }
        if (!snippet.text().equals(getText())) {
            snippet = null;
            return false;
        }
        Integer target = snippet.edit(from, to, value).orElse(null);
        if (target == null) {
            snippet = null;
            return false;
        }
        applyText(snippet.text());
        setSelection(target, target);
        return true;
    }

    private void selectStop() {
        snippet.selection().ifPresent(r -> setSelection(r[0], r[1]));
    }

    private boolean tab() {
        if (snippet != null && snippet.text().equals(getText())) {
            boolean more = snippet.next();
            selectStop();
            if (!more) {
                snippet = null;
            }
            return true;
        }
        snippet = null;
        String text = getText();
        int from = caret();
        while (from > 0 && Character.isLetter(text.charAt(from - 1))) {
            from--;
        }
        String template = SnippetSession.TEMPLATES.get(text.substring(from, caret()));
        if (template == null || !text.substring(text.lastIndexOf('\n', from - 1) + 1, from).isBlank()) {
            return false;
        }
        SnippetSession session = SnippetSession.expand(text, from, caret(), template);
        applyText(session.text());
        snippet = session;
        selectStop();
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isFocused() || ch < 0x20 || ch == 0x7F || Character.isSurrogate(ch)) {
            return super.onCharTyped(ch);
        }
        int from = Math.min(anchor(), caret());
        int to = Math.max(anchor(), caret());
        if (cursors.isMulti()) {
            applyCursors(cursors.insert(getText(), String.valueOf(ch)));
            return true;
        }
        if (editSnippet(from, to, String.valueOf(ch))) {
            return true;
        }
        if (from == to) {
            BracketPairs.AutoEdit auto = BracketPairs.typed(getText(), from, ch).orElse(null);
            if (auto != null) {
                insert(auto.insert());
                setSelection(from + auto.caretOffset(), from + auto.caretOffset());
                return true;
            }
        }
        return super.onCharTyped(ch);
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isFocused()) {
            return false;
        }
        boolean shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
        boolean control = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        sync();
        String text = getText();
        if (control && key == GLFW.GLFW_KEY_D) {
            if (cursors.selectNextOccurrence(text)) {
                setSelection(cursors.primary().anchor(), cursors.primary().caret());
            }
            return true;
        }
        if (control && (key == GLFW.GLFW_KEY_C || key == GLFW.GLFW_KEY_X)) {
            clipboardWriter.accept(cursors.copy(text));
            if (key == GLFW.GLFW_KEY_X) {
                applyCursors(cursors.insert(text, ""));
            }
            return true;
        }
        if (control && key == GLFW.GLFW_KEY_V) {
            applyCursors(cursors.paste(text, clipboardReader.get()));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && (cursors.isMulti() || snippet != null)) {
            cursors.reset(anchor(), caret());
            snippet = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_TAB && !shift && !cursors.isMulti()) {
            return tab();
        }
        if (cursors.isMulti()) {
            switch (key) {
                case GLFW.GLFW_KEY_BACKSPACE -> applyCursors(cursors.deleteBackward(text));
                case GLFW.GLFW_KEY_DELETE -> applyCursors(cursors.deleteForward(text));
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> applyCursors(cursors.insert(text, "\n"));
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT -> {
                    cursors.move(text, key == GLFW.GLFW_KEY_LEFT ? -1 : 1, shift);
                    setSelection(cursors.primary().anchor(), cursors.primary().caret());
                }
                default -> {
                    cursors.reset(anchor(), caret());
                    return super.onKeyPressed(key, mods);
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && snippet != null) {
            int from = Math.min(anchor(), caret());
            int to = Math.max(anchor(), caret());
            if (editSnippet(from == to ? Math.max(0, from - 1) : from, to, "")) {
                return true;
            }
        }
        return super.onKeyPressed(key, mods);
    }

    // ---- Maus ------------------------------------------------------------------------------------------------------

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.onMouseDown(lx, ly, button);
        }
        for (EditorCodeLens.Lens lens : codeLenses()) {
            Rect2f origin = lensOrigin(lens);
            if (ly >= origin.y() && ly < origin.y() + LINE_HEIGHT) {
                Rect2f action = testActionBounds(lens.name());
                if (action != null && lens.testable() && action.contains(lx, ly)) {
                    testAction.accept(lens.name());
                }
                return true;
            }
        }
        if ((activeModifiers() & GLFW.GLFW_MOD_ALT) != 0) {
            sync();
            int offset = offsetAtPoint(lx, ly);
            cursors.add(offset, offset);
            setSelection(offset, offset);
            columnAnchor = offset;
            return true;
        }
        cursors.reset(0, 0);
        boolean handled = super.onMouseDown(lx, ly, button);
        cursors.reset(anchor(), caret());
        return handled;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (columnAnchor >= 0) {
            String text = getText();
            int offset = offsetAtPoint(lx, ly);
            int startLine = lineOf(text, columnAnchor);
            int endLine = lineOf(text, offset);
            if (startLine != endLine) {
                List<Integer> starts = MultiCursorModel.lineStarts(text);
                cursors.columnSelect(text, startLine, columnAnchor - starts.get(startLine), endLine,
                        offset - starts.get(endLine));
                setSelection(cursors.primary().anchor(), cursors.primary().caret());
            }
            return;
        }
        super.onMouseMoved(lx, ly, inside);
        if (hover != null) {
            hover.pointAt(inside ? getText() : "", inside ? offsetAtPoint(lx, ly) : 0, lx, ly);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (columnAnchor >= 0) {
            columnAnchor = -1;
            return true;
        }
        return super.onMouseUp(lx, ly, button);
    }

    /**
     * Verbindet die Hover-Vorschau.
     *
     * @param popover Popover
     */
    public void setHoverPreview(HoverPreviewPopover popover) {
        if (hover != null) {
            removeChild(hover);
        }
        hover = popover;
        if (popover != null) {
            addChild(popover);
        }
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        sticky.setBounds(resolvedBounds);
    }

    // ---- Rendering -------------------------------------------------------------------------------------------------

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        boolean custom = decorated();
        if (!custom) {
            super.renderSelf(pipeline, fontManager, textureManager, elapsedSeconds);
        }
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getBounds());
        try {
            if (custom) {
                renderDecorated(pipeline, fontManager, textureManager);
            }
            BracketPairs.activePair(getText(), caret()).ifPresent(p -> {
                highlight(pipeline, p.open());
                highlight(pipeline, p.close());
            });
            sync();
            if (cursors.isMulti() || custom) {
                for (MultiCursorModel.Cursor c : cursors.cursors()) {
                    for (int i = c.start(); i < c.end(); i++) {
                        highlight(pipeline, i);
                    }
                    Rect2f r = caretRect(c.caret());
                    UiRenderSupport.drawRect(pipeline, r.x(), r.y(), 1.0f, LINE_HEIGHT, ThemePalette.TEXT_PRIMARY,
                            getAlpha());
                }
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    private void highlight(RenderPipeline2D pipeline, int offset) {
        Rect2f r = caretRect(offset);
        UiRenderSupport.drawRect(pipeline, r.x(), r.y(), CELL_WIDTH, LINE_HEIGHT, ThemePalette.ACCENT_IDLE,
                getAlpha() * 0.35f);
    }

    private void renderDecorated(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures) {
        Rect2f b = getContentBounds();
        List<Integer> starts = MultiCursorModel.lineStarts(getText());
        String text = getText();
        float alpha = getAlpha();
        for (int line = topRow(); line < starts.size() && lineTop(line) < b.y() + b.height(); line++) {
            float y = lineTop(line);
            int start = starts.get(line);
            int end = line + 1 < starts.size() ? starts.get(line + 1) - 1 : text.length();
            for (EditorCodeLens.Lens lens : lenses) {
                if (lens.line() == line) {
                    CodeTextPainter.draw(pipeline, fonts, textures, lens.title(), lensOrigin(lens).x(),
                            y - LINE_HEIGHT, FONT_SIZE - 2.0f, ThemePalette.TEXT_MUTED, alpha);
                }
            }
            CodeTextPainter.drawOnBaseline(pipeline, fonts, textures, Integer.toString(line + 1), b.x() + 2.0f, y,
                    BASELINE, FONT_SIZE,
                    ThemePalette.TEXT_MUTED, alpha);
            List<Integer> cuts = new ArrayList<>(List.of(start, end));
            for (Span s : spans()) {
                cuts.add(Math.clamp(s.start(), start, end));
                cuts.add(Math.clamp(s.end(), start, end));
            }
            for (EditorInlayHints.Hint h : hints) {
                if (h.line() == line) {
                    cuts.add(Math.clamp(start + h.column(), start, end));
                }
            }
            List<Integer> sorted = cuts.stream().sorted().distinct().toList();
            for (int i = 0; i + 1 < sorted.size(); i++) {
                int from = sorted.get(i);
                String color = spans().stream().filter(s -> s.start() <= from && from < s.end()).map(Span::colorHex)
                        .findFirst().orElse(ThemePalette.TEXT_PRIMARY);
                float x = caretRect(from).x() + (hintShift(line, from - start + 1) - hintShift(line, from - start));
                CodeTextPainter.drawOnBaseline(pipeline, fonts, textures, text.substring(from, sorted.get(i + 1)),
                        x, y, BASELINE, FONT_SIZE, color, alpha);
            }
            for (EditorInlayHints.Hint h : hints) {
                if (h.line() == line) {
                    float x = caretRect(Math.min(end, start + h.column())).x() + CELL_WIDTH * 0.5f;
                    CodeTextPainter.drawOnBaseline(pipeline, fonts, textures, h.label(), x, y, BASELINE,
                            FONT_SIZE - 2.0f, ThemePalette.TEXT_MUTED, alpha);
                }
            }
        }
    }
}
