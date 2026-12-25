package de.swfdtf.parser;

import de.swfdtf.core.DynamicCodegenPolicy;
import de.swfdtf.game.Game;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.math.BigInteger;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileManager;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Uebersetzt die {@code .java}-Dateien eines Projekts im Speicher. Nur Desktop mit JDK; der Web-Build ersetzt die
 * Klasse.
 */
public final class GameCodeCompiler {

    private static final Set<String> SKIPPED = Set.of("lib", "test", "tests");
    private static final Pattern PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");

    private GameCodeCompiler() {
    }

    /**
     * Uebersetzt und laedt die Klassen.
     *
     * @param root       Projektordner
     * @param imports    Namen aus {@code @Java import}
     * @param fullAccess ob {@code project.vjava.json} die Sperre aufhebt
     * @param previous   bisherige Klassen oder {@code null}; bei unveraendertem Quelltext kommen sie zurueck
     * @return Projektklassen
     * @throws VJavaCompileException bei Fehlern, mit Datei und Zeile
     */
    public static GameCode compile(Path root, List<String> imports, boolean fullAccess, GameCode previous) {
        Map<String, String> sources = readSources(root);
        List<Path> libraries = libraries(root);
        String fingerprint = fingerprint(sources, libraries, imports, fullAccess);
        if (previous != null && previous.fingerprint().equals(fingerprint)) {
            return previous;
        }
        GameBytecode bytecode = compileToBytecode(sources, fullAccess ? libraries : List.of(), fullAccess);
        ClassLoader parent = Game.class.getClassLoader();
        if (fullAccess && !libraries.isEmpty()) {
            parent = new URLClassLoader(libraries.stream().map(GameCodeCompiler::url).toArray(URL[]::new), parent);
        }
        return GameCode.load(bytecode, imports, fullAccess, parent, fingerprint);
    }

    /**
     * Nur uebersetzen, etwa fuer den Export.
     *
     * @param root       Projektordner
     * @param fullAccess ob die Sperre aufgehoben ist ({@code lib/*.jar} im Klassenpfad)
     * @return Klassendateien
     * @throws VJavaCompileException bei Fehlern
     */
    public static GameBytecode compileToBytecode(Path root, boolean fullAccess) {
        GameBytecode bytecode =
                compileToBytecode(readSources(root), fullAccess ? libraries(root) : List.of(), fullAccess);
        if (!fullAccess) {
            GameBytecodeCheck.check(bytecode);
        }
        return bytecode;
    }

    private static GameBytecode compileToBytecode(Map<String, String> sources, List<Path> libraries,
                                                  boolean fullAccess) {
        checkNames(sources, fullAccess);
        if (sources.isEmpty()) {
            return new GameBytecode(Map.of(), Map.of());
        }
        DynamicCodegenPolicy.requireAllowed("GameCodeCompiler.compile");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new VJavaCompileException("Fuer eigene .java-Dateien braucht die Engine ein JDK (jdk.compiler)");
        }
        List<String> options = new ArrayList<>(List.of("-encoding", "UTF-8", "-proc:none", "-parameters", "-g",
                "-XDstringConcat=inline", "-implicit:none",
                // Exporte laufen auf Java 21, auch wenn mit einem neueren JDK gebaut wird.
                "-source", "21", "-target", "21"));
        List<String> classpath = new ArrayList<>();
        classpath.add(engineLocation());
        libraries.forEach(jar -> classpath.add(jar.toString()));
        options.add("-classpath");
        options.add(String.join(File.pathSeparator, classpath));

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        Map<String, ByteArrayOutputStream> output = new LinkedHashMap<>();
        Map<String, String> sourceByClass = new LinkedHashMap<>();
        List<Source> units = sources.entrySet().stream().map(e -> new Source(e.getKey(), e.getValue())).toList();
        try (StandardJavaFileManager standard =
                     compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            JavaFileManager manager = new ForwardingJavaFileManager<>(standard) {
                @Override
                public JavaFileObject getJavaFileForOutput(Location location, String className,
                                                           JavaFileObject.Kind kind, FileObject sibling) {
                    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                    output.put(className, bytes);
                    if (sibling instanceof Source source && className.indexOf('$') < 0) {
                        sourceByClass.put(className, source.path);
                    }
                    URI uri = URI.create("mem:///" + className.replace('.', '/') + kind.extension);
                    return new SimpleJavaFileObject(uri, kind) {
                        @Override
                        public OutputStream openOutputStream() {
                            return bytes;
                        }
                    };
                }
            };
            if (!compiler.getTask(null, manager, diagnostics, options, null, units).call()) {
                throw failure(diagnostics);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Map<String, byte[]> classes = new TreeMap<>();
        output.forEach((name, bytes) -> classes.put(name, bytes.toByteArray()));
        return new GameBytecode(classes, sourceByClass);
    }

    private static final class Source extends SimpleJavaFileObject {
        private final String path;
        private final String code;

        private Source(String path, String code) {
            super(uri(path), JavaFileObject.Kind.SOURCE);
            this.path = path;
            this.code = code;
        }

        private static URI uri(String path) {
            try {
                return new URI("mem", "", "/" + path, null);
            } catch (URISyntaxException e) {
                throw new IllegalArgumentException(path, e);
            }
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    private static VJavaCompileException failure(DiagnosticCollector<JavaFileObject> diagnostics) {
        StringBuilder message = new StringBuilder("Fehler in .java-Dateien:");
        String file = null;
        int line = 0;
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) {
                continue;
            }
            String path = d.getSource() instanceof Source source ? source.path : "?";
            if (file == null) {
                file = path;
                line = (int) Math.max(0, d.getLineNumber());
            }
            message.append('\n').append(path).append(':').append(d.getLineNumber()).append(": ")
                    .append(d.getMessage(Locale.ROOT));
        }
        return new VJavaCompileException(message.toString(), "", file, line,
                List.of(), "", null);
    }

    private static void checkNames(Map<String, String> sources, boolean fullAccess) {
        Map<String, String> byName = new LinkedHashMap<>();
        sources.forEach((path, code) -> {
            String name = path.substring(path.lastIndexOf('/') + 1, path.length() - ".java".length());
            String other = byName.put(name, path);
            if (other != null) {
                throw new VJavaCompileException("Zwei Klassen heissen '" + name + "': " + other + " und " + path);
            }
            String stripped = JavaBlockCompiler.stripJavaCommentsAndStrings(code);
            Matcher pkg = PACKAGE.matcher(stripped);
            if (pkg.find() && (pkg.group(1) + ".").matches("(de\\.swfdtf|java|javax)\\..*")) {
                throw new VJavaCompileException(path + ": Paket '" + pkg.group(1) + "' ist reserviert");
            }
            if (!fullAccess) {
                for (String forbidden : JavaBlockCompiler.SANDBOX_FORBIDDEN_APIS) {
                    if (stripped.contains(forbidden)) {
                        throw new VJavaCompileException("Sandbox: " + path + " benutzt " + forbidden
                                + ". Freischalten: project.vjava.json \"java\": {\"fullAccess\": true}");
                    }
                }
            }
        });
    }

    private static Map<String, String> readSources(Path root) {
        Map<String, String> sources = new TreeMap<>();
        if (root == null || !Files.isDirectory(root)) {
            return sources;
        }
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    String name = dir.equals(root) || dir.getFileName() == null ? "" : dir.getFileName().toString();
                    return name.startsWith(".") || SKIPPED.contains(name)
                            || ProjectScanner.SKIPPED_DIRECTORIES.contains(name)
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    String name = file.getFileName().toString();
                    if (name.endsWith(".java") && !name.startsWith(".") && !name.equals("module-info.java")
                            && !name.equals("package-info.java")) {
                        sources.put(root.relativize(file).toString().replace('\\', '/'),
                                Files.readString(file, StandardCharsets.UTF_8));
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read .java files in " + root, e);
        }
        return sources;
    }

    static List<Path> libraries(Path root) {
        Path lib = root != null ? root.resolve("lib") : null;
        if (lib == null || !Files.isDirectory(lib)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(lib)) {
            return files.filter(p -> p.toString().endsWith(".jar")).sorted().toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list " + lib, e);
        }
    }

    private static URL url(Path jar) {
        try {
            return jar.toUri().toURL();
        } catch (MalformedURLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String engineLocation() {
        CodeSource source = Game.class.getProtectionDomain().getCodeSource();
        if (source == null || source.getLocation() == null) {
            return System.getProperty("java.class.path", "");
        }
        try {
            return Path.of(source.getLocation().toURI()).toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String fingerprint(Map<String, String> sources, List<Path> libraries, List<String> imports,
                                      boolean fullAccess) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update((fullAccess + "|" + imports).getBytes(StandardCharsets.UTF_8));
            sources.forEach((path, code) -> digest.update((path + '\0' + code + '\0')
                    .getBytes(StandardCharsets.UTF_8)));
            for (Path jar : libraries) {
                digest.update((jar + "|" + jar.toFile().length() + "|" + jar.toFile().lastModified())
                        .getBytes(StandardCharsets.UTF_8));
            }
            return new BigInteger(1, digest.digest()).toString(16);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
