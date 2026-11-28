package de.swfdtf.platform;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registry aller {@link PlatformServicesProvider} ({@code #5422}).
 */
public final class PlatformServicesRegistry {

    private final List<PlatformServicesProvider> providers = new CopyOnWriteArrayList<>();

    /** Erzeugt eine leere Registry. */
    public PlatformServicesRegistry() {
    }

    /**
     * Registry mit den vier mitgelieferten Backends (Desktop, Web, Android, iOS) und allen per
     * {@link ServiceLoader} gefundenen Providern.
     *
     * @return befüllte Registry
     */
    public static PlatformServicesRegistry withBuiltIns() {
        PlatformServicesRegistry registry = new PlatformServicesRegistry()
                .register(PlatformServicesProvider.of(PlatformKind.DESKTOP, DesktopPlatformServices::forSandbox))
                .register(PlatformServicesProvider.of(PlatformKind.WEB, WebPlatformServices::forSandbox))
                .register(PlatformServicesProvider.of(PlatformKind.ANDROID, AndroidPlatformServices::forSandbox))
                .register(PlatformServicesProvider.of(PlatformKind.IOS, IosPlatformServices::forSandbox));
        for (PlatformServicesProvider provider : ServiceLoader.load(PlatformServicesProvider.class)) {
            registry.register(provider);
        }
        return registry;
    }

    /**
     * Ermittelt die Plattformfamilie des laufenden Prozesses.
     *
     * @param osName   Wert von {@code os.name}
     * @param vmVendor Wert von {@code java.vm.vendor}
     * @return erkannte Familie (Standard {@link PlatformKind#DESKTOP})
     */
    public static PlatformKind detect(String osName, String vmVendor) {
        String os = osName.toLowerCase(Locale.ROOT);
        String vendor = vmVendor.toLowerCase(Locale.ROOT);
        if (vendor.contains("android") || os.contains("android")) {
            return PlatformKind.ANDROID;
        }
        if (os.equals("ios") || os.contains("iphone")) {
            return PlatformKind.IOS;
        }
        if (os.contains("wasm") || os.contains("browser") || os.contains("teavm")) {
            return PlatformKind.WEB;
        }
        return PlatformKind.DESKTOP;
    }

    /**
     * Registriert einen Provider (spätere Registrierungen derselben Art haben Vorrang bei {@link #provider}).
     *
     * @param provider Provider
     * @return diese Registry
     */
    public PlatformServicesRegistry register(PlatformServicesProvider provider) {
        providers.add(provider);
        return this;
    }

    /**
     * Alle registrierten Provider in Registrierungsreihenfolge.
     *
     * @return Provider
     */
    public List<PlatformServicesProvider> providers() {
        return List.copyOf(providers);
    }

    /**
     * Zuletzt registrierter Provider einer Art.
     *
     * @param kind Plattformfamilie
     * @return Provider oder leer
     */
    public Optional<PlatformServicesProvider> provider(PlatformKind kind) {
        List<PlatformServicesProvider> snapshot = new ArrayList<>(providers);
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            if (snapshot.get(i).kind() == kind) {
                return Optional.of(snapshot.get(i));
            }
        }
        return Optional.empty();
    }

    /**
     * Erzeugt ein Backend.
     *
     * @param kind        Plattformfamilie
     * @param sandboxRoot Sandbox-Wurzel
     * @return Backend
     * @throws IllegalStateException wenn kein Provider registriert ist
     */
    public PlatformServices create(PlatformKind kind, Path sandboxRoot) {
        return provider(kind)
                .orElseThrow(() -> new IllegalStateException("Kein PlatformServices-Backend für " + kind))
                .create(sandboxRoot);
    }
}
