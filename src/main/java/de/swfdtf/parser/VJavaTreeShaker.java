package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ImportDecl;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.NewtypeDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.TypeAliasDecl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Modulübergreifendes Tree-Shaking ({@code #1126}): behält nur Deklarationen, die von den Einstiegsnamen aus
 * erreichbar sind. Die Erreichbarkeit ist konservativ nach einfachem Namen (gleichnamige Symbole bleiben beide);
 * {@code impl}-Blöcke bleiben erhalten.
 */
public final class VJavaTreeShaker {

    /** Bezeichner in der Textform eines Records-Baums: {@code name=x}, {@code field=x} und Listen von Namen. */
    private static final Pattern REFERENCE = Pattern.compile("(?:\\bname|\\bfield|\\btraitName)=(\\w+)");

    private VJavaTreeShaker() {
    }

    /**
     * Entfernt unerreichbare Deklarationen und deren Imports.
     *
     * @param units Module
     * @param roots Namen der Einstiegsfunktionen
     * @return bereinigte Module in gleicher Reihenfolge
     */
    public static List<ModuleUnit> shake(List<ModuleUnit> units, Set<String> roots) {
        Map<String, List<Decl>> byName = new HashMap<>();
        Deque<Object> queue = new ArrayDeque<>();
        for (ModuleUnit u : units) {
            for (Decl d : u.decls()) {
                String name = nameOf(d);
                if (name == null) {
                    queue.add(d);
                } else {
                    byName.computeIfAbsent(name, k -> new ArrayList<>()).add(d);
                }
            }
        }
        Map<String, String> aliases = new HashMap<>();
        units.forEach(u -> u.imports().forEach(i -> i.items()
                .forEach(item -> aliases.put(item.alias(), item.name()))));
        Set<String> reached = new HashSet<>();
        Deque<String> names = new ArrayDeque<>(roots);
        while (!names.isEmpty() || !queue.isEmpty()) {
            if (!names.isEmpty()) {
                String n = names.poll();
                if (reached.add(n)) {
                    if (aliases.containsKey(n)) {
                        names.add(aliases.get(n));
                    }
                    queue.addAll(byName.getOrDefault(n, List.of()));
                }
            } else {
                Matcher m = REFERENCE.matcher(queue.poll().toString());
                while (m.find()) {
                    if (!reached.contains(m.group(1))) {
                        names.add(m.group(1));
                    }
                }
            }
        }
        List<ModuleUnit> out = new ArrayList<>();
        for (ModuleUnit u : units) {
            List<Decl> kept = u.decls().stream().filter(d -> nameOf(d) == null || reached.contains(nameOf(d))).toList();
            List<ImportDecl> imports = new ArrayList<>();
            for (ImportDecl i : u.imports()) {
                var items = i.items().stream().filter(item -> reached.contains(item.name())).toList();
                if (i.isNamespaceImport() || !items.isEmpty()) {
                    imports.add(new ImportDecl(i.module(), i.alias(), items, i.pos()));
                }
            }
            out.add(new ModuleUnit(u.name(), u.sourceFile(), imports, kept));
        }
        return out;
    }

    private static String nameOf(Decl d) {
        return switch (d) {
            case FunctionDecl f -> f.name();
            case RecordDecl r -> r.name();
            case EnumDecl e -> e.name();
            case LetDecl l -> l.name();
            case TraitDecl t -> t.name();
            case TypeAliasDecl a -> a.name();
            case NewtypeDecl n -> n.name();
            default -> null;
        };
    }

    /**
     * Schreibt den Bytecode der erreichbaren Funktionen unter {@code bytecode/} in ein Release-Verzeichnis, das
     * anschließend als {@code .vpak} gepackt wird.
     *
     * @param units      Module
     * @param roots      Einstiegsfunktionen
     * @param releaseDir Zielverzeichnis
     * @return erzeugte Klassen je Modul
     * @throws IOException bei Schreibfehlern
     */
    public static Map<String, VJavaBytecodeEmitter.Emitted> writeReleaseBytecode(List<ModuleUnit> units,
            Set<String> roots, Path releaseDir) throws IOException {
        List<ModuleUnit> shaken = shake(units, roots);
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(shaken);
        Map<String, VJavaBytecodeEmitter.Emitted> out = new HashMap<>();
        for (ModuleUnit u : shaken) {
            VJavaBytecodeEmitter.Emitted e = VJavaBytecodeEmitter.emit(checked, u.name(), true);
            Path file = releaseDir.resolve("bytecode").resolve(e.className().replace('.', '/') + ".class");
            Files.createDirectories(file.getParent());
            Files.write(file, e.bytes());
            out.put(u.name(), e);
        }
        return out;
    }
}
