package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.ExportDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.ImportDecl;
import de.swfdtf.parser.VJavaCoreAst.ImportItem;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.NewtypeDecl;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.TypeAliasDecl;
import de.swfdtf.parser.VJavaCoreAst.VariantDecl;
import de.swfdtf.parser.VJavaDiagnostic.Code;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Modulares Import- und Sichtbarkeitssystem der vJava-Kernsprache ({@code #1024}).
 *
 * <p>Jede {@link ModuleUnit} ist ein Modul ({@code module a.b}). Symbole sind standardmäßig modulprivat und werden
 * über {@code pub}/{@code export def …} oder {@code export a, b} veröffentlicht. Importe sind entweder
 * Namensraum-Importe ({@code import a.b [as x]} → Zugriff {@code x.f}) oder selektiv
 * ({@code from a.b import f, g as h}). Der Linker erkennt Zyklen ({@link Code#CYCLIC_MODULE_IMPORT}), unbekannte
 * Module, Doppeldeklarationen und Zugriffe auf nicht exportierte Symbole ({@link Code#SYMBOL_NOT_EXPORTED}) und
 * liefert die Module in topologischer Reihenfolge (Abhängigkeiten zuerst).</p>
 */
public final class VJavaModuleSystem {

    private VJavaModuleSystem() {
    }

    /** Art eines Modulsymbols. */
    public enum SymbolKind {
        /** Funktion ({@code def}/{@code async def}). */
        FUNCTION,
        /** Modulkonstante oder -variable ({@code let}/{@code var}). */
        VALUE,
        /** Record-/Struct-Konstruktor. */
        CONSTRUCTOR,
        /** Enum-Variante. */
        VARIANT,
        /** Typname (Record, Struct, Enum). */
        TYPE
    }

    /**
     * Aufgelöstes Symbol.
     *
     * @param module      definierendes Modul
     * @param name        Symbolname im definierenden Modul
     * @param kind        Art
     * @param declaration Deklaration ({@link Decl} oder {@link VariantDecl})
     * @param ownerType   besitzender Enum-Typ bei Varianten, sonst {@code null}
     */
    public record SymbolRef(String module, String name, SymbolKind kind, Object declaration, String ownerType) {
        /**
         * Liefert den global eindeutigen Schlüssel {@code modul::name}.
         *
         * @return Schlüssel
         */
        public String key() {
            return module + "::" + name;
        }
    }

    /**
     * Ergebnis einer Namensauflösung.
     *
     * @param symbol gefundenes Symbol oder {@code null}
     * @param error  Fehlercode oder {@code null}
     */
    public record Lookup(SymbolRef symbol, Code error) {
        /**
         * Prüft, ob ein Symbol gefunden wurde.
         *
         * @return {@code true} bei Erfolg
         */
        public boolean found() {
            return symbol != null;
        }
    }

    /** Gelinktes Modul mit aufgelösten Importen und Sichtbarkeiten. */
    public static final class LinkedModule {
        private final ModuleUnit unit;
        private final Map<String, SymbolRef> values = new LinkedHashMap<>();
        private final Map<String, SymbolRef> types = new LinkedHashMap<>();
        private final Set<String> exported = new HashSet<>();
        private final Map<String, LinkedModule> namespaces = new LinkedHashMap<>();
        private final Map<String, SymbolRef> importedValues = new LinkedHashMap<>();
        private final Map<String, SymbolRef> importedTypes = new LinkedHashMap<>();

        LinkedModule(ModuleUnit unit) {
            this.unit = unit;
        }

        /**
         * Liefert den Modulnamen.
         *
         * @return Name
         */
        public String name() {
            return unit.name();
        }

        /**
         * Liefert die Übersetzungseinheit.
         *
         * @return Einheit
         */
        public ModuleUnit unit() {
            return unit;
        }

        /**
         * Prüft, ob ein eigenes Symbol exportiert ist.
         *
         * @param name Symbolname
         * @return {@code true}, wenn exportiert
         */
        public boolean exports(String name) {
            return exported.contains(name);
        }

        /**
         * Liefert die Namen aller exportierten Symbole (sortiert).
         *
         * @return Exportnamen
         */
        public Set<String> exportedNames() {
            return Collections.unmodifiableSet(new TreeSet<>(exported));
        }

        /**
         * Liefert die eigenen Wertsymbole des Moduls.
         *
         * @return Name → Symbol
         */
        public Map<String, SymbolRef> ownValues() {
            return Collections.unmodifiableMap(values);
        }

        /**
         * Liefert die eigenen Typsymbole des Moduls.
         *
         * @return Name → Symbol
         */
        public Map<String, SymbolRef> ownTypes() {
            return Collections.unmodifiableMap(types);
        }

        /**
         * Prüft, ob {@code alias} ein Namensraum-Import ist.
         *
         * @param alias Alias
         * @return {@code true}, wenn Namensraum
         */
        public boolean isNamespace(String alias) {
            return namespaces.containsKey(alias);
        }

        /**
         * Löst einen unqualifizierten Wertnamen im Modulgültigkeitsbereich auf (eigene Symbole vor Importen).
         *
         * @param name Name
         * @return Ergebnis
         */
        public Lookup lookupValue(String name) {
            SymbolRef own = values.get(name);
            if (own != null) {
                return new Lookup(own, null);
            }
            SymbolRef imp = importedValues.get(name);
            return imp != null ? new Lookup(imp, null) : new Lookup(null, Code.UNKNOWN_SYMBOL);
        }

        /**
         * Löst einen unqualifizierten Typnamen auf.
         *
         * @param name Typname
         * @return Ergebnis
         */
        public Lookup lookupType(String name) {
            SymbolRef own = types.get(name);
            if (own != null) {
                return new Lookup(own, null);
            }
            SymbolRef imp = importedTypes.get(name);
            return imp != null ? new Lookup(imp, null) : new Lookup(null, Code.UNKNOWN_TYPE);
        }

        /**
         * Löst {@code alias.name} über einen Namensraum-Import auf und prüft die Sichtbarkeit.
         *
         * @param alias Namensraum-Alias
         * @param name  Symbolname
         * @return Ergebnis ({@link Code#SYMBOL_NOT_EXPORTED} bei privaten Symbolen)
         */
        public Lookup lookupQualifiedValue(String alias, String name) {
            LinkedModule target = namespaces.get(alias);
            if (target == null) {
                return new Lookup(null, Code.UNKNOWN_MODULE);
            }
            SymbolRef ref = target.values.get(name);
            if (ref == null) {
                return new Lookup(null, Code.UNKNOWN_SYMBOL);
            }
            return target.exported.contains(name) ? new Lookup(ref, null) : new Lookup(null, Code.SYMBOL_NOT_EXPORTED);
        }

        /**
         * Löst einen qualifizierten Typnamen {@code alias.Type} auf.
         *
         * @param alias Namensraum-Alias
         * @param name  Typname
         * @return Ergebnis
         */
        public Lookup lookupQualifiedType(String alias, String name) {
            LinkedModule target = namespaces.get(alias);
            if (target == null) {
                return new Lookup(null, Code.UNKNOWN_MODULE);
            }
            SymbolRef ref = target.types.get(name);
            if (ref == null) {
                return new Lookup(null, Code.UNKNOWN_TYPE);
            }
            return target.exported.contains(name) ? new Lookup(ref, null) : new Lookup(null, Code.SYMBOL_NOT_EXPORTED);
        }
    }

    /**
     * Ergebnis des Linkens.
     *
     * @param modules     Module in topologischer Reihenfolge (Abhängigkeiten zuerst)
     * @param diagnostics Diagnosen
     */
    public record LinkResult(List<LinkedModule> modules, List<VJavaDiagnostic> diagnostics) {
        /**
         * Kopiert die Listen.
         *
         * @param modules     Module
         * @param diagnostics Diagnosen
         */
        public LinkResult {
            modules = List.copyOf(modules);
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Prüft auf Fehler.
         *
         * @return {@code true}, wenn mindestens ein Fehler vorliegt
         */
        public boolean hasErrors() {
            return VJavaDiagnostic.hasErrors(diagnostics);
        }

        /**
         * Sucht ein Modul per Name.
         *
         * @param name Modulname
         * @return Modul oder {@code null}
         */
        public LinkedModule module(String name) {
            for (LinkedModule m : modules) {
                if (m.name().equals(name)) {
                    return m;
                }
            }
            return null;
        }
    }

    /**
     * Linkt die Kerndeklarationen mehrerer geparster {@code .vjava}-Dateien (Dateien ohne Kerndeklarationen werden
     * übersprungen).
     *
     * @param files geparste Skriptdateien
     * @return Link-Ergebnis
     */
    public static LinkResult linkScriptFiles(List<VJavaAst.ScriptFileAst> files) {
        List<ModuleUnit> units = new ArrayList<>();
        for (VJavaAst.ScriptFileAst f : files) {
            if (!f.coreDeclarations().isEmpty()) {
                units.add(VJavaCoreParser.parseScriptFile(f));
            }
        }
        return link(units);
    }

    /**
     * Linkt Moduleinheiten: Symboltabellen, Exporte, Importe, Zyklenerkennung und topologische Sortierung.
     *
     * @param units Moduleinheiten
     * @return Link-Ergebnis
     */
    public static LinkResult link(List<ModuleUnit> units) {
        List<VJavaDiagnostic> diags = new ArrayList<>();
        Map<String, LinkedModule> byName = new LinkedHashMap<>();
        for (ModuleUnit u : units) {
            if (byName.containsKey(u.name())) {
                diags.add(VJavaDiagnostic.error(Code.DUPLICATE_MODULE, "Modul '" + u.name() + "' ist mehrfach "
                        + "deklariert", new Pos(u.sourceFile(), 1, 1)));
                continue;
            }
            LinkedModule m = new LinkedModule(u);
            collectSymbols(m, diags);
            byName.put(u.name(), m);
        }
        List<LinkedModule> order = topologicalOrder(byName, diags);
        for (LinkedModule m : order) {
            resolveImports(m, byName, diags);
            reExport(m);
        }
        return new LinkResult(order, diags);
    }

    private static void collectSymbols(LinkedModule m, List<VJavaDiagnostic> diags) {
        String mod = m.name();
        List<ExportDecl> exportLists = new ArrayList<>();
        Map<String, List<String>> enumVariants = new HashMap<>();
        for (Decl d : m.unit.decls()) {
            switch (d) {
                case FunctionDecl f -> {
                    defineValue(m, new SymbolRef(mod, f.name(), SymbolKind.FUNCTION, f, null), f.pos(), diags);
                    if (f.exported()) {
                        m.exported.add(f.name());
                    }
                }
                case LetDecl l -> {
                    defineValue(m, new SymbolRef(mod, l.name(), SymbolKind.VALUE, l, null), l.pos(), diags);
                    if (l.exported()) {
                        m.exported.add(l.name());
                    }
                }
                case RecordDecl r -> {
                    defineType(m, new SymbolRef(mod, r.name(), SymbolKind.TYPE, r, null), r.pos(), diags);
                    defineValue(m, new SymbolRef(mod, r.name(), SymbolKind.CONSTRUCTOR, r, null), r.pos(), diags);
                    if (r.exported()) {
                        m.exported.add(r.name());
                    }
                }
                case EnumDecl e -> {
                    defineType(m, new SymbolRef(mod, e.name(), SymbolKind.TYPE, e, null), e.pos(), diags);
                    List<String> vs = new ArrayList<>();
                    for (VariantDecl v : e.variants()) {
                        defineValue(m, new SymbolRef(mod, v.name(), SymbolKind.VARIANT, v, e.name()), v.pos(), diags);
                        vs.add(v.name());
                    }
                    enumVariants.put(e.name(), vs);
                    if (e.exported()) {
                        m.exported.add(e.name());
                    }
                }
                case TypeAliasDecl a -> {
                    defineType(m, new SymbolRef(mod, a.name(), SymbolKind.TYPE, a, null), a.pos(), diags);
                    if (a.exported()) {
                        m.exported.add(a.name());
                    }
                }
                case NewtypeDecl n -> {
                    defineType(m, new SymbolRef(mod, n.name(), SymbolKind.TYPE, n, null), n.pos(), diags);
                    defineValue(m, new SymbolRef(mod, n.name(), SymbolKind.CONSTRUCTOR, n, null), n.pos(), diags);
                    if (n.exported()) {
                        m.exported.add(n.name());
                    }
                }
                case ExportDecl x -> exportLists.add(x);
                case TraitDecl ignored -> {
                    // Traits und impls werden vom Typprüfer verwaltet (kein Wertsymbol)
                }
                case ImplDecl ignored -> {
                }
            }
        }
        for (ExportDecl x : exportLists) {
            for (String n : x.names()) {
                if (!m.values.containsKey(n) && !m.types.containsKey(n)) {
                    if (isImportAlias(m, n)) {
                        continue; // Re-Export, wird nach der Import-Auflösung eingetragen (#1069)
                    }
                    diags.add(VJavaDiagnostic.error(Code.UNKNOWN_SYMBOL,
                            "Export eines unbekannten Symbols '" + n + "'", x.pos()));
                } else {
                    m.exported.add(n);
                }
            }
        }
        for (Map.Entry<String, List<String>> e : enumVariants.entrySet()) {
            if (m.exported.contains(e.getKey())) {
                m.exported.addAll(e.getValue());
            }
        }
    }

    private static boolean isImportAlias(LinkedModule m, String name) {
        return m.unit.imports().stream().anyMatch(i -> i.items().stream().anyMatch(it -> it.alias().equals(name)));
    }

    /** Trägt exportierte Import-Aliase als eigene, exportierte Symbole ein (Fassaden-Module, {@code #1069}). */
    private static void reExport(LinkedModule m) {
        for (Decl d : m.unit.decls()) {
            if (!(d instanceof ExportDecl x)) {
                continue;
            }
            for (String n : x.names()) {
                SymbolRef value = m.importedValues.get(n);
                SymbolRef type = m.importedTypes.get(n);
                if (value != null) {
                    m.values.putIfAbsent(n, value);
                }
                if (type != null) {
                    m.types.putIfAbsent(n, type);
                }
                if (value != null || type != null) {
                    m.exported.add(n);
                }
            }
        }
    }

    private static void defineValue(LinkedModule m, SymbolRef ref, Pos pos, List<VJavaDiagnostic> diags) {
        if (m.values.putIfAbsent(ref.name(), ref) != null) {
            diags.add(VJavaDiagnostic.error(Code.DUPLICATE_SYMBOL,
                    "Symbol '" + ref.name() + "' ist im Modul '" + m.name() + "' mehrfach deklariert", pos));
        }
    }

    private static void defineType(LinkedModule m, SymbolRef ref, Pos pos, List<VJavaDiagnostic> diags) {
        if (m.types.putIfAbsent(ref.name(), ref) != null) {
            diags.add(VJavaDiagnostic.error(Code.DUPLICATE_SYMBOL,
                    "Typ '" + ref.name() + "' ist im Modul '" + m.name() + "' mehrfach deklariert", pos));
        }
    }

    private static void resolveImports(LinkedModule m, Map<String, LinkedModule> byName,
                                       List<VJavaDiagnostic> diags) {
        for (ImportDecl imp : m.unit.imports()) {
            LinkedModule target = byName.get(imp.module());
            if (target == null) {
                diags.add(VJavaDiagnostic.error(Code.UNKNOWN_MODULE,
                        "Unbekanntes Modul '" + imp.module() + "'", imp.pos()));
                continue;
            }
            if (imp.isNamespaceImport()) {
                if (m.namespaces.put(imp.alias(), target) != null) {
                    diags.add(VJavaDiagnostic.error(Code.DUPLICATE_SYMBOL,
                            "Namensraum-Alias '" + imp.alias() + "' ist mehrfach vergeben", imp.pos()));
                }
                continue;
            }
            for (ImportItem item : imp.items()) {
                SymbolRef value = target.values.get(item.name());
                SymbolRef type = target.types.get(item.name());
                if (value == null && type == null) {
                    diags.add(VJavaDiagnostic.error(Code.UNKNOWN_SYMBOL, "Modul '" + target.name()
                            + "' deklariert kein Symbol '" + item.name() + "'", imp.pos()));
                    continue;
                }
                if (!target.exported.contains(item.name())) {
                    diags.add(VJavaDiagnostic.error(Code.SYMBOL_NOT_EXPORTED, "Symbol '" + item.name()
                            + "' wird von Modul '" + target.name() + "' nicht exportiert", imp.pos()));
                    continue;
                }
                if (value != null) {
                    importValue(m, item.alias(), value, imp.pos(), diags);
                }
                if (type != null) {
                    if (m.importedTypes.put(item.alias(), type) != null) {
                        diags.add(VJavaDiagnostic.error(Code.DUPLICATE_SYMBOL,
                                "Typ '" + item.alias() + "' ist mehrfach importiert", imp.pos()));
                    }
                    if (type.declaration() instanceof EnumDecl e) {
                        for (VariantDecl v : e.variants()) {
                            importValue(m, v.name(), target.values.get(v.name()), imp.pos(), diags);
                        }
                    }
                }
            }
        }
    }

    private static void importValue(LinkedModule m, String alias, SymbolRef ref, Pos pos,
                                    List<VJavaDiagnostic> diags) {
        SymbolRef prev = m.importedValues.put(alias, ref);
        if (prev != null && !prev.key().equals(ref.key())) {
            diags.add(VJavaDiagnostic.error(Code.DUPLICATE_SYMBOL,
                    "Symbol '" + alias + "' ist mehrfach importiert", pos));
        }
    }

    private static List<LinkedModule> topologicalOrder(Map<String, LinkedModule> byName,
                                                       List<VJavaDiagnostic> diags) {
        Map<String, Integer> state = new HashMap<>();
        List<LinkedModule> order = new ArrayList<>();
        Set<String> reportedCycles = new HashSet<>();
        for (LinkedModule m : byName.values()) {
            visit(m, byName, state, new ArrayDeque<>(), order, reportedCycles, diags);
        }
        return order;
    }

    private static void visit(LinkedModule m, Map<String, LinkedModule> byName, Map<String, Integer> state,
                              Deque<String> stack, List<LinkedModule> order, Set<String> reportedCycles,
                              List<VJavaDiagnostic> diags) {
        Integer s = state.get(m.name());
        if (s != null) {
            return;
        }
        state.put(m.name(), 1);
        stack.addLast(m.name());
        for (ImportDecl imp : m.unit.imports()) {
            LinkedModule dep = byName.get(imp.module());
            if (dep == null) {
                continue;
            }
            Integer ds = state.get(dep.name());
            if (ds != null && ds == 1) {
                List<String> cycle = new ArrayList<>();
                boolean inCycle = false;
                for (String n : stack) {
                    if (n.equals(dep.name())) {
                        inCycle = true;
                    }
                    if (inCycle) {
                        cycle.add(n);
                    }
                }
                String key = String.join(",", new TreeSet<>(cycle));
                if (reportedCycles.add(key)) {
                    cycle.add(dep.name());
                    diags.add(VJavaDiagnostic.error(Code.CYCLIC_MODULE_IMPORT,
                            "Zirkuläre Modulabhängigkeit: " + String.join(" -> ", cycle), imp.pos()));
                }
            } else if (ds == null) {
                visit(dep, byName, state, stack, order, reportedCycles, diags);
            }
        }
        stack.removeLast();
        state.put(m.name(), 2);
        order.add(m);
    }

    /**
     * Liefert die direkten Modulabhängigkeiten einer Einheit (Importreihenfolge, ohne Duplikate).
     *
     * @param unit Moduleinheit
     * @return Modulnamen
     */
    public static List<String> dependenciesOf(ModuleUnit unit) {
        Set<String> deps = new LinkedHashSet<>();
        for (ImportDecl imp : unit.imports()) {
            deps.add(imp.module());
        }
        return List.copyOf(deps);
    }
}
