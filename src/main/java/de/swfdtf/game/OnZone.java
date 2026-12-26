package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Laeuft beim Betreten der Zone mit dieser Id. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OnZone {

    /**
     * Liefert den Wert.
     *
     * @return Zonen-Id
     */
    String value();
}
