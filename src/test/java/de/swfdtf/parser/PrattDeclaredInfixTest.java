package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #1169}: deklarierte Infix-Operatoren respektieren ihre Bindungsstärke gegenüber
 * {@code +} und ihre Assoziativität.
 */
class PrattDeclaredInfixTest {

    @Test
    void declaredInfixSixtyBindsLikeAdditionAndGroupsLeftFirst() {
        PrattExpressionParser parser = new PrattExpressionParser().declare("infixl 60 dot");

        assertEquals("((a dot b) + c)", parser.parse("a dot b + c").toSource());
    }

    @Test
    void strongerDeclarationBindsTighterThanAddition() {
        PrattExpressionParser parser = new PrattExpressionParser().declare("infixl 65 dot");

        assertEquals("((a dot b) + c)", parser.parse("a dot b + c").toSource());
        assertEquals("(a + (b dot c))", parser.parse("a + b dot c").toSource());
    }

    @Test
    void weakerDeclarationBindsLooserThanAddition() {
        PrattExpressionParser parser = new PrattExpressionParser().declare("infixl 55 dot");

        assertEquals("(a dot (b + c))", parser.parse("a dot b + c").toSource());
    }

    @Test
    void rightAssociativeDeclarationGroupsRight() {
        PrattExpressionParser parser = new PrattExpressionParser().declare("infixr 60 dot");

        assertEquals("(a dot (b dot c))", parser.parse("a dot b dot c").toSource());
    }

    @Test
    void malformedDeclarationIsRejected() {
        PrattExpressionParser parser = new PrattExpressionParser();

        assertThrows(IllegalArgumentException.class, () -> parser.declare("infix 60 dot"));
        assertThrows(IllegalArgumentException.class, () -> parser.declare("infixl 60"));
        assertThrows(IllegalArgumentException.class, () -> parser.declare("infixl 5 dot"));
    }
}
