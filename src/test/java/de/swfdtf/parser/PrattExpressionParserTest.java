package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Präzedenz aller Operatorkombinationen von {@link PrattExpressionParser} ({@code #5331}). */
class PrattExpressionParserTest {

    private final PrattExpressionParser parser = new PrattExpressionParser();

    private static String append(String left, String op, String right) {
        return switch (op) {
            case "in" -> left + " in " + right + " .. 9";
            case "between" -> left + " between " + right + " and 9";
            default -> left + " " + op + " " + right;
        };
    }

    private static String outcome(String source) {
        try {
            Object value = ConditionEvaluator.evaluate(source, null, null);
            return value == null ? "null" : value.getClass().getSimpleName() + ":" + value;
        } catch (RuntimeException e) {
            return "error:" + e.getClass().getSimpleName();
        }
    }

    /** Die geklammerte Pratt-Form muss im Engine-Auswerter dasselbe ergeben wie der ungeklammerte Text. */
    private void assertSameAsEngine(String source) {
        assertEquals(outcome(source), outcome(parser.parse(source).toSource()), source);
    }

    @Test
    void everyOrderedPairOfBinaryOperatorsFollowsTheTableAndMatchesTheEngine() {
        var table = parser.table();
        List<String> ops = new ArrayList<>(table.keySet());
        assertEquals(15, ops.size());
        String[][] operands = {{"2", "3", "4"}, {"7", "0", "1"}, {"true", "false", "true"}, {"1", "5", "true"}};
        int combinations = 0;
        for (String first : ops) {
            for (String second : ops) {
                String source = append(append("2", first, "3"), second, "4");
                PrattExpressionParser.Expr root = parser.parse(source);
                boolean secondBindsTighter = table.get(second).precedence() > table.get(first).precedence();
                // "in"/"between" enden auf der Konstante 9; ein stärkerer Folgeoperator bindet an diese.
                String expectedRoot = secondBindsTighter ? first : second;
                assertEquals(expectedRoot, root.op(), source);
                for (String[] v : operands) {
                    assertSameAsEngine(append(append(v[0], first, v[1]), second, v[2]));
                }
                combinations++;
            }
        }
        assertEquals(225, combinations);
    }

    @Test
    void unaryAndTernaryCombineWithEveryBinaryOperator() {
        for (String op : parser.table().keySet()) {
            for (String unary : new String[]{"-", "!", "not "}) {
                for (String value : new String[]{"2", "true"}) {
                    assertSameAsEngine(append(unary + value, op, "3"));
                    assertSameAsEngine(append("3", op, unary + value));
                    assertSameAsEngine(unary + unary + value);
                }
            }
            assertEquals("?:", parser.parse(append("1", op, "2") + " ? 3 : 4").op(), op);
            assertSameAsEngine(append("1", op, "2") + " ? 3 : 4");
            assertSameAsEngine("false ? " + append("1", op, "2") + " : " + append("3", op, "4"));
        }
        assertSameAsEngine("true ? 1 : false ? 2 : 3");
        assertSameAsEngine("(1 + 2) * 3 and not (4 > 5 or 1 == 1)");
        assertEquals("(a.b(1, (2 + 3))[0] && c)", parser.parse("a.b(1, 2 + 3)[0] and c").toSource());
    }

    @Test
    void userOperatorsExtendTheTable() {
        parser.infix("**", 80, PrattExpressionParser.Assoc.RIGHT).infix("xor", 25, PrattExpressionParser.Assoc.LEFT);
        assertEquals("(2 * (3 ** (4 ** 5)))", parser.parse("2 * 3 ** 4 ** 5").toSource());
        assertEquals("((a || (b xor c)) || d)", parser.parse("a || b xor c || d").toSource());
        assertThrows(IllegalArgumentException.class, () -> parser.parse("1 +"));
        assertThrows(IllegalArgumentException.class, () -> parser.parse("1 2"));
        assertThrows(IllegalArgumentException.class,
                () -> parser.infix("(", 50, PrattExpressionParser.Assoc.LEFT));
    }
}
