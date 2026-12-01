package de.swfdtf.gpu;

import de.swfdtf.core.NativeResourceLeakDetector;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.List;

/**
 * JUnit-5-Extension für {@code gpuTest}: prüft nach jedem echten OpenGL-Testlauf, dass {@code 0}
 * {@code ByteBuffer} oder GL-Texture-IDs unfreigegeben geblieben sind ({@code #3234}).
 */
public final class GpuNativeResourceLeakExtension implements BeforeEachCallback, AfterEachCallback, ParameterResolver {

    private NativeResourceLeakDetector.Scope scope;
    private boolean suppressed;

    @Override
    public void beforeEach(ExtensionContext context) {
        suppressed = false;
        scope = NativeResourceLeakDetector.global().beginScope(context.getDisplayName());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        if (scope == null) {
            return;
        }
        scope.close();
        NativeResourceLeakDetector.LeakReport report = scope.report();
        scope = null;
        if (!suppressed && (report.leakedByteBufferCount() > 0 || report.leakedGlTextureCount() > 0
                || report.hasLeaks())) {
            throw new AssertionError("Unfreigegebene GPU-/Native-Ressourcen:\n" + report.formatReport());
        }
    }

    /**
     * Beendet den Scope vorzeitig zur expliziten Auswertung in Negativtests.
     *
     * @return aktueller Leak-Bericht
     */
    public NativeResourceLeakDetector.LeakReport consumeReport() {
        suppressed = true;
        if (scope == null) {
            return new NativeResourceLeakDetector.LeakReport("none", List.of());
        }
        scope.close();
        return scope.report();
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Class<?> type = parameterContext.getParameter().getType();
        return type == NativeResourceLeakDetector.class || type == GpuNativeResourceLeakExtension.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        if (parameterContext.getParameter().getType() == NativeResourceLeakDetector.class) {
            return NativeResourceLeakDetector.global();
        }
        return this;
    }
}
