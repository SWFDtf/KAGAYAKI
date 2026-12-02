package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #2250}: Entfernen eines Pflichtfelds ohne {@code @DeprecatedField}-Fallback → Exit-Code 1. */
class SchemaEvolutionValidatorTest {

    /**
     * Aktuelle Fassung eines Save-Records: {@code legacyGold} wurde mit Fallback entfernt, {@code gold} ohne.
     *
     * @param level Level
     * @param name  Name
     */
    @SaveRecord
    @DeprecatedField(name = "legacyGold", fallback = "0")
    record SampleSave(@FieldId(1) int level, @FieldId(2) String name) {
    }

    /**
     * Record mit optionalem Zusatzfeld.
     *
     * @param level Level
     * @param title Titel (optional)
     */
    record WithOptional(int level, Optional<String> title) {
    }

    @TempDir
    Path dir;

    private static String snapshot(String mode, String... extraFields) {
        StringBuilder s = new StringBuilder("record " + SampleSave.class.getName() + "\ncompatibility " + mode + "\n"
                + "field level int required\nfield name java.lang.String required\n");
        for (String f : extraFields) {
            s.append(f).append('\n');
        }
        return s.toString();
    }

    private int runProcess(Path snapshots, StringBuilder output) throws IOException, InterruptedException,
            URISyntaxException {
        Path testClasses = Path.of(SampleSave.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Process p = new ProcessBuilder(java.toString(), "-cp", System.getProperty("java.class.path"),
                SchemaEvolutionValidator.class.getName(), "--snapshots", snapshots.toString(),
                "--classes", testClasses.toString()).redirectErrorStream(true).start();
        output.append(new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        assertTrue(p.waitFor(60, TimeUnit.SECONDS));
        return p.exitValue();
    }

    @Test
    void removedRequiredFieldWithoutDeprecatedFallbackExitsWithCode1() throws Exception {
        Files.writeString(dir.resolve("sample.v1.schema"), snapshot("FULL", "field gold int required"));
        StringBuilder out = new StringBuilder();
        assertEquals(1, runProcess(dir, out), out.toString());
        assertTrue(out.toString().contains("Pflichtfeld 'gold' entfernt ohne @DeprecatedField-Fallback"),
                out.toString());
    }

    @Test
    void removalCoveredByDeprecatedFieldPassesWithExitCode0() throws Exception {
        Files.writeString(dir.resolve("sample.v1.schema"), snapshot("FULL", "field legacyGold int required"));
        StringBuilder out = new StringBuilder();
        assertEquals(0, runProcess(dir, out), out.toString());
        assertTrue(!out.toString().contains("SCHEMA-VERSTOSS"), out.toString());
    }

    @Test
    void discoveryFindsSaveRecordAndModesDifferOnAddedFields() throws IOException {
        Path testClasses;
        try {
            testClasses = Path.of(SampleSave.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
        assertTrue(SchemaEvolutionValidator.discover(testClasses).contains(SampleSave.class.getName()));
        try {
            Path mainClasses = Path.of(SchemaEvolutionValidator.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI());
            assertTrue(!SchemaEvolutionValidator.discover(mainClasses)
                    .contains(SchemaEvolutionValidator.class.getName()));
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }

        // Neues Pflichtfeld 'name': bricht FULL/BACKWARD, nicht FORWARD.
        String old = "record " + SampleSave.class.getName() + "\ncompatibility %s\nfield level int required\n";
        assertEquals(1, SchemaEvolutionValidator.validate(SchemaEvolutionValidator.Snapshot.parse(
                old.formatted("FULL")), SampleSave.class).size());
        assertEquals(1, SchemaEvolutionValidator.validate(SchemaEvolutionValidator.Snapshot.parse(
                old.formatted("BACKWARD")), SampleSave.class).size());
        assertEquals(List.of(), SchemaEvolutionValidator.validate(SchemaEvolutionValidator.Snapshot.parse(
                old.formatted("FORWARD")), SampleSave.class));
        // Optionales neues Feld ist überall erlaubt, Typänderung nirgends.
        String opt = "record x\ncompatibility FULL\nfield level int required\n";
        assertEquals(List.of(), SchemaEvolutionValidator.validate(SchemaEvolutionValidator.Snapshot.parse(opt),
                WithOptional.class));
        assertEquals(1, SchemaEvolutionValidator.validate(SchemaEvolutionValidator.Snapshot.parse(
                "record x\ncompatibility FORWARD\nfield level long required\n"), WithOptional.class).size());

        // Roundtrip über --update und anschließende Prüfung.
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(sink, true, StandardCharsets.UTF_8);
        String[] base = {"--snapshots", dir.toString(), "--record", WithOptional.class.getName()};
        assertEquals(0, SchemaEvolutionValidator.run(new String[] {base[0], base[1], base[2], base[3], "--update"},
                ps, ps));
        assertEquals(0, SchemaEvolutionValidator.run(base, ps, ps));
        assertEquals(2, SchemaEvolutionValidator.run(new String[] {"--bogus"}, ps, ps));
    }
}
