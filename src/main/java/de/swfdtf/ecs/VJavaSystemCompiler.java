package de.swfdtf.ecs;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.StringWriter;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.lang.model.SourceVersion;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * {@code .vjava}-Compiler für deklarative ECS-Systeme ({@code #3445}).
 *
 * <p>Syntax (je Annotation eine Zeile, Body als vJava-Java-Block):</p>
 * <pre>
 * &#64;EcsSystem("Movement")
 * &#64;Query(all = {"Position", "Velocity"}, none = {"Frozen"})
 * &#64;Read({"Velocity"})
 * &#64;Write({"Position"})
 * &#64;After({"Input"})
 * &#64;Before({"Render"})
 * &#64;-&gt;{
 *     query.forEachChunk(chunk -&gt; { ... });
 * }&lt;&lt;
 * </pre>
 *
 * <p>Für jedes System wird eine Java-21-Klasse im Paket {@link #GENERATED_PACKAGE} erzeugt, die
 * {@link DeclarativeEcsSystem} implementiert: Name, Reads, Writes, {@code @After}/{@code @Before} und die
 * Query-Filter stehen als {@code static final}-Konstanten im Bytecode; die Klasse trägt keine Laufzeit-Annotationen.
 * Im Body stehen {@code world}, {@code deltaSeconds}, die kompilierte {@code query} (sofern deklariert) und für jede
 * referenzierte Komponente eine gleichnamige {@link ComponentType}-Variable zur Verfügung. Bytecode entsteht per
 * In-Memory-{@code javac}; eine generierte Factory ({@code Supplier}) instanziiert alle Systeme, die einmalig per
 * {@link MethodHandle} (ohne {@code java.lang.reflect}) erzeugt wird.</p>
 */
public final class VJavaSystemCompiler {

    /** Paket der generierten Klassen. */
    public static final String GENERATED_PACKAGE = "de.swfdtf.ecs.gen";

    private static final Pattern ANNOTATION = Pattern.compile("^@(\\w+)\\s*\\((.*)\\)\\s*$");
    private static final Pattern STRING = Pattern.compile("\"([^\"]*)\"");
    private static final Pattern NAMED_LIST = Pattern.compile("(\\w+)\\s*=\\s*\\{([^}]*)}");
    private static final String BODY_OPEN = "@->{";
    private static final String BODY_CLOSE = "}<<";

    /**
     * Deklaration eines Systems aus dem {@code .vjava}-Quelltext.
     *
     * @param name    Systemname (Java-Bezeichner)
     * @param reads   gelesene Komponenten
     * @param writes  geschriebene Komponenten
     * @param after   Vorgänger-Systeme
     * @param before  Nachfolger-Systeme
     * @param all     Query-{@code all}
     * @param any     Query-{@code any}
     * @param none    Query-{@code none}
     * @param changed Query-{@code changed}
     * @param body    Java-Body von {@code update}
     * @param line    Zeile der {@code @EcsSystem}-Annotation (1-basiert)
     */
    public record SystemDeclaration(String name, List<String> reads, List<String> writes, List<String> after,
                                    List<String> before, List<String> all, List<String> any, List<String> none,
                                    List<String> changed, String body, int line) {

        /**
         * Erzeugt eine unveränderliche Deklaration.
         *
         * @param name    Name
         * @param reads   Reads
         * @param writes  Writes
         * @param after   After
         * @param before  Before
         * @param all     All
         * @param any     Any
         * @param none    None
         * @param changed Changed
         * @param body    Body
         * @param line    Zeile
         */
        public SystemDeclaration {
            reads = List.copyOf(reads);
            writes = List.copyOf(writes);
            after = List.copyOf(after);
            before = List.copyOf(before);
            all = List.copyOf(all);
            any = List.copyOf(any);
            none = List.copyOf(none);
            changed = List.copyOf(changed);
        }
    }

    /**
     * Ergebnis einer Kompilierung: generierter Quelltext, Bytecode und Factory.
     *
     * @param module       Modulname
     * @param declarations Deklarationen in Quelltext-Reihenfolge
     * @param sources      generierter Java-Quelltext je Binärname
     * @param classBytes   Bytecode je Binärname
     * @param factoryClass Binärname der Factory
     */
    public record CompiledSystems(String module, List<SystemDeclaration> declarations, Map<String, String> sources,
                                  Map<String, byte[]> classBytes, String factoryClass) {

        /**
         * Erzeugt ein unveränderliches Ergebnis.
         *
         * @param module       Modul
         * @param declarations Deklarationen
         * @param sources      Quelltexte
         * @param classBytes   Bytecode
         * @param factoryClass Factory
         */
        public CompiledSystems {
            declarations = List.copyOf(declarations);
            sources = Map.copyOf(sources);
            classBytes = Map.copyOf(classBytes);
        }

        /**
         * Lädt den Bytecode in einen eigenen Class-Loader und instanziiert alle Systeme über die generierte Factory.
         *
         * @return Systeme in Deklarationsreihenfolge
         * @throws IllegalStateException wenn das Laden scheitert
         */
        @SuppressWarnings("unchecked")
        public List<DeclarativeEcsSystem> instantiate() {
            ClassLoader loader = new BytesClassLoader(VJavaSystemCompiler.class.getClassLoader(), classBytes);
            try {
                Class<?> factory = loader.loadClass(factoryClass);
                MethodHandle constructor = MethodHandles.publicLookup()
                        .findConstructor(factory, MethodType.methodType(void.class));
                Supplier<List<DeclarativeEcsSystem>> supplier =
                        (Supplier<List<DeclarativeEcsSystem>>) constructor.invoke();
                return supplier.get();
            } catch (Throwable e) {
                throw new IllegalStateException("cannot instantiate generated systems of " + module, e);
            }
        }
    }

    private VJavaSystemCompiler() {
    }

    /**
     * Parst alle {@code @EcsSystem}-Deklarationen eines {@code .vjava}-Quelltexts.
     *
     * @param source Quelltext
     * @return Deklarationen in Quelltext-Reihenfolge
     * @throws IllegalArgumentException bei Syntaxfehlern (mit Zeilennummer)
     */
    public static List<SystemDeclaration> parse(String source) {
        String[] lines = source.split("\\R", -1);
        List<SystemDeclaration> result = new ArrayList<>();
        int i = 0;
        while (i < lines.length) {
            String trimmed = lines[i].trim();
            if (!trimmed.startsWith("@EcsSystem")) {
                i++;
                continue;
            }
            int declLine = i + 1;
            Map<String, String> args = new LinkedHashMap<>();
            while (i < lines.length && !lines[i].trim().startsWith(BODY_OPEN)) {
                String line = lines[i].trim();
                if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("//")) {
                    Matcher m = ANNOTATION.matcher(line);
                    if (!m.matches()) {
                        throw error(i + 1, "expected @EcsSystem annotation or @->{ body, got: " + line);
                    }
                    if (args.put(m.group(1), m.group(2)) != null) {
                        throw error(i + 1, "duplicate annotation @" + m.group(1));
                    }
                }
                i++;
            }
            if (i >= lines.length) {
                throw error(declLine, "missing @->{ body for system");
            }
            StringBuilder body = new StringBuilder();
            String first = lines[i].trim().substring(BODY_OPEN.length());
            i++;
            boolean closed = false;
            if (first.endsWith(BODY_CLOSE)) {
                body.append(first, 0, first.length() - BODY_CLOSE.length()).append('\n');
                closed = true;
            } else {
                body.append(first).append('\n');
            }
            while (!closed && i < lines.length) {
                String line = lines[i];
                i++;
                if (line.trim().endsWith(BODY_CLOSE)) {
                    String t = line.stripTrailing();
                    body.append(t, 0, t.length() - BODY_CLOSE.length()).append('\n');
                    closed = true;
                } else {
                    body.append(line).append('\n');
                }
            }
            if (!closed) {
                throw error(declLine, "unterminated @->{ body (missing }<<)");
            }
            result.add(declaration(args, body.toString(), declLine));
        }
        return result;
    }

    /**
     * Parst und kompiliert alle Systeme eines {@code .vjava}-Moduls zu Bytecode.
     *
     * @param module Modulname (Java-Bezeichner-Teil der Factory, z. B. {@code main})
     * @param source Quelltext
     * @return Kompilat
     * @throws IllegalArgumentException bei Syntaxfehlern
     * @throws IllegalStateException    bei Java-Compilerfehlern oder fehlendem System-{@code javac}
     */
    public static CompiledSystems compile(String module, String source) {
        List<SystemDeclaration> declarations = parse(source);
        Map<String, String> sources = new LinkedHashMap<>();
        StringBuilder factory = new StringBuilder();
        String factoryName = "Systems_" + module.replaceAll("\\W", "_");
        factory.append("package ").append(GENERATED_PACKAGE).append(";\n\n")
                .append("public final class ").append(factoryName)
                .append(" implements java.util.function.Supplier<java.util.List<de.swfdtf.ecs.DeclarativeEcsSystem>>")
                .append(" {\n    @Override\n")
                .append("    public java.util.List<de.swfdtf.ecs.DeclarativeEcsSystem> get() {\n")
                .append("        return java.util.List.of(");
        for (int d = 0; d < declarations.size(); d++) {
            SystemDeclaration decl = declarations.get(d);
            if (sources.containsKey(GENERATED_PACKAGE + "." + decl.name())) {
                throw error(decl.line(), "duplicate system name " + decl.name());
            }
            sources.put(GENERATED_PACKAGE + "." + decl.name(), generateSource(decl));
            factory.append(d == 0 ? "" : ", ").append("new ").append(decl.name()).append("()");
        }
        factory.append(");\n    }\n}\n");
        String factoryBinary = GENERATED_PACKAGE + "." + factoryName;
        sources.put(factoryBinary, factory.toString());
        return new CompiledSystems(module, declarations, sources, javac(sources), factoryBinary);
    }

    /**
     * Erzeugt den Java-Quelltext der System-Klasse einer Deklaration.
     *
     * @param decl Deklaration
     * @return Java-Quelltext
     */
    public static String generateSource(SystemDeclaration decl) {
        StringBuilder src = new StringBuilder();
        src.append("package ").append(GENERATED_PACKAGE).append(";\n\n")
                .append("import de.swfdtf.ecs.ComponentType;\n")
                .append("import de.swfdtf.ecs.DeclarativeEcsSystem;\n")
                .append("import de.swfdtf.ecs.EcsQuery;\n")
                .append("import de.swfdtf.ecs.EcsWorld;\n")
                .append("import java.util.List;\n\n")
                .append("/** Generiert aus .vjava-@EcsSystem (Zeile ").append(decl.line()).append("). */\n")
                .append("public final class ").append(decl.name()).append(" implements DeclarativeEcsSystem {\n")
                .append("    public static final String NAME = \"").append(decl.name()).append("\";\n");
        constant(src, "READS", decl.reads());
        constant(src, "WRITES", decl.writes());
        constant(src, "AFTER", decl.after());
        constant(src, "BEFORE", decl.before());
        constant(src, "QUERY_ALL", decl.all());
        constant(src, "QUERY_ANY", decl.any());
        constant(src, "QUERY_NONE", decl.none());
        constant(src, "QUERY_CHANGED", decl.changed());
        src.append("    private EcsWorld boundWorld;\n")
                .append("    private EcsQuery boundQuery;\n\n");
        getter(src, "String", "name", "NAME");
        getter(src, "List<String>", "reads", "READS");
        getter(src, "List<String>", "writes", "WRITES");
        getter(src, "List<String>", "runsAfter", "AFTER");
        getter(src, "List<String>", "runsBefore", "BEFORE");
        getter(src, "List<String>", "queryAll", "QUERY_ALL");
        getter(src, "List<String>", "queryAny", "QUERY_ANY");
        getter(src, "List<String>", "queryNone", "QUERY_NONE");
        getter(src, "List<String>", "queryChanged", "QUERY_CHANGED");
        src.append("    @Override\n")
                .append("    public void update(EcsWorld world, double deltaSeconds) {\n")
                .append("        if (boundWorld != world) {\n")
                .append("            boundQuery = hasQuery() ? world.query(queryDescriptor(world)) : null;\n")
                .append("            boundWorld = world;\n")
                .append("        }\n")
                .append("        final EcsQuery query = boundQuery;\n");
        List<String> components = new ArrayList<>();
        for (List<String> names : List.of(decl.all(), decl.any(), decl.none(), decl.changed(), decl.reads(),
                decl.writes())) {
            for (String name : names) {
                if (!components.contains(name)) {
                    components.add(name);
                }
            }
        }
        for (String component : components) {
            src.append("        final ComponentType ").append(component).append(" = world.componentType(\"")
                    .append(component).append("\");\n");
        }
        src.append("        // ---- vJava-Body ----\n")
                .append(decl.body())
                .append("    }\n}\n");
        return src.toString();
    }

    private static void constant(StringBuilder src, String field, List<String> values) {
        src.append("    public static final List<String> ").append(field).append(" = List.of(");
        for (int i = 0; i < values.size(); i++) {
            src.append(i == 0 ? "\"" : ", \"").append(values.get(i)).append('"');
        }
        src.append(");\n");
    }

    private static void getter(StringBuilder src, String type, String method, String field) {
        src.append("    @Override\n    public ").append(type).append(' ').append(method).append("() {\n")
                .append("        return ").append(field).append(";\n    }\n\n");
    }

    private static SystemDeclaration declaration(Map<String, String> args, String body, int line) {
        List<String> names = strings(args.remove("EcsSystem"));
        if (names.size() != 1 || !isName(names.get(0))) {
            throw error(line, "@EcsSystem needs exactly one system name that is a Java identifier");
        }
        List<String> reads = names(args.remove("Read"), line);
        List<String> writes = names(args.remove("Write"), line);
        List<String> after = names(args.remove("After"), line);
        List<String> before = names(args.remove("Before"), line);
        Map<String, List<String>> query = new LinkedHashMap<>();
        String queryArgs = args.remove("Query");
        if (queryArgs != null) {
            Matcher m = NAMED_LIST.matcher(queryArgs);
            boolean named = false;
            while (m.find()) {
                named = true;
                String key = m.group(1);
                if (!List.of("all", "any", "none", "changed").contains(key)) {
                    throw error(line, "unknown @Query filter " + key);
                }
                query.put(key, names(m.group(2), line));
            }
            if (!named) {
                query.put("all", names(queryArgs, line));
            }
        }
        if (!args.isEmpty()) {
            throw error(line, "unknown annotation @" + args.keySet().iterator().next());
        }
        return new SystemDeclaration(names.get(0), reads, writes, after, before,
                query.getOrDefault("all", List.of()), query.getOrDefault("any", List.of()),
                query.getOrDefault("none", List.of()), query.getOrDefault("changed", List.of()), body, line);
    }

    private static List<String> names(String args, int line) {
        List<String> result = strings(args);
        for (String name : result) {
            if (!isName(name)) {
                throw error(line, "name is not a Java identifier: " + name);
            }
        }
        return result;
    }

    private static List<String> strings(String args) {
        List<String> result = new ArrayList<>();
        if (args != null) {
            Matcher m = STRING.matcher(args);
            while (m.find()) {
                result.add(m.group(1));
            }
        }
        return result;
    }

    private static boolean isName(String name) {
        return SourceVersion.isName(name) && name.indexOf('.') < 0
                && !List.of("world", "deltaSeconds", "query").contains(name);
    }

    private static IllegalArgumentException error(int line, String message) {
        return new IllegalArgumentException("vjava:" + line + ": " + message);
    }

    private static Map<String, byte[]> javac(Map<String, String> sources) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("system Java compiler unavailable (JRE without javac)");
        }
        Map<String, byte[]> output = new LinkedHashMap<>();
        List<JavaFileObject> units = new ArrayList<>();
        for (Map.Entry<String, String> entry : sources.entrySet()) {
            units.add(new SourceFile(entry.getKey(), entry.getValue()));
        }
        StringWriter diagnostics = new StringWriter();
        try (StandardJavaFileManager standard = compiler.getStandardFileManager(null, null, null);
             JavaFileManager files = new CapturingFileManager(standard, output)) {
            List<String> options = List.of("--release", "21", "-proc:none", "-classpath", classpath());
            Boolean ok = compiler.getTask(diagnostics, files, null, options, null, units).call();
            if (!Boolean.TRUE.equals(ok)) {
                throw new IllegalStateException("generated ECS systems do not compile:\n" + diagnostics);
            }
        } catch (IOException e) {
            throw new IllegalStateException("in-memory compilation failed", e);
        }
        return output;
    }

    private static String classpath() {
        String path = System.getProperty("java.class.path", "");
        CodeSource code = DeclarativeEcsSystem.class.getProtectionDomain().getCodeSource();
        if (code == null || code.getLocation() == null) {
            return path;
        }
        try {
            Path own = Path.of(code.getLocation().toURI());
            return path.isEmpty() ? own.toString() : own + File.pathSeparator + path;
        } catch (URISyntaxException e) {
            return path;
        }
    }

    private static final class SourceFile extends SimpleJavaFileObject {
        private final String code;

        SourceFile(String binaryName, String code) {
            super(URI.create("string:///" + binaryName.replace('.', '/') + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    private static final class ClassOutput extends SimpleJavaFileObject {
        private final String binaryName;
        private final Map<String, byte[]> output;

        ClassOutput(String binaryName, Map<String, byte[]> output) {
            super(URI.create("mem:///" + binaryName.replace('.', '/') + Kind.CLASS.extension), Kind.CLASS);
            this.binaryName = binaryName;
            this.output = output;
        }

        @Override
        public OutputStream openOutputStream() {
            return new ByteArrayOutputStream() {
                @Override
                public void close() throws IOException {
                    super.close();
                    output.put(binaryName, toByteArray());
                }
            };
        }
    }

    private static final class CapturingFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        private final Map<String, byte[]> output;

        CapturingFileManager(StandardJavaFileManager delegate, Map<String, byte[]> output) {
            super(delegate);
            this.output = output;
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className, JavaFileObject.Kind kind,
                                                   FileObject sibling) throws IOException {
            if (kind == JavaFileObject.Kind.CLASS) {
                return new ClassOutput(className, output);
            }
            return super.getJavaFileForOutput(location, className, kind, sibling);
        }
    }

    private static final class BytesClassLoader extends ClassLoader {
        private final Map<String, byte[]> classes;

        BytesClassLoader(ClassLoader parent, Map<String, byte[]> classes) {
            super(parent);
            this.classes = classes;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] bytes = classes.get(name);
            if (bytes == null) {
                throw new ClassNotFoundException(name);
            }
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
