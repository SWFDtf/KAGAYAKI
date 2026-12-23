package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1164}: fehlgeschlagene {@code ///}-Beispiele tragen Quelldatei und Kommentarzeile.
 */
class VJavaDocExamplesTest {

    private static String source(String expected) {
        return """
                module demo
                /// Addiert zwei Zahlen.
                /// ```vjava
                /// module ex
                /// def example() -> Int:
                ///     return 2 + 3
                /// ```
                /// expect: EXPECTED
                def add(a: Int, b: Int) -> Int:
                    return a + b
                """.replace("EXPECTED", expected);
    }

    @Test
    void passingExampleHasNoProblem() {
        List<VJavaDocExamples.Example> examples = VJavaDocExamples.extract("demo.vjava", source("5"));

        assertEquals(1, examples.size());
        assertEquals(3, examples.get(0).line());
        assertTrue(VJavaDocExamples.check(examples.get(0)).isEmpty());
    }

    @Test
    void failingExampleReportsExpectedAndActualAtFenceLine() {
        List<VJavaDocExamples.Example> examples = VJavaDocExamples.extract("demo.vjava", source("6"));

        assertEquals(1, examples.size());
        String problem = VJavaDocExamples.check(examples.get(0)).orElseThrow();
        assertTrue(problem.contains("erwartet 6, erhalten 5"), problem);
        assertEquals(3, examples.get(0).line());
        assertEquals("demo.vjava", examples.get(0).file());
    }
}
