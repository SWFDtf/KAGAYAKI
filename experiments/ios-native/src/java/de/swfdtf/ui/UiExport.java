package de.swfdtf.ui;

import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.GameDrawList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Schreibt die sichtbaren Screens als Zeichenliste fuer den iOS-Host, in denselben Farben und Massen wie
 * {@code renderSelf} der Widgets. Liegt in diesem Paket, weil das Vorschaubild-Widget paketintern ist.
 *
 * <p>Zeilen (TAB-getrennt, Koordinaten der logischen Buehne): {@code R x y w h radius fuellung rand randbreite
 * deckkraft}, {@code T x y w h groesse farbe mitte deckkraft text}, {@code I x y w h pfad deckkraft},
 * {@code B x y w h aktiv beschriftung}, {@code J x y w h pfad deckkraft} (gestrecktes Bild),
 * {@code D x y w h winkel farbe deckkraft} (Linie), {@code F x y w h maxLaenge wert}, {@code C x y w h} / {@code E}.</p>
 */
public final class UiExport {

    /** Wie {@code BubbleDialogueScreen.TAIL_SEGMENTS} (dort privat). */
    private static final int TAIL_SEGMENTS = 8;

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
            if (screen instanceof BubbleDialogueScreen bubbles) {
                export.bubbles(bubbles);
            }
        }
        return new Frame(export.out.toString(), export.inputs);
    }

    // Wie BubbleCanvasNode#renderSelf: Zipfel, Kasten, Namensschild, Text.
    private void bubbles(BubbleDialogueScreen screen) {
        for (BubbleDialogueScreen.BubbleEntry retained : screen.getRetainedBubbles()) {
            bubble(retained, 0.78f, Integer.MAX_VALUE);
        }
        if (screen.getActiveBubble() != null) {
            bubble(screen.getActiveBubble(), 1.0f, screen.visibleCharCount());
        }
    }

    private void bubble(BubbleDialogueScreen.BubbleEntry entry, float alpha, int visible) {
        BubbleDialogueScreen.BubbleLayoutConfig cfg = entry.layout();
        float dx = cfg.tailX() - (cfg.boxX() + cfg.boxW() * 0.5f);
        float dy = cfg.tailY() - (cfg.boxY() + cfg.boxH() * 0.5f);
        float startX = Math.clamp(cfg.boxX() + cfg.boxW() * 0.5f + dx * 0.35f, cfg.boxX() + 28.0f,
                cfg.boxX() + cfg.boxW() - 28.0f);
        float startY = Math.clamp(cfg.boxY() + cfg.boxH() * 0.5f + dy * 0.35f, cfg.boxY() + 20.0f,
                cfg.boxY() + cfg.boxH() - 20.0f);
        for (int i = 0; i <= TAIL_SEGMENTS; i++) {
            float t = i / (float) TAIL_SEGMENTS;
            float size = 26.0f * (1.0f - t) + 6.0f * t;
            box(new Rect2f(startX + (cfg.tailX() - startX) * t - size * 0.5f,
                    startY + (cfg.tailY() - startY) * t - size * 0.5f, size, size), size * 0.5f,
                    ThemePalette.PANEL_GLASS, ThemePalette.BORDER, 1.0f, alpha);
        }
        box(new Rect2f(cfg.boxX(), cfg.boxY(), cfg.boxW(), cfg.boxH()), 16.0f, ThemePalette.PANEL_GLASS,
                ThemePalette.BORDER, 1.5f, alpha);
        if (entry.speakerName() != null && !entry.speakerName().isBlank()) {
            box(new Rect2f(cfg.boxX() + 18.0f, cfg.boxY() - 22.0f, 220.0f, 36.0f), 8.0f, ThemePalette.ELEVATED,
                    ThemePalette.BORDER, 1.0f, alpha);
            String color = entry.speakerColorHex() != null && !entry.speakerColorHex().isBlank()
                    ? entry.speakerColorHex() : ThemePalette.ACCENT_HOVER;
            text(new Rect2f(cfg.boxX() + 28.0f, cfg.boxY() - 16.0f, 200.0f, 26.0f), 22.0f, color, false, alpha,
                    entry.speakerName());
        }
        String body = plain(entry.text());
        text(new Rect2f(cfg.boxX() + 20.0f, cfg.boxY() + 24.0f, Math.max(80.0f, cfg.boxW() - 40.0f),
                cfg.boxH() - 30.0f), 24.0f, ThemePalette.TEXT_PRIMARY, false, alpha,
                body.substring(0, Math.max(0, Math.min(visible, body.length()))));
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
        if (node instanceof GameDrawWidget drawing) {
            drawing(drawing, b, alpha);
        } else if (node instanceof TextWidget widget) {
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

    // Wie GameDrawWidget#renderSelf: die Befehle der @Draw-Methoden, auf die Flaeche beschnitten.
    private void drawing(GameDrawWidget widget, Rect2f area, float alpha) {
        if (widget.frame() == null) {
            return;
        }
        line("C", area);
        out.append('\n');
        float size = (float) GameDrawList.TEXT_SIZE;
        for (GameDrawList.Command command : widget.frame().commands()) {
            switch (command) {
                case GameDrawList.Rect r -> box(rect(area, r.x(), r.y(), r.w(), r.h()), 0, hex(r.color()), null, 0,
                        alpha);
                case GameDrawList.Line l -> segment(area, l, alpha);
                case GameDrawList.Image i -> {
                    line("J", rect(area, i.x(), i.y(), i.w(), i.h()));
                    field(widget.imagePath(i.image()));
                    field(Float.toString(alpha));
                    out.append('\n');
                }
                // Kein plain(): der Text wird nicht ausgewertet. y ist die Grundlinie.
                case GameDrawList.Text t -> {
                    if (!t.text().isEmpty()) {
                        line("T", new Rect2f(area.x() + (float) t.x(), area.y() + (float) t.y() - size * 0.95f,
                                Math.max(size, area.width() - (float) t.x()), size * 1.2f));
                        field(Float.toString(size * textScale));
                        field(hex(t.color()));
                        field("0");
                        field(Float.toString(alpha));
                        field(t.text());
                        out.append('\n');
                    }
                }
            }
        }
        out.append("E\n");
    }

    // Eine Linie ist ein um seine Mitte gedrehtes Rechteck (Winkel im Bogenmass).
    private void segment(Rect2f area, GameDrawList.Line l, float alpha) {
        float length = (float) Math.hypot(l.x2() - l.x1(), l.y2() - l.y1());
        float width = (float) Math.max(1, l.width());
        line("D", new Rect2f(area.x() + (float) (l.x1() + l.x2()) / 2 - length / 2,
                area.y() + (float) (l.y1() + l.y2()) / 2 - width / 2, length, width));
        field(Float.toString((float) Math.atan2(l.y2() - l.y1(), l.x2() - l.x1())));
        field(hex(l.color()));
        field(Float.toString(alpha));
        out.append('\n');
    }

    private static Rect2f rect(Rect2f area, double x, double y, double w, double h) {
        return new Rect2f(area.x() + (float) x, area.y() + (float) y, (float) w, (float) h);
    }

    // Der Host kennt nur #rrggbb und #rrggbbaa.
    private static String hex(String color) {
        return color.length() == 4 ? "#" + color.substring(1).replaceAll("(.)", "$1$1") : color;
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
