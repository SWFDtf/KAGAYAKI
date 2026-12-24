package de.swfdtf.parser;

import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.parser.VJavaAst.Statement;
import de.swfdtf.parser.VJavaLexer.Token;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Zeilenparser der 3D-Anweisungen und der Zeilen in {@code object3d}-/{@code room3d}-Bloecken. Zahlenwerte bleiben
 * Ausdruecke (ein durch Leerraum getrenntes Wort, sonst klammern) und werden erst zur Laufzeit ausgewertet.
 */
final class VJavaStage3DDslParser {

    /** Anweisungen, die auch in {@code room3d} stehen duerfen. */
    static final Set<String> STATEMENTS = Set.of("spawn3d", "despawn3d", "set3d", "camera3d", "fog3d",
            "material3d", "light3d", "sun3d", "sky3d", "bloom3d", "zone3d");

    private static final Set<String> PROPERTIES =
            Set.of("position", "rotation", "scale", "color", "visible", "animation");

    private VJavaStage3DDslParser() {
    }

    static VJavaParseException error(Token token, String message) {
        return new VJavaParseException(token.sourceFile(), token.lineNumber(), message);
    }

    static Statement spawn3d(Token token) {
        List<String> parts = arguments(token);
        int at = parts.indexOf("at");
        if (at < 1 || at > 2 || parts.size() != at + 4) {
            throw error(token, "Expected 'spawn3d [<id>] <object> at <x> <y> <z>'");
        }
        String object = unquote(parts.get(at - 1));
        String id = at == 2 ? unquote(parts.get(0)) : object;
        return new VJavaAst.Spawn3DStatement(id, object, parts.get(at + 1), parts.get(at + 2), parts.get(at + 3),
                token.sourceFile(), token.lineNumber());
    }

    static Statement despawn3d(Token token) {
        List<String> parts = arguments(token);
        if (parts.size() != 1) {
            throw error(token, "Expected 'despawn3d <id>'");
        }
        return new VJavaAst.Despawn3DStatement(unquote(parts.get(0)), token.sourceFile(), token.lineNumber());
    }

    static Statement set3d(Token token) {
        List<String> parts = arguments(token);
        String duration = "0";
        int size = parts.size();
        if (size > 3 && "duration".equals(parts.get(size - 2))) {
            duration = parts.get(size - 1);
            parts = parts.subList(0, size - 2);
        }
        String property = parts.size() > 1 ? parts.get(1) : "";
        if (!PROPERTIES.contains(property)) {
            throw error(token, "Expected 'set3d <id> position|rotation|scale|color|visible|animation <values>"
                    + " [duration <s>]'");
        }
        int expected = property.equals("position") || property.equals("rotation") ? 3 : 1;
        if (parts.size() != 2 + expected) {
            throw error(token, "'set3d ... " + property + "' expects " + expected + " value(s)");
        }
        if (!"0".equals(duration) && (property.equals("visible") || property.equals("animation"))) {
            throw error(token, "'set3d ... " + property + "' has no duration");
        }
        List<String> values = new ArrayList<>(parts.subList(2, parts.size()));
        if (property.equals("color")) {
            checkColor(token, values.get(0));
        }
        return new VJavaAst.Set3DStatement(unquote(parts.get(0)), property, values, duration,
                token.sourceFile(), token.lineNumber());
    }

    static Statement camera3d(Token token) {
        List<String> parts = arguments(token);
        String mode = parts.isEmpty() ? "" : parts.get(0).toLowerCase(Locale.ROOT);
        boolean timed = parts.size() == 6 && "duration".equals(parts.get(4));
        if (parts.size() != 4 && !timed) {
            throw error(token, "Expected 'camera3d <move|look_at> <x> <y> <z> [duration <s>]'");
        }
        if (!"move".equals(mode) && !"look_at".equals(mode)) {
            throw error(token, "Unknown camera3d mode '" + parts.get(0) + "', expected 'move' or 'look_at'");
        }
        return new VJavaAst.Camera3DStatement(mode, parts.get(1), parts.get(2), parts.get(3),
                timed ? parts.get(5) : "0", token.sourceFile(), token.lineNumber());
    }

    static Statement fog3d(Token token) {
        List<String> parts = arguments(token);
        if (parts.isEmpty() || parts.size() % 2 == 0) {
            throw error(token, "Expected 'fog3d <color> [density <d>] [falloff <f>]'");
        }
        checkColor(token, parts.get(0));
        String density = "0.03";
        double falloff = 0.0;
        for (int i = 1; i < parts.size(); i += 2) {
            switch (parts.get(i)) {
                case "density" -> density = parts.get(i + 1);
                case "falloff" -> falloff = number(token, parts.get(i + 1), "fog3d falloff");
                default -> throw error(token, "Unknown option in 'fog3d': " + parts.get(i));
            }
        }
        return new VJavaAst.Fog3DStatement(unquote(parts.get(0)), density, falloff,
                token.sourceFile(), token.lineNumber());
    }

    static Statement light3d(Token token) {
        List<String> parts = arguments(token);
        if (parts.size() == 2 && "off".equals(parts.get(1))) {
            return new VJavaAst.Light3DStatement(unquote(parts.get(0)), List.of(), "\"#ffffff\"", "0", "0",
                    token.sourceFile(), token.lineNumber());
        }
        if (parts.size() < 5 || parts.size() % 2 == 0 || !"at".equals(parts.get(1))) {
            throw error(token, "Expected 'light3d <id> at <x> <y> <z> [color <c>] [strength <s>] [range <r>]'"
                    + " or 'light3d <id> off'");
        }
        String color = "\"#ffffff\"";
        String strength = "1";
        String range = "8";
        for (int i = 5; i < parts.size(); i += 2) {
            switch (parts.get(i)) {
                case "color" -> color = checkColor(token, parts.get(i + 1));
                case "strength" -> strength = parts.get(i + 1);
                case "range" -> range = parts.get(i + 1);
                default -> throw error(token, "Unknown option in 'light3d': " + parts.get(i));
            }
        }
        return new VJavaAst.Light3DStatement(unquote(parts.get(0)), parts.subList(2, 5), color, strength, range,
                token.sourceFile(), token.lineNumber());
    }

    static Statement sun3d(Token token) {
        List<String> parts = arguments(token);
        List<String> direction = List.of();
        String color = null;
        String strength = null;
        Boolean shadows = null;
        String ambient = null;
        int i = 0;
        while (i < parts.size()) {
            String key = parts.get(i);
            int count = "direction".equals(key) ? 3 : 1;
            if (i + count >= parts.size()) {
                throw error(token, "'sun3d " + key + "' expects " + count + " value(s)");
            }
            String value = parts.get(i + 1);
            switch (key) {
                case "direction" -> direction = parts.subList(i + 1, i + 4);
                case "color" -> color = checkColor(token, value);
                case "strength" -> strength = value;
                case "shadows" -> shadows = onOff(token, value);
                case "ambient" -> ambient = checkColor(token, value);
                default -> throw error(token, "Unknown option in 'sun3d': " + key);
            }
            i += count + 1;
        }
        if (parts.isEmpty()) {
            throw error(token, "Expected 'sun3d [direction <x> <y> <z>] [color <c>] [strength <s>]"
                    + " [shadows on|off] [ambient <c>]'");
        }
        return new VJavaAst.Sun3DStatement(direction, color, strength, shadows, ambient,
                token.sourceFile(), token.lineNumber());
    }

    static Statement sky3d(Token token) {
        List<String> parts = arguments(token);
        String color = null;
        String texture = "";
        int i = 0;
        if (!parts.isEmpty() && !"texture".equals(parts.get(0))) {
            color = checkColor(token, parts.get(0));
            i = 1;
        }
        if (parts.size() == i + 2 && "texture".equals(parts.get(i))) {
            texture = unquote(parts.get(i + 1));
        } else if (parts.size() != i || parts.isEmpty()) {
            throw error(token, "Expected 'sky3d [<color>] [texture \"<image>\"]'");
        }
        return new VJavaAst.Sky3DStatement(color, texture, token.sourceFile(), token.lineNumber());
    }

    static Statement bloom3d(Token token) {
        List<String> parts = arguments(token);
        if (parts.size() != 1) {
            throw error(token, "Expected 'bloom3d on|off'");
        }
        return new VJavaAst.Bloom3DStatement(onOff(token, parts.get(0)), token.sourceFile(), token.lineNumber());
    }

    static Statement hide3d(Token token) {
        if (!arguments(token).isEmpty()) {
            throw error(token, "Unexpected arguments after 'hide3d'");
        }
        return new VJavaAst.Hide3DStatement(token.sourceFile(), token.lineNumber());
    }

    static Statement explore3d(Token token) {
        List<String> parts = arguments(token);
        String mode = parts.isEmpty() ? "" : parts.get(0);
        if (parts.size() > 1 || !parts.isEmpty() && !Set.of("first", "third", "off").contains(mode)) {
            throw error(token, "Expected 'explore3d [first|third|off]'");
        }
        return new VJavaAst.Explore3DStatement(mode, token.sourceFile(), token.lineNumber());
    }

    static Statement zone3d(Token token) {
        List<String> parts = arguments(token);
        if (parts.size() == 2 && "off".equals(parts.get(1))) {
            return new VJavaAst.Zone3DStatement(unquote(parts.get(0)), List.of(), "",
                    token.sourceFile(), token.lineNumber());
        }
        if (parts.size() != 11 || !"at".equals(parts.get(1)) || !"size".equals(parts.get(5))
                || !"jump".equals(parts.get(9))) {
            throw error(token, "Expected 'zone3d <id> at <x> <y> <z> size <w> <h> <d> jump <label>'"
                    + " or 'zone3d <id> off'");
        }
        List<String> box = new ArrayList<>(parts.subList(2, 5));
        box.addAll(parts.subList(6, 9));
        return new VJavaAst.Zone3DStatement(unquote(parts.get(0)), box, parts.get(10),
                token.sourceFile(), token.lineNumber());
    }

    /** Sammelt die Zeilen eines {@code object3d}-Blocks. */
    static final class ObjectBuilder {
        private final String name;
        private Object3D.Shape shape;
        private String mesh = "";
        private float[] size = {1, 1, 1};
        private String texture = "";
        private String color = "#ffffff";
        private float repeat = 1;
        private float scale = 1;
        private boolean solid = true;
        private boolean dynamic;
        private float mass = 1;
        private String onClick = "";
        private String animation = "";

        ObjectBuilder(String name) {
            this.name = name;
        }

        void line(Token token) {
            List<String> parts = VJavaParser.splitWhitespaceTopLevel(token.text());
            String key = parts.get(0);
            List<String> values = parts.subList(1, parts.size());
            switch (key) {
                case "mesh" -> {
                    shape(token, Object3D.Shape.MESH);
                    mesh = single(token, values);
                }
                case "box" -> {
                    shape(token, Object3D.Shape.BOX);
                    float[] v = numbers(token, key, values, 3);
                    size = v;
                }
                case "sphere" -> {
                    shape(token, Object3D.Shape.SPHERE);
                    float d = numbers(token, key, values, 1)[0];
                    size = new float[] {d, d, d};
                }
                case "cylinder" -> {
                    shape(token, Object3D.Shape.CYLINDER);
                    float[] v = numbers(token, key, values, 2);
                    size = new float[] {v[0], v[1], v[0]};
                }
                case "plane" -> {
                    shape(token, Object3D.Shape.PLANE);
                    float[] v = numbers(token, key, values, 2);
                    size = new float[] {v[0], 0, v[1]};
                }
                case "billboard" -> {
                    shape(token, Object3D.Shape.BILLBOARD);
                    float[] v = numbers(token, key, values, 2);
                    size = new float[] {v[0], v[1], v[0]};
                }
                case "texture" -> texture = single(token, values);
                case "color" -> color = literalColor(token, single(token, values));
                case "repeat" -> repeat = numbers(token, key, values, 1)[0];
                case "scale" -> scale = numbers(token, key, values, 1)[0];
                case "solid" -> solid = bool(token, single(token, values));
                case "dynamic" -> dynamic = bool(token, single(token, values));
                case "mass" -> mass = numbers(token, key, values, 1)[0];
                case "animation" -> animation = single(token, values);
                case "on_click" -> {
                    if (values.size() != 2 || !"jump".equals(values.get(0))) {
                        throw error(token, "Expected 'on_click jump <label>'");
                    }
                    onClick = values.get(1);
                }
                default -> throw error(token, "Unknown property in 'object3d': " + key);
            }
        }

        Object3D build() {
            Object3D.Shape result = shape != null ? shape : Object3D.Shape.BOX;
            return new Object3D(name, result, mesh, size[0], size[1], size[2], texture, color, repeat, scale,
                    solid, dynamic, mass, onClick, animation);
        }

        private void shape(Token token, Object3D.Shape value) {
            if (shape != null) {
                throw error(token, "'object3d " + name + "' has more than one shape");
            }
            shape = value;
        }
    }

    /**
     * {@code floor <w> <d> [texture "<image>"] [color "#rrggbb"]} eines Raums als Flaechenvorlage.
     */
    static Object3D floor(Token token, String room) {
        List<String> parts = arguments(token);
        if (parts.size() < 2 || parts.size() % 2 != 0) {
            throw error(token, "Expected 'floor <width> <depth> [texture \"<image>\"] [color \"#rrggbb\"]'");
        }
        String texture = "";
        String color = "#ffffff";
        for (int i = 2; i < parts.size(); i += 2) {
            switch (parts.get(i)) {
                case "texture" -> texture = unquote(parts.get(i + 1));
                case "color" -> color = literalColor(token, unquote(parts.get(i + 1)));
                default -> throw error(token, "Unknown option in 'floor': " + parts.get(i));
            }
        }
        float width = (float) number(token, parts.get(0), "floor width");
        float depth = (float) number(token, parts.get(1), "floor depth");
        return new Object3D(room + "#floor", Object3D.Shape.PLANE, "", width, 0, depth, texture, color, 1, 1,
                true, false, 1, "", "");
    }

    private static List<String> arguments(Token token) {
        List<String> parts = VJavaParser.splitWhitespaceTopLevel(token.text());
        return parts.subList(1, parts.size());
    }

    static String unquote(String word) {
        int last = word.length() - 1;
        if (last > 0 && (word.charAt(0) == '"' || word.charAt(0) == '\'') && word.charAt(last) == word.charAt(0)) {
            return word.substring(1, last);
        }
        return word;
    }

    private static String single(Token token, List<String> values) {
        if (values.size() != 1) {
            throw error(token, "Expected exactly one value: " + token.text());
        }
        return unquote(values.get(0));
    }

    private static float[] numbers(Token token, String key, List<String> values, int count) {
        if (values.size() != count) {
            throw error(token, "'" + key + "' expects " + count + " number(s)");
        }
        float[] result = new float[3];
        for (int i = 0; i < count; i++) {
            result[i] = (float) number(token, values.get(i), key);
        }
        return result;
    }

    private static double number(Token token, String text, String context) {
        try {
            double value = Double.parseDouble(text);
            if (Double.isFinite(value)) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // Meldung unten
        }
        throw error(token, "Invalid number for " + context + ": '" + text + "'");
    }

    private static boolean bool(Token token, String text) {
        if ("true".equals(text) || "false".equals(text)) {
            return "true".equals(text);
        }
        throw error(token, "Expected true or false, got '" + text + "'");
    }

    private static boolean onOff(Token token, String text) {
        if ("on".equals(text) || "off".equals(text)) {
            return "on".equals(text);
        }
        throw error(token, "Expected on or off, got '" + text + "'");
    }

    private static String literalColor(Token token, String color) {
        if (!color.matches("#[0-9a-fA-F]{6}")) {
            throw error(token, "Expected colour '#rrggbb', got '" + color + "'");
        }
        return color;
    }

    /** Prueft Farbliterale sofort; Variablennamen bleiben Ausdruecke. */
    private static String checkColor(Token token, String word) {
        String value = unquote(word);
        if (value.startsWith("#")) {
            literalColor(token, value);
        }
        return word;
    }
}
