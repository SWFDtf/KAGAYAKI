package de.swfdtf.tools;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft Lizenzkopf-Regel und {@code --fix} ({@code #5392}). */
class LicenseHeaderLintTest {

    private static final String BODY = "label start:\n    return\n";

    @Test
    void fixAddsHeaderToAllAffectedFiles(@TempDir Path root) throws IOException {
        Files.writeString(root.resolve(LicenseHeaderLint.HEADER_FILE), "Copyright KAGAYAKI\nSPDX: MIT\n");
        Path plain = Files.writeString(root.resolve("main.vjava"), BODY);
        Path nested = Files.writeString(Files.createDirectories(root.resolve("a/b")).resolve("x.vjava"),
                "\uFEFF" + BODY.replace("\n", "\r\n"));
        Path done = Files.writeString(root.resolve("done.vjava"), "# Copyright KAGAYAKI\n# SPDX: MIT\n" + BODY);
        Path built = Files.writeString(Files.createDirectories(root.resolve("build")).resolve("y.vjava"), BODY);
        String doneBefore = Files.readString(done);

        assertEquals(1, run(root.toString()));
        assertEquals(2, VJavaLintEngine.run(root, VJavaLintEngine.Config.DEFAULT,
                List.of(new LicenseHeaderLint(List.of("Copyright KAGAYAKI", "SPDX: MIT")))).size());
        assertEquals(0, run("--fix", root.toString()));
        assertEquals(0, run(root.toString()));

        assertEquals("// Copyright KAGAYAKI\n// SPDX: MIT\n\n" + BODY, Files.readString(plain));
        assertEquals("\uFEFF// Copyright KAGAYAKI\r\n// SPDX: MIT\r\n\r\n" + BODY.replace("\n", "\r\n"),
                Files.readString(nested));
        assertEquals(doneBefore, Files.readString(done));
        assertEquals(BODY, Files.readString(built));
        VJavaParser.parse(plain);
        String once = Files.readString(plain);
        assertEquals(0, run("--fix", root.toString()));
        assertEquals(once, Files.readString(plain));
    }

    @Test
    void missingHeaderDefinitionIsAnError(@TempDir Path root) {
        assertEquals(2, run(root.toString()));
        assertTrue(new LicenseHeaderLint(List.of("x")).hasHeader("// x\n"));
    }

    private static int run(String... args) {
        PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        return LicenseHeaderLint.run(args, sink, sink);
    }
}
