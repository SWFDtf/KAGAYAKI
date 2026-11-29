package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4227}: Unaufgelöste Ziel-IDs in {@code jump}, {@code call}, Flags, {@code codex://} und
 * {@code evidence://} melden exakt {@code NAR_ERR_UNRESOLVED_REF} mit Datei und Zeile — über mehrere Story-Pakete.
 */
class NarrativeSymbolResolverTest {

    private static final String CORE = """
            default vertrauen = 0
            define k = Character("Kommissarin")

            label start:
                k "Der Fall beginnt. Siehe codex://tatort und evidence://messer."
                call verhoer
                jump kapitel_2
            """;

    private static final String CHAPTER = """
            label kapitel_2:
                if vertrauen >= 2 and not geheimnis_bekannt:
                    k "Das Alibi aus evidence://fahrkarte hält nicht."
                menu:
                    "Weiter ermitteln" if spur_gefunden -> jump kapitel_3
                    "Akte schließen":
                        jump abschluss
                call archiv
                $ geheimnis_bekannt = True
                "Notiz: codex://zeugin_meier"
            """;

    private static final String SIDE = """
            label verhoer:
                $ spur_gefunden = len(akten) > 0
                return
            label abschluss:
                return
            """;

    @Test
    void unresolvedReferencesAcrossPackagesReportExactCodeFileAndLine(@TempDir Path tmp) throws Exception {
        Path pkgA = Files.createDirectories(tmp.resolve("haupt"));
        Path pkgB = Files.createDirectories(tmp.resolve("nebenfaelle/fall_1"));
        Files.writeString(pkgA.resolve("start.vjava"), CORE);
        Files.writeString(pkgA.resolve("kapitel_2.vjava"), CHAPTER);
        Files.writeString(pkgB.resolve("verhoer.vjava"), SIDE);

        NarrativeSymbolResolver.Result result = new NarrativeSymbolResolver()
                .addPackage(pkgA)
                .addPackage(pkgB)
                .declare(NarrativeSymbolResolver.RefKind.CODEX, "tatort")
                .declare(NarrativeSymbolResolver.RefKind.EVIDENCE, "messer")
                .declare(NarrativeSymbolResolver.RefKind.FLAG, "akten")
                .resolve();

        List<String> actual = result.diagnostics().stream()
                .map(d -> d.code() + " " + Path.of(d.sourceFile()).getFileName() + ":" + d.line() + " "
                        + d.kind() + " " + d.target())
                .toList();
        assertEquals(List.of(
                "NAR_ERR_UNRESOLVED_REF kapitel_2.vjava:3 EVIDENCE fahrkarte",
                "NAR_ERR_UNRESOLVED_REF kapitel_2.vjava:5 JUMP kapitel_3",
                "NAR_ERR_UNRESOLVED_REF kapitel_2.vjava:8 CALL archiv",
                "NAR_ERR_UNRESOLVED_REF kapitel_2.vjava:10 CODEX zeugin_meier"
        ), actual);
        assertTrue(result.diagnostics().stream()
                .allMatch(d -> NarrativeSymbolResolver.NAR_ERR_UNRESOLVED_REF.equals(d.code())));
        assertTrue(result.diagnostics().get(0).sourceFile().endsWith("kapitel_2.vjava"));
        assertEquals(4, result.unresolved().size());
        assertTrue(result.definitions().get(NarrativeSymbolResolver.RefKind.JUMP).contains("verhoer"));
        assertTrue(result.definitions().get(NarrativeSymbolResolver.RefKind.FLAG).contains("geheimnis_bekannt"));
    }

    @Test
    void unresolvedFlagAndDuplicateLabelAreReported() {
        String a = """
                label start:
                    if schluessel_gefunden:
                        jump start
                """;
        String b = """
                label start:
                    return
                """;
        NarrativeSymbolResolver.Result result = new NarrativeSymbolResolver()
                .addScript(VJavaParser.parse(Path.of("a.vjava"), a))
                .addScript(VJavaParser.parse(Path.of("b.vjava"), b))
                .resolve();
        assertEquals(2, result.diagnostics().size(), result.diagnostics().toString());
        NarrativeSymbolResolver.Diagnostic flag = result.unresolved().get(0);
        assertEquals("NAR_ERR_UNRESOLVED_REF", flag.code());
        assertEquals(NarrativeSymbolResolver.RefKind.FLAG, flag.kind());
        assertEquals("schluessel_gefunden", flag.target());
        assertEquals(2, flag.line());
        assertTrue(result.diagnostics().stream()
                .anyMatch(d -> NarrativeSymbolResolver.NAR_ERR_DUPLICATE_DEF.equals(d.code())
                        && d.sourceFile().endsWith("b.vjava") && d.line() == 1));
    }

    @Test
    void demoSnowWhiteResolvesCleanly() {
        NarrativeSymbolResolver.Result result = new NarrativeSymbolResolver()
                .addPackage(Path.of("demo/project"))
                .resolve();
        assertTrue(result.isClean(), String.join("\n", result.diagnostics().stream().map(Object::toString)
                .toList()));
        assertTrue(result.references().stream()
                .filter(r -> r.kind() == NarrativeSymbolResolver.RefKind.JUMP).count() >= 7);
    }
}
