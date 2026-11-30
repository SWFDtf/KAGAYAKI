package de.swfdtf.liveops;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kennzeichnet einen {@link TelemetryEvent}-Record mit Ereignisname und Schemaversion ({@code #5823}).
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface TelemetrySchema {

    /**
     * Stabiler Ereignisname in {@code snake_case}.
     *
     * @return Ereignisname
     */
    String name();

    /**
     * Schemaversion (≥ 1); wird bei jeder Feldänderung erhöht.
     *
     * @return Schemaversion
     */
    int version();
}
