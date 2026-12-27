package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser und Compile-Time-Validierung der Tilemap-Deklaration ({@code @tilemap}, {@code @layer},
 * {@code @autotile} vor {@code tilemap <Name>}, {@code #3833}).
 *
 * <p>Zweistufig: {@link #parseDeclaration} prüft Syntax und lokale Wertebereiche und wirft eine
 * {@link VJavaParseException}; {@link #validate} liefert semantische {@link VJavaTilemapAst.Diagnostic}s mit dem
 * Linter-Code {@value #CODE_ATLAS_OR_CYCLE} für fehlende Atlas-Referenzen und zyklische Ebenenabhängigkeiten
 * sowie {@value #CODE_UNKNOWN_LAYER} für Verweise auf unbekannte Ebenen. {@link VJavaParser} legt gültige
 * Deklarationen als {@link VJavaAst.CoreDeclaration} mit Schlüsselwort {@code tilemap} ab.</p>
 */
public final class VJavaTilemapDslParser {

    /** Schlüsselwort der Deklarationszeile. */
    public static final String TILEMAP_KEYWORD = "tilemap";
    /** Linter-Code für fehlende Atlas-Referenzen und zyklische Ebenenabhängigkeiten. */
    public static final String CODE_ATLAS_OR_CYCLE = "WLD-104";
    /** Linter-Code für Verweise auf unbekannte Ebenen. */
    public static final String CODE_UNKNOWN_LAYER = "WLD-105";

    private static final Map<String, Set<String>> ARGUMENTS = Map.of(
            "tilemap", Set.of("width", "height", "tileSize", "atlas"),
            "layer", Set.of("name", "atlas", "parallax", "after"),
            "autotile", Set.of("layer", "rule", "atlas"));
    private static final Set<String> RULES = Set.of("blob47", "wang-edge", "wang-corner");
    private static final Pattern ANNOTATION = Pattern.compile("@([A-Za-z]+)\\s*(?:\\((.*)\\))?\\s*");
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?");

    private VJavaTilemapDslParser() {
    }

    /**
     * Prüft, ob eine Zeile eine Tilemap-Deklaration einleitet.
     *
     * @param lineText Zeilentext
     * @return {@code true} bei {@code @tilemap/@layer/@autotile} oder {@code tilemap}-Schlüsselwort
     */
    public static boolean isTopLevelStart(String lineText) {
        String text = lineText.trim();
        if (text.startsWith("@")) {
            Matcher m = ANNOTATION.matcher(text);
            return m.matches() && ARGUMENTS.containsKey(m.group(1));
        }
        return text.equals(TILEMAP_KEYWORD) || text.startsWith(TILEMAP_KEYWORD + " ");
    }

    /**
     * Prüft, ob eine Zeile eine Annotationszeile ist.
     *
     * @param lineText Zeilentext
     * @return {@code true} bei {@code @...}
     */
    public static boolean isAnnotationLine(String lineText) {
        return lineText.trim().startsWith("@");
    }

    /**
     * Parst alle Tilemap-Deklarationen eines Quelltexts (andere Zeilen werden ignoriert).
     *
     * @param sourceFile logische Quelldatei
     * @param source     Quelltext
     * @return Deklarationen in Dateireihenfolge
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static List<VJavaTilemapAst.TilemapDecl> parse(String sourceFile, String source) {
        List<VJavaTilemapAst.TilemapDecl> result = new ArrayList<>();
        String[] lines = source.split("\\r\\n|\\r|\\n", -1);
        List<String> pending = new ArrayList<>();
        int pendingStart = 0;
        for (int i = 0; i < lines.length; i++) {
            String text = lines[i].trim();
            if (text.startsWith("@") && isTopLevelStart(text)) {
                if (pending.isEmpty()) {
                    pendingStart = i + 1;
                }
                // Leerzeilen als Platzhalter, damit Zeilennummern stimmen.
                while (pending.size() < i + 1 - pendingStart) {
                    pending.add("");
                }
                pending.add(text);
            } else if (text.equals(TILEMAP_KEYWORD) || text.startsWith(TILEMAP_KEYWORD + " ")) {
                pending.add(text);
                result.add(parseDeclaration(sourceFile, String.join("\n", pending),
                        pendingStart == 0 ? i + 1 : pendingStart));
                pending.clear();
                pendingStart = 0;
            } else if (!pending.isEmpty() && !text.isEmpty()) {
                throw new VJavaParseException(sourceFile, i + 1, "Annotation ohne nachfolgende 'tilemap'-Deklaration");
            }
        }
        if (!pending.isEmpty()) {
            throw new VJavaParseException(sourceFile, pendingStart,
                    "Annotation ohne nachfolgende 'tilemap'-Deklaration");
        }
        return result;
    }

    /**
     * Parst und prüft eine einzelne Deklaration syntaktisch.
     *
     * @param sourceFile logische Quelldatei
     * @param source     Annotationszeilen gefolgt von der {@code tilemap}-Zeile
     * @param firstLine  1-basierte Zeilennummer der ersten Zeile
     * @return Deklaration
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static VJavaTilemapAst.TilemapDecl parseDeclaration(String sourceFile, String source, int firstLine) {
        String[] lines = source.split("\\r\\n|\\r|\\n");
        String name = null;
        Map<String, Object> mapArgs = null;
        List<VJavaTilemapAst.Layer> layers = new ArrayList<>();
        List<VJavaTilemapAst.AutoTile> autoTiles = new ArrayList<>();
        Set<String> layerNames = new HashSet<>();
        for (int i = 0; i < lines.length; i++) {
            int line = firstLine + i;
            String text = lines[i].trim();
            if (text.isEmpty()) {
                continue;
            }
            if (name != null) {
                throw new VJavaParseException(sourceFile, line, "Unerwarteter Text nach der tilemap-Deklaration");
            }
            if (text.startsWith("@")) {
                Matcher m = ANNOTATION.matcher(text);
                if (!m.matches() || !ARGUMENTS.containsKey(m.group(1))) {
                    throw new VJavaParseException(sourceFile, line, "Ungültige Annotation: " + text);
                }
                String ann = m.group(1);
                Map<String, Object> args = parseArguments(sourceFile, ann, m.group(2), line);
                switch (ann) {
                    case "tilemap" -> {
                        if (mapArgs != null) {
                            throw new VJavaParseException(sourceFile, line, "@tilemap doppelt");
                        }
                        mapArgs = args;
                        mapArgs.put("#line", line);
                    }
                    case "layer" -> {
                        String layerName = requireString(sourceFile, args, "name", ann, line);
                        if (!IDENTIFIER.matcher(layerName).matches()) {
                            throw new VJavaParseException(sourceFile, line, "Ungültiger Ebenenname: " + layerName);
                        }
                        if (!layerNames.add(layerName)) {
                            throw new VJavaParseException(sourceFile, line, "Ebene '" + layerName + "' doppelt");
                        }
                        double parallax = args.containsKey("parallax") ? number(sourceFile, args, "parallax", line)
                                : 1.0;
                        if (!(parallax >= 0.0)) {
                            throw new VJavaParseException(sourceFile, line, "parallax muss >= 0 sein");
                        }
                        List<String> after = new ArrayList<>();
                        if (args.get("after") instanceof String s) {
                            Arrays.stream(s.split(",")).map(String::trim).filter(t -> !t.isEmpty())
                                    .forEach(after::add);
                        } else if (args.containsKey("after")) {
                            throw new VJavaParseException(sourceFile, line, "after muss ein String sein");
                        }
                        layers.add(new VJavaTilemapAst.Layer(layerName, optionalString(sourceFile, args, "atlas",
                                line), parallax, after, line));
                    }
                    default -> {
                        String rule = requireString(sourceFile, args, "rule", ann, line);
                        if (!RULES.contains(rule)) {
                            throw new VJavaParseException(sourceFile, line, "Unbekannte Auto-Tile-Regel '" + rule
                                    + "' (erlaubt: " + new TreeSet<>(RULES) + ")");
                        }
                        autoTiles.add(new VJavaTilemapAst.AutoTile(requireString(sourceFile, args, "layer", ann,
                                line), rule, optionalString(sourceFile, args, "atlas", line), line));
                    }
                }
            } else if (text.startsWith(TILEMAP_KEYWORD)) {
                String rest = text.substring(TILEMAP_KEYWORD.length()).trim();
                if (!IDENTIFIER.matcher(rest).matches()) {
                    throw new VJavaParseException(sourceFile, line, "Erwartet 'tilemap <Name>', gefunden: '" + text
                            + "'");
                }
                name = rest;
            } else {
                throw new VJavaParseException(sourceFile, line, "Unerwartete Zeile in Tilemap-Deklaration: " + text);
            }
        }
        if (name == null) {
            throw new VJavaParseException(sourceFile, firstLine, "Tilemap-Deklaration ohne 'tilemap <Name>'");
        }
        if (mapArgs == null) {
            throw new VJavaParseException(sourceFile, firstLine, "tilemap '" + name + "' benötigt @tilemap(...)");
        }
        int mapLine = (Integer) mapArgs.get("#line");
        int width = positiveInt(sourceFile, mapArgs, "width", mapLine);
        int height = positiveInt(sourceFile, mapArgs, "height", mapLine);
        int tileSize = positiveInt(sourceFile, mapArgs, "tileSize", mapLine);
        if (layers.isEmpty()) {
            throw new VJavaParseException(sourceFile, firstLine, "tilemap '" + name + "' benötigt mindestens ein "
                    + "@layer");
        }
        return new VJavaTilemapAst.TilemapDecl(name, width, height, tileSize,
                optionalString(sourceFile, mapArgs, "atlas", mapLine), layers, autoTiles, sourceFile, firstLine);
    }

    /**
     * Semantische Compile-Time-Prüfung: Atlas-Referenzen und Ebenenabhängigkeiten.
     *
     * @param decls       Deklarationen
     * @param atlasExists prüft, ob ein Atlas-Pfad im Projekt existiert
     * @return Diagnosen (leer = fehlerfrei)
     */
    public static List<VJavaTilemapAst.Diagnostic> validate(List<VJavaTilemapAst.TilemapDecl> decls,
                                                            Predicate<String> atlasExists) {
        List<VJavaTilemapAst.Diagnostic> out = new ArrayList<>();
        for (VJavaTilemapAst.TilemapDecl d : decls) {
            String file = d.sourceFile();
            checkAtlas(d.atlas(), "tilemap '" + d.name() + "'", file, d.lineNumber(), atlasExists, out);
            Map<String, VJavaTilemapAst.Layer> byName = new LinkedHashMap<>();
            for (VJavaTilemapAst.Layer l : d.layers()) {
                byName.put(l.name(), l);
                if (l.atlas() != null) {
                    checkAtlas(l.atlas(), "layer '" + l.name() + "'", file, l.lineNumber(), atlasExists, out);
                } else if (d.atlas() == null) {
                    out.add(new VJavaTilemapAst.Diagnostic(CODE_ATLAS_OR_CYCLE, "Missing atlas reference for layer '"
                            + l.name() + "' of tilemap '" + d.name() + "'", file, l.lineNumber()));
                }
            }
            for (VJavaTilemapAst.AutoTile a : d.autoTiles()) {
                if (!byName.containsKey(a.layer())) {
                    out.add(new VJavaTilemapAst.Diagnostic(CODE_UNKNOWN_LAYER, "@autotile references unknown layer '"
                            + a.layer() + "'", file, a.lineNumber()));
                }
                if (a.atlas() != null) {
                    checkAtlas(a.atlas(), "autotile of layer '" + a.layer() + "'", file, a.lineNumber(),
                            atlasExists, out);
                }
            }
            Map<String, List<String>> edges = new HashMap<>();
            for (VJavaTilemapAst.Layer l : d.layers()) {
                for (String dep : l.after()) {
                    if (!byName.containsKey(dep)) {
                        out.add(new VJavaTilemapAst.Diagnostic(CODE_UNKNOWN_LAYER, "Layer '" + l.name()
                                + "' depends on unknown layer '" + dep + "'", file, l.lineNumber()));
                    }
                }
                edges.put(l.name(), l.after());
            }
            List<String> cycle = findCycle(byName.keySet(), edges);
            if (!cycle.isEmpty()) {
                out.add(new VJavaTilemapAst.Diagnostic(CODE_ATLAS_OR_CYCLE, "Cyclic layer dependency in tilemap '"
                        + d.name() + "': " + String.join(" -> ", cycle), file,
                        byName.get(cycle.get(0)).lineNumber()));
            }
        }
        return out;
    }

    /**
     * Topologische Zeichenreihenfolge der Ebenen (Abhängigkeiten zuerst, sonst Deklarationsreihenfolge).
     *
     * @param decl gültige Deklaration ohne Zyklen
     * @return Ebenennamen in Zeichenreihenfolge
     * @throws IllegalArgumentException bei Zyklus oder unbekannter Ebene
     */
    public static List<String> drawOrder(VJavaTilemapAst.TilemapDecl decl) {
        Map<String, List<String>> edges = new LinkedHashMap<>();
        for (VJavaTilemapAst.Layer l : decl.layers()) {
            edges.put(l.name(), l.after());
        }
        if (!findCycle(edges.keySet(), edges).isEmpty()) {
            throw new IllegalArgumentException("cyclic layer dependency in tilemap " + decl.name());
        }
        List<String> order = new ArrayList<>();
        Set<String> done = new HashSet<>();
        for (String n : edges.keySet()) {
            visit(n, edges, done, order);
        }
        return order;
    }

    private static void visit(String n, Map<String, List<String>> edges, Set<String> done, List<String> order) {
        if (!edges.containsKey(n)) {
            throw new IllegalArgumentException("unknown layer " + n);
        }
        if (!done.add(n)) {
            return;
        }
        for (String dep : edges.get(n)) {
            visit(dep, edges, done, order);
        }
        order.add(n);
    }

    private static List<String> findCycle(Set<String> nodes, Map<String, List<String>> edges) {
        Set<String> finished = new HashSet<>();
        for (String start : nodes) {
            List<String> cycle = dfs(start, edges, finished, new LinkedHashSet<>());
            if (!cycle.isEmpty()) {
                return cycle;
            }
        }
        return List.of();
    }

    private static List<String> dfs(String n, Map<String, List<String>> edges, Set<String> finished,
                                    Set<String> onPath) {
        if (finished.contains(n) || !edges.containsKey(n)) {
            return List.of();
        }
        if (!onPath.add(n)) {
            List<String> all = new ArrayList<>(onPath);
            List<String> cycle = new ArrayList<>(all.subList(all.indexOf(n), all.size()));
            cycle.add(n);
            return cycle;
        }
        for (String dep : edges.get(n)) {
            List<String> c = dfs(dep, edges, finished, onPath);
            if (!c.isEmpty()) {
                return c;
            }
        }
        onPath.remove(n);
        finished.add(n);
        return List.of();
    }

    private static void checkAtlas(String atlas, String what, String file, int line, Predicate<String> exists,
                                   List<VJavaTilemapAst.Diagnostic> out) {
        if (atlas != null && !exists.test(atlas)) {
            out.add(new VJavaTilemapAst.Diagnostic(CODE_ATLAS_OR_CYCLE, "Missing atlas reference '" + atlas + "' in "
                    + what, file, line));
        }
    }

    private static Map<String, Object> parseArguments(String file, String ann, String text, int line) {
        Map<String, Object> args = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return args;
        }
        Set<String> allowed = ARGUMENTS.get(ann);
        for (String part : splitTopLevel(text)) {
            int eq = part.indexOf('=');
            if (eq <= 0) {
                throw new VJavaParseException(file, line, "Erwartet 'name=wert' in @" + ann + ": " + part);
            }
            String key = part.substring(0, eq).trim();
            if (!allowed.contains(key)) {
                throw new VJavaParseException(file, line, "Unbekanntes Argument '" + key + "' für @" + ann
                        + " (erlaubt: " + new TreeSet<>(allowed) + ")");
            }
            if (args.containsKey(key)) {
                throw new VJavaParseException(file, line, "Argument '" + key + "' doppelt in @" + ann);
            }
            String v = part.substring(eq + 1).trim();
            if (NUMBER.matcher(v).matches()) {
                args.put(key, Double.valueOf(v));
            } else if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
                args.put(key, v.substring(1, v.length() - 1));
            } else {
                throw new VJavaParseException(file, line, "Ungültiger Wert: '" + v + "'");
            }
        }
        return args;
    }

    private static List<String> splitTopLevel(String text) {
        List<String> parts = new ArrayList<>();
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && c == ',') {
                parts.add(text.substring(start, i).trim());
                start = i + 1;
            }
        }
        parts.add(text.substring(start).trim());
        return parts;
    }

    private static String requireString(String file, Map<String, Object> args, String key, String ann, int line) {
        if (!(args.get(key) instanceof String s) || s.isBlank()) {
            throw new VJavaParseException(file, line, "@" + ann + " benötigt " + key + "=\"...\"");
        }
        return s;
    }

    private static String optionalString(String file, Map<String, Object> args, String key, int line) {
        Object v = args.get(key);
        if (v == null) {
            return null;
        }
        if (!(v instanceof String s) || s.isBlank()) {
            throw new VJavaParseException(file, line, key + " muss ein nicht leerer String sein");
        }
        return s;
    }

    private static double number(String file, Map<String, Object> args, String key, int line) {
        if (!(args.get(key) instanceof Double d)) {
            throw new VJavaParseException(file, line, key + " muss eine Zahl sein");
        }
        return d;
    }

    private static int positiveInt(String file, Map<String, Object> args, String key, int line) {
        if (!args.containsKey(key)) {
            throw new VJavaParseException(file, line, "@tilemap benötigt " + key + "=<Ganzzahl>");
        }
        double d = number(file, args, key, line);
        if (d != Math.rint(d) || d < 1 || d > 1 << 20) {
            throw new VJavaParseException(file, line, key + " muss eine positive Ganzzahl sein");
        }
        return (int) d;
    }
}
