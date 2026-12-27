package de.swfdtf.tools;

import de.swfdtf.parser.AotSupport;
import de.swfdtf.parser.CompiledGameJar;
import de.swfdtf.parser.GameBytecode;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.PrecompiledGame;
import de.swfdtf.parser.ProjectScanner;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

/** Baut {@code game.jar}: Skriptklassen, Blockklassen und Projektdateien ohne {@code .vjava}. */
final class JarExporter {

    private static final LocalDateTime FIXED_TIME = LocalDateTime.of(1980, 2, 1, 0, 0);

    private JarExporter() {
    }

    static int export(Path project, Path jarFile, StandaloneBuilder.JarOptions options, Path mappingFile)
            throws IOException {
        Map<String, byte[]> classes = compile(VJavaToJava.generate(project, options.encryptStrings(), true));
        JavaBlockCompiler.CompiledBytecodePackage blocks =
                new JavaBlockCompiler().compileToBytecode(ProjectScanner.scan(project));
        classes.putAll(blocks.classBytecode());
        // Eigene .java-Klassen gehen durch denselben Obfuskator; ihre Bloecke liegen schon im Verzeichnis.
        PrecompiledGame own = PrecompiledGame.compile(project).orElse(null);
        Set<String> ownClasses = own != null ? own.code().classes().keySet() : Set.of();
        if (own != null) {
            classes.putAll(own.code().classes());
        }

        Map<String, String> renamed = Map.of();
        if (options.obfuscate()) {
            ClassObfuscator.Result result;
            try (URLClassLoader external = libraryLoader(project, own)) {
                // Klassen- und Feldnamen eigener Klassen stehen in Skripten und Spielstaenden.
                result = ClassObfuscator.obfuscate(classes, Set.of(), ownClasses, external);
            }
            classes = result.classes();
            renamed = result.classMapping();
            Files.writeString(mappingFile, result.mapping());
        }

        List<String> blockClasses = new ArrayList<>();
        for (String name : blocks.classBytecode().keySet()) {
            blockClasses.add(renamed.getOrDefault(name, name));
        }
        Map<String, String> snippets = new LinkedHashMap<>();
        for (Map.Entry<String, String> snippet : blocks.snippetClassByBlockId().entrySet()) {
            snippets.put(snippet.getKey(), renamed.getOrDefault(snippet.getValue(), snippet.getValue()));
        }

        Map<String, byte[]> entries = new TreeMap<>();
        entries.put(CompiledGameJar.INDEX_ENTRY, CompiledGameJar.index(
                renamed.getOrDefault(VJavaToJava.ENTRY_CLASS, VJavaToJava.ENTRY_CLASS),
                blocks.hasUserTypes(), blockClasses, snippets, blocks.emptyBlockIds()));
        Map<String, byte[]> ownBytecode = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> entry : classes.entrySet()) {
            if (ownClasses.contains(entry.getKey())) {
                ownBytecode.put(entry.getKey(), entry.getValue());
            } else {
                entries.put(entry.getKey().replace('.', '/') + ".class", entry.getValue());
            }
        }
        if (own != null) {
            entries.put(PrecompiledGame.ENTRY, new PrecompiledGame(
                    new GameBytecode(ownBytecode, own.code().sources()), own.libraries(), null).write());
        }
        Map<String, byte[]> fonts = StandaloneBuilder.subsetLargeFonts(project);
        for (Path file : VpakArchiver.collectPackableFiles(project, jarFile)) {
            String path = project.relativize(file).toString().replace('\\', '/');
            if (path.endsWith(".vjava") || path.endsWith(".java")) {
                continue;
            }
            byte[] bytes = fonts.containsKey(path) ? fonts.get(path) : Files.readAllBytes(file);
            if (options.encryptStrings() && path.startsWith("tl/")) {
                entries.put(path + CompiledGameJar.ENCRYPTED_SUFFIX,
                        AotSupport.xor(bytes, CompiledGameJar.FILE_SEED));
            } else {
                entries.put(path, bytes);
            }
        }

        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jarFile))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                JarEntry jarEntry = new JarEntry(entry.getKey());
                jarEntry.setTimeLocal(FIXED_TIME);
                out.putNextEntry(jarEntry);
                out.write(entry.getValue());
                out.closeEntry();
            }
        }
        return entries.size();
    }

    private static URLClassLoader libraryLoader(Path project, PrecompiledGame own) throws IOException {
        List<URL> urls = new ArrayList<>();
        if (own != null) {
            for (String name : own.libraries()) {
                urls.add(project.resolve("lib").resolve(name).toUri().toURL());
            }
        }
        return new URLClassLoader(urls.toArray(URL[]::new), JarExporter.class.getClassLoader());
    }

    /**
     * @param sources Klassenname zu Quelltext
     * @return Klassenname zu Klassendatei
     * @throws IOException wenn kein JDK da ist oder der Code nicht übersetzt
     */
    static Map<String, byte[]> compile(Map<String, String> sources) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IOException("Der JAR-Export braucht ein JDK (javax.tools fehlt)");
        }
        Path work = Files.createTempDirectory("kagayaki-aot");
        try {
            VJavaToJava.write(sources, work);
            Path classDir = Files.createDirectory(work.resolve("classes"));
            List<String> arguments = new ArrayList<>(List.of("-nowarn", "-g:none", "-encoding", "UTF-8",
                    "--release", "21", "-classpath", classpath(), "-d", classDir.toString()));
            for (String name : sources.keySet()) {
                arguments.add(work.resolve(name.replace('.', '/') + ".java").toString());
            }
            if (compiler.run(null, null, null, arguments.toArray(String[]::new)) != 0) {
                throw new IOException("Erzeugte Skriptklassen ließen sich nicht übersetzen");
            }
            Map<String, byte[]> classes = new TreeMap<>();
            try (Stream<Path> files = Files.walk(classDir)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".class")).toList()) {
                    String relative = classDir.relativize(file).toString().replace(File.separatorChar, '.');
                    classes.put(relative.substring(0, relative.length() - ".class".length()),
                            Files.readAllBytes(file));
                }
            }
            return classes;
        } finally {
            try (Stream<Path> files = Files.walk(work)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        }
    }

    private static String classpath() {
        String path = System.getProperty("java.class.path", "");
        CodeSource source = AotSupport.class.getProtectionDomain().getCodeSource();
        if (source == null) {
            return path;
        }
        try {
            return Path.of(source.getLocation().toURI()) + File.pathSeparator + path;
        } catch (URISyntaxException ex) {
            return path;
        }
    }
}
