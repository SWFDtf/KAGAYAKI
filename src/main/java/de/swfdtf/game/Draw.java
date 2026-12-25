package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Zeichnet jedes Bild; Parameter {@link GameCanvas}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Draw {

    /**
     * Liefert den Namen.
     *
     * @return Name fuer das Einbetten in Screens; leer = ueber dem Spiel
     */
    String value() default "";
}
