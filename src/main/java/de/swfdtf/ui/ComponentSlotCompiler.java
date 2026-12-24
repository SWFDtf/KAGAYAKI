package de.swfdtf.ui;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst.ScreenDef;
import de.swfdtf.parser.VJavaAst.ScreenItem;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wiederverwendbare {@code .vjava}-Komponenten mit Slot-Projektion ({@code #1931}).
 *
 * <p>{@code @component Card(title):} definiert eine Vorlage; {@code component "Card" title="x":} setzt sie ein.
 * {@code slot "name":} markiert die Einfügestelle (Kinder = Ersatzinhalt), {@code fill "name":} liefert Inhalt,
 * übrige Kinder gehen in {@code slot "default":}. Parameter sind nur in der eigenen Vorlage sichtbar ({@code {title}}
 * bzw. in {@code bind(...)}; {@code name=$player.name} bindet an den Zustand); Slot-Inhalt wird im Scope des
 * Aufrufers aufgelöst. {@code style "textbutton":} gilt nur für die eigenen Knoten. {@code on "aktion" do="neu":}
 * behandelt aufsteigende Aktionen (innen zuerst) und stoppt sie; mit {@code propagate=true} steigt die
 * ursprüngliche Aktion weiter.</p>
 */
public final class ComponentSlotCompiler {

    private static final Pattern DECLARATION =
            Pattern.compile("(?m)^@component[ \\t]+(\\w+)[ \\t]*(\\([^)]*\\))?[ \\t]*:");
    private static final Pattern BINDING = Pattern.compile("bind\\(([^()]*(?:\\([^()]*\\))?[^()]*)\\)");
    private static final String PREFIX = "component__";
    private static final String EVENT = "component-event:";
    private static final int MAX_DEPTH = 32;

    private record Handler(String action, String replacement, boolean propagate) {
    }

    private final Map<String, ScreenDef> components = new LinkedHashMap<>();
    private final Map<String, ScreenDef> screens = new LinkedHashMap<>();
    private final List<List<String>> chains = new ArrayList<>();

    private ComponentSlotCompiler() {
    }

    /**
     * Liest Komponenten und Screens aus einer Quelle.
     *
     * @param file   Dateiname für Meldungen
     * @param source {@code .vjava}-Text
     * @return Compiler
     */
    public static ComponentSlotCompiler parse(Path file, String source) {
        Matcher m = DECLARATION.matcher(source);
        String rewritten = m.replaceAll(r -> "screen " + PREFIX + r.group(1)
                + Matcher.quoteReplacement(r.group(2) == null ? "" : r.group(2)) + ":");
        ComponentSlotCompiler compiler = new ComponentSlotCompiler();
        for (ScreenDef def : VJavaParser.parse(file, rewritten).screens()) {
            if (def.name().startsWith(PREFIX)) {
                compiler.components.put(def.name().substring(PREFIX.length()), def);
            } else {
                compiler.screens.put(def.name(), def);
            }
        }
        return compiler;
    }

    /**
     * Löst alle Komponenten eines Screens auf.
     *
     * @param screenName Screen
     * @return Screen-Definition ohne Komponenten
     */
    public ScreenDef expand(String screenName) {
        ScreenDef def = screens.get(screenName);
        if (def == null) {
            throw new IllegalArgumentException("Unbekannter Screen " + screenName);
        }
        List<ScreenItem> items = expandItems(def.items(), List.of(), 0);
        return new ScreenDef(def.name(), def.parameters(), def.modal(), def.zOrder(), items, def.sourceFile(),
                def.lineNumber());
    }

    /**
     * Baut den Screen; Aktionen durchlaufen die Handler der umgebenden Komponenten.
     *
     * @param screenName Screen
     * @param runtime    Laufzeit oder {@code null}
     * @param dispatcher Empfänger der Aktionen
     * @return Screen
     */
    public Screen build(String screenName, ScriptRuntime runtime, Consumer<String> dispatcher) {
        ScreenDef def = expand(screenName);
        return ScreenAstBuilder.build(def, runtime, action -> {
            if (action.startsWith(EVENT)) {
                chains.get(Integer.parseInt(action.substring(EVENT.length()))).forEach(dispatcher);
            } else {
                dispatcher.accept(action);
            }
        });
    }

    /** Liste der Items; {@code outer} sind die Handler der umgebenden Komponenten, innerste zuerst. */
    private List<ScreenItem> expandItems(List<ScreenItem> items, List<List<Handler>> outer, int depth) {
        List<ScreenItem> out = new ArrayList<>();
        for (ScreenItem item : items) {
            if ("component".equals(item.keyword())) {
                out.addAll(instantiate(item, outer, depth + 1));
                continue;
            }
            Map<String, String> props = item.properties();
            String action = props.get("action");
            if (action != null && !outer.isEmpty() && !action.startsWith(EVENT)) {
                props = new LinkedHashMap<>(props);
                props.put("action", EVENT + chains.size());
                chains.add(bubble(action, outer));
            }
            out.add(new ScreenItem(item.keyword(), item.primaryArg(), props,
                    expandItems(item.children(), outer, depth), item.sourceFile(), item.lineNumber()));
        }
        return out;
    }

    private static List<String> bubble(String action, List<List<Handler>> levels) {
        List<String> dispatched = new ArrayList<>();
        String current = action;
        for (List<Handler> level : levels) {
            for (Handler h : level) {
                if (h.action().equals(current)) {
                    dispatched.add(h.replacement());
                    if (!h.propagate()) {
                        return dispatched;
                    }
                    break;
                }
            }
        }
        dispatched.add(current);
        return dispatched;
    }

    private List<ScreenItem> instantiate(ScreenItem use, List<List<Handler>> outer, int depth) {
        ScreenDef def = components.get(use.primaryArg());
        if (def == null || depth > MAX_DEPTH) {
            throw new IllegalArgumentException((def == null ? "Unbekannte Komponente " : "Rekursive Komponente ")
                    + use.primaryArg() + " (" + use.sourceFile() + ":" + use.lineNumber() + ")");
        }
        Map<String, String> arguments = new HashMap<>();
        for (String parameter : def.parameters()) {
            arguments.put(parameter.strip(), use.properties().getOrDefault(parameter.strip(), ""));
        }
        Map<String, List<ScreenItem>> fills = new HashMap<>();
        for (ScreenItem child : use.children()) {
            if ("fill".equals(child.keyword())) {
                fills.computeIfAbsent(child.primaryArg(), k -> new ArrayList<>()).addAll(child.children());
            } else {
                fills.computeIfAbsent("default", k -> new ArrayList<>()).add(child);
            }
        }
        Map<String, Map<String, String>> styles = new HashMap<>();
        List<Handler> handlers = new ArrayList<>();
        List<ScreenItem> body = new ArrayList<>();
        for (ScreenItem item : def.items()) {
            if ("style".equals(item.keyword())) {
                styles.put(item.primaryArg(), item.properties());
            } else if ("on".equals(item.keyword())) {
                handlers.add(new Handler(item.primaryArg(), substitute(item.properties().get("do"), arguments),
                        Boolean.parseBoolean(item.properties().get("propagate"))));
            } else {
                body.add(item);
            }
        }
        List<List<Handler>> chain = new ArrayList<>();
        chain.add(handlers);
        chain.addAll(outer);
        List<ScreenItem> out = new ArrayList<>();
        for (ScreenItem item : body) {
            out.addAll(template(item, arguments, styles, fills, outer, chain, depth));
        }
        return out;
    }

    private List<ScreenItem> template(ScreenItem item, Map<String, String> arguments,
                                      Map<String, Map<String, String>> styles, Map<String, List<ScreenItem>> fills,
                                      List<List<Handler>> callerChain, List<List<Handler>> chain, int depth) {
        if ("slot".equals(item.keyword())) {
            List<ScreenItem> content = fills.get(item.primaryArg());
            if (content != null) {
                // Inhalt gehört dem Aufrufer (bereits in dessen Scope ersetzt), Ereignisse steigen durch uns auf.
                return expandItems(content, chain, depth - 1);
            }
            List<ScreenItem> fallback = new ArrayList<>();
            item.children().forEach(c -> fallback.addAll(
                    template(c, arguments, styles, fills, callerChain, chain, depth)));
            return fallback;
        }
        Map<String, String> props = new LinkedHashMap<>(styles.getOrDefault(item.keyword(), Map.of()));
        props.putAll(item.properties());
        boolean passDown = "component".equals(item.keyword());
        props.replaceAll((k, v) -> passDown ? argument(v, arguments) : substitute(v, arguments));
        String primary = substitute(item.primaryArg(), arguments);
        if ("component".equals(item.keyword())) {
            // Argumente und Slot-Inhalt zuerst in unserem Scope auflösen, dann die innere Komponente bauen.
            List<ScreenItem> resolved = new ArrayList<>();
            item.children().forEach(c -> resolved.addAll(substituteContent(c, arguments, styles, fills)));
            return instantiate(new ScreenItem("component", primary, props, resolved, item.sourceFile(),
                    item.lineNumber()), chain, depth + 1);
        }
        String action = props.get("action");
        if (action != null) {
            props.put("action", EVENT + chains.size());
            chains.add(bubble(action, chain));
        }
        List<ScreenItem> children = new ArrayList<>();
        item.children().forEach(c -> children.addAll(
                template(c, arguments, styles, fills, callerChain, chain, depth)));
        return List.of(new ScreenItem(item.keyword(), primary, props, children, item.sourceFile(), item.lineNumber()));
    }

    /** Ersetzt Parameter und eigene Slots in Inhalt, der an eine innere Komponente weitergereicht wird. */
    private List<ScreenItem> substituteContent(ScreenItem item, Map<String, String> arguments,
                                               Map<String, Map<String, String>> styles,
                                               Map<String, List<ScreenItem>> fills) {
        if ("slot".equals(item.keyword())) {
            List<ScreenItem> content = fills.get(item.primaryArg());
            return content != null ? content : item.children().stream()
                    .flatMap(c -> substituteContent(c, arguments, styles, fills).stream()).toList();
        }
        Map<String, String> props = new LinkedHashMap<>(styles.getOrDefault(item.keyword(), Map.of()));
        props.putAll(item.properties());
        boolean passDown = "component".equals(item.keyword());
        props.replaceAll((k, v) -> passDown ? argument(v, arguments) : substitute(v, arguments));
        List<ScreenItem> children = item.children().stream()
                .flatMap(c -> substituteContent(c, arguments, styles, fills).stream()).toList();
        return List.of(new ScreenItem(item.keyword(), substitute(item.primaryArg(), arguments), props, children,
                item.sourceFile(), item.lineNumber()));
    }

    /** Weitergereichte Argumente behalten eine Zustandsbindung ({@code $pfad}). */
    private static String argument(String value, Map<String, String> arguments) {
        if (value.startsWith("{") && value.endsWith("}")) {
            String raw = arguments.get(value.substring(1, value.length() - 1));
            if (raw != null) {
                return raw;
            }
        }
        return substitute(value, arguments);
    }

    private static String substitute(String text, Map<String, String> arguments) {
        if (text == null) {
            return null;
        }
        String out = BINDING.matcher(text).replaceAll(r -> {
            String expression = r.group(1);
            for (Map.Entry<String, String> a : arguments.entrySet()) {
                if (a.getValue().startsWith("$")) {
                    expression = expression.replaceAll("(?<![\\w.])" + Pattern.quote(a.getKey()) + "(?![\\w])",
                            Matcher.quoteReplacement(a.getValue().substring(1)));
                }
            }
            return Matcher.quoteReplacement("bind(" + expression + ")");
        });
        // Ein Durchlauf über den Originaltext: eingesetzte Werte werden nicht erneut ersetzt.
        Matcher m = Pattern.compile("\\{(\\w+)}").matcher(out);
        return m.replaceAll(r -> {
            String value = arguments.get(r.group(1));
            if (value == null) {
                return Matcher.quoteReplacement(r.group());
            }
            return Matcher.quoteReplacement(value.startsWith("$") ? "[" + value.substring(1) + "]" : value);
        });
    }
}
