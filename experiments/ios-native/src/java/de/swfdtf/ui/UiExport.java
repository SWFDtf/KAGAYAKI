package de.swfdtf.ui;

import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Schreibt die sichtbaren Screens als Zeichenliste fuer den iOS-Host, in denselben Farben und Massen wie
 * {@code renderSelf} der Widgets. Liegt in diesem Paket, weil das Vorschaubild-Widget paketintern ist.
 *
 * <p>Zeilen (TAB-getrennt, Koordinaten der logischen Buehne): {@code R x y w h radius fuellung rand randbreite
 * deckkraft}, {@code T x y w h groesse farbe mitte deckkraft text}, {@code I x y w h pfad deckkraft},
 * {@code B x y w h aktiv beschriftung}, {@code F x y w h maxLaenge wert}, {@code C x y w h} / {@code E}.</p>
 */
public final class UiExport {

    private final StringBuilder out = new StringBuilder();
    private final List<TextInput> inputs = new ArrayList<>();
    private final float textScale;
    private boolean active;

    private UiExport(float textScale) {
        this.textScale = textScale;
    }

    /**
     * Zeichenliste samt den darin vorkommenden Textfeldern.
     *
     * @param list   Zeichenliste
     * @param inputs Textfelder in der Reihenfolge der {@code F}-Zeilen
     */
    public record Frame(String list, List<TextInput> inputs) {
    }

    /**
     * @param screens Screens mit dem Verlauf
     * @param textScale Faktor fuer jede Schriftgroesse (Regler "UI Text Scale"), wie der {@code FontManager}
     * @return Zeichenliste aller sichtbaren Screens von hinten nach vorn
     */
    public static Frame export(ScreenManager screens, float textScale) {
        UiExport export = new UiExport(textScale);
        List<Screen> visible = screens.getVisibleScreensSorted();
        Screen modal = screens.getTopModalScreen();
        // Was unter dem obersten Fenster liegt, ist nicht bedienbar und bekommt keine B- und F-Zeilen.
        export.active = modal == null;
        for (Screen screen : visible) {
            export.active |= screen == modal;
            if (screen.getRoot() != null) {
                export.node(screen.getRoot());
            }
        }
        return new Frame(export.out.toString(), export.inputs);
    }

    private void node(UiNode node) {
        if (!node.isVisible() || node.getAlpha() <= 0.0f) {
            return;
        }
        self(node);
        boolean clip = node instanceof Viewport;
        if (clip) {
            line("C", node.getBounds());
            out.append('\n');
        }
        for (UiNode child : node.getChildren().stream().sorted(Comparator.comparingInt(UiNode::getZIndex)).toList()) {
            node(child);
        }
        if (clip) {
            out.append("E\n");
        }
    }

    private void self(UiNode node) {
        Rect2f b = node.getBounds();
        float alpha = node.getAlpha();
        if (node instanceof TextButton button) {
            box(b, node.getCornerRadius(), button.getCurrentSurfaceColorHex(), button.getCurrentBorderColorHex(),
                    node.getBorderThickness(), alpha);
            text(button.getContentBounds(), button.getFontSize(), button.getCurrentTextColorHex(), true, alpha,
                    button.getText());
            clickable(node, b, button.getText());
        } else if (node instanceof TextInput input) {
            box(b, node.getCornerRadius(), ThemePalette.ELEVATED,
                    input.isFocused() ? ThemePalette.ACCENT_HOVER : ThemePalette.BORDER, 1.0f, alpha);
            boolean empty = input.getText().isEmpty();
            text(node.getContentBounds(), input.getFontSize(),
                    empty ? ThemePalette.TEXT_MUTED : ThemePalette.TEXT_PRIMARY, false, alpha,
                    empty ? input.getPlaceholder() : input.getText());
            if (active) {
                line("F", b);
                field(Integer.toString(input.getMaxLength()));
                field(input.getText());
                out.append('\n');
                inputs.add(input);
            }
        } else {
            if (node.getBackgroundColorHex() != null
                    || node.getBorderColorHex() != null && node.getBorderThickness() > 0.0f) {
                box(b, node.getCornerRadius(), node.getBackgroundColorHex(), node.getBorderColorHex(),
                        node.getBorderThickness(), alpha);
            }
            content(node, b, alpha);
        }
    }

    private void content(UiNode node, Rect2f b, float alpha) {
        if (node instanceof TextWidget widget) {
            String text = plain(widget.getText());
            if (widget.getTypewriter() != null) {
                int visible = widget.getTypewriter().getVisibleCharCount();
                text = text.substring(0, Math.max(0, Math.min(visible, text.length())));
            }
            text(widget.getContentBounds(), widget.getFontSize(), widget.getColorHex(), false, alpha, text);
        } else if (node instanceof Slider slider) {
            float height = Math.max(6.0f, Math.min(10.0f, b.height() * 0.35f));
            float y = b.y() + (b.height() - height) * 0.5f;
            float fill = b.width() * slider.getNormalizedValue();
            box(new Rect2f(b.x(), y, b.width(), height), height / 2, ThemePalette.ELEVATED, ThemePalette.BORDER, 1, alpha);
            box(new Rect2f(b.x(), y, fill, height), height / 2, ThemePalette.ACCENT_IDLE, null, 0, alpha);
            float knob = Math.min(b.height(), Math.max(16.0f, height * 2.0f));
            float x = Math.clamp(b.x() + fill - knob * 0.5f, b.x(), Math.max(b.x(), b.right() - knob));
            box(new Rect2f(x, b.y() + (b.height() - knob) * 0.5f, knob, knob), knob / 2, ThemePalette.TEXT_PRIMARY,
                    ThemePalette.BORDER, 1, alpha);
        } else if (node instanceof ToggleSwitch toggle) {
            float y = b.y() + (b.height() - 22) * 0.5f;
            box(new Rect2f(b.x() + 4, y, 44, 22), 11,
                    toggle.isToggled() ? ThemePalette.SUCCESS : ThemePalette.ELEVATED, ThemePalette.BORDER, 1.5f, alpha);
            float knob = toggle.isToggled() ? b.x() + 29 : b.x() + 7;
            box(new Rect2f(knob, y + 3, 16, 16), 8, ThemePalette.TEXT_PRIMARY, null, 0, alpha);
            text(new Rect2f(b.x() + 58, b.y() + 8, b.width() - 62, b.height() - 8), 20, ThemePalette.TEXT_PRIMARY,
                    false, alpha, toggle.getLabel());
            clickable(node, b, toggle.getLabel() + (toggle.isToggled() ? ": an" : ": aus"));
        } else if (node instanceof Checkbox checkbox) {
            float size = Math.min(24.0f, Math.max(14.0f, b.height() - 10.0f));
            float y = b.y() + (b.height() - size) * 0.5f;
            box(new Rect2f(b.x() + 4, y, size, size), 4,
                    checkbox.isChecked() ? ThemePalette.ACCENT_IDLE : ThemePalette.ELEVATED, ThemePalette.BORDER, 1.5f,
                    alpha);
            text(new Rect2f(b.x() + size + 14, b.y() + 8, b.width() - size - 18, b.height() - 8), 20,
                    ThemePalette.TEXT_PRIMARY, false, alpha, checkbox.getLabel());
            clickable(node, b, checkbox.getLabel() + (checkbox.isChecked() ? ": an" : ": aus"));
        } else if (node instanceof Bar bar) {
            float radius = Math.min(node.getCornerRadius(), b.height() * 0.5f);
            box(b, radius, bar.getTrackColorHex(), ThemePalette.BORDER, 1, alpha);
            box(bar.getFillBounds(), radius, bar.getFillColorHex(), null, 0, alpha);
        } else if (node instanceof SegmentedControl segments && !segments.getOptions().isEmpty()) {
            float width = b.width() / segments.getOptions().size();
            for (int i = 0; i < segments.getOptions().size(); i++) {
                Rect2f segment = new Rect2f(b.x() + i * width, b.y(), width, b.height());
                if (i == segments.getSelectedIndex()) {
                    box(segment, node.getCornerRadius(), ThemePalette.ACCENT_IDLE, null, 0, alpha);
                }
                text(segment, 18, i == segments.getSelectedIndex() ? ThemePalette.TEXT_PRIMARY : ThemePalette.TEXT_MUTED,
                        true, alpha, segments.getOptions().get(i));
                clickable(node, segment, segments.getOptions().get(i));
            }
        } else if (node instanceof SelectBox select) {
            box(b, node.getCornerRadius(), null, ThemePalette.BORDER, 1.5f, alpha);
            String display = select.getSelectedOption() + (select.isExpanded() ? " ▲" : " ▼");
            text(b, 20, ThemePalette.TEXT_PRIMARY, true, alpha, display);
            clickable(node, b, display);
        } else if (node instanceof UiMediaSupport.PreviewImageNode preview) {
            if (preview.getAssetPath() != null && !preview.getAssetPath().isBlank()) {
                line("I", node.getContentBounds());
                field(preview.getAssetPath());
                field(Float.toString(alpha));
                out.append('\n');
            } else {
                box(node.getContentBounds(), 4, ThemePalette.ELEVATED, null, 0, alpha);
                text(node.getContentBounds(), 18, ThemePalette.TEXT_MUTED, true, alpha, preview.getPlaceholderLabel());
            }
        }
    }

    private void clickable(UiNode node, Rect2f b, String label) {
        if (!active) {
            return;
        }
        line("B", b);
        field(node.isEnabled() ? "1" : "0");
        field(plain(label));
        out.append('\n');
    }

    private void box(Rect2f b, float radius, String fill, String border, float thickness, float alpha) {
        if (b.width() <= 0.0f || b.height() <= 0.0f) {
            return;
        }
        line("R", b);
        field(Float.toString(radius));
        field(fill == null ? "" : fill);
        field(border == null ? "" : border);
        field(Float.toString(border == null ? 0.0f : thickness));
        field(Float.toString(alpha));
        out.append('\n');
    }

    private void text(Rect2f b, float size, String color, boolean centered, float alpha, String markup) {
        String text = plain(markup);
        if (text.isEmpty()) {
            return;
        }
        line("T", b);
        field(Float.toString(size * textScale));
        field(color == null ? ThemePalette.TEXT_PRIMARY : color);
        field(centered ? "1" : "0");
        field(Float.toString(alpha));
        field(text);
        out.append('\n');
    }

    private void line(String kind, Rect2f b) {
        out.append(kind);
        field(Float.toString(b.x()));
        field(Float.toString(b.y()));
        field(Float.toString(b.width()));
        field(Float.toString(b.height()));
    }

    // U+2028 bricht im Host um, ohne die Zeile der Liste zu beenden.
    private void field(String value) {
        out.append('\t').append(value == null ? "" : value.replace('\t', ' ').replace('\n', '\u2028'));
    }

    private static String plain(String markup) {
        return markup == null ? "" : TextTagParser.parse(markup).plainText();
    }
}
