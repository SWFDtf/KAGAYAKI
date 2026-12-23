package de.swfdtf.parser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1175}: Struct-Größe, Ausrichtung und Feldversätze stimmen exakt mit {@code sizeof},
 * {@code _Alignof} und {@code offsetof} eines mit {@code clang} übersetzten C-Programms überein.
 */
class FfiStructLayoutTest {

    private static final String HEADER = """
            struct Particle {
                int8_t kind;
                double mass;
                int16_t flags[3];
                void* owner;
                float pos[2];
            };
            struct Header {
                int32_t magic;
                int64_t size;
                int8_t tag;
            };
            """;

    @TempDir
    Path dir;

    private static File findClang() {
        for (String candidate : List.of("/usr/bin/clang", "/opt/homebrew/bin/clang", "/usr/local/bin/clang")) {
            File file = new File(candidate);
            if (file.canExecute()) {
                return file;
            }
        }
        return null;
    }

    @Test
    void layoutFollowsNaturalAlignmentAndTailPadding() {
        Map<String, FfiStructLayout.Layout> byName = new HashMap<>();
        for (FfiStructLayout.Layout layout : FfiStructLayout.parse(HEADER)) {
            byName.put(layout.name(), layout);
        }
        FfiStructLayout.Layout particle = byName.get("Particle");
        assertEquals(40, particle.size());
        assertEquals(8, particle.alignment());
        assertEquals(Map.of("kind", 0, "mass", 8, "flags", 16, "owner", 24, "pos", 32), particle.offsets());
        FfiStructLayout.Layout header = byName.get("Header");
        assertEquals(24, header.size());
        assertEquals(Map.of("magic", 0, "size", 8, "tag", 16), header.offsets());
    }

    @Test
    void sizeAlignmentAndOffsetsMatchClangSizeofAndOffsetof() throws Exception {
        File clang = findClang();
        assumeTrue(clang != null, "clang nicht installiert");

        StringBuilder program = new StringBuilder(
                "#include <stdio.h>\n#include <stddef.h>\n#include <stdint.h>\n")
                .append(HEADER).append("int main(void) {\n");
        List<FfiStructLayout.Layout> layouts = FfiStructLayout.parse(HEADER);
        for (FfiStructLayout.Layout layout : layouts) {
            program.append("    printf(\"%s %zu %zu\\n\", \"").append(layout.name())
                    .append("\", sizeof(struct ").append(layout.name()).append("), _Alignof(struct ")
                    .append(layout.name()).append("));\n");
            for (String field : layout.offsets().keySet()) {
                program.append("    printf(\"%s.%s %zu\\n\", \"").append(layout.name()).append("\", \"")
                        .append(field).append("\", offsetof(struct ").append(layout.name()).append(", ")
                        .append(field).append("));\n");
            }
        }
        program.append("    return 0;\n}\n");
        Path source = dir.resolve("layout.c");
        Path binary = dir.resolve("layout");
        Files.writeString(source, program.toString(), StandardCharsets.UTF_8);
        Process compile = new ProcessBuilder(clang.getAbsolutePath(), "-std=c11", "-o", binary.toString(),
                source.toString()).redirectErrorStream(true).start();
        String compileLog = new String(compile.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(compile.waitFor(60, TimeUnit.SECONDS), "clang antwortet nicht");
        assertEquals(0, compile.exitValue(), compileLog);

        Process run = new ProcessBuilder(binary.toString()).redirectErrorStream(true).start();
        String output = new String(run.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(run.waitFor(30, TimeUnit.SECONDS), "Layoutprogramm antwortet nicht");
        assertEquals(0, run.exitValue(), output);

        Map<String, Long> cValues = new HashMap<>();
        int checked = 0;
        for (String line : output.split("\n")) {
            String[] parts = line.trim().split(" ");
            if (parts.length == 2) {
                cValues.put(parts[0], Long.parseLong(parts[1]));
            } else if (parts.length == 3) {
                cValues.put(parts[0], Long.parseLong(parts[1]));
                cValues.put(parts[0] + "#align", Long.parseLong(parts[2]));
            }
        }
        for (FfiStructLayout.Layout layout : layouts) {
            assertEquals((long) cValues.get(layout.name()), (long) layout.size(), "sizeof " + layout.name());
            assertEquals((long) cValues.get(layout.name() + "#align"), (long) layout.alignment(),
                    "_Alignof " + layout.name());
            for (Map.Entry<String, Integer> field : layout.offsets().entrySet()) {
                String key = layout.name() + "." + field.getKey();
                assertEquals((long) cValues.get(key), (long) field.getValue(), "offsetof " + key);
                checked++;
            }
        }
        assertEquals(8, checked, "alle Felder der Beispielstructs verglichen");
    }

    @Test
    void rejectsUnsupportedTypeAndMalformedField() {
        assertThrows(IllegalArgumentException.class, () -> FfiStructLayout.parse("struct X { long a; };"));
        assertThrows(IllegalArgumentException.class, () -> FfiStructLayout.parse("struct X { int32_t a b c; };"));
    }
}
