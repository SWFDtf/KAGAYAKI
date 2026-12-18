package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Erzeugt GraalVM-{@code native-image}-Metadaten aus einem Smoke-Lauf ({@code #2846}), ohne GraalVM zu benötigen.
 *
 * <p>Der Lauf ({@link NativeImageSmoke}) wird in einem eigenen Classloader ausgeführt, der jede geladene
 * {@code de.swfdtf}-Klasse und jeden über ihn angeforderten Classpath-Ressourcenpfad aufzeichnet. Ergänzt werden
 * statisch alle Klassen des vJava-Laufzeitpakets {@code de.swfdtf.parser}, die aus Java-Blöcken übersetzten Klassen
 * und alle Ressourcen unter {@code de/swfdtf}. Die Block-Klassen muss ein Native-Image-Build zusätzlich als
 * vorübersetzten Bytecode auf dem Classpath erhalten. Nicht erfasst: Zugriffe über JNI-Aufrufe aus nativem Code und
 * Ressourcen über andere Classloader.</p>
 */
public final class NativeImageMetadataGenerator {

    /** Ablage relativ zum Ausgabeverzeichnis. */
    public static final String LOCATION = "META-INF/native-image/de.swfdtf/kagayaki";

    private static final String PREFIX = "de.swfdtf.";

    /**
     * Ergebnis eines Laufs.
     *
     * @param classes    reflektiv registrierte Klassen
     * @param jniClasses Klassen mit {@code native}-Methoden
     * @param resources  Ressourcenpfade
     * @param directory  Verzeichnis der geschriebenen Dateien
     */
    public record Metadata(SortedSet<String> classes, SortedSet<String> jniClasses, SortedSet<String> resources,
                           Path directory) {
    }

    private static final class RecordingLoader extends URLClassLoader {

        private final Set<String> classes = Collections.synchronizedSet(new TreeSet<>());
        private final Set<String> resources = Collections.synchronizedSet(new TreeSet<>());

        private RecordingLoader(URL codeSource, ClassLoader parent) {
            super(new URL[] {codeSource}, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.startsWith(PREFIX)) {
                return super.loadClass(name, resolve);
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> type = findLoadedClass(name);
                if (type == null) {
                    type = findClass(name);
                    classes.add(name);
                }
                if (resolve) {
                    resolveClass(type);
                }
                return type;
            }
        }

        @Override
        public URL getResource(String name) {
            URL url = super.getResource(name);
            if (url != null && !name.endsWith(".class")) {
                resources.add(name);
            }
            return url;
        }
    }

    private NativeImageMetadataGenerator() {
    }

    /**
     * Führt den Smoke-Lauf aus und schreibt {@code reflect-config.json}, {@code jni-config.json},
     * {@code resource-config.json} und {@code reachability-metadata.json}.
     *
     * @param projectDir Projekt mit {@code .vjava}-Skripten
     * @param outputDir  Ausgabeverzeichnis
     * @return erfasste Metadaten
     * @throws IOException wenn der Smoke-Lauf fehlschlägt oder nicht geschrieben werden kann
     */
    public static Metadata generate(Path projectDir, Path outputDir) throws IOException {
        URL codeSource = NativeImageMetadataGenerator.class.getProtectionDomain().getCodeSource().getLocation();
        SortedSet<String> classes = new TreeSet<>();
        SortedSet<String> jni = new TreeSet<>();
        SortedSet<String> resources = new TreeSet<>();
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try (RecordingLoader loader = new RecordingLoader(codeSource,
                NativeImageMetadataGenerator.class.getClassLoader())) {
            thread.setContextClassLoader(loader);
            Method run = loader.loadClass(NativeImageSmoke.class.getName()).getMethod("run", Path.class);
            run.invoke(null, projectDir);
            for (String name : runtimeClasses()) {
                loader.loadClass(name);
            }
            classes.addAll(loader.classes);
            classes.remove(NativeImageSmoke.class.getName());
            for (String name : classes) {
                Class<?> type = Class.forName(name, false, loader);
                if (hasNativeMethods(type)) {
                    jni.add(name);
                }
            }
            resources.addAll(loader.resources);
            // Klassen aus Java-Blöcken entstehen erst zur Laufzeit im Speicher; ihre Namen liefert der Compiler.
            classes.addAll(new JavaBlockCompiler().compileToBytecode(ProjectScanner.scan(projectDir))
                    .classBytecode().keySet());
        } catch (InvocationTargetException ex) {
            throw new IOException("Smoke-Lauf fehlgeschlagen: " + ex.getCause(), ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IOException("Smoke-Lauf nicht startbar", ex);
        } finally {
            thread.setContextClassLoader(previous);
        }
        resources.addAll(classpathFiles("de/swfdtf", false));
        Path directory = outputDir.resolve(LOCATION);
        Files.createDirectories(directory);
        write(directory.resolve("reflect-config.json"), reflection(classes));
        write(directory.resolve("jni-config.json"), reflection(jni));
        JsonArray includes = new JsonArray();
        JsonArray globs = new JsonArray();
        for (String resource : resources) {
            JsonObject include = new JsonObject();
            include.addProperty("pattern", "\\Q" + resource + "\\E");
            includes.add(include);
            JsonObject glob = new JsonObject();
            glob.addProperty("glob", resource);
            globs.add(glob);
        }
        JsonObject resourceConfig = new JsonObject();
        JsonObject body = new JsonObject();
        body.add("includes", includes);
        resourceConfig.add("resources", body);
        write(directory.resolve("resource-config.json"), resourceConfig);
        JsonObject reachability = new JsonObject();
        reachability.add("reflection", reflection(classes));
        reachability.add("jni", reflection(jni));
        reachability.add("resources", globs);
        write(directory.resolve("reachability-metadata.json"), reachability);
        return new Metadata(classes, jni, resources, directory);
    }

    /**
     * Alle Klassen des vJava-Laufzeitpakets, statisch vom Classpath gelesen.
     *
     * @return vollqualifizierte Namen
     * @throws IOException bei Lesefehlern
     */
    public static SortedSet<String> runtimeClasses() throws IOException {
        SortedSet<String> out = new TreeSet<>();
        for (String file : classpathFiles("de/swfdtf/parser", true)) {
            out.add(file.substring(0, file.length() - ".class".length()).replace('/', '.'));
        }
        return out;
    }

    private static boolean hasNativeMethods(Class<?> type) {
        try {
            return Arrays.stream(type.getDeclaredMethods()).anyMatch(m -> Modifier.isNative(m.getModifiers()));
        } catch (NoClassDefFoundError ex) {
            return false;
        }
    }

    private static JsonArray reflection(Set<String> names) {
        JsonArray array = new JsonArray();
        for (String name : names) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", name);
            for (String flag : new String[] {"allDeclaredConstructors", "allDeclaredMethods", "allDeclaredFields"}) {
                entry.addProperty(flag, true);
            }
            array.add(entry);
        }
        return array;
    }

    private static void write(Path file, Object json) throws IOException {
        Files.writeString(file, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json)
                + "\n", StandardCharsets.UTF_8);
    }

    private static SortedSet<String> classpathFiles(String directory, boolean classFiles) throws IOException {
        SortedSet<String> out = new TreeSet<>();
        Enumeration<URL> roots = NativeImageMetadataGenerator.class.getClassLoader().getResources(directory);
        while (roots.hasMoreElements()) {
            URL root = roots.nextElement();
            if ("jar".equals(root.getProtocol())) {
                JarURLConnection connection = (JarURLConnection) root.openConnection();
                connection.setUseCaches(false);
                try (JarFile jar = connection.getJarFile()) {
                    jar.stream().filter(e -> !e.isDirectory()).map(JarEntry::getName)
                            .filter(n -> n.startsWith(directory + "/") && n.endsWith(".class") == classFiles)
                            .forEach(out::add);
                }
            } else if ("file".equals(root.getProtocol())) {
                Path base;
                try {
                    base = Path.of(root.toURI());
                } catch (URISyntaxException ex) {
                    throw new IOException("Ungültiger Classpath-Eintrag: " + root, ex);
                }
                // Nur Produktionsklassen: Test-Source-Sets teilen sich Paketnamen.
                if (classFiles && !base.toString().replace('\\', '/').contains("/main/")) {
                    continue;
                }
                try (Stream<Path> walk = Files.walk(base)) {
                    walk.filter(Files::isRegularFile)
                            .map(p -> directory + "/" + base.relativize(p).toString().replace('\\', '/'))
                            .filter(n -> n.endsWith(".class") == classFiles && !n.endsWith("/AGENT_CONTEXT.md"))
                            .forEach(out::add);
                }
            }
        }
        return out;
    }
}
