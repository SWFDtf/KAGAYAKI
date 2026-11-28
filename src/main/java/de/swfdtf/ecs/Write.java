package de.swfdtf.ecs;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Deklariert die Komponenten, auf die ein {@link EcsSystem} schreibend (impliziert Lesen) zugreift ({@code #3424}).
 * Der {@link SystemScheduler} leitet daraus Konflikte, Reihenfolge und Parallel-Batches ab.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Write {

    /**
     * Liefert die Komponentennamen (siehe {@link ComponentType#name()}).
     *
     * @return Komponentennamen
     */
    String[] value();
}
