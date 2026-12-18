package de.swfdtf.tools;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt den Metadaten-Generator für {@code native-image} ({@code #2846}). */
@Timeout(240)
class NativeImageMetadataGeneratorTest {

    private static Set<String> names(Path file) throws IOException {
        Set<String> out = new TreeSet<>();
        JsonParser.parseString(Files.readString(file)).getAsJsonArray()
                .forEach(e -> out.add(e.getAsJsonObject().get("name").getAsString()));
        return out;
    }

    /** Unabhängiges Orakel: derselbe Smoke-Lauf in eigener JVM mit {@code -Xlog:class+load}. */
    private static Set<String> loadedByForkedJvm(Path project, Path log) throws IOException {
        UniversalMacBundler.run(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Xlog:class+load=info:file=" + log.getFileName() + ":none", "-XX:+UnlockDiagnosticVMOptions",
                "-XX:LogFile=" + log.resolveSibling("vm.log"), "-cp", System.getProperty("java.class.path"),
                NativeImageSmoke.class.getName(), project.toString()));
        Path written = Files.exists(log) ? log : Path.of(log.getFileName().toString()).toAbsolutePath();
        Pattern name = Pattern.compile("^(de\\.swfdtf\\.[\\w.$]+) source:");
        Set<String> out = new TreeSet<>();
        for (String line : Files.readAllLines(written, StandardCharsets.UTF_8)) {
            Matcher m = name.matcher(line);
            if (m.find() && !m.group(1).contains("$$")) {
                out.add(m.group(1));
            }
        }
        Files.delete(written);
        out.remove(NativeImageSmoke.class.getName());
        return out;
    }

    @Test
    void configsCoverAllVjavaRuntimeClasses(@TempDir Path dir) throws IOException, URISyntaxException {
        Path project = ProjectTemplateGenerator.generate(dir.resolve("p"), "Smoke", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);

        NativeImageMetadataGenerator.Metadata metadata = NativeImageMetadataGenerator.generate(project,
                dir.resolve("out"));

        Path base = metadata.directory();
        Set<String> reflect = names(base.resolve("reflect-config.json"));
        // Referenz 1: alle Klassendateien des vJava-Laufzeitpakets im Produktions-Ausgabeverzeichnis.
        Path classes = Path.of(NativeImageSmoke.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Set<String> parser = new TreeSet<>();
        try (Stream<Path> walk = Files.walk(classes.resolve("de/swfdtf/parser"))) {
            walk.filter(p -> p.toString().endsWith(".class")).forEach(p -> parser.add(classes.relativize(p)
                    .toString().replace(".class", "").replace('/', '.').replace('\\', '.')));
        }
        assertTrue(parser.size() > 50 && parser.contains("de.swfdtf.parser.ScriptRuntime"), "Referenz leer");
        // Referenz 2: alles, was derselbe Lauf in einer frischen JVM tatsächlich lädt.
        Set<String> loaded = loadedByForkedJvm(project, dir.resolve("classload.log"));
        assertTrue(loaded.contains("de.swfdtf.parser.ScriptRuntime"), loaded.toString());

        List<String> missing = new ArrayList<>();
        Stream.concat(parser.stream(), loaded.stream()).filter(n -> !reflect.contains(n)).forEach(missing::add);
        System.out.println("#2846 parser=" + parser.size() + " geladen=" + loaded.size() + " reflect="
                + reflect.size() + " resources=" + metadata.resources().size());
        assertEquals(List.of(), missing);

        String resources = Files.readString(base.resolve("resource-config.json"));
        try (Stream<Path> walk = Files.walk(Path.of("src/main/resources/de/swfdtf"))) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                String relative = Path.of("src/main/resources").relativize(file).toString().replace('\\', '/');
                assertTrue(metadata.resources().contains(relative), relative);
                assertTrue(resources.contains(relative), relative);
            }
        }
        assertTrue(Files.exists(base.resolve("reachability-metadata.json")));
        assertTrue(Files.exists(base.resolve("jni-config.json")));
        assertFalse(reflect.contains(NativeImageSmoke.class.getName()));
    }
}
