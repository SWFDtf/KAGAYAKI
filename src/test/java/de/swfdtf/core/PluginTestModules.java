package de.swfdtf.core;

import de.swfdtf.core.api.IsolatedPlugin;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Testhilfe: kompiliert Quelltexte zu modularen JARs und legt Plugin-Verzeichnisse an
 * ({@code #2822}/{@code #2823}).
 */
final class PluginTestModules {

    private PluginTestModules() {
    }

    /**
     * Kompiliert ein Modul (Quelltexte inkl. {@code module-info.java}) zu einem JAR.
     *
     * @param work       Arbeitsverzeichnis
     * @param moduleName Modulname
     * @param sources    relativer Pfad → Quelltext
     * @param modulePath Modulpfad-Einträge (Abhängigkeiten)
     * @param readsHost  ob das Modul die Host-API (Klassenpfad = Main-Klassen) lesen soll
     * @return Pfad des erzeugten JARs
     * @throws IOException bei Dateifehlern
     */
    static Path compileModuleJar(
            Path work,
            String moduleName,
            Map<String, String> sources,
            List<Path> modulePath,
            boolean readsHost
    ) throws IOException {
        Path srcDir = work.resolve("src-" + moduleName);
        Path outDir = work.resolve("out-" + moduleName);
        Files.createDirectories(outDir);
        List<String> files = new ArrayList<>();
        for (Map.Entry<String, String> source : sources.entrySet()) {
            Path file = srcDir.resolve(source.getKey());
            Files.createDirectories(file.getParent());
            Files.writeString(file, source.getValue(), StandardCharsets.UTF_8);
            files.add(file.toString());
        }
        List<String> args = new ArrayList<>(List.of("-d", outDir.toString(), "-proc:none", "-nowarn"));
        if (!modulePath.isEmpty()) {
            args.add("--module-path");
            args.add(String.join(java.io.File.pathSeparator, modulePath.stream().map(Path::toString).toList()));
        }
        if (readsHost) {
            args.add("-cp");
            args.add(hostApiLocation().toString());
            args.add("--add-reads");
            args.add(moduleName + "=ALL-UNNAMED");
        }
        args.addAll(files);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK-Compiler erforderlich");
        int exit = compiler.run(null, null, null, args.toArray(String[]::new));
        assertEquals(0, exit, "Kompilierung von " + moduleName + " fehlgeschlagen");
        Path jar = work.resolve(moduleName + ".jar");
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream jos = new JarOutputStream(out);
             Stream<Path> walk = Files.walk(outDir)) {
            for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                jos.putNextEntry(new JarEntry(outDir.relativize(file).toString().replace('\\', '/')));
                jos.write(Files.readAllBytes(file));
                jos.closeEntry();
            }
        }
        return jar;
    }

    /**
     * Legt ein Plugin-Verzeichnis mit Manifest und Modul-JARs an.
     *
     * @param root         Wurzelverzeichnis aller Plugins
     * @param id           Plugin-Kennung
     * @param module       Wurzelmodul
     * @param entry        Einstiegsklasse
     * @param capabilities Capabilities (kommagetrennt, ggf. leer)
     * @param jars         Modul-JARs
     * @return Plugin-Verzeichnis
     * @throws IOException bei Dateifehlern
     */
    static Path pluginDir(Path root, String id, String module, String entry, String capabilities, Path... jars)
            throws IOException {
        Path dir = root.resolve(id);
        Path modules = dir.resolve(PluginModuleLayerLoader.MODULES_DIR);
        Files.createDirectories(modules);
        for (Path jar : jars) {
            Files.copy(jar, modules.resolve(jar.getFileName()));
        }
        Files.writeString(dir.resolve(PluginModuleLayerLoader.MANIFEST_FILE), "id=" + id + "\nversion=1.0.0\n"
                + "module=" + module + "\nentry=" + entry + "\ncapabilities=" + capabilities + "\n",
                StandardCharsets.UTF_8);
        return dir;
    }

    /**
     * Ort der Host-Klassen mit {@code de.swfdtf.core.api}.
     *
     * @return Klassenverzeichnis oder JAR
     */
    static Path hostApiLocation() {
        try {
            return Path.of(IsolatedPlugin.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (java.net.URISyntaxException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * Quelltext eines minimalen Plugins mit beliebigem Rumpf in {@code invoke}.
     *
     * @param pkg        Paket
     * @param className  Klassenname
     * @param invokeBody Rumpf der Methode {@code invoke(String command)}
     * @return Quelltext
     */
    static String pluginSource(String pkg, String className, String invokeBody) {
        return "package " + pkg + ";\n"
                + "import de.swfdtf.core.api.IsolatedPlugin;\n"
                + "import de.swfdtf.core.api.PluginContext;\n"
                + "public final class " + className + " implements IsolatedPlugin {\n"
                + "    private PluginContext context;\n"
                + "    public void start(PluginContext context) { this.context = context; }\n"
                + "    public String invoke(String command) {\n"
                + "        try {\n" + invokeBody + "\n        } catch (RuntimeException ex) {\n"
                + "            throw ex;\n        } catch (Exception ex) {\n"
                + "            throw new IllegalStateException(ex);\n        }\n    }\n"
                + "}\n";
    }
}
