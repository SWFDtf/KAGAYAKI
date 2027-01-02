package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compiler der deklarativen Behavior-DSL aus {@code .vjava}-Skripten ({@code #4428}): Quelltext → AST → Bytecode von
 * {@link BehaviorTreeProgram}.
 *
 * <pre>{@code
 * behavior Guard(speed: 1.5) {
 *     reactive_selector {
 *         blackboard(key: alarm, equals: true, abort: lower_priority) { action attack(damage: 5) }
 *         cooldown(2s) { action patrol(speed: $speed) }
 *         subtree Idle(speed: 0.5)
 *     }
 * }
 * }</pre>
 *
 * <p>Knoten: {@code sequence}, {@code selector}, {@code reactive_sequence}, {@code reactive_selector},
 * {@code parallel(require_one|require_all)}, {@code inverter}, {@code force_success}, {@code repeater(n)},
 * {@code cooldown(2s|500ms)}, {@code timeout(..)}, {@code blackboard(key:, equals:, abort:)},
 * {@code condition name(..)}, {@code action name(..)} und {@code subtree Name(..)} (wird eingesetzt), {@code slot
 * Name} (zur Laufzeit belegbar).</p>
 */
public final class BehaviorDslCompiler {

    private static final String CARDINALITY = "KAG-AI-001";
    private static final String GENERAL = "KAG-AI-002";
    private static final int MAX_DEPTH = 64;
    private static final Set<String> COMPOSITES =
            Set.of("sequence", "selector", "reactive_sequence", "reactive_selector", "parallel");
    private static final Set<String> DECORATORS =
            Set.of("inverter", "force_success", "repeater", "cooldown", "timeout", "blackboard");
    private static final Set<String> LEAVES = Set.of("condition", "action", "subtree", "slot");
    private static final Pattern TOKEN = Pattern.compile(
            "\\s+|#[^\\n]*|\"(?:\\\\.|[^\"\\\\])*\"|-?\\d+(?:\\.\\d+)?(?:ms|s)?|[A-Za-z_]\\w*|[{}():,;$]|.");

    /**
     * Quelltext einer {@code behavior}-Deklaration.
     *
     * @param text       Quelltext ab {@code behavior}
     * @param sourceFile Quelldatei
     * @param line       Startzeile (1-basiert)
     */
    public record Source(String text, String sourceFile, int line) {
    }

    private record Token(String text, int line) {
    }

    private record Arg(String name, Object value) {
    }

    private record Ref(String name) {
    }

    private record Node(String kind, String name, List<Arg> args, List<Node> children, String file, int line) {
    }

    private record Tree(String name, Map<String, Object> parameters, List<Node> roots, String file, int line) {
    }

    private final BlackboardRegistry registry;

    /**
     * Erzeugt einen Compiler.
     *
     * @param registry Registry zur Auflösung der Schlüssel von {@code blackboard(..)}
     */
    public BehaviorDslCompiler(BlackboardRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    /**
     * Übersetzt alle Deklarationen; Unterbäume dürfen sich gegenseitig aufrufen (ohne Rekursion).
     *
     * @param sources Deklarationen
     * @return Bäume nach Namen in Quellreihenfolge
     * @throws BtCompileException bei Fehlern
     */
    public Map<String, BtCompiledTree> compile(List<Source> sources) {
        List<BtDiagnostic> errors = new ArrayList<>();
        Map<String, Tree> trees = new LinkedHashMap<>();
        for (Source source : sources) {
            Tree tree = new Reader(source).readTree();
            if (trees.put(tree.name(), tree) != null) {
                errors.add(new BtDiagnostic(GENERAL, tree.file(), tree.line(), "duplicate tree " + tree.name()));
            }
        }
        for (Tree tree : trees.values()) {
            if (tree.roots().size() != 1) {
                errors.add(new BtDiagnostic(CARDINALITY, tree.file(), tree.line(),
                        "behavior " + tree.name() + " needs exactly one root node, found " + tree.roots().size()));
            }
            tree.roots().forEach(n -> checkCardinality(n, errors));
        }
        if (!errors.isEmpty()) {
            throw new BtCompileException(errors);
        }
        Map<String, BtCompiledTree> result = new LinkedHashMap<>();
        for (Tree tree : trees.values()) {
            BehaviorTreeProgram.Builder builder = BehaviorTreeProgram.builder();
            List<BtCompiledTree.Leaf> leaves = new ArrayList<>();
            Set<String> active = new HashSet<>(Set.of(tree.name()));
            lower(tree.roots().get(0), tree.parameters(), trees, active, builder, leaves, 0);
            result.put(tree.name(), new BtCompiledTree(tree.name(), builder.build(), leaves));
        }
        return result;
    }

    private static void checkCardinality(Node node, List<BtDiagnostic> errors) {
        int count = node.children().size();
        String problem = null;
        if (COMPOSITES.contains(node.kind()) && count < 1) {
            problem = "composite '" + node.kind() + "' needs at least one child";
        } else if (DECORATORS.contains(node.kind()) && count != 1) {
            problem = "decorator '" + node.kind() + "' needs exactly one child, found " + count;
        } else if (LEAVES.contains(node.kind()) && count != 0) {
            problem = "leaf '" + node.kind() + " " + node.name() + "' must not have children, found " + count;
        }
        if (problem != null) {
            errors.add(new BtDiagnostic(CARDINALITY, node.file(), node.line(), problem));
        }
        node.children().forEach(c -> checkCardinality(c, errors));
    }

    private void lower(Node node, Map<String, Object> env, Map<String, Tree> trees, Set<String> active,
                       BehaviorTreeProgram.Builder builder, List<BtCompiledTree.Leaf> leaves, int depth) {
        if (depth > MAX_DEPTH) {
            throw fail(node, "tree nesting too deep");
        }
        Map<String, Object> args = new LinkedHashMap<>();
        for (Arg arg : node.args()) {
            args.put(arg.name(), resolve(node, arg.value(), env));
        }
        switch (node.kind()) {
            case "sequence" -> builder.sequence();
            case "selector" -> builder.selector();
            case "reactive_sequence" -> builder.reactiveSequence();
            case "reactive_selector" -> builder.reactiveSelector();
            case "parallel" -> builder.parallel(enumValue(node, BtParallelPolicy.class, single(node, args, "policy")));
            case "inverter" -> builder.inverter();
            case "force_success" -> builder.forceSuccess();
            case "repeater" -> builder.repeater((int) whole(node, single(node, args, "times")));
            case "cooldown" -> builder.cooldown(millis(node, single(node, args, "duration")));
            case "timeout" -> builder.timeout(millis(node, single(node, args, "duration")));
            case "blackboard" -> builder.blackboardCondition(condition(node, args),
                    enumValue(node, BtAbortPolicy.class, args.getOrDefault("abort", "none")));
            case "condition", "action" -> {
                boolean action = node.kind().equals("action");
                if (args.containsKey("")) {
                    throw fail(node, "leaf parameters need names");
                }
                if (action) {
                    builder.action(leaves.size());
                } else {
                    builder.condition(leaves.size());
                }
                leaves.add(new BtCompiledTree.Leaf(node.name(), args, action));
                return;
            }
            case "slot" -> {
                if (!args.isEmpty()) {
                    throw fail(node, "slot takes no arguments");
                }
                try {
                    builder.dynamicSlot(node.name());
                } catch (IllegalArgumentException e) {
                    throw fail(node, e.getMessage());
                }
                return;
            }
            default -> {
                inline(node, args, trees, active, builder, leaves, depth);
                return;
            }
        }
        for (Node child : node.children()) {
            lower(child, env, trees, active, builder, leaves, depth + 1);
        }
        builder.end();
    }

    private void inline(Node node, Map<String, Object> args, Map<String, Tree> trees, Set<String> active,
                        BehaviorTreeProgram.Builder builder, List<BtCompiledTree.Leaf> leaves, int depth) {
        Tree target = trees.get(node.name());
        if (target == null) {
            throw fail(node, "unknown subtree " + node.name());
        }
        if (!active.add(target.name())) {
            throw fail(node, "recursive subtree " + target.name());
        }
        Map<String, Object> env = new LinkedHashMap<>(target.parameters());
        for (Map.Entry<String, Object> e : args.entrySet()) {
            if (!env.containsKey(e.getKey())) {
                throw fail(node, "unknown parameter '" + e.getKey() + "' of " + target.name());
            }
            env.put(e.getKey(), e.getValue());
        }
        lower(target.roots().get(0), env, trees, active, builder, leaves, depth + 1);
        active.remove(target.name());
    }

    private static BtCompileException fail(Node node, String message) {
        return new BtCompileException(List.of(new BtDiagnostic(GENERAL, node.file(), node.line(), message)));
    }

    private static Object resolve(Node node, Object value, Map<String, Object> env) {
        if (!(value instanceof Ref ref)) {
            return value;
        }
        Object bound = env.get(ref.name());
        if (bound == null) {
            throw fail(node, "unknown tree parameter $" + ref.name());
        }
        return bound;
    }

    private static Object single(Node node, Map<String, Object> args, String name) {
        Object value = args.containsKey(name) ? args.get(name) : args.get("");
        if (value == null || args.size() != 1) {
            throw fail(node, node.kind() + " needs exactly the argument '" + name + "'");
        }
        return value;
    }

    private static long whole(Node node, Object value) {
        if (value instanceof Long number && number >= 0 && number <= Integer.MAX_VALUE) {
            return number;
        }
        throw fail(node, "expected a non-negative integer, found " + value);
    }

    private static int millis(Node node, Object value) {
        double millis = 0;
        if (value instanceof Number seconds) {
            millis = seconds.doubleValue() * 1000.0;
        }
        if (millis < 1 || millis > Integer.MAX_VALUE) {
            throw fail(node, "expected a positive duration, found " + value);
        }
        return (int) Math.round(millis);
    }

    private static <E extends Enum<E>> E enumValue(Node node, Class<E> type, Object value) {
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(String.valueOf(value).toUpperCase(Locale.ROOT))) {
                return constant;
            }
        }
        throw fail(node, "invalid " + type.getSimpleName() + " " + value);
    }

    private BtBlackboardCondition<?> condition(Node node, Map<String, Object> args) {
        BlackboardKey<?> key = registry.find(String.valueOf(args.get("key")));
        if (key == null || !args.containsKey("equals")) {
            throw fail(node, "blackboard needs a known 'key' and 'equals'");
        }
        return typed(node, key, args.get("equals"));
    }

    private static <T> BtBlackboardCondition<T> typed(Node node, BlackboardKey<T> key, Object raw) {
        Class<T> type = key.type();
        Object value = raw;
        if (raw instanceof Number n) {
            if (type == Integer.class && raw instanceof Long) {
                value = Math.toIntExact(n.longValue());
            } else if (type == Float.class) {
                value = n.floatValue();
            } else if (type == Double.class) {
                value = n.doubleValue();
            }
        }
        if (!type.isInstance(value)) {
            throw fail(node, "value " + raw + " does not match key " + key.name() + " of type " + type.getSimpleName());
        }
        return BtBlackboardCondition.equalTo(key, type.cast(value));
    }

    /** Rekursiver Abstieg über die Tokens einer Deklaration. */
    private static final class Reader {
        private final Source source;
        private final List<Token> tokens = new ArrayList<>();
        private int pos;
        private int depth;

        Reader(Source source) {
            this.source = source;
            int line = source.line();
            Matcher m = TOKEN.matcher(source.text());
            while (m.find()) {
                String text = m.group();
                if (!text.isBlank() && !text.startsWith("#")) {
                    tokens.add(new Token(text, line));
                }
                line += (int) text.chars().filter(c -> c == '\n').count();
            }
        }

        Tree readTree() {
            int line = peekLine();
            expect("behavior");
            String name = identifier();
            Map<String, Object> parameters = new LinkedHashMap<>();
            for (Arg arg : arguments()) {
                if (arg.name().isEmpty() || arg.value() instanceof Ref) {
                    throw error("tree parameters need a name and a literal default");
                }
                parameters.put(arg.name(), arg.value());
            }
            expect("{");
            List<Node> roots = nodes();
            if (pos != tokens.size()) {
                throw error("unexpected text after behavior block");
            }
            return new Tree(name, parameters, roots, source.sourceFile(), line);
        }

        private List<Node> nodes() {
            List<Node> nodes = new ArrayList<>();
            while (!accept("}")) {
                nodes.add(node());
                accept(";");
            }
            return nodes;
        }

        private Node node() {
            int line = peekLine();
            String kind = identifier();
            if (!COMPOSITES.contains(kind) && !DECORATORS.contains(kind) && !LEAVES.contains(kind)) {
                throw error("unknown node '" + kind + "'");
            }
            String name = LEAVES.contains(kind) ? identifier() : "";
            List<Arg> args = arguments();
            List<Node> children = List.of();
            if (accept("{")) {
                if (++depth > MAX_DEPTH) {
                    throw error("tree nesting too deep");
                }
                children = nodes();
                depth--;
            }
            return new Node(kind, name, args, children, source.sourceFile(), line);
        }

        private List<Arg> arguments() {
            List<Arg> args = new ArrayList<>();
            if (!accept("(") || accept(")")) {
                return args;
            }
            do {
                String name = "";
                if (pos + 1 < tokens.size() && tokens.get(pos + 1).text().equals(":")) {
                    name = identifier();
                    pos++;
                }
                args.add(new Arg(name, value()));
            } while (accept(","));
            expect(")");
            return args;
        }

        private Object value() {
            if (accept("$")) {
                return new Ref(identifier());
            }
            String t = next();
            if (t.startsWith("\"") && t.length() >= 2) {
                return t.substring(1, t.length() - 1).replaceAll("\\\\(.)", "$1");
            }
            if (t.equals("true") || t.equals("false")) {
                return Boolean.valueOf(t);
            }
            if (t.matches("-?\\d.*")) {
                return number(t);
            }
            if (t.matches("[A-Za-z_]\\w*")) {
                return t;
            }
            throw error("unexpected '" + t + "'");
        }

        private Object number(String t) {
            try {
                if (t.endsWith("ms")) {
                    return Double.parseDouble(t.substring(0, t.length() - 2)) / 1000.0;
                }
                if (t.endsWith("s")) {
                    return Double.valueOf(t.substring(0, t.length() - 1));
                }
                if (t.contains(".")) {
                    return Double.valueOf(t);
                }
                return Long.valueOf(t);
            } catch (NumberFormatException e) {
                throw error("invalid number " + t);
            }
        }

        private String identifier() {
            String t = next();
            if (!t.matches("[A-Za-z_]\\w*")) {
                throw error("expected a name, found '" + t + "'");
            }
            return t;
        }

        private String next() {
            if (pos >= tokens.size()) {
                throw error("unexpected end of behavior block");
            }
            return tokens.get(pos++).text();
        }

        private boolean accept(String text) {
            if (pos < tokens.size() && tokens.get(pos).text().equals(text)) {
                pos++;
                return true;
            }
            return false;
        }

        private void expect(String text) {
            if (!accept(text)) {
                throw error("expected '" + text + "'");
            }
        }

        private int peekLine() {
            if (tokens.isEmpty()) {
                return source.line();
            }
            return tokens.get(Math.min(pos, tokens.size() - 1)).line();
        }

        private BtCompileException error(String message) {
            return new BtCompileException(List.of(
                    new BtDiagnostic(GENERAL, source.sourceFile(), peekLine(), message)));
        }
    }
}
