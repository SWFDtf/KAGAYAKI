package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Laeuft beim Betreten eines Labels. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OnLabel {

    /**
     * Liefert den Wert.
     *
     * @return Labelname; leer = jedes Label (Parameter {@code String})
     */
    String value() default "";
}
