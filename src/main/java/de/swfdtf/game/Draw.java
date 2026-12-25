package de.swfdtf.game;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Zeichnet jedes Bild; Parameter {@link GameCanvas}. Ohne Namen ueber dem Spiel, mit Namen nur dort, wo ein Screen
 * {@code draw "name" xpos=.. ypos=.. xsize=.. ysize=..} enthaelt; dann sind Masse und Zeiger die dieser Flaeche.
 *
 * <p>Eine Eingabe, die der Zeichner nimmt, schaltet nicht auch den Dialog weiter: eine Aktion, sobald
 * {@link GameCanvas#pressed} {@code true} lieferte, ein Klick, wenn {@link GameCanvas#clicked} {@code true} lieferte
 * und unter dem Zeiger etwas gezeichnet wurde.
 */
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
