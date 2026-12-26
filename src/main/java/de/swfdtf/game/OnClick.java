package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Laeuft, wenn das Objekt mit dieser Id angeklickt oder benutzt wird: ein 3D-Objekt oder ein sichtbares 2D-Sprite mit
 * diesem Tag (Treffer im umschliessenden Rechteck, das oberste anklickbare gewinnt).
 */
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
