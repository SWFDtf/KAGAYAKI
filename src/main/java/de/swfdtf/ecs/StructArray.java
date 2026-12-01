package de.swfdtf.ecs;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Legt die feste Länge einer primitiven Array-Komponente eines Records für {@link ValueStructLayout} fest
 * ({@code #3432}), z. B. {@code @StructArray(4) float[] color} als eingebetteter Vektor.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
public @interface StructArray {

    /**
     * Liefert die feste Elementanzahl.
     *
     * @return Länge ({@code >= 1})
     */
    int value();
}
