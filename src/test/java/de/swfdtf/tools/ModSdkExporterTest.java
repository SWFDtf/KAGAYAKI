package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5846}: Ein Beispielmod baut mit dem exportierten SDK, ohne Zugriff auf den Spielquellcode (der
 * Compiler sieht nur die Stub-Quellen und einen leeren Classpath).
 */
class ModSdkExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void exampleModBuildsAgainstExportedSdkWithoutGameSources() throws IOException {
        Path project = tempDir.resolve("game");
        ProjectDescriptor.save(project, ProjectDescriptor.createDefault("Testspiel"));
        Path sdk = tempDir.resolve("sdk");

        ModSdkExporter.Result result = ModSdkExporter.export(project, sdk);

        assertTrue(result.files().contains("api/de/swfdtf/modsdk/ModEntry.java"), result.files().toString());
        assertTrue(result.files().contains("api/de/swfdtf/modsdk/ModContext.java"));
        assertTrue(result.files().contains("schema/mod.schema.json"));
        assertTrue(result.files().contains("examples/hello-mod/mod.json"));
        assertTrue(result.files().stream().noneMatch(file -> file.startsWith("src/")),
                "Der SDK-Export darf keinen Spielquellcode enthalten");
        assertTrue(Files.readString(sdk.resolve("README.md")).contains("Testspiel"));

        Path emptyClasspath = Files.createDirectories(tempDir.resolve("empty-classpath"));
        Path classes = tempDir.resolve("classes");
        Files.createDirectories(classes);
        Path modSource = sdk.resolve("examples/hello-mod/src/de/swfdtf/modsdk/example/HelloMod.java");
        List<String> args = List.of(
                "-d", classes.toString(),
                "--class-path", emptyClasspath.toString(),
                sdk.resolve("api/de/swfdtf/modsdk/ModEntry.java").toString(),
                sdk.resolve("api/de/swfdtf/modsdk/ModContext.java").toString(),
                modSource.toString());

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "Ein JDK-Compiler wird für den Mod-Build benötigt");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        int exit;
        try (PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8)) {
            exit = compiler.run(null, null, err, args.toArray(String[]::new));
        }
        assertEquals(0, exit, errBytes.toString(StandardCharsets.UTF_8));
        assertTrue(Files.exists(classes.resolve("de/swfdtf/modsdk/example/HelloMod.class")));
    }

    @Test
    void manifestCarriesRequiredFieldsAndGameVersion() throws IOException {
        Path project = tempDir.resolve("game2");
        ProjectDescriptor.save(project, ProjectDescriptor.createDefault("Zweites Spiel"));
        Path sdk = tempDir.resolve("sdk2");

        ModSdkExporter.export(project, sdk);

        String manifest = Files.readString(sdk.resolve("examples/hello-mod/mod.json"));
        assertTrue(manifest.contains("\"id\": \"hello-mod\""), manifest);
        assertTrue(manifest.contains("\"entryClass\": \"de.swfdtf.modsdk.example.HelloMod\""), manifest);
        assertTrue(manifest.contains("\"apiVersion\": \"1.0\""), manifest);
        assertTrue(Files.readString(sdk.resolve("schema/mod.schema.json")).contains("\"required\""));
    }

    @Test
    void titleIsReducedToSafeCharactersBeforeEmbedding() {
        assertEquals("ABc Spiel_1.0", ModSdkExporter.sanitize("A\"B;c Spiel_1.0"));
        assertEquals("unknown", ModSdkExporter.sanitize("  \"\";  "));
        assertEquals("unknown", ModSdkExporter.sanitize(null));
        assertFalse(ModSdkExporter.sanitize("x\n*/ System.exit(0);").contains("*/"));
    }
}
