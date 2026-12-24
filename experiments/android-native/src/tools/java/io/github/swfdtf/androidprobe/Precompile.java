package io.github.swfdtf.androidprobe;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

/** Desktop-Vorstufe des Probebaus: Bloecke kompilieren, Assets und Referenzprotokoll erzeugen. */
public final class Precompile {

    private static final int MAX_STEPS = 2000;

    private Precompile() {
    }

    /**
     * @param args Projekt, Ausgabeverzeichnis, Engine-JAR, optional {@code noreference}
     * @throws IOException bei Dateifehlern
     */
    public static void main(String[] args) throws IOException {
        Path demo = Path.of(args[0]);
        Path out = Path.of(args[1]);
        // Reste eines anderen Projekts duerfen nicht im APK bleiben.
        deleteTree(out.resolve("assets"));
        Path assets = Files.createDirectories(out.resolve("assets"));

        // Kopie ohne build/, damit weder Cache noch Spielstaende in die App oder den Referenzlauf geraten.
        Path copy = Files.createTempDirectory("probe-project");
        List<String> files = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(demo)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                String name = demo.relativize(file).toString().replace('\\', '/');
                if (name.startsWith("build/") || name.startsWith("saves/") || name.startsWith("dist/")
                        || name.startsWith(".") || name.contains("/.")) {
                    continue;
                }
                if (name.startsWith("_") || name.contains("/_")) {
                    throw new IOException("aapt verwirft Assets mit fuehrendem Unterstrich: " + name);
                }
                files.add(name);
                for (Path root : List.of(copy, assets.resolve("project"))) {
                    Path target = root.resolve(name);
                    Files.createDirectories(target.getParent());
                    Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        Files.write(assets.resolve("project.txt"), files);

        JavaBlockCompiler.CompiledBytecodePackage pkg =
                new JavaBlockCompiler().compileToBytecode(ProjectScanner.scan(copy));
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(out.resolve("blocks.jar")))) {
            for (Map.Entry<String, byte[]> entry : pkg.classBytecode().entrySet()) {
                jar.putNextEntry(new JarEntry(entry.getKey().replace('.', '/') + ".class"));
                jar.write(entry.getValue());
            }
        }
        try (OutputStream raw = Files.newOutputStream(assets.resolve("blocks.bin"));
                DataOutputStream data = new DataOutputStream(raw)) {
            data.writeBoolean(pkg.hasUserTypes());
            data.writeInt(pkg.classBytecode().size());
            for (String name : pkg.classBytecode().keySet()) {
                data.writeUTF(name);
            }
            data.writeInt(pkg.snippetClassByBlockId().size());
            for (Map.Entry<String, String> entry : pkg.snippetClassByBlockId().entrySet()) {
                data.writeUTF(entry.getKey());
                data.writeUTF(entry.getValue());
            }
            data.writeInt(pkg.emptyBlockIds().size());
            for (String id : pkg.emptyBlockIds()) {
                data.writeUTF(id);
            }
        }

        try (JarFile engine = new JarFile(args[2])) {
            Files.write(assets.resolve("classes.txt"), engine.stream()
                    .map(JarEntry::getName)
                    .filter(n -> n.endsWith(".class") && !n.endsWith("-info.class"))
                    .map(n -> n.substring(0, n.length() - 6).replace('/', '.'))
                    .toList());
        }

        if (args.length > 3 && "noreference".equals(args[3])) {
            return;
        }
        ScriptDriver driver = new ScriptDriver(copy, pkg, null);
        List<String> transcript = new ArrayList<>();
        transcript.add(driver.line().replace('\n', ' '));
        for (int i = 0; i < MAX_STEPS && !driver.ended(); i++) {
            driver.step();
            transcript.add(driver.line().replace('\n', ' '));
        }
        Files.write(out.resolve("reference.txt"), transcript, StandardCharsets.UTF_8);
    }

    private static void deleteTree(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (Stream<Path> walk = Files.walk(dir)) {
                for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }
}
