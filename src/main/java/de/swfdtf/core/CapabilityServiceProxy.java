package de.swfdtf.core;

import de.swfdtf.core.api.PluginCapability;
import de.swfdtf.core.api.PluginSecurityException;
import de.swfdtf.core.api.RequiresCapability;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import java.util.Set;

/**
 * Dynamische Service-Proxys, die Manifest-Capabilities zur Laufzeit erzwingen — ohne {@code SecurityManager}
 * ({@code #2823}).
 *
 * <p>Ein Host-Dienst wird Plugins nie direkt, sondern nur als {@link Proxy} übergeben. Vor jedem Aufruf prüft der
 * Proxy die {@link RequiresCapability}-Annotation der Interface-Methode (bzw. des Interfaces) gegen die gewährten
 * Capabilities und wirft andernfalls eine {@link PluginSecurityException}, ohne die Implementierung zu erreichen.</p>
 */
public final class CapabilityServiceProxy {

    private CapabilityServiceProxy() {
    }

    /**
     * Umhüllt eine Dienst-Implementierung mit einem Capability-Proxy.
     *
     * @param serviceType Dienst-Interface
     * @param target      Implementierung des Hosts
     * @param pluginId    Kennung des aufrufenden Plugins
     * @param granted     gewährte Capabilities
     * @param <T>         Diensttyp
     * @return Proxy, der jede geschützte Methode prüft
     * @throws IllegalArgumentException wenn {@code serviceType} kein Interface ist
     */
    public static <T> T wrap(Class<T> serviceType, T target, String pluginId, Set<PluginCapability> granted) {
        Objects.requireNonNull(serviceType, "serviceType");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(pluginId, "pluginId");
        if (!serviceType.isInterface()) {
            throw new IllegalArgumentException("Capability-Proxys erfordern ein Interface: " + serviceType);
        }
        Set<PluginCapability> grantedCopy = Set.copyOf(granted);
        Object proxy = Proxy.newProxyInstance(serviceType.getClassLoader(), new Class<?>[]{serviceType},
                (self, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return switch (method.getName()) {
                            case "equals" -> self == args[0];
                            case "hashCode" -> System.identityHashCode(self);
                            default -> "CapabilityProxy[" + serviceType.getSimpleName() + " für " + pluginId + "]";
                        };
                    }
                    checkAllowed(serviceType, method, pluginId, grantedCopy);
                    try {
                        return method.invoke(target, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getCause();
                    }
                });
        return serviceType.cast(proxy);
    }

    /**
     * Liefert die Capabilities, die ein Aufruf von {@code method} erfordert.
     *
     * @param serviceType Dienst-Interface
     * @param method      Interface-Methode
     * @return benötigte Capabilities (leer = frei zugänglich)
     */
    public static Set<PluginCapability> requiredCapabilities(Class<?> serviceType, Method method) {
        RequiresCapability annotation = method.getAnnotation(RequiresCapability.class);
        if (annotation == null) {
            annotation = serviceType.getAnnotation(RequiresCapability.class);
        }
        return annotation == null ? Set.of() : Set.of(annotation.value());
    }

    private static void checkAllowed(
            Class<?> serviceType,
            Method method,
            String pluginId,
            Set<PluginCapability> granted
    ) {
        for (PluginCapability required : requiredCapabilities(serviceType, method)) {
            if (!granted.contains(required)) {
                throw new PluginSecurityException(pluginId, required, "Plugin '" + pluginId + "' darf "
                        + serviceType.getSimpleName() + "." + method.getName() + " nicht aufrufen: Capability "
                        + required.id() + " fehlt im Manifest");
            }
        }
    }
}
