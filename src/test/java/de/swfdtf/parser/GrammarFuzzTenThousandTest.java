package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1171}: 10.000 grammatikgenerierte Programme lösen in CST, Parser und Kern-Parser
 * samt Typchecker keine unbehandelte Ausnahme aus (insbesondere keine {@code NullPointerException} und keine
 * {@code ClassCastException}). Gezählt wird zusätzlich, wie viele Programme den Typchecker erreichen.
 */
class GrammarFuzzTenThousandTest {

    private static final int PROGRAMS = 10_000;
    private static final Path EBNF = Path.of("docs", "VJAVA_EBNF.md");
    private static final Pattern EBNF_BLOCK = Pattern.compile("(?s)```ebnf\\n(.*?)```");

    @Test
    void tenThousandGeneratedProgramsRaiseNoUnhandledException() throws Exception {
        GrammarFuzzer fuzzer = GrammarFuzzer.fromEbnf(readEbnf());
        List<String> failures = new ArrayList<>();
        int reachedChecker = 0;

        for (long seed = 0; seed < PROGRAMS; seed++) {
            String src = fuzzer.program(seed);
            try {
                VJavaCstParser.parse(src);
                try {
                    VJavaParser.parse(Path.of("fuzz.vjava"), src);
                } catch (VJavaParseException expected) {
                    // erwartete Diagnose eines beschädigten Programms
                }
                try {
                    VJavaCoreParser.parse("fuzz.vjava", src);
                    VJavaTypeChecker.checkSource("fuzz.vjava", src);
                    reachedChecker++;
                } catch (VJavaParseException | VJavaCompileException expected) {
                    // erwartete Diagnose: Programm ist kein gültiger Kern-Quelltext
                }
            } catch (Throwable t) {
                if (failures.size() < 10) {
                    failures.add("Seed " + seed + ": " + t.getClass().getSimpleName() + " " + t.getMessage());
                }
            }
        }

        System.out.println("GrammarFuzzTenThousandTest: Programme = " + PROGRAMS
                + ", Typchecker erreicht = " + reachedChecker + ", Fehler = " + failures.size());
        assertTrue(failures.isEmpty(), "Unbehandelte Ausnahmen (Seed reproduzierbar): " + failures);
        assertEquals(0, failures.size());
    }

    private static String readEbnf() throws Exception {
        String md = Files.readString(Path.of("").toAbsolutePath().normalize().resolve(EBNF), StandardCharsets.UTF_8);
        Matcher m = EBNF_BLOCK.matcher(md);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            sb.append(m.group(1)).append('\n');
        }
        return sb.toString();
    }
}
