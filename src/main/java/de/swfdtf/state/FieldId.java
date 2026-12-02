package de.swfdtf.state;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Stabile Feldnummer einer {@link SaveRecord}-Komponente im Binärformat ({@code #2249}). Nummern dürfen nach dem
 * Release nicht wiederverwendet werden; unbekannte Nummern werden beim Laden übersprungen.
 */
@Documented
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.RECORD_COMPONENT)
public @interface FieldId {

    /**
     * Feldnummer (1 … 2^28 − 1).
     *
     * @return Feldnummer
     */
    int value();
}
