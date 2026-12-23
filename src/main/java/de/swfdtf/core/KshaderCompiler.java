package de.swfdtf.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser, Typprüfung und Codeerzeugung für {@link Kshader} in einem Durchlauf ({@code #5602}). Ausdrücke entstehen
 * gleich für beide Ziele.
 */
final class KshaderCompiler {

    private static final Pattern TOKEN = Pattern.compile("(?<skip>[ \\t\\r]+|//[^\\n]*)|(?<nl>\\n)"
            + "|(?<num>\\d+(?:\\.\\d*)?(?:[eE][+-]?\\d+)?)|(?<id>[A-Za-z][A-Za-z0-9_]*)"
            + "|(?<op><=|>=|==|!=|[-+*/<>=(){};,.])");

    private static final Map<String, Integer> SIZES = Map.of("float", 1, "vec2", 2, "vec3", 3, "vec4", 4);

    private enum Kind { PARAM, ATTRIBUTE, VARYING, LET, VAR }

    private record Token(String text, boolean number, boolean identifier, int line) {
    }

    private record Symbol(Kind kind, String type) {
    }

    private record Expr(String type, String glsl, String wgsl) {
    }

    private record Code(String glsl, String wgsl, boolean returns) {
    }

    private final List<Token> tokens = new ArrayList<>();
    private final List<Kshader.Parameter> parameters = new ArrayList<>();
    private final Map<String, Symbol> globals = new LinkedHashMap<>();
    private Map<String, Symbol> scope = new HashMap<>();
    private boolean vertexStage;
    private boolean sampleAllowed;
    private int depth;
    private int pos;

    KshaderCompiler(String source) {
        Matcher m = TOKEN.matcher(source);
        int line = 1;
        int at = 0;
        while (at < source.length()) {
            if (!m.find(at) || m.start() != at) {
                throw new KshaderException(line, "unbekanntes Zeichen '" + source.charAt(at) + "'");
            }
            if (m.group("nl") != null) {
                line++;
            } else if (m.group("skip") == null) {
                tokens.add(new Token(m.group(), m.group("num") != null, m.group("id") != null, line));
            }
            at = m.end();
        }
        tokens.add(new Token("<Ende>", false, false, line));
    }

    Kshader compile() {
        expect("shader");
        String name = identifier();
        expect("{");
        Code vertex = null;
        Code fragment = null;
        while (!accept("}")) {
            if (accept("param")) {
                param();
            } else if (accept("attribute")) {
                declare(Kind.ATTRIBUTE);
            } else if (accept("varying")) {
                declare(Kind.VARYING);
            } else if (vertex == null && accept("vertex")) {
                vertex = stage(true);
            } else if (fragment == null && accept("fragment")) {
                fragment = stage(false);
            } else {
                throw error("Deklaration oder Stufe erwartet, nicht '" + peek().text() + "'");
            }
        }
        if (vertex == null || fragment == null) {
            throw error("vertex- und fragment-Block sind Pflicht");
        }
        if (pos != tokens.size() - 1) {
            throw error("Text nach dem Shader");
        }
        return new Kshader(name, parameters, glsl(true, vertex), glsl(false, fragment), wgsl(vertex, fragment));
    }

    private void param() {
        String type = type(true);
        String name = identifier();
        List<Double> defaults = new ArrayList<>();
        double min = Double.NEGATIVE_INFINITY;
        double max = Double.POSITIVE_INFINITY;
        if (accept("=")) {
            if (type.equals("texture2d")) {
                throw error("texture2d hat keine Vorgabe");
            }
            if (type.equals("float")) {
                defaults.add(constant());
            } else {
                String constructor = type(false);
                if (!constructor.equals(type)) {
                    throw error("Vorgabe muss " + type + " sein");
                }
                expect("(");
                do {
                    defaults.add(constant());
                } while (accept(","));
                expect(")");
                if (defaults.size() != SIZES.get(type)) {
                    throw error("Vorgabe braucht " + SIZES.get(type) + " Werte");
                }
            }
        }
        if (accept("range")) {
            expect("(");
            min = constant();
            expect(",");
            max = constant();
            expect(")");
            for (double value : defaults) {
                if (value < min || value > max) {
                    throw error("Vorgabe außerhalb von range");
                }
            }
        }
        expect(";");
        define(globals, name, new Symbol(Kind.PARAM, type));
        parameters.add(new Kshader.Parameter(name, type, defaults, min, max));
    }

    private void declare(Kind kind) {
        String type = type(false);
        String name = identifier();
        expect(";");
        define(globals, name, new Symbol(kind, type));
    }

    private double constant() {
        double sign = accept("-") ? -1 : 1;
        Token token = next();
        if (!token.number()) {
            throw error("Zahl erwartet");
        }
        return sign * Double.parseDouble(token.text());
    }

    private Code stage(boolean vertex) {
        vertexStage = vertex;
        sampleAllowed = !vertex;
        scope = new HashMap<>();
        depth = 0;
        Code code = block();
        if (!code.returns()) {
            throw error((vertex ? "vertex" : "fragment") + "-Block muss auf jedem Pfad mit return enden");
        }
        return code;
    }

    private Code block() {
        expect("{");
        Map<String, Symbol> outer = scope;
        scope = new HashMap<>(outer);
        depth++;
        StringBuilder glsl = new StringBuilder();
        StringBuilder wgsl = new StringBuilder();
        boolean returns = false;
        while (!accept("}")) {
            if (returns) {
                throw error("unerreichbarer Code nach return");
            }
            Code statement = statement();
            glsl.append(statement.glsl()).append('\n');
            wgsl.append(statement.wgsl()).append('\n');
            returns = statement.returns();
        }
        depth--;
        scope = outer;
        return new Code(glsl.toString().indent(4), wgsl.toString().indent(4), returns);
    }

    private Code statement() {
        if (accept("let") || accept("var")) {
            boolean mutable = tokens.get(pos - 1).text().equals("var");
            String name = identifier();
            expect("=");
            Expr value = expression();
            expect(";");
            if (!SIZES.containsKey(value.type())) {
                throw error("Variablen dürfen nicht vom Typ " + value.type() + " sein");
            }
            if (globals.containsKey(name)) {
                throw error("Name '" + name + "' ist schon vergeben");
            }
            define(scope, name, new Symbol(mutable ? Kind.VAR : Kind.LET, value.type()));
            return new Code(value.type() + " k_" + name + " = " + value.glsl() + ";",
                    (mutable ? "var" : "let") + " k_" + name + " = " + value.wgsl() + ";", false);
        }
        if (accept("if")) {
            sampleAllowed = false;
            expect("(");
            Expr condition = expression();
            expect(")");
            require(condition, "bool");
            Code then = block();
            Code other = accept("else") ? block() : null;
            String glsl = "if (" + condition.glsl() + ") {\n" + then.glsl() + "}";
            String wgsl = "if (" + condition.wgsl() + ") {\n" + then.wgsl() + "}";
            if (other != null) {
                glsl += " else {\n" + other.glsl() + "}";
                wgsl += " else {\n" + other.wgsl() + "}";
            }
            return new Code(glsl, wgsl, other != null && then.returns() && other.returns());
        }
        if (accept("return")) {
            Expr value = expression();
            expect(";");
            require(value, "vec4");
            return vertexStage
                    ? new Code("gl_Position = " + value.glsl() + ";\nreturn;",
                            "stage_out.position = " + value.wgsl() + ";\nreturn stage_out;", true)
                    : new Code("fragColor = " + value.glsl() + ";\nreturn;", "return " + value.wgsl() + ";", true);
        }
        String name = identifier();
        Symbol symbol = lookup(name);
        boolean writable = symbol.kind() == Kind.VAR || symbol.kind() == Kind.VARYING && vertexStage;
        if (!writable) {
            throw error("'" + name + "' ist hier nicht beschreibbar");
        }
        expect("=");
        Expr value = expression();
        expect(";");
        require(value, symbol.type());
        String target = symbol.kind() == Kind.VARYING ? "stage_out.k_" + name : "k_" + name;
        return new Code("k_" + name + " = " + value.glsl() + ";", target + " = " + value.wgsl() + ";", false);
    }

    private Expr expression() {
        Expr left = additive();
        String op = peek().text();
        if (List.of("<", ">", "<=", ">=", "==", "!=").contains(op)) {
            pos++;
            Expr right = additive();
            require(left, "float");
            require(right, "float");
            return binary("bool", left, op, right);
        }
        return left;
    }

    private Expr additive() {
        Expr left = term();
        while (peek().text().equals("+") || peek().text().equals("-")) {
            left = arithmetic(left, next().text(), term());
        }
        return left;
    }

    private Expr term() {
        Expr left = unary();
        while (peek().text().equals("*") || peek().text().equals("/")) {
            left = arithmetic(left, next().text(), unary());
        }
        return left;
    }

    private Expr arithmetic(Expr a, String op, Expr b) {
        boolean numeric = SIZES.containsKey(a.type()) && SIZES.containsKey(b.type());
        if (!numeric || !a.type().equals(b.type()) && !a.type().equals("float") && !b.type().equals("float")) {
            throw error("'" + op + "' nicht definiert für " + a.type() + " und " + b.type());
        }
        return binary(a.type().equals("float") ? b.type() : a.type(), a, op, b);
    }

    private static Expr binary(String type, Expr a, String op, Expr b) {
        return new Expr(type, "(" + a.glsl() + " " + op + " " + b.glsl() + ")",
                "(" + a.wgsl() + " " + op + " " + b.wgsl() + ")");
    }

    private Expr unary() {
        if (accept("-")) {
            Expr value = unary();
            if (!SIZES.containsKey(value.type())) {
                throw error("'-' nicht definiert für " + value.type());
            }
            return new Expr(value.type(), "(-" + value.glsl() + ")", "(-" + value.wgsl() + ")");
        }
        Expr value = primary();
        while (accept(".")) {
            value = swizzle(value, identifier());
        }
        return value;
    }

    private Expr swizzle(Expr value, String swizzle) {
        int size = SIZES.getOrDefault(value.type(), 0);
        boolean valid = size > 1 && swizzle.length() <= 4;
        for (String set : List.of("xyzw", "rgba")) {
            if (valid && swizzle.chars().allMatch(c -> set.indexOf(c) >= 0 && set.indexOf(c) < size)) {
                return new Expr(swizzle.length() == 1 ? "float" : "vec" + swizzle.length(),
                        value.glsl() + "." + swizzle, value.wgsl() + "." + swizzle);
            }
        }
        throw error("ungültiger Zugriff ." + swizzle + " auf " + value.type());
    }

    private Expr primary() {
        Token token = next();
        if (token.number()) {
            String literal = Float.toString(Float.parseFloat(token.text()));
            if (literal.equals("Infinity")) {
                throw error("Zahl zu groß");
            }
            return new Expr("float", literal, literal);
        }
        if (token.text().equals("(")) {
            Expr inner = expression();
            expect(")");
            return inner;
        }
        if (!token.identifier()) {
            throw error("Ausdruck erwartet, nicht '" + token.text() + "'");
        }
        if (accept("(")) {
            return call(token.text());
        }
        String name = token.text();
        Symbol symbol = lookup(name);
        String glsl = "k_" + name;
        String wgsl = switch (symbol.kind()) {
            case PARAM -> symbol.type().equals("texture2d") ? glsl : "params." + glsl;
            case VARYING -> (vertexStage ? "stage_out." : "stage_in.") + glsl;
            case ATTRIBUTE -> {
                if (!vertexStage) {
                    throw error("Attribut '" + name + "' ist nur im vertex-Block sichtbar");
                }
                yield glsl;
            }
            case LET, VAR -> glsl;
        };
        return new Expr(symbol.type(), glsl, wgsl);
    }

    private Expr call(String function) {
        List<Expr> args = new ArrayList<>();
        if (!accept(")")) {
            do {
                args.add(expression());
            } while (accept(","));
            expect(")");
        }
        String first = args.isEmpty() ? "" : args.get(0).type();
        String type = switch (function) {
            case "vec2", "vec3", "vec4" -> {
                int total = 0;
                for (Expr arg : args) {
                    total += SIZES.getOrDefault(arg.type(), 99);
                }
                if (total != SIZES.get(function)) {
                    throw error(function + " braucht genau " + SIZES.get(function) + " Komponenten");
                }
                yield function;
            }
            case "sin", "cos", "abs", "floor", "fract", "sqrt" -> same(function, args, 1, first);
            case "min", "max", "pow", "step" -> same(function, args, 2, first);
            case "clamp", "smoothstep" -> same(function, args, 3, first);
            case "mod" -> same(function, args, 2, first);
            case "normalize" -> vector(function, args, 1, first);
            case "length" -> {
                vector(function, args, 1, first);
                yield "float";
            }
            case "dot" -> {
                vector(function, args, 2, first);
                yield "float";
            }
            case "cross" -> {
                if (!first.equals("vec3")) {
                    throw error("cross erwartet vec3");
                }
                yield same(function, args, 2, first);
            }
            case "mix" -> {
                if (args.size() != 3 || !SIZES.containsKey(first) || !args.get(1).type().equals(first)
                        || !args.get(2).type().equals(first) && !args.get(2).type().equals("float")) {
                    throw error("mix(a, b, t) erwartet gleiche Typen, t auch float");
                }
                yield first;
            }
            case "sample" -> {
                if (args.size() != 2 || !first.equals("texture2d") || !args.get(1).type().equals("vec2")) {
                    throw error("sample(texture2d, vec2) erwartet");
                }
                if (!sampleAllowed || depth != 1) {
                    throw error("sample nur auf oberster Ebene des fragment-Blocks vor dem ersten if");
                }
                yield "vec4";
            }
            default -> throw error("unbekannte Funktion " + function);
        };
        String glslArgs = String.join(", ", args.stream().map(Expr::glsl).toList());
        String wgslArgs = String.join(", ", args.stream().map(Expr::wgsl).toList());
        if (function.equals("sample")) {
            String texture = args.get(0).wgsl();
            return new Expr(type, "texture(" + glslArgs + ")",
                    "textureSample(" + texture + ", " + texture + "_sampler, " + args.get(1).wgsl() + ")");
        }
        if (function.equals("mod")) {
            Expr a = args.get(0);
            Expr b = args.get(1);
            return new Expr(type, "(" + a.glsl() + " - " + b.glsl() + " * floor(" + a.glsl() + " / " + b.glsl() + "))",
                    "(" + a.wgsl() + " - " + b.wgsl() + " * floor(" + a.wgsl() + " / " + b.wgsl() + "))");
        }
        String wgslName = function.startsWith("vec") ? function + "<f32>" : function;
        return new Expr(type, function + "(" + glslArgs + ")", wgslName + "(" + wgslArgs + ")");
    }

    private String same(String function, List<Expr> args, int count, String type) {
        if (args.size() != count || !SIZES.containsKey(type)
                || !args.stream().allMatch(a -> a.type().equals(type))) {
            throw error(function + " erwartet " + count + " Argumente gleichen Typs");
        }
        return type;
    }

    private String vector(String function, List<Expr> args, int count, String type) {
        if (type.equals("float")) {
            throw error(function + " erwartet Vektoren");
        }
        return same(function, args, count, type);
    }

    private String glsl(boolean vertex, Code code) {
        StringBuilder out = new StringBuilder();
        for (Kshader.Parameter p : parameters) {
            String type = p.type().equals("texture2d") ? "sampler2D" : p.type();
            out.append("uniform ").append(type).append(" k_").append(p.name()).append(";\n");
        }
        int location = 0;
        for (Map.Entry<String, Symbol> entry : globals.entrySet()) {
            Symbol symbol = entry.getValue();
            if (symbol.kind() == Kind.ATTRIBUTE && vertex) {
                out.append("layout(location = ").append(location++).append(") in ").append(symbol.type())
                        .append(" k_").append(entry.getKey()).append(";\n");
            } else if (symbol.kind() == Kind.VARYING) {
                out.append(vertex ? "out " : "in ").append(symbol.type()).append(" k_").append(entry.getKey())
                        .append(";\n");
            }
        }
        if (!vertex) {
            out.append("layout(location = 0) out vec4 fragColor;\n");
        }
        return out.append("void main() {\n").append(code.glsl()).append("}\n").toString();
    }

    private String wgsl(Code vertex, Code fragment) {
        StringBuilder uniforms = new StringBuilder();
        StringBuilder textures = new StringBuilder();
        int binding = 1;
        for (Kshader.Parameter p : parameters) {
            if (p.type().equals("texture2d")) {
                textures.append("@group(0) @binding(").append(binding++).append(") var k_").append(p.name())
                        .append(": texture_2d<f32>;\n");
                textures.append("@group(0) @binding(").append(binding++).append(") var k_").append(p.name())
                        .append("_sampler: sampler;\n");
            } else {
                uniforms.append("    k_").append(p.name()).append(": ").append(wgslType(p.type())).append(",\n");
            }
        }
        StringBuilder out = new StringBuilder();
        if (!uniforms.isEmpty()) {
            out.append("struct Params {\n").append(uniforms).append("}\n")
                    .append("@group(0) @binding(0) var<uniform> params: Params;\n");
        }
        out.append(textures).append("struct VertexOutput {\n    @builtin(position) position: vec4<f32>,\n");
        List<String> attributes = new ArrayList<>();
        int varying = 0;
        for (Map.Entry<String, Symbol> entry : globals.entrySet()) {
            Symbol symbol = entry.getValue();
            if (symbol.kind() == Kind.VARYING) {
                out.append("    @location(").append(varying++).append(") k_").append(entry.getKey()).append(": ")
                        .append(wgslType(symbol.type())).append(",\n");
            } else if (symbol.kind() == Kind.ATTRIBUTE) {
                attributes.add("@location(" + attributes.size() + ") k_" + entry.getKey() + ": "
                        + wgslType(symbol.type()));
            }
        }
        out.append("}\n@vertex\nfn vs_main(").append(String.join(", ", attributes)).append(") -> VertexOutput {\n")
                .append("    var stage_out: VertexOutput;\n").append(vertex.wgsl()).append("}\n")
                .append("@fragment\nfn fs_main(stage_in: VertexOutput) -> @location(0) vec4<f32> {\n")
                .append(fragment.wgsl()).append("}\n");
        return out.toString();
    }

    private static String wgslType(String type) {
        return type.equals("float") ? "f32" : type + "<f32>";
    }

    private String type(boolean textureAllowed) {
        String type = next().text();
        if (type.equals("color")) {
            return "vec4";
        }
        if (SIZES.containsKey(type) || textureAllowed && type.equals("texture2d")) {
            return type;
        }
        throw error("Typ erwartet, nicht '" + type + "'");
    }

    private Symbol lookup(String name) {
        Symbol symbol = scope.containsKey(name) ? scope.get(name) : globals.get(name);
        if (symbol == null) {
            throw error("unbekannter Name '" + name + "'");
        }
        return symbol;
    }

    private void define(Map<String, Symbol> target, String name, Symbol symbol) {
        if (name.contains("__") || name.endsWith("_sampler") || target.putIfAbsent(name, symbol) != null) {
            throw error("Name '" + name + "' ist reserviert oder schon vergeben");
        }
    }

    private String identifier() {
        Token token = next();
        if (!token.identifier()) {
            throw error("Bezeichner erwartet, nicht '" + token.text() + "'");
        }
        return token.text();
    }

    private void require(Expr expr, String type) {
        if (!expr.type().equals(type)) {
            throw error(type + " erwartet, nicht " + expr.type());
        }
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private Token next() {
        Token token = tokens.get(pos);
        if (pos < tokens.size() - 1) {
            pos++;
        }
        return token;
    }

    private boolean accept(String text) {
        if (peek().text().equals(text)) {
            pos++;
            return true;
        }
        return false;
    }

    private void expect(String text) {
        if (!accept(text)) {
            throw error("'" + text + "' erwartet, nicht '" + peek().text() + "'");
        }
    }

    private KshaderException error(String message) {
        return new KshaderException(tokens.get(Math.max(0, pos - 1)).line(), message);
    }
}
