package de.swfdtf.ecs;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Deklariert die Singleton-Ressourcen ({@link ResourceRegistry}), auf die ein {@link EcsSystem} lesend
 * (geteilt, parallel mit anderen Lesern) zugreift ({@code #3436}). Der {@link SystemScheduler} nimmt sie als Schlüssel
 * {@link SystemScheduler#resourceKey(Class)} in seine Konfliktmatrix auf.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ReadResource {

    /**
     * Liefert die Ressourcentypen.
     *
     * @return Ressourcentypen
     */
    Class<?>[] value();
}
