package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Vollständige Traversierung eines Anweisungsbaums in Quellreihenfolge.
 *
 * <p>Läuft generisch über alle Record-Komponenten, damit auch Rümpfe von Schleifen, Zufallszweigen, Triggern
 * und später ergänzten Anweisungen erfasst werden.</p>
 */
final class SayStatements {

    private SayStatements() {
    }

    /** Ruft {@code visitor} für jede Anweisung (auch verschachtelte) auf. */
    static void walk(List<VJavaAst.Statement> statements, Consumer<VJavaAst.Statement> visitor) {
        statements.forEach(statement -> visit(statement, visitor));
    }

    private static void visit(Object node, Consumer<VJavaAst.Statement> visitor) {
        if (node instanceof List<?> list) {
            list.forEach(item -> visit(item, visitor));
            return;
        }
        if (!(node instanceof Record record)) {
            return;
        }
        if (record instanceof VJavaAst.Statement statement) {
            visitor.accept(statement);
        }
        for (RecordComponent component : record.getClass().getRecordComponents()) {
            try {
                visit(component.getAccessor().invoke(record), visitor);
            } catch (IllegalAccessException | InvocationTargetException ex) {
                throw new IllegalStateException("AST-Komponente nicht lesbar: " + component.getName(), ex);
            }
        }
    }
}
