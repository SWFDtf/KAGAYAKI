package de.swfdtf.parser;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Statische, konservative Capability-Prüfung für Mod-Skripte ({@code #1129}), die vor jeder Bytecode-Erzeugung
 * läuft. Geprüft werden Skriptanweisungen und eingebettete Java-Blöcke: Jede Nennung einer Fassade verlangt ihre
 * {@link Capability} (auch bei Zuweisung an einen Alias, weil die Quelle selbst genannt werden muss). Wege an den
 * Fassaden vorbei (Reflexion, qualifizierte Namen, unbekannte Typen, Unicode-Escapes) werden abgelehnt.
 */
public final class VJavaCapabilityChecker {

    /** Deklarierbare Berechtigungen. */
    public enum Capability {
        /** Lesen und Schreiben von {@code state}. */
        StateAccess,
        /** Persistente Daten. */
        PersistentAccess,
        /** Engine-Fassade. */
        EngineAccess,
        /** Bühne: {@code scene}-Fassade sowie {@code scene}/{@code show}/{@code hide}. */
        SceneAccess,
        /** Wiedergabe: {@code play}/{@code queue}/{@code stop}/{@code voice}. */
        AudioAccess
    }

    /**
     * Verstoß gegen die Sandbox.
     *
     * @param sourceFile Datei
     * @param line       1-basierte Zeile
     * @param required   fehlende Berechtigung oder {@code null} bei grundsätzlich verbotenem Zugriff
     * @param symbol     beanstandetes Symbol
     */
    public record Violation(String sourceFile, int line, Capability required, String symbol) {
    }

    private static final Map<String, Capability> FACADES = Map.of("state", Capability.StateAccess,
            "persistent", Capability.PersistentAccess, "engine", Capability.EngineAccess,
            "scene", Capability.SceneAccess);
    private static final Map<String, Capability> STATEMENTS = Map.of("SceneStatement", Capability.SceneAccess,
            "ShowStatement", Capability.SceneAccess, "HideStatement", Capability.SceneAccess,
            "PlayStatement", Capability.AudioAccess, "QueueStatement", Capability.AudioAccess,
            "StopStatement", Capability.AudioAccess, "VoiceStatement", Capability.AudioAccess,
            "ApplySnapshotStatement", Capability.AudioAccess);
    private static final Set<String> SAFE_TYPES = Set.of("Math", "String", "Integer", "Long", "Double", "Float",
            "Boolean", "Character", "List", "Map", "Set", "ArrayList", "HashMap", "HashSet", "StringBuilder",
            "Exception", "RuntimeException", "IllegalStateException", "IllegalArgumentException");
    private static final Set<String> FORBIDDEN = Set.of("getClass", "forName", "getClassLoader", "java", "javax",
            "jdk", "sun", "de", "org", "com", "import", "native", "class", "invoke");
    private static final Pattern LITERALS = Pattern.compile(
            "//[^\\n]*|/\\*(?s:.*?)\\*/|\"\"\"(?s:.*?)\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])+'");
    private static final Pattern IDENTIFIER = Pattern.compile("(\\.\\s*)?\\b([A-Za-z_$][\\w$]*)");

    private VJavaCapabilityChecker() {
    }

    /**
     * Prüft ein geparstes Skript gegen die deklarierten Berechtigungen.
     *
     * @param script  Skript
     * @param granted deklarierte Berechtigungen
     * @return alle Verstöße (leer, wenn zulässig)
     */
    public static List<Violation> check(VJavaAst.ScriptFileAst script, Set<Capability> granted) {
        Set<Capability> allowed = granted.isEmpty() ? EnumSet.noneOf(Capability.class) : EnumSet.copyOf(granted);
        List<Violation> out = new ArrayList<>();
        walk(script, script.filePath().toString(), 0, allowed, out);
        return out;
    }

    /**
     * Kompiliert die Java-Blöcke eines Skripts nur, wenn die Prüfung ohne Verstoß ist.
     *
     * @param script   Skript
     * @param granted  deklarierte Berechtigungen
     * @param compiler Compiler
     * @return übersetzte Blöcke
     * @throws SecurityException bei Verstößen; es wird kein Bytecode erzeugt
     */
    public static JavaBlockCompiler.CompiledProjectBlocks compile(VJavaAst.ScriptFileAst script,
            Set<Capability> granted, JavaBlockCompiler compiler) {
        List<Violation> violations = check(script, granted);
        if (!violations.isEmpty()) {
            throw new SecurityException("Nicht genehmigter Zugriff: " + violations);
        }
        List<VJavaAst.JavaBlockNode> blocks = new ArrayList<>();
        collect(script, blocks);
        return compiler.compile(blocks);
    }

    private static void collect(Object node, List<VJavaAst.JavaBlockNode> out) {
        if (node instanceof VJavaAst.JavaBlockNode block) {
            out.add(block);
        } else {
            children(node).forEach(c -> collect(c, out));
        }
    }

    /** Kinder generisch über alle Records, Listen und Maps, damit kein Anweisungstyp vergessen wird. */
    private static List<Object> children(Object node) {
        List<Object> out = new ArrayList<>();
        if (node instanceof List<?> list) {
            out.addAll(list);
        } else if (node instanceof Map<?, ?> map) {
            out.addAll(map.values());
        } else if (node instanceof Record r) {
            for (RecordComponent c : r.getClass().getRecordComponents()) {
                try {
                    out.add(c.getAccessor().invoke(r));
                } catch (ReflectiveOperationException ex) {
                    throw new IllegalStateException(ex);
                }
            }
        }
        return out;
    }

    private static void walk(Object node, String file, int line, Set<Capability> granted, List<Violation> out) {
        if (node instanceof VJavaAst.JavaBlockNode block) {
            java(block.code(), file, block.lineNumber(), granted, out);
            return;
        }
        int at = line;
        if (node instanceof VJavaAst.Statement statement) {
            at = statement.lineNumber();
            Capability needed = STATEMENTS.get(node.getClass().getSimpleName());
            if (needed != null && !granted.contains(needed)) {
                out.add(new Violation(file, at, needed, node.getClass().getSimpleName()));
            }
        }
        for (Object child : children(node)) {
            walk(child, file, at, granted, out);
        }
    }

    private static void java(String code, String file, int line, Set<Capability> granted, List<Violation> out) {
        if (code.contains("\\u")) {
            out.add(new Violation(file, line, null, "\\u"));
            return;
        }
        Matcher m = IDENTIFIER.matcher(LITERALS.matcher(code).replaceAll(" \"\" "));
        while (m.find()) {
            String name = m.group(2);
            boolean member = m.group(1) != null;
            Capability needed = member ? null : FACADES.get(name);
            boolean unknownType = !member && Character.isUpperCase(name.charAt(0)) && !SAFE_TYPES.contains(name);
            if (FORBIDDEN.contains(name) || unknownType) {
                out.add(new Violation(file, line, null, name));
            } else if (needed != null && !granted.contains(needed)) {
                out.add(new Violation(file, line, needed, name));
            }
        }
    }
}
