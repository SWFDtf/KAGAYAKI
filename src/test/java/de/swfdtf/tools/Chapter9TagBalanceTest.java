package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2789}: Eine defekte Zelle in einer Übersetzung ist ein Fehler mit Position. */
class Chapter9TagBalanceTest {

    @Test
    void brokenTableCellFailsWithPosition(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("script.vjava"), """
                label start:
                    "{table}{tr}{td}Sword{/td}{/tr}{/table}"
                    "{b}Bold{/b} text"

                translate spanish strings:
                    old "{table}{tr}{td}Sword{/td}{/tr}{/table}"
                    new "{table}{tr}{td}Espada{/tr}{/table}"
                    old "{b}Bold{/b} text"
                    new "texto {b}negrita{/b}"
                """);
        List<VJavaLinter.LintIssue> issues = VJavaLinter.lint(ProjectScanner.scan(dir)).issues().stream()
                .filter(i -> i.code().equals("TAG_UNBALANCED")).toList();
        assertEquals(1, issues.size(), issues.toString());
        assertEquals(VJavaLinter.Severity.ERROR, issues.get(0).severity());
        assertTrue(issues.get(0).message().contains("{/tr} an Position 22"), issues.get(0).message());
    }
}
