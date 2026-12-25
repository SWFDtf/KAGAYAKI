package de.swfdtf.web.stage2d;

import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.parser.ConditionEvaluator;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.AchievementManager;
import de.swfdtf.state.StateStore;
import de.swfdtf.ui.UiBindingExpression;
import de.swfdtf.web.stage3d.WebStage3D;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.dom.html.HTMLInputElement;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Projekt-Screens ({@code screen …:}) im Browser: HUD, Overlay ({@code overlay_screen}) und modale Fenster als DOM.
 * Deckt die Widgets frame, vbox, hbox, grid, fixed, text, textbutton, bar, slider und checkbox samt if/elif/else,
 * {@code visible}, {@code key} und {@code bind(…)} ab; alles andere wird einmal in der Konsole gemeldet.
 */
public final class ScreenBoard {

    private static final String ACHIEVEMENTS = "achievements";
    private static final Pattern ARGUMENT = Pattern.compile("\\(\\s*[\"']?([^\"',)]*)");
    private static final Pattern ACTION_TAG = Pattern.compile("\\{action:([^}]*)\\}");

    /** Speichern, Laden und Sprünge gehören dem Spiel. */
    public interface Host {
        /** Schnellspeichern. */
        void quickSave();

        /** Schnellladen. */
        void quickLoad();

        /** Nach einem Sprung neu zeichnen. */
        void changed();
    }

    private static ScreenBoard current;

    private final ScriptRuntime runtime;
    private final AchievementManager achievements;
    private final Host host;
    private final Map<String, HTMLElement> shown = new LinkedHashMap<>();
    private final Map<String, UiBindingExpression> bindings = new HashMap<>();
    private final List<String> warned = new ArrayList<>();

    /**
     * Legt die Verwaltung an; der {@code ScreenManager}-Ersatz der Java-Blöcke nutzt sie.
     *
     * @param runtime      Skriptlaufzeit
     * @param achievements Erfolge
     * @param host         Spielfunktionen
     */
    public ScreenBoard(ScriptRuntime runtime, AchievementManager achievements, Host host) {
        this.runtime = runtime;
        this.achievements = achievements;
        this.host = host;
        current = this;
        achievements.setOnUnlockListener(toast -> toast("Erfolg: " + toast.achievement().title()));
    }

    /**
     * Die aktive Verwaltung.
     *
     * @return {@code null} ohne laufendes Spiel
     */
    public static ScreenBoard current() {
        return current;
    }

    /**
     * Zeigt einen Screen.
     *
     * @param name Screenname
     * @return ob es ihn gibt
     */
    public boolean show(String name) {
        if (!ACHIEVEMENTS.equals(name) && !runtime.getProjectAst().screens().containsKey(name)) {
            warn("Screen fehlt: " + name);
            return false;
        }
        if (!shown.containsKey(name)) {
            shown.put(name, null);
            update();
        }
        return true;
    }

    /**
     * Schließt einen Screen.
     *
     * @param name Screenname
     * @return ob er offen war
     */
    public boolean hide(String name) {
        if (!shown.containsKey(name)) {
            return false;
        }
        HTMLElement element = shown.remove(name);
        if (element != null) {
            element.delete();
        }
        return true;
    }

    /**
     * Ob ein modaler Screen offen ist.
     *
     * @return {@code true} mit offenem Fenster
     */
    public boolean modal() {
        return shown.keySet().stream().anyMatch(this::isModal);
    }

    /** Baut geänderte Screens neu; {@code overlay_screen} bleibt bis zum Spielende sichtbar. */
    public void update() {
        String overlay = runtime.getProjectAst().configValues().get("overlay_screen");
        boolean playing = runtime.getStatus() != ScriptRuntime.Status.ENDED;
        for (String name : new String[] {overlay, "persistent_hud"}) {
            if (name != null && runtime.getProjectAst().screens().containsKey(name)) {
                if (playing && !shown.containsKey(name)) {
                    shown.put(name, null);
                } else if (!playing) {
                    hide(name);
                }
            }
        }
        for (String name : new ArrayList<>(shown.keySet())) {
            HTMLElement next = build(name);
            HTMLElement old = shown.get(name);
            if (old == null) {
                Window.current().getDocument().getBody().appendChild(next);
                shown.put(name, next);
            } else if (!html(old).equals(html(next))) {
                int scroll = scrollTop(old);
                old.getParentNode().replaceChild(next, old);
                setScrollTop(next, scroll);
                shown.put(name, next);
            }
        }
    }

    /**
     * Führt die Tastenbindung des obersten passenden Screens aus.
     *
     * @param key Taste wie {@code M} oder {@code ESCAPE}
     * @return ob die Taste verbraucht ist
     */
    public boolean key(String key) {
        List<String> order = new ArrayList<>(shown.keySet());
        order.sort(Comparator.comparingInt(this::zOrder).reversed());
        for (String name : order) {
            VJavaAst.ScreenDef def = runtime.getProjectAst().screens().get(name);
            for (VJavaAst.ScreenItem item : def == null ? List.<VJavaAst.ScreenItem>of() : def.items()) {
                if ("key".equals(item.keyword()) && item.primaryArg() != null
                        && item.primaryArg().toUpperCase(Locale.ROOT).replace("K_", "").equals(key)) {
                    run(item.properties().get("action"), name);
                    return true;
                }
            }
            if (isModal(name)) {
                if ("ESCAPE".equals(key)) {
                    hide(name);
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    private boolean isModal(String name) {
        VJavaAst.ScreenDef def = runtime.getProjectAst().screens().get(name);
        return def == null || def.modal();
    }

    private int zOrder(String name) {
        VJavaAst.ScreenDef def = runtime.getProjectAst().screens().get(name);
        return def == null ? 1000 : def.zOrder();
    }

    private HTMLElement build(String name) {
        HTMLDocument document = Window.current().getDocument();
        HTMLElement root = document.createElement("div");
        boolean modal = isModal(name);
        root.setClassName(modal ? "kg-screen kg-modal" : "kg-screen");
        root.setAttribute("data-screen", name);
        root.setAttribute("data-modal", String.valueOf(modal));
        if (modal) {
            root.setAttribute("role", "dialog");
            root.setAttribute("aria-label", name);
        }
        VJavaAst.ScreenDef def = runtime.getProjectAst().screens().get(name);
        if (def == null) {
            achievementList(document, root);
        } else {
            children(document, root, def.items(), name);
        }
        // Hat der Screen selbst keinen Schließen-Knopf, bekommt er einen.
        if (modal && root.querySelector("[data-close]") == null) {
            HTMLElement close = element(document, root, "button", "Schließen");
            close.setAttribute("data-close", "true");
            close.setAttribute("style", "pointer-events:auto;margin-top:8px");
            close.addEventListener("click", event -> hide(name));
        }
        return root;
    }

    private void achievementList(HTMLDocument document, HTMLElement root) {
        HTMLElement panel = element(document, root, "div", "");
        panel.setClassName("kg-at kg-frame kg-vbox");
        panel.setAttribute("style", "background:#161822;border-radius:12px;padding:16px;gap:8px;width:420px");
        element(document, panel, "strong", "Erfolge " + achievements.getUnlockedCount() + "/"
                + achievements.getTotalCount());
        for (AchievementManager.AchievementDef def : achievements.getAllAchievements()) {
            boolean done = achievements.isUnlocked(def.id());
            element(document, panel, "div", (done ? "[x] " : "[ ] ") + def.title() + ": " + def.description());
        }
    }

    private void children(HTMLDocument document, HTMLElement parent, List<VJavaAst.ScreenItem> items, String screen) {
        boolean matched = false;
        for (VJavaAst.ScreenItem item : items) {
            String keyword = item.keyword().toLowerCase(Locale.ROOT);
            switch (keyword) {
                case "if" -> {
                    matched = test(item.primaryArg());
                    if (matched) {
                        children(document, parent, item.children(), screen);
                    }
                }
                case "elif" -> {
                    if (!matched && test(item.primaryArg())) {
                        matched = true;
                        children(document, parent, item.children(), screen);
                    }
                }
                case "else" -> {
                    if (!matched) {
                        children(document, parent, item.children(), screen);
                    }
                }
                case "key", "java_block" -> {
                }
                default -> widget(document, parent, keyword, item, screen);
            }
        }
    }

    private void widget(HTMLDocument document, HTMLElement parent, String keyword, VJavaAst.ScreenItem item,
            String screen) {
        Map<String, String> props = item.properties();
        String visible = props.get("visible");
        if (visible != null && !"true".equals(evaluate(visible))) {
            return;
        }
        if ("draw".equals(keyword)) {
            canvas(document, parent, item);
            return;
        }
        StringBuilder style = new StringBuilder();
        HTMLElement element;
        switch (keyword) {
            case "frame", "vbox", "hbox", "fixed" -> {
                element = element(document, parent, "div", "");
                element.setClassName("frame".equals(keyword) ? "kg-frame" : "hbox".equals(keyword) ? "kg-hbox"
                        : "kg-vbox");
            }
            case "grid" -> {
                element = element(document, parent, "div", "");
                element.setClassName("kg-grid");
                String[] parts = item.primaryArg() == null ? new String[] {"1"} : item.primaryArg().trim()
                        .split("\\s+");
                style.append("grid-template-columns:repeat(").append(parts[0]).append(",minmax(0,1fr));");
            }
            case "text", "label" -> {
                element = element(document, parent, "div", text(item.primaryArg()));
                element.setClassName("kg-text");
            }
            case "textbutton", "button" -> {
                element = element(document, parent, "button", text(item.primaryArg()));
                String action = props.get("action");
                element.setAttribute("data-action", action == null ? "" : action);
                element.addEventListener("click", event -> run(action, screen));
                if (action != null && (action.startsWith("hide_screen:") || action.startsWith("Return(")
                        || action.startsWith("Hide("))) {
                    element.setAttribute("data-close", "true");
                }
            }
            case "bar" -> {
                element = element(document, parent, "progress", "");
                bar((HTMLElement) element, props.get("value"));
            }
            case "slider", "checkbox" -> element = input(document, parent, keyword, item);
            default -> {
                warnOnce("Screen-Widget fehlt im Web: " + keyword);
                return;
            }
        }
        if (props.containsKey("xpos") || props.containsKey("ypos")) {
            place(element, props, style);
        }
        length(style, "font-size", props.get("size"), "--f");
        length(style, "width", props.getOrDefault("width", props.get("xsize")), "--f");
        length(style, "gap", props.get("spacing"), "--f");
        length(style, "padding", props.get("padding"), "--f");
        length(style, "border-radius", props.get("corner_radius"), "--f");
        length(style, "border-width", props.get("border_thickness"), "--f");
        css(style, "color", props.get("color"));
        css(style, "background", props.get("background"));
        css(style, "border-color", props.get("border_color"));
        if (style.length() > 0) {
            element.setAttribute("style", style.toString());
        }
        if (!item.children().isEmpty()) {
            children(document, element, item.children(), screen);
        }
    }

    // Flaeche fuer @Draw in logischen Pixeln; DrawLayer zeichnet hinein.
    private static void canvas(HTMLDocument document, HTMLElement parent, VJavaAst.ScreenItem item) {
        Map<String, String> props = item.properties();
        int width = (int) number(props.getOrDefault("width", props.get("xsize")), 1920);
        int height = (int) number(props.getOrDefault("height", props.get("ysize")), 1080);
        HTMLElement canvas = element(document, parent, "canvas", "");
        canvas.setAttribute("data-draw", item.primaryArg() == null ? "" : item.primaryArg());
        canvas.setAttribute("width", String.valueOf(width));
        canvas.setAttribute("height", String.valueOf(height));
        String style = "flex:none;width:calc(" + width + "px * var(--s));height:calc(" + height + "px * var(--s));";
        if (props.containsKey("xpos") || props.containsKey("ypos")) {
            style += "position:fixed;left:calc(var(--ox) + " + number(props.get("xpos"), 0) + "px * var(--s));"
                    + "top:calc(var(--oy) + " + number(props.get("ypos"), 0) + "px * var(--s));";
        }
        canvas.setAttribute("style", style);
    }

    // Lage auf der 1920x1080-Bühne; untere Elemente hängen am unteren, mittige an der Mitte.
    private static void place(HTMLElement element, Map<String, String> props, StringBuilder style) {
        float x = number(props.get("xpos"), 0);
        float y = number(props.get("ypos"), 0);
        float width = number(props.getOrDefault("width", props.get("xsize")), 0);
        boolean lower = y > 700;
        element.setClassName(element.getClassName() + " kg-at" + (lower ? "" : " kg-upper"));
        style.append("--y:").append(y).append("px;");
        if (width > 0 && Math.abs(x + width / 2 - 960) < 60) {
            style.append("left:50%;transform:translateX(-50%);");
        } else {
            style.append("left:calc(var(--ox) + ").append(x).append("px * var(--s));");
        }
        if (lower) {
            style.append("bottom:max(8px, calc(var(--oy) + ").append(Math.max(0, 1080 - y - 90))
                    .append("px * var(--s)));");
        } else {
            style.append("top:calc(var(--oy) + ").append(y).append("px * var(--s));");
        }
    }

    private HTMLElement input(HTMLDocument document, HTMLElement parent, String keyword, VJavaAst.ScreenItem item) {
        HTMLElement label = element(document, parent, "label",
                "checkbox".equals(keyword) ? text(item.primaryArg()) : "");
        HTMLInputElement field = (HTMLInputElement) document.createElement("input");
        field.setAttribute("type", "checkbox".equals(keyword) ? "checkbox" : "range");
        label.appendChild(field);
        Matcher match = ARGUMENT.matcher(item.properties().getOrDefault("value", ""));
        String variable = match.find() ? match.group(1) : null;
        StateStore state = runtime.getStateStore();
        if (variable == null) {
            return label;
        }
        if ("checkbox".equals(keyword)) {
            if (ConditionEvaluator.isTruthy(state.get(variable))) {
                field.setAttribute("checked", "checked");
            }
            field.addEventListener("change", event -> state.set(variable, field.isChecked()));
        } else {
            field.setAttribute("max", "1");
            field.setAttribute("step", "0.05");
            field.setAttribute("value", String.valueOf(state.getDouble(variable, 0)));
            field.addEventListener("change",
                    event -> state.set(variable, Double.parseDouble(field.getValue())));
        }
        return label;
    }

    private void bar(HTMLElement element, String value) {
        Matcher match = ARGUMENT.matcher(value == null ? "" : value);
        if (match.find()) {
            String[] parts = value.substring(value.indexOf('(') + 1, value.lastIndexOf(')')).split(",");
            element.setAttribute("max", parts.length > 1 ? parts[1].trim() : "1");
            element.setAttribute("value", String.valueOf(runtime.getStateStore().getDouble(match.group(1), 0)));
        }
    }

    private boolean test(String condition) {
        try {
            return ConditionEvaluator.evaluateBoolean(condition, runtime.getStateStore(),
                    runtime.getPersistentAccess());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private String evaluate(String raw) {
        if (UiBindingExpression.directiveOf(raw) == null) {
            return raw;
        }
        try {
            UiBindingExpression expression = bindings.computeIfAbsent(raw, UiBindingExpression::compile);
            return UiBindingExpression.format(expression.evaluate(runtime.getStateStore()));
        } catch (RuntimeException ex) {
            warnOnce(ex.getMessage());
            return "";
        }
    }

    private String text(String raw) {
        if (raw == null) {
            return "";
        }
        StateStore state = runtime.getStateStore();
        String value = evaluate(raw);
        // TeaVM kennt Matcher.replaceAll(Function) nicht.
        value = WebStage3D.hints(value);
        value = ACTION_TAG.matcher(value).replaceAll("$1");
        value = TextTagParser.interpolateVariables(value, key -> state.has(key) ? state.get(key) : null);
        return value.replaceAll("\\{[^{}]*\\}", "");
    }

    private void run(String action, String screen) {
        if (action == null || action.isBlank()) {
            return;
        }
        String trimmed = action.trim();
        Matcher match = ARGUMENT.matcher(trimmed);
        String argument = match.find() ? match.group(1).trim() : "";
        if (trimmed.startsWith("show_screen:")) {
            show(trimmed.substring("show_screen:".length()).trim());
        } else if (trimmed.startsWith("hide_screen:")) {
            hide(trimmed.substring("hide_screen:".length()).trim());
        } else if (trimmed.startsWith("jump:")) {
            jump(trimmed.substring("jump:".length()).trim());
        } else if (trimmed.startsWith("Jump(")) {
            jump(argument);
        } else if (trimmed.startsWith("ShowMenu(")) {
            show(argument);
        } else if (trimmed.startsWith("Hide(")) {
            hide(argument);
        } else if (trimmed.startsWith("Return(")) {
            hide(screen);
        } else if (trimmed.startsWith("QuickSave(")) {
            host.quickSave();
        } else if (trimmed.startsWith("QuickLoad(")) {
            host.quickLoad();
        } else {
            warnOnce("Screen-Aktion fehlt im Web: " + trimmed);
        }
        update();
    }

    private void jump(String label) {
        runtime.jumpToLabel(label);
        host.changed();
    }

    private void warnOnce(String message) {
        if (!warned.contains(message)) {
            warned.add(message);
            warn(message);
        }
    }

    private static HTMLElement element(HTMLDocument document, HTMLElement parent, String tag, String content) {
        HTMLElement element = document.createElement(tag);
        element.setTextContent(content);
        parent.appendChild(element);
        return element;
    }

    private static float number(String value, float fallback) {
        try {
            return value == null ? fallback : Float.parseFloat(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static void length(StringBuilder style, String property, String value, String scale) {
        float number = number(value, Float.NaN);
        if (!Float.isNaN(number)) {
            style.append(property).append(":calc(").append(number).append("px * var(").append(scale).append("));");
        }
    }

    private static void css(StringBuilder style, String property, String value) {
        if (value != null && value.matches("#[0-9a-fA-F]{3,8}")) {
            style.append(property).append(':').append(value).append(';');
        }
    }

    @JSBody(params = "text", script = """
            const toast = document.body.appendChild(document.createElement('div'));
            toast.className = 'kg-toast';
            toast.setAttribute('role', 'status');
            toast.textContent = text;
            setTimeout(() => toast.remove(), 4000);""")
    private static native void toast(String text);

    @JSBody(params = "element", script = "return element.outerHTML;")
    private static native String html(HTMLElement element);

    @JSBody(params = "element", script = "return element.scrollTop | 0;")
    private static native int scrollTop(HTMLElement element);

    @JSBody(params = {"element", "value"}, script = "element.scrollTop = value;")
    private static native void setScrollTop(HTMLElement element, int value);

    @JSBody(params = "message", script = "console.warn(message);")
    private static native void warn(String message);
}
