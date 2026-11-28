package de.swfdtf.platform;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

/**
 * Service-Provider eines {@link PlatformServices}-Backends ({@code #5422}). Zusätzliche Backends können per
 * {@link java.util.ServiceLoader} ({@code META-INF/services/de.swfdtf.platform.PlatformServicesProvider})
 * registriert werden.
 */
public interface PlatformServicesProvider {

    /**
     * Plattformfamilie des Backends.
     *
     * @return Art
     */
    PlatformKind kind();

    /**
     * Erzeugt das Backend in einer Sandbox (Ressourcen unter {@code root/res}, beschreibbare Orte darunter).
     *
     * @param sandboxRoot Sandbox-Wurzel
     * @return neues Backend
     */
    PlatformServices create(Path sandboxRoot);

    /**
     * Provider aus Art und Fabrik.
     *
     * @param kind    Plattformfamilie
     * @param factory Fabrik
     * @return Provider
     */
    static PlatformServicesProvider of(PlatformKind kind, Function<Path, PlatformServices> factory) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(factory, "factory");
        return new PlatformServicesProvider() {
            @Override
            public PlatformKind kind() {
                return kind;
            }

            @Override
            public PlatformServices create(Path sandboxRoot) {
                return factory.apply(sandboxRoot);
            }

            @Override
            public String toString() {
                return kind.name();
            }
        };
    }
}
