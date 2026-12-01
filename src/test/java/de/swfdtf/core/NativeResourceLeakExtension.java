package de.swfdtf.core;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * JUnit-5-Extension zur automatischen Prüfung auf nicht freigegebene {@code ByteBuffer},
 * OpenGL-Texturen sowie sonstige GL-/OpenAL-Handles nach Testende ({@code #3234}).
 */
public final class NativeResourceLeakExtension implements BeforeEachCallback, AfterEachCallback, ParameterResolver {

    private NativeResourceLeakDetector.Scope currentScope;
    private boolean suppressedForNegativeTest;

    @Override
    public void beforeEach(ExtensionContext context) {
        suppressedForNegativeTest = false;
        currentScope = NativeResourceLeakDetector.global().beginScope(context.getDisplayName());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        if (currentScope == null) {
            return;
        }
        currentScope.close();
        NativeResourceLeakDetector.LeakReport report = currentScope.report();
        currentScope = null;
        if (!suppressedForNegativeTest && report.hasLeaks()) {
            throw new AssertionError("Unfreigegebene native Ressourcen nach Testende:\n" + report.formatReport());
        }
    }

    /**
     * Beendet den aktuellen Scope vorzeitig für Negativtests und unterdrückt die automatische Assertion im
     * {@code afterEach}-Hook.
     *
     * @return Abschlussbericht des laufenden Scopes
     */
    public NativeResourceLeakDetector.LeakReport consumeReportForAssertion() {
        suppressedForNegativeTest = true;
        if (currentScope == null) {
            return new NativeResourceLeakDetector.LeakReport("none", java.util.List.of());
        }
        currentScope.close();
        return currentScope.report();
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        return type == NativeResourceLeakDetector.class || type == NativeResourceLeakExtension.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        if (type == NativeResourceLeakDetector.class) {
            return NativeResourceLeakDetector.global();
        }
        return this;
    }
}
