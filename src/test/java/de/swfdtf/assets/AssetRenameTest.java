package de.swfdtf.assets;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des {@link AssetRenamer} ({@code #5648}). */
class AssetRenameTest {

    private static final String OLD = "assets/images/char/lena.png";
    private static final String NEW = "assets/images/char/lena_final.png";

    @TempDir
    Path project;

    private void write(String relative, String content) throws IOException {
        Path file = project.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    /** Baut ein Projekt mit 8 Skripten, die die Figur {@code lena.png} insgesamt 40-mal referenzieren. */
    private AssetGuidIndex buildProject() throws IOException {
        write(OLD, "PNG-lena");
        write("assets/images/char/lena_happy.png", "PNG-happy");
        write("assets/images/char/lena.png.bak", "backup");
        write("project.vjava.json", "{\"title\":\"T\",\"iconPath\":\"" + OLD + "\"}");
        for (int file = 0; file < 8; file++) {
            StringBuilder script = new StringBuilder();
            if (file == 0) {
                script.append("label start:\n    \"Hallo\"\n    return\n\n");
            }
            for (int ref = 0; ref < 5; ref++) {
                script.append("image lena f").append(file).append("r").append(ref).append(" = \"").append(OLD)
                        .append("\"\n");
            }
            script.append("image decoy").append(file).append(" = \"assets/images/char/lena_happy.png\"\n");
            write("chapters/kap" + file + ".vjava", script.toString());
        }
        write("scenes/intro.scene", "{\"actor\": \"" + OLD + "\"}");
        AssetGuidIndex index = new AssetGuidIndex(project, path -> "kagayaki.texture.netpbm");
        index.scan();
        return index;
    }

    private long countOccurrences(String needle) throws IOException {
        long total = 0;
        try (Stream<Path> walk = Files.walk(project)) {
            for (Path file : walk.filter(Files::isRegularFile).filter(p -> !p.toString().contains("/assets/"))
                    .toList()) {
                String text = Files.readString(file, StandardCharsets.UTF_8);
                for (int at = text.indexOf(needle); at >= 0; at = text.indexOf(needle, at + 1)) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Akzeptanz: Umbenennen einer Figur passt alle 40 Skriptreferenzen an, der Build bleibt fehlerfrei. */
    @Test
    void renamingCharacterRewritesAll40ScriptReferencesAndBuildStaysClean() throws IOException {
        AssetGuidIndex index = buildProject();
        AssetGuid guid = index.guidOf(Path.of(OLD)).orElseThrow();
        String reference = index.referenceOf(Path.of(OLD));
        assertEquals(40 + 2, countOccurrences("\"" + OLD + "\""), "Ausgangslage: 40 Skript-, 1 Szenen-, 1 Projektref");

        AssetRenamer.RenameReport report = new AssetRenamer(index).rename(guid, Path.of(NEW));

        assertEquals(42, report.referencesRewritten());
        assertEquals(10, report.changedFiles().size());
        assertEquals(0, countOccurrences("\"" + OLD + "\""));
        assertEquals(42, countOccurrences("\"" + NEW + "\""));
        assertEquals(8, countOccurrences("\"assets/images/char/lena_happy.png\""), "Ähnlicher Pfad bleibt");
        assertFalse(Files.exists(project.resolve(OLD)));
        assertTrue(Files.exists(project.resolve(NEW)));
        assertTrue(Files.exists(project.resolve(NEW + ".vmeta")));
        assertEquals(Path.of(NEW), index.pathOf(guid).orElseThrow());
        assertEquals(Path.of(NEW), index.resolve(reference).orElseThrow(), "guid:-Referenz bleibt gültig");

        VJavaAst.ProjectAst ast = ProjectScanner.scan(project);
        long lenaImages = ast.images().values().stream().filter(i -> i.tag().equals("lena")).count();
        assertEquals(40, lenaImages);
        for (VJavaAst.ImageDef image : ast.images().values()) {
            assertTrue(Files.exists(project.resolve(image.assetPath())), "fehlendes Asset: " + image.assetPath());
        }
        assertTrue(ast.warnings().isEmpty(), "Build-Warnungen: " + ast.warnings());
        assertEquals(NEW, ast.images().get("lena f0r0").assetPath());
    }

    /** Die auf {@code assets/} bezogene Kurzform wird mitgezogen, andere Literale und Kommentare bleiben. */
    @Test
    void shortFormIsRewrittenAndUnrelatedLiteralsStay() throws IOException {
        AssetGuidIndex index = buildProject();
        write("chapters/misc.vjava", "# \"images/char/lena.png.bak\"\nimage short = \"images/char/lena.png\"\n"
                + "image other = \"images/char/lena.png.bak\"\n");
        AssetGuid guid = index.guidOf(Path.of(OLD)).orElseThrow();

        new AssetRenamer(index).rename(guid, Path.of(NEW));

        String misc = Files.readString(project.resolve("chapters/misc.vjava"));
        assertTrue(misc.contains("image short = \"images/char/lena_final.png\""));
        assertTrue(misc.contains("image other = \"images/char/lena.png.bak\""));
    }

    /** Ein belegtes Ziel wird abgewiesen, ohne eine Datei anzufassen. */
    @Test
    void occupiedTargetIsRejectedWithoutChanges() throws IOException {
        AssetGuidIndex index = buildProject();
        AssetGuid guid = index.guidOf(Path.of(OLD)).orElseThrow();
        long before = countOccurrences("\"" + OLD + "\"");

        assertThrows(IllegalArgumentException.class,
                () -> new AssetRenamer(index).rename(guid, Path.of("assets/images/char/lena_happy.png")));

        assertEquals(before, countOccurrences("\"" + OLD + "\""));
        assertTrue(Files.exists(project.resolve(OLD)));
    }
}
