package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Laeuft, wenn das 3D- oder 2D-Objekt mit dieser Id angeklickt oder benutzt wird. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OnClick {

    /**
     * Liefert den Wert.
     *
     * @return Objekt-Id
     */
    String value();
}
