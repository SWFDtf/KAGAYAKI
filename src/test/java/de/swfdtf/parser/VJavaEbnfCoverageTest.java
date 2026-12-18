package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3241: Die EBNF-Referenz {@code docs/VJAVA_EBNF.md} deckt alle erlaubten Statement-Klassen, alle
 * Schlüsselwort-Literale von {@code VJavaParser} und alle Referenzbeispiele ab.
 */
class VJavaEbnfCoverageTest {

    private static final String EBNF_DOC = "docs/VJAVA_EBNF.md";
    private static final String PARSER_SOURCE = "src/main/java/de/swfdtf/parser/VJavaParser.java";
    private static final Pattern EBNF_BLOCK = Pattern.compile("(?s)```ebnf\\n(.*?)```");
    private static final Pattern KEYWORD_RULE = Pattern.compile("(?ms)^Keyword\\s*=(.*?);");
    private static final Pattern LITERAL = Pattern.compile("\"([a-z][a-z_0-9]*)\"");

    @Test
    void everyPermittedStatementHasEbnfRule() throws IOException {
        String ebnf = readEbnf(Path.of("").toAbsolutePath().normalize());
        List<String> missing = new ArrayList<>();
        Class<?>[] permitted = VJavaAst.Statement.class.getPermittedSubclasses();
        assertFalse(permitted == null || permitted.length == 0, "keine erlaubten Statement-Klassen gefunden");
        for (Class<?> cls : permitted) {
            Pattern rule = Pattern.compile("(?m)^" + Pattern.quote(cls.getSimpleName()) + "\\s*=");
            if (!rule.matcher(ebnf).find()) {
                missing.add(cls.getSimpleName());
            }
        }
        System.out.println("VJavaEbnfCoverageTest: Statement-Regeln geprüft = " + permitted.length);
        assertTrue(missing.isEmpty(), "Statement-Klassen ohne EBNF-Regel: " + missing);
    }

    @Test
    void everyParserKeywordLiteralIsInKeywordRule() throws IOException {
        Path root = Path.of("").toAbsolutePath().normalize();
        Set<String> literals = new TreeSet<>();
        Matcher lm = LITERAL.matcher(Files.readString(root.resolve(PARSER_SOURCE), StandardCharsets.UTF_8));
        while (lm.find()) {
            literals.add(lm.group(1));
        }
        Matcher km = KEYWORD_RULE.matcher(readEbnf(root));
        assertTrue(km.find(), "Regel Keyword fehlt in " + EBNF_DOC);
        String keywordRule = km.group(1);
        List<String> missing = literals.stream().filter(w -> !keywordRule.contains("\"" + w + "\"")).toList();
        System.out.println("VJavaEbnfCoverageTest: Parser-Literale geprüft = " + literals.size());
        assertTrue(missing.isEmpty(), "Parser-Literale fehlen in Regel Keyword: " + missing);
    }

    @Test
    void everyReferenceExampleParsesWithVJavaParser() {
        int checked = VJavaDslReferenceGenerator.verifyAllExamplesParse();
        assertEquals(VJavaAst.Statement.class.getPermittedSubclasses().length, checked);
    }

    private static String readEbnf(Path root) throws IOException {
        String text = Files.readString(root.resolve(EBNF_DOC), StandardCharsets.UTF_8);
        StringBuilder all = new StringBuilder();
        Matcher m = EBNF_BLOCK.matcher(text);
        while (m.find()) {
            all.append(m.group(1)).append('\n');
        }
        assertFalse(all.isEmpty(), "kein ```ebnf-Block in " + EBNF_DOC);
        return all.toString();
    }
}
