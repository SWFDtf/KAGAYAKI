package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Einzeiliges Studio-Textfeld mit Bidi-fähiger Caret-Navigation ({@code #2635}).
 *
 * <p>Links/Rechts bewegen den Caret um genau ein <em>angezeigtes</em> Zeichen (visuelle Navigation, siehe
 * {@link BidiTextModel}); Shift erweitert die Auswahl als lückenloses visuelles Intervall. An Richtungswechseln
 * gehört der logische Einfügeoffset zu zwei Plätzen, dort liefert {@link #caretView()} einen zweiten (geteilten)
 * Caret. Eingaben ändern den logischen Text; Backspace/Entf löschen logisch (bzw. die ganze Auswahl).</p>
 *
 * <p>Das Widget ist eigenständig nutzbar, aber noch <strong>nicht</strong> in
 * {@code tools.StudioWindowController} eingebaut.</p>
 */
public class StudioTextField extends UiNode {

    /** Vorgabeschriftgröße. */
    public static final float DEFAULT_FONT_SIZE = 20.0f;

    /**
     * Sichtbare Caret-Geometrie.
     *
     * @param primaryX   X des aktiven Carets relativ zum linken Textrand
     * @param secondaryX X des zweiten Carets am Richtungswechsel, sonst {@code NaN}
     */
    public record CaretView(float primaryX, float secondaryX) {

        /**
         * Liefert, ob ein geteilter Caret gezeichnet wird.
         *
         * @return {@code true} bei zwei Carets
         */
        public boolean isSplit() {
            return !Float.isNaN(secondaryX);
        }
    }

    private String text = "";
    private BidiTextModel model;
    private int caretSlot;
    private int anchorSlot;
    private float fontSize = DEFAULT_FONT_SIZE;
    private BidiTextModel.Advance advance;
    private Consumer<String> onChanged;
    private boolean draggingSelection;

    /**
     * Erzeugt ein leeres Textfeld mit Vorschubmessung über die Engine-Schrift.
     */
    public StudioTextField() {
        setFocusable(true);
        setPreferredSize(340.0f, 44.0f);
        setPadding(10.0f, 8.0f);
        this.advance = ch -> UiRenderSupport.measureText(String.valueOf(ch), fontSize, 1.1f, 100_000.0f).x();
        rebuild();
    }

    /**
     * Ersetzt die Vorschubfunktion (Tests, Sonderschriften) und berechnet das Modell neu.
     *
     * @param advance Vorschub je Zeichen
     * @return {@code this}
     */
    public StudioTextField setAdvance(BidiTextModel.Advance advance) {
        this.advance = java.util.Objects.requireNonNull(advance, "advance");
        rebuild();
        return this;
    }

    /**
     * Setzt den Text; der Caret wandert ans Ende der Anzeige.
     *
     * @param value neuer Text ({@code null} wie leer)
     * @return {@code this}
     */
    public StudioTextField setText(String value) {
        this.text = value == null ? "" : value;
        rebuild();
        caretSlot = model.length();
        anchorSlot = caretSlot;
        return this;
    }

    /**
     * Liefert den logischen Text.
     *
     * @return Text
     */
    public String getText() {
        return text;
    }

    /**
     * Setzt die Schriftgröße.
     *
     * @param size Größe in Pixeln ({@code > 0})
     * @return {@code this}
     */
    public StudioTextField setFontSize(float size) {
        if (size > 0.0f && Float.isFinite(size)) {
            this.fontSize = size;
            rebuild();
        }
        return this;
    }

    /**
     * Registriert einen Beobachter für Textänderungen.
     *
     * @param onChanged Beobachter oder {@code null}
     * @return {@code this}
     */
    public StudioTextField setOnChanged(Consumer<String> onChanged) {
        this.onChanged = onChanged;
        return this;
    }

    /**
     * Liefert das Bidi-Modell des aktuellen Textes.
     *
     * @return Modell
     */
    public BidiTextModel model() {
        return model;
    }

    /**
     * Liefert den visuellen Caret-Platz.
     *
     * @return Platz {@code 0..n}
     */
    public int getCaretSlot() {
        return caretSlot;
    }

    /**
     * Liefert den visuellen Ankerplatz der Auswahl.
     *
     * @return Platz {@code 0..n}
     */
    public int getAnchorSlot() {
        return anchorSlot;
    }

    /**
     * Liefert den logischen Offset des Carets.
     *
     * @return Offset {@code 0..n}
     */
    public int getCaretOffset() {
        return model.logicalOffsetAtSlot(caretSlot);
    }

    /**
     * Setzt den Caret auf einen Platz.
     *
     * @param slot   Platz {@code 0..n}
     * @param extend {@code true} behält den Anker (Auswahl erweitern)
     * @return {@code this}
     */
    public StudioTextField setCaretSlot(int slot, boolean extend) {
        caretSlot = Math.clamp(slot, 0, model.length());
        if (!extend) {
            anchorSlot = caretSlot;
        }
        return this;
    }

    /**
     * Bewegt den Caret visuell.
     *
     * @param delta  {@code -1} = ein angezeigtes Zeichen nach links, {@code +1} nach rechts
     * @param extend {@code true} erweitert die Auswahl
     * @return {@code this}
     */
    public StudioTextField moveVisual(int delta, boolean extend) {
        return setCaretSlot(caretSlot + delta, extend);
    }

    /**
     * Liefert die Caret-Geometrie (aktiver und ggf. zweiter Caret).
     *
     * @return Caret-Ansicht
     */
    public CaretView caretView() {
        int offset = model.logicalOffsetAtSlot(caretSlot);
        int[] slots = model.slotsOfOffset(offset);
        float primary = model.slotX(caretSlot);
        float secondary = Float.NaN;
        if (slots.length == 2) {
            int other = slots[0] == caretSlot ? slots[1] : slots[0];
            secondary = model.slotX(other);
        }
        return new CaretView(primary, secondary);
    }

    /**
     * Liefert die Auswahl als Rechteckliste relativ zum linken Textrand (höchstens ein, stets lückenloses
     * Rechteck).
     *
     * @param height Höhe der Rechtecke
     * @return Rechtecke, leer ohne Auswahl
     */
    public List<Rect2f> selectionRects(float height) {
        List<Rect2f> rects = new ArrayList<>(1);
        if (hasSelection()) {
            float x0 = model.slotX(Math.min(anchorSlot, caretSlot));
            float x1 = model.slotX(Math.max(anchorSlot, caretSlot));
            rects.add(new Rect2f(x0, 0.0f, x1 - x0, height));
        }
        return rects;
    }

    /**
     * Liefert, ob eine Auswahl besteht.
     *
     * @return {@code true} bei nicht leerer Auswahl
     */
    public boolean hasSelection() {
        return anchorSlot != caretSlot;
    }

    /**
     * Liefert den markierten Text in logischer Reihenfolge.
     *
     * @return markierter Text, leer ohne Auswahl
     */
    public String getSelectedText() {
        return model.textInSlots(anchorSlot, caretSlot);
    }

    /**
     * Fügt Text am Caret ein (ersetzt eine bestehende Auswahl).
     *
     * @param inserted einzufügender Text
     */
    public void insert(String inserted) {
        if (inserted == null || inserted.isEmpty()) {
            return;
        }
        String base = text;
        int offset;
        if (hasSelection()) {
            int lo = Math.min(anchorSlot, caretSlot);
            int hi = Math.max(anchorSlot, caretSlot);
            int raw = model.logicalOffsetAtSlot(lo);
            offset = raw;
            for (int v = lo; v < hi; v++) {
                if (model.logicalIndexAt(v) < raw) {
                    offset--;
                }
            }
            base = model.withoutSlots(anchorSlot, caretSlot);
        } else {
            offset = model.logicalOffsetAtSlot(caretSlot);
        }
        applyText(base.substring(0, offset) + inserted + base.substring(offset));
        // Caret hinter das zuletzt eingefügte Zeichen (logisches Ende dieses Zeichens).
        int last = offset + inserted.length() - 1;
        caretSlot = model.visualIndexOf(last) + (model.isRtl(last) ? 0 : 1);
        anchorSlot = caretSlot;
    }

    /** Löscht die Auswahl bzw. das logisch vorangehende Zeichen. */
    public void backspace() {
        if (hasSelection()) {
            deleteSelection();
            return;
        }
        int offset = model.logicalOffsetAtSlot(caretSlot);
        if (offset > 0) {
            applyText(text.substring(0, offset - 1) + text.substring(offset));
            placeCaretAtOffset(offset - 1);
        }
    }

    /** Löscht die Auswahl bzw. das logisch folgende Zeichen. */
    public void deleteForward() {
        if (hasSelection()) {
            deleteSelection();
            return;
        }
        int offset = model.logicalOffsetAtSlot(caretSlot);
        if (offset < text.length()) {
            applyText(text.substring(0, offset) + text.substring(offset + 1));
            placeCaretAtOffset(offset);
        }
    }

    private void deleteSelection() {
        int lo = Math.min(anchorSlot, caretSlot);
        String remaining = model.withoutSlots(anchorSlot, caretSlot);
        applyText(remaining);
        caretSlot = Math.min(lo, model.length());
        anchorSlot = caretSlot;
    }

    private void placeCaretAtOffset(int offset) {
        caretSlot = model.slotsOfOffset(Math.clamp(offset, 0, model.length()))[0];
        anchorSlot = caretSlot;
    }

    private void applyText(String newText) {
        this.text = newText;
        rebuild();
        if (onChanged != null) {
            onChanged.accept(text);
        }
    }

    private void rebuild() {
        model = new BidiTextModel(text, advance);
        caretSlot = Math.clamp(caretSlot, 0, model.length());
        anchorSlot = Math.clamp(anchorSlot, 0, model.length());
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : model.width() + getPaddingLeft()
                + getPaddingRight();
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() : fontSize + getPaddingTop()
                + getPaddingBottom();
        return new Vec2f(w, h);
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isEnabled() || !isFocused()) {
            return false;
        }
        boolean shift = (mods & GLFW.GLFW_MOD_SHIFT) != 0;
        boolean control = (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT -> moveVisual(-1, shift);
            case GLFW.GLFW_KEY_RIGHT -> moveVisual(1, shift);
            case GLFW.GLFW_KEY_HOME -> setCaretSlot(0, shift);
            case GLFW.GLFW_KEY_END -> setCaretSlot(model.length(), shift);
            case GLFW.GLFW_KEY_BACKSPACE -> backspace();
            case GLFW.GLFW_KEY_DELETE -> deleteForward();
            case GLFW.GLFW_KEY_A -> {
                if (!control) {
                    return false;
                }
                anchorSlot = 0;
                caretSlot = model.length();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (!isEnabled() || !isFocused() || Character.isISOControl(ch)) {
            return false;
        }
        insert(String.valueOf(ch));
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != 0 || !isEnabled() || !getBounds().contains(lx, ly)) {
            return false;
        }
        setFocused(true);
        setCaretSlot(model.slotAtX(lx - getContentBounds().x()), false);
        draggingSelection = true;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (draggingSelection) {
            setCaretSlot(model.slotAtX(lx - getContentBounds().x()), true);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (draggingSelection && button == 0) {
            draggingSelection = false;
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f inner = getContentBounds();
        for (Rect2f r : selectionRects(inner.height())) {
            UiRenderSupport.drawRect(pipeline, inner.x() + r.x(), inner.y(), r.width(), inner.height(),
                    ThemePalette.ACCENT_IDLE + "80", getAlpha());
        }
        StudioWidgetPaint.text(pipeline, fontManager, textureManager, model.visualText(), inner.x(), inner.y(),
                fontSize, ThemePalette.TEXT_PRIMARY, false);
        if (isFocused() && ((long) (elapsedSeconds * 2.0) & 1L) == 0L) {
            CaretView caret = caretView();
            UiRenderSupport.drawRect(pipeline, inner.x() + caret.primaryX(), inner.y(), 2.0f, inner.height(),
                    ThemePalette.TEXT_PRIMARY, getAlpha());
            if (caret.isSplit()) {
                UiRenderSupport.drawRect(pipeline, inner.x() + caret.secondaryX(), inner.y() + inner.height() * 0.5f,
                        2.0f, inner.height() * 0.5f, ThemePalette.TEXT_MUTED, getAlpha());
            }
        }
    }
}
