package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pseudo-Lokalisierung im Testlauf ({@code #1951}): UI-Texte werden akzentuiert, um 40 % verlängert und
 * geklammert; danach meldet der Lauf Textboxen, die den Text abschneiden.
 */
public final class PseudoLocaleStressMode {

    private static final String PLAIN = "AaCcDdEeGgHhIiLlNnOoRrSsTtUuYyZz";
    private static final String ACCENT = "ÅåÇçĎďÉéĜĝĤĥÎîĹĺÑñÖöŔŕŠšŤťÛûÝýŽž";
    private static final String FILL = "ééé ";
    private static final Pattern KEEP = Pattern.compile("\\{[^}]*\\}|\\[[^\\]]*\\]|%[0-9$.]*[a-zA-Z]");

    /**
     * Abgeschnittene Textbox.
     *
     * @param screen Screen
     * @param nodeId Widget-ID
     * @param text   Pseudo-Text
     * @param needed benötigte Größe
     * @param bounds verfügbare Box
     */
    public record Clip(String screen, String nodeId, String text, Vec2f needed, Rect2f bounds) {
    }

    private PseudoLocaleStressMode() {
    }

    /**
     * Verwandelt einen String; Platzhalter und Tags bleiben unverändert.
     *
     * @param text Original
     * @return {@code [Ťéxť ééé]}
     */
    public static String pseudo(String text) {
        StringBuilder out = new StringBuilder("[");
        Matcher keep = KEEP.matcher(text);
        int from = 0;
        while (keep.find()) {
            accent(out, text.substring(from, keep.start()));
            out.append(keep.group());
            from = keep.end();
        }
        accent(out, text.substring(from));
        int extra = (int) Math.ceil(text.length() * 0.4);
        for (int i = 0; i < extra; i++) {
            out.append(FILL.charAt(i % FILL.length()));
        }
        return out.append(']').toString();
    }

    private static void accent(StringBuilder out, String part) {
        for (char c : part.toCharArray()) {
            int i = PLAIN.indexOf(c);
            out.append(i < 0 ? c : ACCENT.charAt(i));
        }
    }

    /**
     * Ersetzt alle Texte der sichtbaren Screens, legt neu aus und meldet Überläufe. Verändert die Widgets;
     * nur für Testläufe.
     *
     * @param manager Screen-Stapel
     * @return abgeschnittene Textboxen
     */
    public static List<Clip> run(ScreenManager manager) {
        List<Screen> screens = manager.getVisibleScreensSorted();
        screens.forEach(s -> replace(s.getRoot()));
        List<Clip> clips = new ArrayList<>();
        for (Screen screen : screens) {
            screen.layout(manager.getLogicalWidth(), manager.getLogicalHeight());
            collect(screen.getName(), screen.getRoot(), clips);
        }
        return clips;
    }

    private static void replace(UiNode node) {
        if (node == null) {
            return;
        }
        // Die äußere Klammer wird für den TextTagParser verdoppelt ("[[" zeigt "[").
        if (node instanceof TextWidget widget && !widget.getText().isEmpty()) {
            widget.setText("[" + pseudo(widget.getText()));
        } else if (node instanceof TextButton button && !button.getText().isEmpty()) {
            button.setText("[" + pseudo(button.getText()));
        }
        node.getChildren().forEach(PseudoLocaleStressMode::replace);
    }

    private static void collect(String screen, UiNode node, List<Clip> clips) {
        if (node == null || !node.isVisible()) {
            return;
        }
        Rect2f box = node.getContentBounds();
        if (node instanceof TextWidget widget && !widget.getText().isEmpty()) {
            String raw = widget.getText();
            Vec2f needed = UiRenderSupport.measureText(raw, widget.getFontSize(), 1.0f, box.width());
            if (needed.x() > box.width() + 0.5f || needed.y() > box.height() + 0.5f) {
                clips.add(new Clip(screen, node.getId(), raw, needed, box));
            }
        } else if (node instanceof TextButton button && !button.getText().isEmpty()) {
            Vec2f needed = UiRenderSupport.measureText(button.getText(), button.getFontSize(), 1.0f,
                    Float.MAX_VALUE);
            if (needed.x() > node.getBounds().width() + 0.5f) {
                clips.add(new Clip(screen, node.getId(), button.getText(), needed, node.getBounds()));
            }
        }
        node.getChildren().forEach(child -> collect(screen, child, clips));
    }
}
