package de.swfdtf.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * ArchUnit-artige Fitness-Functions auf Bytecode-Ebene für Modul- und Schichtengrenzen ({@code #3222}).
 *
 * <p>Liest kompilierte {@code .class}-Dateien mit einem eigenen Konstantenpool-Parser (JVMS §4.4, ohne ASM oder
 * ArchUnit) und baut daraus einen Klassen- und Paket-Abhängigkeitsgraphen. Erfasst werden Klassenkonstanten,
 * Feld-/Methodenreferenzen sowie alle Typen in Deskriptoren und generischen Signaturen (UTF-8-Einträge, die nicht
 * nur Zeichenkettenkonstanten sind). Darauf laufen {@link Rule Regeln}: azyklische Paketabhängigkeiten
 * (Tarjan-SCC), Paket-Privatsphäre interner Klassen und Schichtentrennung (z. B. Logik-Pakete ohne
 * Render-Thread-APIs).</p>
 */
public final class ArchitectureFitness {

    private static final int CLASS_MAGIC = 0xCAFEBABE;
    private static final int ACC_PUBLIC = 0x0001;
    private static final Pattern DESCRIPTOR_TYPE = Pattern.compile("L([A-Za-z0-9_$/]+)[;<]");

    private ArchitectureFitness() {
    }

    /**
     * Eine analysierte Klasse.
     *
     * @param name         voll qualifizierter Name mit Punkten (z. B. {@code de.swfdtf.core.Xxh3})
     * @param packageName  Paketname
     * @param publicClass  ob die Klasse {@code public} ist
     * @param dependencies referenzierte Klassen (Punkt-Notation, ohne die Klasse selbst, Arrays aufgelöst)
     */
    public record ClassNode(String name, String packageName, boolean publicClass, Set<String> dependencies) {

        /**
         * Kopiert die Abhängigkeitsmenge unveränderlich.
         *
         * @param name         Klassenname
         * @param packageName  Paketname
         * @param publicClass  Sichtbarkeit
         * @param dependencies Abhängigkeiten
         */
        public ClassNode {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(packageName, "packageName");
            dependencies = Collections.unmodifiableSet(new TreeSet<>(dependencies));
        }

        /**
         * Name der äußersten Klasse (ohne {@code $Nested}-Suffixe).
         *
         * @return Top-Level-Klassenname
         */
        public String topLevelName() {
            int dollar = name.indexOf('$', packageName.isEmpty() ? 0 : packageName.length() + 1);
            return dollar < 0 ? name : name.substring(0, dollar);
        }
    }

    /**
     * Ein Regelverstoß.
     *
     * @param rule   Name der verletzten Regel
     * @param detail Beschreibung (z. B. betroffene Klasse und Ziel)
     */
    public record Violation(String rule, String detail) {

        @Override
        public String toString() {
            return "[" + rule + "] " + detail;
        }
    }

    /** Eine Fitness-Regel über einem {@link ClassGraph}. */
    public interface Rule {

        /**
         * Name der Regel.
         *
         * @return Regelname
         */
        String name();

        /**
         * Prüft den Graphen.
         *
         * @param graph analysierter Klassengraph
         * @return gefundene Verstöße (leer = erfüllt)
         */
        List<Violation> check(ClassGraph graph);
    }

    /**
     * Unveränderlicher Klassen- und Paketgraph.
     */
    public static final class ClassGraph {

        private final Map<String, ClassNode> classes;

        private ClassGraph(Map<String, ClassNode> classes) {
            this.classes = Collections.unmodifiableMap(new TreeMap<>(classes));
        }

        /**
         * Baut einen Graphen aus Klassenknoten.
         *
         * @param nodes Klassenknoten
         * @return Graph
         */
        public static ClassGraph of(List<ClassNode> nodes) {
            Map<String, ClassNode> map = new LinkedHashMap<>();
            for (ClassNode node : nodes) {
                map.put(node.name(), node);
            }
            return new ClassGraph(map);
        }

        /**
         * Alle Klassen nach Namen.
         *
         * @return unveränderliche Abbildung
         */
        public Map<String, ClassNode> classes() {
            return classes;
        }

        /**
         * Paketgraph: Paket → referenzierte Pakete innerhalb des Graphen (ohne Selbstkanten).
         *
         * @return sortierte Abbildung
         */
        public Map<String, Set<String>> packageDependencies() {
            Map<String, Set<String>> result = new TreeMap<>();
            for (ClassNode node : classes.values()) {
                Set<String> targets = result.computeIfAbsent(node.packageName(), k -> new TreeSet<>());
                for (String dep : node.dependencies()) {
                    ClassNode target = classes.get(dep);
                    if (target != null && !target.packageName().equals(node.packageName())) {
                        targets.add(target.packageName());
                    }
                }
            }
            return result;
        }

        /**
         * Stark zusammenhängende Komponenten des Paketgraphen mit mehr als einem Paket (= Zyklen).
         *
         * @return Zyklen als sortierte Paketmengen
         */
        public List<Set<String>> packageCycles() {
            return stronglyConnected(packageDependencies());
        }
    }

    /**
     * Analysiert eine Klassendatei.
     *
     * @param classBytes Inhalt der {@code .class}-Datei
     * @return Klassenknoten
     * @throws IOException wenn die Datei keine gültige Klassendatei ist
     */
    public static ClassNode readClass(byte[] classBytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(classBytes));
        if (in.readInt() != CLASS_MAGIC) {
            throw new IOException("Keine gültige Klassendatei (Magic fehlt)");
        }
        in.readUnsignedShort();
        in.readUnsignedShort();
        int count = in.readUnsignedShort();
        String[] utf8 = new String[count];
        int[] tags = new int[count];
        int[] refA = new int[count];
        boolean[] stringConstant = new boolean[count];
        for (int i = 1; i < count; i++) {
            int tag = in.readUnsignedByte();
            tags[i] = tag;
            switch (tag) {
                case 1 -> utf8[i] = in.readUTF();
                case 3, 4 -> in.readInt();
                case 5, 6 -> {
                    in.readLong();
                    i++;
                }
                case 7, 16, 19, 20 -> refA[i] = in.readUnsignedShort();
                case 8 -> {
                    refA[i] = in.readUnsignedShort();
                }
                case 9, 10, 11, 12, 17, 18 -> {
                    refA[i] = in.readUnsignedShort();
                    in.readUnsignedShort();
                }
                case 15 -> {
                    in.readUnsignedByte();
                    refA[i] = in.readUnsignedShort();
                }
                default -> throw new IOException("Unbekanntes Konstantenpool-Tag " + tag + " an Index " + i);
            }
        }
        for (int i = 1; i < count; i++) {
            if (tags[i] == 8 && refA[i] > 0 && refA[i] < count) {
                stringConstant[refA[i]] = true;
            }
        }
        int access = in.readUnsignedShort();
        int thisClass = in.readUnsignedShort();
        if (thisClass <= 0 || thisClass >= count || tags[thisClass] != 7) {
            throw new IOException("Ungültige this_class-Referenz " + thisClass);
        }
        String internalName = utf8[refA[thisClass]];
        Set<String> deps = new TreeSet<>();
        for (int i = 1; i < count; i++) {
            if (tags[i] == 7) {
                addInternalName(deps, utf8[refA[i]]);
            } else if (tags[i] == 1 && !stringConstant[i] && utf8[i] != null && utf8[i].indexOf('L') >= 0) {
                Matcher matcher = DESCRIPTOR_TYPE.matcher(utf8[i]);
                while (matcher.find()) {
                    addInternalName(deps, matcher.group(1));
                }
            }
        }
        String name = internalName.replace('/', '.');
        deps.remove(name);
        int slash = internalName.lastIndexOf('/');
        String pkg = slash < 0 ? "" : internalName.substring(0, slash).replace('/', '.');
        return new ClassNode(name, pkg, (access & ACC_PUBLIC) != 0, deps);
    }

    private static void addInternalName(Set<String> deps, String raw) {
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String element = raw;
        if (element.startsWith("[")) {
            element = element.replaceFirst("^\\[+", "");
            if (!element.startsWith("L") || !element.endsWith(";")) {
                return;
            }
            element = element.substring(1, element.length() - 1);
        }
        deps.add(element.replace('/', '.'));
    }

    /**
     * Liest alle Klassendateien unterhalb eines Klassenverzeichnisses.
     *
     * @param classesRoot Wurzel (z. B. {@code build/classes/java/main})
     * @return Klassengraph
     * @throws IOException bei Lesefehlern oder beschädigten Klassendateien
     */
    public static ClassGraph scan(Path classesRoot) throws IOException {
        List<ClassNode> nodes = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(classesRoot)) {
            files = walk.filter(p -> p.getFileName().toString().endsWith(".class"))
                    .filter(p -> !p.getFileName().toString().equals("module-info.class"))
                    .sorted()
                    .toList();
        }
        for (Path file : files) {
            nodes.add(readClass(Files.readAllBytes(file)));
        }
        return ClassGraph.of(nodes);
    }

    /**
     * Wertet Regeln aus.
     *
     * @param graph Klassengraph
     * @param rules Regeln
     * @return alle Verstöße in Regelreihenfolge
     */
    public static List<Violation> evaluate(ClassGraph graph, List<Rule> rules) {
        List<Violation> violations = new ArrayList<>();
        for (Rule rule : rules) {
            violations.addAll(rule.check(graph));
        }
        return violations;
    }

    /**
     * Regel: der Paketgraph unterhalb eines Präfixes ist azyklisch. Bekannte, bewusst eingefrorene Zyklen
     * (vgl. ArchUnit-{@code FreezingArchRule}) dürfen bestehen bleiben, aber nicht wachsen; jeder neue oder
     * vergrößerte Zyklus ist ein Verstoß.
     *
     * @param packagePrefix Paketpräfix (z. B. {@code de.swfdtf})
     * @param frozenCycles  eingefrorene Zyklen (Paketmengen); leer = streng azyklisch
     * @return Regel
     */
    public static Rule acyclicPackages(String packagePrefix, List<Set<String>> frozenCycles) {
        List<Set<String>> frozen = List.copyOf(frozenCycles);
        return new Rule() {
            @Override
            public String name() {
                return "acyclic-packages";
            }

            @Override
            public List<Violation> check(ClassGraph graph) {
                Map<String, Set<String>> deps = new TreeMap<>();
                for (Map.Entry<String, Set<String>> e : graph.packageDependencies().entrySet()) {
                    if (inPrefix(e.getKey(), packagePrefix)) {
                        Set<String> targets = new TreeSet<>();
                        for (String t : e.getValue()) {
                            if (inPrefix(t, packagePrefix)) {
                                targets.add(t);
                            }
                        }
                        deps.put(e.getKey(), targets);
                    }
                }
                List<Violation> result = new ArrayList<>();
                for (Set<String> cycle : stronglyConnected(deps)) {
                    boolean tolerated = frozen.stream().anyMatch(f -> f.containsAll(cycle));
                    if (!tolerated) {
                        result.add(new Violation(name(), "Paketzyklus " + cycle));
                    }
                }
                return result;
            }
        };
    }

    /**
     * Regel: interne Klassen eines Pakets werden außerhalb nur von erlaubten Paketen referenziert. Zusätzlich
     * dürfen nicht-öffentliche Klassen des Pakets nie von außen referenziert werden (z. B. über eingeschleusten
     * Bytecode oder gleichnamige Split-Pakete).
     *
     * @param packageName     geschütztes Paket (z. B. {@code de.swfdtf.ecs})
     * @param internalClasses einfache Namen der internen Top-Level-Klassen
     * @param allowedPackages Pakete außerhalb, die interne Klassen nutzen dürfen
     * @return Regel
     */
    public static Rule packagePrivacy(String packageName, Set<String> internalClasses, Set<String> allowedPackages) {
        Set<String> internals = Set.copyOf(internalClasses);
        Set<String> allowed = Set.copyOf(allowedPackages);
        return new Rule() {
            @Override
            public String name() {
                return "package-privacy(" + packageName + ")";
            }

            @Override
            public List<Violation> check(ClassGraph graph) {
                List<Violation> result = new ArrayList<>();
                for (ClassNode node : graph.classes().values()) {
                    if (node.packageName().equals(packageName)) {
                        continue;
                    }
                    for (String dep : node.dependencies()) {
                        ClassNode target = graph.classes().get(dep);
                        if (target == null || !target.packageName().equals(packageName)) {
                            continue;
                        }
                        String simple = target.topLevelName().substring(packageName.length() + 1);
                        boolean hidden = !target.publicClass();
                        boolean internal = internals.contains(simple) && !allowed.contains(node.packageName());
                        if (hidden || internal) {
                            result.add(new Violation(name(), node.name() + " -> " + dep
                                    + (hidden ? " (nicht öffentlich)" : " (intern)")));
                        }
                    }
                }
                return result;
            }
        };
    }

    /**
     * Regel: Klassen der angegebenen Schicht referenzieren keine Klassen mit verbotenem Präfix (z. B. Logik-Pakete
     * ohne {@code org.lwjgl.opengl}/{@code org.lwjgl.glfw}, die nur auf dem Render-Thread gültig sind).
     *
     * @param ruleName          Regelname
     * @param layerPackages     Pakete der geprüften Schicht (inklusive Unterpakete)
     * @param forbiddenPrefixes verbotene Klassen- oder Paketpräfixe
     * @return Regel
     */
    public static Rule layerMustNotDependOn(String ruleName, Set<String> layerPackages,
                                            Set<String> forbiddenPrefixes) {
        Set<String> layer = Set.copyOf(layerPackages);
        Set<String> forbidden = Set.copyOf(forbiddenPrefixes);
        return new Rule() {
            @Override
            public String name() {
                return ruleName;
            }

            @Override
            public List<Violation> check(ClassGraph graph) {
                List<Violation> result = new ArrayList<>();
                for (ClassNode node : graph.classes().values()) {
                    if (layer.stream().noneMatch(p -> inPrefix(node.packageName(), p))) {
                        continue;
                    }
                    for (String dep : node.dependencies()) {
                        if (forbidden.stream().anyMatch(dep::startsWith)) {
                            result.add(new Violation(ruleName, node.name() + " -> " + dep));
                        }
                    }
                }
                return result;
            }
        };
    }

    private static boolean inPrefix(String pkg, String prefix) {
        return pkg.equals(prefix) || pkg.startsWith(prefix + ".");
    }

    /**
     * Tarjan-SCC (iterativ) über einem gerichteten Graphen; liefert nur Komponenten mit mehr als einem Knoten.
     *
     * @param graph Knoten → Nachfolger
     * @return Komponenten als sortierte Mengen, sortiert nach erstem Element
     */
    static List<Set<String>> stronglyConnected(Map<String, Set<String>> graph) {
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> low = new HashMap<>();
        Deque<String> stack = new ArrayDeque<>();
        Set<String> onStack = new TreeSet<>();
        List<Set<String>> result = new ArrayList<>();
        int[] counter = {0};
        for (String root : graph.keySet()) {
            if (index.containsKey(root)) {
                continue;
            }
            Deque<Object[]> work = new ArrayDeque<>();
            work.push(new Object[]{root, new ArrayList<>(graph.getOrDefault(root, Set.of())).iterator()});
            index.put(root, counter[0]);
            low.put(root, counter[0]);
            counter[0]++;
            stack.push(root);
            onStack.add(root);
            while (!work.isEmpty()) {
                Object[] frame = work.peek();
                String v = (String) frame[0];
                @SuppressWarnings("unchecked")
                Iterator<String> it = (Iterator<String>) frame[1];
                if (it.hasNext()) {
                    String w = it.next();
                    if (!index.containsKey(w)) {
                        index.put(w, counter[0]);
                        low.put(w, counter[0]);
                        counter[0]++;
                        stack.push(w);
                        onStack.add(w);
                        work.push(new Object[]{w, new ArrayList<>(graph.getOrDefault(w, Set.of())).iterator()});
                    } else if (onStack.contains(w)) {
                        low.put(v, Math.min(low.get(v), index.get(w)));
                    }
                } else {
                    work.pop();
                    if (!work.isEmpty()) {
                        String parent = (String) work.peek()[0];
                        low.put(parent, Math.min(low.get(parent), low.get(v)));
                    }
                    if (low.get(v).equals(index.get(v))) {
                        Set<String> component = new TreeSet<>();
                        String w;
                        do {
                            w = stack.pop();
                            onStack.remove(w);
                            component.add(w);
                        } while (!w.equals(v));
                        if (component.size() > 1) {
                            result.add(component);
                        }
                    }
                }
            }
        }
        result.sort((a, b) -> a.iterator().next().compareTo(b.iterator().next()));
        return result;
    }
}
