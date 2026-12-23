package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.ExportDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Pos;

import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inkrementelle Modulübersetzung mit AST-Signatur-Hash-Cache ({@code #1074}): ein Modul wird neu übersetzt, wenn sich
 * sein Quelltext oder die exportierte Signatur einer direkten Abhängigkeit geändert hat. Signaturen enthalten weder
 * Funktionsrümpfe noch Quellpositionen.
 */
public final class VJavaIncrementalCompiler {

    private record Entry(String source, ModuleUnit unit, String signature, Map<String, String> dependencySignatures,
                         VJavaBytecodeEmitter.Emitted emitted) {
    }

    private final Map<String, Entry> cache = new LinkedHashMap<>();

    /** Erzeugt einen Compiler mit leerem Cache. */
    public VJavaIncrementalCompiler() {
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param recompiled  neu übersetzte Module in Reihenfolge
     * @param diagnostics Diagnosen der übersetzten Module (ohne Bytecode-Hinweise)
     */
    public record Build(Set<String> recompiled, List<VJavaDiagnostic> diagnostics) {
    }

    /**
     * Übersetzt, was sich seit dem letzten Lauf geändert hat.
     *
     * @param sources Quelldatei → Quelltext aller Module
     * @return Ergebnis
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public Build compile(Map<String, String> sources) {
        Map<String, ModuleUnit> units = new LinkedHashMap<>();
        Map<String, String> texts = new LinkedHashMap<>();
        sources.forEach((file, text) -> {
            ModuleUnit unit = cache.values().stream()
                    .filter(e -> e.unit().sourceFile().equals(file) && e.source().equals(text))
                    .map(Entry::unit).findFirst().orElseGet(() -> VJavaCoreParser.parse(file, text));
            units.put(unit.name(), unit);
            texts.put(unit.name(), text);
        });
        cache.keySet().retainAll(units.keySet());
        Set<String> recompiled = new LinkedHashSet<>();
        List<VJavaDiagnostic> diagnostics = new ArrayList<>();
        for (VJavaModuleSystem.LinkedModule m : VJavaModuleSystem.link(List.copyOf(units.values())).modules()) {
            String name = m.name();
            Map<String, String> dependencies = new LinkedHashMap<>();
            for (String dep : VJavaModuleSystem.dependenciesOf(m.unit())) {
                Entry e = cache.get(dep);
                dependencies.put(dep, e == null ? "" : e.signature());
            }
            Entry old = cache.get(name);
            if (old != null && old.source().equals(texts.get(name))
                    && old.dependencySignatures().equals(dependencies)) {
                continue;
            }
            recompiled.add(name);
            VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(closure(name, units));
            diagnostics.addAll(checked.diagnostics());
            if (checked.hasErrors()) {
                cache.remove(name);
                continue;
            }
            cache.put(name, new Entry(texts.get(name), m.unit(), signature(m.unit(), checked), dependencies,
                    VJavaBytecodeEmitter.emit(checked, name)));
        }
        return new Build(recompiled, diagnostics);
    }

    /**
     * Liefert den Bytecode eines fehlerfrei übersetzten Moduls.
     *
     * @param module Modulname
     * @return Ergebnis oder {@code null}
     */
    public VJavaBytecodeEmitter.Emitted emitted(String module) {
        Entry e = cache.get(module);
        return e == null ? null : e.emitted();
    }

    private static List<ModuleUnit> closure(String root, Map<String, ModuleUnit> units) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> open = new ArrayList<>(List.of(root));
        while (!open.isEmpty()) {
            String next = open.remove(open.size() - 1);
            if (units.containsKey(next) && seen.add(next)) {
                open.addAll(VJavaModuleSystem.dependenciesOf(units.get(next)));
            }
        }
        return seen.stream().map(units::get).toList();
    }

    private static String signature(ModuleUnit unit, VJavaTypeChecker.Result checked) {
        Set<String> exported = new LinkedHashSet<>();
        for (Decl d : unit.decls()) {
            if (d instanceof ExportDecl x) {
                exported.addAll(x.names());
            }
        }
        StringBuilder sb = new StringBuilder();
        canonical(unit.imports(), sb);
        for (Decl d : unit.decls()) {
            if (d instanceof FunctionDecl f) {
                if (f.exported() || exported.contains(f.name())) {
                    sb.append(f.name()).append(':').append(checked.typeOf(unit.name(), f.name()));
                    canonical(List.of(f.params(), f.typeParamDecls(), f.annotations(), f.async()), sb);
                }
            } else if (d instanceof LetDecl l) {
                if (l.exported() || exported.contains(l.name())) {
                    sb.append(l.name()).append(':').append(checked.typeOf(unit.name(), l.name())).append(l.mutable());
                }
            } else {
                canonical(d, sb);
            }
            sb.append(';');
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(sb.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Positionsfreie Textform eines AST-Teils; Methodenrümpfe ({@code body}) zählen nicht zur Signatur. */
    private static void canonical(Object node, StringBuilder sb) {
        if (node instanceof Collection<?> items) {
            sb.append('[');
            items.forEach(i -> canonical(i, sb));
            sb.append(']');
        } else if (node instanceof Record record) {
            sb.append(record.getClass().getSimpleName()).append('(');
            for (RecordComponent c : record.getClass().getRecordComponents()) {
                if (c.getType() == Pos.class || c.getName().equals("body")) {
                    continue;
                }
                try {
                    canonical(c.getAccessor().invoke(record), sb);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            sb.append(')');
        } else {
            sb.append(node).append(',');
        }
    }
}
