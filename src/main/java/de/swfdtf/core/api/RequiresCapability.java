package de.swfdtf.core.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Markiert eine Methode eines Host-Dienst-Interfaces als geschützt: Der Capability-Proxy lässt den Aufruf nur zu,
 * wenn das Plugin-Manifest alle genannten Capabilities gewährt ({@code #2823}). Steht die Annotation am Interface,
 * gilt sie für alle Methoden.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequiresCapability {

    /**
     * Benötigte Capabilities (alle müssen gewährt sein).
     *
     * @return benötigte Capabilities
     */
    PluginCapability[] value();
}
