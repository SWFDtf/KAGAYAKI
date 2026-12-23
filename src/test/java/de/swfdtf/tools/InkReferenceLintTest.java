package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Belegt {@code #1380} für Ink: ein Referenzskript wird importiert und passiert {@link VJavaLinter} ohne Fehler. */
@Timeout(60)
class InkReferenceLintTest {

    private static final String INK = """
            VAR courage = 0
            -> gate

            === gate ===
            You stand at the old gate.
            * [Knock] The sound echoes.
              ~ courage += 1
              ** [Wait]
                 Nobody comes.
              ** [Shout] "Hello!" you call.
              -- You step back.
            * Climb over[.] the wall.
            + {courage > 5} [Secret way] -> garden
            - A light appears.
            -> hall.door

            === hall ===
            = door
            { courage > 0:
                The keeper nods at you.
            - else:
                The keeper frowns.
            }
            - (again)
            * [Enter] -> garden
            * [Ask] "May I?"
              -> again

            === garden ===
            {courage > 0: Proudly|Quietly} you enter the garden.
            -> END
            """;

    @TempDir
    private Path dir;

    @Test
    void inkReferenceImportPassesLinterWithoutErrors() throws IOException {
        NarrativeScriptImporter.Result result = NarrativeScriptImporter.importScript("gate.ink", INK);
        assertEquals(List.of(), result.warnings(), result.vjava());
        result.writeTo(dir, "Ink");

        VJavaLinter.LintReport report = VJavaLinter.lint(ProjectScanner.scan(dir));
        assertEquals(0, report.errorCount(), report.toString());
    }
}
