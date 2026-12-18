package de.swfdtf.tools;

import de.swfdtf.tools.QualityAssuranceAndReleaseServices.RepositoryLinkChecker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3251: Jedes Symbol, das per Deprecated-Annotation mit {@code forRemoval = true} markiert ist,
 * besitzt im Migrationsleitfaden {@code docs/MIGRATION_V1_V2.md} einen dokumentierten Ersatz.
 *
 * <p>Der Scanner wird zuerst an einer Fixture geprüft (ein markiertes Symbol muss gefunden werden), danach am
 * Repository. Die Annotation der Fixture ist aus Teilstrings zusammengesetzt, damit der Testquelltext selbst
 * keinen Treffer erzeugt.</p>
 */
class DeprecationCatalogTest {

    private static final String GUIDE = "docs/MIGRATION_V1_V2.md";
    private static final List<String> SOURCE_ROOTS = List.of(
            "src/main/java", "src/test/java", "src/e2eTest/java", "src/gpuTest/java", "demo/src", "plugin/src");

    private static final Pattern PACKAGE = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;");
    private static final Pattern TYPE = Pattern.compile("\\b(?:class|interface|record|enum)\\s+([A-Za-z_]\\w*)");
    private static final Pattern DEPRECATED = Pattern.compile("@Deprecated\\s*\\(([^)]*)\\)");
    private static final Pattern FOR_REMOVAL = Pattern.compile("forRemoval\\s*=\\s*true");
    private static final Pattern MEMBER = Pattern.compile("\\b([A-Za-z_]\\w*)\\s*[(=;]");

    @Test
    void scannerFindsForRemovalSymbolAndGuideMustNameIt(@TempDir Path tmp) throws IOException {
        String annotation = "@Dep" + "recated(forRemoval = true, since = \"1.0.0\")";
        Path source = tmp.resolve("src/main/java/x/Sample.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "package x;\n\npublic final class Sample {\n\n    " + annotation
                + "\n    public void oldApi() {\n    }\n}\n", StandardCharsets.UTF_8);

        List<String> symbols = findForRemovalSymbols(tmp, List.of("src/main/java"));
        assertEquals(List.of("x.Sample#oldApi"), symbols);

        String guideWithoutEntry = "| Symbol | Ersatz |\n| :--- | :--- |\n| *(keiner)* | — |\n";
        assertEquals(List.of("x.Sample#oldApi"), missingFromGuide(symbols, guideWithoutEntry));

        String guideWithEntry = guideWithoutEntry + "| `x.Sample#oldApi` | `Sample#newApi` |\n";
        assertTrue(missingFromGuide(symbols, guideWithEntry).isEmpty());
    }

    @Test
    void everyForRemovalSymbolInRepositoryHasGuideEntry() throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        List<String> symbols = findForRemovalSymbols(root, SOURCE_ROOTS);
        String guide = Files.readString(root.resolve(GUIDE), StandardCharsets.UTF_8);
        List<String> missing = missingFromGuide(symbols, guide);
        System.out.println("DeprecationCatalogTest: forRemoval-Symbole im Repository = " + symbols.size()
                + ", ohne Eintrag im Leitfaden = " + missing.size());
        assertTrue(missing.isEmpty(), "Symbole ohne dokumentierten Ersatz: " + missing);
        assertEquals(List.of(), RepositoryLinkChecker.checkRelativeLinks(root, List.of(root.resolve(GUIDE))),
                "defekte Links im Migrationsleitfaden");
    }

    private static List<String> missingFromGuide(List<String> symbols, String guide) {
        List<String> missing = new ArrayList<>();
        for (String symbol : symbols) {
            if (!guide.contains("`" + symbol + "`")) {
                missing.add(symbol);
            }
        }
        return missing;
    }

    private static List<String> findForRemovalSymbols(Path root, List<String> roots) throws IOException {
        List<String> symbols = new ArrayList<>();
        for (String dirName : roots) {
            Path dir = root.resolve(dirName);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            List<Path> sources;
            try (Stream<Path> files = Files.walk(dir)) {
                sources = files
                        .filter(Files::isRegularFile)
                        .filter(p -> !p.toString().contains("/build/"))
                        .filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".kt"))
                        .sorted()
                        .toList();
            }
            for (Path source : sources) {
                symbols.addAll(scanFile(source));
            }
        }
        return symbols;
    }

    private static List<String> scanFile(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        String pkg = "";
        String type = "";
        List<String> out = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Matcher pm = PACKAGE.matcher(line);
            if (pm.find()) {
                pkg = pm.group(1);
            }
            Matcher tm = TYPE.matcher(line);
            if (tm.find() && !line.trim().startsWith("@")) {
                type = tm.group(1);
            }
            Matcher dm = DEPRECATED.matcher(line);
            if (dm.find() && FOR_REMOVAL.matcher(dm.group(1)).find()) {
                out.add(symbolPath(pkg, type, lines, i + 1));
            }
        }
        return out;
    }

    private static String symbolPath(String pkg, String enclosingType, List<String> lines, int from) {
        for (int j = from; j < lines.size(); j++) {
            String trimmed = lines.get(j).trim();
            if (trimmed.isEmpty() || trimmed.startsWith("@")) {
                continue;
            }
            Matcher tm = TYPE.matcher(trimmed);
            if (tm.find()) {
                return pkg + "." + tm.group(1);
            }
            Matcher mm = MEMBER.matcher(trimmed);
            if (mm.find()) {
                return pkg + "." + enclosingType + "#" + mm.group(1);
            }
            break;
        }
        return pkg + "." + enclosingType + "#?";
    }
}
